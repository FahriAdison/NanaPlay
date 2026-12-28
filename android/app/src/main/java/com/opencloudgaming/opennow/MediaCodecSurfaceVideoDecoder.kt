package com.opencloudgaming.opennow

import android.media.MediaCodec
import android.media.MediaFormat
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.LongSparseArray
import android.view.Surface
import org.webrtc.EncodedImage
import org.webrtc.VideoCodecStatus
import org.webrtc.VideoDecoder
import org.webrtc.VideoFrame
import java.nio.ByteBuffer
import java.util.ArrayDeque
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Receive-only opaque buffer backed by a MediaCodec output slot.
 *
 * Pixels never cross through EGL or lossy I420 readback: [toI420] always returns null and
 * [present] releases the buffer directly to the output Surface at most once.
 */
internal class MediaCodecSurfaceBuffer(
    private val width: Int,
    private val height: Int,
    private val finish: (Boolean) -> Boolean,
) : VideoFrame.Buffer {
    private val references = AtomicInteger(1)
    private val finished = AtomicBoolean(false)

    override fun getWidth(): Int = width
    override fun getHeight(): Int = height
    override fun toI420(): VideoFrame.I420Buffer? = null

    override fun retain() {
        check(references.incrementAndGet() > 1)
    }

    override fun release() {
        if (references.decrementAndGet() == 0 && finished.compareAndSet(false, true)) {
            finish(false)
        }
    }

    fun present(): Boolean = finished.compareAndSet(false, true) && finish(true)

    override fun cropAndScale(
        cropX: Int,
        cropY: Int,
        cropWidth: Int,
        cropHeight: Int,
        scaleWidth: Int,
        scaleHeight: Int,
    ): VideoFrame.Buffer {
        require(
            cropX == 0 && cropY == 0 &&
                cropWidth == width && cropHeight == height &&
                scaleWidth == width && scaleHeight == height,
        )
        retain()
        return this
    }
}

internal class DecoderSurfaceTarget(val surface: Surface)

internal data class SurfaceDecoderConfiguration(
    val name: String,
    val format: MediaFormat,
    val onStarted: (MediaCodec) -> Unit = {},
)

/**
 * Async MediaCodec direct-surface video decoder shared by SDR Direct Surface and HDR10 Surface.
 * WebRTC paces delivery, so frames present immediately on [MediaCodecSurfaceBuffer.present].
 */
internal class MediaCodecSurfaceVideoDecoder(
    private val fps: Int,
    private val surface: () -> DecoderSurfaceTarget?,
    private val hdr: Boolean,
    private val maxQueuedBytes: Long = SurfaceDecoderQueuePolicy.MAX_QUEUED_BYTES,
    private val configuration: (Int, Int, Int) -> SurfaceDecoderConfiguration?,
) : VideoDecoder {
    private data class FrameInfo(
        val timestampNs: Long,
        val rotation: Int,
        val queuedAtMs: Long,
        val size: Int,
    )

    private data class PendingFrame(val buffer: ByteBuffer, val info: FrameInfo)

    private val encodedBuffers = SurfaceEncodedBufferPool()
    private val pendingFrames = ArrayDeque<PendingFrame>()
    private val inputSlots = ArrayDeque<Int>()
    private val lock = Any()
    private val queuePolicy = SurfaceDecoderQueuePolicy(fps)
    private val frames = LongSparseArray<FrameInfo>()

    private var queuedBytes = 0L
    private var inputCount = 0
    private var outputCount = 0
    private var presentedCount = 0
    private var codec: MediaCodec? = null
    private var outputSurface: DecoderSurfaceTarget? = null
    private var callback: VideoDecoder.Callback? = null
    private var width = 0
    private var height = 0
    private var outputWidth = 0
    private var outputHeight = 0
    private var rotation = 0
    private var generation = 0
    private var nextPtsUs = 0L
    private var needsKeyFrame = true
    private var running = false
    private var callbackThread: HandlerThread? = null

    @Volatile
    var failureReason: String? = null
        private set

    override fun initDecode(
        settings: VideoDecoder.Settings?,
        decodeCallback: VideoDecoder.Callback?,
    ): VideoCodecStatus {
        if (settings == null || decodeCallback == null) return VideoCodecStatus.ERR_PARAMETER
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return VideoCodecStatus.ERROR
        synchronized(lock) {
            if (running) return VideoCodecStatus.ERROR
            width = settings.width
            height = settings.height
            callback = decodeCallback
            failureReason = null
            needsKeyFrame = true
            callbackThread = HandlerThread("NanaPlay-surface-codec").also { it.start() }
            running = true
        }
        return VideoCodecStatus.OK
    }

    override fun decode(frame: EncodedImage?, info: VideoDecoder.DecodeInfo?): VideoCodecStatus =
        synchronized(lock) {
            if (!running || frame == null) return@synchronized VideoCodecStatus.UNINITIALIZED
            val target = surface()?.takeIf { it.surface.isValid }
            if (target == null) {
                stopCodecLocked()
                return@synchronized VideoCodecStatus.NO_OUTPUT
            }
            val nextWidth = frame.encodedWidth.takeIf { it > 0 } ?: width
            val nextHeight = frame.encodedHeight.takeIf { it > 0 } ?: height
            if (
                failureReason != null ||
                target !== outputSurface ||
                nextWidth != width ||
                nextHeight != height ||
                frame.rotation != rotation
            ) {
                stopCodecLocked()
            }
            if (needsKeyFrame && frame.frameType != EncodedImage.FrameType.VideoFrameKey) {
                return@synchronized VideoCodecStatus.ERROR
            }
            try {
                if (codec == null) {
                    val selected = configuration(nextWidth, nextHeight, fps)
                        ?: return@synchronized failLocked("unsupported size/rate/profile")
                    width = nextWidth
                    height = nextHeight
                    rotation = frame.rotation
                    outputWidth = width
                    outputHeight = height
                    val decoder = MediaCodec.createByCodecName(selected.name)
                    // Publish before configure so failures and late callbacks release cleanly.
                    codec = decoder
                    val codecGeneration = generation
                    decoder.setCallback(codecCallbacks(codecGeneration), Handler(callbackThread!!.looper))
                    selected.format.setInteger(MediaFormat.KEY_ROTATION, rotation)
                    decoder.configure(selected.format, target.surface, null, 0)
                    decoder.setVideoScalingMode(MediaCodec.VIDEO_SCALING_MODE_SCALE_TO_FIT)
                    outputSurface = target
                    decoder.start()
                    selected.onStarted(decoder)
                    failureReason = null
                    NativeInputDiagnostics.add(
                        "surface-decoder: started codec=${selected.name} size=${width}x$height fps=$fps hdr=$hdr",
                    )
                }
                val nowMs = SystemClock.elapsedRealtime()
                val oldestMs = minOf(
                    if (frames.size() > 0) frames.valueAt(0).queuedAtMs else nowMs,
                    pendingFrames.peekFirst()?.info?.queuedAtMs ?: nowMs,
                )
                queuePolicy.failure(
                    inFlightFrames = frames.size() + pendingFrames.size,
                    queuedBytes = queuedBytes + frame.buffer.remaining(),
                    oldestAgeMs = nowMs - oldestMs,
                    nowMs = nowMs,
                    maxQueuedBytes = maxQueuedBytes,
                )?.let { return@synchronized failLocked(it) }

                val frameInfo = FrameInfo(frame.captureTimeNs, frame.rotation, nowMs, frame.buffer.remaining())
                queuedBytes += frameInfo.size
                needsKeyFrame = false
                if (pendingFrames.isEmpty() && inputSlots.isNotEmpty()) {
                    queueInputLocked(codec!!, inputSlots.removeFirst(), frame.buffer, frameInfo)
                } else {
                    pendingFrames.addLast(PendingFrame(encodedBuffers.copy(frame.buffer), frameInfo))
                    feedInputLocked(codec!!)
                }
                VideoCodecStatus.OK
            } catch (error: Exception) {
                failLocked("input/configure", error)
            }
        }

    private fun codecCallbacks(codecGeneration: Int) = object : MediaCodec.Callback() {
        override fun onInputBufferAvailable(decoder: MediaCodec, index: Int) {
            synchronized(lock) {
                if (!isCurrentCodec(decoder, codecGeneration) || failureReason != null) return
                inputSlots.addLast(index)
                try {
                    feedInputLocked(decoder)
                } catch (error: Exception) {
                    failLocked("input callback", error)
                }
            }
        }

        override fun onOutputBufferAvailable(
            decoder: MediaCodec,
            index: Int,
            info: MediaCodec.BufferInfo,
        ) {
            val delivery = synchronized(lock) {
                if (!isCurrentCodec(decoder, codecGeneration)) return
                try {
                    val frame = frames[info.presentationTimeUs]
                    frames.remove(info.presentationTimeUs)
                    if (frame != null) queuedBytes = (queuedBytes - frame.size).coerceAtLeast(0L)
                    if (frame == null || failureReason != null || (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                        decoder.releaseOutputBuffer(index, false)
                        return
                    }
                    queuePolicy.outputProduced(SystemClock.elapsedRealtime())
                    outputCount++
                    val buffer = MediaCodecSurfaceBuffer(outputWidth, outputHeight) { render ->
                        synchronized(lock) {
                            if (!isCurrentCodec(decoder, codecGeneration)) {
                                false
                            } else {
                                try {
                                    val present = render &&
                                        failureReason == null &&
                                        surface() === outputSurface &&
                                        outputSurface?.surface?.isValid == true
                                    decoder.releaseOutputBuffer(index, present)
                                    if (present) presentedCount++
                                    present
                                } catch (error: Exception) {
                                    failLocked("output release", error)
                                    false
                                }
                            }
                        }
                    }
                    Triple(
                        VideoFrame(buffer, frame.rotation, frame.timestampNs),
                        (SystemClock.elapsedRealtime() - frame.queuedAtMs).toInt(),
                        callback,
                    )
                } catch (error: Exception) {
                    failLocked("output callback", error)
                    return
                }
            }
            try {
                delivery.third?.onDecodedFrame(delivery.first, delivery.second, null)
            } catch (error: Exception) {
                synchronized(lock) {
                    if (isCurrentCodec(decoder, codecGeneration)) failLocked("frame delivery", error)
                }
            } finally {
                delivery.first.release()
            }
        }

        override fun onOutputFormatChanged(decoder: MediaCodec, format: MediaFormat) {
            synchronized(lock) {
                if (!isCurrentCodec(decoder, codecGeneration)) return
                try {
                    outputWidth = croppedDimension(format, "crop-left", "crop-right", MediaFormat.KEY_WIDTH, width)
                    outputHeight = croppedDimension(format, "crop-top", "crop-bottom", MediaFormat.KEY_HEIGHT, height)
                    require(outputWidth > 0 && outputHeight > 0)
                    if (
                        hdr && !hdrOutputColorSupported(
                            format.integerOrNull(MediaFormat.KEY_COLOR_STANDARD),
                            format.integerOrNull(MediaFormat.KEY_COLOR_TRANSFER),
                        )
                    ) {
                        failLocked("HDR output color conversion")
                        return
                    }
                    decoder.setVideoScalingMode(MediaCodec.VIDEO_SCALING_MODE_SCALE_TO_FIT)
                } catch (error: Exception) {
                    failLocked("format callback", error)
                }
            }
        }

        override fun onError(decoder: MediaCodec, error: MediaCodec.CodecException) {
            synchronized(lock) {
                if (isCurrentCodec(decoder, codecGeneration)) failLocked("codec callback", error)
            }
        }
    }

    private fun isCurrentCodec(decoder: MediaCodec, codecGeneration: Int): Boolean =
        running && codec === decoder && generation == codecGeneration

    private fun failLocked(operation: String, error: Exception): VideoCodecStatus =
        failLocked("$operation ${error.javaClass.simpleName}: ${error.message.orEmpty().take(512)}")

    private fun failLocked(reason: String): VideoCodecStatus {
        if (failureReason != null) return VideoCodecStatus.ERROR
        failureReason = reason
        NativeInputDiagnostics.add(
            "surface-decoder: failure=$reason hdr=$hdr input=$inputCount output=$outputCount presented=$presentedCount",
        )
        return VideoCodecStatus.ERROR
    }

    private fun feedInputLocked(decoder: MediaCodec) {
        while (pendingFrames.isNotEmpty() && inputSlots.isNotEmpty()) {
            val index = inputSlots.removeFirst()
            val pending = pendingFrames.removeFirst()
            try {
                queueInputLocked(decoder, index, pending.buffer, pending.info)
            } finally {
                encodedBuffers.recycle(pending.buffer)
            }
        }
    }

    private fun queueInputLocked(decoder: MediaCodec, index: Int, source: ByteBuffer, info: FrameInfo) {
        val input = decoder.getInputBuffer(index) ?: error("Missing surface codec input buffer")
        input.clear()
        require(info.size <= input.remaining()) {
            "Encoded frame exceeds codec buffer bytes=${info.size} capacity=${input.remaining()}"
        }
        input.put(source.duplicate())
        nextPtsUs = maxOf(nextPtsUs + 1L, info.timestampNs / 1_000L)
        frames.append(nextPtsUs, info)
        decoder.queueInputBuffer(index, 0, info.size, nextPtsUs, 0)
        inputCount++
    }

    private fun MediaFormat.integerOrNull(key: String): Int? =
        if (containsKey(key)) getInteger(key) else null

    private fun croppedDimension(
        format: MediaFormat,
        start: String,
        end: String,
        size: String,
        fallback: Int,
    ): Int = when {
        format.containsKey(start) && format.containsKey(end) ->
            format.getInteger(end) - format.getInteger(start) + 1
        format.containsKey(size) -> format.getInteger(size)
        else -> fallback
    }

    private fun stopCodecLocked() {
        generation++
        val previous = codec
        codec = null
        outputSurface = null
        frames.clear()
        inputSlots.clear()
        pendingFrames.clear()
        encodedBuffers.clear()
        queuedBytes = 0L
        queuePolicy.reset()
        inputCount = 0
        outputCount = 0
        presentedCount = 0
        needsKeyFrame = true
        if (previous != null) {
            runCatching { previous.stop() }
            runCatching { previous.release() }
        }
    }

    override fun release(): VideoCodecStatus {
        val worker = synchronized(lock) {
            running = false
            stopCodecLocked()
            callback = null
            callbackThread.also { callbackThread = null }
        }
        worker?.quitSafely()
        if (worker != null && Thread.currentThread() !== worker) {
            worker.join(1_000L)
        }
        return if (worker?.isAlive == true && Thread.currentThread() !== worker) {
            VideoCodecStatus.TIMEOUT
        } else {
            VideoCodecStatus.OK
        }
    }

    override fun getImplementationName(): String =
        "NanaPlay-MediaCodec-${if (hdr) "HDR10" else "SDR"}-Surface"
}

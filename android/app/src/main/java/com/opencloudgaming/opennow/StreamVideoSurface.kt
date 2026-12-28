package com.opencloudgaming.opennow

import android.content.Context
import android.view.Gravity
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.widget.FrameLayout
import org.webrtc.EglBase
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoFrame
import org.webrtc.VideoSink

internal sealed interface ActiveVideoPath {
    data object WebRtcTexture : ActiveVideoPath
    data object DirectSdrSurface : ActiveVideoPath
    data object Hdr10Surface : ActiveVideoPath
    data class TextureFallback(val reason: String) : ActiveVideoPath
}

internal interface VideoOutputController {
    val activePath: ActiveVideoPath
    val supportsDirectRecording: Boolean
    val decoderTarget: DecoderSurfaceTarget?
    fun requestTextureOutput(reason: String)
    fun setRecordingSink(sink: VideoSink?)
}

internal fun aspectFitStreamSurfaceSize(
    frameWidth: Int,
    frameHeight: Int,
    containerWidth: Int,
    containerHeight: Int,
): Pair<Int, Int> {
    if (frameWidth <= 0 || frameHeight <= 0 || containerWidth <= 0 || containerHeight <= 0) {
        return containerWidth.coerceAtLeast(0) to containerHeight.coerceAtLeast(0)
    }
    val scale = minOf(
        containerWidth.toFloat() / frameWidth,
        containerHeight.toFloat() / frameHeight,
    )
    return (frameWidth * scale).toInt().coerceIn(1, containerWidth) to
        (frameHeight * scale).toInt().coerceIn(1, containerHeight)
}

/**
 * Single-sink video surface container that keeps MediaCodec direct output and WebRTC EGL
 * rendering on separate [SurfaceView] producers so they never share an IGraphicBufferProducer.
 *
 * Named [StreamVideoSurfaceView] to avoid colliding with the Compose `StreamVideoSurface` helper.
 */
internal class StreamVideoSurfaceView(
    context: Context,
    private val hdr: Boolean,
    preferDirectSdr: Boolean = false,
) : FrameLayout(context), VideoSink, VideoOutputController {

    private val sdr: SurfaceViewRenderer? = if (hdr) null else SurfaceViewRenderer(context)
    private val direct: SurfaceView? = if (hdr || preferDirectSdr) SurfaceView(context) else null
    private val surfaces = listOfNotNull(direct, sdr)

    @Volatile
    private var textureRequired = !preferDirectSdr

    @Volatile
    private var fallbackReason: String? = null

    @Volatile
    internal var acceptingFrames = true
        private set

    private var released = false

    @Volatile
    override var decoderTarget: DecoderSurfaceTarget? = null
        private set

    private var events: RendererCommon.RendererEvents? = null

    @Volatile
    private var decodedSize: Pair<Int, Int>? = null

    private var firstFrame = true

    @Volatile
    private var recordingSink: VideoSink? = null

    internal val prefersDirectSdr: Boolean
        get() = !hdr && direct != null && !textureRequired && acceptingFrames

    internal val activeSurfaceView: SurfaceView
        get() = if (hdr || prefersDirectSdr) direct!! else sdr!!

    val holder: SurfaceHolder
        get() = activeSurfaceView.holder

    override val activePath: ActiveVideoPath
        get() = when {
            hdr -> ActiveVideoPath.Hdr10Surface
            prefersDirectSdr -> ActiveVideoPath.DirectSdrSurface
            fallbackReason != null -> ActiveVideoPath.TextureFallback(fallbackReason!!)
            else -> ActiveVideoPath.WebRtcTexture
        }

    override val supportsDirectRecording: Boolean
        get() = sdr != null

    init {
        clipChildren = false
        clipToPadding = false
        surfaces.forEach { child ->
            child.visibility = if (child === activeSurfaceView) VISIBLE else GONE
            addView(child, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, Gravity.CENTER))
        }
        direct?.holder?.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                decoderTarget = when {
                    !acceptingFrames || (!hdr && !prefersDirectSdr) -> null
                    hdr && StreamHdr.displayProfile(context) == null -> null
                    else -> DecoderSurfaceTarget(holder.surface)
                }
                if (hdr && acceptingFrames && decoderTarget == null) {
                    NativeInputDiagnostics.add("HDR surface unavailable: display no longer supports HDR10")
                }
            }

            override fun surfaceDestroyed(holder: SurfaceHolder) {
                decoderTarget = null
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit
        })
    }

    fun init(
        eglContext: EglBase.Context,
        events: RendererCommon.RendererEvents,
        configAttributes: IntArray,
        drawer: RendererCommon.GlDrawer?,
    ) {
        this.events = events
        val target = sdr ?: return
        val glDrawer = drawer ?: return
        target.init(
            eglContext,
            object : RendererCommon.RendererEvents {
                override fun onFirstFrameRendered() {
                    if (acceptingFrames) events.onFirstFrameRendered()
                }

                override fun onFrameResolutionChanged(width: Int, height: Int, rotation: Int) {
                    if (!acceptingFrames) return
                    val quarterTurns = ((rotation % 360) + 360) % 360
                    val rotatedWidth = if (quarterTurns == 90 || quarterTurns == 270) height else width
                    val rotatedHeight = if (quarterTurns == 90 || quarterTurns == 270) width else height
                    publishSize(rotatedWidth, rotatedHeight)
                    events.onFrameResolutionChanged(width, height, rotation)
                }
            },
            configAttributes,
            glDrawer,
        )
    }

    internal fun addSurfaceCallback(callback: SurfaceHolder.Callback) {
        surfaces.forEach { it.holder.addCallback(callback) }
    }

    internal fun removeSurfaceCallback(callback: SurfaceHolder.Callback) {
        surfaces.forEach { it.holder.removeCallback(callback) }
    }

    override fun setRecordingSink(sink: VideoSink?) {
        if (sink != null) {
            requestTextureOutput("recording needs texture frames")
        }
        recordingSink = sink
    }

    override fun requestTextureOutput(reason: String) {
        if (hdr || !acceptingFrames || textureRequired) return
        textureRequired = true
        fallbackReason = reason
        decoderTarget = null
        NativeInputDiagnostics.add("surface-fallback: switched to EGL textures reason=$reason")
        post {
            if (acceptingFrames) {
                direct?.visibility = GONE
                sdr?.visibility = VISIBLE
                requestLayout()
            }
        }
    }

    private fun publishSize(width: Int, height: Int): Boolean {
        val previous = decodedSize
        if (width <= 0 || height <= 0 || (previous?.first == width && previous.second == height)) {
            return false
        }
        decodedSize = width to height
        post {
            sdr?.requestLayout()
            requestLayout()
        }
        return true
    }

    override fun onFrame(frame: VideoFrame) {
        if (!acceptingFrames) return
        val opaque = frame.buffer as? MediaCodecSurfaceBuffer
        if (opaque != null) {
            if ((!hdr && !prefersDirectSdr) || !opaque.present()) return
            if (publishSize(frame.rotatedWidth, frame.rotatedHeight)) {
                events?.onFrameResolutionChanged(frame.rotatedWidth, frame.rotatedHeight, 0)
            }
            if (firstFrame) {
                firstFrame = false
                events?.onFirstFrameRendered()
            }
        } else if (sdr != null) {
            if (prefersDirectSdr) {
                requestTextureOutput("decoder produced texture frames")
            }
            publishSize(frame.rotatedWidth, frame.rotatedHeight)
            recordingSink?.onFrame(frame)
            sdr.onFrame(frame)
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val frame = decodedSize
        val (videoWidth, videoHeight) = aspectFitStreamSurfaceSize(
            frameWidth = frame?.first ?: 0,
            frameHeight = frame?.second ?: 0,
            containerWidth = width,
            containerHeight = height,
        )
        val x = (width - videoWidth) / 2
        val y = (height - videoHeight) / 2
        surfaces.forEach { surface ->
            surface.layout(x, y, x + videoWidth, y + videoHeight)
        }
    }

    fun setEnableHardwareScaler(enabled: Boolean) {
        sdr?.setEnableHardwareScaler(enabled)
    }

    fun setMirror(mirror: Boolean) {
        sdr?.setMirror(mirror)
    }

    fun setScalingType(type: RendererCommon.ScalingType) {
        sdr?.setScalingType(type)
    }

    internal fun prepareForRelease() {
        acceptingFrames = false
        recordingSink = null
        decoderTarget = null
        alpha = 0f
    }

    internal fun release() {
        if (released) return
        released = true
        sdr?.release()
        post { visibility = GONE }
    }
}

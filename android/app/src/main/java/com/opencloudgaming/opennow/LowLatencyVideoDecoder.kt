package com.opencloudgaming.opennow

import android.media.MediaFormat
import android.os.Build
import android.util.Log
import org.webrtc.EncodedImage
import org.webrtc.OpenNowMediaCodecTuning
import org.webrtc.VideoCodecStatus
import org.webrtc.VideoDecoder
import org.webrtc.VideoFrame
import java.lang.reflect.Field
import java.util.Locale

private const val ALLWINNER_HEVC_DECODER = "OMX.allwinner.video.decoder.hevc"
private const val HD_WIDTH = 1280
private const val HD_HEIGHT = 720
private const val ALLWINNER_PADDED_HD_HEIGHT = 736

internal fun allwinnerHevcNeeds720pCrop(
    width: Int?,
    height: Int?,
    sliceHeight: Int?,
    cropLeft: Int?,
    cropTop: Int?,
    cropRight: Int?,
    cropBottom: Int?,
): Boolean =
    width == HD_WIDTH &&
        height == ALLWINNER_PADDED_HD_HEIGHT &&
        sliceHeight == height &&
        cropLeft == 0 &&
        cropTop == 0 &&
        cropRight == HD_WIDTH - 1 &&
        cropBottom == height - 1

class LowLatencyVideoDecoder(
    private val delegate: VideoDecoder,
    private val requestedFps: Int,
    private val lowLatencyEnabled: Boolean,
    private val tuningEnabled: Boolean = true,
) : VideoDecoder {

    @Volatile private var patched = false
    private val allwinnerHevc = runCatching {
        delegate.implementationName.equals(ALLWINNER_HEVC_DECODER, ignoreCase = true)
    }.getOrDefault(false)
    @Volatile private var allwinnerConfiguredFor720p = false
    @Volatile private var allwinnerOutputIsPadded = false

    override fun initDecode(settings: VideoDecoder.Settings?, decodeCallback: VideoDecoder.Callback?): VideoCodecStatus {
        NativeInputDiagnostics.add(
            "MediaCodecVideoDecoder initDecode delegate=${delegate.javaClass.name} " +
                "requestedFps=$requestedFps lowLatency=$lowLatencyEnabled",
        )
        patchMediaCodecWrapperFactory()
        val callback = if (allwinnerHevc && decodeCallback != null) {
            VideoDecoder.Callback { frame, decodeTimeMs, qp ->
                val buffer = frame.buffer
                if (allwinnerOutputIsPadded &&
                    buffer is VideoFrame.TextureBuffer &&
                    buffer.width == HD_WIDTH &&
                    buffer.height == ALLWINNER_PADDED_HD_HEIGHT
                ) {
                    val visible = VideoFrame(
                        buffer.cropAndScale(0, 0, HD_WIDTH, HD_HEIGHT, HD_WIDTH, HD_HEIGHT),
                        frame.rotation,
                        frame.timestampNs,
                    )
                    try {
                        decodeCallback.onDecodedFrame(visible, decodeTimeMs, qp)
                    } finally {
                        visible.release()
                    }
                } else {
                    decodeCallback.onDecodedFrame(frame, decodeTimeMs, qp)
                }
            }
        } else {
            decodeCallback
        }
        return delegate.initDecode(settings, callback)
    }

    override fun release(): VideoCodecStatus {
        return delegate.release()
    }

    override fun decode(frame: EncodedImage?, info: VideoDecoder.DecodeInfo?): VideoCodecStatus {
        return delegate.decode(frame, info)
    }

    override fun getImplementationName(): String {
        val suffix = if (lowLatencyEnabled) "low-latency" else "performance"
        return delegate.implementationName + "+opennow-$suffix"
    }

    private fun patchMediaCodecWrapperFactory() {
        if (patched) {
            return
        }

        try {
            val factoryField = findMediaCodecWrapperFactoryField(delegate.javaClass)
            if (factoryField == null) {
                val msg = "MediaCodecWrapperFactory field not found on ${delegate.javaClass.name}"
                Log.w(TAG, msg)
                NativeInputDiagnostics.add("LowLatencyVideoDecoder: $msg")
                // Terminal for this delegate class: retrying won't help.
                patched = true
                return
            }

            factoryField.isAccessible = true
            val originalFactory = factoryField.get(delegate)
            if (originalFactory == null) {
                val msg = "MediaCodecWrapperFactory is null on ${delegate.javaClass.name}"
                Log.w(TAG, msg)
                NativeInputDiagnostics.add("LowLatencyVideoDecoder: $msg")
                // Terminal for this instance: retrying won't help.
                patched = true
                return
            }

            val wrappedFactory = OpenNowMediaCodecTuning.wrapFactory(
                originalFactory,
                object : OpenNowMediaCodecTuning.Tuning {
                    override fun selectCodecName(originalName: String): String {
                        val selected = if (tuningEnabled && lowLatencyEnabled && originalName.isNotEmpty()) {
                            getLowLatencyCodecNameIfApplicable(originalName)
                        } else {
                            originalName
                        }
                        NativeInputDiagnostics.add("LowLatencyVideoDecoder: createByCodecName codecName=$selected tuning=$tuningEnabled")
                        return selected
                    }

                    override fun configure(codecName: String, format: MediaFormat) {
                        if (allwinnerHevc) {
                            allwinnerOutputIsPadded = false
                            allwinnerConfiguredFor720p = format.intOrNull(MediaFormat.KEY_WIDTH) == HD_WIDTH &&
                                format.intOrNull(MediaFormat.KEY_HEIGHT) == HD_HEIGHT
                        }
                        if (!tuningEnabled) {
                            NativeInputDiagnostics.add(
                                "MediaCodecVideoDecoder: configure untuned codec=$codecName format=$format",
                            )
                            return
                        }
                        NativeInputDiagnostics.add(
                            "MediaCodecVideoDecoder: configure codec=$codecName requestedFps=$requestedFps " +
                                "lowLatency=$lowLatencyEnabled before=$format",
                        )
                        applyStreamFormat(format, codecName, requestedFps, lowLatencyEnabled)
                        NativeInputDiagnostics.add("MediaCodecVideoDecoder: configured format=$format")
                    }

                    override fun started(codecName: String, parameters: OpenNowMediaCodecTuning.ParameterSetter) {
                        if (tuningEnabled && lowLatencyEnabled) {
                            NativeInputDiagnostics.add("LowLatencyVideoDecoder: started codec=$codecName")
                            applyStreamParameters(parameters, codecName)
                        }
                    }

                    override fun initializationFailed(codecName: String, phase: String, error: RuntimeException) {
                        Log.w(TAG, "LowLatencyVideoDecoder: $phase failed for codec=$codecName: ${error.message}")
                        NativeInputDiagnostics.add("LowLatencyVideoDecoder: $phase failed codec=$codecName error=${error.message}")
                    }

                    override fun initializationCleanupFailed(codecName: String, error: RuntimeException) {
                        Log.w(TAG, "LowLatencyVideoDecoder: cleanup failed for codec=$codecName: ${error.message}")
                        NativeInputDiagnostics.add("LowLatencyVideoDecoder: cleanup failed codec=$codecName error=${error.message}")
                    }

                    override fun outputFormat(codecName: String, format: MediaFormat) {
                        if (allwinnerHevc) {
                            // Allwinner HEVC reports the 736px aligned slice as the visible 720p image.
                            allwinnerOutputIsPadded = allwinnerConfiguredFor720p && allwinnerHevcNeeds720pCrop(
                                width = format.intOrNull(MediaFormat.KEY_WIDTH),
                                height = format.intOrNull(MediaFormat.KEY_HEIGHT),
                                sliceHeight = format.intOrNull("slice-height"),
                                cropLeft = format.intOrNull("crop-left"),
                                cropTop = format.intOrNull("crop-top"),
                                cropRight = format.intOrNull("crop-right"),
                                cropBottom = format.intOrNull("crop-bottom"),
                            )
                        }
                    }
                },
            )
            factoryField.set(delegate, wrappedFactory)
            // Only mark patched after the patch actually landed, so a
            // transient reflection failure can be retried on the next init.
            patched = true
            val msg = "Successfully installed typed MediaCodec wrapper on ${delegate.javaClass.name}"
            Log.i(TAG, msg)
            NativeInputDiagnostics.add("LowLatencyVideoDecoder: $msg")
        } catch (tr: Throwable) {
            val msg = "Failed to install low latency MediaCodec wrapper: ${tr.message}"
            Log.w(TAG, msg, tr)
            NativeInputDiagnostics.add("LowLatencyVideoDecoder: $msg")
        }
    }

    private fun findMediaCodecWrapperFactoryField(clazz: Class<*>?): Field? {
        var current = clazz
        while (current != null) {
            for (field in current.declaredFields) {
                if ("org.webrtc.MediaCodecWrapperFactory" == field.type.name ||
                    field.name.lowercase(Locale.US).contains("mediacodecwrapperfactory")
                ) {
                    return field
                }
            }
            current = current.superclass
        }
        return null
    }

    companion object {
        private fun MediaFormat.intOrNull(key: String): Int? =
            if (containsKey(key)) runCatching { getInteger(key) }.getOrNull() else null

        private const val TAG = "LowLatencyDecoder"

        /**
         * Cache for [findMediaTekLowLatencySibling]: enumerating MediaCodecList involves
         * binder IPC and can take >1s on low-end devices. It used to run on
         * the decoder thread in the critical path to the first frame.
         */
        private val lowLatencySiblingCache = java.util.concurrent.ConcurrentHashMap<String, String>()

        internal fun applyStreamFormat(
            format: MediaFormat,
            codecName: String,
            requestedFps: Int,
            lowLatencyEnabled: Boolean,
        ) {
            applyDecoderPerformanceFormat(format, requestedFps, lowLatencyEnabled)
            if (lowLatencyEnabled) applyLowLatencyFormat(format, codecName, requestedFps)
        }

        internal fun applyStreamParameters(
            parameters: OpenNowMediaCodecTuning.ParameterSetter,
            codecName: String,
        ) {
            applyLowLatencyParameters(parameters, codecName)
        }

        internal fun argon2OperatingRate(requestedFps: Int): Int =
            requestedFps.coerceIn(60, 120)

        private fun applyDecoderPerformanceFormat(
            format: MediaFormat,
            requestedFps: Int,
            lowLatencyEnabled: Boolean,
        ) {
            val exactTargetFps = mediaCodecPerformanceTargetFps(requestedFps)
            if (exactTargetFps != null) {
                putInt(format, MediaFormat.KEY_FRAME_RATE, exactTargetFps)
            }
            // F-19: skip when low-latency is on — applyLowLatencyFormat sets
            // priority/operating-rate itself; keeping both was a duplicate.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && exactTargetFps != null && !lowLatencyEnabled) {
                putInt(format, MediaFormat.KEY_PRIORITY, 0)
                putInt(format, MediaFormat.KEY_OPERATING_RATE, exactTargetFps)
            }
        }

        private fun applyLowLatencyFormat(format: MediaFormat, codecName: String, requestedFps: Int) {
            putInt(format, "low-latency", 1)

            val normalizedCodecName = codecName.lowercase(Locale.US)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                putInt(format, "priority", 0)
                // Argon-2: cap operating-rate to a sane FPS for ALL decoders. 0x7FFF
                // (32767) forces budget chipsets (e.g. Unisoc) to maximum clock,
                // causing overheat and video stutter on low-end devices.
                putInt(format, "operating-rate", argon2OperatingRate(requestedFps))
            }
            putInt(format, "allow-frame-drop", 1)
            putInt(format, "vdec-lowlatency", 1)
            putInt(format, "vendor.low-latency.enable", 1)

            if (isQualcommDecoder(normalizedCodecName)) {
                putInt(format, "vendor.qti-ext-dec-picture-order.enable", 1)
                putInt(format, "vendor.qti-ext-dec-low-latency.enable", 1)
                putInt(format, "vendor.rtc-ext-dec-low-latency.enable", 1)
            }

            if (isHiSiliconDecoder(normalizedCodecName)) {
                putInt(format, "vendor.hisi-ext-low-latency-video-dec.video-scene-for-low-latency-req", 1)
                putInt(format, "vendor.hisi-ext-low-latency-video-dec.video-scene-for-low-latency-rdy", -1)
            }

            if (isMediaTekDecoder(normalizedCodecName)) {
                putInt(format, "vendor.mtk-dec-low-latency", 1)
                putInt(format, "vendor.mtk-dec-lowlatency", 1)
                putInt(format, "vendor.mtk-ext-dec-low-latency.enable", 1)
                putInt(format, "vendor.mtk-ext-dec-lowlatency.enable", 1)
                putInt(format, "vendor.mtk-vdec-lowlatency", 1)
                putInt(format, "vendor.mtk-vdec-low-latency", 1)
                putInt(format, "vendor.mtk.vdec.lowlatency", 1)
                putInt(format, "vendor.mtk.vdec.low-latency", 1)
                putInt(format, "vendor.mtk.dec.lowlatency", 1)
                putInt(format, "vendor.mtk.dec.low-latency", 1)
                putInt(format, "vendor.mtk.ext.dec.lowlatency.enable", 1)
            }

            Log.i(TAG, "Applied low latency decoder format for codec=$codecName")
        }

        private fun isQualcommDecoder(codecName: String): Boolean {
            return codecName.contains("qcom") || codecName.contains("qti")
        }

        private fun isHiSiliconDecoder(codecName: String): Boolean {
            val hardware = (Build.HARDWARE ?: "").lowercase(Locale.US)
            val board = (Build.BOARD ?: "").lowercase(Locale.US)
            val manufacturer = (Build.MANUFACTURER ?: "").lowercase(Locale.US)
            return codecName.contains("hisi") ||
                    codecName.contains("kirin") ||
                    hardware.contains("hisi") ||
                    hardware.contains("kirin") ||
                    board.contains("hisi") ||
                    board.contains("kirin") ||
                    manufacturer.contains("huawei")
        }

        private fun isMediaTekDecoder(codecName: String): Boolean {
            val hardware = (Build.HARDWARE ?: "").lowercase(Locale.US)
            val board = (Build.BOARD ?: "").lowercase(Locale.US)
            val manufacturer = (Build.MANUFACTURER ?: "").lowercase(Locale.US)
            return codecName.contains("mtk") ||
                    codecName.contains("mediatek") ||
                    hardware.contains("mtk") ||
                    hardware.contains("mediatek") ||
                    board.contains("mtk") ||
                    board.contains("mediatek") ||
                    manufacturer.contains("mediatek")
        }

        internal fun getLowLatencyCodecNameIfApplicable(codecName: String): String {
            val normalized = codecName.lowercase(Locale.US)
            if (!normalized.startsWith("c2.mtk.") || !normalized.endsWith(".decoder")) {
                return codecName
            }
            return lowLatencySiblingCache.getOrPut(normalized) {
                findSafeMediaTekLowLatencySibling(codecName) ?: codecName
            }
        }

        private fun findSafeMediaTekLowLatencySibling(baseName: String): String? {
            val expectedSibling = "$baseName.lowlatency"
            return try {
                val list = android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS)
                val baseInfo = list.codecInfos.firstOrNull {
                    !it.isEncoder && it.name.equals(baseName, ignoreCase = true)
                }
                val requiredMime = baseInfo?.supportedTypes?.firstOrNull { it.startsWith("video/", ignoreCase = true) }
                val candidate = list.codecInfos.firstOrNull { info ->
                    isSafeMediaTekLowLatencySibling(
                        baseName = baseName,
                        candidateName = info.name,
                        isEncoder = info.isEncoder,
                        hardwareAllowed = CodecProbe.isOpenNowHardwareDecoderAllowed(info),
                        supportedMimeTypes = info.supportedTypes,
                        requiredMime = requiredMime,
                    )
                } ?: return null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && requiredMime != null) {
                    val caps = runCatching { candidate.getCapabilitiesForType(requiredMime) }.getOrNull()
                    val supportsLowLatency = caps?.isFeatureSupported(
                        android.media.MediaCodecInfo.CodecCapabilities.FEATURE_LowLatency,
                    ) ?: false
                    if (!supportsLowLatency) {
                        Log.i(TAG, "Skipping $expectedSibling: FEATURE_LowLatency not reported for $requiredMime")
                        return null
                    }
                }
                Log.i(TAG, "LowLatencyVideoDecoder: Found MediaTek low latency variant: ${candidate.name}")
                candidate.name
            } catch (tr: Throwable) {
                Log.w(TAG, "Failed to resolve MediaTek low-latency sibling for $baseName", tr)
                null
            }
        }

        private fun putInt(format: MediaFormat, key: String, value: Int) {
            try {
                format.setInteger(key, value)
            } catch (tr: Throwable) {
                Log.w(TAG, "Failed to set MediaFormat key $key", tr)
            }
        }

        private fun applyLowLatencyParameters(
            parameters: OpenNowMediaCodecTuning.ParameterSetter,
            codecName: String,
        ) {
            try {
                val bundle = android.os.Bundle()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    bundle.putInt(android.media.MediaCodec.PARAMETER_KEY_LOW_LATENCY, 1)
                }
                // Vendor MTK keys are only meaningful on MediaTek decoders;
                // don't spray them at Qualcomm/Exynos/HiSilicon codecs.
                if (isMediaTekDecoder(codecName.lowercase(Locale.US))) {
                    bundle.putInt("vendor.mtk-dec-low-latency", 1)
                    bundle.putInt("vendor.mtk-dec-lowlatency", 1)
                    bundle.putInt("vendor.mtk-ext-dec-low-latency.enable", 1)
                    bundle.putInt("vendor.mtk-ext-dec-lowlatency.enable", 1)
                    bundle.putInt("vendor.mtk-vdec-lowlatency", 1)
                    bundle.putInt("vendor.mtk-vdec-low-latency", 1)
                    bundle.putInt("vendor.mtk.vdec.lowlatency", 1)
                    bundle.putInt("vendor.mtk.vdec.low-latency", 1)
                    bundle.putInt("vendor.mtk.dec.lowlatency", 1)
                    bundle.putInt("vendor.mtk.dec.low-latency", 1)
                    bundle.putInt("vendor.mtk.ext.dec.lowlatency.enable", 1)
                }

                parameters.setParameters(bundle)
                Log.i(TAG, "LowLatencyVideoDecoder: Successfully set MediaCodec parameters: $bundle")
                NativeInputDiagnostics.add("LowLatencyVideoDecoder: Successfully set MediaCodec parameters: $bundle")
            } catch (tr: Throwable) {
                Log.w(TAG, "Failed to apply dynamic MediaCodec parameters", tr)
                NativeInputDiagnostics.add("LowLatencyVideoDecoder: Failed to apply dynamic MediaCodec parameters: ${tr.message}")
            }
        }
    }
}

/**
 * Tries a tuned [LowLatencyVideoDecoder] first; if its [initDecode] fails
 * (e.g. the device rejects the low-latency MediaFormat tuning in configure()),
 * releases it and retries with a freshly created untuned decoder, so video
 * doesn't die permanently on strict devices.
 *
 * WebRTC has no factory-level retry: a failed initDecode would otherwise
 * leave the video track dead for the whole session.
 */
internal class FallbackVideoDecoder(
    private val createPrimary: () -> VideoDecoder?,
    private val createFallback: () -> VideoDecoder?,
    private val codecLabel: String,
    private val onTuningRejected: (() -> Unit)? = null,
) : VideoDecoder {

    @Volatile
    private var active: VideoDecoder? = null

    @Volatile
    private var usingFallback = false

    override fun initDecode(settings: VideoDecoder.Settings?, decodeCallback: VideoDecoder.Callback?): VideoCodecStatus {
        val primary = createPrimary()
        if (primary != null) {
            val status = runCatching { primary.initDecode(settings, decodeCallback) }
                .getOrElse { VideoCodecStatus.ERROR }
            if (status == VideoCodecStatus.OK) {
                active = primary
                return VideoCodecStatus.OK
            }
            runCatching { primary.release() }
            onTuningRejected?.invoke()
            runCatching {
                Log.w(TAG, "Tuned decoder initDecode failed for $codecLabel; falling back to untuned decoder")
            }
            runCatching {
                NativeInputDiagnostics.add(
                    "FallbackVideoDecoder: tuned initDecode failed for $codecLabel, using untuned fallback",
                )
            }
        }
        val fallback = createFallback()
        if (fallback == null) {
            runCatching {
                NativeInputDiagnostics.add("FallbackVideoDecoder: no fallback decoder available for $codecLabel")
            }
            return VideoCodecStatus.ERROR
        }
        val status = runCatching { fallback.initDecode(settings, decodeCallback) }
            .getOrElse { VideoCodecStatus.ERROR }
        if (status == VideoCodecStatus.OK) {
            active = fallback
            usingFallback = true
        } else {
            runCatching { fallback.release() }
        }
        return status
    }

    override fun release(): VideoCodecStatus {
        val decoder = active
        active = null
        return decoder?.release() ?: VideoCodecStatus.OK
    }

    override fun decode(frame: EncodedImage?, info: VideoDecoder.DecodeInfo?): VideoCodecStatus {
        return active?.decode(frame, info) ?: VideoCodecStatus.ERROR
    }

    override fun getImplementationName(): String {
        val base = active?.implementationName ?: "fallback-pending"
        return if (usingFallback) "$base+untuned-fallback" else base
    }

    companion object {
        private const val TAG = "FallbackVideoDecoder"
    }
}

internal fun mediaCodecPerformanceTargetFps(requestedFps: Int): Int? =
    requestedFps.takeIf { it >= 60 }

internal fun isSafeMediaTekLowLatencySibling(
    baseName: String,
    candidateName: String,
    isEncoder: Boolean,
    hardwareAllowed: Boolean,
    supportedMimeTypes: Array<String>,
    requiredMime: String?,
): Boolean {
    if (isEncoder || !hardwareAllowed) return false
    val normalizedBase = baseName.lowercase(Locale.US)
    if (!normalizedBase.startsWith("c2.mtk.") || !normalizedBase.endsWith(".decoder")) return false
    if (!candidateName.equals("$baseName.lowlatency", ignoreCase = true)) return false
    if (requiredMime != null && supportedMimeTypes.none { it.equals(requiredMime, ignoreCase = true) }) {
        return false
    }
    return true
}

internal fun shouldUseMediaCodecDecoderTuning(
    selectedDecoder: VideoDecoder?,
    approvedHardwareDecoder: VideoDecoder?,
    requestedFps: Int,
    lowLatencyEnabled: Boolean,
): Boolean =
    selectedDecoder != null &&
        selectedDecoder === approvedHardwareDecoder &&
        (lowLatencyEnabled || mediaCodecPerformanceTargetFps(requestedFps) != null)

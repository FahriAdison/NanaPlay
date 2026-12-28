package com.opencloudgaming.opennow

import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build

/**
 * Known direct-surface offset quirk on Vivo Y56 running Android 15.
 * Keeps the user's persisted output choice intact while routing affected profiles to GL texture.
 */
internal fun needsVivoY56TextureOutput(
    settings: StreamSettings,
    manufacturer: String = Build.MANUFACTURER.orEmpty(),
    model: String = Build.MODEL.orEmpty(),
    device: String = Build.DEVICE.orEmpty(),
    sdk: Int = Build.VERSION.SDK_INT,
): Boolean = sdk == 35 && manufacturer.equals("vivo", ignoreCase = true) &&
    (model.equals("V2311", ignoreCase = true) || device.equals("V2225", ignoreCase = true)) &&
    (settings.codec == VideoCodec.H264 || settings.codec == VideoCodec.H265) &&
    when (streamResolutionPixels(settings)) {
        1920 to 1080 -> true
        1280 to 720 -> settings.codec == VideoCodec.H265
        else -> false
    }

/**
 * Direct SDR surface rollout policy.
 *
 * In v1.4.0, [StreamVideoOutput.Default] resolves to [StreamVideoOutput.WebRtcTexture] so
 * Direct Surface SDR is safely opt-in during initial rollout. API < 26, HDR10, 10-bit SDR,
 * active sharpening shaders, and known quirk devices stay on texture GL.
 */
internal fun shouldPreferDirectSdrSurface(
    settings: StreamSettings,
    sdkInt: Int = Build.VERSION.SDK_INT,
    needsTextureOutput: Boolean = needsVivoY56TextureOutput(settings),
): Boolean {
    if (sdkInt < Build.VERSION_CODES.O) return false
    val output = settings.videoOutput
    return output == StreamVideoOutput.MediaCodecSurface &&
        !needsTextureOutput &&
        !settings.hdrEnabled &&
        !settings.usesTenBitStreamProfile() &&
        !streamSharpnessShaderActive(
            streamSharpnessShaderStrength(settings.streamSharpeningEnabled, settings.streamSharpeningAmount),
        )
}

internal fun supportedSurfaceDecoder(
    base: String,
    preferred: String,
    supports: (String) -> Boolean,
): String? = when {
    supports(preferred) -> preferred
    preferred != base && supports(base) -> base
    else -> null
}

internal fun VideoCodec.surfaceMimeType(): String = when (this) {
    VideoCodec.H264 -> "video/avc"
    VideoCodec.H265 -> "video/hevc"
    VideoCodec.AV1 -> "video/av01"
}

internal fun sdrSurfaceDecoderConfiguration(
    codec: VideoCodec,
    approvedDecoderName: String,
    width: Int,
    height: Int,
    fps: Int,
    tunePerformance: Boolean,
    lowLatency: Boolean,
): SurfaceDecoderConfiguration? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || width <= 0 || height <= 0 || fps <= 0) {
        return null
    }
    val mime = codec.surfaceMimeType()
    val preferredName = if (lowLatency) {
        LowLatencyVideoDecoder.getLowLatencyCodecNameIfApplicable(approvedDecoderName)
    } else {
        approvedDecoderName
    }
    val infos = runCatching { MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos }.getOrNull()
        ?: return null
    fun supports(name: String): Boolean = runCatching {
        val info = infos.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: return@runCatching false
        !info.isEncoder && CodecProbe.isOpenNowHardwareDecoderAllowed(info) &&
            info.getCapabilitiesForType(mime).videoCapabilities?.areSizeAndRateSupported(
                width,
                height,
                fps.toDouble(),
            ) == true
    }.getOrDefault(false)
    val selectedName = supportedSurfaceDecoder(approvedDecoderName, preferredName, ::supports)
        ?: return null
    val format = MediaFormat.createVideoFormat(mime, width, height).apply {
        setInteger(MediaFormat.KEY_FRAME_RATE, fps)
        if (tunePerformance) {
            LowLatencyVideoDecoder.applyStreamFormat(this, selectedName, fps, lowLatency)
        }
    }
    return SurfaceDecoderConfiguration(selectedName, format) { decoder ->
        if (lowLatency) {
            LowLatencyVideoDecoder.applyStreamParameters(
                { params -> decoder.setParameters(params) },
                selectedName,
            )
        }
    }
}

internal fun hdrSurfaceDecoder(
    fps: Int,
    surface: () -> DecoderSurfaceTarget?,
    maxQueuedBytes: Long = SurfaceDecoderQueuePolicy.MAX_QUEUED_BYTES,
): MediaCodecSurfaceVideoDecoder =
    MediaCodecSurfaceVideoDecoder(
        fps = fps,
        surface = surface,
        hdr = true,
        maxQueuedBytes = maxQueuedBytes,
    ) { width, height, rate ->
        StreamHdr.decoderName(width, height, rate)?.let { name ->
            SurfaceDecoderConfiguration(name, StreamHdr.format(width, height, rate))
        }
    }

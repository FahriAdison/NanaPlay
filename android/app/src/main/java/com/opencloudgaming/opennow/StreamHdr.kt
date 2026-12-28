package com.opencloudgaming.opennow

import android.content.Context
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build
import android.view.Display
import android.view.WindowManager

internal fun validateHdrDisplayProfile(max: Float, min: Float, average: Float): HdrDisplayProfile? {
    // Unknown luminance is reported as -1; reject rather than advertising a fake 1000-nit display.
    if (
        !max.isFinite() || max <= 0f ||
        !min.isFinite() || min < 0f || min >= max ||
        !average.isFinite() || average <= 0f || average > max
    ) {
        return null
    }
    return HdrDisplayProfile(
        maxLuminance = max,
        minLuminance = min,
        maxAverageLuminance = average,
    )
}

internal fun hdrHevcProfilesForSdk(sdkInt: Int): Set<Int> {
    if (sdkInt < Build.VERSION_CODES.N) return emptySet()
    return buildSet {
        add(MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10)
        add(MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10)
        if (sdkInt >= Build.VERSION_CODES.Q) {
            add(MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10Plus)
        }
    }
}

internal fun hdrAvailableForAndroidProfile(
    settings: StreamSettings,
    sdkInt: Int = Build.VERSION.SDK_INT,
): Boolean {
    if (sdkInt < Build.VERSION_CODES.O) return false
    if (settings.codec != VideoCodec.H265) return false
    if (settings.fps !in 30..60) return false
    val (width, height) = streamResolutionPixels(settings)
    return width in 1..3840 && height in 1..2160
}

/** Missing keys retain configured PQ/BT.2020 values; explicit SDR conversion is rejected. */
internal fun hdrOutputColorSupported(standard: Int?, transfer: Int?): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return false
    return (standard == null || standard == MediaFormat.COLOR_STANDARD_BT2020) &&
        (transfer == null || transfer == MediaFormat.COLOR_TRANSFER_ST2084)
}

internal fun hdrOutputColorValuesSupported(
    standard: Int?,
    transfer: Int?,
    bt2020Value: Int,
    st2084Value: Int,
): Boolean =
    (standard == null || standard == bt2020Value) &&
        (transfer == null || transfer == st2084Value)

internal object StreamHdr {
    @Suppress("DEPRECATION")
    fun displayProfile(context: Context): HdrDisplayProfile? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        val display = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { context.display }.getOrNull()
        } else {
            null
        }) ?: (context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay
        val capabilities = display?.hdrCapabilities ?: return null
        if (Display.HdrCapabilities.HDR_TYPE_HDR10 !in capabilities.supportedHdrTypes) return null
        return validateHdrDisplayProfile(
            max = capabilities.desiredMaxLuminance,
            min = capabilities.desiredMinLuminance,
            average = capabilities.desiredMaxAverageLuminance,
        )
    }

    fun decoderName(width: Int, height: Int, fps: Int): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        val profiles = hdrHevcProfilesForSdk(Build.VERSION.SDK_INT)
        return runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.firstOrNull { info ->
                !info.isEncoder && CodecProbe.isOpenNowHardwareDecoderAllowed(info) &&
                    runCatching {
                        val caps = info.getCapabilitiesForType("video/hevc")
                        caps.profileLevels.any { it.profile in profiles } &&
                            caps.videoCapabilities?.areSizeAndRateSupported(width, height, fps.toDouble()) == true
                    }.getOrDefault(false)
            }?.name
        }.getOrNull()
    }

    fun format(width: Int, height: Int, fps: Int): MediaFormat {
        check(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) { "HDR10 requires API 26+" }
        return MediaFormat.createVideoFormat("video/hevc", width, height).apply {
            setInteger(MediaFormat.KEY_PROFILE, MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10)
            setInteger(MediaFormat.KEY_COLOR_STANDARD, MediaFormat.COLOR_STANDARD_BT2020)
            setInteger(MediaFormat.KEY_COLOR_TRANSFER, MediaFormat.COLOR_TRANSFER_ST2084)
            setInteger(MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_LIMITED)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
        }
    }
}

internal fun StreamSettings.withoutHdrTransport(): StreamSettings =
    copy(
        hdrEnabled = false,
        hdrDisplay = null,
        colorQuality = if (colorQuality.isTenBit()) ColorQuality.EightBit420 else colorQuality,
    )

internal fun StreamSettings.withHdrDeviceSupport(context: Context): StreamSettings {
    if (!hdrEnabled) return copy(hdrDisplay = null)
    if (!hdrAvailableForAndroidProfile(this)) return withoutHdrTransport()
    val display = StreamHdr.displayProfile(context) ?: return withoutHdrTransport()
    val (width, height) = streamResolutionPixels(this)
    if (StreamHdr.decoderName(width, height, fps) == null) return withoutHdrTransport()
    return copy(
        hdrDisplay = display,
        colorQuality = ColorQuality.TenBit420,
        streamSharpeningEnabled = false,
    )
}

/** Reject server downgrades before opening a PQ-only decoder so SDR frames aren't distorted. */
internal fun StreamSettings.forNegotiatedHdr(session: SessionInfo): StreamSettings {
    if (!hdrEnabled) return this
    val profile = session.negotiatedStreamProfile
    val features = session.finalizedStreamingFeatures
    if (
        features?.bitDepth?.let { it != 10 } == true ||
        features?.trueHdr == false ||
        profile?.codec?.let { it != VideoCodec.H265 } == true ||
        profile?.colorQuality?.isTenBit() == false
    ) {
        return withoutHdrTransport()
    }
    return this
}

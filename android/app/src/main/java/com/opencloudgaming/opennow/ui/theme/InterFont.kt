package com.opencloudgaming.opennow.ui.theme

import android.content.Context
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFamily
import android.os.Build
import android.os.Looper
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.AndroidFont
import androidx.compose.ui.text.font.FontLoadingStrategy
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.res.ResourcesCompat
import com.papahchan.nanaplay.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Loads the variable Inter font off the main thread via a single bounded IO worker
 * so cold start and navigation never stall on TTF parsing / FT_Stream_ReadULong.
 */
@OptIn(ExperimentalTextApi::class)
internal data class InterFont(override val weight: FontWeight) : AndroidFont(
    loadingStrategy = FontLoadingStrategy.Async,
    typefaceLoader = InterTypefaceLoader,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
) {
    override val style = FontStyle.Normal
}

private object InterTypefaceLoader : AndroidFont.TypefaceLoader {
    private val dispatcher = Dispatchers.IO.limitedParallelism(1)
    private val fontFileLock = Any()

    override fun loadBlocking(context: Context, font: AndroidFont): Typeface? =
        error("Inter must load asynchronously")

    override suspend fun awaitLoad(context: Context, font: AndroidFont): Typeface = withContext(dispatcher) {
        check(Looper.myLooper() != Looper.getMainLooper())
        val base = checkNotNull(ResourcesCompat.getFont(context, R.font.inter_variable))
        val targetWeight = font.weight.weight
        val variation = "'wght' $targetWeight"
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> runCatching {
                val variableFont = Font.Builder(context.resources, R.font.inter_variable)
                    .setWeight(targetWeight)
                    .setFontVariationSettings(variation)
                    .build()
                val family = FontFamily.Builder(variableFont).build()
                Typeface.CustomFallbackBuilder(family).build()
            }.getOrDefault(base)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> runCatching {
                val fontFile = ensureCachedFontFile(context)
                Typeface.Builder(fontFile)
                    .setFontVariationSettings(variation)
                    .build() ?: base
            }.getOrDefault(base)
            else -> base
        }
    }

    private fun ensureCachedFontFile(context: Context): File = synchronized(fontFileLock) {
        val dir = File(context.noBackupFilesDir, "fonts").apply { mkdirs() }
        val target = File(dir, "inter_variable.ttf")
        if (target.isFile && target.length() > 0L) return target
        val tmp = File.createTempFile("inter_variable_", ".tmp", dir)
        try {
            context.resources.openRawResource(R.font.inter_variable).use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
            }
        } finally {
            tmp.delete()
        }
        return target
    }
}

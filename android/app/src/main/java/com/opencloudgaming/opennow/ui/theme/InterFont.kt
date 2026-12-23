package com.opencloudgaming.opennow.ui.theme

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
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

    override fun loadBlocking(context: Context, font: AndroidFont): Typeface? =
        error("Inter must load asynchronously")

    override suspend fun awaitLoad(context: Context, font: AndroidFont): Typeface = withContext(dispatcher) {
        check(Looper.myLooper() != Looper.getMainLooper())
        val base = checkNotNull(ResourcesCompat.getFont(context, R.font.inter_variable))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Paint().apply {
                typeface = base
                fontVariationSettings = "'wght' ${font.weight.weight}"
            }.typeface
        } else {
            base
        }
    }
}

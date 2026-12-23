package com.opencloudgaming.opennow

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle

internal const val EXTRA_CLIP_SENSITIVE = "android.content.extra.IS_SENSITIVE"

/**
 * Copies sensitive values (login codes, tokens, URLs with secrets) with
 * ClipDescription.EXTRA_IS_SENSITIVE set on API 33+ (and the matching extra key
 * on API 24+) so Android's clipboard preview masks the contents.
 */
internal fun Context.copySensitiveText(label: String, value: String): Boolean {
    if (value.isBlank()) return false
    val clipboard = getSystemService(ClipboardManager::class.java) ?: return false
    val clip = ClipData.newPlainText(label, value).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val key = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ClipDescription.EXTRA_IS_SENSITIVE
            } else {
                EXTRA_CLIP_SENSITIVE
            }
            description.extras = PersistableBundle().apply {
                putBoolean(key, true)
            }
        }
    }
    return runCatching { clipboard.setPrimaryClip(clip) }.isSuccess
}

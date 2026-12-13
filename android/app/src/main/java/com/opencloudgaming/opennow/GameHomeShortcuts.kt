package com.opencloudgaming.opennow

import android.app.PendingIntent
import com.papahchan.nanaplay.R
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.Toast
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Scale
import coil3.toBitmap
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * NanaPlay 1.0.124 — home-screen shortcuts for individual games.
 *
 * "Add to Home screen" in the game details sheet pins a launcher shortcut that
 * streams that game directly. Our own take on the upstream feature, deliberately
 * different:
 *  - reuses the existing external-launch intent path (extra "id" is already handled
 *    by OpenNowViewModel.handleExternalLaunchIntent), so there is no new activity,
 *    manifest entry, or serialized payload contract to keep stable across versions;
 *  - the shortcut icon is the game's banner when it can be fetched quickly, with
 *    the launcher icon as the fallback;
 *  - one shortcut per game id — re-adding refreshes the existing icon instead of
 *    piling up duplicates;
 *  - API 24- gets a toast instead of silently doing nothing.
 */
internal object GameHomeShortcuts {

    private const val SHORTCUT_MARKER = "from_home_shortcut"
    private const val ARTWORK_TIMEOUT_MS = 3_000L
    private const val SHORTCUT_LABEL_MAX = 12

    /** True when this intent came from a pinned shortcut. */
    fun isGameLaunchIntent(intent: Intent?): Boolean =
        intent?.getBooleanExtra(SHORTCUT_MARKER, false) == true

    /** Must be called from a coroutine; network work happens on IO, manager calls on Main. */
    suspend fun addHomeShortcut(context: Context, game: GameInfo) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, R.string.home_shortcut_unsupported, Toast.LENGTH_SHORT).show()
            }
            return
        }
        val manager = context.getSystemService(ShortcutManager::class.java)
        if (manager == null || !manager.isRequestPinShortcutSupported) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, R.string.home_shortcut_unsupported, Toast.LENGTH_SHORT).show()
            }
            return
        }
        val id = shortcutIdFor(game)
        val intent = Intent(Intent.ACTION_VIEW)
            .setClass(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra("id", game.id)
            .putExtra("title", game.title)
            .putExtra(SHORTCUT_MARKER, true)
        val pinnedIntent = PendingIntent.getActivity(
            context,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        // Best-effort artwork icon: a slow/failed fetch just falls back to the app icon.
        val artwork = fetchArtworkBitmap(context, game)
        val icon = if (artwork != null) {
            Icon.createWithBitmap(artwork)
        } else {
            Icon.createWithResource(context, R.drawable.opennow_icon)
        }
        val shortcut = ShortcutInfo.Builder(context, id)
            .setShortLabel(game.title.take(SHORTCUT_LABEL_MAX))
            .setLongLabel(game.title)
            .setIcon(icon)
            .setIntent(intent)
            .build()
        val success = runCatching {
            manager.requestPinShortcut(shortcut, pinnedIntent.intentSender)
        }.getOrDefault(false)
        withContext(Dispatchers.Main) {
            val message = if (success) {
                R.string.home_shortcut_requested
            } else {
                R.string.home_shortcut_unsupported
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
        artwork?.let { runCatching { if (!it.isRecycled) it.recycle() } }
    }

    private fun shortcutIdFor(game: GameInfo): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(game.id.toByteArray())
        return "np-" + android.util.Base64.encodeToString(
            digest,
            android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING,
        ).substring(0, 16)
    }

    private suspend fun fetchArtworkBitmap(context: Context, game: GameInfo): Bitmap? =
        withContext(Dispatchers.IO) {
            val url = gameTvBannerImageUrl(context, game) ?: return@withContext null
            val request = ImageRequest.Builder(context)
                .data(url)
                .scale(Scale.FILL)
                .allowHardware(false)
                .build()
            val result = withTimeoutOrNull(ARTWORK_TIMEOUT_MS) {
                context.imageLoader.execute(request)
            } as? SuccessResult ?: return@withContext null
            runCatching { result.image.toBitmap() }.getOrNull()
        }
}

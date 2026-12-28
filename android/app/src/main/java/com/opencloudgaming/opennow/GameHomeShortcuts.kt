package com.opencloudgaming.opennow

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.widget.Toast
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Scale
import coil3.toBitmap
import com.papahchan.nanaplay.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight persisted metadata (<2 KB per game) stored in `filesDir/shortcut_meta/`
 * so Quick Launcher can open immediately with full artwork, launchAppId, and store
 * variants on cold start without waiting for a catalog network refresh.
 */
@Serializable
internal data class ShortcutMetadata(
    val id: String,
    val uuid: String? = null,
    val launchAppId: String? = null,
    val title: String,
    val imageUrl: String? = null,
    val tvCardImageUrl: String? = null,
    val tvBannerUrl: String? = null,
    val selectedVariantIndex: Int = 0,
    val variants: List<GameVariant> = emptyList(),
    val quickLaunchMode: Boolean = true,
) {
    fun toGameInfo(): GameInfo = GameInfo(
        id = id,
        uuid = uuid ?: id,
        launchAppId = launchAppId,
        title = title,
        imageUrl = imageUrl,
        tvCardImageUrl = tvCardImageUrl,
        tvBannerUrl = tvBannerUrl,
        selectedVariantIndex = selectedVariantIndex.coerceIn(0, (variants.size - 1).coerceAtLeast(0)),
        variants = variants.ifEmpty { listOf(GameVariant(id = id, store = "Unknown")) },
    )
}

internal fun GameInfo.toShortcutMetadata(quickLaunchMode: Boolean = true): ShortcutMetadata =
    ShortcutMetadata(
        id = id,
        uuid = uuid,
        launchAppId = launchAppId,
        title = title,
        imageUrl = imageUrl,
        tvCardImageUrl = tvCardImageUrl,
        tvBannerUrl = tvBannerUrl,
        selectedVariantIndex = selectedVariantIndex,
        variants = variants,
        quickLaunchMode = quickLaunchMode,
    )

internal fun shortcutMonogramColorHex(gameId: String): Int {
    val palette = intArrayOf(
        0xFF0E7490.toInt(),
        0xFF1D4ED8.toInt(),
        0xFF6D28D9.toInt(),
        0xFF047857.toInt(),
        0xFFB45309.toInt(),
        0xFFBE123C.toInt(),
        0xFF0F766E.toInt(),
        0xFF4338CA.toInt(),
    )
    val digest = MessageDigest.getInstance("SHA-256").digest(gameId.toByteArray(Charsets.UTF_8))
    val idx = abs(digest[0].toInt() and 0xFF) % palette.size
    return palette[idx]
}

internal fun shortcutMonogramInitials(title: String): String {
    val words = title.trim()
        .split(Regex("""[\s:\-_/]+"""))
        .filter { token -> token.any(Char::isLetterOrDigit) }
    if (words.isEmpty()) return "NP"
    if (words.size == 1) {
        val clean = words[0].filter(Char::isLetterOrDigit)
        return clean.take(2).uppercase(Locale.US).ifEmpty { "NP" }
    }
    val first = words[0].firstOrNull(Char::isLetterOrDigit)
    val second = words[1].firstOrNull(Char::isLetterOrDigit)
    return buildString {
        if (first != null) append(first.uppercaseChar())
        if (second != null) append(second.uppercaseChar())
    }.ifEmpty { "NP" }
}

internal fun shortcutArtworkCandidateUrls(game: GameInfo, sdkInt: Int = Build.VERSION.SDK_INT): List<String> {
    val raw = listOfNotNull(
        game.imageUrl?.takeIf { it.isNotBlank() },
        game.tvCardImageUrl?.takeIf { it.isNotBlank() },
        game.tvBannerUrl?.takeIf { it.isNotBlank() },
        game.screenshotUrl?.takeIf { it.isNotBlank() },
    ).distinct()
    return raw.map { optimizedNvidiaImageUrl(it, SHORTCUT_FETCH_SIZE_PX, sdkInt) }
}

private const val SHORTCUT_FETCH_SIZE_PX = 512

internal fun shortcutSampleSizeForBounds(
    outWidth: Int,
    outHeight: Int,
    targetSizePx: Int,
    maxPixels: Long = 64L * 1024L * 1024L,
): Int? {
    if (outWidth <= 0 || outHeight <= 0 || targetSizePx <= 0) return null
    val totalPixels = outWidth.toLong() * outHeight.toLong()
    if (totalPixels > maxPixels) return null
    var sampleSize = 1
    while (max(outWidth / sampleSize, outHeight / sampleSize) > targetSizePx * 2) {
        sampleSize *= 2
    }
    return sampleSize
}

internal fun isValidShortcutNonce(expected: String?, candidate: String?): Boolean {
    if (expected.isNullOrBlank() || candidate.isNullOrBlank()) return false
    return MessageDigest.isEqual(
        expected.toByteArray(Charsets.UTF_8),
        candidate.toByteArray(Charsets.UTF_8),
    )
}

internal object GameHomeShortcuts {

    private const val SHORTCUT_MARKER = "from_home_shortcut"
    private const val EXTRA_QUICK_LAUNCH = "quick_launch"
    private const val EXTRA_NONCE = "shortcut_nonce"
    private const val SHORTCUT_PREFS = "nanaplay_shortcut_security"
    private const val PREF_INTENT_NONCE = "intent_nonce"
    private const val ARTWORK_TIMEOUT_MS = 3_500L
    private const val SHORTCUT_LABEL_MAX = 12
    private const val ADAPTIVE_CANVAS_PX = 432
    private const val ADAPTIVE_SAFE_INNER_PX = 276 // ~69dp inside 108dp safe zone (18% inset per side)
    private const val LEGACY_CANVAS_PX = 256
    private const val MAX_CUSTOM_ICON_BYTES = 16 * 1024 * 1024L
    private const val MAX_ICON_PIXELS = 64L * 1024L * 1024L
    private const val ICON_DIR = "shortcut_icons"
    private const val META_DIR = "shortcut_meta"
    private val shortcutFileNamePattern = Regex("""^np-[A-Za-z0-9\-_]{16}\.(png|json)$""")
    private val iconLocks = ConcurrentHashMap<String, Mutex>()
    private val nonceLock = Any()

    private fun lockFor(gameId: String): Mutex =
        iconLocks.getOrPut(shortcutIdFor(gameId)) { Mutex() }

    private fun getOrCreateIntentNonce(context: Context): String = synchronized(nonceLock) {
        val prefs = context.applicationContext.getSharedPreferences(SHORTCUT_PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getString(PREF_INTENT_NONCE, null)
        if (!existing.isNullOrBlank()) return existing
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        val generated = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        prefs.edit().putString(PREF_INTENT_NONCE, generated).apply()
        generated
    }

    /** True when the intent claims to originate from a pinned shortcut (even if unverified). */
    fun hasShortcutMarker(intent: Intent?): Boolean =
        intent?.getBooleanExtra(SHORTCUT_MARKER, false) == true

    /** True only when this intent came from a pinned shortcut bearing our per-install nonce. */
    fun isGameLaunchIntent(context: Context, intent: Intent?): Boolean {
        if (!hasShortcutMarker(intent)) return false
        val expected = getOrCreateIntentNonce(context)
        val candidate = intent?.getStringExtra(EXTRA_NONCE)
        return isValidShortcutNonce(expected, candidate)
    }

    /** True when the verified shortcut was configured for Quick Launcher mode (default true). */
    fun isQuickLaunchIntent(context: Context, intent: Intent?): Boolean =
        isGameLaunchIntent(context, intent) && intent?.getBooleanExtra(EXTRA_QUICK_LAUNCH, true) == true

    fun shortcutIdFor(gameId: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(gameId.toByteArray(Charsets.UTF_8))
        return "np-" + Base64.encodeToString(
            digest,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        ).substring(0, 16)
    }

    fun isShortcutPinned(context: Context, gameId: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return false
        val id = shortcutIdFor(gameId)
        return runCatching { manager.pinnedShortcuts.any { it.id == id } }.getOrDefault(false)
    }

    fun customIconFile(context: Context, gameId: String): File =
        File(File(context.filesDir, ICON_DIR), "${shortcutIdFor(gameId)}.png")

    fun metadataFile(context: Context, gameId: String): File =
        File(File(context.filesDir, META_DIR), "${shortcutIdFor(gameId)}.json")

    fun hasCustomIcon(context: Context, gameId: String): Boolean =
        customIconFile(context, gameId).let { it.isFile && it.length() > 0L }

    fun removeCustomIcon(context: Context, gameId: String): Boolean {
        val file = customIconFile(context, gameId)
        return !file.exists() || runCatching { file.delete() }.getOrDefault(false)
    }

    suspend fun saveCustomIcon(context: Context, gameId: String, sourceUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            lockFor(gameId).withLock {
                val target = customIconFile(context, gameId)
                val parent = target.parentFile ?: return@withLock false
                parent.mkdirs()
                val stagedInput = runCatching { File.createTempFile("${shortcutIdFor(gameId)}_in_", ".tmp", parent) }
                    .getOrNull() ?: return@withLock false
                var square: Bitmap? = null
                var tmpOut: File? = null
                try {
                    val mime = runCatching { context.contentResolver.getType(sourceUri) }.getOrNull()
                    if (mime != null && !mime.startsWith("image/", ignoreCase = true)) {
                        return@withLock false
                    }
                    val copied = copyBoundedToFile(context, sourceUri, stagedInput, MAX_CUSTOM_ICON_BYTES)
                    if (!copied) return@withLock false
                    if (readValidatedSampleSize(stagedInput) == null) return@withLock false

                    val request = ImageRequest.Builder(context)
                        .data(stagedInput)
                        .size(SHORTCUT_FETCH_SIZE_PX)
                        .scale(Scale.FILL)
                        .allowHardware(false)
                        .build()
                    val coilBitmap = (context.imageLoader.execute(request) as? SuccessResult)
                        ?.image
                        ?.toBitmap()
                    val loaded = coilBitmap ?: decodeFallbackDownsampled(stagedInput)
                        ?: return@withLock false
                    val ownsLoaded = coilBitmap == null
                    val cropped = cropCenterSquare(loaded, SHORTCUT_FETCH_SIZE_PX)
                    square = cropped
                    if (ownsLoaded && loaded !== cropped && !loaded.isRecycled) loaded.recycle()

                    val outFile = File.createTempFile("${shortcutIdFor(gameId)}_out_", ".tmp", parent)
                    tmpOut = outFile
                    outFile.outputStream().use { out ->
                        if (!cropped.compress(Bitmap.CompressFormat.PNG, 95, out)) {
                            error("PNG encode failed")
                        }
                    }
                    if (!outFile.renameTo(target)) {
                        outFile.copyTo(target, overwrite = true)
                    }
                    true
                } catch (_: Throwable) {
                    false
                } finally {
                    stagedInput.delete()
                    tmpOut?.delete()
                    square?.takeIf { !it.isRecycled }?.recycle()
                }
            }
        }

    fun saveMetadata(context: Context, game: GameInfo, quickLaunchMode: Boolean) {
        runCatching {
            val target = metadataFile(context, game.id)
            val parent = target.parentFile ?: return
            parent.mkdirs()
            val encoded = OpenNowJson.encodeToString(game.toShortcutMetadata(quickLaunchMode))
            val tmp = File.createTempFile("${shortcutIdFor(game.id)}_meta_", ".tmp", parent)
            try {
                tmp.writeText(encoded, Charsets.UTF_8)
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                }
            } finally {
                tmp.delete()
            }
        }
    }

    fun loadMetadata(context: Context, gameId: String): ShortcutMetadata? {
        val file = metadataFile(context, gameId)
        if (!file.isFile || file.length() <= 0L || file.length() > 64 * 1024L) return null
        return runCatching {
            OpenNowJson.decodeFromString<ShortcutMetadata>(file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    private fun pruneOrphanedShortcutFiles(context: Context, manager: ShortcutManager, keepId: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return
        val activeIds = runCatching {
            manager.pinnedShortcuts.mapTo(mutableSetOf()) { it.id }
        }.getOrNull() ?: return
        activeIds.add(keepId)
        for (dirName in listOf(ICON_DIR, META_DIR)) {
            val dir = File(context.filesDir, dirName)
            if (!dir.isDirectory) continue
            dir.listFiles()?.forEach { file ->
                if (!file.isFile || !shortcutFileNamePattern.matches(file.name)) return@forEach
                val id = file.name.substringBeforeLast('.')
                if (id !in activeIds) {
                    runCatching { file.delete() }
                }
            }
        }
    }

    /** Must be called from a coroutine; network/disk work happens on IO, manager calls on Main. */
    suspend fun addHomeShortcut(
        context: Context,
        game: GameInfo,
        quickLaunchMode: Boolean = true,
        removeCustomIconFirst: Boolean = false,
    ) {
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
        val id = shortcutIdFor(game.id)
        if (removeCustomIconFirst) {
            withContext(Dispatchers.IO) {
                lockFor(game.id).withLock { removeCustomIcon(context, game.id) }
            }
        }
        val safeTitle = game.title.trim().ifBlank { "NanaPlay" }
        val intent = Intent(Intent.ACTION_VIEW)
            .setClass(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra("id", game.id)
            .putExtra("uuid", game.uuid)
            .putExtra("launchAppId", game.launchAppId)
            .putExtra("title", safeTitle)
            .putExtra(SHORTCUT_MARKER, true)
            .putExtra(EXTRA_QUICK_LAUNCH, quickLaunchMode)
            .putExtra(EXTRA_NONCE, getOrCreateIntentNonce(context))
        val pinnedIntent = PendingIntent.getActivity(
            context,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val icon = buildShortcutIcon(context, game)
        val shortcut = runCatching {
            ShortcutInfo.Builder(context, id)
                .setShortLabel(safeTitle.take(SHORTCUT_LABEL_MAX))
                .setLongLabel(safeTitle)
                .setIcon(icon)
                .setIntent(intent)
                .build()
        }.getOrNull()
        if (shortcut == null) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, R.string.home_shortcut_unsupported, Toast.LENGTH_SHORT).show()
            }
            return
        }
        val alreadyPinned = runCatching { manager.pinnedShortcuts.any { it.id == id } }.getOrDefault(false)
        val updated = if (alreadyPinned) {
            runCatching { manager.updateShortcuts(listOf(shortcut)) }.getOrDefault(false)
        } else {
            false
        }
        val success = if (alreadyPinned) {
            updated
        } else {
            runCatching { manager.requestPinShortcut(shortcut, pinnedIntent.intentSender) }.getOrDefault(false)
        }
        if (success) {
            withContext(Dispatchers.IO) {
                saveMetadata(context, game, quickLaunchMode)
                pruneOrphanedShortcutFiles(context, manager, keepId = id)
            }
        }
        withContext(Dispatchers.Main) {
            val message = when {
                updated -> R.string.home_shortcut_updated
                success -> R.string.home_shortcut_requested
                else -> R.string.home_shortcut_unsupported
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    private suspend fun buildShortcutIcon(context: Context, game: GameInfo): Icon =
        withContext(Dispatchers.IO) {
            val customBitmap = loadCustomIconBitmap(context, game.id)
            val artworkBitmap = if (customBitmap == null) fetchFirstArtworkBitmap(context, game) else null
            val monogramBitmap = if (customBitmap == null && artworkBitmap == null) {
                renderMonogramBitmap(game.title, game.id, SHORTCUT_FETCH_SIZE_PX)
            } else {
                null
            }
            val rawBitmap = customBitmap ?: artworkBitmap ?: monogramBitmap
            // Never recycle bitmaps returned by Coil: in Coil 3 they may back MemoryCache.
            val ownsRawBitmap = artworkBitmap == null
            if (rawBitmap == null) {
                return@withContext Icon.createWithResource(context, R.drawable.opennow_icon)
            }
            val square = cropCenterSquare(rawBitmap, SHORTCUT_FETCH_SIZE_PX)
            if (ownsRawBitmap && rawBitmap !== square && !rawBitmap.isRecycled) rawBitmap.recycle()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val adaptive = renderAdaptiveBitmap(square, game.id)
                if (!square.isRecycled) square.recycle()
                // Do NOT recycle `adaptive`: OEM launchers may serialize it asynchronously.
                Icon.createWithAdaptiveBitmap(adaptive)
            } else {
                val legacy = Bitmap.createScaledBitmap(square, LEGACY_CANVAS_PX, LEGACY_CANVAS_PX, true)
                if (legacy !== square && !square.isRecycled) square.recycle()
                Icon.createWithBitmap(legacy)
            }
        }

    private fun loadCustomIconBitmap(context: Context, gameId: String): Bitmap? {
        val file = customIconFile(context, gameId)
        if (!file.isFile || file.length() <= 0L || file.length() > MAX_CUSTOM_ICON_BYTES) return null
        val sampleSize = readValidatedSampleSize(file) ?: return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inMutable = false
        }
        return runCatching { BitmapFactory.decodeFile(file.absolutePath, opts) }.getOrNull()
    }

    private suspend fun fetchFirstArtworkBitmap(context: Context, game: GameInfo): Bitmap? {
        for (url in shortcutArtworkCandidateUrls(game)) {
            val request = ImageRequest.Builder(context)
                .data(url)
                .size(SHORTCUT_FETCH_SIZE_PX)
                .scale(Scale.FILL)
                .allowHardware(false)
                .build()
            val result = withTimeoutOrNull(ARTWORK_TIMEOUT_MS) {
                context.imageLoader.execute(request)
            } as? SuccessResult ?: continue
            val bitmap = runCatching { result.image.toBitmap() }.getOrNull()
            if (bitmap != null) return bitmap
        }
        return null
    }

    private fun copyBoundedToFile(context: Context, uri: Uri, destination: File, maxBytes: Long): Boolean {
        val input = runCatching { context.contentResolver.openInputStream(uri) }.getOrNull() ?: return false
        input.use { stream ->
            destination.outputStream().use { output ->
                val buffer = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) return false
                    output.write(buffer, 0, read)
                }
                return total > 0L
            }
        }
    }

    private fun readValidatedSampleSize(file: File): Int? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        return shortcutSampleSizeForBounds(
            outWidth = bounds.outWidth,
            outHeight = bounds.outHeight,
            targetSizePx = SHORTCUT_FETCH_SIZE_PX,
            maxPixels = MAX_ICON_PIXELS,
        )
    }

    private fun decodeFallbackDownsampled(file: File): Bitmap? {
        val sampleSize = readValidatedSampleSize(file) ?: return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inMutable = false
        }
        return runCatching { BitmapFactory.decodeFile(file.absolutePath, opts) }.getOrNull()
    }

    private fun cropCenterSquare(source: Bitmap, targetSize: Int): Bitmap {
        val side = min(source.width, source.height).coerceAtLeast(1)
        val left = (source.width - side) / 2
        val top = (source.height - side) / 2
        val cropped = Bitmap.createBitmap(source, left, top, side, side)
        if (side == targetSize) {
            return if (cropped === source) {
                source.copy(source.config ?: Bitmap.Config.ARGB_8888, false)
            } else {
                cropped
            }
        }
        val scaled = Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
        if (cropped !== source && scaled !== cropped && !cropped.isRecycled) cropped.recycle()
        return scaled
    }

    private fun renderAdaptiveBitmap(square: Bitmap, gameId: String): Bitmap {
        val out = Bitmap.createBitmap(ADAPTIVE_CANVAS_PX, ADAPTIVE_CANVAS_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val bgColor = shortcutMonogramColorHex(gameId)
        canvas.drawColor(bgColor)
        // Darkened full-bleed artwork backdrop keeps launcher edge masks seamless.
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(square, null, Rect(0, 0, ADAPTIVE_CANVAS_PX, ADAPTIVE_CANVAS_PX), paint)
        canvas.drawColor(Color.argb(125, 8, 12, 20))
        val inset = (ADAPTIVE_CANVAS_PX - ADAPTIVE_SAFE_INNER_PX) / 2f
        val dst = RectF(inset, inset, ADAPTIVE_CANVAS_PX - inset, ADAPTIVE_CANVAS_PX - inset)
        val radius = ADAPTIVE_SAFE_INNER_PX * 0.14f
        val maskPath = android.graphics.Path().apply {
            addRoundRect(dst, radius, radius, android.graphics.Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(maskPath)
        canvas.drawBitmap(square, null, dst, paint)
        canvas.restore()
        return out
    }

    private fun renderMonogramBitmap(title: String, gameId: String, sizePx: Int): Bitmap? =
        runCatching {
            val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(shortcutMonogramColorHex(gameId))
            val initials = shortcutMonogramInitials(title)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = sizePx * 0.38f
            }
            val y = sizePx / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(initials, sizePx / 2f, y, textPaint)
            out
        }.getOrNull()
}

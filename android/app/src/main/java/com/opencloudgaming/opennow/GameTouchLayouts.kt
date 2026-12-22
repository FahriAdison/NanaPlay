package com.opencloudgaming.opennow

import kotlinx.serialization.Serializable
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.io.encoding.Base64

@Serializable
data class GameTouchLayout(
    val id: String,
    val name: String,
    val controls: AndroidTouchSettings,
)

@Serializable
data class GameTouchLayouts(
    val layouts: List<GameTouchLayout> = emptyList(),
    val selectedId: String? = null,
) {
    internal val selected: GameTouchLayout? get() = layouts.firstOrNull { it.id == selectedId }
}

@Serializable
internal data class SharedGameTouchLayout(
    val version: Int = 1,
    val name: String,
    val controls: AndroidTouchSettings,
)

internal const val MAX_GAME_TOUCH_LAYOUT_NAME_LENGTH = 64
internal const val MAX_GAME_TOUCH_LAYOUT_SHARE_CODE = 16_384
private const val SHARE_CODE_PREFIX = "NP1:"

internal fun GameInfo.touchLayoutKey(): String? =
    gameTrackingKey(this).takeIf(String::isNotBlank)?.let { "gfn:$it" }

/** Input routing and gamepad/keyboard mode stay global across per-game layouts. */
internal fun AndroidTouchSettings.withInputPreferencesFrom(input: AndroidTouchSettings): AndroidTouchSettings =
    copy(
        enabled = input.enabled,
        mousePad = input.mousePad,
        keyboardModeEnabled = input.keyboardModeEnabled,
        mouseDirectClick = input.mouseDirectClick,
        slideDirectClick = input.slideDirectClick,
        nativeTouchMode = input.nativeTouchMode,
        nativeTouchScrollScale = input.nativeTouchScrollScale,
        nativeTouchJitterThresholdDp = input.nativeTouchJitterThresholdDp,
    )

internal fun AppSettings.touchSettingsFor(layout: GameTouchLayout?): AndroidTouchSettings =
    layout?.controls?.withInputPreferencesFrom(androidTouch) ?: androidTouch

internal fun AppSettings.createGameTouchLayout(gameKey: String, name: String): AppSettings {
    val profile = gameTouchLayouts[gameKey] ?: GameTouchLayouts()
    return addGameTouchLayout(gameKey, name, touchSettingsFor(profile.selected))
}

internal fun AppSettings.addGameTouchLayout(
    gameKey: String,
    name: String,
    controls: AndroidTouchSettings,
): AppSettings {
    val cleanName = cleanLayoutName(name)
    if (gameKey.isBlank() || cleanName.isEmpty()) return this
    val profile = gameTouchLayouts[gameKey] ?: GameTouchLayouts()
    val layout = GameTouchLayout(
        id = UUID.randomUUID().toString(),
        name = cleanName,
        controls = controls.normalizedTouchControls(),
    )
    return withGameTouchLayouts(gameKey, GameTouchLayouts(profile.layouts + layout, layout.id))
}

internal fun AppSettings.selectGameTouchLayout(gameKey: String, layoutId: String?): AppSettings {
    val profile = gameTouchLayouts[gameKey] ?: return this
    if (layoutId != null && profile.layouts.none { it.id == layoutId }) return this
    return withGameTouchLayouts(gameKey, profile.copy(selectedId = layoutId))
}

internal fun AppSettings.deleteGameTouchLayout(gameKey: String, layoutId: String): AppSettings {
    val profile = gameTouchLayouts[gameKey] ?: return this
    return withGameTouchLayouts(
        gameKey,
        profile.copy(
            layouts = profile.layouts.filterNot { it.id == layoutId },
            selectedId = profile.selectedId.takeUnless { it == layoutId },
        ),
    )
}

internal fun AppSettings.updateTouchLayout(
    gameKey: String?,
    layoutId: String?,
    transform: (AndroidTouchSettings) -> AndroidTouchSettings,
): AppSettings {
    if (layoutId == null) return copy(androidTouch = transform(androidTouch).normalizedTouchControls())
    if (gameKey == null) return this
    val profile = gameTouchLayouts[gameKey] ?: return this
    val layout = profile.layouts.firstOrNull { it.id == layoutId } ?: return this
    val next = transform(touchSettingsFor(layout)).normalizedTouchControls()
    val updated = profile.copy(
        layouts = profile.layouts.map {
            if (it.id == layoutId) it.copy(controls = next) else it
        },
    )
    return withGameTouchLayouts(gameKey, updated).copy(androidTouch = androidTouch.withInputPreferencesFrom(next))
}

internal fun AppSettings.normalizingGameTouchLayouts(): AppSettings = copy(
    gameTouchLayouts = gameTouchLayouts.mapValues { (_, profile) ->
        val layouts = profile.layouts.asSequence()
            .filter { it.id.isNotBlank() }
            .map { it.copy(name = cleanLayoutName(it.name)) }
            .filter { it.name.isNotEmpty() }
            .distinctBy { it.id }
            .map { it.copy(controls = it.controls.normalizedTouchControls()) }
            .toList()
        GameTouchLayouts(layouts, profile.selectedId?.takeIf { id -> layouts.any { it.id == id } })
    }.filter { (gameKey, profile) -> gameKey.isNotBlank() && profile.layouts.isNotEmpty() },
)

private val shareBase64Encode = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
private val shareBase64Decode = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)

internal fun GameTouchLayout.shareCode(): String {
    val payload = SharedGameTouchLayout(
        name = cleanLayoutName(name).ifEmpty { "Layout" },
        controls = controls.withInputPreferencesFrom(AndroidTouchSettings()).normalizedTouchControls(),
    )
    val jsonBytes = OpenNowJson.encodeToString(payload).toByteArray(Charsets.UTF_8)
    val compressed = ByteArrayOutputStream().use { out ->
        GZIPOutputStream(out).use { it.write(jsonBytes) }
        out.toByteArray()
    }
    return SHARE_CODE_PREFIX + shareBase64Encode.encode(compressed)
}

internal fun importGameTouchLayout(rawCode: String): SharedGameTouchLayout? {
    val trimmed = rawCode.trim()
    if (trimmed.isEmpty() || trimmed.length > MAX_GAME_TOUCH_LAYOUT_SHARE_CODE) return null
    val json = if (trimmed.startsWith(SHARE_CODE_PREFIX)) {
        val encoded = trimmed.removePrefix(SHARE_CODE_PREFIX)
        runCatching {
            val bytes = shareBase64Decode.decode(encoded)
            GZIPInputStream(ByteArrayInputStream(bytes)).use { stream ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(1024)
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    total += read
                    // Cap decompressed size to prevent zip bombs on untrusted share codes.
                    if (total > 128 * 1024) return null
                    out.write(buf, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
        }.getOrNull() ?: return null
    } else {
        trimmed
    }
    val decoded = runCatching { OpenNowJson.decodeFromString<SharedGameTouchLayout>(json) }.getOrNull() ?: return null
    if (decoded.version != 1) return null
    val cleanName = cleanLayoutName(decoded.name)
    if (cleanName.isEmpty()) return null
    return decoded.copy(
        name = cleanName,
        controls = decoded.controls.withInputPreferencesFrom(AndroidTouchSettings()).normalizedTouchControls(),
    )
}

private fun AppSettings.withGameTouchLayouts(gameKey: String, profile: GameTouchLayouts): AppSettings =
    copy(gameTouchLayouts = if (profile.layouts.isEmpty()) gameTouchLayouts - gameKey else gameTouchLayouts + (gameKey to profile))

private fun cleanLayoutName(name: String): String =
    name.filterNot(Char::isISOControl).trim().take(MAX_GAME_TOUCH_LAYOUT_NAME_LENGTH)

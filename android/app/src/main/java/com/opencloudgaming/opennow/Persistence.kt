package com.opencloudgaming.opennow

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.encodeToString
import java.security.MessageDigest
import java.util.UUID
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileInputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val STORE_NAME = "opennow_native"
private const val CATALOG_CACHE_STORE_NAME = "opennow_catalog_cache"
private const val SECURE_STORE_NAME = "opennow_auth_secure"
private const val KEY_SETTINGS = "settings"
private const val KEY_SETTINGS_BACKUP = "settings.bak"
private const val KEY_AUTH = "auth"
private const val KEY_DEVICE_ID = "gfn_device_id"
private const val KEY_CATALOG_CACHE_PREFIX = "catalog_cache_"
private const val KEY_ANDROID_UPDATE_DISMISSED_NOTICE = "android_update_dismissed_notice"
private const val KEY_QUEUED_GAME_KEYS = "queued_game_keys"
private const val CATALOG_CACHE_TTL_MS = 12L * 60L * 60L * 1000L
private const val QUEUED_GAME_LIMIT = 24
// Proxy credentials may embed username:password — they live in internal
// storage, never in the external (user-accessible) settings file.
private const val PROXY_STORE_NAME = "opennow_proxy_secure"
private const val KEY_PROXY_URL = "session_proxy_url"
// Keys that must never be written to the external (potentially world-readable) file.
private val SENSITIVE_KEYS = setOf(KEY_AUTH, KEY_DEVICE_ID)
private val AUTH_STORE_LOCK = Any()

class ExternalPrefs private constructor(context: Context, val name: String) {
    private val primaryFile: File
    private val fallbackFile: File
    private val data = mutableMapOf<String, String>()
    private val lock = Any()
    private var writeRevision = 0L
    private var committedRevision = 0L
    // Single-thread dispatcher: apply() writes are serialized in submission order
    // (last-write-wins) without blocking the caller.
    // SupervisorJob so one failed write never cancels the scope (a dead scope
    // would silently stop persisting every later apply()).
    private val writeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    init {
        val extDir = context.getExternalFilesDir(null)
        primaryFile = File(extDir ?: context.filesDir, "$name.xml")
        fallbackFile = File(context.filesDir, "$name.xml")
        synchronized(lock) {
            migrateFromInternal(context, name)
            load()
        }
    }

    companion object {
        private val instances = mutableMapOf<String, ExternalPrefs>()
        private val globalLock = Any()

        fun get(context: Context, name: String): ExternalPrefs {
            return synchronized(globalLock) {
                instances.getOrPut(name) {
                    ExternalPrefs(context.applicationContext, name)
                }
            }
        }
    }

    private fun migrateFromInternal(context: Context, name: String) {
        if (primaryFile.exists() || fallbackFile.exists()) return
        val internalPrefs = context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)
        val allInternal = internalPrefs.all
        if (allInternal.isNotEmpty()) {
            // Sensitive keys must not land in the external (world-readable) file.
            // Migrate them directly into the secure internal store instead,
            // skipping any key that is already present there.
            val securePrefs = context.applicationContext
                .getSharedPreferences(SECURE_STORE_NAME, Context.MODE_PRIVATE)
            val secureEdit = securePrefs.edit()
            var hasSensitive = false
            allInternal.forEach { (k, v) ->
                if (v is String && k in SENSITIVE_KEYS && !securePrefs.contains(k)) {
                    secureEdit.putString(k, v)
                    hasSensitive = true
                }
            }
            if (hasSensitive) secureEdit.commit()

            // Migrate non-sensitive keys to the external file
            allInternal.forEach { (k, v) ->
                if (v is String && k !in SENSITIVE_KEYS) data[k] = v
            }
            val primarySuccess = writeToFile(primaryFile, data.toMap())
            val fallbackSuccess = if (!primarySuccess) writeToFile(fallbackFile, data.toMap()) else true
            if (primarySuccess || fallbackSuccess) {
                internalPrefs.edit().clear().commit()
            }
        }
    }

    private fun load() {
        val hasPrimary = primaryFile.exists()
        val hasFallback = fallbackFile.exists()
        val targetFile = when {
            hasPrimary && hasFallback -> {
                if (primaryFile.lastModified() >= fallbackFile.lastModified()) {
                    primaryFile
                } else {
                    fallbackFile
                }
            }
            hasPrimary -> primaryFile
            hasFallback -> fallbackFile
            else -> return
        }
        // Snapshot existing data so we can restore it if parsing fails mid-way
        val existing = data.toMap()
        runCatching {
            val parser = Xml.newPullParser()
            FileInputStream(targetFile).use { fis ->
                parser.setInput(fis, "UTF-8")
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && parser.name == "string") {
                        val name = parser.getAttributeValue(null, "name")
                        val value = parser.nextText()
                        if (name != null) {
                            data[name] = value
                        }
                    }
                    event = parser.next()
                }
            }
        }.onFailure {
            it.printStackTrace()
            // Restore pre-parse snapshot to avoid leaving data in a partial state
            data.clear()
            data.putAll(existing)
            val alternativeFile = if (targetFile == primaryFile) fallbackFile else primaryFile
            if (alternativeFile.exists()) {
                val existingBeforeAlt = data.toMap()
                runCatching {
                    val parser = Xml.newPullParser()
                    FileInputStream(alternativeFile).use { fis ->
                        parser.setInput(fis, "UTF-8")
                        var event = parser.eventType
                        while (event != XmlPullParser.END_DOCUMENT) {
                            if (event == XmlPullParser.START_TAG && parser.name == "string") {
                                val name = parser.getAttributeValue(null, "name")
                                val value = parser.nextText()
                                if (name != null) {
                                    data[name] = value
                                }
                            }
                            event = parser.next()
                        }
                    }
                }.onFailure { e ->
                    e.printStackTrace()
                    // Restore again if the alternative file also failed mid-parse
                    data.clear()
                    data.putAll(existingBeforeAlt)
                }
            }
        }
    }

    private fun save(mapSnapshot: Map<String, String>, revision: Long) {
        synchronized(lock) {
            if (revision < committedRevision) return
            val success = writeToFile(primaryFile, mapSnapshot)
            if (!success) {
                writeToFile(fallbackFile, mapSnapshot)
            }
            committedRevision = revision
        }
    }

    private fun writeToFile(file: File, mapSnapshot: Map<String, String>): Boolean {
        return runCatching {
            val parent = file.parentFile ?: return false
            parent.mkdirs()
            val tmpFile = File(parent, "${file.name}.tmp")
            tmpFile.bufferedWriter().use { writer ->
                writer.write("<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n")
                writer.write("<map>\n")
                for ((k, v) in mapSnapshot) {
                    writer.write("    <string name=\"")
                    writer.write(escapeXmlAttribute(k))
                    writer.write("\">")
                    writer.write(escapeXmlText(v))
                    writer.write("</string>\n")
                }
                writer.write("</map>\n")
            }
            if (tmpFile.exists()) {
                if (tmpFile.renameTo(file)) {
                    true
                } else {
                    tmpFile.copyTo(file, overwrite = true)
                    tmpFile.delete()
                    true
                }
            } else {
                false
            }
        }.getOrElse {
            it.printStackTrace()
            false
        }
    }

    private fun escapeXmlAttribute(str: String): String =
        str.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&apos;")

    private fun escapeXmlText(str: String): String =
        str.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    fun getString(key: String, defValue: String?): String? = synchronized(lock) { data[key] ?: defValue }

    val all: Map<String, Any?> get() = synchronized(lock) { data.toMap() }

    fun edit(): Editor = Editor()

    inner class Editor {
        private val actions = mutableListOf<() -> Unit>()

        fun putString(key: String, value: String?): Editor {
            actions.add {
                if (value == null) data.remove(key) else data[key] = value
            }
            return this
        }

        fun remove(key: String): Editor {
            actions.add { data.remove(key) }
            return this
        }

        // Captures snapshot synchronously under the lock then dispatches the write
        // on a single-thread background scope, so:
        //   - The caller is never blocked by IO
        //   - Writes are still dispatched in submission order (last-write-wins guaranteed)
        fun apply() {
            val (snapshot, revision) = synchronized(lock) {
                actions.forEach { it() }
                actions.clear()
                data.toMap() to ++writeRevision
            }
            writeScope.launch { save(snapshot, revision) }
        }

        // Single synchronized block keeps action application, snapshot capture, and file
        // write atomic — eliminating the interleaving window where a concurrent commit()
        // could write a newer snapshot between our two previously-separate lock sections.
        fun commit(): Boolean = synchronized(lock) {
            actions.forEach { it() }
            actions.clear()
            val snapshot = data.toMap()
            val revision = ++writeRevision
            val success = writeToFile(primaryFile, snapshot)
            val result = if (!success) writeToFile(fallbackFile, snapshot) else true
            committedRevision = revision
            result
        }
    }
}

/**
 * In-memory holder for [AppSettings] with atomic read-modify-write semantics, extracted from
 * [SettingsStore] so they can be unit-tested without an Android [Context]. [update] always
 * runs its transform on the latest value — on update, a stale caller can never revert other
 * fields. That guarantee does NOT extend to [replace]: replace overwrites the whole object
 * (full-object writes from the Settings screens) and will revert fields a stale caller holds.
 */
internal class AtomicSettingsCell(initial: AppSettings) {
    private val flow = MutableStateFlow(initial)
    val settings: StateFlow<AppSettings> = flow.asStateFlow()
    val value: AppSettings get() = flow.value

    fun replace(next: AppSettings) {
        flow.value = next
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        flow.update(transform)
    }
}

class SettingsStore(context: Context) {
    private val prefs = ExternalPrefs.get(context, STORE_NAME)
    // Proxy credentials may embed username:password — kept in internal
    // storage, never written to the external (user-accessible) settings file.
    private val securePrefs =
        context.applicationContext.getSharedPreferences(PROXY_STORE_NAME, Context.MODE_PRIVATE)
    private val androidTvProfile = isAndroidTvProfile(context)
    // Single-thread background writer: every persist runs here in submission order, so the
    // calling thread (settings clicks, per-frame slider drags) never blocks on disk I/O.
    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val persistOrderLock = Any()
    private val cell = AtomicSettingsCell(
        load()
            .withCurrentStreamPresentationDefaults(androidTvProfile)
            .normalizedForAndroid(),
    )
    val settings: StateFlow<AppSettings> = cell.settings

    private fun load(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings().withStoredProxyUrl()
        runCatching { OpenNowJson.decodeFromString<AppSettings>(raw) }.getOrNull()
            ?.let { return it.withStoredProxyUrl() }
        // Primary JSON is corrupt — fall back to the last-known-good backup
        // before giving up and resetting to defaults.
        val backup = prefs.getString(KEY_SETTINGS_BACKUP, null)
        if (!backup.isNullOrBlank()) {
            runCatching { OpenNowJson.decodeFromString<AppSettings>(backup) }.getOrNull()
                ?.let { return it.withStoredProxyUrl() }
        }
        return AppSettings().withStoredProxyUrl()
    }

    /**
     * Re-attaches the proxy URL kept in internal storage. A URL still found in
     * the legacy external location is migrated inward once.
     */
    private fun AppSettings.withStoredProxyUrl(): AppSettings {
        val stored = securePrefs.getString(KEY_PROXY_URL, null)
        if (stored != null) return copy(stream = stream.copy(sessionProxyUrl = stored))
        if (stream.sessionProxyUrl.isNotBlank()) {
            securePrefs.edit().putString(KEY_PROXY_URL, stream.sessionProxyUrl).apply()
        }
        return this
    }

    private fun AppSettings.withoutProxyUrl(): AppSettings =
        copy(stream = stream.copy(sessionProxyUrl = ""))

    fun update(transform: (AppSettings) -> AppSettings) {
        // Keep in-memory state transition and persistScope enqueue order strictly identical.
        synchronized(persistOrderLock) {
            val previous = cell.value
            val next = transform(previous)
                .withCurrentStreamPresentationDefaults(androidTvProfile)
                .normalizedForAndroid()
            cell.replace(next)
            persistSettings(previous, next)
        }
    }

    fun replace(next: AppSettings) {
        synchronized(persistOrderLock) {
            val previous = cell.value
            val normalized = next
                .withCurrentStreamPresentationDefaults(androidTvProfile)
                .normalizedForAndroid()
            cell.replace(normalized)
            persistSettings(previous, normalized)
        }
    }

    /**
     * Persists settings without blocking the caller: all writes are queued on the
     * single-thread [persistScope] in submission order. Ordering is still
     * credentials-first — the proxy URL is committed to internal storage before the
     * external JSON is applied, so the external file can never become the only copy.
     * The external JSON is written with the proxy stripped, and the previous JSON is
     * kept as a last-known-good backup.
     */
    private fun persistSettings(previous: AppSettings?, next: AppSettings) {
        persistScope.launch {
            // Credentials first: the external JSON must never be the only copy.
            securePrefs.edit().putString(KEY_PROXY_URL, next.stream.sessionProxyUrl).commit()
            val editor = prefs.edit()
            if (previous != null) {
                editor.putString(
                    KEY_SETTINGS_BACKUP,
                    OpenNowJson.encodeToString(previous.withoutProxyUrl()),
                )
            }
            editor.putString(
                KEY_SETTINGS,
                OpenNowJson.encodeToString(next.withoutProxyUrl()),
            ).apply()
        }
    }

    /**
     * Drops per-game overrides whose game id is no longer in the catalog.
     * Call after a catalog refresh with the ids of all known games.
     */
    fun prunePerGameSettings(knownGameIds: Set<String>) {
        val current = cell.value
        if (current.perGameSettings.keys.all { it in knownGameIds }) return
        update { it.copy(perGameSettings = it.perGameSettings.filterKeys { id -> id in knownGameIds }) }
    }

    fun reset() {
        replace(AppSettings())
    }

}

/** Stream-level normalization, shared by global settings and per-game overrides. Pure top-level
 *  function (extracted from SettingsStore) so replace/update normalization is unit-testable. */
internal fun StreamSettings.normalizedStreamForAndroid(): StreamSettings =
        withCodecColorCompatibility().copy(
            sessionProxyUrl = sessionProxyUrl.trim(),
            maxBitrateMbps = maxBitrateMbps.coerceIn(1, 150),
            fps = fps.coerceIn(30, 360),
            streamSharpeningAmount = streamSharpeningAmount.coerceIn(0f, 1f),
        )

internal fun AndroidTouchSettings.normalizedTouchControls(): AndroidTouchSettings = copy(
    opacity = opacity.coerceIn(0.15f, 1f),
    scale = scale.coerceIn(0.6f, 1.4f),
    buttonScale = buttonScale.coerceIn(0.65f, 1.5f),
    stickScale = stickScale.coerceIn(0.65f, 1.5f),
    joystickDeadZone = joystickDeadZone.coerceIn(0f, 0.3f),
    edgePaddingDp = edgePaddingDp.coerceIn(0f, 72f),
    bottomPaddingDp = bottomPaddingDp.coerceIn(0f, 120f),
    leftOffsetXDp = leftOffsetXDp.coerceIn(-220f, 220f),
    leftOffsetYDp = leftOffsetYDp.coerceIn(-160f, 160f),
    rightOffsetXDp = rightOffsetXDp.coerceIn(-220f, 220f),
    rightOffsetYDp = rightOffsetYDp.coerceIn(-160f, 160f),
    nativeTouchScrollScale = nativeTouchScrollScale.coerceIn(0.25f, 2.0f),
    nativeTouchJitterThresholdDp = nativeTouchJitterThresholdDp.coerceIn(0f, 24f),
    keyboardButtons = normalizeKeyboardOverlayButtons(keyboardButtons),
    buttonAppearances = buttonAppearances
        .mapValues { (_, appearance) -> appearance.normalized() }
        .filterValues { it != TouchButtonAppearance() },
    offsets = offsets.mapValues { (key, offset) ->
        val limit = if (key.startsWith("kbd_")) 1600f else 320f
        TouchOffset(
            x = offset.x.coerceIn(-limit, limit),
            y = offset.y.coerceIn(-limit, limit),
        )
    },
)

internal fun AppSettings.normalizedForAndroid(): AppSettings {
        return copy(
            stream = stream.normalizedStreamForAndroid(),
            perGameSettings = perGameSettings.mapValues { (_, override) ->
                override.normalizedStreamForAndroid()
            },
            dlssOverrides = dlssOverrides.normalized(),
            posterSizeScale = posterSizeScale.coerceIn(MIN_GAME_CARD_SCALE, MAX_GAME_CARD_SCALE),
            androidTouch = androidTouch.normalizedTouchControls(),
            streamIntroMusic = streamIntroMusic,
            queueReadyMusic = queueReadyMusic,
            legacyCropStreamToFill = false,
            stretchStreamToFit = stretchStreamToFit,
            streamPresentationProfileVersion = streamPresentationProfileVersion.coerceAtLeast(STREAM_PRESENTATION_PROFILE_VERSION),
            nerdCatalogBackgroundUri = nerdCatalogBackgroundUri?.trim()?.takeIf { it.isNotBlank() },
            tvSafeAreaPaddingDp = tvSafeAreaPaddingDp.coerceIn(0f, 120f),
            tvLayoutProfileVersion = tvLayoutProfileVersion.coerceAtLeast(0),
            controllerUiSounds = controllerUiSounds,
            autoFullScreen = true,
        ).normalizingGameTouchLayouts()
}

class AuthStore(context: Context) {
    private val appContext = context.applicationContext
    // Auth tokens are kept strictly encrypted via the Android Keystore. If encrypted
    // storage is unavailable, fail closed (drop stored tokens and force re-login)
    // instead of persisting plaintext credentials.
    private val sharedPrefs: SharedPreferences? by lazy {
        createSecurePrefs(appContext)
    }
    private val _state = MutableStateFlow(loadAndMigrate(context))
    val state: StateFlow<PersistedAuthState> = _state

    private fun createEncrypted(appContext: Context, legacy: SharedPreferences): SharedPreferences {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        val encrypted = EncryptedSharedPreferences.create(
            appContext,
            "${SECURE_STORE_NAME}_enc",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
        // One-time migration from the old plaintext file.
        // commit() (not apply()): only drop the plaintext copy after the encrypted
        // copy is confirmed on disk, or a crash in between loses the credentials.
        if (!encrypted.contains(KEY_AUTH) && legacy.contains(KEY_AUTH)) {
            if (encrypted.edit().putString(KEY_AUTH, legacy.getString(KEY_AUTH, null)).commit()) {
                legacy.edit().remove(KEY_AUTH).apply()
            }
        }
        if (!encrypted.contains(KEY_DEVICE_ID) && legacy.contains(KEY_DEVICE_ID)) {
            if (encrypted.edit().putString(KEY_DEVICE_ID, legacy.getString(KEY_DEVICE_ID, null)).commit()) {
                legacy.edit().remove(KEY_DEVICE_ID).apply()
            }
        }
        return encrypted
    }

    private fun createSecurePrefs(appContext: Context): SharedPreferences? {
        val legacy = appContext.getSharedPreferences(SECURE_STORE_NAME, Context.MODE_PRIVATE)
        return try {
            createEncrypted(appContext, legacy)
        } catch (t: Throwable) {
            // OEM Keystore corruption (MIUI/HyperOS, some OS upgrades) leaves the encrypted
            // prefs file unreadable forever — delete it and retry once before failing closed.
            android.util.Log.e("AuthStore", "Encrypted prefs unavailable; clearing stored auth tokens", t)
            runCatching {
                appContext.deleteSharedPreferences("${SECURE_STORE_NAME}_enc")
            }.onFailure {
                runCatching {
                    java.io.File(appContext.applicationInfo.dataDir, "shared_prefs/${SECURE_STORE_NAME}_enc.xml").delete()
                }
            }
            val retried = runCatching { createEncrypted(appContext, legacy) }.getOrNull()
            if (retried != null) return retried
            android.util.Log.e("AuthStore", "Encrypted prefs still failing; failing closed")
            runCatching { legacy.edit().remove(KEY_AUTH).commit() }
            runCatching { ExternalPrefs.get(appContext, STORE_NAME).edit().remove(KEY_AUTH).commit() }
            null
        }
    }

    private fun loadAndMigrate(context: Context): PersistedAuthState {
        val prefs = sharedPrefs
        val legacyPrefs = ExternalPrefs.get(context, STORE_NAME)
        if (prefs == null) {
            runCatching { legacyPrefs.edit().remove(KEY_AUTH).commit() }
            return PersistedAuthState()
        }

        // Migrate auth credentials if not yet in secure storage
        val hasSecureAuth = prefs.contains(KEY_AUTH)
        var migratedState: PersistedAuthState? = null
        if (!hasSecureAuth) {
            val legacyRaw = legacyPrefs.getString(KEY_AUTH, null)
            if (!legacyRaw.isNullOrBlank()) {
                val parsed = runCatching { OpenNowJson.decodeFromString<PersistedAuthState>(legacyRaw) }.getOrNull()
                if (parsed != null) {
                    val secureCommitSuccess = prefs.edit().putString(KEY_AUTH, legacyRaw).commit()
                    if (secureCommitSuccess) {
                        migratedState = parsed
                        legacyPrefs.edit().remove(KEY_AUTH).commit()
                    }
                }
            }
        }

        // Migrate device ID independently — always run even if auth was already migrated,
        // since hasSecureAuth being true does not guarantee KEY_DEVICE_ID is in secure storage.
        if (!prefs.contains(KEY_DEVICE_ID)) {
            val legacyDeviceId = legacyPrefs.getString(KEY_DEVICE_ID, null)
            if (!legacyDeviceId.isNullOrBlank()) {
                val secureCommitSuccess = prefs.edit().putString(KEY_DEVICE_ID, legacyDeviceId).commit()
                if (secureCommitSuccess) {
                    legacyPrefs.edit().remove(KEY_DEVICE_ID).commit()
                }
            }
        }

        if (migratedState != null) {
            return migratedState
        }
        return load()
    }

    private fun load(): PersistedAuthState {
        val raw = sharedPrefs?.getString(KEY_AUTH, null) ?: return PersistedAuthState()
        return runCatching { OpenNowJson.decodeFromString<PersistedAuthState>(raw) }.getOrElse { PersistedAuthState() }
    }

    fun reload(): PersistedAuthState = synchronized(AUTH_STORE_LOCK) {
        load().also { latest -> _state.value = latest }
    }

    fun save(next: PersistedAuthState) = synchronized(AUTH_STORE_LOCK) {
        val prefs = sharedPrefs
        if (prefs == null) {
            _state.value = PersistedAuthState()
            return@synchronized
        }
        prefs.edit().putString(KEY_AUTH, OpenNowJson.encodeToString(next)).commit()
        _state.value = next
    }

    fun activeSession(): AuthSession? = synchronized(AUTH_STORE_LOCK) {
        val state = _state.value
        state.sessions.firstOrNull { it.user.userId == state.activeUserId } ?: state.sessions.firstOrNull()
    }

    fun setActiveSession(userId: String) = synchronized(AUTH_STORE_LOCK) {
        val current = _state.value
        val session = current.sessions.firstOrNull { it.user.userId == userId } ?: return@synchronized
        save(current.copy(activeUserId = session.user.userId, selectedProvider = session.provider))
    }

    fun upsertSession(session: AuthSession) = synchronized(AUTH_STORE_LOCK) {
        val current = _state.value
        val sessions = buildList {
            add(session)
            addAll(current.sessions.filterNot { it.user.userId == session.user.userId })
        }
        save(
            current.copy(
                sessions = sessions,
                activeUserId = session.user.userId,
                selectedProvider = session.provider,
            ),
        )
    }

    fun updateSessionIfUnchanged(expected: AuthSession, updated: AuthSession): Boolean = synchronized(AUTH_STORE_LOCK) {
        val current = _state.value
        val existing = current.sessions.firstOrNull { it.user.userId == expected.user.userId }
        if (existing != expected) return@synchronized false
        val sessions = current.sessions.map { session ->
            if (session.user.userId == expected.user.userId) updated else session
        }
        save(current.copy(sessions = sessions))
        true
    }

    fun removeSession(userId: String) = synchronized(AUTH_STORE_LOCK) {
        val current = _state.value
        val sessions = current.sessions.filterNot { it.user.userId == userId }
        save(current.copy(sessions = sessions, activeUserId = sessions.firstOrNull()?.user?.userId))
    }

    fun clear() = synchronized(AUTH_STORE_LOCK) {
        save(PersistedAuthState())
    }

    fun stableDeviceId(): String = synchronized(AUTH_STORE_LOCK) {
        val prefs = sharedPrefs ?: appContext.getSharedPreferences(SECURE_STORE_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val next = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_DEVICE_ID, next).commit()
        return next
    }
}

class CatalogCacheStore(context: Context) {
    private val appContext = context.applicationContext

    init {
        // Catalog payloads reached multiple megabytes and shared a file with ordinary
        // settings. Every small settings commit therefore rewrote the entire catalog on
        // the UI thread. Drop the old cache (it is disposable) and keep it isolated.
        val legacyPrefs = ExternalPrefs.get(appContext, STORE_NAME)
        val legacyKeys = legacyPrefs.all.keys.filter { it.startsWith(KEY_CATALOG_CACHE_PREFIX) }
        if (legacyKeys.isNotEmpty()) {
            legacyPrefs.edit().apply {
                legacyKeys.forEach(::remove)
            }.commit()
        }
    }

    // Cache construction can parse a sizeable file, so defer it until a caller already
    // running on Dispatchers.IO asks for cache data.
    private val prefs by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        ExternalPrefs.get(appContext, CATALOG_CACHE_STORE_NAME)
    }

    fun loadMainGames(userId: String, providerStreamingBaseUrl: String): List<GameInfo>? =
        loadGameList(key("main", userId, providerStreamingBaseUrl))

    fun saveMainGames(userId: String, providerStreamingBaseUrl: String, games: List<GameInfo>) {
        saveGameList(key("main", userId, providerStreamingBaseUrl), games)
    }

    fun loadLibraryGames(userId: String, providerStreamingBaseUrl: String): List<GameInfo>? =
        loadGameList(key("library", userId, providerStreamingBaseUrl))

    fun saveLibraryGames(userId: String, providerStreamingBaseUrl: String, games: List<GameInfo>) {
        saveGameList(key("library", userId, providerStreamingBaseUrl), games)
    }

    fun loadCatalog(
        userId: String,
        providerStreamingBaseUrl: String,
        searchQuery: String,
        sortId: String,
        filterIds: List<String>,
    ): CatalogBrowseResult? =
        load(key("catalog", userId, providerStreamingBaseUrl, searchQuery, sortId, filterIds.sorted().joinToString(",")))

    fun saveCatalog(
        userId: String,
        providerStreamingBaseUrl: String,
        searchQuery: String,
        sortId: String,
        filterIds: List<String>,
        result: CatalogBrowseResult,
    ) {
        save(key("catalog", userId, providerStreamingBaseUrl, searchQuery, sortId, filterIds.sorted().joinToString(",")), result)
    }

    fun clear(): Int {
        val keys = prefs.all.keys.filter { it.startsWith(KEY_CATALOG_CACHE_PREFIX) }
        if (keys.isEmpty()) return 0
        prefs.edit().apply {
            keys.forEach(::remove)
        }.apply()
        return keys.size
    }

    private fun loadGameList(key: String): List<GameInfo>? =
        load(key, ListSerializer(GameInfo.serializer()))

    private fun saveGameList(key: String, games: List<GameInfo>) {
        save(key, games, ListSerializer(GameInfo.serializer()))
    }

    private inline fun <reified T> load(key: String): T? =
        runCatching {
            val raw = prefs.getString(storageKey(key), null) ?: return null
            val obj = OpenNowJson.parseToJsonElement(raw).jsonObject
            val expiresAt = obj["expiresAt"]?.jsonPrimitive?.longOrNull ?: return null
            if (System.currentTimeMillis() > expiresAt) return null
            val data = obj["data"] ?: return null
            OpenNowJson.decodeFromJsonElement<T>(data)
        }.getOrNull()

    private fun <T> load(key: String, serializer: kotlinx.serialization.KSerializer<T>): T? =
        runCatching {
            val raw = prefs.getString(storageKey(key), null) ?: return null
            val obj = OpenNowJson.parseToJsonElement(raw).jsonObject
            val expiresAt = obj["expiresAt"]?.jsonPrimitive?.longOrNull ?: return null
            if (System.currentTimeMillis() > expiresAt) return null
            val data = obj["data"] ?: return null
            OpenNowJson.decodeFromJsonElement(serializer, data)
        }.getOrNull()

    private inline fun <reified T> save(key: String, data: T) {
        val now = System.currentTimeMillis()
        val payload = kotlinx.serialization.json.buildJsonObject {
            put("expiresAt", kotlinx.serialization.json.JsonPrimitive(now + CATALOG_CACHE_TTL_MS))
            put("data", OpenNowJson.encodeToJsonElement(data))
        }
        prefs.edit().putString(storageKey(key), payload.toString()).apply()
    }

    private fun <T> save(key: String, data: T, serializer: kotlinx.serialization.KSerializer<T>) {
        val now = System.currentTimeMillis()
        val payload = kotlinx.serialization.json.buildJsonObject {
            put("expiresAt", kotlinx.serialization.json.JsonPrimitive(now + CATALOG_CACHE_TTL_MS))
            put("data", OpenNowJson.encodeToJsonElement(serializer, data))
        }
        prefs.edit().putString(storageKey(key), payload.toString()).apply()
    }

    private fun key(vararg parts: String): String =
        parts.joinToString("|") { it.trim() }

    private fun storageKey(key: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
        return KEY_CATALOG_CACHE_PREFIX + digest.joinToString("") { "%02x".format(it) }
    }
}

class QueuedGameStore(context: Context) {
    private val prefs = ExternalPrefs.get(context, STORE_NAME)
    private val lock = Any()
    private var writeRevision = 0L
    private var committedRevision = 0L

    fun load(): List<String> {
        val raw = prefs.getString(KEY_QUEUED_GAME_KEYS, null) ?: return emptyList()
        return runCatching { OpenNowJson.decodeFromString<List<String>>(raw) }
            .getOrElse { emptyList() }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(QUEUED_GAME_LIMIT)
    }

    /** Read-modify-write is serialized so rapid successive calls can't clobber each other. */
    fun record(gameKey: String): List<String> = synchronized(lock) {
        val normalized = gameKey.trim()
        if (normalized.isBlank()) return load()
        val next = (listOf(normalized) + load().filterNot { it == normalized })
            .take(QUEUED_GAME_LIMIT)
        prefs.edit().putString(KEY_QUEUED_GAME_KEYS, OpenNowJson.encodeToString(next)).apply()
        return next
    }
}

class AndroidUpdateNoticeStore(context: Context) {
    private val prefs = ExternalPrefs.get(context, STORE_NAME)

    fun dismissedKey(): String? =
        prefs.getString(KEY_ANDROID_UPDATE_DISMISSED_NOTICE, null)?.takeIf { it.isNotBlank() }

    fun dismiss(key: String) {
        prefs.edit().putString(KEY_ANDROID_UPDATE_DISMISSED_NOTICE, key).apply()
    }
}

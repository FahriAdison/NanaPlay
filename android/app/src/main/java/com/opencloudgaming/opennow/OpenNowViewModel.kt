package com.opencloudgaming.opennow
import com.papahchan.nanaplay.BuildConfig
import com.papahchan.nanaplay.R

import android.app.Application
import android.content.Context
import android.content.Intent
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import java.text.SimpleDateFormat
import java.text.DateFormat
import java.util.Date
import java.util.Locale

enum class AppPage {
    Home,
    Library,
    Settings,
    Stream,
}

enum class SettingsRouteTarget {
    General,
    Stream,
}

private const val ANDROID_UPDATE_LAUNCH_CHECK_DELAY_MS = 5_000L
/** No queue-position improvement for this long → warn the user the queue may be stuck. */
private const val QUEUE_STUCK_WARNING_MS = 10L * 60L * 1000L
/** Never poll the queue longer than this (hard ceiling 3 hours) during active queue progression. */
private const val POLL_MAX_DURATION_MS = 3L * 60L * 60L * 1000L
/** Max duration to wait for queue ad playback before falling back to normal polling interval. */
private const val QUEUE_AD_WAIT_MAX_DURATION_MS = 3L * 60L * 1000L
/** Upper bound for the exponential backoff between failed queue polls. */
private const val POLL_RETRY_MAX_BACKOFF_MS = 30_000L
/** Consecutive queue polling failures cap before failing fast. */
private const val QUEUE_POLL_MAX_CONSECUTIVE_FAILURES = 10
/** Transient-failure retries for session creation before surfacing the error. */
private const val CREATE_SESSION_MAX_ATTEMPTS = 3
private const val CREATE_SESSION_RETRY_BASE_MS = 2_000L
// The GFN OkHttp client sets no callTimeout (15s connect + 30s read), so a hung DELETE
// could hold the retry for ~45s. 5s covers a normal DELETE on mobile data while keeping
// the retry button responsive; past it we continue with the retry, and only a DELETE we
// know returned success keeps its session id out of the launch conflict check.
private const val RETRY_QUEUE_STOP_TIMEOUT_MS = 5_000L
/** Matches "CloudMatch returned status N" in toSessionInfo check() failures. */
private val CLOUDMATCH_STATUS_REGEX = Regex("""\bCloudMatch returned status\s+(\d+)\b""")
/** Give up stream recovery after this long instead of hanging on "Reconnecting stream" forever. */
private const val STREAM_RECOVERY_TIMEOUT_MS = 75_000L
internal const val ANDROID_UPDATE_PERIODIC_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L
private const val ANDROID_UPDATE_STREAMING_RETRY_DELAY_MS = 30_000L
private const val DEBUG_EVENT_LIMIT = 140
private const val DEBUG_EVENT_MESSAGE_LIMIT = 640
private const val DEBUG_PAYLOAD_LIMIT = 12
private const val DEBUG_PAYLOAD_BODY_LIMIT = 8_000
private const val LOGIN_PHASE_GETTING_TOKENS = "Getting sign-in tokens"
private const val STREAM_RUNTIME_STATS_EVENT_INTERVAL_MS = 30_000L
private const val SESSION_REPORT_NETWORK_SAMPLE_INTERVAL_MS = 5_000L
private const val THERMAL_WARNING_TRIGGER_BATTERY_TEMP_C = 45.0f
private const val THERMAL_WARNING_CLEAR_BATTERY_TEMP_C = 42.0f
private const val THERMAL_WARNING_CONSECUTIVE_TICKS = 2
private const val THERMAL_WARNING_SAMPLE_INTERVAL_MS = 8_000L

private data class DebugLogEvent(
    val timestampMs: Long,
    val category: String,
    val message: String,
)

private data class DebugPayloadEvent(
    val timestampMs: Long,
    val operation: String,
    val method: String,
    val url: String,
    val statusCode: Int,
    val requestBody: String,
    val body: String,
)

private data class TimedStreamRuntimeStats(
    val capturedAtMs: Long,
    val sessionId: String?,
    val stats: StreamRuntimeStats,
)

/** Thrown when the provider has permanently invalidated the session being queued. */
private class QueueAbandonedException(
    val latestSession: SessionInfo,
    val statusCode: Int?,
) : Exception("Queue abandoned by server status=${statusCode ?: "unknown"}")

data class ActiveSessionDecision(
    val activeSession: ActiveSessionInfo,
    val requestedGameTitle: String,
)

@Immutable
data class DiagnosticShareState(
    val awaitingConsent: Boolean = false,
    val uploading: Boolean = false,
    val pasteUrl: String? = null,
    val clipboardSummary: String? = null,
    val error: String? = null,
)

@Immutable
data class BugReportSubmissionState(
    val uploading: Boolean = false,
    val submitted: Boolean = false,
    val reference: String? = null,
    val error: String? = null,
)

private data class PendingActiveSessionLaunch(
    val game: GameInfo,
    val launchAppId: String,
    val baseUrl: String,
    val settings: StreamSettings,
    val accountLinked: Boolean,
    val activeSession: ActiveSessionInfo,
    val returnPage: AppPage,
)

@Immutable
data class OpenNowUiState(
    val initializing: Boolean = false,
    val page: AppPage = AppPage.Home,
    val authSession: AuthSession? = null,
    val providers: List<LoginProvider> = listOf(defaultProvider()),
    val selectedProvider: LoginProvider = defaultProvider(),
    val savedAccounts: List<SavedAccount> = emptyList(),
    val subscriptionInfo: SubscriptionInfo? = null,
    val accountConnectors: List<AccountConnector> = emptyList(),
    val loadingAccountConnectors: Boolean = false,
    val connectorActionStore: String? = null,
    val regions: List<StreamRegion> = emptyList(),
    val regionPings: Map<String, Long?> = emptyMap(),
    val regionPingsLoading: Boolean = false,
    val games: List<GameInfo> = emptyList(),
    val libraryGames: List<GameInfo> = emptyList(),
    val queuedGameKeys: List<String> = emptyList(),
    val catalogResult: CatalogBrowseResult = CatalogBrowseResult(emptyList()),
    val catalogSearch: String = "",
    val librarySearch: String = "",
    // True while the search overlay (a mode over Home/Library/Settings, not a
    // page) is visible. Lets MainActivity apply immersive fullscreen in
    // landscape while search is open.
    val searchOverlayActive: Boolean = false,
    val catalogSortId: String = "relevance",
    val catalogFilterIds: List<String> = emptyList(),
    val libraryFilterIds: List<String> = emptyList(),
    val loadingGames: Boolean = false,
    val settingsRefreshing: Boolean = false,
    val settingsRouteTarget: SettingsRouteTarget? = null,
    val settings: AppSettings = AppSettings(),
    val androidTvProfile: Boolean = false,
    val codecReport: RuntimeCodecReport? = null,
    val selectedGame: GameInfo? = null,
    val activeSession: ActiveSessionInfo? = null,
    val activeSessionDecision: ActiveSessionDecision? = null,
    val streamSession: SessionInfo? = null,
    val activeStreamSettings: StreamSettings? = null,
    val streamGame: GameInfo? = null,
    val streamLaunchMinimized: Boolean = false,
    val streamReturnPage: AppPage? = null,
    val launchPhase: String = "",
    val queuePosition: Int? = null,
    val queueWaitStatus: QueueWaitStatus? = null,
    val queueAdActiveId: String? = null,
    val queueStuckWarning: Boolean = false,
    val bestQueuePosition: Int? = null,
    val lastPositionChangeMs: Long = 0L,
    val stuckWarningShown: Boolean = false,
    val videoOfferTimeout: Boolean = false,
    val thermalWarning: Boolean = false,
    val thermalWarningTempC: Float? = null,
    /** Provider abandoned this queue (status 69 or repeated 22); show requeue instead of polling a corpse. */
    val queueAbandoned: Boolean = false,
    /** TCP ping measured for the server the user picked, used for the non-blocking high-ping warning. */
    val streamServerPingMs: Long? = null,
    /** Base URL used for the current launch so "Antri ulang" can create the new session on the same server. */
    val streamLaunchBaseUrl: String? = null,
    val streamStatus: String = "idle",
    val error: String? = null,
    val deviceLoginPrompt: DeviceLoginPrompt? = null,
    val pendingStoreChoiceGame: GameInfo? = null,
    val pendingPrintedWasteGame: GameInfo? = null,
    val quickLaunchMode: Boolean = false,
    val pendingOneSessionOverride: StreamSettings? = null,
    val pendingQuickLaunchResolving: Boolean = false,
    val settingsReturnGame: GameInfo? = null,
    val settingsReturnQuickLaunch: Boolean = false,
    val settingsReturnOneSessionOverride: StreamSettings? = null,
    val printedWasteQueue: Map<String, PrintedWasteZone> = emptyMap(),
    val printedWasteMapping: Map<String, PrintedWasteServerMappingEntry> = emptyMap(),
    val printedWastePings: Map<String, Long?> = emptyMap(),
    val printedWasteLoading: Boolean = false,
    val printedWasteError: String? = null,
    val androidUpdate: AndroidUpdateState = AndroidUpdateState(),
    val dismissedAndroidUpdateNoticeKey: String? = null,
    val androidPictureInPictureActive: Boolean = false,
    val diagnosticShare: DiagnosticShareState = DiagnosticShareState(),
    val bugReportSubmission: BugReportSubmissionState = BugReportSubmissionState(),
    val loginToolsVisible: Boolean = false,
    val localTvConnector: LocalTvConnectorState = LocalTvConnectorState(),
    val remoteStreamMenuRequestToken: Int = 0,
    val remoteStatsToggleRequestToken: Int = 0,
    val sessionReport: SessionReport? = null,
    /** 1.0.34: unread, unexpired GitHub announcements waiting to be shown. */
    val pendingAnnouncements: List<NanaAnnouncement> = emptyList(),
)

internal fun OpenNowUiState.isAndroidUpdateCheckBlockedByStream(): Boolean =
    streamStatus != "idle" || streamSession != null || activeStreamSettings != null

internal fun OpenNowUiState.isNativeStreamReady(): Boolean =
    streamStatus in setOf("connecting", "streaming") &&
        streamSession?.isReadyForStream() == true

class OpenNowViewModel(application: Application) : AndroidViewModel(application) {
    private val openNowApplication = application as OpenNowApplication
    private val http: OkHttpClient = openNowApplication.httpClient
    private val settingsStore = openNowApplication.settingsStore
    private val sessionTimerAnchorStore = SessionTimerAnchorStore(application)
    private val authStore = openNowApplication.authStore
    private val authRepository = openNowApplication.authRepository
    private val catalogRepository = GfnCatalogRepository(http)
    private val catalogCacheStore = CatalogCacheStore(application)
    private val queuedGameStore = QueuedGameStore(application)
    private val subscriptionRepository = GfnSubscriptionRepository(http)
    private val accountConnectorRepository = GfnAccountConnectorRepository(http)
    private val printedWasteRepository = PrintedWasteRepository(http)
    private val sessionRepository = GfnSessionRepository(
        authStore = authStore,
        http = http,
        physicalDisplayResolutionProvider = { application.physicalStreamDisplayResolution() },
        diagnosticsSink = { response -> recordSessionDiagnosticResponse(response) },
        isAndroidTv = isAndroidTvProfile(application),
    )
    private val appUpdater = AndroidAppUpdater(application, http)
    private val androidUpdateNoticeStore = AndroidUpdateNoticeStore(application)
    private val localTvConnector = openNowApplication.localTvConnector
    private val queueAdReportMutex = Mutex()
    private val accountConnectorRefreshMutex = Mutex()
    private val runtimeResolutionNoticeKeys = mutableSetOf<String>()
    private val debugEventsLock = Any()
    private val debugEvents = ArrayDeque<DebugLogEvent>()
    private val debugPayloadsLock = Any()
    private val debugPayloads = ArrayDeque<DebugPayloadEvent>()
    private val authRestoreMutex = Mutex()
    @Volatile
    private var latestStreamRuntimeStats: TimedStreamRuntimeStats? = null
    private var lastRuntimeStatsEventAtMs: Long = 0L
    private var streamReportLaunchProfile: StreamReportLaunchProfile? = null
    private var streamSessionReportAccumulator: StreamSessionReportAccumulator? = null
    private var lastSessionReportNetworkSampleAtMs: Long = 0L
    private var lastThermalWarningCheckAtMs: Long = 0L
    private var quickLaunchJob: Job? = null
    private var printedWasteJob: Job? = null
    private var quickLaunchGeneration: Long = 0L
    private var sessionReportFinalizedForStop: Boolean = false
    private var deviceRecommendation: AndroidDeviceRecommendation? = null
    private val settingsDiagnosticTapTracker = RapidTapTracker()
    private val loginIconTapTracker = RapidTapTracker()

    private val initialAuthSession = authStore.activeSession()
    private val androidTvProfile = isAndroidTvProfile(application)
    private val initialSettings = settingsStore.settings.value.let { current ->
        if (androidTvProfile && current.tvLayoutProfileVersion < TV_LAYOUT_PROFILE_VERSION) {
            settingsStore.update { saved ->
                saved.copy(
                    // 36dp on every edge consumed 144 physical pixels per axis at the
                    // common TV density. Migrate only the legacy default; preserve custom values.
                    tvSafeAreaPaddingDp = if (saved.tvSafeAreaPaddingDp == 36f) 16f else saved.tvSafeAreaPaddingDp,
                    tvLayoutProfileVersion = TV_LAYOUT_PROFILE_VERSION,
                )
            }
            settingsStore.settings.value
        } else {
            current
        }
    }
    private val _state = MutableStateFlow(
        OpenNowUiState(
            page = defaultLaunchAppPage(initialSettings),
            authSession = initialAuthSession,
            providers = initialProviders(initialAuthSession),
            selectedProvider = authStore.state.value.selectedProvider ?: initialAuthSession?.provider ?: defaultProvider(),
            savedAccounts = authStore.state.value.sessions.map { session -> session.toSavedAccount() },
            loadingGames = initialAuthSession != null,
            settings = initialSettings,
            androidTvProfile = androidTvProfile,
            androidUpdate = appUpdater.state.value,
            dismissedAndroidUpdateNoticeKey = androidUpdateNoticeStore.dismissedKey(),
            queuedGameKeys = queuedGameStore.load(),
        ),
    )
    val state: StateFlow<OpenNowUiState> = _state.asStateFlow()

    private var gamesJob: Job? = null
    private var catalogServerSearchJob: Job? = null
    private var launchJob: Job? = null
    private var stopJob: Job? = null
    // Single-flight guard for the "queue looks stuck" retry. Deliberately not launchJob:
    // play() refuses to run while launchJob.isActive.
    private var retryQueueJob: Job? = null
    private var lastStoppedSessionId: String? = null
    private var pollingGeneration = 0
    private var consecutiveHighThermalTicks = 0

    private fun resetThermalWarningState() {
        consecutiveHighThermalTicks = 0
        _state.update {
            it.copy(
                thermalWarning = false,
                thermalWarningTempC = null,
            )
        }
    }

    private var activeSubscriptionJob: Job? = null
    private var accountConnectorsJob: Job? = null
    private var regionsJob: Job? = null
    private var pendingActiveSessionLaunch: PendingActiveSessionLaunch? = null
    private var loginJob: Job? = null
    private var androidUpdateJob: Job? = null
    private var androidUpdateAutoJob: Job? = null
    private var settingsRefreshJob: Job? = null
    private var authRefreshJob: Job? = null

    private fun cancelAccountScopedJobs() {
        pollingGeneration++
        quickLaunchGeneration++
        quickLaunchJob?.cancel()
        quickLaunchJob = null
        printedWasteJob?.cancel()
        printedWasteJob = null
        launchJob?.cancel()
        launchJob = null
        retryQueueJob?.cancel()
        retryQueueJob = null
        gamesJob?.cancel()
        gamesJob = null
        catalogServerSearchJob?.cancel()
        catalogServerSearchJob = null
        activeSubscriptionJob?.cancel()
        activeSubscriptionJob = null
        accountConnectorsJob?.cancel()
        accountConnectorsJob = null
        regionsJob?.cancel()
        regionsJob = null
        authRefreshJob?.cancel()
        authRefreshJob = null
        settingsRefreshJob?.cancel()
        settingsRefreshJob = null
    }

    private var codecProbeJob: Job? = null
    private var authRestoreJob: Job? = null
    private var openedFromShortcutColdStart = false
    private var deferInitialCatalogRefresh = false
    private var announcementsChecked = false

    init {
        viewModelScope.launch {
            settingsStore.settings.collect { next ->
                OpenNowAnalytics.applyOptOut(!next.analyticsSharingEnabled)
                _state.update { it.copy(settings = next) }
            }
        }
        if (androidTvProfile) {
            viewModelScope.launch {
                settingsStore.settings
                    .map { it.localTvRemoteEnabled }
                    .distinctUntilChanged()
                    .collect { enabled ->
                        if (enabled) localTvConnector.startHosting() else localTvConnector.stopHosting()
                    }
            }
        }
        viewModelScope.launch {
            localTvConnector.state.collect { next ->
                _state.update { it.copy(localTvConnector = next) }
            }
        }
        viewModelScope.launch {
            localTvConnector.launchRequests.collect { request ->
                if (!state.value.androidTvProfile) return@collect
                val allGames = state.value.games + state.value.libraryGames
                val game = allGames.firstOrNull { game ->
                    game.id == request.gameId ||
                        game.uuid == request.gameId ||
                        game.launchAppId == request.gameId ||
                        game.variants.any { it.id == request.gameId }
                } ?: GameInfo(
                    id = request.gameId,
                    uuid = request.gameId,
                    launchAppId = request.gameId.takeIf { it.all(Char::isDigit) },
                    title = request.title ?: "Game ${request.gameId}",
                    variants = listOf(GameVariant(id = request.gameId, store = "Unknown")),
                )
                recordDebugEvent("tv-connector", "Accepted encrypted local launch game=${game.title}")
                play(game)
            }
        }
        viewModelScope.launch {
            localTvConnector.signInRequests.collect { transferredSession ->
                if (!state.value.androidTvProfile) return@collect
                acceptLocalTvSignIn(transferredSession)
            }
        }
        viewModelScope.launch {
            localTvConnector.remoteRequests.collect { request ->
                if (!state.value.androidTvProfile) return@collect
                handleLocalTvRemoteRequest(request)
            }
        }
        viewModelScope.launch {
            appUpdater.state.collect { next ->
                _state.update { it.copy(androidUpdate = next) }
            }
        }
        viewModelScope.launch {
            state
                .map { it.isAndroidUpdateCheckBlockedByStream() to it.androidUpdate.status }
                .distinctUntilChanged()
                .collect { (blocked, updateStatus) ->
                    if (blocked && updateStatus == AndroidUpdateStatus.Checking) {
                        cancelAndroidUpdateCheckForStreaming()
                    }
                }
        }
        if (appUpdater.state.value.updateChecksSupported) {
            startAndroidUpdateAutoChecks()
        }
        initialize()
    }

    /**
     * 1.0.34: fetch unread, unexpired announcements from the repo's
     * announcements.json. Runs once per process; result is cached in state.
     */
    fun checkAnnouncements() {
        if (announcementsChecked) return
        announcementsChecked = true
        viewModelScope.launch {
            val dismissed = settingsStore.settings.value.dismissedAnnouncementIds
            val http = (getApplication<Application>() as? OpenNowApplication)?.httpClient
                ?: return@launch
            val active = NanaAnnouncements.fetchActive(http, dismissed)
            if (active.isNotEmpty()) {
                _state.update { it.copy(pendingAnnouncements = active) }
            }
        }
    }

    /** 1.0.34: mark an announcement read so it never shows again. */
    fun dismissAnnouncement(id: String) {
        settingsStore.update { settings ->
            settings.copy(dismissedAnnouncementIds = settings.dismissedAnnouncementIds + id)
        }
        _state.update { state ->
            state.copy(pendingAnnouncements = state.pendingAnnouncements.filterNot { it.id == id })
        }
    }

    private fun recordDebugEvent(category: String, message: String) {
        val oneLineMessage = message
            .lineSequence()
            .joinToString(" ") { it.trim() }
            .take(DEBUG_EVENT_MESSAGE_LIMIT)
        val event = DebugLogEvent(
            timestampMs = System.currentTimeMillis(),
            category = category,
            message = oneLineMessage,
        )
        synchronized(debugEventsLock) {
            debugEvents.addLast(event)
            while (debugEvents.size > DEBUG_EVENT_LIMIT) {
                debugEvents.removeFirst()
            }
        }
        Log.d(OPENNOW_DEBUG_LOG_TAG, "${event.category}: ${event.message}")
    }

    private fun debugEventSnapshot(): List<DebugLogEvent> =
        synchronized(debugEventsLock) { debugEvents.toList() }

    private fun recordSessionDiagnosticResponse(response: GfnSessionDiagnosticResponse) {
        val sanitizedBody = sanitizeDiagnosticLogPayload(response.responseBody, DEBUG_PAYLOAD_BODY_LIMIT)
        val event = DebugPayloadEvent(
            timestampMs = System.currentTimeMillis(),
            operation = response.operation,
            method = response.method,
            url = response.url,
            statusCode = response.statusCode,
            requestBody = response.requestBody
                .takeIf { it.isNotBlank() }
                ?.let { sanitizeDiagnosticLogPayload(it, DEBUG_PAYLOAD_BODY_LIMIT) }
                .orEmpty(),
            body = sanitizedBody,
        )
        synchronized(debugPayloadsLock) {
            debugPayloads.addLast(event)
            while (debugPayloads.size > DEBUG_PAYLOAD_LIMIT) {
                debugPayloads.removeFirst()
            }
        }
        Log.d(
            OPENNOW_DEBUG_LOG_TAG,
            "gfn-json: ${response.operation} ${response.method} http=${response.statusCode} requestBytes=${response.requestBody.length} responseBytes=${response.responseBody.length} captured=${sanitizedBody.length} host=${hostForDebug(response.url)}",
        )
    }

    private fun debugPayloadSnapshot(): List<DebugPayloadEvent> =
        synchronized(debugPayloadsLock) { debugPayloads.toList() }

    private fun defaultLaunchAppPage(settings: AppSettings = settingsStore.settings.value): AppPage =
        when (settings.launchPage) {
            AppLaunchPage.Store -> AppPage.Home
            AppLaunchPage.Library -> AppPage.Library
        }

    private fun primeCatalogFromCache() {
        val session = state.value.authSession ?: initialAuthSession ?: return
        val baseUrl = effectiveStreamingBaseUrl(session)
        val initialSearch = state.value.catalogSearch
        val initialSort = state.value.catalogSortId
        val initialFilters = state.value.catalogFilterIds
        viewModelScope.launch {
            val (cachedMain, cachedLibrary, cachedCatalog) = withContext(Dispatchers.IO) {
                Triple(
                    catalogCacheStore.loadMainGames(session.user.userId, baseUrl),
                    catalogCacheStore.loadLibraryGames(session.user.userId, baseUrl),
                    catalogCacheStore.loadCatalog(session.user.userId, baseUrl, initialSearch, initialSort, initialFilters),
                )
            }
            if (cachedMain == null && cachedLibrary == null && cachedCatalog == null) return@launch
            _state.update { current ->
                if (current.games.isNotEmpty() || current.libraryGames.isNotEmpty()) return@update current
                current.copy(
                    games = cachedMain ?: current.games,
                    libraryGames = cachedLibrary ?: current.libraryGames,
                    catalogResult = cachedCatalog ?: current.catalogResult,
                )
            }
        }
    }

    fun initialize() {
        // Release the UI immediately and warm up cached catalog + codec probe in parallel
        // so cold launch (and Home Screen game shortcuts) never block on CodecProbe.
        _state.update { it.copy(initializing = false) }
        primeCatalogFromCache()
        if (codecProbeJob == null) {
            codecProbeJob = viewModelScope.launch {
                val codecReport = withContext(Dispatchers.Default) {
                    CodecProbe.report(getApplication())
                }
                val recommendation = recommendedAndroidStreamProfile(getApplication(), codecReport)
                deviceRecommendation = recommendation
                val currentSettings = settingsStore.settings.value
                val recommendedStream = recommendation.stream.withUserStreamOptionsFrom(currentSettings.stream)
                if (
                    currentSettings.streamPreset == StreamPreset.Recommended &&
                    currentSettings.stream != recommendedStream
                ) {
                    settingsStore.update { settings ->
                        if (settings.streamPreset == StreamPreset.Recommended) {
                            settings.copy(stream = recommendedStream)
                        } else {
                            settings
                        }
                    }
                }
                _state.update {
                    it.copy(
                        codecReport = codecReport,
                        settings = settingsStore.settings.value,
                    )
                }
            }
        }
        authRestoreJob = viewModelScope.launch {
            val restoreResult = restoreAuthSession()
            val providers = runCatchingCancellable { authRepository.loginProviders() }.getOrDefault(listOf(defaultProvider()))
            val restored = restoreResult.getOrNull()
            val activeSession = restored ?: authStore.activeSession()
            val selected = activeSession?.provider ?: authStore.state.value.selectedProvider ?: providers.firstOrNull() ?: defaultProvider()
            // The background refresh worker flags permanent credential death (invalid_grant /
            // revoked token): the stored session is unusable, so force a logged-out state with
            // a clear "log in again" message instead of failing silently on every launch.
            val backgroundRefreshNeedsRelogin =
                AndroidAuthRefreshWorker.consumeBackgroundRefreshNeedsRelogin(getApplication())
            val effectiveSession = activeSession.takeUnless { backgroundRefreshNeedsRelogin }
            val restoreError = when {
                backgroundRefreshNeedsRelogin -> getApplication<Application>().getString(R.string.auth_refresh_needs_relogin)
                else -> restoreResult.exceptionOrNull()?.message?.takeIf { activeSession == null }
            }
            _state.update {
                it.copy(
                    providers = providers,
                    selectedProvider = selected,
                    authSession = effectiveSession,
                    savedAccounts = authStore.state.value.sessions.map { session -> session.toSavedAccount() },
                    initializing = false,
                    launchPhase = "",
                    loadingGames = if (effectiveSession == null || deferInitialCatalogRefresh) false else it.loadingGames,
                    games = if (effectiveSession == null) emptyList() else it.games,
                    libraryGames = if (effectiveSession == null) emptyList() else it.libraryGames,
                    catalogResult = if (effectiveSession == null) CatalogBrowseResult(emptyList()) else it.catalogResult,
                    error = restoreError ?: it.error,
                )
            }
            if (effectiveSession != null && !deferInitialCatalogRefresh) {
                refreshAfterAuth(effectiveSession)
            }
            // Defer non-critical announcements fetch until after initial auth/first paint.
            if (!deferInitialCatalogRefresh) {
                checkAnnouncements()
            }
        }
    }

    private fun initialProviders(activeSession: AuthSession?): List<LoginProvider> =
        listOfNotNull(authStore.state.value.selectedProvider, activeSession?.provider, defaultProvider())
            .distinctBy { provider -> provider.code.uppercase(Locale.US) }

    private suspend fun restoreAuthSession(throwOnRefreshFailure: Boolean = false): Result<AuthSession?> =
        authRestoreMutex.withLock {
            runCatchingCancellable {
                authRepository.restore(
                    throwOnRefreshFailure = throwOnRefreshFailure,
                    removeExpiredSessionOnFailure = !throwOnRefreshFailure,
                )
            }
        }

    fun refreshAuthSessionIfNeeded() {
        if (authRefreshJob?.isActive == true) return
        val expectedUserId = state.value.authSession?.user?.userId ?: return
        authRefreshJob = viewModelScope.launch {
            try {
                val result = restoreAuthSession(throwOnRefreshFailure = true)
                val refreshed = result.getOrNull()
                if (refreshed != null) {
                    val tokenChanged = refreshed.tokens != state.value.authSession?.tokens
                    _state.update { current ->
                        if (current.authSession?.user?.userId != expectedUserId) {
                            current
                        } else {
                            current.copy(
                                authSession = refreshed,
                                selectedProvider = refreshed.provider,
                                savedAccounts = authStore.state.value.sessions.map { session -> session.toSavedAccount() },
                            )
                        }
                    }
                    if (tokenChanged) {
                        recordDebugEvent("auth", "Refreshed saved sign-in tokens in the background")
                    }
                }
                result.exceptionOrNull()?.let { error ->
                    recordDebugEvent("auth", "Background sign-in refresh failed error=${error.debugMessage()}")
                }
            } finally {
                authRefreshJob = null
            }
        }
    }

    fun setPage(page: AppPage) {
        _state.update { it.copy(page = page, selectedGame = null) }
    }

    fun setSearchOverlayActive(active: Boolean) {
        _state.update { if (it.searchOverlayActive == active) it else it.copy(searchOverlayActive = active) }
    }

    fun recordSettingsIconTap() {
        if (settingsDiagnosticTapTracker.recordTap(SystemClock.elapsedRealtime())) requestDiagnosticShare()
    }

    fun recordLoginIconTap() {
        if (!loginIconTapTracker.recordTap(SystemClock.elapsedRealtime())) return
        _state.update { it.copy(loginToolsVisible = true) }
    }

    fun dismissLoginTools() {
        _state.update { it.copy(loginToolsVisible = false) }
    }

    fun dismissDiagnosticShare() {
        _state.update { it.copy(diagnosticShare = DiagnosticShareState()) }
    }

    fun dismissSessionReport() {
        _state.update { it.copy(sessionReport = null) }
    }

    fun requestDiagnosticShare() {
        _state.update {
            it.copy(diagnosticShare = DiagnosticShareState(awaitingConsent = true))
        }
    }

    fun resetBugReportSubmission() {
        if (state.value.bugReportSubmission.uploading) return
        _state.update { it.copy(bugReportSubmission = BugReportSubmissionState()) }
    }

    fun submitBugReport(title: String, description: String) {
        if (state.value.bugReportSubmission.uploading) return
        _state.update {
            it.copy(bugReportSubmission = BugReportSubmissionState(uploading = true))
        }
        viewModelScope.launch {
            try {
                val logFileName = debugLogFileName()
                val metadata = buildAndroidBugReportMetadata(logFileName)
                val logBytes = withContext(Dispatchers.Default) {
                    sanitizedDebugLogText().toByteArray(Charsets.UTF_8)
                }
                val receipt = uploadAndroidBugReport(
                    http = http,
                    report = AndroidBugReport(
                        title = title,
                        description = description,
                        versionName = BuildConfig.VERSION_NAME,
                        versionCode = BuildConfig.VERSION_CODE.toString(),
                        metadata = metadata,
                        files = listOf(
                            AndroidBugReportAttachment(
                                fileName = logFileName,
                                contentType = "text/plain; charset=utf-8",
                                bytes = logBytes,
                            ),
                        ),
                    ),
                )
                recordDebugEvent("bug-report", "PrintedWaste bug report submitted")
                _state.update {
                    it.copy(
                        bugReportSubmission = BugReportSubmissionState(
                            submitted = true,
                            reference = receipt.reference,
                        ),
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                recordDebugEvent(
                    "bug-report",
                    "PrintedWaste bug report failed error=${error.debugMessage()}",
                )
                _state.update {
                    it.copy(
                        bugReportSubmission = BugReportSubmissionState(
                            error = error.message ?: "Could not send the bug report",
                        ),
                    )
                }
            }
        }
    }

    fun startLocalTvConnector() {
        if (!state.value.androidTvProfile) return
        settingsStore.update { it.copy(localTvRemoteEnabled = true) }
        localTvConnector.startHosting()
    }

    fun stopLocalTvConnector() {
        if (state.value.androidTvProfile) {
            settingsStore.update { it.copy(localTvRemoteEnabled = false) }
        }
        localTvConnector.stopHosting()
    }

    fun refreshLocalTvPairingCode() {
        if (!state.value.androidTvProfile || !state.value.settings.localTvRemoteEnabled) return
        localTvConnector.refreshPairingCode()
    }

    fun setLocalTvDeviceTrusted(trusted: Boolean) {
        if (!state.value.androidTvProfile) return
        localTvConnector.setPairedDeviceTrusted(trusted)
    }

    fun setLocalTvTrustRequested(requested: Boolean) {
        if (state.value.androidTvProfile) return
        localTvConnector.setPhoneTrustRequest(requested)
    }

    fun forgetLocalTvConnector() {
        localTvConnector.forgetPhoneTarget()
    }

    fun playOnLocalTv(game: GameInfo) {
        if (state.value.androidTvProfile) return
        localTvConnector.sendLaunch(gameTrackingKey(game), game.title)
    }

    fun signInLocalTv() {
        if (state.value.androidTvProfile) return
        val session = state.value.authSession ?: run {
            _state.update { it.copy(error = "Sign in on the phone first") }
            return
        }
        localTvConnector.sendSignIn(session)
    }

    fun switchLocalTvAccount(userId: String) {
        if (state.value.androidTvProfile) return
        val session = authStore.state.value.sessions.firstOrNull { it.user.userId == userId } ?: run {
            _state.update { it.copy(error = "That account is no longer available on this phone") }
            return
        }
        localTvConnector.sendSignIn(session)
    }

    fun sendLocalTvRemoteAction(action: String, value: String? = null) {
        if (state.value.androidTvProfile) return
        localTvConnector.sendRemoteAction(action, value)
    }

    private fun handleLocalTvRemoteRequest(request: LocalTvRemoteRequest) {
        recordDebugEvent("tv-remote", "Accepted encrypted action=${request.action}")
        when (request.action) {
            "open_stream_menu" -> _state.update {
                it.copy(remoteStreamMenuRequestToken = it.remoteStreamMenuRequestToken + 1)
            }
            "toggle_stream_stats" -> _state.update {
                it.copy(remoteStatsToggleRequestToken = it.remoteStatsToggleRequestToken + 1)
            }
            "stop_stream" -> stopStream()
            "apply_recommended" -> applyStreamPreset(StreamPreset.Recommended)
            "set_codec" -> request.value
                ?.let { value -> runCatching { VideoCodec.valueOf(value) }.getOrNull() }
                ?.let { codec -> updateStreamSettings { it.copy(codec = codec) } }
            "set_resolution" -> request.value
                ?.takeIf { streamAspectRatioForResolution(it) != null }
                ?.let { resolution ->
                    updateStreamSettings {
                        it.copy(
                            resolution = resolution,
                            aspectRatio = streamAspectRatioForResolution(resolution) ?: it.aspectRatio,
                        )
                    }
                }
            "set_fps" -> request.value?.toIntOrNull()
                ?.takeIf { it in setOf(30, 60, 120) }
                ?.let { fps -> updateStreamSettings { it.copy(fps = fps) } }
            "set_background" -> request.value?.toBooleanStrictOrNull()?.let { enabled ->
                settingsStore.update { it.copy(nerdCatalogBackground = enabled) }
            }
            "set_ui_sounds" -> request.value?.toBooleanStrictOrNull()?.let { enabled ->
                settingsStore.update { it.copy(controllerUiSounds = enabled) }
            }
            "set_safe_area" -> request.value?.toFloatOrNull()?.coerceIn(0f, 120f)?.let { padding ->
                settingsStore.update { it.copy(tvSafeAreaPaddingDp = padding) }
            }
            "set_hide_server_selector" -> request.value?.toBooleanStrictOrNull()?.let { hidden ->
                settingsStore.update { it.copy(hideServerSelector = hidden) }
            }
        }
    }

    private fun acceptLocalTvSignIn(transferredSession: AuthSession) {
        viewModelScope.launch {
            authStore.upsertSession(transferredSession)
            val restored = restoreAuthSession(throwOnRefreshFailure = true).getOrElse { error ->
                authStore.removeSession(transferredSession.user.userId)
                _state.update { it.copy(error = "Phone sign-in could not be verified: ${error.message.orEmpty()}") }
                return@launch
            } ?: run {
                authStore.removeSession(transferredSession.user.userId)
                _state.update { it.copy(error = "Phone sign-in could not be verified") }
                return@launch
            }
            _state.update {
                it.copy(
                    authSession = restored,
                    selectedProvider = restored.provider,
                    savedAccounts = authStore.state.value.sessions.map { saved -> saved.toSavedAccount() },
                    error = null,
                    loadingGames = true,
                )
            }
            Toast.makeText(getApplication(), "Signed in securely from phone", Toast.LENGTH_SHORT).show()
            recordDebugEvent("tv-connector", "Accepted encrypted local sign-in provider=${restored.provider.code}")
            refreshAfterAuth(restored)
        }
    }

    fun uploadDiagnosticShare() {
        if (state.value.diagnosticShare.uploading) return
        _state.update {
            it.copy(diagnosticShare = DiagnosticShareState(uploading = true))
        }
        viewModelScope.launch {
            val snapshot = state.value
            val summaryHeader = diagnosticSummaryHeader(snapshot)
            val sanitizedLog = sanitizedDebugLogText()
            // The last crash report is written by CrashReporter on the previous force close and is
            // already sanitized before it is stored; sanitizeDiagnosticExport runs over it again.
            val lastCrashReport = CrashReporter.lastReport(getApplication())
            val lastNativeCrashReport = NativeCrashReporter.lastReport(getApplication())
            val exitHistory = AndroidProcessExitDiagnostics.snapshot(getApplication())
            val payload = sanitizeDiagnosticExport(
                buildString {
                    appendLine(summaryHeader)
                    appendLine()
                    if (!lastCrashReport.isNullOrBlank()) {
                        appendLine("---- last crash ----")
                        appendLine(lastCrashReport)
                        appendLine()
                    }
                    if (!lastNativeCrashReport.isNullOrBlank()) {
                        appendLine("---- last native crash ----")
                        appendLine(lastNativeCrashReport)
                        appendLine()
                    }
                    val remoteIceLog = RemoteIceLog.readLog(getApplication())
                    if (!remoteIceLog.isNullOrBlank()) {
                        appendLine("---- remote ice candidate history ----")
                        appendLine(remoteIceLog)
                        appendLine()
                    }
                    appendLine("---- process exit history ----")
                    appendLine("availability=${exitHistory.availability} records=${exitHistory.records.size}")
                    for (record in exitHistory.records) {
                        appendLine("${record.timestamp} reason=${record.reasonCode}(${record.reason}) status=${record.status} pssKiB=${record.pssKiB} rssKiB=${record.rssKiB}")
                        record.description?.let { appendLine("  desc=${it.take(200)}") }
                    }
                    appendLine("json:")
                    appendLine(OpenNowJson.encodeToString(exitHistory))
                    appendLine()
                    append(sanitizedLog)
                },
            )
            runCatching { uploadAndroidDiagnosticPaste(http, payload) }
                .onSuccess { pasteUrl ->
                    _state.update {
                        it.copy(
                            diagnosticShare = DiagnosticShareState(
                                pasteUrl = pasteUrl,
                                clipboardSummary = "$summaryHeader\nPaste: $pasteUrl",
                            ),
                        )
                    }
                }
                .onFailure { error ->
                    if (error is CancellationException) {
                        _state.update { it.copy(diagnosticShare = it.diagnosticShare.copy(uploading = false)) }
                        throw error
                    }
                    _state.update {
                        it.copy(
                            diagnosticShare = DiagnosticShareState(
                                awaitingConsent = true,
                                error = error.message ?: "Could not upload diagnostics",
                            ),
                        )
                    }
                }
        }
    }

    private fun diagnosticSummaryHeader(snapshot: OpenNowUiState): String {
        val recommendation = deviceRecommendation
        val model = listOf(Build.MANUFACTURER, Build.MODEL)
            .map(String::trim)
            .filter(String::isNotBlank)
            .distinct()
            .joinToString(" ")
        val accountType = snapshot.subscriptionInfo?.membershipTier
            ?: snapshot.authSession?.user?.membershipTier
            ?: "Unknown"
        val provider = snapshot.authSession?.provider?.displayName?.takeIf { it.isNotBlank() } ?: "Unknown"
        return buildString {
            appendLine("NanaPlay Android ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Client: ${if (snapshot.androidTvProfile) "Android TV" else "Android mobile"}")
            appendLine("Hardware: $model · Android ${Build.VERSION.RELEASE}")
            appendLine("Screen: ${recommendation?.displayWidth ?: "?"}x${recommendation?.displayHeight ?: "?"} · processors ${recommendation?.processorCount ?: "?"} · memory ${recommendation?.totalMemoryMiB?.let { "$it MiB" } ?: "unknown"}")
            appendLine("Membership: $provider · $accountType")
            appendLine("Profile: ${snapshot.settings.streamPreset} · ${snapshot.settings.stream.resolution}@${snapshot.settings.stream.fps} · ${snapshot.settings.stream.codec} · ${snapshot.settings.stream.maxBitrateMbps} Mbps")
            append("Status: ${snapshot.streamStatus} · ${snapshot.error?.take(160)?.let(::sanitizeDiagnosticExport) ?: "no current error"}")
        }
    }

    fun openAndroidUpdateSettings() {
        _state.update {
            it.copy(
                page = AppPage.Settings,
                selectedGame = null,
                settingsRouteTarget = SettingsRouteTarget.General,
            )
        }
    }

    fun openStreamSettings() {
        _state.update {
            it.copy(
                page = AppPage.Settings,
                selectedGame = null,
                settingsReturnGame = null,
                settingsReturnQuickLaunch = false,
                settingsReturnOneSessionOverride = null,
                settingsRouteTarget = SettingsRouteTarget.Stream,
            )
        }
    }

    fun openStreamSettingsFromGameDialog() {
        _state.update { current ->
            val game = current.pendingPrintedWasteGame ?: return@update current
            current.copy(
                settingsReturnGame = game,
                settingsReturnQuickLaunch = current.quickLaunchMode,
                settingsReturnOneSessionOverride = current.pendingOneSessionOverride,
                pendingPrintedWasteGame = null,
                page = AppPage.Settings,
                selectedGame = null,
                settingsRouteTarget = SettingsRouteTarget.Stream,
            )
        }
    }

    fun returnFromStreamSettingsToGameDialog() {
        val snapshot = state.value
        val game = snapshot.settingsReturnGame ?: return
        _state.update { current ->
            current.copy(
                page = AppPage.Home,
                pendingPrintedWasteGame = game,
                quickLaunchMode = current.settingsReturnQuickLaunch,
                pendingOneSessionOverride = current.settingsReturnOneSessionOverride,
                settingsReturnGame = null,
                settingsReturnQuickLaunch = false,
                settingsReturnOneSessionOverride = null,
                settingsRouteTarget = null,
            )
        }
    }

    fun openCatalogFromQuickLaunch() {
        val shouldRefresh = deferInitialCatalogRefresh
        deferInitialCatalogRefresh = false
        openedFromShortcutColdStart = false
        quickLaunchGeneration++
        quickLaunchJob?.cancel()
        quickLaunchJob = null
        printedWasteJob?.cancel()
        printedWasteJob = null
        _state.update {
            it.copy(
                pendingPrintedWasteGame = null,
                quickLaunchMode = false,
                pendingQuickLaunchResolving = false,
                pendingOneSessionOverride = null,
                printedWasteLoading = false,
                printedWasteError = null,
                page = defaultLaunchAppPage(it.settings),
            )
        }
        val session = state.value.authSession
        if (shouldRefresh && session != null) {
            viewModelScope.launch {
                refreshAfterAuth(session)
            }
        }
        checkAnnouncements()
    }

    fun selectPendingPrintedWasteVariant(variantId: String) {
        _state.update { current ->
            val game = current.pendingPrintedWasteGame ?: return@update current
            current.copy(pendingPrintedWasteGame = game.withSelectedVariant(variantId))
        }
    }

    fun updateGameStreamSettings(gameId: String, transform: (StreamSettings) -> StreamSettings) {
        val snapshot = state.value
        settingsStore.update { current ->
            val base = current.perGameSettings[gameId] ?: current.stream
            val updated = transform(base)
                .withAndroidSettingsAvailability()
                .withFpsAllowed(snapshot.subscriptionInfo, snapshot.authSession?.user?.membershipTier)
                .withCodecColorCompatibility()
            current.copy(perGameSettings = current.perGameSettings + (gameId to updated))
        }
    }

    fun resetGameStreamSettings(gameId: String) {
        settingsStore.update { current ->
            current.copy(perGameSettings = current.perGameSettings - gameId)
        }
    }

    fun consumeSettingsRouteTarget(target: SettingsRouteTarget) {
        _state.update { current ->
            if (current.settingsRouteTarget == target) {
                current.copy(settingsRouteTarget = null)
            } else {
                current
            }
        }
    }

    fun handleControllerBackNavigation() {
        _state.update { current ->
            when {
                current.pendingStoreChoiceGame != null -> current.copy(pendingStoreChoiceGame = null)
                current.pendingPrintedWasteGame != null -> current.copy(
                    pendingPrintedWasteGame = null,
                    printedWasteLoading = false,
                    printedWasteError = null,
                )
                current.selectedGame != null -> current.copy(selectedGame = null)
                current.page != AppPage.Home -> current.copy(page = AppPage.Home, selectedGame = null)
                else -> current
            }
        }
    }

    fun selectProvider(provider: LoginProvider) {
        if (!provider.supportsDeviceCodeLogin && state.value.deviceLoginPrompt != null) {
            loginJob?.cancel()
            loginJob = null
        }
        _state.update {
            it.copy(
                selectedProvider = provider,
                deviceLoginPrompt = if (provider.supportsDeviceCodeLogin) it.deviceLoginPrompt else null,
                launchPhase = if (provider.supportsDeviceCodeLogin) it.launchPhase else "",
            )
        }
    }

    fun login(provider: LoginProvider = state.value.selectedProvider) {
        loginJob?.cancel()
        loginJob = viewModelScope.launch {
            val useDeviceCode = state.value.androidTvProfile && provider.supportsDeviceCodeLogin
            _state.update {
                it.copy(
                    error = null,
                    launchPhase = if (useDeviceCode) "Requesting TV sign-in code" else "Opening ${provider.displayName} login",
                    deviceLoginPrompt = null,
                )
            }
            runCatching {
                loginWithBestAvailableMethod(provider, useDeviceCode)
            }
                .onSuccess { session ->
                    completeLogin(session)
                }
                .onFailure { error ->
                    if (error is CancellationException) return@onFailure
                    _state.update { it.copy(error = error.message ?: "Login failed", launchPhase = "", deviceLoginPrompt = null) }
                }
        }
    }

    fun loginWithCode(provider: LoginProvider = state.value.selectedProvider) {
        if (!provider.supportsDeviceCodeLogin) {
            login(provider)
            return
        }
        loginJob?.cancel()
        loginJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    error = null,
                    launchPhase = "Requesting sign-in code",
                    deviceLoginPrompt = null,
                )
            }
            runCatching {
                loginWithDeviceCode(provider)
            }
                .onSuccess { session ->
                    completeLogin(session, loginMethod = "device_code")
                }
                .onFailure { error ->
                    if (error is CancellationException) return@onFailure
                    _state.update { it.copy(error = error.message ?: "Code sign-in failed", launchPhase = "", deviceLoginPrompt = null) }
                }
        }
    }

    fun loginWithToken(tokenInput: String, provider: LoginProvider = state.value.selectedProvider) {
        loginJob?.cancel()
        loginJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    error = null,
                    launchPhase = "Checking sign-in token",
                    deviceLoginPrompt = null,
                    loginToolsVisible = false,
                )
            }
            runCatching { authRepository.loginWithToken(provider, tokenInput) }
                .onSuccess { session -> completeLogin(session, loginMethod = "token") }
                .onFailure { error ->
                    if (error is CancellationException) return@onFailure
                    _state.update {
                        it.copy(
                            error = error.message ?: "Token sign-in failed",
                            launchPhase = "",
                            deviceLoginPrompt = null,
                        )
                    }
                }
        }
    }

    private suspend fun completeLogin(session: AuthSession, loginMethod: String? = null) {
        _state.update {
            it.copy(
                authSession = session,
                selectedProvider = session.provider,
                savedAccounts = authStore.state.value.sessions.map { saved -> saved.toSavedAccount() },
                launchPhase = "",
                deviceLoginPrompt = null,
                error = null,
                page = defaultLaunchAppPage(),
                loginToolsVisible = false,
            )
        }
        OpenNowAnalytics.capture(
            event = "user_logged_in",
            properties = buildMap {
                put("provider", session.provider.code)
                put("membership_tier", session.user.membershipTier)
                loginMethod?.let { put("login_method", it) }
            },
        )
        refreshAfterAuth(session)
    }

    private suspend fun loginWithBestAvailableMethod(provider: LoginProvider, useDeviceCode: Boolean): AuthSession {
        if (useDeviceCode) {
            return loginWithDeviceCode(provider)
        }

        return try {
            authRepository.login(provider) {
                _state.update { it.copy(launchPhase = LOGIN_PHASE_GETTING_TOKENS, error = null) }
            }
        } catch (error: Throwable) {
            if (error is CancellationException || !isLoopbackLoginFailure(error)) {
                throw error
            }
            if (!provider.supportsDeviceCodeLogin) {
                throw error
            }
            _state.update {
                it.copy(
                    launchPhase = "Requesting sign-in code",
                    error = "Browser sign-in could not reach the local callback. Use this code to finish sign-in.",
                )
            }
            loginWithDeviceCode(provider, clearErrorOnPrompt = false)
        }
    }

    private suspend fun loginWithDeviceCode(provider: LoginProvider, clearErrorOnPrompt: Boolean = true): AuthSession =
        authRepository.loginWithDeviceCode(provider) { prompt ->
            _state.update {
                it.copy(
                    deviceLoginPrompt = prompt,
                    launchPhase = "Waiting for sign-in",
                    error = if (clearErrorOnPrompt) null else it.error,
                )
            }
        }

    private fun isLoopbackLoginFailure(error: Throwable): Boolean {
        val message = generateSequence(error) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" ")
            .lowercase()
        return "oauth callback" in message ||
            "callback ports" in message ||
            "local callback" in message ||
            "localhost" in message ||
            "127.0.0.1" in message
    }

    fun cancelLogin() {
        loginJob?.cancel()
        loginJob = null
        _state.update { it.copy(launchPhase = "", deviceLoginPrompt = null) }
    }

    fun logout() {
        viewModelScope.launch {
            pendingActiveSessionLaunch = null
            OpenNowAnalytics.capture(event = "user_logged_out")
            cancelAccountScopedJobs()
            OpenNowAnalytics.reset()
            authRepository.logout()
            val nextSession = authStore.activeSession()
            _state.update {
                it.copy(
                    authSession = nextSession,
                    selectedProvider = nextSession?.provider ?: it.selectedProvider,
                    savedAccounts = authStore.state.value.sessions.map { saved -> saved.toSavedAccount() },
                    subscriptionInfo = null,
                    accountConnectors = emptyList(),
                    loadingAccountConnectors = false,
                    connectorActionStore = null,
                    games = emptyList(),
                    libraryGames = emptyList(),
                    catalogResult = CatalogBrowseResult(emptyList()),
                    libraryFilterIds = emptyList(),
                    streamSession = null,
                    activeStreamSettings = null,
                    activeSession = null,
                    activeSessionDecision = null,
                    deviceLoginPrompt = null,
                    pendingStoreChoiceGame = null,
                    page = AppPage.Home,
                )
            }
            if (nextSession != null) {
                refreshAfterAuth(nextSession)
            }
        }
    }

    fun switchAccount(userId: String) {
        viewModelScope.launch {
            pendingActiveSessionLaunch = null
            _state.update { it.copy(settingsRefreshing = true, error = null) }
            try {
                authStore.setActiveSession(userId)
                val sessionResult = restoreAuthSession()
                val session = sessionResult.getOrElse { error ->
                    _state.update { current ->
                        current.copy(
                            authSession = authStore.activeSession(),
                            savedAccounts = authStore.state.value.sessions.map { saved -> saved.toSavedAccount() },
                            error = error.message ?: "Could not refresh the selected account. Please sign in again.",
                            settingsRefreshing = false,
                        )
                    }
                    recordDebugEvent("auth", "Account switch refresh failed error=${error.debugMessage()}")
                    return@launch
                }
                if (session == null) {
                    // target session was expired/invalid and got removed.
                    // Fall back to whatever active session is left.
                    val fallbackSession = restoreAuthSession().getOrNull()
                    _state.update { current ->
                        current.copy(
                            authSession = fallbackSession,
                            selectedProvider = fallbackSession?.provider ?: current.selectedProvider,
                            savedAccounts = authStore.state.value.sessions.map { saved -> saved.toSavedAccount() },
                            subscriptionInfo = null,
                            accountConnectors = emptyList(),
                            loadingAccountConnectors = false,
                            connectorActionStore = null,
                            games = emptyList(),
                            libraryGames = emptyList(),
                            catalogResult = CatalogBrowseResult(emptyList()),
                            libraryFilterIds = emptyList(),
                            selectedGame = null,
                            activeSession = null,
                            activeSessionDecision = null,
                            error = "Failed to switch account: session expired. Please log in again.",
                            page = AppPage.Home,
                            settingsRefreshing = false,
                        )
                    }
                    return@launch
                }
                cancelAccountScopedJobs()
                _state.update { current ->
                    current.copy(
                        authSession = session,
                        selectedProvider = session.provider,
                        savedAccounts = authStore.state.value.sessions.map { saved -> saved.toSavedAccount() },
                        subscriptionInfo = null,
                        accountConnectors = emptyList(),
                        loadingAccountConnectors = false,
                        connectorActionStore = null,
                        games = emptyList(),
                        libraryGames = emptyList(),
                        catalogResult = CatalogBrowseResult(emptyList()),
                        libraryFilterIds = emptyList(),
                        selectedGame = null,
                        activeSession = null,
                        activeSessionDecision = null,
                        error = null,
                        page = AppPage.Home,
                        settingsRefreshing = false,
                    )
                }
                OpenNowAnalytics.capture(
                    event = "account_switched",
                    properties = mapOf(
                        "provider" to session.provider.code,
                        "membership_tier" to session.user.membershipTier,
                    ),
                )
                refreshAfterAuth(session)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _state.update { current ->
                    current.copy(
                        error = e.message ?: "Failed to switch account",
                        settingsRefreshing = false,
                    )
                }
            }
        }
    }

    fun logoutAll() {
        cancelAccountScopedJobs()
        pendingActiveSessionLaunch = null
        authRepository.logoutAll()
        _state.update {
            it.copy(
                authSession = null,
                savedAccounts = emptyList(),
                subscriptionInfo = null,
                accountConnectors = emptyList(),
                loadingAccountConnectors = false,
                connectorActionStore = null,
                games = emptyList(),
                libraryGames = emptyList(),
                catalogResult = CatalogBrowseResult(emptyList()),
                libraryFilterIds = emptyList(),
                streamSession = null,
                activeStreamSettings = null,
                activeSession = null,
                activeSessionDecision = null,
                deviceLoginPrompt = null,
                pendingStoreChoiceGame = null,
                page = AppPage.Home,
            )
        }
    }

    fun refreshGames() {
        val session = state.value.authSession ?: return
        viewModelScope.launch {
            refreshAfterAuth(session, keepRefreshVisibleWithCache = true)
        }
    }

    fun setCatalogSearch(query: String) {
        _state.update { it.copy(catalogSearch = query) }
        if (query.isNotBlank()) {
            OpenNowAnalytics.capture(
                event = "catalog_searched",
                properties = mapOf("query" to query),
            )
        }
        // NanaPlay 1.0.25: Classic search filters LOCALLY from the already-loaded
        // catalog (see HomeScreen visibleGames) — instant like Console mode.
        // No network refresh per keystroke: on slow/bad networks the debounced
        // re-fetch made results lag or never appear. Network refresh stays for
        // manual refresh, sort/filter changes and catalog updates.
        // 1.0.82: server-side fallback lives in searchCatalogOnServer(),
        // triggered by HomeScreen only when the local union matches nothing.
    }

    /**
     * 1.0.82: one-shot server-side catalog search, used as a fallback when the
     * local union (MAIN panel + cached catalog) matches nothing. Results are
     * MERGED into catalogResult (never replacing it), so clearing the query
     * needs no restore, no per-game settings are pruned, and no refresh loop
     * can form. Stale responses are dropped if the query changed mid-flight.
     */
    fun searchCatalogOnServer(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        catalogServerSearchJob?.cancel()
        catalogServerSearchJob = viewModelScope.launch {
            val auth = state.value.authSession ?: return@launch
            val baseUrl = effectiveStreamingBaseUrl(auth)
            _state.update { it.copy(loadingGames = true) }
            runCatching {
                withContext(Dispatchers.IO) {
                    withGfnCatalogAuth(auth) { token ->
                        catalogRepository.browseCatalog(
                            token = token,
                            providerStreamingBaseUrl = baseUrl,
                            searchQuery = trimmed,
                            maxPages = 1,
                        )
                    }
                }
            }.onSuccess { result ->
                if (state.value.catalogSearch.trim() != trimmed) {
                    _state.update { it.copy(loadingGames = false) }
                    return@onSuccess
                }
                _state.update {
                    val merged = (it.catalogResult.games + result.games).distinctBy { g -> g.id }
                    it.copy(
                        catalogResult = it.catalogResult.copy(games = merged),
                        loadingGames = false,
                    )
                }
            }.onFailure { error ->
                if (error is CancellationException) return@onFailure
                _state.update { it.copy(loadingGames = false) }
            }
        }
    }

    fun setLibrarySearch(query: String) {
        _state.update { it.copy(librarySearch = query) }
    }

    fun toggleLibraryFilter(filterId: String) {
        _state.update {
            val filters = if (filterId in it.libraryFilterIds) it.libraryFilterIds - filterId else it.libraryFilterIds + filterId
            it.copy(libraryFilterIds = filters)
        }
    }

    fun clearLibraryFilters() {
        _state.update { it.copy(libraryFilterIds = emptyList()) }
    }

    fun setCatalogSort(sortId: String) {
        _state.update { it.copy(catalogSortId = sortId) }
        refreshCatalogDebounced()
    }

    fun toggleCatalogFilter(filterId: String) {
        val adding = filterId !in state.value.catalogFilterIds
        _state.update {
            val filters = if (filterId in it.catalogFilterIds) it.catalogFilterIds - filterId else it.catalogFilterIds + filterId
            it.copy(catalogFilterIds = filters)
        }
        OpenNowAnalytics.capture(
            event = "catalog_filter_applied",
            properties = mapOf(
                "filter_id" to filterId,
                "action" to if (adding) "add" else "remove",
            ),
        )
        refreshCatalogDebounced()
    }

    fun clearCatalogFilters() {
        _state.update { it.copy(catalogFilterIds = emptyList()) }
        refreshCatalogDebounced()
    }

    fun selectGame(game: GameInfo) {
        _state.update { it.copy(selectedGame = game) }
        OpenNowAnalytics.capture(
            event = "game_selected",
            properties = mapOf(
                "game_id" to game.id,
                "game_title" to game.title,
            ),
        )
    }

    fun clearSelectedGame() {
        _state.update { it.copy(selectedGame = null) }
    }

    fun updateSettings(next: AppSettings) {
        settingsStore.update { current -> next.copy(gameTouchLayouts = current.gameTouchLayouts) }
    }

    internal fun restoreSettingsBackup(backup: AppSettings): Boolean {
        return runCatching {
            settingsStore.update {
                backup.withCurrentStreamPresentationDefaults(state.value.androidTvProfile)
            }
            recordDebugEvent("settings", "Restored settings backup")
            true
        }.getOrDefault(false)
    }

    internal fun createGameTouchLayout(gameKey: String, name: String) {
        settingsStore.update { it.createGameTouchLayout(gameKey, name) }
    }

    internal fun addGameTouchLayout(gameKey: String, name: String, controls: AndroidTouchSettings) {
        settingsStore.update { it.addGameTouchLayout(gameKey, name, controls) }
    }

    internal fun selectGameTouchLayout(gameKey: String, layoutId: String?) {
        settingsStore.update { it.selectGameTouchLayout(gameKey, layoutId) }
    }

    internal fun deleteGameTouchLayout(gameKey: String, layoutId: String) {
        settingsStore.update { it.deleteGameTouchLayout(gameKey, layoutId) }
    }

    internal fun updateTouchLayout(
        gameKey: String?,
        layoutId: String?,
        transform: (AndroidTouchSettings) -> AndroidTouchSettings,
    ) {
        settingsStore.update { it.updateTouchLayout(gameKey, layoutId, transform) }
    }

    /**
     * F-11: atomic read-modify-write for partial in-stream updates (drag-end callbacks).
     * Unlike [updateSettings], which replaces the whole object with the given snapshot,
     * this runs [transform] on the store's latest value, so a stale closure can never
     * revert unrelated fields. The transform must be pure (see SettingsStore.update).
     * Full-object writes from the Settings screens keep using [updateSettings].
     */
    fun updateSettingsTransform(transform: (AppSettings) -> AppSettings) {
        settingsStore.update(transform)
    }

    /** 1.0.49: update Control Center button order. */
    fun updateControlCenterOrder(order: List<String>) {
        val current = state.value.settings
        updateSettings(current.copy(controlCenterOrder = order))
    }

    /** 1.0.49: toggle Control Center button visibility. */
    fun toggleControlCenterHidden(key: String) {
        val current = state.value.settings
        val defaults = listOf("home", "library", "settings")
        val order = (current.controlCenterOrder.filter { it in defaults } + defaults).distinct().toMutableList()
        val hidden = current.controlCenterHidden.filter { it in defaults }.toMutableSet()
        if (key in hidden) hidden.remove(key) else hidden.add(key)
        // Keep at least one visible
        val visibleCount = order.count { it !in hidden }
        if (visibleCount > 0) {
            updateSettings(current.copy(controlCenterOrder = order, controlCenterHidden = hidden))
        }
    }

    /** 1.0.49: move Control Center button up/down in order. */
    fun moveControlCenterButton(key: String, direction: Int) {
        val current = state.value.settings
        val defaults = listOf("home", "library", "settings")
        val order = (current.controlCenterOrder.filter { it in defaults } + defaults).distinct().toMutableList()
        val idx = order.indexOf(key)
        val newIdx = (idx + direction).coerceIn(0, order.size - 1)
        if (idx >= 0 && newIdx != idx) {
            order.removeAt(idx)
            order.add(newIdx, key)
            updateSettings(current.copy(controlCenterOrder = order))
        }
    }

    fun checkAndroidUpdate() {
        startAndroidUpdateCheck(automatic = false)
    }

    fun dismissAndroidUpdateNotice() {
        val key = androidUpdateNoticeKey(state.value.androidUpdate) ?: return
        androidUpdateNoticeStore.dismiss(key)
        _state.update { it.copy(dismissedAndroidUpdateNoticeKey = key) }
    }

    fun downloadAndroidUpdate() {
        if (androidUpdateJob?.isActive == true || !state.value.androidUpdate.canDownload) return
        OpenNowAnalytics.capture(event = "app_update_downloaded")
        androidUpdateJob = viewModelScope.launch {
            appUpdater.downloadUpdate()
        }
    }

    fun performAndroidUpdatePrimaryAction() {
        val update = state.value.androidUpdate
        if (update.canOpenPlayStore) {
            OpenNowAnalytics.capture(
                event = "app_update_opened_play_store",
                properties = buildMap {
                    put("current_version_code", update.currentVersionCode)
                    update.availableVersionCode?.let { put("available_version_code", it) }
                },
            )
            appUpdater.openPlayStoreListing()
        } else {
            downloadAndroidUpdate()
        }
    }

    fun installAndroidUpdate() {
        if (!state.value.androidUpdate.canInstall) return
        appUpdater.installDownloadedUpdate()
    }

    private fun startAndroidUpdateAutoChecks() {
        if (androidUpdateAutoJob?.isActive == true) return
        if (!state.value.androidUpdate.updateChecksSupported) return
        androidUpdateAutoJob = viewModelScope.launch {
            delay(ANDROID_UPDATE_LAUNCH_CHECK_DELAY_MS)
            while (true) {
                runAutomaticAndroidUpdateCheck()
                delay(ANDROID_UPDATE_PERIODIC_CHECK_INTERVAL_MS)
            }
        }
    }

    private suspend fun runAutomaticAndroidUpdateCheck() {
        if (!state.value.androidUpdate.updateChecksSupported) return
        if (!state.value.settings.autoCheckForUpdates) return
        waitForAndroidUpdateCheckWindow()
        val snapshot = state.value
        if (!snapshot.settings.autoCheckForUpdates || !snapshot.androidUpdate.shouldRunAutomaticCheck()) return
        startAndroidUpdateCheck(automatic = true)?.join()
    }

    private suspend fun waitForAndroidUpdateCheckWindow() {
        while (state.value.isAndroidUpdateCheckBlockedByStream()) {
            delay(ANDROID_UPDATE_STREAMING_RETRY_DELAY_MS)
        }
    }

    private fun startAndroidUpdateCheck(automatic: Boolean): Job? {
        if (androidUpdateJob?.isActive == true) return null
        if (!state.value.androidUpdate.updateChecksSupported) return null
        if (state.value.isAndroidUpdateCheckBlockedByStream()) {
            if (!automatic) {
                appUpdater.markCheckDeferredForStreaming()
            }
            return null
        }
        return viewModelScope.launch {
            if (state.value.isAndroidUpdateCheckBlockedByStream()) {
                if (!automatic) {
                    appUpdater.markCheckDeferredForStreaming()
                }
                return@launch
            }
            appUpdater.checkForUpdate()
        }.also { job ->
            androidUpdateJob = job
        }
    }

    private fun cancelAndroidUpdateCheckForStreaming() {
        if (state.value.androidUpdate.status != AndroidUpdateStatus.Checking) return
        androidUpdateJob?.cancel()
        androidUpdateJob = null
        appUpdater.markCheckDeferredForStreaming()
    }

    fun refreshSettings() {
        if (settingsRefreshJob?.isActive == true) return
        settingsRefreshJob = viewModelScope.launch {
            _state.update { it.copy(settingsRefreshing = true, error = null) }
            try {
                val updateJob = startAndroidUpdateCheck(automatic = false)
                val session = state.value.authSession
                val accountJob = session?.let { activeSession ->
                    launch { refreshSettingsAccountData(activeSession) }
                }
                val accountConnectorsJob = session?.let { activeSession ->
                    launch { refreshAccountConnectors(activeSession) }
                }
                updateJob?.join()
                accountJob?.join()
                accountConnectorsJob?.join()
            } finally {
                _state.update { it.copy(settingsRefreshing = false) }
            }
        }
    }

    fun resetSettings() {
        Toast.makeText(getApplication(), "Clearing app data and relaunching NanaPlay", Toast.LENGTH_SHORT).show()
        wipeAppDataAndRelaunch(getApplication())
    }

    fun resetStreamTutorial() {
        settingsStore.update { it.copy(androidStreamGuideDismissed = false) }
        Toast.makeText(getApplication(), "Tutorial will show on the next stream", Toast.LENGTH_SHORT).show()
    }

    fun clearCatalogCache() {
        viewModelScope.launch {
            val removed = withContext(Dispatchers.IO) { catalogCacheStore.clear() }
            Toast.makeText(
                getApplication(),
                if (removed == 0) "Game cache was already clear" else "Cleared game cache",
                Toast.LENGTH_SHORT,
            ).show()
            state.value.authSession?.let { refreshAfterAuth(it) }
        }
    }

    fun refreshAccountConnectors() {
        val session = state.value.authSession ?: return
        viewModelScope.launch {
            refreshAccountConnectors(session)
        }
    }

    private suspend fun refreshAccountConnectors(session: AuthSession) {
        accountConnectorRefreshMutex.withLock {
            val token = accountConnectorAuthToken(session)
            _state.update { it.copy(loadingAccountConnectors = true) }
            runCatching { accountConnectorRepository.fetchConnectors(token) }
                .onSuccess { connectors ->
                    _state.update { it.copy(accountConnectors = connectors, loadingAccountConnectors = false) }
                }
                .onFailure { error ->
                    if (error is CancellationException) return@onFailure
                    _state.update { it.copy(loadingAccountConnectors = false, error = error.message ?: "Failed to load account connections") }
                }
        }
    }

    private suspend fun refreshSettingsAccountData(session: AuthSession) {
        val token = accountConnectorAuthToken(session)
        coroutineScope {
            val subscription = async {
                runCatchingCancellable {
                    val vpcId = catalogRepository.getVpcId(token, session.provider.streamingServiceUrl)
                    subscriptionRepository.fetchSubscription(token, session.user.userId, vpcId)
                }.getOrNull()
            }
            val regions = async {
                runCatchingCancellable { fetchDynamicRegions(http, token, session.provider.streamingServiceUrl).first }
                    .getOrDefault(emptyList())
            }
            val fetchedSubscription = subscription.await()
            persistSubscriptionTier(session, fetchedSubscription)
            val fetchedRegions = regions.await()
            _state.update { current ->
                current.copy(
                    authSession = current.authSession
                        ?.takeIf { it.user.userId == session.user.userId }
                        ?: current.authSession,
                    savedAccounts = savedAccountsSnapshot(),
                    subscriptionInfo = fetchedSubscription ?: current.subscriptionInfo,
                    regions = fetchedRegions.ifEmpty { current.regions },
                )
            }
        }
    }

    fun connectAccountConnector(store: String, openUrl: (String) -> Unit) {
        val session = state.value.authSession ?: return
        viewModelScope.launch {
            val token = accountConnectorAuthToken(session)
            _state.update { it.copy(connectorActionStore = store, error = null) }
            runCatching { withTimeout(20_000L) { accountConnectorRepository.loginUrl(store, token) } }
                .onSuccess { url ->
                    _state.update { it.copy(connectorActionStore = null) }
                    openUrl(url)
                    refreshAccountConnectorsAfterLinking()
                }
                .onFailure { error ->
                    if (error is TimeoutCancellationException) {
                        val message = "Store connection request timed out"
                        Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
                        _state.update { it.copy(connectorActionStore = null, error = message) }
                        return@onFailure
                    }
                    if (error is CancellationException) return@onFailure
                    val message = error.message ?: "Failed to start store connection"
                    Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
                    _state.update { it.copy(connectorActionStore = null, error = message) }
                }
        }
    }

    private suspend fun accountConnectorAuthToken(session: AuthSession): String =
        authRepository.restore(forceRefresh = false)?.tokens?.let { it.idToken ?: it.accessToken }
            ?: (session.tokens.idToken ?: session.tokens.accessToken)

    private suspend fun launchAuthToken(expected: AuthSession): String {
        val refreshed = authSessionForLaunch(
            expected = expected,
            load = { authStore.reload(); authStore.activeSession() },
            refresh = { restoreAuthSession(throwOnRefreshFailure = true).getOrThrow() },
        )
        val current = checkNotNull(state.value.authSession) { "Please log in again before starting a game." }
        check(current.user.userId == expected.user.userId && current.provider.idpId == expected.provider.idpId) {
            "The signed-in account changed. Start the game again."
        }
        _state.update { it.copy(authSession = current.copy(tokens = refreshed.tokens), savedAccounts = savedAccountsSnapshot()) }
        return refreshed.tokens.idToken ?: refreshed.tokens.accessToken
    }

    private fun refreshAccountConnectorsAfterLinking() {
        viewModelScope.launch {
            repeat(6) { attempt ->
                delay(if (attempt == 0) 5_000L else 10_000L)
                val session = state.value.authSession ?: return@launch
                refreshAccountConnectors(session)
            }
        }
    }

    fun disconnectAccountConnector(store: String) {
        val session = state.value.authSession ?: return
        viewModelScope.launch {
            val token = accountConnectorAuthToken(session)
            _state.update { it.copy(connectorActionStore = store, error = null) }
            runCatching { accountConnectorRepository.disconnect(store, token) }
                .onSuccess {
                    Toast.makeText(getApplication(), "Store disconnected", Toast.LENGTH_SHORT).show()
                    _state.update { it.copy(connectorActionStore = null) }
                    refreshAccountConnectors()
                }
                .onFailure { error ->
                    if (error is CancellationException) return@onFailure
                    val message = error.message ?: "Failed to disconnect store"
                    Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
                    _state.update { it.copy(connectorActionStore = null, error = message) }
                }
        }
    }

    fun updateGameLanguage(language: String) {
        settingsStore.update { current -> current.copy(stream = current.stream.copy(gameLanguage = language)) }
    }

    fun updateStreamSettings(transform: (StreamSettings) -> StreamSettings) {
        val snapshot = state.value
        settingsStore.update {
            it.copy(
                stream = transform(it.stream)
                    .withAndroidSettingsAvailability()
                    .withFpsAllowed(snapshot.subscriptionInfo, snapshot.authSession?.user?.membershipTier),
                streamPreset = StreamPreset.Custom,
            )
        }
    }

    fun updateDlssOverrides(transform: (DlssOverrides) -> DlssOverrides) {
        settingsStore.update { current ->
            current.copy(dlssOverrides = transform(current.dlssOverrides).normalized())
        }
    }

    private fun dlssOverridesRequest(): JsonObject? {
        val snapshot = state.value
        if (snapshot.authSession == null) return null
        val entitlements = snapshot.subscriptionInfo?.availableDlssOverrides(
            snapshot.authSession?.user?.membershipTier.orEmpty(),
        )
        return snapshot.settings.dlssOverrides.sessionRequest(entitlements)
    }

    fun refreshRegionPings() {
        val snapshot = state.value
        if (snapshot.regionPingsLoading || snapshot.regions.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(regionPingsLoading = true) }
            val pings = runCatchingCancellable {
                withContext(Dispatchers.IO) {
                    printedWasteRepository.pingRegions(snapshot.regions).associate { it.url to it.pingMs }
                }
            }.getOrDefault(emptyMap())
            _state.update { current ->
                current.copy(
                    regionPings = if (pings.isNotEmpty()) pings else current.regionPings,
                    regionPingsLoading = false,
                )
            }
        }
    }

    internal suspend fun runNetworkDiagnostics(
        includeSpeed: Boolean,
        onStep: (NetworkTestStep) -> Unit,
    ): NetworkTestResult {
        val snapshot = state.value
        val session = snapshot.authSession
        val provider = session?.provider ?: snapshot.selectedProvider
        val token = session?.let { runCatchingCancellable { accountConnectorAuthToken(it) }.getOrNull() }
        val result = testGfnNetwork(
            context = getApplication(),
            http = http,
            provider = provider,
            token = token,
            fallbackRegions = snapshot.regions,
            includeSpeed = includeSpeed,
            onStep = onStep,
        )
        if (result.regions.isNotEmpty()) {
            val measuredPings = result.regions.associate { it.region.url to it.ping }
            _state.update { current ->
                current.copy(
                    regions = current.regions.ifEmpty { result.regions.map { it.region } },
                    regionPings = current.regionPings + measuredPings,
                )
            }
        }
        return result
    }

    fun applyStreamPreset(preset: StreamPreset) {
        val snapshot = state.value
        settingsStore.update { settings ->
            val presetStream = (if (preset == StreamPreset.Recommended) {
                (deviceRecommendation ?: recommendedAndroidStreamProfile(getApplication(), snapshot.codecReport)).stream
                    .withoutExperimentalTransportRequests()
            } else {
                settings.stream.applyingStreamPreset(preset)
            }).withUserStreamOptionsFrom(settings.stream)
            settings.copy(
                streamPreset = preset,
                stream = presetStream
                    .withAndroidSettingsAvailability()
                    .withResolutionAllowed(snapshot.subscriptionInfo, snapshot.authSession?.user?.membershipTier)
                    .withFpsAllowed(snapshot.subscriptionInfo, snapshot.authSession?.user?.membershipTier),
            )
        }
    }

    /** 1.0.124: pin a launcher shortcut that streams this game directly. */
    fun updatePendingOneSessionOverride(transform: (StreamSettings) -> StreamSettings) {
        _state.update { current ->
            val active = current.pendingOneSessionOverride ?: return@update current
            current.copy(
                pendingOneSessionOverride = transform(active).withAndroidSettingsAvailability().withCodecColorCompatibility(),
            )
        }
    }

    fun clearPendingOneSessionOverride() {
        _state.update { current ->
            if (current.pendingOneSessionOverride == null) current else current.copy(pendingOneSessionOverride = null)
        }
    }

    fun addGameHomeShortcut(
        game: GameInfo,
        quickLaunchMode: Boolean = true,
        removeCustomIconFirst: Boolean = false,
    ) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            GameHomeShortcuts.addHomeShortcut(
                context = app,
                game = game,
                quickLaunchMode = quickLaunchMode,
                removeCustomIconFirst = removeCustomIconFirst,
            )
        }
    }

    suspend fun saveCustomShortcutIcon(game: GameInfo, sourceUri: Uri): Boolean =
        GameHomeShortcuts.saveCustomIcon(getApplication(), game.id, sourceUri)

    fun removeCustomShortcutIcon(game: GameInfo) {
        val app = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            GameHomeShortcuts.removeCustomIcon(app, game.id)
        }
    }

    fun updateFavorites(gameId: String) {
        val adding = gameId !in settingsStore.settings.value.favoriteGameIds
        settingsStore.update {
            val next = if (gameId in it.favoriteGameIds) it.favoriteGameIds - gameId else it.favoriteGameIds + gameId
            it.copy(favoriteGameIds = next)
        }
        OpenNowAnalytics.capture(
            event = "favorite_toggled",
            properties = mapOf(
                "game_id" to gameId,
                "action" to if (adding) "add" else "remove",
            ),
        )
    }

    fun setDefaultGameVariant(gameId: String, variantId: String?) {
        settingsStore.update {
            val next = it.defaultGameVariantIds.toMutableMap()
            if (variantId.isNullOrBlank()) {
                next.remove(gameId)
            } else {
                next[gameId] = variantId
            }
            it.copy(defaultGameVariantIds = next)
        }
    }

    fun dismissStoreChoice() {
        _state.update { it.copy(pendingStoreChoiceGame = null, pendingOneSessionOverride = null) }
    }

    fun chooseStore(game: GameInfo) {
        val launchVariants = launchableGameVariants(game.variants)
        if (launchVariants.size > 1) {
            _state.update { it.copy(pendingStoreChoiceGame = game, selectedGame = null, error = null) }
        } else {
            play(game, skipStoreChoice = true)
        }
    }

    fun playVariant(game: GameInfo, variant: GameVariant) {
        val sessionOverride = state.value.pendingOneSessionOverride
        _state.update { it.copy(pendingStoreChoiceGame = null, pendingOneSessionOverride = null) }
        play(
            game.withSelectedVariant(variant.id),
            skipStoreChoice = true,
            oneSessionSettingsOverride = sessionOverride,
        )
    }

    fun play(
        game: GameInfo,
        streamingBaseUrlOverride: String? = null,
        skipPrintedWaste: Boolean = false,
        skipStoreChoice: Boolean = false,
        serverPingMs: Long? = null,
        excludeActiveSessionId: String? = null,
        oneSessionSettingsOverride: StreamSettings? = null,
    ) {
        if (launchJob?.isActive == true) {
            recordDebugEvent("launch", "Ignored play request while another launch is active game=${game.title}")
            return
        }
        if (!skipStoreChoice) {
            val launchVariants = launchableGameVariants(game.variants)
            val defaultVariantId = state.value.settings.defaultGameVariantIds[game.id]
            val defaultVariant = launchVariants.firstOrNull { it.id == defaultVariantId }
            if (defaultVariant != null) {
                recordDebugEvent("launch", "Using default launcher ${gameStoreDisplayName(defaultVariant.store)} for ${game.title}")
                Toast.makeText(
                    getApplication(),
                    getApplication<Application>().getString(
                        R.string.store_selector_default_launch_notice,
                        gameStoreDisplayName(defaultVariant.store),
                    ),
                    Toast.LENGTH_SHORT,
                ).show()
                play(
                    game.withSelectedVariant(defaultVariant.id),
                    streamingBaseUrlOverride,
                    skipPrintedWaste,
                    skipStoreChoice = true,
                    serverPingMs = serverPingMs,
                    excludeActiveSessionId = excludeActiveSessionId,
                    oneSessionSettingsOverride = oneSessionSettingsOverride,
                )
                return
            }
            if (launchVariants.size > 1) {
                recordDebugEvent("launch", "Waiting for launcher choice game=${game.title} variants=${launchVariants.size}")
                _state.update {
                    it.copy(
                        pendingStoreChoiceGame = game,
                        pendingOneSessionOverride = oneSessionSettingsOverride,
                        selectedGame = null,
                        error = null,
                    )
                }
                return
            }
        }
        launchJob = viewModelScope.launch {
            val auth = state.value.authSession ?: run {
                recordDebugEvent("launch", "Play request ignored without an auth session game=${game.title}")
                return@launch
            }
            // Wait for active subscription fetch and codec probe so resolutions/codec limits are accurate.
            activeSubscriptionJob?.join()
            codecProbeJob?.join()
            val returnPage = state.value.page.takeUnless { it == AppPage.Stream } ?: state.value.streamReturnPage ?: AppPage.Home
            if (!skipPrintedWaste && streamingBaseUrlOverride == null && shouldUsePrintedWasteQueue(auth)) {
                recordDebugEvent("queue", "Opening PrintedWaste selector game=${game.title}")
                _state.update { it.copy(pendingOneSessionOverride = oneSessionSettingsOverride) }
                showPrintedWasteSelector(game)
                return@launch
            }
            val requestedSettings = oneSessionSettingsOverride ?: streamSettingsBeforeDeviceAdjustment(game.id)
            val settings = requestedSettings
                .adjustedForDevice(state.value.codecReport)
                .withHdrDeviceSupport(getApplication())
            prepareSessionReport(
                gameTitle = game.title,
                selectedSettings = state.value.settings.streamSettingsFor(game.id),
                eligibleSettings = requestedSettings,
                initialSettings = settings,
            )
            if (settings != requestedSettings) {
                recordDebugEvent(
                    "launch",
                    "Adjusted stream settings requested=${requestedSettings.debugSummary()} effective=${settings.debugSummary()}",
                )
            }
            val baseUrl = streamingBaseUrlOverride ?: effectiveStreamingBaseUrl()
            pendingActiveSessionLaunch = null
            recordDebugEvent(
                "launch",
                "Starting launch game=${game.title} base=${hostForDebug(baseUrl)} settings=${settings.debugSummary()} override=${streamingBaseUrlOverride != null}",
            )
            recordQueuedGame(game)
            OpenNowAnalytics.capture(
                event = "stream_started",
                properties = mapOf(
                    "game_id" to game.id,
                    "game_title" to game.title,
                    "resolution" to settings.resolution,
                    "fps" to settings.fps,
                    "codec" to settings.codec.name,
                ),
            )
            resetThermalWarningState()
            openNowApplication.releaseCachedArtworkForStream()
            _state.update {
                it.copy(
                    streamStatus = "queue",
                    launchPhase = "Resolving game",
                    streamGame = game,
                    activeStreamSettings = settings,
                    selectedGame = null,
                    page = AppPage.Stream,
                    streamReturnPage = returnPage,
                    streamLaunchMinimized = false,
                    error = null,
                    queuePosition = null,
                    queueWaitStatus = null,
                    queueAdActiveId = null,
                    queueAbandoned = false,
                    queueStuckWarning = false,
                    bestQueuePosition = null,
                    lastPositionChangeMs = 0L,
                    stuckWarningShown = false,
                    videoOfferTimeout = false,
                    streamServerPingMs = serverPingMs,
                    streamLaunchBaseUrl = baseUrl,
                    pendingStoreChoiceGame = null,
                    pendingPrintedWasteGame = null,
                    activeSessionDecision = null,
                    printedWasteError = null,
                    printedWastePings = emptyMap(),
                    sessionReport = null,
                )
            }
            var launchSession: SessionInfo? = null
            // Hoisted out of runCatching so the failure handler can re-check the account for a
            // create-time conflict and tell a discovery fallback apart from an ordinary launch.
            var launchAppId: String? = null
            var launchSelectedVariant: GameVariant? = null
            var discoveryFallbackEngaged = false
            runCatching {
                val token = launchAuthToken(auth)
                val selectedVariant = game.variants.getOrNull(game.selectedVariantIndex) ?: game.variants.firstOrNull()
                launchSelectedVariant = selectedVariant
                val candidateId = selectedVariant?.id ?: game.launchAppId ?: game.uuid ?: game.id
                val resolvedLaunchAppId = candidateId.takeIf { it.all(Char::isDigit) }
                    ?: game.launchAppId?.takeIf { it.all(Char::isDigit) }
                    ?: catalogRepository.resolveLaunchAppId(token, candidateId, baseUrl)
                    ?: error("Could not resolve numeric appId for ${game.title}")
                launchAppId = resolvedLaunchAppId
                recordDebugEvent("launch", "Resolved appId=$resolvedLaunchAppId candidate=$candidateId game=${game.title}")

                _state.update { it.copy(launchPhase = "Checking active sessions") }
                val active = try {
                    sessionRepository.getActiveSessions(token, baseUrl, settings, appLaunchMode = currentAppLaunchMode(game))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    if (!tryFallThroughToCreateAfterDiscoveryFailure(e, game, auth)) throw e
                    discoveryFallbackEngaged = true
                    null
                }
                recordDebugEvent(
                    "queue",
                    "Active sessions checked count=${active?.size ?: -1} ${active?.joinToString(limit = 4) { it.debugSummary() }.orEmpty()} fallback=$discoveryFallbackEngaged",
                )
                val numericLaunchAppId = launchAppId?.toIntOrNull()
                // A null list means the lookup itself failed, so an unknown-seat launch reads it as
                // "no seat found" and must never raise the resume/end dialog.
                val activeConflict = active?.let {
                    activeSessionLaunchConflict(it, numericLaunchAppId, settings, excludeActiveSessionId)
                }
                if (active != null && activeConflict != null) {
                    pendingActiveSessionLaunch = PendingActiveSessionLaunch(
                        game = game,
                        launchAppId = resolvedLaunchAppId,
                        baseUrl = baseUrl,
                        settings = settings,
                        accountLinked = shouldSendAccountLinked(game, selectedVariant),
                        activeSession = activeConflict,
                        returnPage = returnPage,
                    )
                    recordDebugEvent("queue", "Active session decision required ${activeConflict.debugSummary()} requestedApp=$resolvedLaunchAppId")
                    _state.update {
                        it.copy(
                            activeSession = activeConflict,
                            activeSessionDecision = ActiveSessionDecision(
                                activeSession = activeConflict,
                                requestedGameTitle = game.title,
                            ),
                            streamSession = null,
                            launchPhase = "Active session found",
                            queuePosition = activeConflict.queuePosition,
                            queueAdActiveId = null,
                        )
                    }
                    return@runCatching null
                }
                _state.update { it.copy(launchPhase = "Creating session") }
                val created = createSessionWithRetry(
                    token = token,
                    streamingBaseUrl = baseUrl,
                    appId = resolvedLaunchAppId,
                    internalTitle = game.title,
                    zone = "prod",
                    settings = settings,
                    accountLinked = shouldSendAccountLinked(game, selectedVariant),
                    appLaunchMode = appLaunchModeFor(game),
                )
                recordDebugEvent("queue", "Created session ${created.debugSummary()}")
                launchSession = created
                pollUntilReady(token, created, settings)
            }.onSuccess { readySession ->
                if (readySession == null || !readySession.isReadyForStream()) return@onSuccess
                markSessionReadyForNativeStream(readySession, settings)
            }.onFailure { error ->
                if (error is CancellationException) throw error
                if (handleQueueAbandonedFailure(error, launchSession, settings)) return@onFailure
                // Upstream OpenNOW PR 1334: after a discovery fallback, a create-time conflict must
                // reach the resume/end dialog instead of a plain error, and must never trigger a
                // second create or stop the session that already owns the account.
                // `launchSession == null` scopes this to create itself: once a session exists, a
                // later poll or offer failure belongs to that stage, not to a conflict renegotiation.
                if (discoveryFallbackEngaged && launchSession == null &&
                    handleCreateConflictAfterDiscoveryFallback(
                        error = error,
                        game = game,
                        auth = auth,
                        launchAppId = launchAppId,
                        launchSelectedVariant = launchSelectedVariant,
                        baseUrl = baseUrl,
                        settings = settings,
                        returnPage = returnPage,
                    )
                ) {
                    return@onFailure
                }
                recordDebugEvent("launch", "Launch failed game=${game.title} error=${error.debugMessage()}")
                val returnPage = state.value.streamReturnPage ?: AppPage.Home
                _state.update {
                    it.copy(
                        error = normalizeLaunchError(error, game.title),
                        streamStatus = "idle",
                        streamSession = null,
                        activeStreamSettings = null,
                        streamReturnPage = null,
                        launchPhase = "",
                        streamLaunchMinimized = false,
                        queuePosition = null,
                        queueAdActiveId = null,
                        pendingStoreChoiceGame = null,
                        activeSessionDecision = null,
                        page = returnPage,
                    )
                }
            }
        }
    }

    /**
     * Port of upstream OpenNOW PR #1334 (`fix(qt): allow new launches during regional discovery
     * outages`) for NanaPlay's narrower case: the lookup of the user's selected region fails, so a
     * brand-new launch would be blocked even though no seat is known to be running.
     *
     * Qt scans every region, so one broken region used to fail all discovery. NanaPlay asks a single
     * base URL, so the equivalent incident is "that one base URL did not return an answer".
     *
     * The fallback needs both halves: the failure must be a discovery failure, and the launch intent
     * must still be the current, clean, new-launch intent the Qt guard requires. Anything else keeps
     * the old behaviour — the launch fails with the original error — so authentication failures,
     * cancellation, timeouts and transport errors can never create a session on the user's behalf.
     *
     * The provider is still the final arbiter: `session.create` answers with a conflict if a session
     * really is running, and that response is routed to resume/end handling by
     * [handleCreateConflictAfterDiscoveryFallback].
     */
    private fun tryFallThroughToCreateAfterDiscoveryFailure(
        error: Throwable,
        game: GameInfo,
        auth: AuthSession,
    ): Boolean {
        val kind = classifyActiveSessionsLookupFailure(error)
        val snapshot = state.value
        val guard = NewLaunchIntentGuardInput(
            signedIn = snapshot.authSession != null,
            accountUnchanged = snapshot.authSession?.user?.userId == auth.user.userId,
            selectedGameUnchanged = snapshot.streamGame == game,
            noStoreChoicePending = snapshot.pendingStoreChoiceGame == null,
            noPendingConflictLaunch = pendingActiveSessionLaunch == null,
            noActiveSession = snapshot.streamSession == null && snapshot.activeSession == null,
            noConflictDecision = snapshot.activeSessionDecision == null,
            noQueueAbandoned = !snapshot.queueAbandoned,
        )
        if (!kind.allowsNewLaunchFallback() || !guard.allowsNewLaunchFallback()) {
            recordDebugEvent(
                "launch",
                "Active-session lookup failed; launch stays strict kind=$kind guard=$guard error=${error.debugMessage()}",
            )
            return false
        }
        recordDebugEvent(
            "launch",
            "Active-session lookup failed (kind=$kind); continuing this new launch through session.create game=${game.title}",
        )
        return true
    }

    /**
     * A `session.create` that the provider answered with a conflict after incomplete discovery.
     *
     * Qt answers the same situation with a `session_conflict` code and routes it to resume/end
     * handling; a second create is never sent and the running session is never stopped. NanaPlay
     * reports the conflict as a typed [CloudMatchRequestStatusException] instead, so it reads the
     * account once more: only when a seat is actually still there does it raise the existing
     * resume/end dialog ([ActiveSessionDecision] plus [PendingActiveSessionLaunch]) that
     * [resumeActiveSession], [terminateActiveSessionAndStartNew] and [dismissActiveSessionDecision]
     * already own. A failed re-read keeps the original launch error, so an outage can only ever give
     * the user the resume/end choice — never a phantom session.
     *
     * Deliberately never calls create and never calls [GfnSessionRepository.stopSession] or
     * [stopActiveSession]: replacing the game is an explicit user choice through that dialog.
     */
    private suspend fun handleCreateConflictAfterDiscoveryFallback(
        error: Throwable,
        game: GameInfo,
        auth: AuthSession,
        launchAppId: String?,
        launchSelectedVariant: GameVariant?,
        baseUrl: String,
        settings: StreamSettings,
        returnPage: AppPage,
    ): Boolean {
        if (error !is CloudMatchRequestStatusException) return false
        val resolvedLaunchAppId = launchAppId ?: game.launchAppId ?: game.uuid ?: game.id
        val token = auth.tokens.idToken ?: auth.tokens.accessToken
        val existing = try {
            sessionRepository.getActiveSessions(token, baseUrl, settings, appLaunchMode = currentAppLaunchMode(game))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            recordDebugEvent(
                "launch",
                "Create conflict after discovery fallback could not re-read sessions status=${error.statusCode} error=${e.debugMessage()}",
            )
            return false
        }
        val conflict = existing.firstOrNull { it.status in setOf(1, 2, 3) } ?: return false
        val numericLaunchAppId = resolvedLaunchAppId.toIntOrNull()
        val conflictForLaunch = activeSessionLaunchConflict(existing, numericLaunchAppId, settings) ?: conflict
        recordDebugEvent(
            "launch",
            "Create conflict after discovery fallback routed to resume/end session=${conflictForLaunch.shortDebugId()} game=${game.title} createStatus=${error.statusCode}",
        )
        pendingActiveSessionLaunch = PendingActiveSessionLaunch(
            game = game,
            launchAppId = resolvedLaunchAppId,
            baseUrl = baseUrl,
            settings = settings,
            accountLinked = shouldSendAccountLinked(game, launchSelectedVariant),
            activeSession = conflictForLaunch,
            returnPage = returnPage,
        )
        _state.update {
            it.copy(
                activeSession = conflictForLaunch,
                activeSessionDecision = ActiveSessionDecision(
                    activeSession = conflictForLaunch,
                    requestedGameTitle = game.title,
                ),
                streamSession = null,
                launchPhase = "Active session found",
                queuePosition = conflictForLaunch.queuePosition,
                queueAdActiveId = null,
                error = null,
            )
        }
        return true
    }

    /**
     * Routes provider-abandoned failures (typed queue exception or a raw
     * CloudMatch status 69 from claim/launch) to the requeue panel.
     */
    private fun handleQueueAbandonedFailure(
        error: Throwable,
        latestSession: SessionInfo?,
        settings: StreamSettings,
    ): Boolean {
        val abandoned = if (error is QueueAbandonedException) {
            error
        } else {
            val status = (error as? CloudMatchRequestStatusException)?.statusCode
            if (!isQueueAbandonedStatus(status)) return false
            val latest = latestSession ?: return false
            queueAbandonedException(latest, status, "uncaught launch failure")
        }
        return showQueueAbandoned(abandoned, settings)
    }

    private fun showQueueAbandoned(error: QueueAbandonedException, settings: StreamSettings): Boolean {
        // Stale-launch guard (same idea as stopStream's stoppedSessionId): a
        // stop or a newer launch may have replaced state while this job was
        // finishing, so only update when the abandoned session is still live.
        val abandonedSessionId = error.latestSession.sessionId
        val currentSessionId = state.value.streamSession?.sessionId
        if (currentSessionId != abandonedSessionId) {
            recordDebugEvent(
                "queue",
                "Ignoring stale abandoned state current=${shortDebugId(currentSessionId)} abandoned=${shortDebugId(abandonedSessionId)}",
            )
            return false
        }
        _state.update {
            it.copy(
                streamStatus = "queue",
                launchPhase = "Queue abandoned",
                streamSession = error.latestSession,
                activeStreamSettings = settings,
                queuePosition = null,
                queueAdActiveId = null,
                queueStuckWarning = false,
                queueAbandoned = true,
                error = null,
                page = AppPage.Stream,
                activeSessionDecision = null,
                pendingStoreChoiceGame = null,
                pendingPrintedWasteGame = null,
            )
        }
        return true
    }

    private fun recordQueuedGame(game: GameInfo) {
        val next = queuedGameStore.record(gameTrackingKey(game))
        _state.update { it.copy(queuedGameKeys = next) }
    }

    private fun markSessionReadyForNativeStream(readySession: SessionInfo, settings: StreamSettings) {
        val anchoredSession = readySession.withSessionTimerAnchor()
        val effectiveSettings = settings.forNegotiatedHdr(anchoredSession)
        if (effectiveSettings != settings) {
            recordDebugEvent(
                "stream",
                "HDR downgraded after server negotiation requested=${settings.debugSummary()} effective=${effectiveSettings.debugSummary()}",
            )
        }
        if (streamReportLaunchProfile == null) {
            prepareSessionReport(
                gameTitle = state.value.streamGame?.title.orEmpty(),
                selectedSettings = state.value.settings.stream,
                eligibleSettings = effectiveSettings,
                initialSettings = effectiveSettings,
            )
        }
        recordDebugEvent("stream", "Session ready for native stream ${anchoredSession.debugSummary()}")
        resetThermalWarningState()
        openNowApplication.releaseCachedArtworkForStream()
        _state.update {
            it.copy(
                streamSession = anchoredSession,
                activeStreamSettings = effectiveSettings,
                streamStatus = "connecting",
                launchPhase = "Connecting stream",
                streamLaunchMinimized = false,
                queuePosition = null,
                queueAdActiveId = null,
                queueAbandoned = false,
                queueStuckWarning = false,
                activeSessionDecision = null,
                page = AppPage.Stream,
            )
        }
    }

    private fun prepareSessionReport(
        gameTitle: String,
        selectedSettings: StreamSettings,
        eligibleSettings: StreamSettings,
        initialSettings: StreamSettings,
    ) {
        streamReportLaunchProfile = StreamReportLaunchProfile(
            gameTitle = gameTitle,
            selectedSettings = selectedSettings,
            eligibleSettings = eligibleSettings,
            initialSettings = initialSettings,
        )
        streamSessionReportAccumulator = null
        lastSessionReportNetworkSampleAtMs = 0L
        lastThermalWarningCheckAtMs = 0L
        sessionReportFinalizedForStop = false
    }

    private fun ensureSessionReportAccumulator(nowMs: Long = System.currentTimeMillis()) {
        if (sessionReportFinalizedForStop || streamSessionReportAccumulator != null) return
        val snapshot = state.value
        if (snapshot.streamSession == null || snapshot.streamStatus !in setOf("connecting", "streaming")) return
        val initialSettings = snapshot.activeStreamSettings ?: return
        val profile = streamReportLaunchProfile ?: StreamReportLaunchProfile(
            gameTitle = snapshot.streamGame?.title.orEmpty(),
            selectedSettings = snapshot.settings.stream,
            eligibleSettings = initialSettings,
            initialSettings = initialSettings,
        ).also { streamReportLaunchProfile = it }
        streamSessionReportAccumulator = StreamSessionReportAccumulator(profile, startedAtMs = nowMs)
        lastSessionReportNetworkSampleAtMs = 0L
        lastThermalWarningCheckAtMs = 0L
    }

    private fun finishSessionReport(nowMs: Long = System.currentTimeMillis()): SessionReport? {
        if (sessionReportFinalizedForStop) return null
        sessionReportFinalizedForStop = true
        val report = streamSessionReportAccumulator?.finish(nowMs)
        if (report != null) {
            recordDebugEvent(
                "stream",
                "Session report score=${report.score} samples=${report.sampleCount} " +
                    "ping=${report.averagePingMs ?: -1} loss=${report.packetLossPct ?: -1.0} " +
                    "bitrate=${report.averageBitrateKbps ?: -1}",
            )
        }
        streamSessionReportAccumulator = null
        streamReportLaunchProfile = null
        lastSessionReportNetworkSampleAtMs = 0L
        lastThermalWarningCheckAtMs = 0L
        return report
    }

    fun stopStream() {
        val beforeStop = state.value
        val completedSessionReport = finishSessionReport()
        // Guard against the stale-report race: if the user launches a new game while this
        // coroutine is still stopping the old session, the trailing state update below must
        // not overwrite the new session's (null) report with this old one.
        val stoppedSessionId = beforeStop.streamSession?.sessionId
        recordDebugEvent(
            "stream",
            "Stop requested status=${beforeStop.streamStatus} session=${beforeStop.streamSession?.shortDebugId().orEmpty()} game=${beforeStop.streamGame?.title.orEmpty()}",
        )
        pollingGeneration++
        quickLaunchGeneration++
        quickLaunchJob?.cancel()
        quickLaunchJob = null
        printedWasteJob?.cancel()
        printedWasteJob = null
        launchJob?.cancel()
        launchJob = null
        retryQueueJob?.cancel()
        retryQueueJob = null
        stopJob?.cancel()
        pendingActiveSessionLaunch = null
        resetThermalWarningState()
        // The telephony callback is only needed for the live cellular label in stream stats.
        CellularNetworkStatus.stopMonitoring(getApplication())
        stopJob = viewModelScope.launch {
            val auth = state.value.authSession
            val snapshot = state.value
            val returnPage = snapshot.streamReturnPage ?: AppPage.Home
            val session = snapshot.streamSession
            val streamSettings = snapshot.activeStreamSettings ?: effectiveStreamSettings()
            if (auth != null && session != null) {
                runCatchingCancellable { sessionRepository.stopSession(auth.tokens.idToken ?: auth.tokens.accessToken, session, streamSettings, appLaunchMode = currentAppLaunchMode(snapshot.streamGame)) }
                    .onSuccess {
                        lastStoppedSessionId = session.sessionId
                        sessionTimerAnchorStore.clear(session.sessionId)
                        recordDebugEvent("stream", "Stopped cloud session ${session.shortDebugId()}")
                    }
                    .onFailure { error -> recordDebugEvent("stream", "Failed to stop cloud session ${session.shortDebugId()} error=${error.debugMessage()}") }
            } else if (auth != null) {
                val token = auth.tokens.idToken ?: auth.tokens.accessToken
                val active = snapshot.activeSession
                    ?: runCatchingCancellable {
                        sessionRepository.getActiveSessions(token, effectiveStreamingBaseUrl(auth), streamSettings, appLaunchMode = currentAppLaunchMode(snapshot.streamGame))
                            .firstOrNull { it.status in setOf(1, 2, 3) }
                    }.getOrNull()
                if (active != null) {
                    runCatchingCancellable { sessionRepository.stopActiveSession(token, active, streamSettings, appLaunchMode = currentAppLaunchMode(snapshot.streamGame)) }
                        .onSuccess {
                            lastStoppedSessionId = active.sessionId
                            sessionTimerAnchorStore.clear(active.sessionId)
                            recordDebugEvent("stream", "Stopped active session ${active.shortDebugId()}")
                        }
                        .onFailure { error -> recordDebugEvent("stream", "Failed to stop active session ${active.shortDebugId()} error=${error.debugMessage()}") }
                } else {
                    recordDebugEvent("stream", "No cloud session found to stop")
                }
            }
            OpenNowAnalytics.capture(
                event = "stream_stopped",
                properties = mapOf(
                    "game_title" to (state.value.streamGame?.title ?: ""),
                    "game_id" to (state.value.streamGame?.id ?: ""),
                ),
            )
            resetThermalWarningState()
            _state.update { current ->
                val currentSessionId = current.streamSession?.sessionId
                val isNewLaunchRunning = launchJob?.isActive == true ||
                    (currentSessionId != null && currentSessionId != stoppedSessionId)
                if (isNewLaunchRunning) {
                    recordDebugEvent("stream", "Skipping trailing stopStream reset because a new launch is active (session=${current.streamSession?.shortDebugId()})")
                    return@update current
                }
                val report = if (completedSessionReport != null &&
                    (currentSessionId == null || currentSessionId == stoppedSessionId)
                ) {
                    completedSessionReport
                } else {
                    current.sessionReport
                }
                current.copy(
                    streamSession = null,
                    activeStreamSettings = null,
                    streamGame = null,
                    streamStatus = "idle",
                    streamLaunchMinimized = false,
                    streamReturnPage = null,
                    launchPhase = "",
                    queuePosition = null,
                    queueAdActiveId = null,
                    queueAbandoned = false,
                    queueStuckWarning = false,
                    bestQueuePosition = null,
                    lastPositionChangeMs = 0L,
                    stuckWarningShown = false,
                    videoOfferTimeout = false,
                    streamServerPingMs = null,
                    streamLaunchBaseUrl = null,
                    pendingStoreChoiceGame = null,
                    activeSessionDecision = null,
                    page = returnPage,
                    sessionReport = report,
                )
            }
            refreshActiveSession()
            recordDebugEvent("stream", "Stream state reset returnPage=$returnPage")
        }
    }

    fun refreshPrintedWasteQueues() {
        val game = state.value.pendingPrintedWasteGame ?: return
        recordDebugEvent("queue", "Refreshing PrintedWaste queues game=${game.title}")
        viewModelScope.launch {
            loadPrintedWasteQueue(game)
        }
    }

    fun minimizeStreamLaunch() {
        recordDebugEvent("queue", "Minimize launch requested status=${state.value.streamStatus} phase=${state.value.launchPhase}")
        _state.update { current ->
            if (current.streamStatus == "idle" || current.streamSession?.isReadyForStream() == true) {
                current
            } else {
                current.copy(streamLaunchMinimized = true, page = current.streamReturnPage ?: AppPage.Home)
            }
        }
    }

    fun restoreStreamLaunch() {
        recordDebugEvent("queue", "Restore launch requested status=${state.value.streamStatus} phase=${state.value.launchPhase}")
        _state.update { current ->
            if (current.streamStatus == "idle") current else current.copy(streamLaunchMinimized = false, page = AppPage.Stream)
        }
    }

    fun dismissActiveSessionDecision() {
        val pending = pendingActiveSessionLaunch
        recordDebugEvent("queue", "Active session decision dismissed session=${pending?.activeSession?.shortDebugId().orEmpty()}")
        pendingActiveSessionLaunch = null
        val returnPage = pending?.returnPage ?: state.value.streamReturnPage ?: AppPage.Home
        _state.update {
            it.copy(
                streamStatus = "idle",
                activeStreamSettings = null,
                streamGame = null,
                streamSession = null,
                activeSessionDecision = null,
                streamReturnPage = null,
                launchPhase = "",
                streamLaunchMinimized = false,
                queuePosition = null,
                queueAdActiveId = null,
                page = returnPage,
            )
        }
    }

    fun terminateActiveSessionAndStartNew() {
        if (launchJob?.isActive == true) {
            recordDebugEvent("queue", "Ignored replace active session request while another launch is active")
            return
        }
        val pending = pendingActiveSessionLaunch
        if (pending == null) {
            val active = state.value.activeSessionDecision?.activeSession ?: state.value.activeSession ?: run {
                recordDebugEvent("queue", "Replace active session ignored without pending launch or active session")
                return
            }
            val decisionTitle = state.value.activeSessionDecision?.requestedGameTitle
                ?: gameForActiveSession(active)?.title
                ?: state.value.streamGame?.title
                ?: "App ${active.appId}"
            val settings = effectiveStreamSettings()
            val returnPage = state.value.page.takeUnless { it == AppPage.Stream } ?: state.value.streamReturnPage ?: AppPage.Home
            recordDebugEvent("queue", "Ending active conflict session without pending launch ${active.debugSummary()}")
            launchJob = viewModelScope.launch {
                val auth = state.value.authSession ?: run {
                    recordDebugEvent("queue", "End active session ignored without an auth session")
                    return@launch
                }
                _state.update {
                    it.copy(
                        streamStatus = "queue",
                        launchPhase = "Ending active session",
                        activeSessionDecision = null,
                        error = null,
                    )
                }
                runCatching {
                    val token = launchAuthToken(auth)
                    sessionRepository.stopActiveSession(
                        token,
                        active,
                        settings,
                        appLaunchMode = currentAppLaunchMode(gameForActiveSession(active) ?: state.value.streamGame),
                    )
                }.onSuccess {
                    sessionTimerAnchorStore.clear(active.sessionId)
                    recordDebugEvent("queue", "Ended standalone active session ${active.shortDebugId()}")
                    _state.update {
                        it.copy(
                            activeSession = null,
                            activeSessionDecision = null,
                            streamStatus = "idle",
                            streamSession = null,
                            activeStreamSettings = null,
                            streamReturnPage = null,
                            launchPhase = "",
                            page = returnPage,
                        )
                    }
                }.onFailure { error ->
                    if (error is CancellationException) return@onFailure
                    recordDebugEvent("queue", "Failed to end active session ${active.shortDebugId()} error=${error.debugMessage()}")
                    _state.update {
                        it.copy(
                            error = ACTIVE_SESSION_STOP_FAILED_MESSAGE,
                            streamStatus = "idle",
                            streamSession = null,
                            activeStreamSettings = null,
                            streamReturnPage = null,
                            launchPhase = "",
                            activeSession = active,
                            activeSessionDecision = ActiveSessionDecision(active, decisionTitle),
                            page = returnPage,
                        )
                    }
                }
            }
            return
        }
        pendingActiveSessionLaunch = null
        recordDebugEvent("queue", "Replace active session requested active=${pending.activeSession.debugSummary()} game=${pending.game.title}")
        launchJob = viewModelScope.launch {
            val auth = state.value.authSession ?: run {
                pendingActiveSessionLaunch = pending
                recordDebugEvent("queue", "Replace active session ignored without an auth session")
                return@launch
            }
            resetThermalWarningState()
            openNowApplication.releaseCachedArtworkForStream()
            _state.update {
                it.copy(
                    streamStatus = "queue",
                    launchPhase = "Ending active session",
                    activeSession = pending.activeSession,
                    activeSessionDecision = null,
                    streamSession = null,
                    streamGame = pending.game,
                    activeStreamSettings = pending.settings,
                    page = AppPage.Stream,
                    streamReturnPage = pending.returnPage,
                    streamLaunchMinimized = false,
                    error = null,
                    queuePosition = null,
                    queueAdActiveId = null,
                    queueAbandoned = false,
                    queueStuckWarning = false,
                    bestQueuePosition = null,
                    lastPositionChangeMs = 0L,
                    stuckWarningShown = false,
                    videoOfferTimeout = false,
                    streamServerPingMs = null,
                    streamLaunchBaseUrl = pending.baseUrl,
                    sessionReport = null,
                )
            }
            var launchSession: SessionInfo? = null
            runCatching {
                val token = launchAuthToken(auth)
                try {
                    sessionRepository.stopActiveSession(token, pending.activeSession, pending.settings, appLaunchMode = currentAppLaunchMode(pending.game))
                    sessionTimerAnchorStore.clear(pending.activeSession.sessionId)
                    recordDebugEvent("queue", "Stopped active session before new launch ${pending.activeSession.shortDebugId()}")
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    recordDebugEvent("queue", "Failed to stop active session before new launch ${pending.activeSession.shortDebugId()} error=${error.debugMessage()}")
                    pendingActiveSessionLaunch = pending
                    _state.update {
                        it.copy(
                            error = ACTIVE_SESSION_STOP_FAILED_MESSAGE,
                            streamStatus = "idle",
                            streamSession = null,
                            activeStreamSettings = null,
                            streamReturnPage = null,
                            launchPhase = "",
                            streamLaunchMinimized = false,
                            activeSession = pending.activeSession,
                            activeSessionDecision = ActiveSessionDecision(pending.activeSession, pending.game.title),
                            page = pending.returnPage,
                        )
                    }
                    return@launch
                }
                _state.update { it.copy(activeSession = null, launchPhase = "Creating session") }
                val created = createSessionWithRetry(
                    token = token,
                    streamingBaseUrl = pending.baseUrl,
                    appId = pending.launchAppId,
                    internalTitle = pending.game.title,
                    zone = "prod",
                    settings = pending.settings,
                    accountLinked = pending.accountLinked,
                    appLaunchMode = appLaunchModeFor(pending.game),
                )
                recordDebugEvent("queue", "Created replacement session ${created.debugSummary()}")
                launchSession = created
                pollUntilReady(token, created, pending.settings)
            }.onSuccess { readySession ->
                if (readySession == null || !readySession.isReadyForStream()) return@onSuccess
                markSessionReadyForNativeStream(readySession, pending.settings)
            }.onFailure { error ->
                if (error is CancellationException) return@onFailure
                if (handleQueueAbandonedFailure(error, launchSession, pending.settings)) return@onFailure
                recordDebugEvent("launch", "Replace active session launch failed game=${pending.game.title} error=${error.debugMessage()}")
                val returnPage = state.value.streamReturnPage ?: pending.returnPage
                _state.update {
                    it.copy(
                        error = normalizeLaunchError(error, pending.game.title),
                        streamStatus = "idle",
                        streamSession = null,
                        activeStreamSettings = null,
                        streamReturnPage = null,
                        activeSessionDecision = null,
                        launchPhase = "",
                        streamLaunchMinimized = false,
                        queuePosition = null,
                        queueAdActiveId = null,
                        pendingStoreChoiceGame = null,
                        page = returnPage,
                    )
                }
            }
        }
    }

    fun resumeActiveSession() {
        if (launchJob?.isActive == true) {
            recordDebugEvent("queue", "Ignored resume request while another launch is active")
            return
        }
        pendingActiveSessionLaunch?.let { pending ->
            resumePendingActiveSession(pending)
            return
        }
        recordDebugEvent("queue", "Resume active session requested cached=${state.value.activeSession?.debugSummary().orEmpty()}")
        launchJob = viewModelScope.launch {
            val auth = state.value.authSession ?: run {
                recordDebugEvent("queue", "Resume ignored without an auth session")
                return@launch
            }
            val settings = effectiveStreamSettings()
            val baseUrl = effectiveStreamingBaseUrl(auth)
            val cachedActive = state.value.activeSession
            val returnPage = state.value.page.takeUnless { it == AppPage.Stream } ?: state.value.streamReturnPage ?: AppPage.Home
            resetThermalWarningState()
            openNowApplication.releaseCachedArtworkForStream()
            _state.update {
                it.copy(
                    streamStatus = "queue",
                    launchPhase = "Checking active sessions",
                    activeStreamSettings = settings,
                    page = AppPage.Stream,
                    streamReturnPage = returnPage,
                    streamLaunchMinimized = false,
                    selectedGame = null,
                    pendingStoreChoiceGame = null,
                    pendingPrintedWasteGame = null,
                    activeSessionDecision = null,
                    error = null,
                    queuePosition = null,
                    queueAdActiveId = null,
                    queueAbandoned = false,
                    queueStuckWarning = false,
                    bestQueuePosition = null,
                    lastPositionChangeMs = 0L,
                    stuckWarningShown = false,
                    videoOfferTimeout = false,
                    streamServerPingMs = null,
                    streamLaunchBaseUrl = baseUrl,
                    sessionReport = null,
                )
            }
            var resumeSession: SessionInfo? = null
            var resolvedActive: ActiveSessionInfo? = cachedActive
            runCatching {
                val token = launchAuthToken(auth)
                val active = cachedActive ?: sessionRepository.getActiveSessions(token, baseUrl, settings, appLaunchMode = currentAppLaunchMode(state.value.streamGame))
                    .let { activeSessionLaunchConflict(it, launchAppId = null, settings = settings) }
                    ?: error("No active cloud session was found. Start a game to create a new one.")
                resolvedActive = active
                val resumeSettings = resumeSettingsForActiveSession(active, settings)
                prepareSessionReport(
                    gameTitle = gameForActiveSession(active)?.title.orEmpty(),
                    selectedSettings = state.value.settings.stream,
                    eligibleSettings = streamSettingsBeforeDeviceAdjustment(),
                    initialSettings = resumeSettings,
                )
                recordDebugEvent("queue", "Resume found active ${active.debugSummary()} base=${hostForDebug(baseUrl)} settings=${resumeSettings.debugSummary()}")
                val matchingGame = gameForActiveSession(active)
                val pendingSession = active.toPendingSession(zone = "prod")
                _state.update {
                    it.copy(
                        activeSession = active,
                        streamGame = matchingGame,
                        streamSession = pendingSession,
                        activeStreamSettings = resumeSettings,
                        launchPhase = if (active.isReadyForClaim()) "Resuming session" else loadingPhaseFor(pendingSession),
                    )
                }
                resumeSession = pendingSession
                resumeKnownActiveSession(token, active, resumeSettings, baseUrl)
            }.onSuccess { readySession ->
                if (readySession == null || !readySession.isReadyForStream()) return@onSuccess
                recordDebugEvent("stream", "Resume ready for native stream ${readySession.debugSummary()}")
                markSessionReadyForNativeStream(readySession, state.value.activeStreamSettings ?: settings)
            }.onFailure { error ->
                if (error is CancellationException) return@onFailure
                if (
                    handleQueueAbandonedFailure(
                        error,
                        resumeSession,
                        state.value.activeStreamSettings ?: settings,
                    )
                ) return@onFailure
                recordDebugEvent("queue", "Resume failed error=${error.debugMessage()}")
                val returnPage = state.value.streamReturnPage ?: AppPage.Home
                val keepConflictDecision = error.isSessionTransportNotEnabledError() && resolvedActive != null
                _state.update {
                    it.copy(
                        error = normalizeLaunchError(error, state.value.streamGame?.title),
                        streamStatus = "idle",
                        streamSession = null,
                        activeStreamSettings = null,
                        streamReturnPage = null,
                        launchPhase = "",
                        streamLaunchMinimized = false,
                        queuePosition = null,
                        queueAdActiveId = null,
                        pendingStoreChoiceGame = null,
                        pendingPrintedWasteGame = null,
                        activeSessionDecision = if (keepConflictDecision) {
                            ActiveSessionDecision(
                                activeSession = resolvedActive!!,
                                requestedGameTitle = state.value.streamGame?.title
                                    ?: gameForActiveSession(resolvedActive!!)?.title
                                    ?: "App ${resolvedActive!!.appId}",
                            )
                        } else {
                            null
                        },
                        page = returnPage,
                    )
                }
            }
        }
    }

    private fun resumePendingActiveSession(pending: PendingActiveSessionLaunch) {
        pendingActiveSessionLaunch = null
        recordDebugEvent("queue", "Resume pending active session requested active=${pending.activeSession.debugSummary()} requestedGame=${pending.game.title}")
        launchJob = viewModelScope.launch {
            val auth = state.value.authSession ?: run {
                recordDebugEvent("queue", "Pending resume ignored without an auth session")
                return@launch
            }
            val resumeSettings = resumeSettingsForActiveSession(pending.activeSession, pending.settings)
            val pendingSession = pending.activeSession.toPendingSession(zone = "prod")
            prepareSessionReport(
                gameTitle = gameForActiveSession(pending.activeSession)?.title ?: pending.game.title,
                selectedSettings = state.value.settings.streamSettingsFor(pending.game.id),
                eligibleSettings = streamSettingsBeforeDeviceAdjustment(pending.game.id),
                initialSettings = resumeSettings,
            )
            _state.update {
                it.copy(
                    streamStatus = "queue",
                    launchPhase = if (pending.activeSession.isReadyForClaim()) "Resuming session" else loadingPhaseFor(pendingSession),
                    activeSession = pending.activeSession,
                    activeSessionDecision = null,
                    streamSession = pendingSession,
                    streamGame = gameForActiveSession(pending.activeSession) ?: pending.game.takeIf { pending.activeSession.appId == pending.launchAppId.toIntOrNull() },
                    activeStreamSettings = resumeSettings,
                    page = AppPage.Stream,
                    streamReturnPage = pending.returnPage,
                    streamLaunchMinimized = false,
                    error = null,
                    queuePosition = queueDisplayPosition(pendingSession),
                    queueAdActiveId = null,
                    queueAbandoned = false,
                    queueStuckWarning = false,
                    streamServerPingMs = null,
                    streamLaunchBaseUrl = pending.baseUrl,
                    sessionReport = null,
                )
            }
            runCatching {
                val token = launchAuthToken(auth)
                resumeKnownActiveSession(token, pending.activeSession, resumeSettings, pending.baseUrl)
            }.onSuccess { readySession ->
                if (readySession == null || !readySession.isReadyForStream()) return@onSuccess
                recordDebugEvent("stream", "Pending resume ready for native stream ${readySession.debugSummary()}")
                markSessionReadyForNativeStream(readySession, resumeSettings)
            }.onFailure { error ->
                if (error is CancellationException) return@onFailure
                if (handleQueueAbandonedFailure(error, state.value.streamSession, resumeSettings)) return@onFailure
                recordDebugEvent("queue", "Pending resume failed error=${error.debugMessage()}")
                val keepConflictDecision = error.isSessionTransportNotEnabledError()
                if (keepConflictDecision) {
                    pendingActiveSessionLaunch = pending
                }
                _state.update {
                    it.copy(
                        error = normalizeLaunchError(error, pending.game.title),
                        streamStatus = "idle",
                        streamSession = null,
                        activeStreamSettings = null,
                        streamReturnPage = null,
                        activeSessionDecision = if (keepConflictDecision) {
                            ActiveSessionDecision(pending.activeSession, pending.game.title)
                        } else {
                            null
                        },
                        launchPhase = "",
                        streamLaunchMinimized = false,
                        queuePosition = null,
                        queueAdActiveId = null,
                        pendingStoreChoiceGame = null,
                        pendingPrintedWasteGame = null,
                        page = pending.returnPage,
                    )
                }
            }
        }
    }

    fun launchWithPrintedWaste(zoneUrl: String?, pingMs: Long? = null) {
        val snapshot = state.value
        val game = snapshot.pendingPrintedWasteGame ?: return
        val sessionOverride = snapshot.pendingOneSessionOverride
        openedFromShortcutColdStart = false
        deferInitialCatalogRefresh = false
        recordDebugEvent(
            "queue",
            "PrintedWaste selection game=${game.title} zone=${hostForDebug(zoneUrl)} auto=${zoneUrl == null} pingMs=${pingMs ?: -1} hasOverride=${sessionOverride != null}",
        )
        pollingGeneration++
        quickLaunchGeneration++
        quickLaunchJob?.cancel()
        quickLaunchJob = null
        printedWasteJob?.cancel()
        printedWasteJob = null
        launchJob?.cancel()
        launchJob = null
        retryQueueJob?.cancel()
        retryQueueJob = null
        _state.update {
            it.copy(
                pendingPrintedWasteGame = null,
                quickLaunchMode = false,
                pendingQuickLaunchResolving = false,
                pendingOneSessionOverride = null,
                printedWasteError = null,
                printedWasteLoading = false,
            )
        }
        play(
            game,
            streamingBaseUrlOverride = zoneUrl,
            skipPrintedWaste = true,
            skipStoreChoice = true,
            serverPingMs = pingMs,
            oneSessionSettingsOverride = sessionOverride,
        )
    }

    private fun effectiveStreamSettings(): StreamSettings {
        return streamSettingsBeforeDeviceAdjustment().adjustedForDevice(state.value.codecReport)
    }

    private fun resumeSettingsForActiveSession(active: ActiveSessionInfo, requested: StreamSettings): StreamSettings {
        val resolution = active.resolution?.takeIf { parseResolutionPixelsOrNull(it) != null }
        return requested
            .let { settings ->
                if (resolution == null) {
                    settings
                } else {
                    settings.copy(
                        resolution = resolution,
                        aspectRatio = streamAspectRatioForResolution(resolution) ?: settings.aspectRatio,
                    )
                }
            }
            .let { settings -> active.fps?.takeIf { it > 0 }?.let { settings.copy(fps = it) } ?: settings }
            .withCodecColorCompatibility()
    }

    private fun gameForActiveSession(active: ActiveSessionInfo): GameInfo? =
        (state.value.games + state.value.libraryGames)
            .firstOrNull { game ->
                game.launchAppId == active.appId.toString() ||
                    game.variants.any { variant -> variant.id == active.appId.toString() }
            }

    private fun streamSettingsBeforeDeviceAdjustment(gameId: String? = null): StreamSettings {
        val snapshot = state.value
        val base = if (gameId != null) snapshot.settings.streamSettingsFor(gameId) else snapshot.settings.stream
        return base
            .withResolutionAllowed(snapshot.subscriptionInfo, snapshot.authSession?.user?.membershipTier)
            .withFpsAllowed(snapshot.subscriptionInfo, snapshot.authSession?.user?.membershipTier)
            .withHdrAllowed(snapshot.subscriptionInfo, snapshot.authSession?.user?.membershipTier)
            .withAndroidSettingsAvailability()
            .withCodecColorCompatibility()
    }

    private suspend fun resolveFallbackLaunchAppId(
        token: String,
        game: GameInfo?,
        active: ActiveSessionInfo?,
        baseUrl: String,
    ): String {
        if (game == null) {
            return active?.appId?.takeIf { it > 0 }?.toString()
                ?: error("Could not resolve appId for safe H264 retry.")
        }
        val selectedVariant = game.variants.getOrNull(game.selectedVariantIndex) ?: game.variants.firstOrNull()
        val candidateId = selectedVariant?.id ?: game.launchAppId ?: game.uuid ?: game.id
        return candidateId.takeIf { it.all(Char::isDigit) }
            ?: game.launchAppId?.takeIf { it.all(Char::isDigit) }
            ?: active?.appId?.takeIf { it > 0 }?.toString()
            ?: catalogRepository.resolveLaunchAppId(token, candidateId, baseUrl)
            ?: error("Could not resolve numeric appId for ${game.title}")
    }

    private fun String.isLikelyDirectServerUrl(): Boolean {
        val host = runCatching { Uri.parse(this).host.orEmpty() }.getOrDefault("")
        return Regex("^\\d{1,3}(\\.\\d{1,3}){3}$").matches(host)
    }

    fun dismissPrintedWasteSelector(): Boolean {
        val shouldMinimize = openedFromShortcutColdStart
        openedFromShortcutColdStart = false
        quickLaunchGeneration++
        quickLaunchJob?.cancel()
        quickLaunchJob = null
        printedWasteJob?.cancel()
        printedWasteJob = null
        _state.update {
            it.copy(
                pendingPrintedWasteGame = null,
                quickLaunchMode = false,
                pendingQuickLaunchResolving = false,
                pendingOneSessionOverride = null,
                printedWasteLoading = false,
                printedWasteError = null,
            )
        }
        if (shouldMinimize && deferInitialCatalogRefresh) {
            return true
        }
        return false
    }

    fun reportQueueAd(
        adId: String,
        action: String,
        watchedTimeInMs: Long? = null,
        pausedTimeInMs: Long? = null,
        cancelReason: String? = null,
        errorInfo: String? = null,
    ) {
        viewModelScope.launch {
            val auth = state.value.authSession ?: run {
                recordDebugEvent("ad", "Ignoring ad report without auth ad=${shortDebugId(adId)} action=$action")
                return@launch
            }
            val session = state.value.streamSession ?: run {
                recordDebugEvent("ad", "Ignoring ad report without session ad=${shortDebugId(adId)} action=$action")
                return@launch
            }
            val normalizedAction = action.lowercase()
            val isTerminalAction = normalizedAction == "finish" || normalizedAction == "cancel"
            recordDebugEvent(
                "ad",
                "Report action=$normalizedAction ad=${shortDebugId(adId)} session=${session.shortDebugId()} watched=${watchedTimeInMs ?: 0} reason=${cancelReason.orEmpty()}",
            )
            if (!isTerminalAction) {
                _state.update {
                    it.copy(queueAdActiveId = adId)
                }
            }
            runCatching {
                queueAdReportMutex.withLock {
                    val reportSession = state.value.streamSession
                        ?.takeIf { it.sessionId == session.sessionId }
                        ?: session
                    sessionRepository.reportSessionAd(
                        token = auth.tokens.idToken ?: auth.tokens.accessToken,
                        session = reportSession,
                        adId = adId,
                        action = normalizedAction,
                        settings = state.value.settings.stream,
                        watchedTimeInMs = watchedTimeInMs,
                        pausedTimeInMs = pausedTimeInMs ?: 0L,
                        cancelReason = cancelReason,
                        errorInfo = errorInfo,
                        appLaunchMode = currentAppLaunchMode(state.value.streamGame),
                    )
                }
            }.onSuccess { updated ->
                recordDebugEvent("ad", "Report accepted action=$normalizedAction updated=${updated.debugSummary()}")
                _state.update { current ->
                    val previous = current.streamSession?.takeIf { it.sessionId == updated.sessionId } ?: session
                    val merged = mergeQueueAdReportResult(
                        previous = previous,
                        updated = updated,
                        adId = adId,
                        terminalAction = isTerminalAction,
                    )
                    current.copy(
                        streamSession = merged,
                        queuePosition = queueDisplayPosition(merged),
                        queueAdActiveId = chooseQueueAdActiveId(current.queueAdActiveId, merged),
                    )
                }
            }.onFailure { error ->
                if (error is CancellationException) throw error
                recordDebugEvent("ad", "Report failed action=$normalizedAction ad=${shortDebugId(adId)} error=${error.debugMessage()}")
                _state.update { current ->
                    val currentSession = current.streamSession
                    if (normalizedAction == "finish" && currentSession?.adState != null) {
                        current.copy(
                            streamSession = currentSession.copy(
                                adState = currentSession.adState.copy(
                                    sessionAds = emptyList(),
                                    ads = emptyList(),
                                    serverSentEmptyAds = false,
                                ),
                            ),
                            queueAdActiveId = null,
                        )
                    } else {
                        current.copy(error = error.message ?: "Queue ad update failed")
                    }
                }
            }
        }
    }

    fun markStreamConnected() {
        ensureSessionReportAccumulator()
        if (state.value.streamStatus == "streaming") return
        recordDebugEvent("stream", "Native stream connected session=${state.value.streamSession?.shortDebugId().orEmpty()} game=${state.value.streamGame?.title.orEmpty()}")
        OpenNowAnalytics.capture(
            event = "stream_connected",
            properties = mapOf(
                "game_title" to (state.value.streamGame?.title ?: ""),
                "game_id" to (state.value.streamGame?.id ?: ""),
                "resolution" to (state.value.activeStreamSettings?.resolution ?: ""),
                "fps" to (state.value.activeStreamSettings?.fps ?: 0),
                "codec" to (state.value.activeStreamSettings?.codec?.name ?: ""),
            ),
        )
        openNowApplication.releaseCachedArtworkForStream()
        _state.update { it.copy(streamStatus = "streaming", launchPhase = "") }
    }

    fun setAndroidPictureInPictureActive(active: Boolean) {
        _state.update { current ->
            if (current.androidPictureInPictureActive == active) current else current.copy(androidPictureInPictureActive = active)
        }
    }

    fun updateStreamRuntimeStats(stats: StreamRuntimeStats) {
        if (!stats.hasDebugValues()) return
        val now = System.currentTimeMillis()
        ensureSessionReportAccumulator(now)
        val reportNetwork = if (now - lastSessionReportNetworkSampleAtMs >= SESSION_REPORT_NETWORK_SAMPLE_INTERVAL_MS) {
            lastSessionReportNetworkSampleAtMs = now
            AndroidRuntimeDiagnostics.networkSnapshot(getApplication())
        } else {
            null
        }
        streamSessionReportAccumulator?.record(stats, reportNetwork)
        latestStreamRuntimeStats = TimedStreamRuntimeStats(
            capturedAtMs = now,
            sessionId = state.value.streamSession?.sessionId,
            stats = stats,
        )
        if (
            state.value.streamStatus == "streaming" &&
            state.value.streamSession != null &&
            now - lastThermalWarningCheckAtMs >= THERMAL_WARNING_SAMPLE_INTERVAL_MS
        ) {
            lastThermalWarningCheckAtMs = now
            evaluateThermalWarning()
        }
        if (now - lastRuntimeStatsEventAtMs >= STREAM_RUNTIME_STATS_EVENT_INTERVAL_MS) {
            lastRuntimeStatsEventAtMs = now
            recordDebugEvent(
                "runtime",
                "stats ${stats.debugSummary()} device=${AndroidRuntimeDiagnostics.snapshot(getApplication()).debugSummary()}",
            )
        }
    }

    private fun evaluateThermalWarning() {
        val diagnostics = AndroidRuntimeDiagnostics.thermalAndBatterySnapshot(getApplication())
        val thermalStatus = diagnostics.thermalStatus
        val batteryTempC = diagnostics.batteryTemperatureC

        val isHighThermal = thermalStatus >= AndroidThermalStatus.Moderate ||
            (batteryTempC != null && batteryTempC >= THERMAL_WARNING_TRIGGER_BATTERY_TEMP_C)
        val isCleared = (batteryTempC == null || batteryTempC < THERMAL_WARNING_CLEAR_BATTERY_TEMP_C) &&
            thermalStatus < AndroidThermalStatus.Moderate

        if (isHighThermal) {
            consecutiveHighThermalTicks += 1
            if (consecutiveHighThermalTicks >= THERMAL_WARNING_CONSECUTIVE_TICKS) {
                if (!state.value.thermalWarning || state.value.thermalWarningTempC != batteryTempC) {
                    recordDebugEvent(
                        "thermal",
                        "Thermal warning active ticks=$consecutiveHighThermalTicks thermal=${thermalStatus.logValue} tempC=$batteryTempC",
                    )
                    _state.update {
                        it.copy(
                            thermalWarning = true,
                            thermalWarningTempC = batteryTempC,
                        )
                    }
                }
            }
        } else {
            consecutiveHighThermalTicks = 0
            if (isCleared && state.value.thermalWarning) {
                recordDebugEvent(
                    "thermal",
                    "Thermal warning cleared thermal=${thermalStatus.logValue} tempC=$batteryTempC",
                )
                _state.update {
                    it.copy(
                        thermalWarning = false,
                        thermalWarningTempC = null,
                    )
                }
            } else if (state.value.thermalWarning && state.value.thermalWarningTempC != batteryTempC) {
                _state.update {
                    it.copy(thermalWarningTempC = batteryTempC)
                }
            }
        }
    }

    fun markStreamError(message: String) {
        recordDebugEvent("stream", "Native stream error message=${message.take(DEBUG_EVENT_MESSAGE_LIMIT)} session=${state.value.streamSession?.shortDebugId().orEmpty()}")
        OpenNowAnalytics.capture(
            event = "stream_error",
            properties = mapOf(
                "error_message" to message,
                "game_title" to (state.value.streamGame?.title ?: ""),
                "game_id" to (state.value.streamGame?.id ?: ""),
            ),
        )
        // streamSession must go null together with "idle": isAndroidUpdateCheckBlockedByStream()
        // treats a non-null session as an active stream and would block update checks forever.
        resetThermalWarningState()
        _state.update {
            it.copy(
                error = message,
                streamStatus = "idle",
                streamSession = null,
                activeStreamSettings = null,
                launchPhase = "",
            )
        }
        CellularNetworkStatus.stopMonitoring(getApplication())
    }

    fun recordNativeStreamState(message: String) {
        recordDebugEvent("native", "state=$message session=${state.value.streamSession?.shortDebugId().orEmpty()}")
    }

    fun recordLocalVideoTransportFallback(reason: String, fallbackSettings: StreamSettings) {
        ensureSessionReportAccumulator()
        val currentSettings = state.value.activeStreamSettings ?: effectiveStreamSettings()
        _state.update { current ->
            if (current.streamSession == null || current.streamStatus == "idle") {
                current
            } else {
                current.copy(activeStreamSettings = fallbackSettings)
            }
        }
        streamSessionReportAccumulator?.recordRecovery(reason, fallbackSettings)
        recordDebugEvent(
            "recovery",
            "Restarted local transport with codec fallback while keeping cloud session reason=${reason.take(DEBUG_EVENT_MESSAGE_LIMIT)} current=${currentSettings.debugSummary()} fallback=${fallbackSettings.debugSummary()}",
        )
    }

    internal fun recordActiveStreamMode(status: ActiveStreamModeStatus) {
        ensureSessionReportAccumulator()
        streamSessionReportAccumulator?.recordActiveMode(status)
        val current = state.value
        val currentSettings = current.activeStreamSettings ?: effectiveStreamSettings()
        val noticeKey = listOf(
            current.streamGame?.id ?: current.activeSession?.appId?.toString() ?: current.streamSession?.sessionId.orEmpty(),
            streamSettingsSessionSignature(currentSettings),
            status.displayedResolution,
            status.requestedResolution,
            status.serverNegotiatedResolution.orEmpty(),
            status.serverFinalSelectedResolution.orEmpty(),
            status.resolutionSource?.name.orEmpty(),
            status.safeVideoRecoveryActive.toString(),
            status.transportCodec.name,
        ).joinToString("|")
        if (!runtimeResolutionNoticeKeys.add(noticeKey)) return
        val resolutionSource = when (status.resolutionSource) {
            StreamResolutionChangeSource.ServerNegotiatedFallback -> "Server negotiated fallback"
            StreamResolutionChangeSource.ProviderOrGameModeChange -> "Provider/game runtime mode changed"
            null -> "Client transport profile changed"
        }
        val recovery = if (status.safeVideoRecoveryActive) {
            " clientRecovery=safe-${status.transportCodec.name}"
        } else {
            ""
        }
        recordDebugEvent(
            "stream",
            "$resolutionSource displayed=${status.displayedResolution} requested=${status.requestedResolution} " +
                "server=${status.serverNegotiatedResolution.orEmpty()} final=${status.serverFinalSelectedResolution.orEmpty()}" +
                "$recovery; keeping connected transport=${currentSettings.debugSummary()}",
        )
        if (status.resolutionSource != null) {
            refreshRuntimeSessionSnapshot(status)
        }
    }

    private fun refreshRuntimeSessionSnapshot(observedMode: ActiveStreamModeStatus) {
        val initial = state.value
        val auth = initial.authSession ?: return
        val session = initial.streamSession ?: return
        val settings = initial.activeStreamSettings ?: effectiveStreamSettings()
        viewModelScope.launch {
            val latest = runCatching {
                sessionRepository.pollSession(
                    token = auth.tokens.idToken ?: auth.tokens.accessToken,
                    streamingBaseUrl = session.streamingBaseUrl ?: effectiveStreamingBaseUrl(auth),
                    serverIp = session.serverIp,
                    zone = session.zone,
                    sessionId = session.sessionId,
                    clientId = session.clientId,
                    deviceId = session.deviceId,
                    settings = settings,
                    appLaunchMode = currentAppLaunchMode(initial.streamGame),
                )
            }.getOrElse { error ->
                if (error is CancellationException) throw error
                recordDebugEvent(
                    "stream",
                    "Runtime mode server snapshot failed session=${session.shortDebugId()} " +
                        "displayed=${observedMode.displayedResolution} error=${error.debugMessage()}",
                )
                return@launch
            }
            if (state.value.streamSession?.sessionId != session.sessionId) return@launch
            recordDebugEvent(
                "stream",
                "Runtime mode server snapshot session=${session.shortDebugId()} status=${latest.status} " +
                    "source=${observedMode.resolutionSource?.name.orEmpty()} displayed=${observedMode.displayedResolution} " +
                    "${latest.monitorSnapshot?.debugSummary().orEmpty()}",
            )
            _state.update { current ->
                val currentSession = current.streamSession
                if (currentSession?.sessionId != session.sessionId) {
                    current
                } else {
                    current.copy(
                        streamSession = currentSession.copy(
                            status = latest.status,
                            negotiatedStreamProfile = latest.negotiatedStreamProfile,
                            monitorSnapshot = latest.monitorSnapshot,
                            requestedStreamingFeatures = latest.requestedStreamingFeatures,
                            finalizedStreamingFeatures = latest.finalizedStreamingFeatures,
                        ),
                    )
                }
            }
        }
    }

    fun recoverStreamSession(reason: String) {
        val isOfferTimeout = reason.contains("video offer", ignoreCase = true)
        if (!isOfferTimeout && launchJob?.isActive == true) {
            recordDebugEvent("recovery", "Ignored stream recovery while launch job is active reason=${reason.take(DEBUG_EVENT_MESSAGE_LIMIT)}")
            return
        }
        val initial = state.value
        val auth = initial.authSession ?: run {
            recordDebugEvent("recovery", "Recovery missing auth reason=${reason.take(DEBUG_EVENT_MESSAGE_LIMIT)}")
            markStreamError(reason)
            return
        }
        val initialSession = initial.streamSession ?: run {
            recordDebugEvent("recovery", "Recovery missing stream session reason=${reason.take(DEBUG_EVENT_MESSAGE_LIMIT)}")
            markStreamError(reason)
            return
        }
        val currentSettings = initial.activeStreamSettings ?: effectiveStreamSettings()
        if (isOfferTimeout) {
            recordDebugEvent(
                "recovery",
                "Video offer timeout limit reached; stopping dead session and showing server not responding dialog: ${initialSession.shortDebugId()}",
            )
            launchJob?.cancel()
            launchJob = null
            viewModelScope.launch {
                val token = auth.tokens.idToken ?: auth.tokens.accessToken
                runCatching {
                    sessionRepository.stopSession(token, initialSession, currentSettings, appLaunchMode = currentAppLaunchMode(initial.streamGame))
                }.onSuccess {
                    sessionTimerAnchorStore.clear(initialSession.sessionId)
                    recordDebugEvent("recovery", "Stopped dead session after offer timeout: ${initialSession.shortDebugId()}")
                }.onFailure { error ->
                    if (error is CancellationException) throw error
                    recordDebugEvent("recovery", "Failed to stop dead session after offer timeout: ${error.debugMessage()}")
                }
            }
            resetThermalWarningState()
            _state.update {
                it.copy(
                    videoOfferTimeout = true,
                    streamSession = null,
                    activeSession = null,
                    streamStatus = "video_offer_timeout",
                    launchPhase = "",
                    streamLaunchMinimized = false,
                    queuePosition = null,
                    queueAdActiveId = null,
                    queueStuckWarning = false,
                    queueAbandoned = false,
                    bestQueuePosition = null,
                    lastPositionChangeMs = 0L,
                    stuckWarningShown = false,
                )
            }
            return
        }
        recordDebugEvent("recovery", "Recovery requested reason=${reason.take(DEBUG_EVENT_MESSAGE_LIMIT)} session=${initialSession.debugSummary()} settings=${currentSettings.debugSummary()}")
        launchJob = viewModelScope.launch {
            val token = auth.tokens.idToken ?: auth.tokens.accessToken
            val snapshot = state.value
            val previousSession = snapshot.streamSession ?: initialSession
            val active = snapshot.activeSession
            val game = snapshot.streamGame
            val baseUrl = listOfNotNull(
                previousSession.streamingBaseUrl,
                active?.streamingBaseUrl,
                effectiveStreamingBaseUrl(auth),
            ).firstOrNull { !it.isLikelyDirectServerUrl() } ?: effectiveStreamingBaseUrl(auth)
            val returnPage = snapshot.streamReturnPage ?: snapshot.page.takeUnless { it == AppPage.Stream } ?: AppPage.Home

            openNowApplication.releaseCachedArtworkForStream()
            _state.update {
                it.copy(
                    streamSession = null,
                    activeStreamSettings = currentSettings,
                    streamStatus = "connecting",
                    launchPhase = "Recovering stream",
                    page = AppPage.Stream,
                    streamReturnPage = returnPage,
                    streamLaunchMinimized = false,
                    error = null,
                    queuePosition = null,
                    queueAdActiveId = null,
                )
            }

            runCatching {
                // Bound the whole recovery so a wedged server can never leave the UI
                // stuck on "Reconnecting stream" forever (see onFailure below).
                withTimeout(STREAM_RECOVERY_TIMEOUT_MS) {
                    val resolvedAppId = runCatchingCancellable {
                        resolveFallbackLaunchAppId(
                            token = token,
                            game = game,
                            active = active,
                            baseUrl = baseUrl,
                        ).toIntOrNull()
                    }.getOrNull()
                    // 1.0.30: for a session this app just created, poll it directly
                    // by ID first. The active-sessions list may not have propagated
                    // it yet (race condition behind "session could not be found").
                    val directCandidate = pollKnownSessionDirectly(
                        token = token,
                        previousSession = previousSession,
                        resolvedAppId = resolvedAppId,
                        fallbackAppId = active?.appId,
                        settings = currentSettings,
                    )
                    val activeSessions = sessionRepository.getActiveSessions(token, baseUrl, currentSettings, appLaunchMode = currentAppLaunchMode(state.value.streamGame))
                    recordDebugEvent("recovery", "Recovery active sessions count=${activeSessions.size} base=${hostForDebug(baseUrl)}")
                    // 1.0.37 (port from upstream): zero active sessions means the old
                    // session is fully gone — strict matching cannot succeed. Fail fast
                    // with a clear message so the user re-queues instead of hanging.
                    if (shouldCreateFreshRecoverySession(activeSessions.size) && directCandidate == null) {
                        recordDebugEvent("recovery", "No active sessions and no direct candidate — session is gone, requesting fresh launch")
                        error("The cloud session has ended. Please start the game again.")
                    }
                    val readyCandidate = activeSessionRecoveryCandidate(
                        sessions = activeSessions,
                        previousSessionId = previousSession.sessionId,
                        launchAppId = resolvedAppId,
                        settings = currentSettings,
                    )
                    if (readyCandidate?.sessionId == previousSession.sessionId && !readyCandidate.matchesStreamSettings(currentSettings)) {
                        recordDebugEvent(
                            "recovery",
                            "Reclaiming current session after local profile fallback active=${readyCandidate.debugSummary()} settings=${currentSettings.debugSummary()}",
                        )
                    }
                    val cachedCurrentSession = active?.takeIf {
                        it.sessionId == previousSession.sessionId && it.matchesStreamGeometry(currentSettings)
                    }
                    // 1.0.30: for a freshly created session, don't demand exact
                    // geometry match in the fallback — ready status + serverIp
                    // suffices. Behavior for old sessions is unchanged.
                    val isFreshSession = isFreshlyCreatedSession(previousSession)
                    val fallbackCandidate = directCandidate
                        ?: readyCandidate
                        ?: previousSession.toRecoveryActiveSession(
                            appId = resolvedAppId ?: active?.appId ?: 0,
                            fallbackActive = cachedCurrentSession,
                        )?.takeIf { isFreshSession || it.matchesStreamGeometry(currentSettings) }
                        ?: error("The running session could not be found anymore, so recovery was not possible.")
                    recordDebugEvent("recovery", "Claiming recovery candidate ${fallbackCandidate.debugSummary()}")
                    claimActiveSessionOrContinuePolling(token, fallbackCandidate, currentSettings)
                }
            }.onSuccess { readySession ->
                if (readySession == null || !readySession.isReadyForStream()) return@onSuccess
                val anchoredSession = readySession.withSessionTimerAnchor()
                val negotiatedSettings = currentSettings.forNegotiatedHdr(anchoredSession)
                recordDebugEvent("recovery", "Recovery claim ready ${anchoredSession.debugSummary()}")
                openNowApplication.releaseCachedArtworkForStream()
                _state.update {
                    it.copy(
                        streamSession = anchoredSession,
                        activeSession = anchoredSession.toActiveRecoverySession(active),
                        activeStreamSettings = negotiatedSettings,
                        streamStatus = "connecting",
                        launchPhase = "Reconnecting stream",
                        streamLaunchMinimized = false,
                        queuePosition = null,
                        queueAdActiveId = null,
                        page = AppPage.Stream,
                    )
                }
            }.onFailure { error ->
                if (error is TimeoutCancellationException) {
                    recordDebugEvent("recovery", "Recovery timed out after ${STREAM_RECOVERY_TIMEOUT_MS / 1000} seconds")
                    _state.update {
                        it.copy(
                            error = "Stream recovery timed out. Please start the game again.",
                            streamStatus = "idle",
                            streamSession = null,
                            activeStreamSettings = null,
                            streamReturnPage = null,
                            launchPhase = "",
                            streamLaunchMinimized = false,
                            queuePosition = null,
                            queueAdActiveId = null,
                            page = returnPage,
                        )
                    }
                    return@onFailure
                }
                if (error is CancellationException) throw error
                if (handleQueueAbandonedFailure(error, previousSession, currentSettings)) return@onFailure
                recordDebugEvent("recovery", "Recovery failed error=${error.debugMessage()}")
                _state.update {
                    it.copy(
                        error = normalizeLaunchError(error, game?.title),
                        streamStatus = "idle",
                        // F-14: reset session state like the timeout branch does;
                        // otherwise a stale non-null streamSession blocks update checks.
                        streamSession = null,
                        activeSessionDecision = null,
                        activeStreamSettings = null,
                        streamReturnPage = null,
                        launchPhase = "",
                        streamLaunchMinimized = false,
                        queuePosition = null,
                        queueAdActiveId = null,
                        page = returnPage,
                    )
                }
            }
        }
    }

    /**
     * 1.0.30: Poll a known session ID directly with a short grace period.
     * The active-sessions list can lag behind a just-created session (race
     * condition), so for recovery of a session this app created itself we ask
     * for it by ID instead of relying on list matching. Returns null when the
     * session is not ready after the grace period.
     */
    private suspend fun pollKnownSessionDirectly(
        token: String,
        previousSession: SessionInfo,
        resolvedAppId: Int?,
        fallbackAppId: Int?,
        settings: StreamSettings,
    ): ActiveSessionInfo? {
        var lastPollError: Throwable? = null
        repeat(3) { attempt ->
            if (attempt > 0) delay(2000)
            val polled = try {
                sessionRepository.pollSession(
                    token = token,
                    streamingBaseUrl = previousSession.streamingBaseUrl,
                    serverIp = previousSession.serverIp.takeIf { it.isNotBlank() },
                    zone = previousSession.zone,
                    sessionId = previousSession.sessionId,
                    clientId = previousSession.clientId,
                    deviceId = previousSession.deviceId,
                    settings = settings,
                    appLaunchMode = currentAppLaunchMode(state.value.streamGame),
                )
            } catch (e: CancellationException) {
                // A superseded coroutine must unwind instead of falling through to the
                // next attempt: swallowing cancellation here hides retryQueue()'s stop.
                throw e
            } catch (e: Throwable) {
                lastPollError = e
                recordDebugEvent("recovery", "Direct session poll attempt=$attempt failed session=${previousSession.shortDebugId()} error=${e.debugMessage()}")
                null
            }
            if (polled != null && polled.status in setOf(2, 3) && polled.serverIp.isNotBlank()) {
                recordDebugEvent("recovery", "Direct session poll hit attempt=$attempt session=${polled.sessionId} status=${polled.status}")
                return polled.toRecoveryActiveSession(
                    appId = resolvedAppId ?: fallbackAppId ?: 0,
                    fallbackActive = null,
                )
            }
        }
        if (lastPollError != null) {
            recordDebugEvent("recovery", "Direct session poll failed with error session=${previousSession.sessionId} lastError=${lastPollError?.debugMessage()}")
        } else {
            recordDebugEvent("recovery", "Direct session poll missed (not ready/found) session=${previousSession.sessionId}")
        }
        return null
    }

    /**
     * 1.0.30: Heuristic for "this session was just created by us". The timer
     * anchor is only minutes old for a fresh session. Recovery for such
     * sessions skips the strict geometry matching that can reject a session
     * the server hasn't fully propagated yet. Old sessions keep the previous
     * strict behavior.
     */
    private fun isFreshlyCreatedSession(session: SessionInfo): Boolean {
        val startedAt = session.timerStartedAtMs ?: return true
        return System.currentTimeMillis() - startedAt < 10 * 60 * 1000L
    }

    private fun SessionInfo.withSessionTimerAnchor(): SessionInfo =
        copy(
            timerStartedAtMs = sessionTimerAnchorStore.startedAtMsFor(
                sessionId = sessionId,                preferredStartedAtMs = timerStartedAtMs,
            ),
        )

    fun handleExternalLaunchIntent(intent: Intent?) {
        if (intent == null) return
        val uri = intent.data
        if (localTvConnector.isPairUri(uri)) {
            if (state.value.androidTvProfile) {
                _state.update { it.copy(error = "Pairing links must be opened on the Android phone") }
            } else if (uri != null) {
                localTvConnector.pairPhone(uri)
            }
            return
        }
        if (authRepository.handleOAuthRedirect(uri)) {
            _state.update { it.copy(launchPhase = LOGIN_PHASE_GETTING_TOKENS, error = null) }
            return
        }
        val id = extractExternalLaunchId(intent)
        if (id.isNullOrBlank()) return
        val app = getApplication<Application>()
        val hasShortcutMarker = GameHomeShortcuts.hasShortcutMarker(intent)
        val isShortcut = GameHomeShortcuts.isGameLaunchIntent(app, intent)
        if (hasShortcutMarker && !isShortcut) {
            recordDebugEvent("security", "Rejected shortcut intent with invalid nonce id=$id")
            return
        }
        val wantsQuickLaunch = isShortcut && GameHomeShortcuts.isQuickLaunchIntent(app, intent)
        if (wantsQuickLaunch) {
            if (state.value.streamStatus in setOf("connecting", "streaming")) {
                recordDebugEvent("launch", "Ignored shortcut quick launch while stream active id=$id")
                return
            }
            val coldStart = state.value.games.isEmpty() && state.value.libraryGames.isEmpty()
            openedFromShortcutColdStart = coldStart
            if (coldStart) deferInitialCatalogRefresh = true
            launchJob?.cancel()
            launchJob = null
            printedWasteJob?.cancel()
            printedWasteJob = null
            quickLaunchJob?.cancel()
            val generation = ++quickLaunchGeneration
            _state.update {
                it.copy(
                    quickLaunchMode = true,
                    pendingQuickLaunchResolving = true,
                    pendingPrintedWasteGame = null,
                    pendingStoreChoiceGame = null,
                    error = null,
                )
            }
            quickLaunchJob = viewModelScope.launch {
                val game = resolveGameForQuickLaunch(id, intent)
                if (generation != quickLaunchGeneration) return@launch
                val baseSettings = streamSettingsBeforeDeviceAdjustment(game.id)
                val oneSessionOverride = ExternalLaunchSettings.fromIntent(intent, baseSettings)
                _state.update {
                    it.copy(
                        pendingPrintedWasteGame = game,
                        pendingOneSessionOverride = oneSessionOverride,
                        pendingQuickLaunchResolving = false,
                    )
                }
                authRestoreJob?.join()
                if (generation != quickLaunchGeneration) return@launch
                val auth = state.value.authSession
                if (auth == null) {
                    deferInitialCatalogRefresh = false
                    openedFromShortcutColdStart = false
                    _state.update {
                        it.copy(
                            pendingPrintedWasteGame = null,
                            quickLaunchMode = false,
                            pendingOneSessionOverride = null,
                            pendingQuickLaunchResolving = false,
                        )
                    }
                    return@launch
                }
                if (shouldUsePrintedWasteQueue(auth)) {
                    printedWasteJob?.cancel()
                    printedWasteJob = launch { loadPrintedWasteQueue(game) }
                } else {
                    _state.update {
                        it.copy(
                            printedWasteLoading = false,
                            printedWasteError = null,
                        )
                    }
                }
            }
            return
        }
        quickLaunchJob?.cancel()
        val generation = ++quickLaunchGeneration
        quickLaunchJob = viewModelScope.launch {
            val game = resolveGameForQuickLaunch(id, intent)
            if (generation != quickLaunchGeneration) return@launch
            val baseSettings = streamSettingsBeforeDeviceAdjustment(game.id)
            val oneSessionOverride = ExternalLaunchSettings.fromIntent(intent, baseSettings)
            authRestoreJob?.join()
            if (generation != quickLaunchGeneration) return@launch
            play(game, oneSessionSettingsOverride = oneSessionOverride)
        }
    }

    private suspend fun resolveGameForQuickLaunch(id: String, intent: Intent): GameInfo =
        withContext(Dispatchers.IO) {
            val inMemory = state.value.games + state.value.libraryGames + state.value.catalogResult.games
            inMemory.firstOrNull { g ->
                g.id == id || g.uuid == id || g.launchAppId == id || g.variants.any { it.id == id }
            }?.let { return@withContext it }

            GameHomeShortcuts.loadMetadata(getApplication(), id)?.toGameInfo()?.let { return@withContext it }

            val session = state.value.authSession ?: initialAuthSession
            if (session != null) {
                val baseUrl = effectiveStreamingBaseUrl(session)
                val cached = listOfNotNull(
                    catalogCacheStore.loadMainGames(session.user.userId, baseUrl),
                    catalogCacheStore.loadLibraryGames(session.user.userId, baseUrl),
                    catalogCacheStore.loadCatalog(session.user.userId, baseUrl, "", "relevance", emptyList())?.games,
                ).flatten()
                cached.firstOrNull { g ->
                    g.id == id || g.uuid == id || g.launchAppId == id || g.variants.any { it.id == id }
                }?.let { return@withContext it }
            }

            GameInfo(
                id = id,
                uuid = intent.getStringExtra("uuid")?.takeIf { it.isNotBlank() } ?: id,
                launchAppId = intent.getStringExtra("launchAppId")?.takeIf { it.isNumeric() } ?: id.takeIf { it.isNumeric() },
                title = intent.getStringExtra("title")?.takeIf { it.isNotBlank() } ?: "Game $id",
                selectedVariantIndex = 0,
                variants = listOf(GameVariant(id = id, store = "Unknown")),
            )
        }

    private fun extractExternalLaunchId(intent: Intent): String? {
        val uri = intent.data
        return externalLaunchIdFromParts(
            extras = listOf(
                intent.getStringExtra("id"),
                intent.getStringExtra("appId"),
                intent.getStringExtra("launchAppId"),
            ),
            scheme = uri?.scheme,
            host = uri?.host,
            pathSegments = uri?.pathSegments.orEmpty(),
            schemeSpecificPart = uri?.schemeSpecificPart,
            queryParameters = mapOf(
                "id" to uri?.let { runCatching { it.getQueryParameter("id") }.getOrNull() },
                "appId" to uri?.let { runCatching { it.getQueryParameter("appId") }.getOrNull() },
                "launchAppId" to uri?.let { runCatching { it.getQueryParameter("launchAppId") }.getOrNull() },
            ),
        )
    }

    private fun GameInfo.withSelectedVariant(variantId: String): GameInfo {
        val selectedIndex = variants.indexOfFirst { it.id == variantId }
        return if (selectedIndex >= 0) copy(selectedVariantIndex = selectedIndex) else this
    }

    fun debugLogText(): String {
        val snapshot = state.value
        val session = snapshot.streamSession
        val codecReport = snapshot.codecReport
        return buildString {
            appendLine("NanaPlay Android diagnostics")
            appendLine(snapshot.androidUpdate.debugHeaderLine())
            appendLine("page=${snapshot.page} initializing=${snapshot.initializing} loadingGames=${snapshot.loadingGames}")
            appendLine("user=${snapshot.authSession?.user?.displayName.orEmpty()} tier=${snapshot.subscriptionInfo?.membershipTier ?: snapshot.authSession?.user?.membershipTier.orEmpty()} provider=${snapshot.authSession?.provider?.code.orEmpty()}")
            appendLine("streamStatus=${snapshot.streamStatus} launchPhase=${snapshot.launchPhase} queuePosition=${snapshot.queuePosition}")
            appendLine("streamGame=${snapshot.streamGame?.title.orEmpty()} selectedGame=${snapshot.selectedGame?.title.orEmpty()}")
            appendLine("sessionId=${session?.sessionId.orEmpty()} sessionStatus=${session?.status} seatSetupStep=${session?.seatSetupStep} serverIp=${session?.serverIp.orEmpty()} base=${session?.streamingBaseUrl.orEmpty()}")
            appendLine("adsRequired=${isSessionAdsRequired(session?.adState)} ads=${sessionAdItems(session?.adState).size} activeAd=${snapshot.queueAdActiveId.orEmpty()} queuePaused=${session?.adState?.isQueuePaused}")
            appendLine("adMessage=${session?.adState?.message.orEmpty()} grace=${session?.adState?.gracePeriodSeconds} serverSentEmptyAds=${session?.adState?.serverSentEmptyAds}")
            appendLine("negotiated=${session?.negotiatedStreamProfile?.debugSummary().orEmpty()} monitors=${session?.monitorSnapshot?.debugSummary().orEmpty()} requestedFeatures=${session?.requestedStreamingFeatures?.debugSummary().orEmpty()} finalizedFeatures=${session?.finalizedStreamingFeatures?.debugSummary().orEmpty()}")
            appendLine("printedWaste.loading=${snapshot.printedWasteLoading} queueZones=${snapshot.printedWasteQueue.size} mappingZones=${snapshot.printedWasteMapping.size} pings=${snapshot.printedWastePings.size} error=${snapshot.printedWasteError.orEmpty()}")
            appendLine("settings.resolution=${snapshot.settings.stream.resolution} fps=${snapshot.settings.stream.fps} codec=${snapshot.settings.stream.codec} bitrate=${snapshot.settings.stream.maxBitrateMbps}")
            appendLine("settings.preset=${snapshot.settings.streamPreset} recommendation=${deviceRecommendation?.debugSummary() ?: "pending"}")
            snapshot.activeStreamSettings?.let { active ->
                appendLine("active.resolution=${active.resolution} fps=${active.fps} codec=${active.codec} bitrate=${active.maxBitrateMbps}")
            }
            val activeTouchLayout = snapshot.settings.gameTouchLayouts[snapshot.streamGame?.touchLayoutKey()]?.selected
            val activeTouch = snapshot.settings.touchSettingsFor(activeTouchLayout)
            appendLine("input.keyboardLayout=${snapshot.settings.stream.keyboardLayout} touch=$activeTouch")
            appendLine("codec.native=${codecReport?.nativeRuntimeSummary.orEmpty()} lowPower=${codecReport?.lowPowerGpuProfile} constrained=${codecReport?.constrainedRuntimeProfile} tv=${codecReport?.androidTvProfile}")
            appendLine("device.runtime=${AndroidRuntimeDiagnostics.snapshot(getApplication()).debugSummary()}")
            appendLine("stream.runtime.latest=${latestStreamRuntimeStats?.debugSummary(System.currentTimeMillis()) ?: "empty"}")
            codecReport?.capabilities?.forEach { cap ->
                appendLine("codec.${cap.codec}: decoder=${cap.decoderName ?: "none"} hardware=${cap.hardwareDecoder} nativeAvailable=${cap.nativeDecoderAvailable ?: "unknown"} webRtc=${cap.webRtcDecoderName ?: "none"} webRtcAvailable=${cap.webRtcDecoderAvailable ?: "unknown"} webRtcHardware=${cap.webRtcHardwareDecoderAvailable ?: "unknown"} encoder=${cap.encoderName ?: "none"}")
            }
            appendLine(DisplayRefreshDiagnostics.snapshot())
            appendLine(NativeInputDiagnostics.snapshot())
            appendLine(OpenNowHttpDiagnostics.snapshot())
            snapshot.error?.let { appendLine("error=$it") }
            val events = debugEventSnapshot()
            appendLine("events.count=${events.size} max=$DEBUG_EVENT_LIMIT")
            if (events.isEmpty()) {
                appendLine("events=(empty)")
            } else {
                val formatter = DateFormat.getTimeInstance(DateFormat.MEDIUM, Locale.US)
                events.forEachIndexed { index, event ->
                    appendLine("event.${index + 1} ${formatter.format(Date(event.timestampMs))} [${event.category}] ${event.message}")
                }
            }
            val payloads = debugPayloadSnapshot()
            appendLine("advancedJson.count=${payloads.size} max=$DEBUG_PAYLOAD_LIMIT")
            if (payloads.isEmpty()) {
                appendLine("advancedJson=(empty)")
            } else {
                val formatter = DateFormat.getTimeInstance(DateFormat.MEDIUM, Locale.US)
                payloads.forEachIndexed { index, payload ->
                    appendLine("advancedJson.${index + 1} ${formatter.format(Date(payload.timestampMs))} [${payload.operation}] ${payload.method} http=${payload.statusCode} url=${payload.url}")
                    if (payload.requestBody.isNotBlank()) {
                        appendLine("request:")
                        appendLine(payload.requestBody)
                    }
                    appendLine("response:")
                    appendLine(payload.body)
                }
            }
        }
    }

    fun sanitizedDebugLogText(): String = sanitizeDiagnosticExport(debugLogText())

    fun debugLogFileName(): String {
        val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        return "opennow-android-logs-$timestamp.txt"
    }

    private companion object {
        const val TV_INITIAL_CATALOG_PAGE_COUNT = 1
        const val TV_INITIAL_CATALOG_GAME_LIMIT = 120
        const val TV_LAYOUT_PROFILE_VERSION = 1
    }

    private suspend fun refreshAfterAuth(session: AuthSession, keepRefreshVisibleWithCache: Boolean = false) {
        _state.update { it.copy(loadingGames = true, error = null) }
        val baseUrl = effectiveStreamingBaseUrl(session)
        val token = session.tokens.idToken ?: session.tokens.accessToken
        val initialCatalogSearch = state.value.catalogSearch
        val initialCatalogSortId = state.value.catalogSortId
        val initialCatalogFilterIds = state.value.catalogFilterIds
        val (cachedMain, cachedLibrary, unboundedCachedCatalog) = withContext(Dispatchers.IO) {
            Triple(
                catalogCacheStore.loadMainGames(session.user.userId, baseUrl),
                catalogCacheStore.loadLibraryGames(session.user.userId, baseUrl),
                catalogCacheStore.loadCatalog(
                    userId = session.user.userId,
                    providerStreamingBaseUrl = baseUrl,
                    searchQuery = initialCatalogSearch,
                    sortId = initialCatalogSortId,
                    filterIds = initialCatalogFilterIds,
                ),
            )
        }
        val cachedCatalog = if (androidTvProfile) {
            unboundedCachedCatalog?.copy(games = unboundedCachedCatalog.games.take(TV_INITIAL_CATALOG_GAME_LIMIT))
        } else {
            unboundedCachedCatalog
        }
        if (cachedMain != null || cachedLibrary != null || cachedCatalog != null) {
            val cachedMergedLibrary = withContext(Dispatchers.Default) {
                mergeKnownLibraryGames(
                    cachedLibrary.orEmpty(),
                    cachedMain.orEmpty(),
                    cachedCatalog?.games.orEmpty(),
                )
            }
            _state.update {
                it.copy(
                    games = cachedMain ?: it.games,
                    libraryGames = cachedMergedLibrary.ifEmpty { cachedLibrary ?: it.libraryGames },
                    catalogResult = cachedCatalog ?: it.catalogResult,
                    loadingGames = keepRefreshVisibleWithCache,
                    error = null,
                )
            }
        }
        activeSubscriptionJob?.cancel()
        val subscriptionJob = viewModelScope.launch {
            val sub = withContext(Dispatchers.IO) {
                runCatchingCancellable {
                    val vpcId = catalogRepository.getVpcId(token, session.provider.streamingServiceUrl)
                    subscriptionRepository.fetchSubscription(token, session.user.userId, vpcId)
                }.getOrNull()
            }
            if (!state.value.authSession.isSameAuthAccount(session)) return@launch
            persistSubscriptionTier(session, sub)
            _state.update { current ->
                val active = current.authSession
                if (!active.isSameAuthAccount(session)) return@update current
                current.copy(
                    authSession = active!!.withSubscriptionTier(sub),
                    savedAccounts = savedAccountsSnapshot(),
                    subscriptionInfo = sub,
                )
            }
        }
        activeSubscriptionJob = subscriptionJob
        accountConnectorsJob?.cancel()
        accountConnectorsJob = viewModelScope.launch {
            _state.update { current ->
                if (!current.authSession.isSameAuthAccount(session)) current
                else current.copy(loadingAccountConnectors = true)
            }
            val connectors = withContext(Dispatchers.IO) {
                runCatchingCancellable { accountConnectorRepository.fetchConnectors(token) }.getOrDefault(emptyList())
            }
            _state.update { current ->
                if (!current.authSession.isSameAuthAccount(session)) current
                else current.copy(accountConnectors = connectors, loadingAccountConnectors = false)
            }
        }
        regionsJob?.cancel()
        regionsJob = viewModelScope.launch {
            val regions = withContext(Dispatchers.IO) {
                runCatchingCancellable { fetchDynamicRegions(http, token, session.provider.streamingServiceUrl).first }.getOrDefault(emptyList())
            }
            _state.update { current ->
                if (!current.authSession.isSameAuthAccount(session)) current
                else current.copy(regions = regions)
            }
        }
        gamesJob?.cancel()
        gamesJob = viewModelScope.launch {
            runCatching {
                coroutineScope {
                    val includeSupplementalPublicVariants = !androidTvProfile
                    val catalogDeferred = async(Dispatchers.IO) {
                        withGfnCatalogAuth(session) { catalogToken ->
                            catalogRepository.browseCatalog(
                                token = catalogToken,
                                providerStreamingBaseUrl = baseUrl,
                                searchQuery = initialCatalogSearch,
                                sortId = initialCatalogSortId,
                                filterIds = initialCatalogFilterIds,
                                maxPages = if (androidTvProfile) TV_INITIAL_CATALOG_PAGE_COUNT else 3,
                                includeSupplementalPublicVariants = includeSupplementalPublicVariants,
                            )
                        }.also { catalog ->
                            _state.update { current ->
                                if (
                                    current.authSession?.user?.userId == session.user.userId &&
                                    current.catalogSearch == initialCatalogSearch &&
                                    current.catalogSortId == initialCatalogSortId &&
                                    current.catalogFilterIds == initialCatalogFilterIds
                                ) {
                                    current.copy(
                                        catalogResult = catalog,
                                        games = if (androidTvProfile) catalog.games else current.games,
                                    )
                                } else {
                                    current
                                }
                            }
                        }
                    }
                    // MainV2 is a ~600KB personalized panel response on this TV and then
                    // triggers additional metadata batches. The bounded catalog already
                    // contains the launchable TV store data; retain MainV2 on mobile.
                    val mainDeferred = if (androidTvProfile) {
                        null
                    } else {
                        async(Dispatchers.IO) {
                            withGfnCatalogAuth(session) { catalogToken ->
                                catalogRepository.fetchMainGames(catalogToken, baseUrl, includeSupplementalPublicVariants)
                            }.also { main ->
                                _state.update { current ->
                                    if (current.authSession?.user?.userId == session.user.userId) {
                                        current.copy(games = main)
                                    } else {
                                        current
                                    }
                                }
                            }
                        }
                    }
                    val libraryDeferred = async(Dispatchers.IO) {
                        withGfnCatalogAuth(session) { catalogToken ->
                            catalogRepository.fetchLibraryGames(catalogToken, baseUrl, includeSupplementalPublicVariants)
                        }.also { library ->
                                _state.update { current ->
                                    if (current.authSession?.user?.userId == session.user.userId) {
                                        current.copy(libraryGames = library)
                                    } else {
                                        current
                                    }
                                }
                            }
                    }
                    val catalog = catalogDeferred.await()
                    val main = mainDeferred?.await() ?: catalog.games
                    val library = libraryDeferred.await()
                    val mergedLibrary = withContext(Dispatchers.Default) {
                        mergeKnownLibraryGames(library, main, catalog.games)
                    }
                    withContext(Dispatchers.IO) {
                        catalogCacheStore.saveMainGames(session.user.userId, baseUrl, main)
                        catalogCacheStore.saveLibraryGames(session.user.userId, baseUrl, mergedLibrary)
                        catalogCacheStore.saveCatalog(
                            userId = session.user.userId,
                            providerStreamingBaseUrl = baseUrl,
                            searchQuery = initialCatalogSearch,
                            sortId = initialCatalogSortId,
                            filterIds = initialCatalogFilterIds,
                            result = catalog,
                        )
                    }
                    Triple(main, mergedLibrary, catalog)
                }
            }.onSuccess { (main, library, catalog) ->
                if (!state.value.authSession.isSameAuthAccount(session)) return@onSuccess
                _state.update { current ->
                    if (!current.authSession.isSameAuthAccount(session)) return@update current
                    current.copy(
                        games = main,
                        libraryGames = library,
                        catalogResult = catalog,
                        loadingGames = false,
                        error = null,
                    )
                }
                refreshActiveSession()
            }.onFailure { error ->
                if (error is CancellationException) return@onFailure
                _state.update { current ->
                    val hasUsableGames =
                        cachedMain != null ||
                        cachedLibrary != null ||
                        cachedCatalog != null ||
                        current.games.isNotEmpty() ||
                        current.libraryGames.isNotEmpty() ||
                        current.catalogResult.games.isNotEmpty()
                    current.copy(
                        loadingGames = false,
                        error = if (hasUsableGames) null else error.message ?: "Failed to load games",
                    )
                }
            }
        }
        subscriptionJob.join()
        accountConnectorsJob?.join()
        regionsJob?.join()
    }

    private fun refreshCatalogDebounced() {
        gamesJob?.cancel()
        gamesJob = viewModelScope.launch {
            val auth = state.value.authSession ?: return@launch
            val baseUrl = effectiveStreamingBaseUrl(auth)
            val searchQuery = state.value.catalogSearch
            val sortId = state.value.catalogSortId
            val filterIds = state.value.catalogFilterIds
            val unboundedCachedCatalog = withContext(Dispatchers.IO) {
                catalogCacheStore.loadCatalog(
                    userId = auth.user.userId,
                    providerStreamingBaseUrl = baseUrl,
                    searchQuery = searchQuery,
                    sortId = sortId,
                    filterIds = filterIds,
                )
            }
            val cachedCatalog = if (androidTvProfile) {
                unboundedCachedCatalog?.copy(games = unboundedCachedCatalog.games.take(TV_INITIAL_CATALOG_GAME_LIMIT))
            } else {
                unboundedCachedCatalog
            }
            _state.update {
                it.copy(
                    loadingGames = cachedCatalog == null,
                    catalogResult = cachedCatalog ?: it.catalogResult,
                    games = cachedCatalog?.games ?: it.games,
                )
            }
            runCatching {
                withContext(Dispatchers.IO) {
                    withGfnCatalogAuth(auth) { token ->
                        catalogRepository.browseCatalog(
                            token = token,
                            providerStreamingBaseUrl = baseUrl,
                            searchQuery = searchQuery,
                            sortId = sortId,
                            filterIds = filterIds,
                            maxPages = if (androidTvProfile) TV_INITIAL_CATALOG_PAGE_COUNT else 3,
                            includeSupplementalPublicVariants = !androidTvProfile,
                        )
                    }
                }
            }.onSuccess { result ->
                val mergedLibrary = withContext(Dispatchers.Default) {
                    mergeKnownLibraryGames(state.value.libraryGames, result.games)
                }
                withContext(Dispatchers.IO) {
                    catalogCacheStore.saveCatalog(
                        userId = auth.user.userId,
                        providerStreamingBaseUrl = baseUrl,
                        searchQuery = searchQuery,
                        sortId = sortId,
                        filterIds = filterIds,
                        result = result,
                    )
                }
                _state.update {
                    it.copy(
                        catalogResult = result,
                        loadingGames = false,
                        games = result.games,
                        libraryGames = mergedLibrary.ifEmpty { it.libraryGames },
                    )
                }
                // Do NOT prune per-game overrides here: result.games is a bounded page
                // (maxPages * 120, or 120 on TV) and a filtered/search subset, not the
                // full catalog — pruning would silently delete user overrides for games
                // outside this page. Orphaned overrides are harmless (checked on launch).
            }.onFailure { error ->
                if (error is CancellationException) return@onFailure
                _state.update { it.copy(error = if (cachedCatalog != null) null else error.message ?: "Catalog refresh failed", loadingGames = false) }
            }
        }
    }

    private suspend fun showPrintedWasteSelector(game: GameInfo) {
        recordDebugEvent("queue", "Loading PrintedWaste selector game=${game.title}")
        _state.update {
            it.copy(
                pendingStoreChoiceGame = null,
                pendingPrintedWasteGame = game,
                printedWasteLoading = true,
                printedWasteError = null,
                printedWasteQueue = emptyMap(),
                printedWasteMapping = emptyMap(),
                printedWastePings = emptyMap(),
            )
        }
        loadPrintedWasteQueue(game)
    }

    private suspend fun loadPrintedWasteQueue(game: GameInfo) {
        recordDebugEvent("queue", "Fetching PrintedWaste queue data game=${game.title}")
        _state.update {
            it.copy(
                pendingStoreChoiceGame = null,
                pendingPrintedWasteGame = game,
                printedWasteLoading = true,
                printedWasteError = null,
            )
        }
        runCatching {
            coroutineScope {
                val queue = async { printedWasteRepository.fetchQueue() }
                val mapping = async { printedWasteRepository.fetchServerMapping() }
                val queueData = queue.await()
                val mappingData = mapping.await()
                val regions = queueData
                    .filter { (zoneId, _) -> isStandardPrintedWasteZoneId(zoneId) && mappingData[zoneId]?.nuked != true }
                    .map { (zoneId, _) ->
                        StreamRegion(name = zoneId, url = printedWasteZoneUrlForId(zoneId), pingMs = null)
                    }
                val pings = printedWasteRepository.pingRegions(regions).associate { it.url to it.pingMs }
                Triple(queueData, mappingData, pings)
            }
        }.onSuccess { (queue, mapping, pings) ->
            val usableZones = queue
                .filter { (zoneId, _) -> isStandardPrintedWasteZoneId(zoneId) && mapping[zoneId]?.nuked != true }
                .keys
            val bestZone = usableZones
                .mapNotNull { zoneId ->
                    val zone = queue[zoneId] ?: return@mapNotNull null
                    val url = printedWasteZoneUrlForId(zoneId)
                    Triple(zoneId, zone.QueuePosition, pings[url])
                }
                .minWithOrNull(
                    compareBy<Triple<String, Int, Long?>>(
                        { it.third ?: Long.MAX_VALUE },
                        { it.second },
                    ),
                )
            recordDebugEvent(
                "queue",
                "PrintedWaste queue loaded zones=${queue.size} usable=${usableZones.size} best=${bestZone?.first.orEmpty()} bestQueue=${bestZone?.second ?: 0} bestPing=${bestZone?.third ?: -1}",
            )
            _state.update {
                it.copy(
                    printedWasteQueue = queue,
                    printedWasteMapping = mapping,
                    printedWastePings = pings,
                    printedWasteLoading = false,
                    printedWasteError = null,
                )
            }
        }.onFailure { error ->
            if (error is CancellationException) throw error
            recordDebugEvent("queue", "PrintedWaste queue load failed error=${error.debugMessage()}")
            _state.update {
                it.copy(
                    printedWasteLoading = false,
                    printedWasteError = error.message ?: "PrintedWaste queue data unavailable",
                )
            }
        }
    }

    private suspend fun refreshActiveSession() {
        val auth = state.value.authSession ?: return
        val settings = effectiveStreamSettings()
        val token = auth.tokens.idToken ?: auth.tokens.accessToken
        val sessions = try {
            sessionRepository.getActiveSessions(token, effectiveStreamingBaseUrl(auth), settings)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            recordDebugEvent("session", "Failed to refresh active sessions error=${e.debugMessage()}")
            return
        }
        val active = sessions
            .firstOrNull { it.status in setOf(1, 2, 3) && it.matchesStreamSettings(settings) && it.sessionId != lastStoppedSessionId }
        _state.update { it.copy(activeSession = active) }
    }

    private suspend fun resumeKnownActiveSession(
        token: String,
        active: ActiveSessionInfo,
        settings: StreamSettings,
        baseUrl: String,
    ): SessionInfo? {
        if (!active.matchesStreamSettings(settings)) {
            recordDebugEvent(
                "queue",
                "Explicit resume is using active session settings active=${active.debugSummary()} requested=${settings.debugSummary()}",
            )
        }
        if (active.isReadyForClaim()) {
            recordDebugEvent("queue", "Active session already ready for claim ${active.debugSummary()}")
            _state.update { it.copy(launchPhase = "Resuming session") }
            return claimActiveSessionOrContinuePolling(token, active, settings)
        }

        val pending = active.toPendingSession(zone = "prod")
        recordDebugEvent("queue", "Hydrating active session before resume ${pending.debugSummary()}")
        val hydrated = try {
            sessionRepository.pollSession(
                token = token,
                streamingBaseUrl = active.streamingBaseUrl ?: baseUrl,
                serverIp = active.serverIp,
                zone = "prod",
                sessionId = active.sessionId,
                clientId = null,
                deviceId = null,
                settings = settings,
                appLaunchMode = currentAppLaunchMode(gameForActiveSession(active)),
            )
        } catch (e: CancellationException) {
            // A superseded coroutine must unwind. Swallowing cancellation here would let the
            // old resume continue into pollUntilReady() after retryQueue() bumped the
            // polling generation, defeating the guard inside that loop.
            throw e
        } catch (e: Throwable) {
            val providerStatus = (e as? CloudMatchRequestStatusException)?.statusCode
            val httpCode = (e as? CloudMatchHttpException)?.code
            if (isQueueAbandonedStatus(providerStatus) ||
                isQueueInvalidSessionStatus(providerStatus) ||
                providerStatus == 401 || providerStatus == 403 ||
                httpCode == 401 || httpCode == 403
            ) {
                recordDebugEvent("queue", "Resume hydrate permanent failure session=${pending.shortDebugId()} error=${e.debugMessage()}")
                throw e
            }
            recordDebugEvent("queue", "Resume hydrate failed session=${pending.shortDebugId()} error=${e.debugMessage()}")
            pending
        }
        val latest = mergeQueueSessionState(pending, hydrated)
        recordDebugEvent("queue", "Resume hydrate result ${latest.debugSummary()}")
        _state.update {
            it.copy(
                streamSession = latest,
                launchPhase = loadingPhaseFor(latest),
                queuePosition = queueDisplayPosition(latest),
                queueAdActiveId = chooseQueueAdActiveId(it.queueAdActiveId, latest),
            )
        }
        if (latest.isReadyForStream()) {
            val hydratedActive = active.copy(
                status = latest.status,
                queuePosition = latest.queuePosition,
                seatSetupStep = latest.seatSetupStep,
                streamingBaseUrl = latest.streamingBaseUrl ?: active.streamingBaseUrl,
                serverIp = latest.serverIp,
                signalingUrl = latest.signalingUrl,
            )
            recordDebugEvent("queue", "Resume session became ready ${latest.debugSummary()}")
            _state.update { it.copy(launchPhase = "Resuming session") }
            return claimActiveSessionOrContinuePolling(token, hydratedActive, settings)
        }
        return pollUntilReady(token, latest, settings)
    }

    /**
     * The host builds its virtual input devices from this when the session is created, and never
     * revisits it. It must therefore agree with what [shouldUseNativeTouch] decides at stream time:
     * a session created as GAMEPAD_FRIENDLY has no touchscreen, and will silently drop perfectly
     * well-formed touch packets.
     */
    private fun currentAppLaunchMode(game: GameInfo?): Int =
        appLaunchModeFor(_state.value.settings.androidTouch.nativeTouchMode, game, androidTvProfile)

    private fun appLaunchModeFor(game: GameInfo?): Int {
        val nativeTouchMode = _state.value.settings.androidTouch.nativeTouchMode
        val useNativeTouch = shouldUseNativeTouch(nativeTouchMode, game)
        val appLaunchMode = currentAppLaunchMode(game)
        recordDebugEvent(
            "launch",
            "Session identity title=${game?.title ?: "unknown"} id=${game?.id ?: "unknown"} " +
                "nativeTouchMode=$nativeTouchMode nativeTouch=$useNativeTouch " +
                "appLaunchMode=$appLaunchMode " +
                "identity=${if (shouldUseBrowserIdentity(appLaunchMode)) "browser" else "desktop"}",
        )
        return appLaunchMode
    }

    private suspend fun claimActiveSessionOrContinuePolling(
        token: String,
        active: ActiveSessionInfo,
        settings: StreamSettings,
    ): SessionInfo? {
        val game = _state.value.streamGame
            ?: pendingActiveSessionLaunch?.game
            ?: gameForActiveSession(active)
            ?: run {
                if (gamesJob?.isActive == true) {
                    withTimeoutOrNull(5_000L) {
                        gamesJob?.join()
                    }
                }
                gameForActiveSession(active)
            }
        if (_state.value.streamGame == null && game != null) {
            _state.update { it.copy(streamGame = game) }
        }
        if (game == null) {
            recordDebugEvent(
                "queue",
                "Claiming session ${active.shortDebugId()} appId=${active.appId} with null game; defaulting appLaunchMode to GAMEPAD_FRIENDLY",
            )
        }
        val appLaunchMode = appLaunchModeFor(game)
        return try {
            // Claiming re-sends the session request body, so repeating the mode the session was
            // created with keeps it from being downgraded mid-flight.
            sessionRepository.claimSession(
                token = token,
                active = active,
                settings = settings,
                appLaunchMode = appLaunchMode,
                dlssOverrides = dlssOverridesRequest(),
            )
        } catch (error: SessionClaimNotReadyException) {
            val fallback = active.toPendingSession(zone = "prod")
            val latest = error.latestSession?.let { mergeQueueSessionState(fallback, it) } ?: fallback
            recordDebugEvent("queue", "Claim stayed pending; continuing queue polling ${latest.debugSummary()}")
            _state.update {
                it.copy(
                    streamSession = latest,
                    activeStreamSettings = settings,
                    launchPhase = loadingPhaseFor(latest),
                    queuePosition = queueDisplayPosition(latest),
                    queueAdActiveId = chooseQueueAdActiveId(it.queueAdActiveId, latest),
                )
            }
            pollUntilReady(token, latest, settings)
        }
    }

    /**
     * Best-effort connectivity check used to pause queue polling while offline.
     * Returns true when the check itself cannot run — never block polling on a
     * failing system-service lookup.
     */
    private fun hasNetworkConnectivity(): Boolean {
        val connectivity = getApplication<Application>()
            .getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = connectivity.activeNetwork ?: return false
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun queueAbandonedException(
        latest: SessionInfo,
        statusCode: Int?,
        source: String,
    ): QueueAbandonedException {
        // Drop the last queue number immediately: on the abandoned screen it is
        // stale and would otherwise keep the user waiting on a dead session.
        val abandoned = latest.copy(queuePosition = null)
        recordDebugEvent(
            "queue",
            "Stopping queue polling: provider abandoned session source=$source status=${statusCode ?: "unknown"} ${abandoned.debugSummary()}",
        )
        return QueueAbandonedException(abandoned, statusCode)
    }

    private suspend fun pollUntilReady(token: String, created: SessionInfo, settings: StreamSettings): SessionInfo? {
        val currentGeneration = pollingGeneration
        var currentToken = token
        var latest = created
        var pollCount = 0
        val launchBase = created.streamingBaseUrl ?: effectiveStreamingBaseUrl()
        var assignedPollBase = created.sessionControlPollBaseUrl()
        val pollStartMs = android.os.SystemClock.elapsedRealtime()
        var consecutivePollFailures = 0
        var consecutiveInvalidSessionPolls = 0
        var tokenRefreshAttempts = 0
        var adWaitStartMs = 0L
        recordDebugEvent("queue", "Begin polling gen=$currentGeneration ${latest.debugSummary()}")
        val initialIncoming = queueDisplayPosition(latest)
        val initialPosition = if (isPastQueue(latest)) null else initialIncoming
        var lowestQueuePosition: Int? = initialPosition
        var lastSessionId: String = latest.sessionId
        val queueTrendEstimator = QueueTrendEstimator(latest.sessionId)
        val initialWaitUpdate = queueTrendEstimator.observe(initialPosition, pollStartMs)
        // Defense-in-depth, not the primary fix: there is no suspend point between the
        // generation capture above and this first state write, so retryQueue() cannot
        // interleave here on the single-threaded main dispatcher. The real fix is #1
        // (stop swallowing CancellationException) plus the guard at the top of the loop below.
        if (currentGeneration != pollingGeneration) {
            recordDebugEvent("queue", "Polling cancelled by newer generation before initial state update (current=$currentGeneration, active=$pollingGeneration)")
            return null
        }
        _state.update {
            it.copy(
                streamSession = latest,
                launchPhase = loadingPhaseFor(latest),
                queuePosition = initialPosition,
                queueWaitStatus = initialWaitUpdate?.status,
                queueAdActiveId = chooseQueueAdActiveId(it.queueAdActiveId, latest),
                queueAbandoned = false,
                bestQueuePosition = it.bestQueuePosition ?: initialPosition,
                lastPositionChangeMs = if (it.lastPositionChangeMs > 0L) it.lastPositionChangeMs else pollStartMs,
            )
        }
        while (!latest.isReadyForStream()) {
            if (currentGeneration != pollingGeneration) {
                recordDebugEvent("queue", "Polling cancelled by newer generation (current=$currentGeneration, active=$pollingGeneration)")
                return null
            }
            // Circuit breaker: hard ceiling of 3 hours during active queue progression.
            if (android.os.SystemClock.elapsedRealtime() - pollStartMs >= POLL_MAX_DURATION_MS) {
                recordDebugEvent("queue", "Polling timed out after ${POLL_MAX_DURATION_MS / 60_000} minutes ${latest.debugSummary()}")
                error("The queue is taking too long. Please try again later.")
            }
            // While offline, pause polling instead of hammering the server every 2 seconds.
            if (!hasNetworkConnectivity()) {
                recordDebugEvent("queue", "No network connectivity; pausing queue polling until the network returns")
                var offlineWaitMs = 0L
                while (!hasNetworkConnectivity() && offlineWaitMs < 60_000L) {
                    if (currentGeneration != pollingGeneration) return null
                    kotlinx.coroutines.delay(5_000L)
                    offlineWaitMs += 5_000L
                }
                continue
            }
            val waitingForAds = shouldWaitForQueueAdPlayback(latest.adState)
            val nowElapsedMs = android.os.SystemClock.elapsedRealtime()
            if (waitingForAds) {
                if (adWaitStartMs == 0L) adWaitStartMs = nowElapsedMs
            } else {
                adWaitStartMs = 0L
            }
            val adWaitExceeded = adWaitStartMs > 0L && (nowElapsedMs - adWaitStartMs >= QUEUE_AD_WAIT_MAX_DURATION_MS)
            if (adWaitExceeded) {
                recordDebugEvent(
                    "queue",
                    "Queue ad playback wait exceeded ${QUEUE_AD_WAIT_MAX_DURATION_MS / 1000}s; falling back to 2s polling interval",
                )
            }
            val waitMs = if (waitingForAds && !adWaitExceeded) 8_000L else 2_000L
            if (waitMs > 2_000L) {
                recordDebugEvent(
                    "queue",
                    "Waiting for queue ad playback session=${latest.shortDebugId()} ads=${sessionAdItems(latest.adState).size} paused=${latest.adState?.isQueuePaused} message=${latest.adState?.message.orEmpty()}",
                )
            }
            if (waitMs > 2_000L) {
                var elapsedMs = 0L
                while (elapsedMs < waitMs) {
                    if (currentGeneration != pollingGeneration) return null
                    kotlinx.coroutines.delay(500L)
                    elapsedMs += 500L
                    state.value.streamSession
                        ?.takeIf { it.sessionId == latest.sessionId }
                        ?.let { latest = mergeQueueSessionState(latest, it) }
                    if (!shouldWaitForQueueAdPlayback(latest.adState) || latest.isReadyForStream()) {
                        break
                    }
                }
            } else {
                kotlinx.coroutines.delay(waitMs)
            }
            if (currentGeneration != pollingGeneration) return null
            if (latest.isReadyForStream()) {
                break
            }
            pollCount += 1
            val pollTarget = assignedPollBase ?: launchBase
            val polled = try {
                sessionRepository.pollSession(
                    token = currentToken,
                    streamingBaseUrl = pollTarget,
                    serverIp = null,
                    zone = latest.zone,
                    sessionId = latest.sessionId,
                    clientId = latest.clientId,
                    deviceId = latest.deviceId,
                    settings = settings,
                    appLaunchMode = currentAppLaunchMode(state.value.streamGame),
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (currentGeneration != pollingGeneration) return null
                val providerStatus = (e as? CloudMatchRequestStatusException)?.statusCode
                val httpCode = (e as? CloudMatchHttpException)?.code
                if (providerStatus == 401 || providerStatus == 403 ||
                    httpCode == 401 || httpCode == 403
                ) {
                    if (tokenRefreshAttempts < 2) {
                        tokenRefreshAttempts++
                        recordDebugEvent("queue", "Poll #$pollCount 401/403 received; attempting token refresh ($tokenRefreshAttempts/2)")
                        val refreshedSession = try {
                            authRepository.restore(forceRefresh = true)
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: Throwable) {
                            null
                        }
                        if (currentGeneration != pollingGeneration) return null
                        val refreshedTokens = refreshedSession?.tokens
                        val newToken = refreshedTokens?.idToken ?: refreshedTokens?.accessToken
                        val currentAuthSnapshot = state.value.authSession
                        if (
                            !newToken.isNullOrBlank() &&
                            refreshedSession != null &&
                            refreshedTokens != null &&
                            currentAuthSnapshot != null &&
                            refreshedSession.isSameAuthAccount(currentAuthSnapshot)
                        ) {
                            currentToken = newToken
                            _state.update { s ->
                                val activeAuth = s.authSession
                                if (activeAuth != null && refreshedSession.isSameAuthAccount(activeAuth)) {
                                    s.copy(authSession = activeAuth.copy(tokens = refreshedTokens))
                                } else {
                                    s
                                }
                            }
                            recordDebugEvent("queue", "Token refresh succeeded for queue polling; retrying immediately")
                            continue
                        }
                    }
                    recordDebugEvent("queue", "Poll #$pollCount unauthorized/forbidden (HTTP ${httpCode ?: providerStatus}): ${e.message}")
                    throw e
                }
                when {
                    isQueueAbandonedStatus(providerStatus) -> {
                        throw queueAbandonedException(latest, providerStatus, "poll request")
                    }
                    isQueueInvalidSessionStatus(providerStatus) -> {
                        consecutiveInvalidSessionPolls += 1
                        recordDebugEvent(
                            "queue",
                            "Poll #$pollCount invalid session status=22 attempt=$consecutiveInvalidSessionPolls/${QUEUE_INVALID_SESSION_MAX_CONSECUTIVE_POLLS} session=${latest.shortDebugId()}",
                        )
                        if (consecutiveInvalidSessionPolls >= QUEUE_INVALID_SESSION_MAX_CONSECUTIVE_POLLS) {
                            throw queueAbandonedException(latest, providerStatus, "repeated invalid session")
                        }
                        continue
                    }
                    else -> {
                        // A different failure breaks the "consecutive 22" streak.
                        consecutiveInvalidSessionPolls = 0
                        consecutivePollFailures += 1
                        if (consecutivePollFailures >= QUEUE_POLL_MAX_CONSECUTIVE_FAILURES) {
                            recordDebugEvent("queue", "Poll #$pollCount reached max consecutive failures ($consecutivePollFailures): ${e.message}")
                            throw IllegalStateException("Queue polling failed after $consecutivePollFailures consecutive attempts: ${e.message}", e)
                        }
                        val backoffMs = minOf(POLL_RETRY_MAX_BACKOFF_MS, 2_000L shl consecutivePollFailures.coerceAtMost(4))
                        recordDebugEvent(
                            "queue",
                            "Poll #$pollCount failed (status=${providerStatus ?: "none"}): ${e.message}. Retrying in ${backoffMs}ms...",
                        )
                        kotlinx.coroutines.delay(backoffMs)
                        continue
                    }
                }
            }
            if (currentGeneration != pollingGeneration) return null
            consecutivePollFailures = 0
            tokenRefreshAttempts = 0
            polled.sessionControlPollBaseUrl()?.let { nextPollBase ->
                if (nextPollBase != assignedPollBase) {
                    recordDebugEvent("queue", "Next queue poll target=${hostForDebug(nextPollBase)} from sessionControlInfo.ip")
                }
                assignedPollBase = nextPollBase
            }
            latest = mergeQueueSessionState(latest, polled)
            recordDebugEvent("queue", "Poll #$pollCount result ${latest.debugSummary()}")
            // Some provider responses put the terminal code on the session itself
            // instead of requestStatus; treat it the same way.
            if (isQueueAbandonedStatus(latest.status)) {
                throw queueAbandonedException(latest, latest.status, "poll session state")
            }
            if (isQueueInvalidSessionStatus(latest.status)) {
                consecutiveInvalidSessionPolls += 1
                recordDebugEvent(
                    "queue",
                    "Poll #$pollCount session state=22 attempt=$consecutiveInvalidSessionPolls/${QUEUE_INVALID_SESSION_MAX_CONSECUTIVE_POLLS} session=${latest.shortDebugId()}",
                )
                if (consecutiveInvalidSessionPolls >= QUEUE_INVALID_SESSION_MAX_CONSECUTIVE_POLLS) {
                    throw queueAbandonedException(latest, latest.status, "repeated invalid session state")
                }
            } else {
                consecutiveInvalidSessionPolls = 0
            }
            if (latest.sessionId != lastSessionId) {
                lastSessionId = latest.sessionId
                lowestQueuePosition = if (isPastQueue(latest)) null else queueDisplayPosition(latest)
            }
            val rawPosition = queueDisplayPosition(latest)
            val previousPosition = state.value.streamSession
                ?.takeIf { it.sessionId == latest.sessionId }
                ?.let { state.value.queuePosition }
            val currentPosition = if (isPastQueue(latest)) null else lowerOnlyQueuePosition(lowestQueuePosition, rawPosition)
            if (currentPosition != null) {
                lowestQueuePosition = currentPosition
            }
            val nowMs = android.os.SystemClock.elapsedRealtime()
            val currentState = state.value

            val positionChanged = currentPosition != null && previousPosition != null && currentPosition != previousPosition
            val isFirstPosition = currentPosition != null && currentState.lastPositionChangeMs == 0L

            val nextBestQueuePosition = when {
                currentPosition == null -> currentState.bestQueuePosition
                currentState.bestQueuePosition == null -> currentPosition
                currentPosition < currentState.bestQueuePosition -> currentPosition
                else -> currentState.bestQueuePosition
            }

            val nextLastPositionChangeMs = when {
                positionChanged || isFirstPosition -> nowMs
                currentState.lastPositionChangeMs > 0L -> currentState.lastPositionChangeMs
                else -> nowMs
            }

            val isStuck = !currentState.stuckWarningShown &&
                currentPosition != null &&
                nextLastPositionChangeMs > 0L &&
                (nowMs - nextLastPositionChangeMs >= QUEUE_STUCK_WARNING_MS)

            val nextStuckWarningShown = when {
                positionChanged -> false
                isStuck -> true
                else -> currentState.stuckWarningShown
            }

            val nextQueueStuckWarning = when {
                positionChanged -> false
                isStuck -> true
                else -> currentState.queueStuckWarning
            }

            if (isStuck && !currentState.stuckWarningShown) {
                recordDebugEvent(
                    "queue",
                    "Queue appears stuck at position $currentPosition (no position change for ${QUEUE_STUCK_WARNING_MS / 60_000} min)",
                )
            }
            val waitUpdate = queueTrendEstimator.observe(currentPosition, android.os.SystemClock.elapsedRealtime())
            _state.update {
                it.copy(
                    streamSession = latest,
                    launchPhase = loadingPhaseFor(latest),
                    queuePosition = currentPosition,
                    queueWaitStatus = if (currentPosition == null) null else waitUpdate?.status ?: it.queueWaitStatus,
                    queueAdActiveId = chooseQueueAdActiveId(it.queueAdActiveId, latest),
                    bestQueuePosition = nextBestQueuePosition,
                    lastPositionChangeMs = nextLastPositionChangeMs,
                    stuckWarningShown = nextStuckWarningShown,
                    queueStuckWarning = nextQueueStuckWarning,
                )
            }
        }
        if (currentGeneration != pollingGeneration) return null
        recordDebugEvent("queue", "Polling complete after $pollCount polls ${latest.debugSummary()}")
        _state.update {
            it.copy(
                queueWaitStatus = null,
                queueStuckWarning = false,
                stuckWarningShown = false,
                bestQueuePosition = null,
                lastPositionChangeMs = 0L,
            )
        }
        return latest
    }

    /**
     * Classifies a session-creation failure as transient (worth retrying) or
     * terminal (fail fast). Network I/O problems are transient. CloudMatch
     * failures surface as IllegalStateException from `check(status == 1)` in
     * toSessionInfo with message "CloudMatch returned status N: ...":
     * status 81 alone means "server busy" (transient), but 81 combined with
     * "limited" is a limited-mode entitlement failure (terminal) — see
     * LaunchErrors.kt. All other non-1 statuses are terminal.
     */
    private fun isTransientCreateSessionError(error: Throwable?): Boolean {
        if (error is java.io.IOException) return true
        if (error is IllegalStateException) {
            val message = error.message ?: return false
            val status = CLOUDMATCH_STATUS_REGEX.find(message)?.groupValues?.getOrNull(1)?.toIntOrNull()
            return status == 81 && !message.contains("limited", ignoreCase = true)
        }
        return false
    }

    /**
     * Creates a session, retrying transient failures (see [isTransientCreateSessionError])
     * a few times before surfacing the error. Terminal failures fail fast.
     */
    private suspend fun createSessionWithRetry(
        token: String,
        streamingBaseUrl: String?,
        appId: String,
        internalTitle: String,
        zone: String,
        settings: StreamSettings,
        accountLinked: Boolean,
        appLaunchMode: Int,
    ): SessionInfo {
        var lastError: Throwable? = null
        repeat(CREATE_SESSION_MAX_ATTEMPTS) { attempt ->
            val result = runCatching {
                sessionRepository.createSession(
                    token = token,
                    streamingBaseUrl = streamingBaseUrl,
                    appId = appId,
                    internalTitle = internalTitle,
                    zone = zone,
                    settings = settings,
                    accountLinked = accountLinked,
                    appLaunchMode = appLaunchMode,
                    dlssOverrides = dlssOverridesRequest(),
                )
            }
            if (result.isSuccess) {
                val created = result.getOrThrow()
                recordDebugEvent("queue", "createSession attempt ${attempt + 1} succeeded: ${created.debugSummary()}")
                return created
            }
            val error = result.exceptionOrNull()
            if (error is CancellationException) throw error
            val detail = when (error) {
                is CloudMatchRequestStatusException ->
                    "statusCode=${error.statusCode} unifiedCode=${error.unifiedErrorCode} desc=${error.statusDescription}"
                is CloudMatchHttpException ->
                    "httpCode=${error.code} message=${error.message}"
                else -> error?.debugMessage()
            }
            if (!isTransientCreateSessionError(error)) {
                recordDebugEvent("queue", "createSession attempt ${attempt + 1} failed non-transient ($detail)")
                throw error ?: IllegalStateException("Session creation failed")
            }
            lastError = error
            if (attempt < CREATE_SESSION_MAX_ATTEMPTS - 1) {
                val backoffMs = CREATE_SESSION_RETRY_BASE_MS shl attempt
                recordDebugEvent("queue", "createSession attempt ${attempt + 1} failed transient ($detail), retrying in ${backoffMs}ms")
                kotlinx.coroutines.delay(backoffMs)
            }
        }
        recordDebugEvent("queue", "createSession failed after $CREATE_SESSION_MAX_ATTEMPTS attempts: ${lastError?.debugMessage()}")
        throw lastError ?: IllegalStateException("Session creation failed")
    }

    /**
     * Re-queues the current game from scratch. Used by the "queue looks stuck" retry button:
     * cancels the wedged launch and starts a fresh session creation.
     */
    fun retryQueue() {
        if (retryQueueJob?.isActive == true) {
            recordDebugEvent("queue", "Ignored queue retry while the previous retry is still running")
            return
        }
        pollingGeneration++
        val snapshot = state.value
        val game = snapshot.streamGame ?: return
        val oldSession = snapshot.streamSession
        val lastQueuePos = oldSession?.queuePosition ?: snapshot.queuePosition
        val waitDurationSec = oldSession?.timerStartedAtMs?.let {
            ((System.currentTimeMillis() - it) / 1000L).coerceAtLeast(0L)
        }
        val targetServerId = oldSession?.zone?.takeIf { it.isNotBlank() } ?: hostForDebug(snapshot.streamLaunchBaseUrl)
        recordDebugEvent(
            "queue",
            "Queue retry requested by user gen=$pollingGeneration game=${game.title} abandoned=${snapshot.queueAbandoned} " +
                "oldSessionId=${oldSession?.shortDebugId() ?: "-"} lastQueuePos=${lastQueuePos ?: "-"} waitDurationSec=${waitDurationSec ?: "-"} " +
                "targetServerId=$targetServerId base=${hostForDebug(snapshot.streamLaunchBaseUrl)}",
        )
        launchJob?.cancel()
        // Null it immediately: play() refuses while launchJob.isActive (a cancelled
        // job stays "active" until its coroutine finishes), so without this the
        // retry button silently does nothing. Same pattern as launchWithPrintedWaste.
        launchJob = null
        resetThermalWarningState()
        _state.update {
            it.copy(
                queueStuckWarning = false,
                queueAbandoned = false,
                videoOfferTimeout = false,
                bestQueuePosition = null,
                lastPositionChangeMs = 0L,
                stuckWarningShown = false,
                queuePosition = null,
                queueAdActiveId = null,
                streamSession = null,
                error = null,
            )
        }
        // Stop the abandoned cloud session before re-queueing: without this the old
        // session stays alive server-side and can block the new one (queue looking
        // stuck again right after a retry). The stop is awaited inside a dedicated job
        // so play()'s active-session check runs after the DELETE finished; a
        // fire-and-forget stop raced that check and made the retry land straight back
        // in the "Active session found" dialog. Tolerant by design — a failed or slow
        // stop is only logged and must never cancel the play() below.
        val auth = snapshot.authSession
        val stopSettings = snapshot.activeStreamSettings ?: effectiveStreamSettings()
        retryQueueJob = viewModelScope.launch {
            try {
                var stoppedSessionId: String? = null
                if (auth != null && oldSession != null) {
                    val token = auth.tokens.idToken ?: auth.tokens.accessToken
                    val stopped = try {
                        withTimeoutOrNull(RETRY_QUEUE_STOP_TIMEOUT_MS) {
                            sessionRepository.stopSession(token, oldSession, stopSettings, appLaunchMode = currentAppLaunchMode(game))
                            true
                        } ?: run {
                            recordDebugEvent(
                                "queue",
                                "Timed out after ${RETRY_QUEUE_STOP_TIMEOUT_MS}ms stopping abandoned cloud session " +
                                    "${oldSession.shortDebugId()} before retry, continuing",
                            )
                            false
                        }
                    } catch (e: CancellationException) {
                        // ViewModel teardown must unwind instead of being reported as an
                        // ordinary network failure.
                        throw e
                    } catch (e: Throwable) {
                        recordDebugEvent("queue", "Failed to stop abandoned cloud session ${oldSession.shortDebugId()} before retry error=${e.debugMessage()}")
                        false
                    }
                    if (stopped) {
                        lastStoppedSessionId = oldSession.sessionId
                        stoppedSessionId = oldSession.sessionId
                        recordDebugEvent("queue", "Stopped abandoned cloud session ${oldSession.shortDebugId()} before retry")
                    }
                } else {
                    recordDebugEvent("queue", "Retry requested with nothing to stop auth=${auth != null} oldSession=${oldSession?.shortDebugId() ?: "-"}")
                }
                // Re-create the session from scratch on the same server, keeping the
                // measured ping so the high-ping warning survives the retry. The id we
                // just deleted is excluded from the launch conflict check: the active
                // session list can still list it briefly after the DELETE (and a timed
                // out DELETE leaves the outcome open), so treating it as a conflict
                // would put the retry right back into the stuck queue.
                play(
                    game,
                    streamingBaseUrlOverride = snapshot.streamLaunchBaseUrl,
                    skipPrintedWaste = true,
                    skipStoreChoice = true,
                    serverPingMs = snapshot.streamServerPingMs,
                    excludeActiveSessionId = stoppedSessionId,
                )
            } finally {
                retryQueueJob = null
            }
        }
    }

    fun retryWithAnotherServer() {
        val snapshot = state.value
        val game = snapshot.streamGame
        val auth = snapshot.authSession
        val returnPage = snapshot.streamReturnPage ?: AppPage.Home
        recordDebugEvent("stream", "User chose try another server after video offer timeout game=${game?.title}")
        pollingGeneration++
        quickLaunchGeneration++
        quickLaunchJob?.cancel()
        quickLaunchJob = null
        printedWasteJob?.cancel()
        printedWasteJob = null
        launchJob?.cancel()
        launchJob = null
        retryQueueJob?.cancel()
        retryQueueJob = null
        CellularNetworkStatus.stopMonitoring(getApplication())
        resetThermalWarningState()
        _state.update {
            it.copy(
                videoOfferTimeout = false,
                streamSession = null,
                activeStreamSettings = null,
                streamGame = null,
                streamStatus = "idle",
                streamLaunchMinimized = false,
                streamReturnPage = null,
                launchPhase = "",
                queuePosition = null,
                queueAdActiveId = null,
                queueAbandoned = false,
                queueStuckWarning = false,
                bestQueuePosition = null,
                lastPositionChangeMs = 0L,
                stuckWarningShown = false,
                streamServerPingMs = null,
                streamLaunchBaseUrl = null,
                pendingStoreChoiceGame = null,
                activeSessionDecision = null,
                page = returnPage,
                selectedGame = game,
            )
        }
        if (game != null && auth != null && shouldUsePrintedWasteQueue(auth)) {
            viewModelScope.launch {
                showPrintedWasteSelector(game)
            }
        }
    }

    fun dismissVideoOfferTimeout() {
        _state.update { it.copy(videoOfferTimeout = false) }
    }

    private fun effectiveStreamingBaseUrl(sessionOverride: AuthSession? = null): String {
        val settings = state.value.settings
        val auth = sessionOverride ?: state.value.authSession
        val provider = auth?.provider ?: state.value.selectedProvider
        return streamingBaseForLaunch(provider, settings.stream.region)
    }

    private fun shouldUsePrintedWasteQueue(auth: AuthSession): Boolean {
        if (state.value.settings.hideServerSelector) return false
        if (!auth.provider.code.equals("NVIDIA", ignoreCase = true)) return false
        if (!isFreeTier()) return false
        return !isAllianceStreamingBaseUrl(effectiveStreamingBaseUrl(auth))
    }

    private fun isFreeTier(): Boolean {
        val tier = state.value.subscriptionInfo?.membershipTier ?: state.value.authSession?.user?.membershipTier
        return tier.isNullOrBlank() || tier.equals("FREE", ignoreCase = true)
    }

    private fun isAllianceStreamingBaseUrl(streamingBaseUrl: String): Boolean {
        val host = runCatching { Uri.parse(streamingBaseUrl).host.orEmpty() }.getOrDefault("")
        return host.isNotBlank() && !host.endsWith(".nvidiagrid.net", ignoreCase = true)
    }

    private fun isStandardPrintedWasteZoneId(zoneId: String): Boolean =
        zoneId.startsWith("NP-") && !zoneId.startsWith("NPA-")

    private fun printedWasteZoneUrlForId(zoneId: String): String =
        "https://${zoneId.lowercase()}.cloudmatchbeta.nvidiagrid.net/"

    private fun chooseQueueAdActiveId(currentId: String?, session: SessionInfo?): String? {
        val ads = sessionAdItems(session?.adState)
        if (!isSessionAdsRequired(session?.adState) || ads.isEmpty()) return null
        return ads.firstOrNull { it.adId == currentId }?.adId ?: ads.first().adId
    }

    private fun loadingPhaseFor(session: SessionInfo): String =
        when {
            queueDisplayPosition(session) != null || session.seatSetupStep == 1 -> "Queue"
            session.status == 0 || session.status == 1 -> "Checking queue"
            else -> "Setting up rig"
        }

    private fun ActiveSessionInfo.toPendingSession(zone: String): SessionInfo {
        val host = serverIp.orEmpty()
        val signalingServer = when {
            host.isBlank() -> ""
            host.contains(":") -> host
            else -> "$host:443"
        }
        return SessionInfo(
            sessionId = sessionId,
            status = status,
            queuePosition = queuePosition,
            seatSetupStep = seatSetupStep,
            zone = zone,
            streamingBaseUrl = streamingBaseUrl,
            serverIp = host,
            signalingServer = signalingServer,
            signalingUrl = signalingUrl ?: host.takeIf { it.isNotBlank() }?.let { "wss://$it:443/nvst/" }.orEmpty(),
            gpuType = gpuType,
            deviceId = authStore.stableDeviceId(),
            // Unified timer-anchor policy: resolve from the same store that
            // withSessionTimerAnchor() uses, so the pending session carries a
            // real anchor instead of null (which the UI and
            // isFreshlyCreatedSession() would otherwise treat as "just now").
            timerStartedAtMs = sessionTimerAnchorStore.startedAtMsFor(sessionId),
        )
    }

    private fun SessionInfo.toRecoveryActiveSession(appId: Int, fallbackActive: ActiveSessionInfo?): ActiveSessionInfo? {
        if (serverIp.isBlank() || appId <= 0) return null
        return ActiveSessionInfo(
            sessionId = sessionId,
            appId = appId,
            gpuType = gpuType ?: fallbackActive?.gpuType,
            status = status.takeIf { it in setOf(2, 3) } ?: 2,
            queuePosition = queuePosition,
            seatSetupStep = seatSetupStep,
            streamingBaseUrl = streamingBaseUrl ?: fallbackActive?.streamingBaseUrl,
            serverIp = serverIp,
            signalingUrl = signalingUrl.takeIf { it.isNotBlank() } ?: fallbackActive?.signalingUrl,
            resolution = fallbackActive?.resolution,
            fps = fallbackActive?.fps,
            settingsSignature = fallbackActive?.settingsSignature,
        )
    }

    private fun SessionInfo.toActiveRecoverySession(fallbackActive: ActiveSessionInfo?): ActiveSessionInfo? {
        val appId = fallbackActive?.takeIf { it.sessionId == sessionId }?.appId ?: fallbackActive?.appId ?: return null
        return toRecoveryActiveSession(appId, fallbackActive)
    }

    private fun shouldSendAccountLinked(game: GameInfo, variant: GameVariant?): Boolean {
        return shouldLaunchWithAccountLinked(game, variant)
    }

    private fun normalizeLaunchError(error: Throwable, gameTitle: String? = null): String =
        normalizeLaunchErrorMessage(error, gameTitle)

    private fun AuthSession.toSavedAccount(): SavedAccount =
        SavedAccount(
            userId = user.userId,
            displayName = user.displayName,
            email = user.email,
            avatarUrl = user.avatarUrl,
            membershipTier = user.membershipTier,
            providerCode = provider.code,
        )

    private fun AuthSession.withSubscriptionTier(subscription: SubscriptionInfo?): AuthSession {
        val tier = subscription?.membershipTier?.takeIf { it.isNotBlank() } ?: return this
        return if (user.membershipTier == tier) this else copy(user = user.copy(membershipTier = tier))
    }

    private suspend fun <T> withGfnCatalogAuth(
        session: AuthSession,
        request: suspend (String) -> T,
    ): T {
        val current = state.value.authSession?.takeIf { it.isSameAuthAccount(session) }
            ?: throw CancellationException("The signed-in account changed")
        return retryGfnCatalogUnauthorized(
            session = current,
            refresh = { rejected ->
                val refreshed = try {
                    authRepository.restore(removeExpiredSessionOnFailure = false, rejectedSession = rejected)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    recordDebugEvent("auth", "Catalog sign-in refresh failed error=${error.debugMessage()}")
                    throw error
                }
                if (refreshed != null) {
                    _state.update { currentState ->
                        val active = authStore.activeSession()
                        if (currentState.authSession.isSameAuthAccount(rejected) && active.isSameAuthAccount(rejected)) {
                            currentState.copy(authSession = active, savedAccounts = savedAccountsSnapshot())
                        } else {
                            currentState
                        }
                    }
                }
                val active = authStore.activeSession()
                if (!state.value.authSession.isSameAuthAccount(rejected) || !active.isSameAuthAccount(rejected)) {
                    throw CancellationException("The signed-in account changed")
                }
                active.takeIf { refreshed != null }
            },
            request = request,
        )
    }

    private fun persistSubscriptionTier(session: AuthSession, subscription: SubscriptionInfo?) {
        val saved = authStore.activeSession()?.takeIf { it.isSameAuthAccount(session) } ?: return
        val enriched = saved.withSubscriptionTier(subscription)
        if (enriched != saved) authStore.updateSessionIfUnchanged(saved, enriched)
    }

    private fun savedAccountsSnapshot(): List<SavedAccount> =
        authStore.state.value.sessions.map { session -> session.toSavedAccount() }
}

internal fun externalLaunchIdFromParts(
    extras: List<String?>,
    scheme: String?,
    host: String?,
    pathSegments: List<String>,
    schemeSpecificPart: String?,
    queryParameters: Map<String, String?>,
): String? {
    val normalizedScheme = scheme.orEmpty().lowercase(Locale.US)
    val uriCandidates = if (normalizedScheme == "opennow") {
        buildList {
            add(queryParameters["id"])
            add(queryParameters["appId"])
            add(queryParameters["launchAppId"])
            val routeHost = host.orEmpty()
            if (routeHost.equals("launch", ignoreCase = true)) {
                add(pathSegments.firstOrNull())
            } else if (routeHost.isNotBlank()) {
                add(routeHost)
            }
            if (pathSegments.firstOrNull()?.equals("launch", ignoreCase = true) == true) {
                add(pathSegments.getOrNull(1))
            }
            add(pathSegments.lastOrNull())
            add(schemeSpecificPart)
        }
    } else {
        emptyList()
    }
    return (extras + uriCandidates).firstNotNullOfOrNull { it.normalizedExternalLaunchId() }
}

private fun String?.normalizedExternalLaunchId(): String? {
    val trimmed = this?.trim()?.trim('/', '?', '#') ?: return null
    if (trimmed.isBlank() || trimmed.equals("launch", ignoreCase = true)) return null
    val cleaned = trimmed
        .removePrefix("//")
        .substringBefore('#')
        .substringBefore('?')
        .trim('/')
    if (cleaned.isBlank() || cleaned.equals("launch", ignoreCase = true)) return null
    return cleaned.split('/').lastOrNull { it.isNotBlank() && !it.equals("launch", ignoreCase = true) }
}

private fun shortDebugId(value: String?): String {
    val text = value.orEmpty()
    if (text.length <= 12) return text
    return "${text.take(6)}...${text.takeLast(4)}"
}

private fun hostForDebug(url: String?): String =
    runCatching { Uri.parse(url.orEmpty()).host.orEmpty() }
        .getOrDefault("")
        .ifBlank { url.orEmpty().take(80) }

private fun Throwable.debugMessage(): String {
    val type = javaClass.simpleName.ifBlank { "Throwable" }
    val text = message.orEmpty()
        .lineSequence()
        .joinToString(" ") { it.trim() }
        .take(DEBUG_EVENT_MESSAGE_LIMIT)
    return if (text.isBlank()) type else "$type: $text"
}

private fun StreamSettings.debugSummary(): String =
    "res=$resolution aspect=$aspectRatio fps=$fps bitrate=$maxBitrateMbps codec=$codec color=${colorQuality.name} hdr=$hdrEnabled l4s=$enableL4S gsync=$enableCloudGsync sharp=$streamSharpeningEnabled"

private fun StreamRuntimeStats.hasDebugValues(): Boolean =
    bitrateKbps != null ||
        pingMs != null ||
        fps != null ||
        receivedFps != null ||
        decodedFps != null ||
        !resolution.isNullOrBlank() ||
        !codec.isNullOrBlank()

private fun StreamRuntimeStats.debugSummary(): String =
    "bitrateKbps=${bitrateKbps ?: 0} pingMs=${pingMs ?: -1} fps=${fps ?: 0} receivedFps=${receivedFps ?: 0} decodedFps=${decodedFps ?: 0} resolution=${resolution.orEmpty()} codec=${codec.orEmpty()}"

private fun TimedStreamRuntimeStats.debugSummary(nowMs: Long): String {
    val formatter = DateFormat.getTimeInstance(DateFormat.MEDIUM, Locale.US)
    val ageMs = (nowMs - capturedAtMs).coerceAtLeast(0L)
    return "capturedAt=${formatter.format(Date(capturedAtMs))} ageMs=$ageMs session=${shortDebugId(sessionId)} ${stats.debugSummary()}"
}

private fun SessionInfo.shortDebugId(): String = shortDebugId(sessionId)

private fun SessionInfo.debugSummary(): String {
    val elapsedSec = timerStartedAtMs?.let { ((System.currentTimeMillis() - it) / 1000L).coerceAtLeast(0L) } ?: "-"
    val urlHost = hostForDebug(streamingBaseUrl)
    val regionServerId = zone.ifBlank { "-" }
    val queuePos = queuePosition ?: "-"
    val seatStep = seatSetupStep ?: "-"
    val seatEta = seatSetupEta ?: "-"
    return "id=${shortDebugId()} status=$status ready=${isReadyForStream()} queuePos=$queuePos seatStep=$seatStep seatEta=$seatEta region/serverId=$regionServerId urlHost=$urlHost elapsedSec=$elapsedSec adsRequired=${isSessionAdsRequired(adState)} ads=${sessionAdItems(adState).size} paused=${adState?.isQueuePaused} base=$urlHost server=${serverIp.take(80)}"
}

private fun ActiveSessionInfo.shortDebugId(): String = shortDebugId(sessionId)

private fun ActiveSessionInfo.debugSummary(): String =
    "id=${shortDebugId()} app=$appId status=$status queue=${queuePosition ?: "-"} seat=${seatSetupStep ?: "-"} base=${hostForDebug(streamingBaseUrl)} server=${serverIp.orEmpty().take(80)} res=${resolution.orEmpty()} fps=${fps ?: 0}"

private fun NegotiatedStreamProfile.debugSummary(): String =
    "res=${resolution.orEmpty()} fps=${fps ?: 0} codec=${codec?.name.orEmpty()} color=${colorQuality?.name.orEmpty()} l4s=$enableL4S gsync=$enableCloudGsync reflex=$enableReflex"

private fun SessionMonitorSnapshot.debugSummary(): String =
    "requested=${requestedResolution.orEmpty()}@${requestedFps ?: 0} " +
        "returned=${returnedResolution.orEmpty()}@${returnedFps ?: 0} final=${finalSelectedResolution.orEmpty()}"

private fun StreamingFeatures.debugSummary(): String =
    "reflex=$reflex bitDepth=$bitDepth gsync=$cloudGsync chroma=$chromaFormat l4s=$enabledL4S hdr=$trueHdr"

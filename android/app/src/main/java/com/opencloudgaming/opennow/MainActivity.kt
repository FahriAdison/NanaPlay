package com.opencloudgaming.opennow

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.util.Rational
import android.view.Display
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.PointerIcon
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.papahchan.nanaplay.keymap.GamepadOutput
import com.papahchan.nanaplay.keymap.KeymapMapper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: OpenNowViewModel by viewModels()
    private val queueStatusNotifier by lazy { AndroidQueueStatusNotifier(this) }
    private val streamKeepAliveNotifier by lazy { AndroidStreamKeepAliveNotifier(this) }
    private var notificationPermissionRequested = false
    private var lastHatXKeyCode: Int? = null
    private var lastHatYKeyCode: Int? = null
    private var streamSystemUiActive = false
    private var streamDisplayRefreshActive = false
    private var streamDisplayRefreshFps = 60
    private var streamSystemUiEnforcerJob: Job? = null
    private var lastStreamSystemUiInputReapplyMs = 0L
    private var consoleImmersiveActive = false
    private var latestUiState: OpenNowUiState? = null
    // 1.0.52: track orientation manually — resources.configuration.orientation can be
    // stale during rotation, causing immersive mode to flicker.
    private var lastKnownOrientation = Configuration.ORIENTATION_PORTRAIT
    private var immersiveReapplyRunnable: Runnable? = null
    private var defaultRequestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
    private var phoneStreamOrientationLocked = false
    private var streamPictureInPictureReady = false
    private var streamPictureInPictureAspectRatio = Rational(16, 9)

    override fun attachBaseContext(newBase: Context) {
        // Wrap with the user's chosen app language so every resource loaded by
        // this activity (layouts, stringResource, dialogs) uses it.
        // Uses applyAppLocaleSafe: SettingsStore is not safe during attachBaseContext.
        super.attachBaseContext(AppLocale.applyAppLocaleSafe(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // 1.0.52: initialize tracked orientation
        lastKnownOrientation = resources.configuration.orientation
        defaultRequestedOrientation = requestedOrientation
        volumeControlStream = AudioManager.STREAM_MUSIC
        setContent {
            OpenNowApp(viewModel)
        }
        lifecycleScope.launch {
            viewModel.state.collect { state ->
                latestUiState = state
                requestQueueNotificationPermissionIfNeeded(state)
                queueStatusNotifier.update(state)
                streamKeepAliveNotifier.update(state)
                val streamActive = state.page == AppPage.Stream && state.streamStatus != "idle"
                applyPhoneStreamOrientationLock(
                    shouldLockPhoneStreamLandscape(state, resources.configuration.smallestScreenWidthDp),
                )
                updateStreamPictureInPicture(
                    ready = state.page == AppPage.Stream &&
                        state.streamStatus == "streaming" &&
                        state.streamSession?.isReadyForStream() == true,
                    settings = state.activeStreamSettings ?: state.settings.stream,
                )
                applyStreamSystemUi(streamActive)
                // The stream screen owns the system bars while active: it hides them
                // itself and runs a periodic enforcer. Never let console-immersive
                // explicitly SHOW them here, otherwise after minimize -> View restores
                // the queue overlay the status bar can get stuck visible.
                if (!streamActive) {
                    applyConsoleImmersiveUi(shouldApplyConsoleImmersiveUi(state))
                }
                applyStreamDisplayRefreshRate(streamActive, state.activeStreamSettings?.fps ?: state.settings.stream.fps)
            }
        }
        viewModel.handleExternalLaunchIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleExternalLaunchIntent(intent)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // 1.0.52: track orientation definitively from newConfig
        lastKnownOrientation = newConfig.orientation
        // Cancel any pending re-apply from a previous rotation — posting a new
        // one without cancelling leaks the old callback and can re-hide bars
        // after the user has moved on.
        immersiveReapplyRunnable?.also { window.decorView.removeCallbacks(it) }
        immersiveReapplyRunnable = null
        // Rotation doesn't re-emit view-model state, so re-evaluate console immersive here.
        // 1.0.50: use newConfig.orientation directly — resources.configuration can be stale
        // at this point, causing immersive mode to not apply on rotation.
        latestUiState?.let { state ->
            val streamActive = state.page == AppPage.Stream && state.streamStatus != "idle"
            if (streamActive) {
                // Rotation can reveal the bars; the stream owns them, so re-hide instead
                // of letting console-immersive explicitly show them.
                applyStreamSystemUi(true, force = true)
            } else {
                val isLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
                val shouldHide = isLandscape && when (state.page) {
                    AppPage.Home, AppPage.Library, AppPage.Music ->
                        state.settings.consoleModeEnabled || state.searchOverlayActive
                    AppPage.Settings -> true
                    else -> false
                }
                applyConsoleImmersiveUi(shouldHide, force = true)
                // 1.0.51: delayed re-apply to handle race with state emissions
                // that might show the bars after rotation completes.
                if (shouldHide) {
                    val runnable = Runnable {
                        latestUiState?.let { s ->
                            val stillShouldHide = when (s.page) {
                                AppPage.Home, AppPage.Library, AppPage.Music ->
                                    s.settings.consoleModeEnabled || s.searchOverlayActive
                                AppPage.Settings -> true
                                else -> false
                            }
                            // F-20: also verify we're still in landscape — if the user
                            // rotated back to portrait within the 500ms delay,
                            // this callback must not hide the system bars.
                            if (stillShouldHide && resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
                                applyConsoleImmersiveUi(true, force = true)
                            }
                        }
                        immersiveReapplyRunnable = null
                    }
                    immersiveReapplyRunnable = runnable
                    window.decorView.postDelayed(runnable, 500)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.setAndroidPictureInPictureActive(isInPictureInPictureMode)
        if (streamSystemUiActive) {
            applyStreamSystemUi(true, force = true)
            applyStreamDisplayRefreshRate(streamDisplayRefreshActive, streamDisplayRefreshFps, force = true)
        }
        if (consoleImmersiveActive) {
            applyConsoleImmersiveUi(true, force = true)
        }
        if (phoneStreamOrientationLocked) {
            applyPhoneStreamOrientationLock(true, force = true)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (streamSystemUiActive && event.action == KeyEvent.ACTION_DOWN && event.shouldReapplyStreamSystemUi()) {
            enforceStreamSystemUiFromInput()
        }
        if (streamSystemUiActive && event.isAndroidVolumeKey()) {
            return super.dispatchKeyEvent(event)
        }
        // 1.0.60: keyboard-to-gamepad mapping intercepts hardware keyboard before the stream.
        // Mapper lives in the :keymap Gradle module (separate DFA pass).
        if (KeymapMapper.active && event.isHardwareKeyboardEvent()) {
            // F-25: swallow OS auto-repeat floods; the mapper tracks held keys itself
            // and ignores repeats, so forwarding them would only waste data-channel bandwidth.
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount > 0) return true
            // K-03: toggle pointer capture + OS cursor tree while Alt is held so the
            // Android cursor is visible for menu taps, then restore capture on release.
            if (Build.VERSION.SDK_INT >= 26 &&
                (event.keyCode == KeyEvent.KEYCODE_ALT_LEFT || event.keyCode == KeyEvent.KEYCODE_ALT_RIGHT)
            ) {
                window?.decorView?.let { decor ->
                    if (event.action == KeyEvent.ACTION_DOWN) {
                        decor.releasePointerCapture()
                        decor.showAndroidPointerTree()
                    } else if (event.action == KeyEvent.ACTION_UP) {
                        decor.hideAndroidPointerTree()
                        decor.requestPointerCapture()
                        NativeStreamInputRouter.releaseAllNativeTouches()
                    }
                }
            }
            val client = NativeStreamInputRouter.getClient()
            if (client != null) {
                val output = client.asGamepadOutput()
                val action = when (event.action) {
                    KeyEvent.ACTION_DOWN -> KeymapMapper.ACTION_DOWN
                    KeyEvent.ACTION_UP -> KeymapMapper.ACTION_UP
                    else -> -1
                }
                if (action >= 0 && KeymapMapper.onKeyEvent(output, event.keyCode, action)) {
                    return true
                }
            }
        }
        if (NativeStreamInputRouter.dispatchKey(event)) {
            return true
        }
        val normalizedStreamUiKeyCode = NativeStreamInputRouter.normalizedStreamUiKeyCode(event)
        if (normalizedStreamUiKeyCode != null && normalizedStreamUiKeyCode != event.keyCode) {
            return dispatchSyntheticStreamUiKey(normalizedStreamUiKeyCode, event)
        }
        if (NativeStreamInputRouter.isControllerAppBackKey(event)) {
            if (event.action == KeyEvent.ACTION_UP) {
                viewModel.handleControllerBackNavigation()
            }
            return true
        }
        val normalizedAppUiKeyCode = NativeStreamInputRouter.normalizedAppUiKeyCode(event)
        if (normalizedAppUiKeyCode != null && normalizedAppUiKeyCode != event.keyCode) {
            return dispatchSyntheticStreamUiKey(normalizedAppUiKeyCode, event)
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        enterStreamPictureInPictureIfReady()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        viewModel.setAndroidPictureInPictureActive(isInPictureInPictureMode)
        NativeStreamInputRouter.releaseTouchMouseForLifecycle()
        NativeStreamInputRouter.releaseAllNativeTouches()
    }

    override fun onStop() {
        super.onStop()
        // Backgrounding mid-tap gives us no UP or CANCEL, so without this the host keeps the mouse
        // button held down. PiP does not stop the activity, hence the separate call above.
        NativeStreamInputRouter.releaseTouchMouseForLifecycle()
        NativeStreamInputRouter.releaseAllNativeTouches()
        // F-25: also zero virtual gamepad state so a key/button held during
        // backgrounding can't stick forever (no UP event will ever arrive).
        NativeStreamInputRouter.getClient()?.resetVirtualGamepadState()
    }

    private fun KeyEvent.isAndroidVolumeKey(): Boolean =
        keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
            keyCode == KeyEvent.KEYCODE_VOLUME_MUTE

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (streamSystemUiActive && (event.isMouseLikePointerEvent() || event.isControllerMotionEvent())) {
            enforceStreamSystemUiFromInput()
        }
        // 1.0.60: keyboard-to-gamepad mapping intercepts physical mouse before the stream.
        // F-23: mouse routing moved to NativeStreamClient.dispatchMouseLikePointer
        // (the single funnel for pointer capture + touch + generic motion); the
        // old block here missed those paths and never ran onMouseDecay.
        return NativeStreamInputRouter.dispatchMotion(event) ||
            dispatchGamepadHatNavigation(event) ||
            super.dispatchGenericMotionEvent(event)
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        try {
            val decorView = window?.decorView
            if (decorView != null && NativeStreamInputRouter.dispatchExternalMouseTouch(event, decorView.width, decorView.height)) return true
            if (decorView != null && NativeStreamInputRouter.shouldForwardTouchBeforeViews(event, decorView.width, decorView.height)) {
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    NativeInputDiagnostics.retainTouchRoute("activity.forward-before-views") {
                        "activity touch forwardBeforeViews size=${decorView.width}x${decorView.height}"
                    }
                }
                val forwarded = NativeStreamInputRouter.dispatchTouch(event, decorView.width, decorView.height)
                if (NativeStreamInputRouter.shouldCaptureTouchBeforeViews(event, decorView.width, decorView.height) && forwarded) {
                    return true
                }
            }
            val handled = super.dispatchTouchEvent(event)
            if (handled) {
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    NativeInputDiagnostics.retainTouchRoute("activity.consumed-by-view") {
                        "activity touch consumedByView action=${event.actionMasked}"
                    }
                }
                return true
            }
            return if (decorView != null) {
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    NativeInputDiagnostics.retainTouchRoute("activity.fallback") {
                        "activity touch fallback size=${decorView.width}x${decorView.height}"
                    }
                }
                NativeStreamInputRouter.dispatchTouch(event, decorView.width, decorView.height)
            } else {
                false
            }
        } finally {
            NativeStreamInputRouter.postDispatchTouch(event)
        }
    }

    override fun onDestroy() {
        immersiveReapplyRunnable?.also { window.decorView.removeCallbacks(it) }
        immersiveReapplyRunnable = null
        if (isFinishing) {
            queueStatusNotifier.cancel()
            // Keep the foreground service alive long enough for onTaskRemoved()
            // to end the exact cloud session. Normal in-app exits already move
            // stream state to idle and cancel the service through update().
            if (!shouldKeepAndroidStreamAlive(viewModel.state.value)) {
                streamKeepAliveNotifier.cancel()
            }
        }
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && streamSystemUiActive) {
            applyStreamSystemUi(true, force = true)
            applyStreamDisplayRefreshRate(streamDisplayRefreshActive, streamDisplayRefreshFps, force = true)
        }
        if (hasFocus && consoleImmersiveActive) {
            applyConsoleImmersiveUi(true, force = true)
        }
    }

    fun enforceStreamSystemUiFromInput(bypassDebounce: Boolean = false) {
        if (!streamSystemUiActive) return
        val now = SystemClock.uptimeMillis()
        if (!bypassDebounce && now - lastStreamSystemUiInputReapplyMs < STREAM_SYSTEM_UI_INPUT_REAPPLY_MS) return
        lastStreamSystemUiInputReapplyMs = now
        applyStreamSystemUi(true, force = true)
    }

    private fun applyStreamSystemUi(active: Boolean, force: Boolean = false) {
        if (!force && streamSystemUiActive == active) {
            applyStreamKeepAwake(active)
            updateStreamSystemUiEnforcer(active)
            return
        }
        streamSystemUiActive = active
        applyStreamPointerIcon(active)
        applyStreamKeepAwake(active)
        updateStreamSystemUiEnforcer(active)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
        }
        applyStreamSystemBarsVisibility(active = active, hideNavigationBars = true)
    }

    private fun applyStreamSystemBarsVisibility(
        active: Boolean,
        hideNavigationBars: Boolean = true,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let { controller ->
                if (active) {
                    controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    val barTypes = if (hideNavigationBars) {
                        WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars()
                    } else {
                        WindowInsets.Type.statusBars()
                    }
                    controller.hide(barTypes)
                } else {
                    controller.show(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                }
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = if (active) {
                var flags = View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                if (hideNavigationBars) {
                    flags = flags or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                }
                flags
            } else {
                0
            }
        }
    }

    /**
     * True immersive fullscreen in landscape, like in a game (sticky immersive):
     * status and navigation bars are hidden, and re-appearing bars auto-hide
     * after a swipe thanks to transient behavior. Covers PS5-style Console Mode
     * on Home/Library, plus Settings and the search overlay in any UI mode.
     * Stream screen keeps its own stronger handling and takes precedence.
     */
    private fun shouldApplyConsoleImmersiveUi(state: OpenNowUiState): Boolean {
        // 1.0.52: use tracked orientation, not resources.configuration (can be stale)
        if (lastKnownOrientation != Configuration.ORIENTATION_LANDSCAPE) return false
        return when (state.page) {
            AppPage.Home, AppPage.Library, AppPage.Music ->
                state.settings.consoleModeEnabled || state.searchOverlayActive
            AppPage.Settings -> true
            else -> false
        }
    }

    private fun applyConsoleImmersiveUi(active: Boolean, force: Boolean = false) {
        if (!force && consoleImmersiveActive == active) return
        consoleImmersiveActive = active
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.insetsController?.let { controller ->
                if (active) {
                    controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                } else {
                    controller.show(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                }
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = if (active) {
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            } else {
                // Restore edge-to-edge layout flags without hiding the bars.
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            }
        }
    }

    private fun updateStreamPictureInPicture(ready: Boolean, settings: StreamSettings) {
        val aspectRatio = pictureInPictureAspectRatioFor(settings)
        val shouldUpdateParams = streamPictureInPictureReady != ready ||
            streamPictureInPictureAspectRatio != aspectRatio
        streamPictureInPictureReady = ready
        streamPictureInPictureAspectRatio = aspectRatio
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && shouldUpdateParams) {
            runCatching {
                setPictureInPictureParams(buildStreamPictureInPictureParams())
            }.onFailure { error ->
                Log.w(MAIN_ACTIVITY_LOG_TAG, "Unable to update stream picture-in-picture params", error)
            }
        }
    }

    private fun enterStreamPictureInPictureIfReady() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (!streamPictureInPictureReady || isInPictureInPictureMode) return
        runCatching {
            enterPictureInPictureMode(buildStreamPictureInPictureParams())
        }.onFailure { error ->
            Log.w(MAIN_ACTIVITY_LOG_TAG, "Unable to enter stream picture-in-picture", error)
        }
    }

    private fun buildStreamPictureInPictureParams(): PictureInPictureParams =
        PictureInPictureParams.Builder()
            .setAspectRatio(streamPictureInPictureAspectRatio)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setAutoEnterEnabled(streamPictureInPictureReady)
                    setSeamlessResizeEnabled(true)
                }
            }
            .build()

    private fun pictureInPictureAspectRatioFor(settings: StreamSettings): Rational {
        val (width, height) = streamResolutionPixels(settings)
        if (width <= 0 || height <= 0) return Rational(16, 9)
        val ratio = width.toFloat() / height.toFloat()
        return if (ratio in MIN_PIP_ASPECT_RATIO..MAX_PIP_ASPECT_RATIO) {
            Rational(width, height)
        } else {
            Rational(16, 9)
        }
    }

    private fun applyStreamKeepAwake(active: Boolean) {
        if (active) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun applyPhoneStreamOrientationLock(active: Boolean, force: Boolean = false) {
        if (!force && phoneStreamOrientationLocked == active) return
        phoneStreamOrientationLocked = active
        val nextOrientation = if (active) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            defaultRequestedOrientation
        }
        if (requestedOrientation != nextOrientation) {
            requestedOrientation = nextOrientation
        }
    }

    private fun updateStreamSystemUiEnforcer(active: Boolean) {
        if (!active) {
            streamSystemUiEnforcerJob?.cancel()
            streamSystemUiEnforcerJob = null
            return
        }
        if (streamSystemUiEnforcerJob?.isActive == true) return
        streamSystemUiEnforcerJob = lifecycleScope.launch {
            while (streamSystemUiActive) {
                delay(STREAM_SYSTEM_UI_ENFORCE_INTERVAL_MS)
                val insets = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    window.decorView.rootWindowInsets
                } else {
                    null
                }
                val navigationBarsVisible = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    insets?.isVisible(WindowInsets.Type.navigationBars()) == true
                } else {
                    false
                }
                val statusBarsVisible = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    insets?.isVisible(WindowInsets.Type.statusBars()) == true
                } else {
                    false
                }
                if (shouldRehideStreamStatusBars(streamSystemUiActive, statusBarsVisible)) {
                    applyStreamSystemBarsVisibility(
                        active = true,
                        hideNavigationBars = !navigationBarsVisible,
                    )
                } else if (shouldPeriodicallyEnforceStreamSystemUi(streamSystemUiActive, navigationBarsVisible)) {
                    applyStreamSystemBarsVisibility(active = true, hideNavigationBars = true)
                }
            }
        }
    }

    private fun applyStreamPointerIcon(active: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        runCatching {
            val icon = if (active) PointerIcon.getSystemIcon(this, PointerIcon.TYPE_NULL) else null
            window.decorView.applyPointerIconRecursive(icon)
        }.onFailure { error ->
            Log.w(MAIN_ACTIVITY_LOG_TAG, "Unable to apply stream pointer icon", error)
        }
    }

    private fun applyStreamDisplayRefreshRate(active: Boolean, requestedFps: Int, force: Boolean = false) {
        streamDisplayRefreshActive = active
        streamDisplayRefreshFps = requestedFps
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            DisplayRefreshDiagnostics.update(
                active = active,
                requestedFps = requestedFps,
                currentMode = null,
                selectedMode = null,
                supportedModes = emptyList(),
                preferredModeId = 0,
                preferredRefreshRate = 0f,
                applied = false,
            )
            return
        }

        val display = window.decorView.display
        val supportedModes = display?.supportedModes.orEmpty().map { it.toDisplayRefreshMode() }
        val currentMode = display?.mode?.toDisplayRefreshMode()
        val selectedMode = if (active) {
            selectStreamDisplayMode(
                supportedModes = supportedModes,
                currentMode = currentMode,
                requestedFps = requestedFps,
            )
        } else {
            null
        }
        val preferredModeId = selectedMode?.id ?: 0
        val preferredRefreshRate = selectedMode?.refreshRate ?: if (active) normalizedStreamDisplayFps(requestedFps) else 0f
        val attributes = window.attributes
        if (!force &&
            attributes.preferredDisplayModeId == preferredModeId &&
            kotlin.math.abs(attributes.preferredRefreshRate - preferredRefreshRate) < 0.01f
        ) {
            DisplayRefreshDiagnostics.update(
                active = active,
                requestedFps = requestedFps,
                currentMode = currentMode,
                selectedMode = selectedMode,
                supportedModes = supportedModes,
                preferredModeId = preferredModeId,
                preferredRefreshRate = preferredRefreshRate,
                applied = true,
            )
            return
        }
        var applied = false
        var failure: Throwable? = null
        runCatching {
            window.attributes = attributes.apply {
                preferredDisplayModeId = preferredModeId
                this.preferredRefreshRate = preferredRefreshRate
            }
            applied = true
        }.onFailure { error ->
            failure = error
            Log.w(MAIN_ACTIVITY_LOG_TAG, "Unable to apply stream display refresh preference", error)
        }
        DisplayRefreshDiagnostics.update(
            active = active,
            requestedFps = requestedFps,
            currentMode = currentMode,
            selectedMode = selectedMode,
            supportedModes = supportedModes,
            preferredModeId = preferredModeId,
            preferredRefreshRate = preferredRefreshRate,
            applied = applied,
            error = failure,
        )
    }

    private fun Display.Mode.toDisplayRefreshMode(): DisplayRefreshMode =
        DisplayRefreshMode(
            id = modeId,
            refreshRate = refreshRate,
            physicalWidth = physicalWidth,
            physicalHeight = physicalHeight,
        )

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 4210 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            queueStatusNotifier.update(viewModel.state.value)
        }
    }

    private fun requestQueueNotificationPermissionIfNeeded(state: OpenNowUiState) {
        if (notificationPermissionRequested) return
        if (!shouldShowQueueLaunchStatus(state)) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        notificationPermissionRequested = true
        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 4210)
    }

    private fun dispatchGamepadHatNavigation(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_MOVE) return false
        if ((event.source and InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK) return false

        val nextX = when {
            event.getAxisValue(MotionEvent.AXIS_HAT_X) <= -0.5f -> KeyEvent.KEYCODE_DPAD_LEFT
            event.getAxisValue(MotionEvent.AXIS_HAT_X) >= 0.5f -> KeyEvent.KEYCODE_DPAD_RIGHT
            else -> null
        }
        val nextY = when {
            event.getAxisValue(MotionEvent.AXIS_HAT_Y) <= -0.5f -> KeyEvent.KEYCODE_DPAD_UP
            event.getAxisValue(MotionEvent.AXIS_HAT_Y) >= 0.5f -> KeyEvent.KEYCODE_DPAD_DOWN
            else -> null
        }

        val handledX = updateSyntheticDpadKey(lastHatXKeyCode, nextX, event)
        val handledY = updateSyntheticDpadKey(lastHatYKeyCode, nextY, event)
        lastHatXKeyCode = nextX
        lastHatYKeyCode = nextY
        return handledX || handledY
    }

    private fun updateSyntheticDpadKey(previous: Int?, next: Int?, sourceEvent: MotionEvent): Boolean {
        var handled = false
        if (previous != null && previous != next) {
            handled = dispatchSyntheticDpadKey(previous, KeyEvent.ACTION_UP, sourceEvent) || handled
        }
        if (next != null && previous != next) {
            handled = dispatchSyntheticDpadKey(next, KeyEvent.ACTION_DOWN, sourceEvent) || handled
        }
        return handled
    }

    private fun dispatchSyntheticDpadKey(keyCode: Int, action: Int, sourceEvent: MotionEvent): Boolean {
        val event = KeyEvent(
            sourceEvent.downTime,
            sourceEvent.eventTime,
            action,
            keyCode,
            0,
            sourceEvent.metaState,
            sourceEvent.deviceId,
            0,
            0,
            InputDevice.SOURCE_DPAD,
        )
        return super.dispatchKeyEvent(event)
    }

    private fun dispatchSyntheticStreamUiKey(keyCode: Int, sourceEvent: KeyEvent): Boolean {
        val event = KeyEvent(
            sourceEvent.downTime,
            sourceEvent.eventTime,
            sourceEvent.action,
            keyCode,
            sourceEvent.repeatCount,
            sourceEvent.metaState,
            sourceEvent.deviceId,
            sourceEvent.scanCode,
            sourceEvent.flags,
            InputDevice.SOURCE_DPAD,
        )
        return super.dispatchKeyEvent(event)
    }

    private fun View.applyPointerIconRecursive(icon: PointerIcon?) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        pointerIcon = icon
        if (this is ViewGroup) {
            for (index in 0 until childCount) {
                getChildAt(index).applyPointerIconRecursive(icon)
            }
        }
    }

    private fun MotionEvent.isMouseLikePointerEvent(): Boolean {
        val controllerSource =
            AndroidControllerInput.hasControllerSource(source) ||
                AndroidControllerInput.isControllerEvent(source, deviceId)
        return (source and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE ||
            (source and InputDevice.SOURCE_MOUSE_RELATIVE) == InputDevice.SOURCE_MOUSE_RELATIVE ||
            ((source and InputDevice.SOURCE_TOUCHPAD) == InputDevice.SOURCE_TOUCHPAD && !controllerSource)
    }

    private fun MotionEvent.isControllerMotionEvent(): Boolean =
        AndroidControllerInput.isControllerEvent(source, deviceId)

    private fun KeyEvent.shouldReapplyStreamSystemUi(): Boolean =
        keyCode == KeyEvent.KEYCODE_MENU ||
            AndroidControllerInput.isControllerEvent(source, deviceId) ||
            keyCode in KeyEvent.KEYCODE_BUTTON_A..KeyEvent.KEYCODE_BUTTON_MODE

    private companion object {
        private const val MAIN_ACTIVITY_LOG_TAG = "NanaPlayMainActivity"
        private const val STREAM_SYSTEM_UI_ENFORCE_INTERVAL_MS = 500L
        private const val STREAM_SYSTEM_UI_INPUT_REAPPLY_MS = 250L
        private const val MIN_PIP_ASPECT_RATIO = 1f / 2.39f
        private const val MAX_PIP_ASPECT_RATIO = 2.39f
    }

    // 1.0.60: keyboard-to-gamepad helpers. Mapper logic lives in the :keymap module;
    // these adapters bridge Android events and the app's NativeStreamClient.
    private fun NativeStreamClient.asGamepadOutput(): GamepadOutput =
        object : GamepadOutput {
            override fun setButton(mask: Int, pressed: Boolean) {
                // Map keymap button masks back to the app's GamepadButtonMapping.
                setVirtualButton(mask, pressed)
            }
            override fun setLeftStick(x: Float, y: Float) = setVirtualLeftStick(x, y)
            override fun setRightStick(x: Float, y: Float) = setVirtualRightStick(x, y)
            override fun setTrigger(left: Boolean, pressed: Boolean) =
                setVirtualTrigger(left, pressed)
        }

    private fun KeyEvent.isHardwareKeyboardEvent(): Boolean =
        !AndroidControllerInput.isControllerEvent(source, deviceId) &&
            ((source and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD ||
                InputDevice.getDevice(deviceId)?.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC)
}

internal fun shouldPeriodicallyEnforceStreamSystemUi(
    streamActive: Boolean,
    navigationBarsVisible: Boolean,
): Boolean = streamActive && !navigationBarsVisible

internal fun shouldRehideStreamStatusBars(
    streamActive: Boolean,
    statusBarsVisible: Boolean,
): Boolean = streamActive && statusBarsVisible

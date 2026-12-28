package com.opencloudgaming.opennow
import com.papahchan.nanaplay.R
import com.papahchan.nanaplay.BuildConfig

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.Intent
import android.hardware.input.InputManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.annotation.StringRes
import android.speech.RecognizerIntent
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.PointerIcon
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.SignalCellular0Bar
import androidx.compose.material.icons.rounded.SignalCellular4Bar
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SignalCellularAlt1Bar
import androidx.compose.material.icons.rounded.SignalCellularAlt2Bar
import androidx.compose.material.icons.rounded.SignalWifi0Bar
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Wifi1Bar
import androidx.compose.material.icons.rounded.Wifi2Bar
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.zIndex
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.math.floor
import com.opencloudgaming.opennow.ui.controls.ControlActionRow
import com.opencloudgaming.opennow.ui.controls.ControlNavigationRow
import com.opencloudgaming.opennow.ui.controls.ControlRowStyle
import com.opencloudgaming.opennow.ui.controls.ControlSection
import com.opencloudgaming.opennow.ui.controls.ControlSectionStyle
import com.opencloudgaming.opennow.ui.controls.ControlSliderRow
import com.opencloudgaming.opennow.ui.controls.ControlSwitchRow
import com.opencloudgaming.opennow.ui.controls.LocalControlRowStyle
import com.opencloudgaming.opennow.ui.controls.LocalControlSectionStyle
import com.opencloudgaming.opennow.ui.theme.LocalReduceMotion
import com.opencloudgaming.opennow.ui.theme.OpenNowMotion
import com.opencloudgaming.opennow.ui.theme.OpenNowPalette
import com.opencloudgaming.opennow.ui.theme.OpenNowRadius
import com.opencloudgaming.opennow.ui.theme.OpenNowShapes
import com.opencloudgaming.opennow.ui.theme.OpenNowSpacing
import com.opencloudgaming.opennow.ui.theme.OpenNowTypography
import com.opencloudgaming.opennow.ui.theme.numeric
import com.opencloudgaming.opennow.ui.theme.tint
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// Aliases onto the shared token layer. The names stay so existing call sites keep working; the
// values now live in exactly one place instead of being duplicated across two files.
private val Green = OpenNowPalette.AccentDefault
private val Background = OpenNowPalette.Background
private val Panel = OpenNowPalette.Panel
private val PanelAlt = OpenNowPalette.PanelAlt
private val TextPrimary = OpenNowPalette.TextPrimary
private val TextMuted = OpenNowPalette.TextMuted
private val ChromeScrim = OpenNowPalette.ChromeScrim
private val TopBarCompactControlHeight = 30.dp
private const val DEVICE_LOGIN_SIDE_BY_SIDE_MIN_WIDTH_DP = 520
private const val COMPACT_STREAM_DEVICE_STATUS_REFRESH_MS = 5_000L
private const val QUEUE_POSITION_VISUAL_SETTLE_MS = 1100L
private const val ACTIVE_STREAM_MODE_NOTICE_DURATION_MS = 3_000L
private val UiAccent.color: Color
    get() = when (this) {
        UiAccent.OpenNow -> OpenNowPalette.AccentDefault
        UiAccent.Pixel -> OpenNowPalette.AccentPixel
        UiAccent.HotPink -> OpenNowPalette.AccentHotPink
        UiAccent.Lime -> OpenNowPalette.AccentLime
        UiAccent.Coral -> OpenNowPalette.AccentCoral
        UiAccent.Violet -> OpenNowPalette.AccentViolet
    }

@Composable
internal fun uiAccentLabel(accent: UiAccent): String = when (accent) {
    UiAccent.OpenNow -> stringResource(R.string.accent_opennow)
    UiAccent.Pixel -> stringResource(R.string.accent_pixel)
    UiAccent.HotPink -> stringResource(R.string.accent_hot_pink)
    UiAccent.Lime -> stringResource(R.string.accent_lime)
    UiAccent.Coral -> stringResource(R.string.accent_coral)
    UiAccent.Violet -> stringResource(R.string.accent_violet)
}

@Composable
fun OpenNowTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val accent = settings.uiAccent.color
    val fallbackScheme = darkColorScheme(
        primary = accent,
        onPrimary = OpenNowPalette.OnAccent,
        background = Background,
        surface = Panel,
        surfaceVariant = PanelAlt,
        onBackground = TextPrimary,
        onSurface = TextPrimary,
        onSurfaceVariant = TextMuted,
        errorContainer = OpenNowPalette.ErrorContainer,
        onErrorContainer = OpenNowPalette.OnErrorContainer,
    )
    val colorScheme = if (settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context).copy(
            primary = accent,
            onPrimary = OpenNowPalette.OnAccent,
            secondary = accent,
            tertiary = Green,
            errorContainer = OpenNowPalette.ErrorContainer,
            onErrorContainer = OpenNowPalette.OnErrorContainer,
        )
    } else {
        fallbackScheme
    }
    // Honour both the system-wide animation switch and the in-app toggle. Infinite transitions
    // (shimmer, focus pulse, carousel auto-advance) read this and stop entirely.
    val reduceMotion = remember(settings.controllerBackgroundAnimations, context) {
        val systemScale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
        systemScale == 0f || !settings.controllerBackgroundAnimations
    }
    CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = OpenNowTypography,
            shapes = OpenNowShapes,
            content = content,
        )
    }
}

@Composable
fun OpenNowApp(viewModel: OpenNowViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val physicalControllerConnected = rememberPhysicalControllerConnected(enabled = !state.androidTvProfile)
    val controllerFocusEnabled = shouldShowControllerFocus(
        focused = true,
        tvProfile = state.androidTvProfile,
        physicalControllerConnected = physicalControllerConnected,
    )
    val launchAudioController = remember(context) { AndroidNerdAudioController(context.applicationContext) }
    val playIntroOnAppLaunch = remember { state.settings.streamIntroMusic }
    val introStartsMutedOnLaunch = remember {
        state.settings.streamIntroMusic && state.settings.streamIntroStartMode == IntroMusicStartMode.Muted
    }
    val musicControlsEnabled = state.settings.streamIntroMusic || state.settings.queueReadyMusic
    val streamActive = state.page == AppPage.Stream || state.streamStatus != "idle"
    var launchIntroStarted by remember { mutableStateOf(false) }
    var launchMusicMuted by remember { mutableStateOf(introStartsMutedOnLaunch) }
    var launchMusicPlaying by remember { mutableStateOf(false) }
    var previousStreamStatus by remember { mutableStateOf(state.streamStatus) }
    var queuedForStartCue by remember { mutableStateOf(false) }
    var lastStartCueSessionId by remember { mutableStateOf<String?>(null) }
    var hiddenUpdatePromptKey by remember { mutableStateOf<String?>(null) }
    var completedSessionBugReportOpen by rememberSaveable { mutableStateOf(false) }
    val updatePromptKey = state.androidUpdate.visibleNoticeKey(state.dismissedAndroidUpdateNoticeKey)
    val showAnalyticsConsent = !state.settings.analyticsConsentAsked
    val diagnosticDialogVisible = state.diagnosticShare.awaitingConsent ||
        state.diagnosticShare.uploading ||
        state.diagnosticShare.pasteUrl != null
    val showCompletedSessionBugReport = completedSessionBugReportOpen && !showAnalyticsConsent && !diagnosticDialogVisible
    val showSessionReport = state.sessionReport != null &&
        !showAnalyticsConsent &&
        !diagnosticDialogVisible &&
        !showCompletedSessionBugReport
    val showUpdatePrompt = updatePromptKey != null &&
        updatePromptKey != hiddenUpdatePromptKey &&
        !showAnalyticsConsent &&
        !showSessionReport &&
        !showCompletedSessionBugReport &&
        !diagnosticDialogVisible &&
        state.androidUpdate.status in setOf(AndroidUpdateStatus.Available, AndroidUpdateStatus.Downloaded)

    DisposableEffect(launchAudioController) {
        onDispose {
            launchAudioController.release()
        }
    }
    LaunchedEffect(
        playIntroOnAppLaunch,
        state.settings.streamIntroMusic,
        state.settings.queueReadyMusic,
        launchMusicMuted,
        state.page,
        state.streamStatus,
        state.launchPhase,
        state.queuePosition,
        state.streamSession?.sessionId,
        state.streamSession?.queuePosition,
        state.streamSession?.seatSetupStep,
    ) {
        val sessionId = state.streamSession?.sessionId
        val queueReadyForStream =
            previousStreamStatus == "queue" &&
                state.streamStatus == "connecting" &&
                sessionId != null &&
                sessionId != lastStartCueSessionId
        previousStreamStatus = state.streamStatus
        if (state.streamStatus == "queue") {
            queuedForStartCue = queuedForStartCue ||
                queueDisplayPosition(state) != null ||
                state.launchPhase.equals("Queue", ignoreCase = true)
        }

        if (!musicControlsEnabled) {
            launchIntroStarted = false
            launchMusicMuted = false
            launchAudioController.stopAll { launchMusicPlaying = it }
            if (state.streamStatus == "idle") {
                queuedForStartCue = false
            }
            return@LaunchedEffect
        }
        if (!state.settings.streamIntroMusic && launchMusicMuted) {
            launchMusicMuted = false
        }
        if (!state.settings.streamIntroMusic) {
            launchAudioController.stopIntro { launchMusicPlaying = it }
        }
        if (!state.settings.queueReadyMusic) {
            launchAudioController.stopQueueReadyReminder { launchMusicPlaying = it }
        }

        if (!state.settings.streamIntroMusic && !state.settings.queueReadyMusic) {
            launchAudioController.stopAll { launchMusicPlaying = it }
        } else if (queueReadyForStream && queuedForStartCue) {
            launchMusicMuted = false
            lastStartCueSessionId = sessionId
            queuedForStartCue = false
            launchAudioController.startQueueReadyReminder(enabled = state.settings.queueReadyMusic) { launchMusicPlaying = it }
        } else if (launchMusicMuted) {
            launchAudioController.stopIntro { launchMusicPlaying = it }
        } else if (playIntroOnAppLaunch && state.settings.streamIntroMusic && !streamActive) {
            if (!launchIntroStarted) {
                launchIntroStarted = true
                launchAudioController.startIntro(enabled = true) { launchMusicPlaying = it }
            }
        } else {
            launchAudioController.stopIntro { launchMusicPlaying = it }
        }
        if (state.streamStatus == "idle") {
            queuedForStartCue = false
        }
    }
    val musicControl = TopBarMusicControl(
        visible = musicControlsEnabled,
        playing = launchMusicPlaying,
        muted = launchMusicMuted,
        onToggle = {
            when {
                launchMusicMuted -> {
                    launchMusicMuted = false
                    if (state.settings.streamIntroMusic && !streamActive) {
                        launchIntroStarted = true
                        launchAudioController.startIntro(enabled = true) { launchMusicPlaying = it }
                    }
                }
                launchMusicPlaying -> {
                    launchMusicMuted = true
                    launchAudioController.stopAll { launchMusicPlaying = it }
                }
                state.settings.streamIntroMusic && !streamActive -> {
                    launchIntroStarted = true
                    launchAudioController.startIntro(enabled = true) { launchMusicPlaying = it }
                }
                else -> {
                    launchMusicMuted = true
                    launchAudioController.stopAll { launchMusicPlaying = it }
                }
            }
        },
    )

    OpenNowTheme(state.settings) {
        val primaryColor = MaterialTheme.colorScheme.primary
        CompositionLocalProvider(
            LocalTvLoadingProfile provides state.androidTvProfile,
            LocalControllerFocusEnabled provides controllerFocusEnabled,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .drawWithCache {
                        val brush = Brush.radialGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.15f),
                                Color.Transparent
                            ),
                            center = Offset(size.width, 0f),
                            radius = size.width.coerceAtLeast(size.height) * 0.8f
                        )
                        onDrawBehind {
                            drawRect(brush)
                        }
                    }
            ) {
                Surface(Modifier.fillMaxSize(), color = Color.Transparent) {
                    when {
                        state.authSession != null -> MainShell(state, viewModel, musicControl)
                        else -> LoginScreen(state, viewModel)
                    }
                }
                state.sessionReport?.takeIf { showSessionReport }?.let { report ->
                    SessionReportDialog(
                        report = report,
                        onDismiss = viewModel::dismissSessionReport,
                        onReportBug = {
                            viewModel.resetBugReportSubmission()
                            completedSessionBugReportOpen = true
                        },
                    )
                }
                if (showCompletedSessionBugReport) {
                    CompletedSessionBugReportDialog(
                        submission = state.bugReportSubmission,
                        onSubmit = viewModel::submitBugReport,
                        onReset = viewModel::resetBugReportSubmission,
                        preflightProvider = {
                            buildBugReportPreflightDeck(
                                BugReportPreflightEvidence(
                                    requestedSettings = state.activeStreamSettings ?: state.settings.stream,
                                    runtimeDiagnostics = AndroidRuntimeDiagnostics.snapshot(context),
                                    sessionReport = state.sessionReport,
                                    codecReport = state.codecReport,
                                    androidTvProfile = state.androidTvProfile,
                                    inputDiagnostics = NativeInputDiagnostics.snapshot(),
                                ),
                            )
                        },
                        onDismiss = {
                            if (!state.bugReportSubmission.uploading) {
                                completedSessionBugReportOpen = false
                                viewModel.dismissSessionReport()
                                viewModel.resetBugReportSubmission()
                            }
                        },
                    )
                }
                updatePromptKey?.takeIf { showUpdatePrompt }?.let { promptKey ->
                    AndroidUpdatePromptDialog(
                        update = state.androidUpdate,
                        onPrimary = {
                            hiddenUpdatePromptKey = promptKey
                            when (state.androidUpdate.status) {
                                AndroidUpdateStatus.Available -> viewModel.performAndroidUpdatePrimaryAction()
                                AndroidUpdateStatus.Downloaded -> viewModel.installAndroidUpdate()
                                else -> Unit
                            }
                        },
                        onDetails = {
                            hiddenUpdatePromptKey = promptKey
                            viewModel.openAndroidUpdateSettings()
                        },
                        onDismiss = viewModel::dismissAndroidUpdateNotice,
                    )
                }
                // 1.0.34: GitHub announcements — show the first unread one.
                // Dismissing removes it from the queue; the next shows after.
                state.pendingAnnouncements.firstOrNull()?.let { announcement ->
                    AnnouncementDialog(
                        announcement = announcement,
                        onDismiss = { viewModel.dismissAnnouncement(announcement.id) },
                    )
                }
                if (showAnalyticsConsent) {
                    AnalyticsConsentDialog(
                        onAllow = {
                            viewModel.updateSettings(
                                state.settings.copy(
                                    analyticsConsentAsked = true,
                                    analyticsOptOut = false,
                                ),
                            )
                        },
                        onDecline = {
                            viewModel.updateSettings(
                                state.settings.copy(
                                    analyticsConsentAsked = true,
                                    analyticsOptOut = true,
                                ),
                            )
                        },
                    )
                }
                DiagnosticShareDialog(
                    state = state,
                    onUpload = viewModel::uploadDiagnosticShare,
                    onDismiss = viewModel::dismissDiagnosticShare,
                )
            }
        }
    }
}

@Composable
private fun SessionReportDialog(
    report: SessionReport,
    onDismiss: () -> Unit,
    onReportBug: () -> Unit,
) {
    // Four tones for a 0-100 score was more colour than information, and AccentLime vs
    // AccentDefault is indistinguishable at the 0.12 alpha this fills with.
    val scoreColor = when (report.rating) {
        SessionReportRating.Excellent, SessionReportRating.Good -> OpenNowPalette.StatusGood
        SessionReportRating.Fair -> OpenNowPalette.StatusFair
        SessionReportRating.Poor -> OpenNowPalette.StatusPoor
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dlg_session_report)) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    color = scoreColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(OpenNowRadius.lg + 2.dp),
                    border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.38f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(OpenNowSpacing.lg),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(report.gameTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                stringResource(
                                    R.string.session_report_subtitle,
                                    formatSessionTimerDuration(report.durationSeconds),
                                    report.sampleCount,
                                ),
                                color = TextMuted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                stringResource(R.string.session_report_score, report.score),
                                color = scoreColor,
                                style = MaterialTheme.typography.headlineMedium.numeric(),
                            )
                            Text(report.rating.label, color = scoreColor, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                if (report.limitedData) {
                    Text(
                        stringResource(R.string.dlg_session_short_notice),
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text(stringResource(R.string.session_report_connection), style = MaterialTheme.typography.titleSmall)
                SessionReportMetricGrid(
                    listOf(
                        SessionReportMetricData(
                            label = stringResource(R.string.session_report_metric_latency),
                            value = report.averagePingMs?.let { stringResource(R.string.session_report_ms_avg, it) },
                            detail = report.peakPingMs?.let { stringResource(R.string.session_report_ms_peak, it) },
                            quality = report.averagePingMs?.let(StreamQuality::latency),
                        ),
                        SessionReportMetricData(
                            label = stringResource(R.string.session_report_metric_speed),
                            value = formatRuntimeBitrate(report.averageBitrateKbps),
                            detail = report.peakBitrateKbps?.let {
                                stringResource(R.string.session_report_peak, formatRuntimeBitrate(it))
                            },
                        ),
                        SessionReportMetricData(
                            label = stringResource(R.string.session_report_metric_loss),
                            value = report.packetLossPct?.let { "%.2f%%".format(Locale.US, it) },
                            detail = report.packetLossPct?.let {
                                stringResource(
                                    if (it <= 0.5) R.string.session_report_loss_stable
                                    else R.string.session_report_loss_affects,
                                )
                            },
                            quality = report.packetLossPct?.let(StreamQuality::packetLoss),
                        ),
                        SessionReportMetricData(
                            label = stringResource(R.string.session_report_metric_jitter),
                            value = report.averageJitterMs?.let { "%.1f ms".format(Locale.US, it) },
                            detail = stringResource(R.string.session_report_jitter_detail),
                            quality = report.averageJitterMs?.let(StreamQuality::jitter),
                        ),
                        SessionReportMetricData(
                            label = stringResource(R.string.session_report_metric_fps),
                            value = report.averageFps?.let { "%.1f / %d".format(Locale.US, it, report.targetFps) },
                            detail = stringResource(R.string.session_report_fps_detail),
                            quality = report.averageFps?.let { StreamQuality.frameRate(it, report.targetFps) },
                        ),
                        SessionReportMetricData(
                            label = stringResource(R.string.session_report_metric_decode),
                            value = report.averageDecodeMs?.let { "%.1f ms".format(Locale.US, it) },
                            detail = stringResource(R.string.session_report_decode_detail),
                            quality = report.averageDecodeMs?.let { StreamQuality.decode(it, report.targetFps) },
                        ),
                    ),
                )
                val networkLabel = when (report.networkKind) {
                    AndroidNetworkKind.Wifi -> report.wifiBand.label
                    else -> report.networkKind.label
                }
                Text(
                    buildString {
                        append("Network: $networkLabel")
                        report.estimatedLinkDownstreamKbps?.let {
                            append(" • Android link estimate ${formatRuntimeBitrate(it)}")
                        }
                    },
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(stringResource(R.string.dlg_delivered_profile), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    buildString {
                        append(formatRuntimeResolution(report.deliveredResolution ?: report.requestedResolution))
                        append(" • ")
                        append(report.deliveredCodec ?: report.requestedCodec.name)
                        if (
                            normalizeSessionReportResolution(report.deliveredResolution) !=
                            normalizeSessionReportResolution(report.requestedResolution) ||
                            report.deliveredCodec?.contains(report.requestedCodec.name, ignoreCase = true) == false
                        ) {
                            append(" (requested ${formatRuntimeResolution(report.requestedResolution)} • ${report.requestedCodec.name})")
                        }
                    },
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (report.downgrades.isNotEmpty()) {
                    Text(stringResource(R.string.dlg_why_profile_changed), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    report.downgrades.forEach { finding -> SessionReportFindingRow(finding) }
                }
                Text(stringResource(R.string.dlg_what_to_do_next), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                report.recommendations.forEach { finding -> SessionReportFindingRow(finding) }
                TextButton(
                    onClick = onReportBug,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                ) {
                    Text(stringResource(R.string.dlg_experienced_bug), color = TextMuted)
                    Text(
                        stringResource(R.string.dlg_report_it),
                        color = MaterialTheme.colorScheme.primary,
                        textDecoration = TextDecoration.Underline,
                    )
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text(stringResource(R.string.action_done)) } },
    )
}

@Composable
private fun CompletedSessionBugReportDialog(
    submission: BugReportSubmissionState,
    onSubmit: (String, String) -> Unit,
    onReset: () -> Unit,
    preflightProvider: () -> BugReportPreflightDeck,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = {
            if (!submission.uploading) onDismiss()
        },
        title = { Text(stringResource(R.string.bug_report_dialog_title)) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                StreamBugReporter(
                    submission = submission,
                    onSubmit = onSubmit,
                    onReset = onReset,
                    onButtonTone = {},
                    preflightProvider = preflightProvider,
                    initiallyExpanded = true,
                    onExpandedClose = onDismiss,
                )
            }
        },
        // The reporter owns Submit, so confirmButton stays empty — but without an explicit Close
        // there was no way out at all while uploading, since onDismissRequest is blocked then too.
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submission.uploading) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

private data class SessionReportMetricData(
    val label: String,
    /** Null when the metric was never measured. */
    val value: String?,
    val detail: String?,
    val quality: StreamQualityLevel? = null,
)

/**
 * Six cards in an even two- or three-column grid.
 *
 * They used to be a FlowRow of fixed 136dp cards, which left a ragged right edge at every width
 * and, because `value` was unbounded while `detail` was capped at one line, let cards in the same
 * row end up different heights.
 */
@Composable
private fun SessionReportMetricGrid(metrics: List<SessionReportMetricData>) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 520.dp) 3 else 2
        Column(verticalArrangement = Arrangement.spacedBy(OpenNowSpacing.sm)) {
            metrics.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(OpenNowSpacing.sm)) {
                    row.forEach { metric -> SessionReportMetric(metric, Modifier.weight(1f)) }
                    // Six items divide evenly into 2 and 3, so this is defensive only.
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun SessionReportMetric(metric: SessionReportMetricData, modifier: Modifier = Modifier) {
    val notMeasured = stringResource(R.string.session_report_not_measured)
    Surface(
        modifier = modifier,
        color = PanelAlt,
        shape = RoundedCornerShape(OpenNowRadius.md),
    ) {
        // A fixed three-line structure keeps every card the same height without an intrinsics
        // pass, which would be a second measure inside an already-scrolling dialog.
        Column(Modifier.padding(horizontal = OpenNowSpacing.md, vertical = 10.dp)) {
            Text(metric.label, color = TextMuted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            Text(
                metric.value ?: notMeasured,
                color = metric.quality?.tint() ?: TextPrimary,
                style = MaterialTheme.typography.bodyMedium.numeric(),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // Rendered even when absent so the line box is still reserved.
            Text(
                metric.detail.orEmpty(),
                color = TextMuted,
                style = MaterialTheme.typography.labelSmall.numeric(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SessionReportFindingRow(finding: SessionReportFinding) {
    val titleColor = if (finding.kind == SessionReportFindingKind.Warning) OpenNowPalette.StatusFair else Green
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(finding.title, color = titleColor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(finding.detail, color = TextMuted, style = MaterialTheme.typography.bodySmall)
    }
}

private fun normalizeSessionReportResolution(value: String?): Pair<Int, Int>? =
    value?.let(::parseResolutionPixelsOrNull)

@Composable
private fun DiagnosticShareDialog(
    state: OpenNowUiState,
    onUpload: () -> Unit,
    onDismiss: () -> Unit,
) {
    val share = state.diagnosticShare
    if (!share.awaitingConsent && !share.uploading && share.pasteUrl == null) return
    val clipboard = LocalClipboardManager.current
    LaunchedEffect(share.clipboardSummary, state.androidTvProfile) {
        if (!state.androidTvProfile) {
            share.clipboardSummary?.let { clipboard.setText(AnnotatedString(it)) }
        }
    }
    when {
        share.uploading -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.dlg_preparing_diagnostics)) },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(Modifier.size(28.dp))
                    Text(stringResource(R.string.dlg_removing_sensitive))
                }
            },
            confirmButton = {},
        )
        share.pasteUrl != null -> {
            val qrCode = remember(share.pasteUrl) { QrCode.encodeText(share.pasteUrl) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(if (state.androidTvProfile) stringResource(R.string.dlg_scan_diagnostics_link) else stringResource(R.string.dlg_diagnostics_copied)) },
                text = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state.androidTvProfile) {
                            if (qrCode != null) {
                                QrCodeView(qrCode, Modifier.size(240.dp))
                                Text(stringResource(R.string.dlg_scan_qr_paste))
                            } else {
                                Text(stringResource(R.string.dlg_qr_create_failed))
                            }
                        } else {
                            Text(stringResource(R.string.dlg_diagnostics_copied_body))
                            Text(
                                share.pasteUrl,
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                },
                confirmButton = { Button(onClick = onDismiss) { Text(stringResource(R.string.action_done)) } },
            )
        }
        else -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.dlg_create_diagnostics_paste)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.dlg_diagnostics_sanitize_info))
                    Text(stringResource(R.string.dlg_diagnostics_unlisted_info), color = TextMuted)
                    share.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = { Button(onClick = onUpload) { Text(if (share.error == null) stringResource(R.string.dlg_sanitize_and_upload) else stringResource(R.string.action_retry)) } },
            dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun AnnouncementDialog(
    announcement: NanaAnnouncement,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(announcement.title) },
        text = { Text(announcement.message) },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(R.string.dlg_got_it))
            }
        },
    )
}

@Composable
private fun AnalyticsConsentDialog(
    onAllow: () -> Unit,
    onDecline: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text(stringResource(R.string.dlg_share_diagnostics)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.dlg_share_anonymous_desc),
                )
                // Name the analytics recipient when one is configured (privacy).
                val analyticsHost = BuildConfig.POSTHOG_HOST.trim()
                if (analyticsHost.isNotEmpty()) {
                    Text(
                        stringResource(R.string.dlg_share_analytics_recipient, analyticsHost),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text(
                    stringResource(R.string.dlg_sharing_off_warning),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            Button(onClick = onAllow) {
                Text(stringResource(R.string.dlg_share_analytics))
            }
        },
        dismissButton = {
            TextButton(onClick = onDecline) {
                Text(stringResource(R.string.dlg_keep_off))
            }
        },
    )
}

@Composable
private fun AndroidUpdatePromptDialog(
    update: AndroidUpdateState,
    onPrimary: () -> Unit,
    onDetails: () -> Unit,
    onDismiss: () -> Unit,
) {
    val version = update.availableVersionName?.let { stringResource(R.string.dlg_update_version, it) }
        ?: update.availableVersionCode?.let { stringResource(R.string.dlg_update_build, it) }
        ?: stringResource(R.string.dlg_update_new_build)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(14.dp),
        containerColor = OpenNowPalette.Panel,
        title = {
            Text(
                if (update.status == AndroidUpdateStatus.Downloaded) stringResource(R.string.dlg_update_ready)
                else stringResource(R.string.dlg_update_available),
                color = OpenNowPalette.TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (update.status == AndroidUpdateStatus.Downloaded) {
                        stringResource(R.string.dlg_update_downloaded_desc, version)
                    } else if (update.installSource.isGooglePlay) {
                        stringResource(R.string.dlg_update_play_desc, update.currentVersionCode, version.lowercase())
                    } else {
                        stringResource(R.string.dlg_update_available_desc, version)
                    },
                    color = OpenNowPalette.TextMuted,
                )
                update.releaseNotes?.trim()?.takeIf { it.isNotBlank() }?.let { notes ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        FormattedReleaseNotes(
                            notes = notes,
                            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            accentColor = OpenNowPalette.AccentDefault,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onPrimary) {
                Text(
                    when {
                        update.status == AndroidUpdateStatus.Downloaded -> stringResource(R.string.update_button_install)
                        update.installSource.isGooglePlay -> stringResource(R.string.update_button_update)
                        else -> stringResource(R.string.update_button_download)
                    },
                )
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDetails) {
                    Text(stringResource(R.string.action_details))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        },
    )
}

@Composable
private fun LoadingScreen(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            OpenNowMark(72.dp)
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Text(text, color = TextMuted)
        }
    }
}

@Composable
private fun LoginScreen(state: OpenNowUiState, viewModel: OpenNowViewModel) {
    val signInFocusRequester = remember { FocusRequester() }
    val context = LocalContext.current
    var tokenDialogVisible by remember { mutableStateOf(false) }
    var tokenInput by remember { mutableStateOf("") }
    var pendingLogText by remember { mutableStateOf("") }
    val logExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                output.write(pendingLogText.toByteArray(Charsets.UTF_8))
            } ?: error("Could not open log file")
        }.onSuccess {
            Toast.makeText(context, context.getString(R.string.toast_logs_exported), Toast.LENGTH_SHORT).show()
        }.onFailure { error ->
            Toast.makeText(context, error.message ?: context.getString(R.string.toast_logs_export_failed), Toast.LENGTH_LONG).show()
        }
    }
    val tvLogin = state.androidTvProfile
    val deviceCodeLoginAvailable = state.selectedProvider.supportsDeviceCodeLogin
    val preferDeviceCodeLogin = tvLogin && deviceCodeLoginAvailable
    val deviceLoginPrompt = state.deviceLoginPrompt.takeIf { deviceCodeLoginAvailable }
    val normalLoginBusy = state.launchPhase.isNotBlank() && deviceLoginPrompt == null
    LaunchedEffect(preferDeviceCodeLogin, deviceLoginPrompt == null) {
        if (preferDeviceCodeLogin && deviceLoginPrompt == null) {
            runCatching { signInFocusRequester.requestFocus() }
        }
    }
    if (preferDeviceCodeLogin && deviceLoginPrompt != null) {
        TvDeviceLoginScreen(
            prompt = deviceLoginPrompt,
            phase = state.launchPhase,
            onCancel = viewModel::cancelLogin,
        )
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compactForPhonePairing = tvLogin && state.localTvConnector.hosting
        val dedicatedPhonePairing = shouldUseDedicatedTvPairingLayout(
            tvProfile = tvLogin,
            hosting = state.localTvConnector.hosting,
            availableWidthDp = maxWidth.value,
            availableHeightDp = maxHeight.value,
        )
        if (dedicatedPhonePairing) {
            TvPhoneSignInConnector(
                state = state,
                viewModel = viewModel,
                dedicated = true,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(if (compactForPhonePairing) 12.dp else 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                OpenNowMark(
                    size = if (compactForPhonePairing) 56.dp else 88.dp,
                    modifier = Modifier.clickable(onClick = viewModel::recordLoginIconTap),
                )
                Spacer(Modifier.height(if (compactForPhonePairing) 8.dp else 20.dp))
                Text(
                    "NanaPlay",
                    color = TextPrimary,
                    style = if (compactForPhonePairing) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    stringResource(R.string.dlg_about_native_client),
                    color = TextMuted,
                    style = if (compactForPhonePairing) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                )
                Text(
                    stringResource(R.string.dlg_about_recode_by),
                    color = TextMuted,
                    style = if (compactForPhonePairing) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(if (compactForPhonePairing) 12.dp else 28.dp))
                ProviderPicker(state.providers, state.selectedProvider, viewModel::selectProvider)
                Spacer(Modifier.height(if (compactForPhonePairing) 8.dp else 16.dp))
                deviceLoginPrompt?.let { prompt ->
                    DeviceLoginPanel(prompt = prompt, phase = state.launchPhase, onCancel = viewModel::cancelLogin)
                } ?: Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.login() },
                        enabled = !normalLoginBusy,
                        modifier = Modifier.focusRequester(signInFocusRequester),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                            disabledContentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        if (normalLoginBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(
                            when {
                                state.launchPhase.isNotBlank() -> state.launchPhase
                                preferDeviceCodeLogin -> stringResource(R.string.login_tv_start, state.selectedProvider.displayName)
                                else -> stringResource(R.string.login_with_provider, state.selectedProvider.displayName)
                            },
                        )
                    }
                    if (!tvLogin && deviceCodeLoginAvailable) {
                        TextButton(onClick = { viewModel.loginWithCode() }, enabled = !normalLoginBusy) {
                            Text(stringResource(R.string.dlg_use_code_signin))
                        }
                    }
                    if (tvLogin) {
                        TvPhoneSignInConnector(state = state, viewModel = viewModel)
                    }
                }
                if (state.error != null) {
                    Spacer(Modifier.height(14.dp))
                    Text(state.error.orEmpty(), color = Color(0xffff9f9f))
                }
            }
        }
    }

    if (state.loginToolsVisible) {
        AlertDialog(
            onDismissRequest = viewModel::dismissLoginTools,
            title = { Text(stringResource(R.string.dlg_signin_tools)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.dlg_signin_tools_desc))
                    Button(
                        onClick = {
                            viewModel.dismissLoginTools()
                            tokenDialogVisible = true
                        },
                        enabled = !normalLoginBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.dlg_sign_in_with_token))
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.dismissLoginTools()
                            if (tvLogin) {
                                viewModel.requestDiagnosticShare()
                            } else {
                                pendingLogText = viewModel.sanitizedDebugLogText()
                                logExportLauncher.launch(viewModel.debugLogFileName())
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (tvLogin) stringResource(R.string.dlg_export_logs_qr) else stringResource(R.string.dlg_export_logs))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = viewModel::dismissLoginTools) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (tokenDialogVisible) {
        val submitToken = {
            val submittedToken = tokenInput
            tokenInput = ""
            tokenDialogVisible = false
            viewModel.loginWithToken(submittedToken)
        }
        AlertDialog(
            onDismissRequest = {
                tokenInput = ""
                tokenDialogVisible = false
            },
            title = { Text(stringResource(R.string.dlg_sign_in_with_token)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.dlg_token_signin_desc))
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.dlg_access_token_label)) },
                        minLines = 3,
                        maxLines = 6,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { if (tokenInput.isNotBlank() && !normalLoginBusy) submitToken() },
                        ),
                        singleLine = false,
                    )
                    Text(
                        stringResource(R.string.dlg_token_own_account_warning),
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = submitToken,
                    enabled = tokenInput.isNotBlank() && !normalLoginBusy,
                ) {
                    Text(stringResource(R.string.dlg_sign_in))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        tokenInput = ""
                        tokenDialogVisible = false
                    },
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

internal fun shouldUseDedicatedTvPairingLayout(
    tvProfile: Boolean,
    hosting: Boolean,
    availableWidthDp: Float,
    availableHeightDp: Float,
): Boolean = tvProfile && hosting && (availableHeightDp < 500f || availableWidthDp < 760f)

@Composable
private fun TvPhoneSignInConnector(
    state: OpenNowUiState,
    viewModel: OpenNowViewModel,
    dedicated: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val connector = state.localTvConnector
    if (!connector.hosting) {
        OutlinedButton(
            onClick = viewModel::startLocalTvConnector,
            enabled = !connector.busy,
            modifier = modifier,
        ) {
            Text(if (connector.busy) stringResource(R.string.pair_starting_phone_pairing) else stringResource(R.string.pair_sign_in_from_phone))
        }
    } else {
        val qrCode = remember(connector.pairUri) { connector.pairUri?.let(QrCode::encodeText) }
        Card(
            colors = CardDefaults.cardColors(containerColor = PanelAlt),
            shape = RoundedCornerShape(if (dedicated) 26.dp else 18.dp),
            modifier = if (dedicated) {
                modifier.padding(12.dp)
            } else {
                modifier.fillMaxWidth().padding(top = 8.dp)
            },
        ) {
            BoxWithConstraints(if (dedicated) Modifier.fillMaxSize() else Modifier.fillMaxWidth()) {
                val qrSize = if (dedicated) {
                    minOf(maxHeight - 40.dp, maxWidth * 0.36f, 240.dp).coerceAtLeast(152.dp)
                } else {
                    188.dp
                }
                Row(
                    (if (dedicated) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                        .padding(if (dedicated) 18.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (dedicated) 20.dp else 12.dp),
                ) {
                    if (connector.pairedDeviceName == null) {
                        qrCode?.let { code ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White,
                                border = BorderStroke(3.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                            ) {
                                QrCodeView(code, Modifier.size(qrSize))
                            }
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (dedicated) 10.dp else 8.dp)) {
                        Text(
                            if (connector.pairedDeviceName == null) stringResource(R.string.pair_pair_your_phone) else stringResource(R.string.pair_phone_connected),
                            color = TextPrimary,
                            style = if (dedicated) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            if (connector.pairedDeviceName == null) {
                                stringResource(R.string.pair_tv_phone_wifi_info)
                            } else {
                                stringResource(R.string.pair_device_can_launch, connector.pairedDeviceName)
                            },
                            color = TextMuted,
                            style = if (dedicated) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                            maxLines = if (dedicated) 3 else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (connector.pairedDeviceName == null) {
                            PairingCodeDisplay(connector.pairingCode, compact = !dedicated)
                        }
                        if (connector.pairedDeviceName != null) {
                            SettingSwitch(
                                label = "Trust this phone",
                                checked = connector.pairedDeviceTrusted,
                                description = "Required before the phone can transfer an account or control TV settings and sessions.",
                            ) { trusted -> viewModel.setLocalTvDeviceTrusted(trusted) }
                        }
                        OutlinedButton(onClick = viewModel::stopLocalTvConnector) {
                            Text(if (connector.pairedDeviceName == null) stringResource(R.string.pair_cancel_pairing) else stringResource(R.string.pair_disconnect_phone))
                        }
                    }
                }
            }
        }
    }
    connector.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}

@Composable
private fun PairingCodeDisplay(code: String?, compact: Boolean) {
    val digits = code?.takeIf { it.length == 4 && it.all(Char::isDigit) } ?: "----"
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.pair_pairing_code), color = TextMuted, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)) {
            digits.forEach { digit ->
                Surface(
                    modifier = Modifier.size(if (compact) 38.dp else 46.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.07f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.13f)),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            digit.toString(),
                            color = TextPrimary,
                            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvDeviceLoginScreen(prompt: DeviceLoginPrompt, phase: String, onCancel: () -> Unit) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 36.dp),
        contentAlignment = Alignment.Center,
    ) {
        val landscape = maxWidth >= 720.dp
        val qrMaxSize = minOf(
            maxWidth * if (landscape) 0.28f else 0.68f,
            maxHeight * if (landscape) 0.58f else 0.38f,
            340.dp,
        )
        DeviceLoginPanel(
            prompt = prompt,
            phase = phase,
            onCancel = onCancel,
            modifier = Modifier.fillMaxWidth(if (landscape) 0.86f else 1f),
            qrMaxSize = qrMaxSize,
            preferLandscapeLayout = landscape,
            focusCancelOnPrompt = false,
        )
    }
}

@Composable
internal fun DeviceLoginPanel(
    prompt: DeviceLoginPrompt,
    phase: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
    qrMaxSize: androidx.compose.ui.unit.Dp = 360.dp,
    preferLandscapeLayout: Boolean = false,
    focusCancelOnPrompt: Boolean = true,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val initialFocusRequester = remember { FocusRequester() }
    val sideBySideLayout = shouldUseSideBySideDeviceLoginLayout(
        orientation = configuration.orientation,
        preferLandscapeLayout = preferLandscapeLayout,
        availableWidthDp = configuration.screenWidthDp,
    )
    val launchUrl = remember(prompt.verificationUriComplete, prompt.verificationUri) {
        prompt.verificationUriComplete ?: prompt.verificationUri
    }
    val qrContent = launchUrl
    var urlActionMessage by remember(launchUrl) { mutableStateOf<String?>(null) }
    val qrCode = remember(qrContent, prompt.verificationUri) {
        QrCode.encodeText(qrContent) ?: QrCode.encodeText(prompt.verificationUri)
    }
    val remainingSeconds by produceState(initialValue = secondsUntil(prompt.expiresAt), prompt.expiresAt) {
        while (value > 0) {
            delay(1000L)
            value = secondsUntil(prompt.expiresAt)
        }
    }
    LaunchedEffect(prompt.userCode, focusCancelOnPrompt) {
        runCatching { initialFocusRequester.requestFocus() }
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = PanelAlt, contentColor = TextPrimary),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        if (sideBySideLayout) {
            Row(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DeviceLoginQr(
                    qrCode = qrCode,
                    qrMaxSize = qrMaxSize,
                    modifier = Modifier.weight(0.9f),
                )
                DeviceLoginControls(
                    launchUrl = launchUrl,
                    prompt = prompt,
                    phase = phase,
                    remainingSeconds = remainingSeconds,
                    urlActionMessage = urlActionMessage,
                    onUrlActionMessage = { urlActionMessage = it },
                    onCancel = onCancel,
                    focusRequester = initialFocusRequester,
                    focusCancel = focusCancelOnPrompt,
                    context = context,
                    modifier = Modifier.weight(1.1f),
                    showTitle = true,
                )
            }
        } else {
            Column(
                Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.login_tv_title), color = TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                DeviceLoginQr(qrCode = qrCode, qrMaxSize = qrMaxSize)
                DeviceLoginControls(
                    launchUrl = launchUrl,
                    prompt = prompt,
                    phase = phase,
                    remainingSeconds = remainingSeconds,
                    urlActionMessage = urlActionMessage,
                    onUrlActionMessage = { urlActionMessage = it },
                    onCancel = onCancel,
                    focusRequester = initialFocusRequester,
                    focusCancel = focusCancelOnPrompt,
                    context = context,
                    showTitle = false,
                )
            }
        }
    }
}

internal fun shouldUseSideBySideDeviceLoginLayout(
    orientation: Int,
    preferLandscapeLayout: Boolean,
    availableWidthDp: Int,
): Boolean =
    preferLandscapeLayout ||
        (orientation == Configuration.ORIENTATION_LANDSCAPE && availableWidthDp >= DEVICE_LOGIN_SIDE_BY_SIDE_MIN_WIDTH_DP)

@Composable
private fun DeviceLoginQr(qrCode: QrCode?, qrMaxSize: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    qrCode?.let {
        BoxWithConstraints(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val qrDisplaySize = minOf(maxWidth * 0.92f, qrMaxSize)
            QrCodeView(it, Modifier.size(qrDisplaySize))
        }
    }
}

@Composable
private fun DeviceLoginControls(
    launchUrl: String,
    prompt: DeviceLoginPrompt,
    phase: String,
    remainingSeconds: Int,
    urlActionMessage: String?,
    onUrlActionMessage: (String) -> Unit,
    onCancel: () -> Unit,
    focusRequester: FocusRequester,
    focusCancel: Boolean,
    context: android.content.Context,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showTitle) {
            Text(stringResource(R.string.login_tv_title), color = TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        TextButton(
            onClick = {
                val opened = openExternalUrl(context, launchUrl)
                if (opened) {
                    onUrlActionMessage(context.getString(R.string.login_tv_opening_url))
                } else {
                    val copied = context.copySensitiveText("NanaPlay", launchUrl)
                    onUrlActionMessage(
                        context.getString(
                            if (copied) R.string.login_tv_url_copied
                            else R.string.login_tv_url_copy_failed,
                        ),
                    )
                }
            },
            modifier = if (focusCancel) Modifier else Modifier.focusRequester(focusRequester),
        ) {
            Text(
                launchUrl,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(prompt.userCode, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = Color.White)
        Text(stringResource(R.string.login_tv_status, phase.ifBlank { stringResource(R.string.login_tv_waiting) }), color = TextMuted)
        urlActionMessage?.let {
            Text(it, color = TextMuted, style = MaterialTheme.typography.bodySmall)
        }
        Text(stringResource(R.string.login_tv_expires, remainingSeconds / 60, remainingSeconds % 60), color = TextMuted)
        OutlinedButton(
            onClick = onCancel,
            modifier = if (focusCancel) Modifier.focusRequester(focusRequester) else Modifier,
        ) {
            Text(stringResource(R.string.action_cancel))
        }
    }
}

internal fun openExternalUrl(context: android.content.Context, url: String): Boolean {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

@Composable
internal fun QrCodeView(qrCode: QrCode, modifier: Modifier = Modifier) {
    Canvas(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White),
    ) {
        val quiet = 4
        val cells = qrCode.size + quiet * 2
        val cellSize = floor(min(size.width, size.height) / cells).coerceAtLeast(1f)
        val qrSize = cellSize * cells
        val originX = floor((size.width - qrSize) / 2f)
        val originY = floor((size.height - qrSize) / 2f)
        for (y in 0 until qrCode.size) {
            for (x in 0 until qrCode.size) {
                if (!qrCode.isDark(x, y)) continue
                drawRect(
                    color = Color.Black,
                    topLeft = Offset(originX + (x + quiet) * cellSize, originY + (y + quiet) * cellSize),
                    size = Size(cellSize, cellSize),
                )
            }
        }
    }
}

private fun secondsUntil(deadlineMs: Long): Int =
    ((deadlineMs - System.currentTimeMillis()).coerceAtLeast(0L) / 1000L).toInt()

private fun isPhoneLandscape(width: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp): Boolean =
    width > height && minOf(width, height) < PHONE_NAV_RAIL_MAX_SMALLEST_WIDTH

private fun isPhonePortrait(width: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp): Boolean =
    height >= width && minOf(width, height) < PHONE_NAV_RAIL_MAX_SMALLEST_WIDTH

@Composable
internal fun rememberPhysicalControllerConnected(enabled: Boolean): Boolean {
    val context = LocalContext.current.applicationContext
    var connected by remember { mutableStateOf(enabled && hasConnectedPhysicalController()) }
    DisposableEffect(context, enabled) {
        fun refresh() {
            connected = enabled && hasConnectedPhysicalController()
        }
        refresh()
        if (!enabled) {
            onDispose {}
        } else {
            val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
            val listener = object : InputManager.InputDeviceListener {
                override fun onInputDeviceAdded(deviceId: Int) = refresh()
                override fun onInputDeviceRemoved(deviceId: Int) = refresh()
                override fun onInputDeviceChanged(deviceId: Int) = refresh()
            }
            inputManager?.registerInputDeviceListener(listener, null)
            onDispose {
                inputManager?.unregisterInputDeviceListener(listener)
            }
        }
    }
    return connected
}

private fun hasConnectedPhysicalController(): Boolean =
    InputDevice.getDeviceIds().any { deviceId ->
        AndroidControllerInput.isControllerDevice(InputDevice.getDevice(deviceId))
    }

internal sealed interface CatalogWallpaperSelection {
    data class BuiltIn(val preset: CatalogBackgroundPreset) : CatalogWallpaperSelection
    data class Custom(val source: String) : CatalogWallpaperSelection
}

internal fun catalogWallpaperSelection(
    preset: CatalogBackgroundPreset,
    customSource: String?,
): CatalogWallpaperSelection =
    customSource
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?.let(CatalogWallpaperSelection::Custom)
        ?: CatalogWallpaperSelection.BuiltIn(preset)

internal fun shouldShowCatalogWallpaper(settings: AppSettings): Boolean =
    settings.nerdCatalogBackground

@Composable
private fun CatalogWallpaperBackdrop(
    settings: AppSettings,
    tvProfile: Boolean,
    width: Dp,
    height: Dp,
) {
    val showBackdrop = shouldShowCatalogWallpaper(settings)
    if (!showBackdrop) {
        return
    }
    val wallpaper = catalogWallpaperSelection(
        preset = settings.catalogBackgroundPreset,
        customSource = settings.nerdCatalogBackgroundUri,
    )
    val scrimAlpha = when {
        tvProfile -> 0.48f
        width > height -> 0.28f
        else -> 0.36f
    }
    Box(Modifier.fillMaxSize().clipToBounds()) {
        when (wallpaper) {
            is CatalogWallpaperSelection.BuiltIn -> {
                CatalogBuiltInWallpaperBackdrop(wallpaper.preset, Modifier.matchParentSize())
            }
            is CatalogWallpaperSelection.Custom -> {
                val fallbackPainter = painterResource(settings.catalogBackgroundPreset.drawableRes)
                AsyncImage(
                    model = imageDataForSource(wallpaper.source),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                    placeholder = fallbackPainter,
                    error = fallbackPainter,
                    fallback = fallbackPainter,
                )
            }
        }
        Box(
            Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = scrimAlpha)),
        )
    }
}

private val CatalogBackgroundPreset.drawableRes: Int
    get() = when (this) {
        CatalogBackgroundPreset.ColorfulAbstract -> R.drawable.catalog_colorful_abstract_background
        CatalogBackgroundPreset.Original -> R.drawable.catalog_default_background
    }

@Composable
private fun CatalogBuiltInWallpaperBackdrop(
    preset: CatalogBackgroundPreset,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(preset.drawableRes),
        contentDescription = null,
        modifier = modifier.background(OpenNowPalette.WallpaperBackdrop),
        contentScale = ContentScale.Crop,
    )
}

@Composable
private fun MainShell(
    state: OpenNowUiState,
    viewModel: OpenNowViewModel,
    musicControl: TopBarMusicControl,
) {
    val context = LocalContext.current
    val inStream = state.page == AppPage.Stream
    val streamingActive = inStream && state.streamStatus != "idle"
    val modalPickerOpen = state.pendingPrintedWasteGame != null || state.pendingStoreChoiceGame != null
    val tvProfile = state.androidTvProfile
    val navAudioController = remember(context) { AndroidNerdAudioController(context.applicationContext) }
    var visibleSearchTarget by remember { mutableStateOf<SearchTarget?>(null) }
    // Bridge the local search-overlay state to the view model so MainActivity
    // can apply landscape immersive fullscreen while search is open.
    LaunchedEffect(visibleSearchTarget) {
        viewModel.setSearchOverlayActive(visibleSearchTarget != null)
    }
    var settingsSearchQuery by remember { mutableStateOf("") }
    var settingsDetailRouteOpen by remember { mutableStateOf(false) }
    var settingsBackRequestToken by remember { mutableStateOf(0) }
    val tvStreamReturnFocusRequester = remember { FocusRequester() }
    var previouslyInStream by remember { mutableStateOf(inStream) }
    val navigationToneEnabled = state.settings.controllerUiSounds && !inStream
    val showMinimizedQueueDock = state.streamLaunchMinimized && shouldShowQueueLaunchStatus(state)
    DisposableEffect(navAudioController) {
        onDispose {
            navAudioController.release()
        }
    }
    LaunchedEffect(state.page) {
        if (state.page != AppPage.Settings) {
            settingsDetailRouteOpen = false
        }
    }
    LaunchedEffect(inStream, tvProfile) {
        val shouldRestoreFocus = shouldRestoreTvNavigationFocus(
            previouslyInStream = previouslyInStream,
            currentlyInStream = inStream,
            tvProfile = tvProfile,
        )
        previouslyInStream = inStream
        if (shouldRestoreFocus) {
            delay(120)
            repeat(3) { attempt ->
                if (runCatching { tvStreamReturnFocusRequester.requestFocus() }.isSuccess) {
                    return@LaunchedEffect
                }
                if (attempt < 2) delay(80)
            }
        }
    }
    fun revealSearch(
        target: SearchTarget = when (state.page) {
            AppPage.Library -> SearchTarget.Library
            AppPage.Settings -> SearchTarget.Settings
            else -> SearchTarget.Store
        },
    ) {
        visibleSearchTarget = target
        if (target == SearchTarget.Store && state.page != AppPage.Home) {
            viewModel.setPage(AppPage.Home)
        } else if (target == SearchTarget.Library && state.page != AppPage.Library) {
            viewModel.setPage(AppPage.Library)
        } else if (target == SearchTarget.Settings && state.page != AppPage.Settings) {
            viewModel.setPage(AppPage.Settings)
        }
    }
    fun navigateFromAppChrome(page: AppPage) {
        if (page == AppPage.Settings) {
            viewModel.recordSettingsIconTap()
        }
        visibleSearchTarget = null
        viewModel.setPage(page)
    }
    BackHandler(enabled = state.selectedGame != null && !inStream) {
        viewModel.clearSelectedGame()
    }
    BackHandler(enabled = tvProfile && !inStream && state.selectedGame == null && state.page != AppPage.Home) {
        viewModel.setPage(AppPage.Home)
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        var phoneLandscapeScrollChromeHidden by remember { mutableStateOf(false) }
        val horizontalChrome = maxWidth > maxHeight
        val phoneLandscapeChrome = !tvProfile && !inStream && isPhoneLandscape(maxWidth, maxHeight)
        val portraitChrome = !inStream && maxHeight >= maxWidth
        val showNavigationRail = !inStream && (tvProfile || phoneLandscapeChrome)
        // PS5-style console mode in phone landscape goes full-bleed: the artwork covers
        // the whole screen and the rail floats over it instead of taking layout space.
        val consoleImmersiveLandscape = state.settings.consoleModeEnabled &&
            (state.page == AppPage.Home || state.page == AppPage.Library) &&
            phoneLandscapeChrome
        // 1.0.49: console mode hides ALL system chrome (bottom bar + nav rail)
        // in both orientations — it has its own ribbon for navigation.
        // 1.0.51: extended to Settings page for consistent console UI.
        val consoleModeActive = state.settings.consoleModeEnabled &&
            (state.page == AppPage.Home || state.page == AppPage.Library ||
             state.page == AppPage.Settings)
        val scrollChromePage = state.page == AppPage.Home || state.page == AppPage.Library
        val tvCatalogChrome = tvProfile && scrollChromePage
        val storeControlsInTopBar = (phoneLandscapeChrome || tvCatalogChrome) && state.page == AppPage.Home
        val libraryControlsInTopBar = (phoneLandscapeChrome || tvCatalogChrome) && state.page == AppPage.Library
        val screenEdgePadding = appContentEdgePaddingDp(
            settings = state.settings,
            inStream = inStream,
            tvProfile = tvProfile,
        ).dp
        LaunchedEffect(phoneLandscapeChrome, scrollChromePage) {
            if (!phoneLandscapeChrome || !scrollChromePage) {
                phoneLandscapeScrollChromeHidden = false
            }
        }
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        if (!inStream && (state.page == AppPage.Home || state.page == AppPage.Library)) {
            CatalogWallpaperBackdrop(
                settings = state.settings,
                tvProfile = tvProfile,
                width = maxWidth,
                height = maxHeight,
            )
        }

        Scaffold(
            containerColor = Color.Transparent,
            // 1.0.55: console mode goes fully edge-to-edge (zero insets).
            // ConsoleModeScreen applies systemBarsPadding to its content column,
            // so the background is truly full-bleed while content stays clear
            // of the status and navigation bars.
            contentWindowInsets = if (streamingActive || tvProfile || consoleModeActive) {
                WindowInsets(0, 0, 0, 0)
            } else {
                ScaffoldDefaults.contentWindowInsets
            },
            bottomBar = {
                // 1.0.49: hide NavigationBar in console mode (has its own ribbon)
                // 1.0.74: preserve MinimizedQueueDock in console mode portrait
                if (!inStream && !showNavigationRail) {
                    Column {
                        if (showMinimizedQueueDock) {
                            MinimizedQueueDock(
                                state = state,
                                onRestore = viewModel::restoreStreamLaunch,
                                onRequeue = viewModel::retryQueue,
                                onCancel = viewModel::stopStream,
                                modifier = if (consoleModeActive) Modifier.navigationBarsPadding() else Modifier,
                            )
                        }
                        if (!consoleModeActive) {
                            NavigationBar(
                                containerColor = if (state.page == AppPage.Settings) SettingsBackground else MaterialTheme.colorScheme.background,
                                tonalElevation = 0.dp,
                            ) {
                                BottomNavItem(
                                    selected = state.page == AppPage.Home,
                                    onClick = {
                                        visibleSearchTarget = null
                                        viewModel.setPage(AppPage.Home)
                                    },
                                    iconRes = R.drawable.ic_tab_store,
                                    label = stringResource(R.string.nav_store),
                                )
                                BottomNavItem(
                                    // Search is a mode, not a destination: it never claims selection.
                                    selected = false,
                                    onClick = { revealSearch() },
                                    iconRes = R.drawable.ic_search,
                                    label = stringResource(R.string.nav_search),
                                )
                                BottomNavItem(
                                    selected = state.page == AppPage.Library,
                                    onClick = {
                                        visibleSearchTarget = null
                                        viewModel.setPage(AppPage.Library)
                                    },
                                    iconRes = R.drawable.ic_tab_library,
                                    label = stringResource(R.string.nav_library),
                                )
                                BottomNavItem(
                                    selected = state.page == AppPage.Settings,
                                    onClick = {
                                        navigateFromAppChrome(AppPage.Settings)
                                    },
                                    iconRes = R.drawable.ic_tab_settings,
                                    label = stringResource(R.string.nav_settings),
                                )
                            }
                        }
                    }
                }
            },
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .onPreviewKeyEvent { event ->
                        if (isNavigationToneKey(event)) {
                            navAudioController.playButtonTone(navigationToneEnabled)
                        }
                        false
                    },
            ) {
                Row(
                    Modifier
                        .fillMaxSize()
                        // 1.0.54: no edge padding in console mode — true full-bleed
                        .padding(if (consoleModeActive) 0.dp else screenEdgePadding),
                ) {
                    // 1.0.49: hide nav rail in console mode (has its own ribbon)
                    if (showNavigationRail && !consoleImmersiveLandscape && !consoleModeActive) {
                        AppNavigationRail(
                            state = state,
                            activeSearchTarget = visibleSearchTarget,
                            showAppIcon = showNavigationRail && horizontalChrome,
                            largeIcons = phoneLandscapeChrome,
                            showSettingsBack = shouldShowSettingsBackRail(
                                tvProfile = tvProfile,
                                settingsPageOpen = state.page == AppPage.Settings,
                                horizontalChrome = horizontalChrome,
                                detailRouteOpen = settingsDetailRouteOpen,
                            ),
                            showCatalogControllerActions = false,
                            onNavigate = { page ->
                                navigateFromAppChrome(page)
                            },
                            onSearch = { revealSearch(it) },
                            onSettingsBack = { settingsBackRequestToken += 1 },
                            streamReturnFocusRequester = tvStreamReturnFocusRequester,
                        )
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        AnimatedVisibility(
                            visible =
                                (portraitChrome ||
                                    (phoneLandscapeChrome && !phoneLandscapeScrollChromeHidden) ||
                                    tvCatalogChrome) &&
                                    !consoleImmersiveLandscape,
                        ) {
                            if (!inStream) {
                                TopStatusBar(
                                    state = state,
                                    onResumeActiveSession = viewModel::resumeActiveSession,
                                    onOpenStreamSettings = viewModel::openStreamSettings,
                                    musicControl = musicControl,
                                    showLogo = portraitChrome,
                                ) {
                                    if (storeControlsInTopBar) {
                                        StoreCatalogToolbar(
                                            state = state,
                                            onSortChange = viewModel::setCatalogSort,
                                            onFilterToggle = viewModel::toggleCatalogFilter,
                                            modifier = Modifier.widthIn(max = 220.dp),
                                            compact = true,
                                        )
                                    } else if (libraryControlsInTopBar) {
                                        val orderedLibraryGames = remember(state.libraryGames, state.settings.favoriteGameIds) {
                                            favoriteOrderedGames(state.libraryGames, state.settings.favoriteGameIds)
                                        }
                                        val visibleLibraryGames = remember(orderedLibraryGames, state.librarySearch, state.libraryFilterIds) {
                                            orderedLibraryGames.filter { game ->
                                                gameMatchesSearch(game, state.librarySearch) &&
                                                    gameMatchesLibraryFilters(game, state.libraryFilterIds)
                                            }
                                        }
                                        val libraryFilterOptions = remember(orderedLibraryGames) {
                                            libraryStoreFilterOptions(orderedLibraryGames)
                                        }
                                        LibraryFilterControls(
                                            gameCount = visibleLibraryGames.size,
                                            totalCount = state.libraryGames.size,
                                            options = libraryFilterOptions,
                                            selectedIds = state.libraryFilterIds,
                                            onToggle = viewModel::toggleLibraryFilter,
                                            modifier = Modifier.widthIn(max = 190.dp),
                                            compact = true,
                                            showSelectedChips = false,
                                        )
                                    }
                                }
                            }
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            when (state.page) {
                                AppPage.Home -> if (state.settings.consoleModeEnabled) {
                                    ConsoleModeScreen(
                                        page = AppPage.Home,
                                        state = state,
                                        viewModel = viewModel,
                                        searchRequested = visibleSearchTarget == SearchTarget.Store,
                                        onSearchDismissed = {
                                            if (visibleSearchTarget == SearchTarget.Store) visibleSearchTarget = null
                                        },
                                        onSearchRequested = { revealSearch(SearchTarget.Store) },
                                    )
                                } else {
                                    HomeScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        tvProfile = tvProfile,
                                        hideChromeWhenScrolled = phoneLandscapeChrome,
                                        controlsInTopBar = storeControlsInTopBar,
                                        searchRequested = visibleSearchTarget == SearchTarget.Store,
                                        onSearchDismissed = {
                                            if (visibleSearchTarget == SearchTarget.Store) visibleSearchTarget = null
                                        },
                                        onScrollChromeHiddenChange = { phoneLandscapeScrollChromeHidden = it },
                                    )
                                }
                                AppPage.Library -> if (state.settings.consoleModeEnabled) {
                                    ConsoleModeScreen(
                                        page = AppPage.Library,
                                        state = state,
                                        viewModel = viewModel,
                                        searchRequested = visibleSearchTarget == SearchTarget.Library,
                                        onSearchDismissed = {
                                            if (visibleSearchTarget == SearchTarget.Library) visibleSearchTarget = null
                                        },
                                        onSearchRequested = { revealSearch(SearchTarget.Library) },
                                    )
                                } else {
                                    LibraryScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        tvProfile = tvProfile,
                                        hideChromeWhenScrolled = phoneLandscapeChrome,
                                        controlsInTopBar = libraryControlsInTopBar,
                                        searchRequested = visibleSearchTarget == SearchTarget.Library,
                                        onSearchDismissed = {
                                            if (visibleSearchTarget == SearchTarget.Library) visibleSearchTarget = null
                                        },
                                        onScrollChromeHiddenChange = { phoneLandscapeScrollChromeHidden = it },
                                    )
                                }
                                AppPage.Settings -> if (state.settings.consoleModeEnabled) {
                                    // 1.0.51: console-style wrapper with ribbon for Settings
                                    Column(Modifier.fillMaxSize().background(OpenNowPalette.Background)) {
                                        ConsoleRibbon(
                                            currentPage = AppPage.Settings,
                                            onTabSelected = { viewModel.setPage(it) },
                                            onSearchSelected = { revealSearch(SearchTarget.Settings) },
                                            hiddenTabs = state.settings.controlCenterHidden,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 4.dp),
                                        )
                                        Box(Modifier.weight(1f).fillMaxWidth()) {
                                            SettingsScreen(
                                                state = state,
                                                viewModel = viewModel,
                                                tvProfile = tvProfile,
                                                searchRequested = visibleSearchTarget == SearchTarget.Settings,
                                                searchQuery = settingsSearchQuery,
                                                backRequestToken = settingsBackRequestToken,
                                                onSearchQueryChange = { next ->
                                                    settingsSearchQuery = next
                                                    if (next.isBlank() && visibleSearchTarget == SearchTarget.Settings) {
                                                        visibleSearchTarget = null
                                                    }
                                                },
                                                onDetailRouteChange = { settingsDetailRouteOpen = it },
                                            )
                                        }
                                    }
                                } else {
                                    SettingsScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        tvProfile = tvProfile,
                                        searchRequested = visibleSearchTarget == SearchTarget.Settings,
                                        searchQuery = settingsSearchQuery,
                                        backRequestToken = settingsBackRequestToken,
                                        onSearchQueryChange = { next ->
                                            settingsSearchQuery = next
                                            if (next.isBlank() && visibleSearchTarget == SearchTarget.Settings) {
                                                visibleSearchTarget = null
                                            }
                                        },
                                        onDetailRouteChange = { settingsDetailRouteOpen = it },
                                    )
                                }
                                AppPage.Stream -> StreamScreen(state, viewModel)
                            }
                        }
                        if (showMinimizedQueueDock && showNavigationRail) {
                            MinimizedQueueDock(
                                state = state,
                                onRestore = viewModel::restoreStreamLaunch,
                                onRequeue = viewModel::retryQueue,
                                onCancel = viewModel::stopStream,
                            )
                        }
                    }
                }
                // Immersive console landscape: the rail floats over the full-bleed artwork
                // instead of consuming layout width, so the background stays edge-to-edge.
                // It auto-hides after a few idle seconds so it never covers content for
                // long; tapping the left screen edge brings it back.
                // 1.0.50: don't show floating rail in console mode — the ribbon already
                // provides navigation, and having both causes overlap.
                if (consoleImmersiveLandscape && showNavigationRail && !consoleModeActive) {
                    var railVisible by remember { mutableStateOf(true) }
                    var railInteractionTick by remember { mutableIntStateOf(0) }
                    LaunchedEffect(railVisible, railInteractionTick) {
                        if (railVisible) {
                            delay(4000)
                            railVisible = false
                        }
                    }
                    if (!railVisible) {
                        // Invisible edge tap-zone to bring the rail back.
                        Box(
                            Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxHeight()
                                .width(24.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { railVisible = true },
                                ),
                        )
                    }
                    AnimatedVisibility(
                        visible = railVisible,
                        enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it / 2 }),
                        exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it / 2 }),
                        modifier = Modifier.align(Alignment.CenterStart),
                    ) {
                        Box(
                            Modifier.pointerInput(railInteractionTick) {
                                awaitEachGesture {
                                    // Observe touches without consuming so the rail's own
                                    // clickables keep working; any touch restarts the timer.
                                    awaitFirstDown(requireUnconsumed = false)
                                    railInteractionTick++
                                }
                            },
                        ) {
                            AppNavigationRail(
                                state = state,
                                activeSearchTarget = visibleSearchTarget,
                                showAppIcon = showNavigationRail && horizontalChrome,
                                largeIcons = phoneLandscapeChrome,
                                showSettingsBack = shouldShowSettingsBackRail(
                                    tvProfile = tvProfile,
                                    settingsPageOpen = state.page == AppPage.Settings,
                                    horizontalChrome = horizontalChrome,
                                    detailRouteOpen = settingsDetailRouteOpen,
                                ),
                                showCatalogControllerActions = false,
                                onNavigate = { page ->
                                    navigateFromAppChrome(page)
                                },
                                onSearch = { revealSearch(it) },
                                onSettingsBack = { settingsBackRequestToken += 1 },
                                streamReturnFocusRequester = tvStreamReturnFocusRequester,
                                scrimColor = Color.Black.copy(alpha = 0.38f),
                            )
                        }
                    }
                }
                AnimatedVisibility(
                    visible = state.selectedGame != null && !inStream && !modalPickerOpen,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 3 }) + scaleIn(initialScale = 0.96f),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 3 }) + scaleOut(targetScale = 0.96f),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    var shortcutDialogGame by remember(state.selectedGame?.id) { mutableStateOf<GameInfo?>(null) }
                shortcutDialogGame?.let { shortcutGame ->
                    ShortcutCustomizationDialog(
                        game = shortcutGame,
                        viewModel = viewModel,
                        onDismiss = { shortcutDialogGame = null },
                    )
                }
                state.selectedGame?.let { game ->
                        GameDetailsSheet(
                            game = game,
                            favorite = game.id in state.settings.favoriteGameIds,
                            defaultVariantId = state.settings.defaultGameVariantIds[game.id],
                            perGameSettings = state.settings.perGameSettings,
                            fullScreen = tvProfile,
                            safeAreaPadding = screenEdgePadding,
                            onPlay = viewModel::play,
                            onChooseStore = viewModel::chooseStore,
                            onFavorite = viewModel::updateFavorites,
                            onSavePerGameSettings = { gameToSave ->
                                val current = viewModel.state.value.settings
                                viewModel.updateSettings(
                                    current.copy(
                                        perGameSettings = current.perGameSettings +
                                            (gameToSave.id to current.stream),
                                    ),
                                )
                            },
                            onResetPerGameSettings = { gameToReset ->
                                val current = viewModel.state.value.settings
                                viewModel.updateSettings(
                                    current.copy(
                                        perGameSettings = current.perGameSettings - gameToReset.id,
                                    ),
                                )
                            },
                            connectedTvName = state.localTvConnector.connectedTvName,
                            onPlayOnTv = viewModel::playOnLocalTv,
                            onAddHomeShortcut = { state.selectedGame?.let { shortcutDialogGame = it } },
                            onDismiss = viewModel::clearSelectedGame,
                        )
                    }
                }
                if (state.pendingQuickLaunchResolving && state.pendingPrintedWasteGame == null && state.page != AppPage.Settings && state.page != AppPage.Stream) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.72f))
                            .clickable(enabled = false) {},
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(stringResource(R.string.quick_launch_resolving), color = TextMuted)
                        }
                    }
                }
                state.pendingPrintedWasteGame?.takeIf { state.page != AppPage.Settings && state.page != AppPage.Stream }?.let { game ->
                    AnimatedLaunchOverlay(Modifier.align(Alignment.Center)) {
                        PrintedWasteSelector(state, game, viewModel)
                    }
                }
                state.pendingStoreChoiceGame?.let { game ->
                    AnimatedLaunchOverlay(Modifier.align(Alignment.Center)) {
                        StoreLaunchSelector(
                            game = game,
                            defaultVariantId = state.settings.defaultGameVariantIds[game.id],
                            onLaunch = viewModel::playVariant,
                            onSetDefaultStore = viewModel::setDefaultGameVariant,
                            onDismiss = viewModel::dismissStoreChoice,
                        )
                    }
                }
            }
        }
    }
}

internal fun shouldRestoreTvNavigationFocus(
    previouslyInStream: Boolean,
    currentlyInStream: Boolean,
    tvProfile: Boolean,
): Boolean = tvProfile && previouslyInStream && !currentlyInStream

@Composable
private fun AppNavigationRail(
    state: OpenNowUiState,
    activeSearchTarget: SearchTarget?,
    showAppIcon: Boolean,
    largeIcons: Boolean,
    showSettingsBack: Boolean,
    showCatalogControllerActions: Boolean,
    onNavigate: (AppPage) -> Unit,
    onSearch: (SearchTarget) -> Unit,
    onSettingsBack: () -> Unit,
    streamReturnFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    scrimColor: Color = ChromeScrim,
) {
    Box(
        modifier = modifier
            .width(APP_NAV_RAIL_WIDTH)
            .fillMaxHeight()
            .padding(start = 6.dp, top = 8.dp, end = 6.dp, bottom = 8.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(26.dp),
            color = scrimColor,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val canFitCatalogControllerActions = maxHeight >= 440.dp
                if (showAppIcon) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .focusProperties { canFocus = false }
                            .clickable { onNavigate(AppPage.Home) }
                            .padding(top = 12.dp, bottom = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        OpenNowAppIcon(
                            if (largeIcons) 44.dp else 34.dp,
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(if (showSettingsBack) Alignment.BottomCenter else Alignment.Center)
                        .fillMaxWidth()
                        .padding(bottom = if (showSettingsBack) 8.dp else 0.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (!showAppIcon) {
                        Spacer(Modifier.height(8.dp))
                    }
                    AppNavigationRailItem(
                        selected = state.page == AppPage.Home,
                        onClick = { onNavigate(AppPage.Home) },
                        iconRes = R.drawable.ic_tab_store,
                        label = stringResource(R.string.nav_store),
                        iconSize = if (largeIcons) 30.dp else 24.dp,
                        focusRequester = streamReturnFocusRequester,
                    )
                    AppNavigationRailItem(
                        // See the bottom bar: search is a mode, not a destination.
                        selected = false,
                        onClick = {
                            onSearch(
                                when (state.page) {
                                    AppPage.Library -> SearchTarget.Library
                                    AppPage.Settings -> SearchTarget.Settings
                                    else -> SearchTarget.Store
                                },
                            )
                        },
                        iconRes = R.drawable.ic_search,
                        label = stringResource(R.string.nav_search),
                        iconSize = if (largeIcons) 30.dp else 24.dp,
                    )
                    AppNavigationRailItem(
                        selected = state.page == AppPage.Library,
                        onClick = { onNavigate(AppPage.Library) },
                        iconRes = R.drawable.ic_tab_library,
                        label = stringResource(R.string.nav_library),
                        iconSize = if (largeIcons) 30.dp else 24.dp,
                    )
                    AppNavigationRailItem(
                        selected = state.page == AppPage.Settings,
                        onClick = { onNavigate(AppPage.Settings) },
                        iconRes = R.drawable.ic_tab_settings,
                        label = stringResource(R.string.nav_settings),
                        iconSize = if (largeIcons) 30.dp else 24.dp,
                        showConnectionDot = shouldShowLocalTvConnectionDot(
                            tvProfile = state.androidTvProfile,
                            pairedDeviceName = state.localTvConnector.pairedDeviceName,
                        ),
                    )
                    AnimatedVisibility(visible = showCatalogControllerActions && canFitCatalogControllerActions) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(Modifier.height(8.dp))
                            ControllerCatalogRailActionHints()
                        }
                    }
                    AnimatedVisibility(visible = showSettingsBack) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(Modifier.height(6.dp))
                            AppNavigationRailItem(
                                selected = false,
                                onClick = onSettingsBack,
                                iconRes = R.drawable.ic_arrow_back,
                                label = "Back",
                                iconSize = if (largeIcons) 30.dp else 24.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun shouldShowLocalTvConnectionDot(tvProfile: Boolean, pairedDeviceName: String?): Boolean =
    tvProfile && !pairedDeviceName.isNullOrBlank()

internal fun shouldShowSettingsBackRail(
    tvProfile: Boolean,
    settingsPageOpen: Boolean,
    horizontalChrome: Boolean,
    detailRouteOpen: Boolean,
): Boolean = !tvProfile && settingsPageOpen && horizontalChrome && detailRouteOpen

@Composable
private fun AppNavigationRailItem(
    selected: Boolean,
    onClick: () -> Unit,
    iconRes: Int,
    label: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    focusRequester: FocusRequester? = null,
    showConnectionDot: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary
    NavigationRailItem(
        selected = selected,
        onClick = onClick,
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
            .then(
                if (focused) Modifier.border(2.dp, accent, RoundedCornerShape(12.dp)) else Modifier
            ),
        colors = NavigationRailItemDefaults.colors(
            selectedIconColor = accent,
            selectedTextColor = accent,
            indicatorColor = if (focused) accent.copy(alpha = 0.35f) else accent.copy(alpha = 0.18f),
            unselectedIconColor = if (focused) Color.White else TextMuted,
            unselectedTextColor = if (focused) Color.White else TextMuted,
        ),
        icon = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = label,
                    modifier = Modifier.size(iconSize),
                )
                if (showConnectionDot) {
                    Spacer(Modifier.height(2.dp))
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xffb56cff)),
                    )
                }
            }
        },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    )
}

private data class TopBarMusicControl(
    val visible: Boolean,
    val playing: Boolean,
    val muted: Boolean,
    val onToggle: () -> Unit,
)

@Composable
private fun RowScope.BottomNavItem(selected: Boolean, onClick: () -> Unit, iconRes: Int, label: String) {
    BottomNavItemContent(
        selected = selected,
        onClick = onClick,
        label = label,
        icon = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        },
    )
}

@Composable
private fun RowScope.BottomNavItemContent(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    icon: @Composable () -> Unit,
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
            unselectedIconColor = TextMuted,
            unselectedTextColor = TextMuted,
        ),
        icon = icon,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    )
}

@Composable
private fun TopStatusBar(
    state: OpenNowUiState,
    onResumeActiveSession: () -> Unit,
    onOpenStreamSettings: () -> Unit,
    musicControl: TopBarMusicControl,
    showLogo: Boolean = true,
    content: @Composable RowScope.() -> Unit = {},
) {
    val displayName = state.authSession?.user?.displayName ?: "NanaPlay"
    val tier = state.subscriptionInfo?.membershipTier ?: state.authSession?.user?.membershipTier ?: "GFN"
    val barScrim = if (showLogo) ChromeScrim else Color.Transparent
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 5.dp),
        shape = RoundedCornerShape(24.dp),
        color = barScrim,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showLogo) {
                OpenNowMark(30.dp)
                Spacer(Modifier.width(8.dp))
            }
            Row(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    listOf(displayName, tier).filter { it.isNotBlank() }.joinToString(" • "),
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                content()
                if (state.settings.nerdMode) {
                    TopStatusDetails(state, onOpenStreamSettings)
                }
            }
            if (musicControl.visible) {
                Spacer(Modifier.width(6.dp))
                TopBarMusicButton(musicControl)
            }
            if (state.activeSession != null) {
                Spacer(Modifier.width(6.dp))
                ElevatedButton(
                    onClick = onResumeActiveSession,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun TopStatusDetails(
    state: OpenNowUiState,
    onOpenStreamSettings: () -> Unit,
) {
    val stream = state.activeStreamSettings ?: state.settings.stream
    val summary = streamStatusSummary(stream)
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier
                .height(TopBarCompactControlHeight)
                .onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = "Open Stream settings: $summary" }
                .clickable(onClick = onOpenStreamSettings)
                .then(
                    if (focused) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier,
                ),
            shape = shape,
            color = if (focused) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else PanelAlt.copy(alpha = 0.9f),
            tonalElevation = 0.dp,
        ) {
            Box(Modifier.fillMaxHeight().padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                Text(
                    summary,
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TopBarMusicButton(control: TopBarMusicControl) {
    val description = when {
        control.muted -> "Music muted"
        control.playing -> "Music playing"
        else -> "Music ready"
    }
    Surface(
        modifier = Modifier
            .width(38.dp)
            .height(TopBarCompactControlHeight)
            .semantics { contentDescription = description }
            .clickable(onClick = control.onToggle),
        shape = RoundedCornerShape(8.dp),
        color = if (control.muted) OpenNowPalette.ErrorContainer.copy(alpha = 0.92f) else PanelAlt.copy(alpha = 0.78f),
        tonalElevation = 0.dp,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (control.muted) {
                Icon(
                    painter = painterResource(R.drawable.ic_volume_off),
                    contentDescription = null,
                    tint = OpenNowPalette.OnErrorContainer,
                    modifier = Modifier.size(17.dp),
                )
            } else {
                MusicBars(playing = control.playing)
            }
        }
    }
}

@Composable
private fun MusicBars(playing: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "top-bar-music-bars")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "top-bar-music-bars-phase",
    )
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier.size(width = 18.dp, height = 16.dp)) {
        val barWidth = size.width / 5.8f
        val gap = (size.width - barWidth * 3f) / 2f
        repeat(3) { index ->
            val wave = if (playing) {
                ((sin((phase.toDouble() * 6.283185307179586) + index * 1.35) + 1.0) / 2.0).toFloat()
            } else {
                0.36f + index * 0.12f
            }
            val barHeight = size.height * (0.32f + wave * 0.58f)
            val left = index * (barWidth + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(left, size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth, barWidth),
            )
        }
    }
}

private fun streamStatusSummary(stream: StreamSettings): String =
    listOf(
        formatTopBarResolution(stream.resolution),
        stream.aspectRatio,
        stream.codec.name,
        "${stream.fps} FPS",
    ).filter { it.isNotBlank() }.joinToString(" • ")

private fun formatTopBarResolution(resolution: String): String {
    val parts = resolution.lowercase(Locale.US).split("x", limit = 2)
    return if (parts.size == 2 && parts.all { it.trim().isNotBlank() }) {
        "${parts[0].trim()} × ${parts[1].trim()}"
    } else {
        resolution
    }
}

@Composable
internal fun NativeSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    searching: Boolean = false,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onOpen: (() -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current
    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) onQueryChange(spoken)
        }
    }
    val voiceSearchIntent = remember(placeholder) {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            .putExtra(RecognizerIntent.EXTRA_PROMPT, placeholder)
    }
    Surface(
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        tonalElevation = 2.dp,
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(start = 18.dp, end = if (query.isBlank()) 18.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .weight(1f)
                    .then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
                    .onFocusChanged { if (it.isFocused) onOpen?.invoke() }
                    .onPreviewKeyEvent { handleDpadFocusMove(it, focusManager) },
                decorationBox = { innerTextField ->
                    Box(Modifier.fillMaxWidth()) {
                        if (query.isBlank()) {
                            Text(
                                placeholder,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            if (query.isNotBlank()) {
                if (searching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_clear),
                        contentDescription = stringResource(R.string.search_clear),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp),
                    )
                }
            } else {
                if (searching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = { runCatching { speechLauncher.launch(voiceSearchIntent) } }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_mic),
                        contentDescription = stringResource(R.string.search_voice),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

private fun handleDpadFocusMove(event: androidx.compose.ui.input.key.KeyEvent, focusManager: FocusManager): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    val direction = when (event.key) {
        Key.DirectionUp -> FocusDirection.Up
        Key.DirectionDown -> FocusDirection.Down
        Key.DirectionLeft -> FocusDirection.Left
        Key.DirectionRight -> FocusDirection.Right
        else -> return false
    }
    return focusManager.moveFocus(direction)
}

internal fun Modifier.lockedFocusGroup(): Modifier =
    focusProperties { onExit = { cancelFocusChange() } }
        .focusGroup()

private fun isNavigationToneKey(event: androidx.compose.ui.input.key.KeyEvent): Boolean =
    event.type == KeyEventType.KeyDown &&
        event.key in setOf(
            Key.DirectionUp,
            Key.DirectionDown,
            Key.DirectionLeft,
            Key.DirectionRight,
        )

internal fun handleVerticalDpadFocusMove(event: androidx.compose.ui.input.key.KeyEvent, focusManager: FocusManager): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    val direction = when (event.key) {
        Key.DirectionUp -> FocusDirection.Up
        Key.DirectionDown -> FocusDirection.Down
        else -> return false
    }
    return focusManager.moveFocus(direction)
}

/**
 * Key event handler for Compose Sliders when navigated by TV remote or D-pad controller.
 * - D-pad Up/Down  → moves focus to the next/previous focusable element.
 * - D-pad Left     → decrements the slider value by [step], clamped to [min].
 * - D-pad Right    → increments the slider value by [step], clamped to [max].
 * Returns true when the event is consumed (Left/Right) so that Compose does not
 * move focus sideways instead of changing the value.
 */
internal fun handleSliderDpadInput(
    event: androidx.compose.ui.input.key.KeyEvent,
    value: Float,
    min: Float,
    max: Float,
    step: Float,
    focusManager: FocusManager,
    onValueAdjusted: (Float) -> Unit,
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    return when (event.key) {
        Key.DirectionUp -> focusManager.moveFocus(FocusDirection.Up)
        Key.DirectionDown -> focusManager.moveFocus(FocusDirection.Down)
        Key.DirectionLeft -> {
            val newValue = (value - step).coerceIn(min, max)
            onValueAdjusted(newValue)
            true
        }
        Key.DirectionRight -> {
            val newValue = (value + step).coerceIn(min, max)
            onValueAdjusted(newValue)
            true
        }
        else -> false
    }
}

internal fun isTvActivateKey(event: androidx.compose.ui.input.key.KeyEvent): Boolean =
    event.type == KeyEventType.KeyUp &&
        event.key in setOf(
            Key.DirectionCenter,
            Key.Enter,
            Key.NumPadEnter,
        )

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun HomeScreen(
    state: OpenNowUiState,
    viewModel: OpenNowViewModel,
    tvProfile: Boolean,
    hideChromeWhenScrolled: Boolean,
    controlsInTopBar: Boolean,
    searchRequested: Boolean,
    onSearchDismissed: () -> Unit,
    onScrollChromeHiddenChange: (Boolean) -> Unit,
) {
    // NanaPlay 1.0.25: Classic search filters the already-loaded catalog locally
    // (gameMatchesSearch) — instant results like Console mode, no network
    // round-trip per keystroke.
    // 1.0.82: search the UNION of the MAIN panel and the full catalog
    // (deduped by id). Previously only the MAIN panel (~300 curated games)
    // was searched, so games GFN lists outside it were unfindable.
    val allGames = remember(state.games, state.catalogResult.games) {
        (state.games + state.catalogResult.games).distinctBy { it.id }
    }
    val visibleGames = remember(allGames, state.catalogSearch) {
        val query = state.catalogSearch
        if (query.isBlank()) allGames
        else allGames.filter { game -> gameMatchesSearch(game, query) }
    }
    // 1.0.82: server-side search fallback — if nothing matches locally, ask
    // GFN once. No loop: this only re-fires when (isEmpty, query) changes,
    // and the ViewModel never calls setCatalogSearch on its own.
    LaunchedEffect(visibleGames.isEmpty(), state.catalogSearch) {
        if (state.catalogSearch.isNotBlank() && visibleGames.isEmpty()) {
            viewModel.searchCatalogOnServer(state.catalogSearch)
        }
    }
    val searchingCatalog = state.loadingGames && state.catalogSearch.isNotBlank()
    val gridState = rememberLazyGridState()
    val searchFocusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val showSearch = searchRequested || state.catalogSearch.isNotBlank()
    // NanaPlay 1.0.25: back closes an active search first (clear query + dismiss),
    // instead of exiting the app while the user is still searching.
    BackHandler(enabled = showSearch) {
        viewModel.setCatalogSearch("")
        onSearchDismissed()
    }
    val showScrollActions by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 80 }
    }
    val scrolledAwayFromTop by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0 }
    }
    val hideScrollChrome = hideChromeWhenScrolled && scrolledAwayFromTop
    LaunchedEffect(hideScrollChrome) {
        onScrollChromeHiddenChange(hideScrollChrome)
    }
    DisposableEffect(Unit) {
        onDispose { onScrollChromeHiddenChange(false) }
    }
    LaunchedEffect(searchRequested) {
        if (searchRequested) {
            delay(90)
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }
    SwipeToRefreshContainer(
        refreshing = state.loadingGames,
        enabled = !tvProfile,
        showRefreshIndicator = !searchingCatalog,
        onRefresh = viewModel::refreshGames,
        modifier = Modifier.fillMaxSize(),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Neon-Noir aurora wash (1.0.48): subtle cyan/violet gradient at top
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            0f to OpenNowPalette.AuroraCyan,
                            0.5f to OpenNowPalette.AuroraViolet,
                            1f to androidx.compose.ui.graphics.Color.Transparent,
                        )
                    ),
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(
                        start = 12.dp,
                        top = if (controlsInTopBar) 4.dp else 12.dp,
                        end = 12.dp,
                        bottom = 12.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AnimatedVisibility(visible = showSearch) {
                    NativeSearchField(
                        modifier = Modifier.fillMaxWidth(),
                        query = state.catalogSearch,
                        onQueryChange = { next ->
                            viewModel.setCatalogSearch(next)
                            if (next.isBlank()) onSearchDismissed()
                        },
                        placeholder = stringResource(R.string.search_games),
                        searching = searchingCatalog,
                        focusRequester = searchFocusRequester,
                        onOpen = {
                            if (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0) {
                                scope.launch { gridState.animateScrollToItem(0) }
                            }
                        },
                    )
                }
                Box(
                    Modifier
                        .weight(1f)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            }
                        },
                ) {
                    if (state.loadingGames && visibleGames.isEmpty()) {
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            StoreScrollableControls(
                                state = state,
                                onSortChange = viewModel::setCatalogSort,
                                onFilterToggle = viewModel::toggleCatalogFilter,
                                showToolbar = !controlsInTopBar,
                            )
                            RefreshingGamesPlaceholder(
                                settings = state.settings,
                                tvProfile = tvProfile,
                                storeLayout = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        StoreGameGrid(
                            games = visibleGames,
                            favoriteIds = state.settings.favoriteGameIds,
                            settings = state.settings,
                            tvProfile = tvProfile,
                            state = state,
                            onSelect = viewModel::selectGame,
                            onFavorite = viewModel::updateFavorites,
                            onPlay = viewModel::play,
                            onChooseStore = viewModel::chooseStore,
                            onSortChange = viewModel::setCatalogSort,
                            onFilterToggle = viewModel::toggleCatalogFilter,
                            onClearSearch = {
                                viewModel.setCatalogSearch("")
                                onSearchDismissed()
                            },
                            onClearFilters = viewModel::clearCatalogFilters,
                            gridState = gridState,
                            showToolbar = !controlsInTopBar,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    // 1.0.82: subtle "updating" pill while the grid shows a
                    // stale cache that is being refreshed from the network.
                    if (state.loadingGames && visibleGames.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = OpenNowPalette.PanelOverVideo.copy(alpha = 0.92f),
                        ) {
                            Text(
                                text = if (state.settings.appLanguage == "in") "Memperbarui katalog…" else "Updating catalog…",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                        }
                    }
                    if (showScrollActions) {
                        Box(Modifier.align(Alignment.BottomEnd).padding(2.dp)) {
                            StoreScrollActionButton(
                                iconRes = R.drawable.ic_arrow_up,
                                contentDescription = stringResource(R.string.action_scroll_top),
                            ) {
                                scope.launch { gridState.animateScrollToItem(0) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreScrollableControls(
    state: OpenNowUiState,
    onSortChange: (String) -> Unit,
    onFilterToggle: (String) -> Unit,
    showToolbar: Boolean = true,
) {
    val filterGroups = catalogVisibleFilterGroups(state.catalogResult.filterGroups)
    val filterOptions = catalogFilterOptions(filterGroups)
    val hasSelectedFilters = state.catalogFilterIds.isNotEmpty()
    val hasError = !state.error.isNullOrBlank()
    if (!showToolbar && !hasSelectedFilters && !hasError) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showToolbar) {
            StoreCatalogToolbar(
                state = state,
                onSortChange = onSortChange,
                onFilterToggle = onFilterToggle,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        SelectedFilterChips(options = filterOptions, selectedIds = state.catalogFilterIds, onToggle = onFilterToggle)
        InlineErrorNotice(error = state.error)
    }
}

@Composable
private fun StoreCatalogToolbar(
    state: OpenNowUiState,
    onSortChange: (String) -> Unit,
    onFilterToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val filterGroups = catalogVisibleFilterGroups(state.catalogResult.filterGroups)
    val filterOptions = catalogFilterOptions(filterGroups)
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SortPicker(
            options = state.catalogResult.sortOptions,
            selected = state.catalogSortId,
            onSelect = onSortChange,
            modifier = Modifier.width(if (compact) 118.dp else 172.dp),
            compact = compact,
        )
        if (filterOptions.isNotEmpty()) {
            FilterMenu(options = filterOptions, selectedIds = state.catalogFilterIds, onToggle = onFilterToggle, compact = compact)
        }
    }
}

@Composable
private fun InlineErrorNotice(error: String?) {
    if (error.isNullOrBlank()) return
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = OpenNowPalette.ErrorContainer,
        tonalElevation = 0.dp,
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                compactErrorTitle(error),
                color = OpenNowPalette.OnErrorContainer,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                compactErrorBody(error),
                color = OpenNowPalette.OnErrorContainer,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun compactErrorTitle(error: String): String =
    when {
        error.contains("DNS lookup failed", ignoreCase = true) -> "Network lookup failed"
        error.contains("Unable to resolve host", ignoreCase = true) -> "Network lookup failed"
        else -> "Something went wrong"
    }

private fun compactErrorBody(error: String): String =
    error
        .replace('\n', ' ')
        .replace(Regex("\\s+"), " ")
        .let { if (it.length > 180) "${it.take(177)}..." else it }

@Composable
private fun StoreScrollActionButton(iconRes: Int, contentDescription: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = PanelAlt.copy(alpha = 0.96f),
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * PS5-style "recently played" rail for the Library: a horizontal row of large landscape
 * cards for games with a recorded last-played timestamp. Tapping a card opens the game
 * detail exactly like the grid below.
 */
@Composable
private fun LibraryRecentRail(
    games: List<GameInfo>,
    onSelect: (GameInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val recentGames = remember(games) {
        val byLastPlayed = games.filter { !it.lastPlayed.isNullOrBlank() }.take(10)
        // Fall back to first games so the rail always shows something PS5-style.
        if (byLastPlayed.isNotEmpty()) byLastPlayed else games.take(10)
    }
    if (recentGames.isEmpty()) return
    val context = LocalContext.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(OpenNowSpacing.sm)) {
        SectionHeader(title = stringResource(R.string.store_continue_playing))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(OpenNowSpacing.md),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(recentGames, key = { it.id }) { game ->
                var focused by remember { mutableStateOf(false) }
                val cardScale by animateFloatAsState(
                    targetValue = if (focused) 1.04f else 1f,
                    animationSpec = tween(durationMillis = OpenNowMotion.DurationStandard),
                    label = "recent-rail-scale",
                )
                Card(
                    modifier = Modifier
                        .width(240.dp)
                        .aspectRatio(16f / 9f)
                        .graphicsLayer {
                            scaleX = cardScale
                            scaleY = cardScale
                        }
                        .onFocusChanged { focused = it.isFocused || it.hasFocus }
                        .border(
                            width = if (focused) 2.dp else 0.dp,
                            color = if (focused) OpenNowPalette.AccentDefault else Color.Transparent,
                            shape = RoundedCornerShape(OpenNowRadius.md),
                        )
                        .focusable()
                        .clickable { onSelect(game) },
                    shape = RoundedCornerShape(OpenNowRadius.md),
                    colors = CardDefaults.cardColors(containerColor = OpenNowPalette.Panel),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        UrlImage(gameHeroImageUrl(context, game), Modifier.fillMaxSize(), thumbnailSize = 960)
                        Box(
                            Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.5f to Color.Transparent,
                                        1f to Color.Black.copy(alpha = 0.78f),
                                    ),
                                ),
                        )
                        Text(
                            game.title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    state: OpenNowUiState,
    viewModel: OpenNowViewModel,
    tvProfile: Boolean,
    hideChromeWhenScrolled: Boolean,
    controlsInTopBar: Boolean,
    searchRequested: Boolean,
    onSearchDismissed: () -> Unit,
    onScrollChromeHiddenChange: (Boolean) -> Unit,
) {
    val orderedGames = remember(state.libraryGames, state.settings.favoriteGameIds) {
        favoriteOrderedGames(state.libraryGames, state.settings.favoriteGameIds)
    }
    val filterOptions = remember(orderedGames) {
        libraryStoreFilterOptions(orderedGames)
    }
    val games = remember(orderedGames, state.librarySearch, state.libraryFilterIds) {
        orderedGames.filter { game ->
            gameMatchesSearch(game, state.librarySearch) && gameMatchesLibraryFilters(game, state.libraryFilterIds)
        }
    }
    val gridState = rememberLazyGridState()
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val showSearch = searchRequested || state.librarySearch.isNotBlank()
    // NanaPlay 1.0.25: back closes an active search first (clear query + dismiss),
    // instead of exiting the app while the user is still searching.
    BackHandler(enabled = showSearch) {
        viewModel.setLibrarySearch("")
        onSearchDismissed()
    }
    val scrolledAwayFromTop by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0 }
    }
    val hideScrollChrome = hideChromeWhenScrolled && scrolledAwayFromTop
    LaunchedEffect(hideScrollChrome) {
        onScrollChromeHiddenChange(hideScrollChrome)
    }
    DisposableEffect(Unit) {
        onDispose { onScrollChromeHiddenChange(false) }
    }
    LaunchedEffect(searchRequested) {
        if (searchRequested) {
            delay(90)
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }
    SwipeToRefreshContainer(
        refreshing = state.loadingGames,
        enabled = !tvProfile,
        onRefresh = viewModel::refreshGames,
        modifier = Modifier.fillMaxSize(),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(
                        start = 12.dp,
                        top = if (controlsInTopBar) 4.dp else 12.dp,
                        end = 12.dp,
                        bottom = 12.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AnimatedVisibility(visible = showSearch) {
                    NativeSearchField(
                        modifier = Modifier.fillMaxWidth(),
                        query = state.librarySearch,
                        onQueryChange = { next ->
                            viewModel.setLibrarySearch(next)
                            if (next.isBlank()) onSearchDismissed()
                        },
                        placeholder = "Search library",
                        focusRequester = searchFocusRequester,
                    )
                }
                LibraryFilterControls(
                    gameCount = games.size,
                    totalCount = state.libraryGames.size,
                    options = filterOptions,
                    selectedIds = state.libraryFilterIds,
                    onToggle = viewModel::toggleLibraryFilter,
                    showToolbar = !controlsInTopBar,
                )
                LibraryRecentRail(
                    games = state.libraryGames,
                    onSelect = viewModel::selectGame,
                )
                if (state.loadingGames && state.libraryGames.isEmpty()) {
                    RefreshingGamesPlaceholder(
                        settings = state.settings,
                        tvProfile = tvProfile,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    GameGrid(
                        games,
                        state.settings.favoriteGameIds,
                        state.settings,
                        tvProfile,
                        viewModel::selectGame,
                        viewModel::updateFavorites,
                        viewModel::play,
                        viewModel::chooseStore,
                        modifier = Modifier.weight(1f),
                        gridState = gridState,
                        emptyContent = {
                            val hasSearch = state.librarySearch.isNotBlank()
                            val hasFilters = state.libraryFilterIds.isNotEmpty()
                            if ((hasSearch || hasFilters) && state.libraryGames.isNotEmpty()) {
                                SearchEmptyState(
                                    title = stringResource(R.string.library_empty_search_title),
                                    message = when {
                                        hasSearch && hasFilters -> stringResource(R.string.library_empty_search_filters_body)
                                        hasSearch -> stringResource(R.string.library_empty_search_body)
                                        else -> stringResource(R.string.library_empty_filters_body)
                                    },
                                    onClearSearch = if (hasSearch) {
                                        {
                                            viewModel.setLibrarySearch("")
                                            onSearchDismissed()
                                        }
                                    } else {
                                        null
                                    },
                                    onClearFilters = if (hasFilters) {
                                        viewModel::clearLibraryFilters
                                    } else {
                                        null
                                    },
                                )
                            } else {
                                Text(stringResource(R.string.no_games_loaded), color = TextMuted)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryFilterControls(
    gameCount: Int,
    totalCount: Int,
    options: List<CatalogFilterOption>,
    selectedIds: List<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showToolbar: Boolean = true,
    showSelectedChips: Boolean = true,
) {
    if (!showToolbar && (!showSelectedChips || selectedIds.isEmpty())) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showToolbar) {
            Row(
                if (compact) Modifier else Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val countModifier = if (compact) Modifier else Modifier.weight(1f)
                Text(
                    text = if (gameCount == totalCount) {
                        stringResource(R.string.library_count, totalCount)
                    } else {
                        "$gameCount / ${stringResource(R.string.library_count, totalCount)}"
                    },
                    color = TextMuted,
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                    modifier = countModifier,
                )
                if (options.isNotEmpty()) {
                    FilterMenu(options = options, selectedIds = selectedIds, onToggle = onToggle, compact = compact)
                }
            }
        }
        if (showSelectedChips) {
            SelectedFilterChips(options = options, selectedIds = selectedIds, onToggle = onToggle)
        }
    }
}

private fun libraryStoreFilterOptions(games: List<GameInfo>): List<CatalogFilterOption> {
    val labelsById = linkedMapOf<String, String>()
    games.forEach { game ->
        libraryStoreFilterIds(game).forEach { (id, label) ->
            labelsById.putIfAbsent(id, label)
        }
    }
    return labelsById.entries
        .sortedBy { it.value.lowercase(Locale.US) }
        .map { (id, label) ->
            CatalogFilterOption(
                id = id,
                rawId = id.removePrefix(LIBRARY_STORE_FILTER_PREFIX),
                label = label,
                groupId = "library_store",
                groupLabel = "Launcher",
            )
        }
}

private fun gameMatchesLibraryFilters(game: GameInfo, selectedIds: List<String>): Boolean {
    if (selectedIds.isEmpty()) return true
    val gameFilterIds = libraryStoreFilterIds(game).map { it.first }.toSet()
    return selectedIds.any { it in gameFilterIds }
}

private fun libraryStoreFilterIds(game: GameInfo): List<Pair<String, String>> {
    val labels = libraryStoreDisplayNames(game)
    return labels
        .mapNotNull { label ->
            val normalized = normalizeGameStore(label)
            if (normalized.isBlank()) return@mapNotNull null
            LIBRARY_STORE_FILTER_PREFIX + normalized to label
        }
        .distinctBy { it.first }
}

private const val LIBRARY_STORE_FILTER_PREFIX = "library_store:"

@Composable
private fun ActiveSessionResumeCard(
    state: OpenNowUiState,
    onResumeActiveSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = state.activeSession ?: return
    val game = activeSessionGame(state, active)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = PanelAlt.copy(alpha = 0.92f),
        tonalElevation = 3.dp,
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            UrlImage(
                game?.imageUrl,
                Modifier
                    .width(44.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(10.dp)),
                thumbnailSize = 180,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.osd_resume_cloud_session), color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    game?.title ?: "App ${active.appId}",
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    activeSessionSummary(active),
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Button(onClick = onResumeActiveSession, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)) {
                Text(stringResource(R.string.action_resume), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private fun activeSessionGame(state: OpenNowUiState, active: ActiveSessionInfo): GameInfo? =
    (state.games + state.libraryGames).firstOrNull { game ->
        game.launchAppId == active.appId.toString() ||
            game.variants.any { variant -> variant.id == active.appId.toString() }
    }

private fun activeSessionSummary(active: ActiveSessionInfo): String =
    listOfNotNull(
        when (active.status) {
            1 -> active.queuePosition?.takeIf { it > 0 }?.let { "Queue $it" } ?: "Starting"
            2, 3 -> "Ready"
            else -> "Active"
        },
        active.resolution,
        active.fps?.let { "${it} FPS" },
        active.gpuType,
        active.sessionId.take(8).takeIf { it.isNotBlank() }?.let { "Session $it" },
    ).joinToString(" - ")

@Composable
private fun SearchEmptyState(
    title: String,
    message: String,
    onClearSearch: (() -> Unit)? = null,
    onClearFilters: (() -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            title,
            color = TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            message,
            color = TextMuted,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            onClearSearch?.let { clearSearch ->
                OutlinedButton(onClick = clearSearch) {
                    Text(stringResource(R.string.search_clear), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            onClearFilters?.let { clearFilters ->
                OutlinedButton(onClick = clearFilters) {
                    Text(stringResource(R.string.action_clear_filters), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun RefreshingGamesPlaceholder(
    settings: AppSettings,
    tvProfile: Boolean,
    storeLayout: Boolean = false,
    modifier: Modifier = Modifier,
) {
    GameGridSkeleton(
        settings = settings,
        tvProfile = tvProfile,
        storeLayout = storeLayout,
        modifier = modifier,
    )
}

private val LocalShimmerOffset = staticCompositionLocalOf<State<Float>?> { null }
private val LocalTvLoadingPulse = staticCompositionLocalOf<State<Float>?> { null }
private val LocalTvLoadingProfile = staticCompositionLocalOf { false }
private val LocalTouchControllerStyle = staticCompositionLocalOf { TouchControllerStyle.V1 }
private const val SHIMMER_CYCLE_DURATION_MS = 760

@Composable
private fun GameGridSkeleton(
    settings: AppSettings,
    tvProfile: Boolean,
    storeLayout: Boolean,
    modifier: Modifier = Modifier,
) {
    val scale = settings.posterSizeScale.coerceIn(MIN_GAME_CARD_SCALE, MAX_GAME_CARD_SCALE)
    val compact = settings.compactGameCards
    val landscapeLayout = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val shimmerOffset: State<Float>?
    val tvPulse: State<Float>?
    // Under reduced motion the skeletons still show — they just stop animating. A never-ending
    // sweep is exactly the kind of movement the setting exists to stop.
    if (LocalReduceMotion.current) {
        shimmerOffset = null
        tvPulse = null
    } else if (tvProfile) {
        val transition = rememberInfiniteTransition(label = "loading-pulse-global")
        val pulse = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "loading-pulse-global",
        )
        shimmerOffset = null
        tvPulse = pulse
    } else {
        val transition = rememberInfiniteTransition(label = "shimmer-global")
        val shimmer = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = SHIMMER_CYCLE_DURATION_MS, easing = LinearEasing),
            ),
            label = "shimmer-offset-global",
        )
        shimmerOffset = shimmer
        tvPulse = null
    }

    CompositionLocalProvider(
        LocalShimmerOffset provides shimmerOffset,
        LocalTvLoadingPulse provides tvPulse,
    ) {
        BoxWithConstraints(modifier.fillMaxSize()) {
            val gridSpec = gameGridSpec(maxWidth, compact, landscapeLayout, settings, handheldLayout = !tvProfile)
            val placeholderItems = remember(gridSpec.estimatedColumns, storeLayout) {
                List(gridSpec.estimatedColumns * if (storeLayout) 4 else 3) { it }
            }
            LazyVerticalGrid(
                modifier = Modifier.fillMaxSize(),
                columns = gridSpec.cells,
                contentPadding = gridSpec.contentPadding,
                horizontalArrangement = Arrangement.spacedBy(gridSpec.horizontalSpacing),
                verticalArrangement = Arrangement.spacedBy(gridSpec.verticalSpacing),
                userScrollEnabled = false,
            ) {
                if (storeLayout) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        StoreStartRailsSkeleton(
                            settings = settings,
                            tvProfile = tvProfile,
                        )
                    }
                }
                gridItems(placeholderItems, key = { it }) {
                    GameCardSkeleton(
                        squareCard = gridSpec.squareCards,
                        thumbnailPlayOverlay = !tvProfile,
                        showStoreLabels = shouldShowGameStoreLabels(
                            tvProfile = tvProfile,
                            enabled = settings.showGameStoreLabels,
                        ),
                        showCardTitles = shouldShowCatalogCardTitles(
                            tvProfile = tvProfile,
                            enabled = settings.showCardTitles,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreStartRailsSkeleton(
    settings: AppSettings,
    tvProfile: Boolean,
) {
    val landscapeLayout = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(2) {
            StoreRailSectionSkeleton(
                expressiveUi = settings.expressiveUi,
                tvProfile = tvProfile,
                landscapeLayout = landscapeLayout,
                cardScale = settings.posterSizeScale,
            )
        }
    }
}

@Composable
private fun StoreRailSectionSkeleton(
    expressiveUi: Boolean,
    tvProfile: Boolean,
    landscapeLayout: Boolean,
    cardScale: Float,
) {
    val spacing = 10.dp
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SkeletonLine(widthFraction = 0.34f, height = 15.dp)
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .clipToBounds(),
        ) {
            val baseCardWidth = storeRailCardWidth(tvProfile, landscapeLayout)
            val visibleCount = storeRailVisibleCardCount(
                availableWidthDp = maxWidth.value,
                baseCardWidthDp = baseCardWidth.value,
                spacingDp = spacing.value,
                cardScale = cardScale,
            )
            val fittedCardWidth = ((maxWidth.value - spacing.value * (visibleCount - 1)) / visibleCount)
                .coerceAtLeast(1f)
                .dp
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing),
            ) {
                repeat(visibleCount) {
                    StoreRailGameCardSkeleton(
                        width = fittedCardWidth,
                        expressiveUi = expressiveUi,
                        portraitCard = !tvProfile,
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreRailGameCardSkeleton(
    width: Dp,
    expressiveUi: Boolean,
    portraitCard: Boolean,
) {
    val shape = RoundedCornerShape(if (expressiveUi) 12.dp else 8.dp)
    Surface(
        modifier = Modifier
            .width(width)
            .aspectRatio(if (portraitCard) GAME_BOX_ART_ASPECT_RATIO else 1f)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape),
        shape = shape,
        color = Color.Black,
        tonalElevation = 0.dp,
        shadowElevation = 1.dp,
    ) {
        Box(Modifier.fillMaxSize().clip(shape)) {
            LoadingShimmer(Modifier.fillMaxSize())
            SkeletonCircle(
                size = 44.dp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp),
            )
            SkeletonCircle(
                size = 44.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp),
            )
        }
    }
}

/** Mirrors [GameCard]'s layout exactly, so nothing shifts when real content replaces it. */
@Composable
private fun GameCardSkeleton(
    squareCard: Boolean,
    thumbnailPlayOverlay: Boolean,
    showStoreLabels: Boolean,
    showCardTitles: Boolean,
) {
    val cardShape = RoundedCornerShape(OpenNowRadius.md)
    Column(Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (squareCard) Modifier.aspectRatio(1f)
                    else Modifier.aspectRatio(GAME_BOX_ART_ASPECT_RATIO),
                ),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f)),
            shape = cardShape,
        ) {
            Box(Modifier.fillMaxSize()) {
                LoadingShimmer(Modifier.fillMaxSize())
                if (thumbnailPlayOverlay) {
                    SkeletonCircle(
                        size = 34.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                    )
                    SkeletonCircle(
                        size = 34.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                    )
                }
            }
        }
        if (showCardTitles || showStoreLabels) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = OpenNowSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (showCardTitles) {
                    SkeletonLine(widthFraction = 0.86f)
                    SkeletonLine(widthFraction = 0.52f)
                }
                if (showStoreLabels) {
                    SkeletonLine(widthFraction = 0.4f)
                }
            }
        }
    }
}

@Composable
private fun SkeletonLine(widthFraction: Float, height: Dp = 9.dp) {
    LoadingShimmer(
        Modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .clip(RoundedCornerShape(999.dp)),
    )
}

@Composable
private fun SkeletonCircle(size: Dp, modifier: Modifier = Modifier) {
    LoadingShimmer(
        modifier
            .size(size)
            .clip(CircleShape),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SwipeToRefreshContainer(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showRefreshIndicator: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        Box(modifier) {
            content()
        }
        return
    }
    val pullRefreshState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = pullRefreshState,
        indicator = {
            if (showRefreshIndicator) {
                PullToRefreshDefaults.Indicator(
                    state = pullRefreshState,
                    isRefreshing = refreshing,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        },
    ) {
        content()
    }
}

@Composable
private fun GameGrid(
    games: List<GameInfo>,
    favoriteIds: List<String>,
    settings: AppSettings,
    tvProfile: Boolean,
    onSelect: (GameInfo) -> Unit,
    onFavorite: (String) -> Unit,
    onPlay: (GameInfo) -> Unit,
    onChooseStore: (GameInfo) -> Unit,
    modifier: Modifier = Modifier,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState = rememberLazyGridState(),
    emptyContent: (@Composable () -> Unit)? = null,
) {
    if (games.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (emptyContent != null) {
                emptyContent()
            } else {
                Text(stringResource(R.string.no_games_loaded), color = TextMuted)
            }
        }
        return
    }
    val scale = settings.posterSizeScale.coerceIn(MIN_GAME_CARD_SCALE, MAX_GAME_CARD_SCALE)
    val compact = settings.compactGameCards
    val favoriteSet = remember(favoriteIds) { favoriteIds.toSet() }
    val landscapeLayout = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val physicalControllerConnected = rememberPhysicalControllerConnected(enabled = landscapeLayout && !tvProfile)
    val controllerActionMode = landscapeLayout && !tvProfile && physicalControllerConnected
    BoxWithConstraints(modifier.fillMaxSize()) {
        val gridSpec = gameGridSpec(maxWidth, compact, landscapeLayout, settings, handheldLayout = !tvProfile)
        CatalogFocusScope {
            LazyVerticalGrid(
                modifier = Modifier.fillMaxSize(),
                state = gridState,
                columns = gridSpec.cells,
                contentPadding = gridSpec.contentPadding,
                horizontalArrangement = Arrangement.spacedBy(gridSpec.horizontalSpacing),
                verticalArrangement = Arrangement.spacedBy(gridSpec.verticalSpacing),
            ) {
                gridItems(games, key = { it.id }) { game ->
                    GameCard(
                        game = game,
                        favorite = game.id in favoriteSet,
                        tvProfile = tvProfile,
                        expressiveUi = settings.expressiveUi,
                        controllerBackgroundAnimations = settings.controllerBackgroundAnimations,
                        showGameStoreLabels = shouldShowGameStoreLabels(
                            tvProfile = tvProfile,
                            enabled = settings.showGameStoreLabels,
                        ),
                        showCardTitles = shouldShowCatalogCardTitles(
                            tvProfile = tvProfile,
                            enabled = settings.showCardTitles,
                        ),
                        squareCard = gridSpec.squareCards,
                        thumbnailPlayOverlay = !tvProfile,
                        controllerActionMode = controllerActionMode,
                        onSelect = onSelect,
                        onFavorite = onFavorite,
                        onPlay = onPlay,
                        onChooseStore = onChooseStore,
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreGameGrid(
    games: List<GameInfo>,
    favoriteIds: List<String>,
    settings: AppSettings,
    tvProfile: Boolean,
    state: OpenNowUiState,
    onSelect: (GameInfo) -> Unit,
    onFavorite: (String) -> Unit,
    onPlay: (GameInfo) -> Unit,
    onChooseStore: (GameInfo) -> Unit,
    onSortChange: (String) -> Unit,
    onFilterToggle: (String) -> Unit,
    onClearSearch: () -> Unit,
    onClearFilters: () -> Unit,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    showToolbar: Boolean = true,
    modifier: Modifier = Modifier,
) {
    if (games.isEmpty()) {
        Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StoreScrollableControls(state, onSortChange, onFilterToggle, showToolbar = showToolbar)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val hasSearch = state.catalogSearch.isNotBlank()
                val hasFilters = state.catalogFilterIds.isNotEmpty()
                if (hasSearch || hasFilters) {
                    SearchEmptyState(
                        title = stringResource(R.string.store_empty_search_title),
                        message = when {
                            hasSearch && hasFilters -> stringResource(R.string.store_empty_search_filters_body)
                            hasSearch -> stringResource(R.string.store_empty_search_body)
                            else -> stringResource(R.string.store_empty_filters_body)
                        },
                        onClearSearch = if (hasSearch) onClearSearch else null,
                        onClearFilters = if (hasFilters) onClearFilters else null,
                    )
                } else {
                    Text(stringResource(R.string.no_games_loaded), color = TextMuted)
                }
            }
        }
        return
    }
    val scale = settings.posterSizeScale.coerceIn(MIN_GAME_CARD_SCALE, MAX_GAME_CARD_SCALE)
    val compact = settings.compactGameCards
    val favoriteSet = remember(favoriteIds) { favoriteIds.toSet() }
    val landscapeLayout = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val physicalControllerConnected = rememberPhysicalControllerConnected(enabled = landscapeLayout && !tvProfile)
    val controllerActionMode = landscapeLayout && !tvProfile && physicalControllerConnected
    val showControlsHeader = showToolbar || state.catalogFilterIds.isNotEmpty() || !state.error.isNullOrBlank()
    BoxWithConstraints(modifier.fillMaxSize()) {
        val gridSpec = gameGridSpec(maxWidth, compact, landscapeLayout, settings, handheldLayout = !tvProfile)
        CatalogFocusScope {
            LazyVerticalGrid(
                modifier = Modifier.fillMaxSize(),
                state = gridState,
                columns = gridSpec.cells,
                contentPadding = gridSpec.contentPadding,
                horizontalArrangement = Arrangement.spacedBy(gridSpec.horizontalSpacing),
                verticalArrangement = Arrangement.spacedBy(gridSpec.verticalSpacing),
            ) {
                // NanaPlay 1.0.25: branded identity header — the phase-1 differentiator
                // from upstream OpenNOW. Hidden while searching so results stay clean.
                if (state.catalogSearch.isBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        NanaPlayHomeHeader(
                            gameCount = games.size,
                            favoriteCount = favoriteIds.size,
                            modifier = Modifier.padding(bottom = 2.dp),
                        )
                    }
                }
                if (showControlsHeader) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        StoreScrollableControls(state, onSortChange, onFilterToggle, showToolbar = showToolbar)
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    StoreStartRails(
                        games = games,
                        libraryGames = state.libraryGames,
                        favoriteIds = favoriteIds,
                        queuedGameKeys = state.queuedGameKeys,
                        settings = settings,
                        tvProfile = tvProfile,
                        controllerActionMode = controllerActionMode,
                        onSelect = onSelect,
                        onFavorite = onFavorite,
                        onPlay = onPlay,
                        onChooseStore = onChooseStore,
                    )
                }
                if (games.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SectionHeader(
                            title = stringResource(R.string.store_recommendations),
                            modifier = Modifier.padding(top = OpenNowSpacing.lg, bottom = OpenNowSpacing.sm),
                        )
                    }
                }
                gridItems(games, key = { it.id }) { game ->
                    GameCard(
                        game = game,
                        favorite = game.id in favoriteSet,
                        tvProfile = tvProfile,
                        expressiveUi = settings.expressiveUi,
                        controllerBackgroundAnimations = settings.controllerBackgroundAnimations,
                        showGameStoreLabels = shouldShowGameStoreLabels(
                            tvProfile = tvProfile,
                            enabled = settings.showGameStoreLabels,
                        ),
                        showCardTitles = shouldShowCatalogCardTitles(
                            tvProfile = tvProfile,
                            enabled = settings.showCardTitles,
                        ),
                        squareCard = gridSpec.squareCards,
                        thumbnailPlayOverlay = !tvProfile,
                        controllerActionMode = controllerActionMode,
                        onSelect = onSelect,
                        onFavorite = onFavorite,
                        onPlay = onPlay,
                        onChooseStore = onChooseStore,
                    )
                }
            }
        }
    }
}

/**
 * NanaPlay 1.0.25 — branded home header. This is the phase-1 visual differentiator
 * from upstream OpenNOW: an electric-blue identity banner with the NanaPlay wordmark,
 * library stats and a tagline, sitting above the game grid. Purely presentational —
 * search, sort, filter and grid behaviour are untouched.
 */
@Composable
private fun NanaPlayHomeHeader(
    gameCount: Int,
    favoriteCount: Int,
    modifier: Modifier = Modifier,
) {
    // 1.0.49: Neon-Noir restyle — deep navy base with cyan/violet aurora accents
    // (was electric-blue gradient)
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xff0a0f1e),
                        Color(0xff111832),
                        Color(0xff1a2340),
                    ),
                    start = Offset.Zero,
                    end = Offset.Infinite,
                ),
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    colors = listOf(
                        OpenNowPalette.AccentDefault.copy(alpha = 0.5f),
                        OpenNowPalette.AccentViolet.copy(alpha = 0.3f),
                    ),
                ),
                RoundedCornerShape(20.dp),
            )
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        // Subtle decorative glow circle, top-right.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 28.dp, y = (-34).dp)
                .size(120.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f)),
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "NanaPlay",
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
                maxLines = 1,
            )
            Text(
                stringResource(R.string.osd_tagline),
                color = Color.White.copy(alpha = 0.82f),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NanaPlayHeaderChip("$gameCount games")
                if (favoriteCount > 0) {
                    NanaPlayHeaderChip("$favoriteCount favorites")
                }
            }
        }
    }
}

@Composable
private fun NanaPlayHeaderChip(label: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color.White.copy(alpha = 0.16f),
        tonalElevation = 0.dp,
    ) {
        Text(
            label,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun StoreStartRails(
    games: List<GameInfo>,
    libraryGames: List<GameInfo>,
    favoriteIds: List<String>,
    queuedGameKeys: List<String>,
    settings: AppSettings,
    tvProfile: Boolean,
    controllerActionMode: Boolean,
    onSelect: (GameInfo) -> Unit,
    onFavorite: (String) -> Unit,
    onPlay: (GameInfo) -> Unit,
    onChooseStore: (GameInfo) -> Unit,
) {
    val startRails = remember(games, libraryGames, favoriteIds, queuedGameKeys) {
        storeStartRailGroups(games, libraryGames, favoriteIds, queuedGameKeys)
    }
    val featured = remember(games, startRails) {
        val comingNext = comingNextStoreGames(games = games, excludedGames = startRails.allGames)
            .take(HERO_CAROUSEL_PAGE_LIMIT)
        // PS5-style: hero must always show. Fall back through available games.
        if (comingNext.isNotEmpty()) comingNext
        else (startRails.continuePlaying + startRails.inQueue + startRails.favorites + games)
            .distinctBy { it.id }
            .take(HERO_CAROUSEL_PAGE_LIMIT)
    }
    if (startRails.isEmpty && featured.isEmpty()) return
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(OpenNowSpacing.lg),
    ) {
        // The hero leads, then the rails — the catalog opens on one thing worth looking at rather
        // than on three equally-weighted horizontal strips.
        if (featured.isNotEmpty()) {
            StoreComingNextCarousel(
                title = stringResource(R.string.store_coming_next),
                games = featured,
                favoriteIds = favoriteIds,
                settings = settings,
                tvProfile = tvProfile,
                controllerActionMode = controllerActionMode,
                onSelect = onSelect,
                onFavorite = onFavorite,
                onPlay = onPlay,
                onChooseStore = onChooseStore,
            )
        }
        StoreStartRail(R.string.store_continue_playing, startRails.continuePlaying, favoriteIds, settings, tvProfile, controllerActionMode, onSelect, onFavorite, onPlay, onChooseStore)
        StoreStartRail(R.string.store_in_queue, startRails.inQueue, favoriteIds, settings, tvProfile, controllerActionMode, onSelect, onFavorite, onPlay, onChooseStore)
        StoreStartRail(R.string.store_favorites, startRails.favorites, favoriteIds, settings, tvProfile, controllerActionMode, onSelect, onFavorite, onPlay, onChooseStore)
    }
}

/** Small wrapper so the three start rails don't repeat an eleven-argument call three times. */
@Composable
private fun StoreStartRail(
    @StringRes titleRes: Int,
    games: List<GameInfo>,
    favoriteIds: List<String>,
    settings: AppSettings,
    tvProfile: Boolean,
    controllerActionMode: Boolean,
    onSelect: (GameInfo) -> Unit,
    onFavorite: (String) -> Unit,
    onPlay: (GameInfo) -> Unit,
    onChooseStore: (GameInfo) -> Unit,
) {
    if (games.isEmpty()) return
    StoreRailSection(
        title = stringResource(titleRes),
        games = games,
        favoriteIds = favoriteIds,
        settings = settings,
        tvProfile = tvProfile,
        controllerActionMode = controllerActionMode,
        onSelect = onSelect,
        onFavorite = onFavorite,
        onPlay = onPlay,
        onChooseStore = onChooseStore,
    )
}

/**
 * The one heading treatment used by every catalog section — rails, the hero, and the
 * recommendations grid — so a section title looks the same wherever it appears. Previously each
 * of those sites styled its own `Text` and they had drifted apart.
 */
@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = TextPrimary,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    color = TextMuted,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StoreComingNextCarousel(
    title: String,
    games: List<GameInfo>,
    favoriteIds: List<String>,
    settings: AppSettings,
    tvProfile: Boolean,
    controllerActionMode: Boolean,
    onSelect: (GameInfo) -> Unit,
    onFavorite: (String) -> Unit,
    onPlay: (GameInfo) -> Unit,
    onChooseStore: (GameInfo) -> Unit,
) {
    if (games.isEmpty()) return
    val context = LocalContext.current
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var page by remember(games) { mutableIntStateOf(0) }
    var focused by remember { mutableStateOf(false) }
    val enhancedControllerFocus = shouldShowEnhancedControllerFocus(
        focused = focused,
        tvProfile = tvProfile,
        controllerActionMode = controllerActionMode,
    )
    val reduceMotion = LocalReduceMotion.current
    LaunchedEffect(games, page, focused, reduceMotion) {
        // Never auto-advance under the reader's hands: not while focused, and not at all when the
        // user has asked for reduced motion.
        if (games.size > 1 && !focused && !reduceMotion) {
            delay(HERO_CAROUSEL_ADVANCE_MS)
            page = (page + 1) % games.size
        }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(OpenNowSpacing.md),
    ) {
        SectionHeader(
            title = title,
            subtitle = stringResource(R.string.store_coming_next_subtitle),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                games.forEachIndexed { index, _ ->
                    Box(
                        Modifier
                            .width(if (index == page) 22.dp else 7.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(if (index == page) MaterialTheme.colorScheme.primary else TextMuted.copy(alpha = 0.32f)),
                    )
                }
            }
        }
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                fadeIn(tween(if (reduceMotion) 0 else OpenNowMotion.DurationStandard)) togetherWith
                    fadeOut(tween(if (reduceMotion) 0 else OpenNowMotion.DurationFast))
            },
            label = "coming-next-carousel",
        ) { targetPage ->
            val featured = games[targetPage.coerceIn(games.indices)]
            val shape = RoundedCornerShape(if (settings.expressiveUi) 24.dp else 16.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    // Aspect ratio rather than a fixed height, so the hero scales with the screen
                    // instead of dominating a small phone and looking stunted on a tablet.
                    .aspectRatio(heroAspectRatio(tvProfile, landscape))
                    .onFocusChanged { focused = it.isFocused || it.hasFocus }
                    .border(
                        width = if (focused) 3.dp else 1.dp,
                        color = when {
                            enhancedControllerFocus -> Color.Transparent
                            focused -> Color.White
                            else -> Color.White.copy(alpha = 0.08f)
                        },
                        shape = shape,
                    )
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyUp) return@onPreviewKeyEvent false
                        when {
                            controllerActionMode && event.key == Key.DirectionLeft && games.size > 1 -> {
                                page = (page - 1 + games.size) % games.size
                                true
                            }
                            controllerActionMode && event.key == Key.DirectionRight && games.size > 1 -> {
                                page = (page + 1) % games.size
                                true
                            }
                            !tvProfile && controllerActionMode && handleCatalogControllerAction(
                                event = event,
                                onFavorite = { onFavorite(featured.id) },
                                onPlay = { onPlay(featured) },
                            ) -> true
                            isTvActivateKey(event) -> {
                                onSelect(featured)
                                true
                            }
                            else -> false
                        }
                    }
                    .focusable()
                    .combinedClickable(
                        onClick = { onSelect(featured) },
                        onLongClick = { onChooseStore(featured) },
                        onLongClickLabel = stringResource(R.string.store_selector_play_long_press),
                    ),
                shape = shape,
                color = Panel,
                tonalElevation = if (focused) 5.dp else 0.dp,
                shadowElevation = if (focused) 9.dp else 1.dp,
            ) {
                Box(Modifier.fillMaxSize()) {
                    UrlImage(gameHeroImageUrl(context, featured), Modifier.fillMaxSize(), thumbnailSize = 1080)
                    // Horizontal scrim carries the title block; the vertical one settles the art
                    // into the surface below so the hero reads as part of the page, not a sticker.
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Black.copy(alpha = 0.88f), Color.Black.copy(alpha = 0.3f), Color.Transparent),
                                ),
                            ),
                    )
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0.45f to Color.Transparent,
                                    1f to Background.copy(alpha = 0.85f),
                                ),
                            ),
                    )
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(0.66f)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            featured.title,
                            color = Color.White,
                            style = when {
                                // Across a room the hero title is the only thing readable at a
                                // glance, so TV gets the display scale.
                                tvProfile -> MaterialTheme.typography.displaySmall
                                landscape -> MaterialTheme.typography.headlineSmall
                                else -> MaterialTheme.typography.headlineMedium
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            listOfNotNull(featured.publisherName, displayStoresForGame(featured).takeIf { it.isNotBlank() })
                                .distinct()
                                .joinToString("  •  "),
                            color = Color.White.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        // PS5-style play pill on the hero for quick launch.
                        if (shouldShowCatalogCardActions(tvProfile, controllerActionMode)) {
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = { onPlay(featured) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OpenNowPalette.AccentDefault,
                                    contentColor = Color.White,
                                ),
                                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    stringResource(R.string.action_play),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    if (shouldShowCatalogCardActions(tvProfile, controllerActionMode)) {
                        ThumbnailPlayButton(
                            onClick = { onPlay(featured) },
                            onLongClick = { onChooseStore(featured) },
                            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                            buttonSize = 50.dp,
                        )
                        FavoriteIconButton(
                            favorite = featured.id in favoriteIds,
                            onClick = { onFavorite(featured.id) },
                            modifier = Modifier.align(Alignment.TopEnd).padding(14.dp),
                            size = 38.dp,
                        )
                    }
                    ControllerFocusFrame(
                        visible = enhancedControllerFocus,
                        animate = settings.controllerBackgroundAnimations,
                        cornerRadius = if (settings.expressiveUi) 24.dp else 16.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreRailSection(
    title: String,
    games: List<GameInfo>,
    favoriteIds: List<String>,
    settings: AppSettings,
    tvProfile: Boolean,
    controllerActionMode: Boolean,
    onSelect: (GameInfo) -> Unit,
    onFavorite: (String) -> Unit,
    onPlay: (GameInfo) -> Unit,
    onChooseStore: (GameInfo) -> Unit,
) {
    val landscapeLayout = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val favoriteSet = remember(favoriteIds) { favoriteIds.toSet() }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(OpenNowSpacing.sm)) {
        SectionHeader(title = title)
        // The row breaks out of the grid's edge padding and re-applies it as content padding, so
        // cards scroll all the way under the screen edge instead of stopping short of it. The
        // header stays aligned to the content because the bleed is only on the row.
        BoxWithConstraints(Modifier.horizontalBleed(OpenNowSpacing.ScreenEdge)) {
            val spacing = OpenNowSpacing.md
            val baseCardWidth = storeRailCardWidth(tvProfile, landscapeLayout)
            val contentInset = OpenNowSpacing.ScreenEdge
            val visibleCount = storeRailVisibleCardCount(
                availableWidthDp = maxWidth.value - contentInset.value * 2f,
                baseCardWidthDp = baseCardWidth.value,
                spacingDp = spacing.value,
                cardScale = settings.posterSizeScale,
            )
            // Leave a sliver of the next card showing — the standard cue that a row keeps going.
            val cardWidth = ((maxWidth.value - contentInset.value * 2f - spacing.value * visibleCount) /
                (visibleCount + PEEK_CARD_FRACTION))
                .coerceAtLeast(1f)
                .dp
            CatalogFocusScope {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                    contentPadding = PaddingValues(horizontal = contentInset),
                ) {
                    items(games, key = { storeRailGameKey(it) }) { game ->
                        StoreRailGameCard(
                            game = game,
                            favorite = game.id in favoriteSet,
                            tvProfile = tvProfile,
                            expressiveUi = settings.expressiveUi,
                            controllerBackgroundAnimations = settings.controllerBackgroundAnimations,
                            width = cardWidth,
                            controllerActionMode = controllerActionMode,
                            onSelect = onSelect,
                            onFavorite = onFavorite,
                            onPlay = onPlay,
                            onChooseStore = onChooseStore,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StoreRailGameCard(
    game: GameInfo,
    favorite: Boolean,
    tvProfile: Boolean,
    expressiveUi: Boolean,
    controllerBackgroundAnimations: Boolean,
    width: Dp,
    controllerActionMode: Boolean,
    onSelect: (GameInfo) -> Unit,
    onFavorite: (String) -> Unit,
    onPlay: (GameInfo) -> Unit,
    onChooseStore: (GameInfo) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(if (expressiveUi) OpenNowRadius.md else OpenNowRadius.sm)
    val actionButtonSize = 34.dp
    val enhancedControllerFocus = shouldShowEnhancedControllerFocus(
        focused = focused,
        tvProfile = tvProfile,
        controllerActionMode = controllerActionMode,
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val reduceMotion = LocalReduceMotion.current
    val cardScale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.965f
            focused || hovered -> if (tvProfile) 1.08f else 1.035f
            else -> 1f
        },
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else OpenNowMotion.DurationStandard,
            easing = OpenNowMotion.EasingStandard,
        ),
        label = "rail-card-scale",
    )
    val dimAlpha = rememberCatalogCardAlpha(focused = focused, tvProfile = tvProfile)
    Surface(
        modifier = Modifier
            .width(width)
            .aspectRatio(if (tvProfile) 1f else GAME_BOX_ART_ASPECT_RATIO)
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
                alpha = dimAlpha
            }
            .semantics(mergeDescendants = true) {
                contentDescription = game.title
                role = Role.Button
            }
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .border(
                width = if (focused) 3.dp else 1.dp,
                color = when {
                    enhancedControllerFocus -> Color.Transparent
                    focused -> MaterialTheme.colorScheme.primary
                    else -> Color.White.copy(alpha = 0.08f)
                },
                shape = shape,
            )
            .onPreviewKeyEvent { event ->
                when {
                    !tvProfile && controllerActionMode && handleCatalogControllerAction(
                        event = event,
                        onFavorite = { onFavorite(game.id) },
                        onPlay = { onPlay(game) },
                    ) -> true
                    isTvActivateKey(event) -> {
                        onSelect(game)
                        true
                    }
                    else -> handleDpadFocusMove(event, focusManager)
                }
            }
            .focusable(interactionSource = interaction)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = { onSelect(game) },
                onLongClick = { onChooseStore(game) },
                onLongClickLabel = stringResource(R.string.store_selector_play_long_press),
            ),
        shape = shape,
        color = OpenNowPalette.ImagePlaceholder,
        tonalElevation = if (focused) 4.dp else 0.dp,
        shadowElevation = if (focused) 8.dp else 1.dp,
    ) {
        Box(Modifier.fillMaxSize().clip(shape)) {
            UrlImage(
                catalogCardImageUrl(game, tvProfile),
                Modifier.fillMaxSize(),
                // Crop everywhere — see the note in GameCard.
                contentScale = ContentScale.Crop,
                // Rail cards are small: decode thumbnails so flinging stays smooth.
                thumbnailSize = if (tvProfile) null else 320,
            )
            if (shouldOverlayCatalogCardTitle(tvProfile)) {
                GameCardTitleOverlay(game.title)
            }
            if (shouldShowCatalogCardActions(tvProfile, controllerActionMode)) {
                ThumbnailPlayButton(
                    onClick = { onPlay(game) },
                    onLongClick = { onChooseStore(game) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    buttonSize = actionButtonSize,
                )
                FavoriteIconButton(
                    favorite = favorite,
                    onClick = { onFavorite(game.id) },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    size = actionButtonSize,
                )
            }
            ControllerFocusFrame(
                visible = enhancedControllerFocus,
                animate = controllerBackgroundAnimations,
                cornerRadius = if (expressiveUi) 12.dp else 8.dp,
            )
        }
    }
}

/**
 * The three rails that open the store, kept distinct.
 *
 * These used to be flattened into one "Jump back in" rail of `queued + favorites + recent + owned`
 * capped at 14 items — which meant genuinely recently-played games sat third in priority and were
 * routinely pushed off-screen by favourites, and the tail was padded with owned games the user had
 * never launched. Owned games are the Library tab's job, so they are dropped here entirely.
 */
internal data class StoreStartRailGroups(
    val continuePlaying: List<GameInfo>,
    val inQueue: List<GameInfo>,
    val favorites: List<GameInfo>,
) {
    val allGames: List<GameInfo> get() = continuePlaying + inQueue + favorites
    val isEmpty: Boolean get() = continuePlaying.isEmpty() && inQueue.isEmpty() && favorites.isEmpty()
}

internal fun storeStartRailGroups(
    games: List<GameInfo>,
    libraryGames: List<GameInfo>,
    favoriteIds: List<String>,
    queuedGameKeys: List<String>,
): StoreStartRailGroups {
    val favoriteSet = favoriteIds.toSet()
    val combined = distinctStoreGames(libraryGames + games)
    val byKey = combined.associateBy(::storeRailGameKey)

    val continuePlaying = combined
        .filter { it.recentPlaySortKey() != null }
        .sortedByDescending { it.recentPlaySortKey() }
        .take(CONTINUE_PLAYING_RAIL_LIMIT)
    val continueKeys = continuePlaying.map(::storeRailGameKey).toSet()

    val inQueue = queuedGameKeys
        .mapNotNull(byKey::get)
        .filterNot { storeRailGameKey(it) in continueKeys }
        .take(STORE_RAIL_GAME_LIMIT)
    val shownKeys = continueKeys + inQueue.map(::storeRailGameKey)

    // Favourites already visible above would just be a second sighting of the same card.
    val favorites = combined
        .filter { it.id in favoriteSet }
        .filterNot { storeRailGameKey(it) in shownKeys }
        .take(STORE_RAIL_GAME_LIMIT)

    return StoreStartRailGroups(continuePlaying, inQueue, favorites)
}

internal fun comingNextStoreGames(
    games: List<GameInfo>,
    excludedGames: List<GameInfo>,
): List<GameInfo> {
    val excludedKeys = excludedGames.map(::storeRailGameKey).toSet()
    return distinctStoreGames(games)
        .filterNot { storeRailGameKey(it) in excludedKeys }
        .filter(GameInfo::isNewOrUpdatedCatalogSection)
        .take(STORE_RAIL_GAME_LIMIT)
}

private fun GameInfo.isNewOrUpdatedCatalogSection(): Boolean {
    val section = catalogSectionTitle?.lowercase(Locale.US)?.trim().orEmpty()
    return section.contains("new") ||
        section.contains("recent") ||
        section.contains("updated") ||
        section.contains("just added")
}

private fun GameInfo.recentPlaySortKey(): String? =
    listOfNotNull(
        lastPlayed?.takeIf { it.isNotBlank() },
        variants.mapNotNull { it.lastPlayedDate?.takeIf(String::isNotBlank) }.maxOrNull(),
    ).maxOrNull()

private fun distinctStoreGames(games: List<GameInfo>): List<GameInfo> {
    val byKey = linkedMapOf<String, GameInfo>()
    games.forEach { game ->
        byKey.putIfAbsent(storeRailGameKey(game), game)
    }
    return byKey.values.toList()
}

private fun storeRailGameKey(game: GameInfo): String =
    gameTrackingKey(game)

private const val STORE_RAIL_GAME_LIMIT = 14

/** Recently-played is a short list by nature — padding it out defeats the point of the rail. */
private const val CONTINUE_PLAYING_RAIL_LIMIT = 12

/** Five hero pages, five indicator pills. Fourteen was a rash of dots. */
private const val HERO_CAROUSEL_PAGE_LIMIT = 5

private const val HERO_CAROUSEL_ADVANCE_MS = 6_000L

/**
 * Wider on surfaces that are already wide, so the hero stays a banner rather than becoming a wall.
 */
private fun heroAspectRatio(tvProfile: Boolean, landscape: Boolean): Float = when {
    tvProfile -> 16f / 6f
    landscape -> 16f / 5f
    // Taller on portrait phones for a more cinematic PS5-style hero.
    else -> 16f / 8f
}
private const val GAME_BOX_ART_ASPECT_RATIO = 628f / 888f

internal fun shouldShowEnhancedControllerFocus(
    focused: Boolean,
    tvProfile: Boolean,
    controllerActionMode: Boolean,
): Boolean = focused && (tvProfile || controllerActionMode)

internal fun shouldInitiallyFocusGameDetailsPlay(tvProfile: Boolean): Boolean = tvProfile

internal fun controllerFocusPulseStrokeWidthDp(progress: Float): Float =
    4f + (9f * progress.coerceIn(0f, 1f))

internal fun controllerFocusPulseAlpha(progress: Float): Float {
    val remaining = 1f - progress.coerceIn(0f, 1f)
    return 0.58f * remaining * remaining
}

private data class GameGridSpec(
    val cells: GridCells,
    /** Only used to size skeleton placeholder runs; the real column count is the grid's to decide. */
    val estimatedColumns: Int,
    val horizontalSpacing: Dp,
    val verticalSpacing: Dp,
    val contentPadding: PaddingValues,
    val squareCards: Boolean,
)

/** How much of the next card stays visible past the last fully-visible one. */
private const val PEEK_CARD_FRACTION = 0.28f

/**
 * Number of catalog cards currently holding focus inside the surrounding grid or rail. A count
 * rather than a flag so that handing focus from one card to its neighbour — where the old card
 * reports losing focus in the same frame the new one reports gaining it — never dips to "nothing
 * is focused" and flickers the dim.
 */
private val LocalCatalogFocusCount = compositionLocalOf<MutableIntState?> { null }

/**
 * Scopes the focus count to one grid or one rail, so focusing a card in the grid doesn't dim the
 * rails above it.
 */
@Composable
private fun CatalogFocusScope(content: @Composable () -> Unit) {
    val count = remember { mutableIntStateOf(0) }
    CompositionLocalProvider(LocalCatalogFocusCount provides count, content = content)
}

/** Alpha applied to unfocused cards while a sibling is focused. TV only. */
private const val TV_UNFOCUSED_CARD_ALPHA = 0.55f

/**
 * Registers this card's focus in the surrounding [CatalogFocusScope] and returns the alpha it
 * should draw at. Dimming the neighbours is what makes the focus cursor readable from across a
 * room — on TV a border and a scale change alone still leave a wall of equally bright artwork.
 */
@Composable
private fun rememberCatalogCardAlpha(focused: Boolean, tvProfile: Boolean): Float {
    val count = LocalCatalogFocusCount.current
    DisposableEffect(focused, count) {
        if (focused) count?.intValue = (count?.intValue ?: 0) + 1
        onDispose {
            if (focused) count?.intValue = ((count?.intValue ?: 1) - 1).coerceAtLeast(0)
        }
    }
    if (!tvProfile) return 1f
    val anyFocused = (count?.intValue ?: 0) > 0
    val target = if (anyFocused && !focused) TV_UNFOCUSED_CARD_ALPHA else 1f
    val reduceMotion = LocalReduceMotion.current
    val alpha by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else OpenNowMotion.DurationStandard,
            easing = OpenNowMotion.EasingStandard,
        ),
        label = "catalog-card-dim",
    )
    return alpha
}

/**
 * Lets a child extend [bleed] past its parent's bounds on both sides without reporting the extra
 * width upward — the standard way to make a horizontally scrolling row run edge to edge inside a
 * padded container.
 */
private fun Modifier.horizontalBleed(bleed: Dp): Modifier = this.layout { measurable, constraints ->
    val extra = bleed.roundToPx() * 2
    val placeable = measurable.measure(
        constraints.copy(
            maxWidth = if (constraints.hasBoundedWidth) constraints.maxWidth + extra else constraints.maxWidth,
        ),
    )
    val reportedWidth = (placeable.width - extra).coerceAtLeast(0)
    layout(reportedWidth, placeable.height) {
        placeable.place(-bleed.roundToPx(), 0)
    }
}

private fun storeRailCardWidth(tvProfile: Boolean, landscapeLayout: Boolean): Dp =
    when {
        tvProfile -> 158.dp
        landscapeLayout -> 146.dp
        else -> 142.dp
    }

@Composable
private fun BoxScope.ControllerFocusFrame(
    visible: Boolean,
    animate: Boolean,
    cornerRadius: Dp,
) {
    if (!visible) return
    val accent = MaterialTheme.colorScheme.primary
    if (animate) {
        val transition = rememberInfiniteTransition(label = "controller-focus-pulse")
        val pulseProgress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "controller-focus-pulse-progress",
        )
        ControllerFocusFrameCanvas(
            accent = accent,
            cornerRadius = cornerRadius,
            pulseProgress = pulseProgress,
        )
    } else {
        ControllerFocusFrameCanvas(
            accent = accent,
            cornerRadius = cornerRadius,
            pulseProgress = null,
        )
    }
}

@Composable
private fun BoxScope.ControllerFocusFrameCanvas(
    accent: Color,
    cornerRadius: Dp,
    pulseProgress: Float?,
) {
    Canvas(Modifier.matchParentSize().padding(2.dp)) {
        val outerRadius = (cornerRadius - 2.dp).toPx().coerceAtLeast(0f)

        // Keep every animated pixel on the card edge. The pulse expands by
        // widening the outer stroke and fading; it never creates an inner box.
        drawRoundRect(
            color = accent.copy(alpha = 0.18f),
            cornerRadius = CornerRadius(outerRadius, outerRadius),
            style = Stroke(width = 8.dp.toPx()),
        )
        pulseProgress?.let { progress ->
            drawRoundRect(
                color = accent.copy(alpha = controllerFocusPulseAlpha(progress)),
                cornerRadius = CornerRadius(outerRadius, outerRadius),
                style = Stroke(width = controllerFocusPulseStrokeWidthDp(progress).dp.toPx()),
            )
        }
        drawRoundRect(
            color = Color.White.copy(alpha = 0.96f),
            cornerRadius = CornerRadius(outerRadius, outerRadius),
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}

/**
 * Cell widths the grid aims for at `posterSizeScale == 1`. These are minimums fed to
 * [GridCells.Adaptive], not column counts: the grid fits as many as will hold and shares the
 * remainder out evenly.
 *
 * The previous implementation picked a column count from a table of hardcoded dp breakpoints, so a
 * 360dp budget phone and a 411dp Pixel both got exactly 3 columns — cards ended up 15% wider on one
 * than the other, and gutters never adapted at all. Foldables, tablets, DeX and split-screen were
 * all served by the same four buckets.
 */
private val GRID_CELL_WIDTH_PORTRAIT = 96.dp
private val GRID_CELL_WIDTH_LANDSCAPE = 112.dp
private val GRID_CELL_WIDTH_TV = 158.dp

/** Compact mode shrinks the target cell rather than switching to a separate size table. */
private const val COMPACT_CELL_WIDTH_FACTOR = 0.88f

private fun gameGridSpec(
    maxWidth: androidx.compose.ui.unit.Dp,
    compact: Boolean,
    landscapeLayout: Boolean,
    settings: AppSettings,
    handheldLayout: Boolean,
): GameGridSpec {
    val horizontalSpacing = if (compact) OpenNowSpacing.sm else OpenNowSpacing.GridGutter
    val verticalSpacing = if (compact) OpenNowSpacing.md else OpenNowSpacing.GridRowGap
    val horizontalPadding = OpenNowSpacing.ScreenEdge

    val baseCellWidth = when {
        !handheldLayout -> GRID_CELL_WIDTH_TV
        landscapeLayout -> GRID_CELL_WIDTH_LANDSCAPE
        else -> GRID_CELL_WIDTH_PORTRAIT
    }
    // posterSizeScale is persisted user state and keeps its existing meaning: larger scale means
    // larger cards, which now falls out of a wider target cell instead of a divided column count.
    val scale = settings.posterSizeScale.coerceIn(MIN_GAME_CARD_SCALE, MAX_GAME_CARD_SCALE)
    val cellWidth = (baseCellWidth * scale * if (compact) COMPACT_CELL_WIDTH_FACTOR else 1f)
        .coerceIn(64.dp, 240.dp)

    val available = (maxWidth - horizontalPadding * 2).coerceAtLeast(cellWidth)
    val estimatedColumns = ((available + horizontalSpacing) / (cellWidth + horizontalSpacing))
        .toInt()
        .coerceIn(1, 12)

    return GameGridSpec(
        cells = GridCells.Adaptive(minSize = cellWidth),
        estimatedColumns = estimatedColumns,
        horizontalSpacing = horizontalSpacing,
        verticalSpacing = verticalSpacing,
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = OpenNowSpacing.md),
        // TV grid cards match the TV rail cards, which have always been square — this is the shape
        // NVIDIA's tvCardImageUrl assets are cut for.
        squareCards = !handheldLayout,
    )
}

internal fun appContentEdgePaddingDp(
    settings: AppSettings,
    inStream: Boolean,
    tvProfile: Boolean,
): Float = if (inStream || !tvProfile) 0f else settings.tvSafeAreaPaddingDp.coerceIn(0f, 120f)

internal fun storeRailVisibleCardCount(
    availableWidthDp: Float,
    baseCardWidthDp: Float,
    spacingDp: Float,
    cardScale: Float,
): Int {
    val scaledCardWidth = baseCardWidthDp * cardScale.coerceIn(MIN_GAME_CARD_SCALE, MAX_GAME_CARD_SCALE)
    return ((availableWidthDp + spacingDp) / (scaledCardWidth + spacingDp))
        .toInt()
        .coerceAtLeast(1)
}

@Composable
private fun GameCard(
    game: GameInfo,
    favorite: Boolean,
    tvProfile: Boolean,
    expressiveUi: Boolean,
    controllerBackgroundAnimations: Boolean,
    showGameStoreLabels: Boolean,
    showCardTitles: Boolean,
    squareCard: Boolean,
    thumbnailPlayOverlay: Boolean,
    controllerActionMode: Boolean,
    onSelect: (GameInfo) -> Unit,
    onFavorite: (String) -> Unit,
    onPlay: (GameInfo) -> Unit,
    onChooseStore: (GameInfo) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val cardShape = RoundedCornerShape(if (expressiveUi) OpenNowRadius.md else OpenNowRadius.sm)
    val handheldPosterCard = !tvProfile
    val launcherTile = handheldPosterCard && thumbnailPlayOverlay
    val overlayActionSize = if (launcherTile) 34.dp else 44.dp
    val overlayActionPadding = if (launcherTile) 6.dp else 8.dp
    val enhancedControllerFocus = shouldShowEnhancedControllerFocus(
        focused = focused,
        tvProfile = tvProfile,
        controllerActionMode = controllerActionMode,
    )
    // The caption lives outside the poster, so cards read as artwork on the page rather than as
    // artwork inside a box. TV keeps its overlay title — a separate caption row would eat the
    // vertical rhythm of a focus-driven grid.
    val showCaption = handheldPosterCard && (showCardTitles || showGameStoreLabels)

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val reduceMotion = LocalReduceMotion.current
    val cardScale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.965f
            // A bigger lift on TV: from three metres a border change is nearly invisible, but a
            // card growing out of the grid is unmistakable.
            focused || hovered -> if (tvProfile) 1.08f else 1.035f
            else -> 1f
        },
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else OpenNowMotion.DurationStandard,
            easing = OpenNowMotion.EasingStandard,
        ),
        label = "game-card-scale",
    )
    val dimAlpha = rememberCatalogCardAlpha(focused = focused, tvProfile = tvProfile)

    Column(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
                alpha = dimAlpha
            }
            // One merged node per card. Without this TalkBack reads nothing at all here: UrlImage
            // passes a null contentDescription and phone cards carry no title text of their own.
            .semantics(mergeDescendants = true) {
                contentDescription = game.title
                role = Role.Button
            },
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (squareCard) Modifier.aspectRatio(1f)
                    else Modifier.aspectRatio(GAME_BOX_ART_ASPECT_RATIO),
                )
                .onFocusChanged { focused = it.isFocused || it.hasFocus }
                .border(
                    width = if (focused) 3.dp else 1.dp,
                    color = when {
                        enhancedControllerFocus -> Color.Transparent
                        focused -> MaterialTheme.colorScheme.primary
                        else -> Color.Transparent
                    },
                    shape = cardShape,
                )
                .onPreviewKeyEvent { event ->
                    when {
                        !tvProfile && controllerActionMode && handleCatalogControllerAction(
                            event = event,
                            onFavorite = { onFavorite(game.id) },
                            onPlay = { onPlay(game) },
                        ) -> true
                        isTvActivateKey(event) -> {
                            onSelect(game)
                            true
                        }
                        else -> handleDpadFocusMove(event, focusManager)
                    }
                }
                .focusable(interactionSource = interaction),
            colors = CardDefaults.cardColors(
                containerColor = if (expressiveUi) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f) else Panel,
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = if (focused) 8.dp else 0.dp),
            shape = cardShape,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(interactionSource = interaction, indication = null) { onSelect(game) },
            ) {
                UrlImage(
                    catalogCardImageUrl(game, tvProfile),
                    Modifier.fillMaxSize(),
                    // Always Crop. The card is already locked to NVIDIA's box-art ratio, so for
                    // correctly-cut art this is identical to Fit; when the CDN returns something
                    // off-ratio, Fit pillarboxed it against a flat swatch and Crop simply trims.
                    contentScale = ContentScale.Crop,
                    // Handheld grid cards are ~120-180dp wide: decode a small bitmap so
                    // scrolling stays smooth. TV art is already CDN-resized.
                    thumbnailSize = if (tvProfile) null else 360,
                )
                if (shouldOverlayCatalogCardTitle(tvProfile)) {
                    GameCardTitleOverlay(game.title)
                }
                if (thumbnailPlayOverlay && shouldShowCatalogCardActions(tvProfile, controllerActionMode)) {
                    FavoriteIconButton(
                        favorite = favorite,
                        onClick = { onFavorite(game.id) },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(overlayActionPadding),
                        size = overlayActionSize,
                    )
                    ThumbnailPlayButton(
                        onClick = { onPlay(game) },
                        onLongClick = { onChooseStore(game) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(overlayActionPadding),
                        buttonSize = overlayActionSize,
                    )
                }
                ControllerFocusFrame(
                    visible = enhancedControllerFocus,
                    animate = controllerBackgroundAnimations && !reduceMotion,
                    cornerRadius = if (expressiveUi) OpenNowRadius.md else OpenNowRadius.sm,
                )
            }
        }
        if (showCaption) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = OpenNowSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (showCardTitles) {
                    Text(
                        game.title,
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        // minLines keeps every row in the grid aligned regardless of title length.
                        maxLines = 2,
                        minLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (showGameStoreLabels) {
                    Text(
                        displayStoresForGame(game),
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

internal fun catalogCardImageUrl(
    game: GameInfo,
    tvProfile: Boolean,
    sdkInt: Int = Build.VERSION.SDK_INT,
): String? {
    val source = if (tvProfile) {
        game.tvCardImageUrl?.takeIf { it.isNotBlank() }
            ?: game.imageUrl?.takeIf { it.isNotBlank() }
    } else {
        game.imageUrl
            ?.takeIf { it.isNotBlank() }
            ?.takeIf { !it.contains("img.nvidiagrid.net") || it.contains("/GAME_BOX_ART_") }
    } ?: return null
    return optimizedNvidiaImageUrl(source, if (tvProfile) 272 else 400, sdkInt)
}

internal fun shouldOverlayCatalogCardTitle(tvProfile: Boolean): Boolean = tvProfile

internal fun shouldShowCatalogCardActions(tvProfile: Boolean, controllerActionMode: Boolean): Boolean =
    !tvProfile && !controllerActionMode

internal fun shouldShowGameStoreLabels(tvProfile: Boolean, enabled: Boolean): Boolean =
    enabled && !tvProfile

/**
 * Titles are captioned under the poster on handhelds. TV already overlays the title on the card
 * itself (see [shouldOverlayCatalogCardTitle]), so a caption row there would say it twice.
 */
internal fun shouldShowCatalogCardTitles(tvProfile: Boolean, enabled: Boolean): Boolean =
    enabled && !tvProfile

@Composable
private fun GameCardTitleOverlay(title: String) {
    Box(
        Modifier
            .fillMaxSize()
            .background(GameCardOverlayGradient),
        contentAlignment = Alignment.BottomStart,
    ) {
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

private fun handleCatalogControllerAction(
    event: androidx.compose.ui.input.key.KeyEvent,
    onFavorite: () -> Unit,
    onPlay: () -> Unit,
): Boolean {
    if (event.type != KeyEventType.KeyUp) return false
    return when (event.key) {
        Key.ButtonX -> {
            onFavorite()
            true
        }
        Key.ButtonY -> {
            onPlay()
            true
        }
        else -> false
    }
}

@Composable
private fun ControllerCatalogRailActionHints(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.padding(horizontal = 3.dp),
        shape = RoundedCornerShape(8.dp),
        color = Color.Black.copy(alpha = 0.8f),
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
    ) {
        Column(
            Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            ControllerCatalogActionHint(
                button = "X",
                label = stringResource(R.string.action_save),
                buttonColor = Color(0xff4aa3ff),
            )
            ControllerCatalogActionHint(
                button = "Y",
                label = stringResource(R.string.action_play),
                buttonColor = Color(0xffffcf40),
            )
        }
    }
}

@Composable
private fun ControllerCatalogActionHint(
    button: String,
    label: String,
    buttonColor: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            modifier = Modifier.size(18.dp),
            shape = CircleShape,
            color = buttonColor,
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    button,
                    color = Color.Black,
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        Text(
            label,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal fun launcherBadgeForStoreKey(storeKey: String?): LauncherBadge =
    when (storeKey) {
        "STEAM" -> LauncherBadge(R.drawable.ic_store_steam, "Steam", Color(0xff17324d))
        "EPIC", "EGS", "EPIC_GAMES_STORE" -> LauncherBadge(R.drawable.ic_store_epic, "Epic", Color(0xff111111))
        "HOYO", "HOYOVERSE", "HOYOPLAY", "HOYO_PLAY", "MIHOYO" -> LauncherBadge(R.drawable.ic_store_hoyo, "HoYo", Color(0xff2b62d9))
        "XBOX", "XBOX_GAME_PASS", "GAME_PASS" -> LauncherBadge(R.drawable.ic_store_xbox, "Xbox", Color(0xff107c10))
        "MICROSOFT", "MICROSOFT_STORE" -> LauncherBadge(R.drawable.ic_store_microsoft, "Microsoft Store", Color(0xff0067b8))
        "UBISOFT", "UBISOFT_CONNECT" -> LauncherBadge(R.drawable.ic_store_ubisoft, "Ubisoft Connect", Color(0xff006efc))
        "EA", "EA_APP", "ORIGIN" -> LauncherBadge(R.drawable.ic_store_ea, "EA app", Color(0xffff4747))
        "GOG", "GOG.COM", "GOG_COM" -> LauncherBadge(R.drawable.ic_store_gog, "GOG", Color(0xff6a35a8))
        "BATTLENET", "BATTLE.NET", "BATTLE_NET", "BLIZZARD" -> LauncherBadge(R.drawable.ic_store_battlenet, "Battle.net", Color(0xff148eff))
        "RIOT", "RIOT_CLIENT", "RIOT_GAMES" -> LauncherBadge(R.drawable.ic_store_riot, "Riot", Color(0xffd13639))
        "ROCKSTAR", "ROCKSTAR_GAMES", "ROCKSTAR_GAMES_LAUNCHER" -> LauncherBadge(R.drawable.ic_store_rockstar, "Rockstar", Color(0xffffc400), Color(0xff111111))
        "NCSOFT", "NC_SOFT", "PURPLE" -> LauncherBadge(R.drawable.ic_tab_store, "NCSOFT", Color(0xffb4822d), Color(0xff111111))
        "GOOGLE_PLAY", "PLAY_STORE", "ANDROID" -> LauncherBadge(R.drawable.ic_store_google_play, "Google Play", Color(0xff0f9d58))
        "AMAZON", "AMAZON_GAMES" -> LauncherBadge(R.drawable.ic_store_amazon, "Amazon Games", Color(0xffff9900), Color(0xff111111))
        else -> LauncherBadge(R.drawable.ic_tab_store, "GeForce NOW", Color.Black.copy(alpha = 0.72f))
    }

private fun displayStoresForGame(game: GameInfo): String {
    val stores = displayStoresForVariants(game.variants).ifEmpty {
        game.availableStores.map(::gameStoreDisplayName)
    }.distinctBy { normalizeGameStore(it) }
    return stores.joinToString(", ").ifBlank { "GeForce NOW" }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ThumbnailPlayButton(onClick: () -> Unit, onLongClick: () -> Unit, modifier: Modifier = Modifier, buttonSize: Dp = 44.dp) {
    Surface(
        modifier = modifier
            // Keeps the drawn size but grows the touch target to the 48dp minimum. The overlay
            // actions on catalog cards are drawn at 34dp.
            .minimumInteractiveComponentSize()
            .size(buttonSize)
            .semantics { role = Role.Button }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = stringResource(R.string.store_selector_play_long_press),
            ),
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.35f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
    ) {
        ZortosPlayMark(
            modifier = Modifier.fillMaxSize().padding(buttonSize * 0.13f),
            ringColor = Color.White,
        )
    }
}

@Composable
private fun ZortosPlayMark(
    modifier: Modifier = Modifier,
    ringColor: Color = MaterialTheme.colorScheme.primary,
    playColor: Color = ringColor,
) {
    Canvas(modifier) {
        val play = Path().apply {
            moveTo(size.width * 0.35f, size.height * 0.25f)
            lineTo(size.width * 0.35f, size.height * 0.75f)
            lineTo(size.width * 0.75f, size.height * 0.5f)
            close()
        }
        drawPath(play, playColor)
    }
}

@Composable
private fun AnimatedLaunchOverlay(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val visibleState = remember {
        MutableTransitionState(false).apply {
            targetState = true
        }
    }
    AnimatedVisibility(
        visibleState = visibleState,
        enter = fadeIn() + slideInVertically(initialOffsetY = { it / 4 }) + scaleIn(initialScale = 0.94f),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 4 }) + scaleOut(targetScale = 0.94f),
        modifier = modifier,
    ) {
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameDetailsSheet(
    game: GameInfo,
    favorite: Boolean,
    defaultVariantId: String?,
    perGameSettings: Map<String, StreamSettings>,
    fullScreen: Boolean,
    safeAreaPadding: Dp,
    onPlay: (GameInfo) -> Unit,
    onChooseStore: (GameInfo) -> Unit,
    onFavorite: (String) -> Unit,
    onSavePerGameSettings: (GameInfo) -> Unit,
    onResetPerGameSettings: (GameInfo) -> Unit,
    connectedTvName: String?,
    onPlayOnTv: (GameInfo) -> Unit,
    onAddHomeShortcut: () -> Unit,
    onDismiss: () -> Unit,
) {
    val gameFocusRequester = remember(game.id) { FocusRequester() }
    val playFocusRequester = remember(game.id) { FocusRequester() }
    LaunchedEffect(game.id, fullScreen) {
        delay(80)
        val initialRequester = if (shouldInitiallyFocusGameDetailsPlay(tvProfile = fullScreen)) {
            playFocusRequester
        } else {
            gameFocusRequester
        }
        runCatching { initialRequester.requestFocus() }
    }
    BackHandler(onBack = onDismiss)
    // Drag-to-dismiss for the phone sheet. Everyone reaches for this gesture on a bottom sheet and
    // previously nothing happened — there was no handle and no drag response at all. Implemented
    // here rather than by switching to ModalBottomSheet so the sheet keeps its lockedFocusGroup and
    // focus requesters, which the controller and TV navigation depend on.
    val density = LocalDensity.current
    var dragOffset by remember(game.id) { mutableFloatStateOf(0f) }
    val dismissThresholdPx = with(density) { SHEET_DISMISS_DRAG_THRESHOLD.toPx() }
    val dragState = rememberDraggableState { delta ->
        dragOffset = (dragOffset + delta).coerceAtLeast(0f)
    }
    Box(
        Modifier
            .fillMaxSize()
            .lockedFocusGroup()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier
                .then(
                    if (fullScreen) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.92f)
                            .offset { IntOffset(0, dragOffset.roundToInt()) }
                    },
                )
                .clickable(onClick = {}),
            shape = if (fullScreen) RoundedCornerShape(0.dp) else RoundedCornerShape(topStart = OpenNowRadius.xl, topEnd = OpenNowRadius.xl),
            color = Panel,
            tonalElevation = 8.dp,
        ) {
            Column(Modifier.fillMaxSize()) {
                if (!fullScreen) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .draggable(
                                state = dragState,
                                orientation = Orientation.Vertical,
                                onDragStopped = { velocity ->
                                    if (dragOffset > dismissThresholdPx || velocity > SHEET_DISMISS_FLING_VELOCITY) {
                                        onDismiss()
                                    } else {
                                        dragOffset = 0f
                                    }
                                },
                            )
                            .padding(vertical = OpenNowSpacing.md),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(width = 34.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(TextMuted.copy(alpha = 0.45f)),
                        )
                    }
                }
            val playabilityStatus = game.effectivePlayabilityStatus()
            var showWarningDialog by remember(game.id) { mutableStateOf(false) }
            var pendingPlayAction by remember(game.id) { mutableStateOf<(() -> Unit)?>(null) }

            val handlePlay: (GameInfo) -> Unit = { targetGame ->
                if (playabilityStatus != GamePlayabilityStatus.NORMAL) {
                    pendingPlayAction = {
                        onDismiss()
                        onPlay(targetGame)
                    }
                    showWarningDialog = true
                } else {
                    onDismiss()
                    onPlay(targetGame)
                }
            }
            val handleChooseStore: (GameInfo) -> Unit = { targetGame ->
                if (playabilityStatus != GamePlayabilityStatus.NORMAL) {
                    pendingPlayAction = {
                        onDismiss()
                        onChooseStore(targetGame)
                    }
                    showWarningDialog = true
                } else {
                    onDismiss()
                    onChooseStore(targetGame)
                }
            }
            val handlePlayOnTv: (GameInfo) -> Unit = { targetGame ->
                if (playabilityStatus != GamePlayabilityStatus.NORMAL) {
                    pendingPlayAction = {
                        onDismiss()
                        onPlayOnTv(targetGame)
                    }
                    showWarningDialog = true
                } else {
                    onDismiss()
                    onPlayOnTv(targetGame)
                }
            }

            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .padding(if (fullScreen) safeAreaPadding else 0.dp),
            ) {
                val aspect = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 1f
                val landscapeTvLayout = maxWidth >= 720.dp && aspect >= 1.35f
                val phoneLandscapeLayout = landscapeTvLayout && minOf(maxWidth, maxHeight) < PHONE_NAV_RAIL_MAX_SMALLEST_WIDTH
                if (landscapeTvLayout) {
                    GameDetailsLandscapeContent(
                        game = game,
                        favorite = favorite,
                        defaultVariantId = defaultVariantId,
                        hasPerGameSettings = perGameSettings.containsKey(game.id),
                        onPlay = handlePlay,
                        onChooseStore = handleChooseStore,
                        onFavorite = onFavorite,
                        onSavePerGameSettings = { onSavePerGameSettings(game) },
                        onResetPerGameSettings = { onResetPerGameSettings(game) },
                        connectedTvName = connectedTvName,
                        onPlayOnTv = handlePlayOnTv,
                        onDismiss = onDismiss,
                        onAddHomeShortcut = onAddHomeShortcut,
                        gameFocusRequester = gameFocusRequester,
                        playFocusRequester = playFocusRequester,
                        shortHeight = maxHeight <= 620.dp,
                        imageActionsOverlay = phoneLandscapeLayout,
                    )
                } else {
                    GameDetailsScrollableContent(
                        game = game,
                        favorite = favorite,
                        defaultVariantId = defaultVariantId,
                        hasPerGameSettings = perGameSettings.containsKey(game.id),
                        onPlay = handlePlay,
                        onChooseStore = handleChooseStore,
                        onFavorite = onFavorite,
                        onSavePerGameSettings = { onSavePerGameSettings(game) },
                        onResetPerGameSettings = { onResetPerGameSettings(game) },
                        connectedTvName = connectedTvName,
                        onPlayOnTv = handlePlayOnTv,
                        onDismiss = onDismiss,
                        onAddHomeShortcut = onAddHomeShortcut,
                        gameFocusRequester = gameFocusRequester,
                        playFocusRequester = playFocusRequester,
                    )
                }
            }
            if (showWarningDialog && pendingPlayAction != null) {
                val isPatching = playabilityStatus == GamePlayabilityStatus.PATCHING
                val title = stringResource(
                    if (isPatching) R.string.game_status_patching_title else R.string.game_status_maintenance_title,
                )
                val message = stringResource(
                    if (isPatching) R.string.game_status_patching_message else R.string.game_status_maintenance_message,
                ) + "\n\n" + stringResource(R.string.game_status_launch_warning_message)

                AlertDialog(
                    onDismissRequest = {
                        showWarningDialog = false
                        pendingPlayAction = null
                    },
                    title = {
                        Text(title, fontWeight = FontWeight.Bold)
                    },
                    text = {
                        Text(message)
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val action = pendingPlayAction
                                showWarningDialog = false
                                pendingPlayAction = null
                                action?.invoke()
                            },
                        ) {
                            Text(stringResource(R.string.action_continue_anyway))
                        }
                    },
                    dismissButton = {
                        OutlinedButton(
                            onClick = {
                                showWarningDialog = false
                                pendingPlayAction = null
                            },
                        ) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    },
                )
            }
            }
        }
    }
}

/** How far the sheet must be dragged down before letting go dismisses it. */
private val SHEET_DISMISS_DRAG_THRESHOLD = 140.dp

/** A fast enough flick dismisses regardless of distance travelled. */
private const val SHEET_DISMISS_FLING_VELOCITY = 1_200f

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameDetailsLandscapeContent(
    game: GameInfo,
    favorite: Boolean,
    defaultVariantId: String?,
    hasPerGameSettings: Boolean,
    onPlay: (GameInfo) -> Unit,
    onChooseStore: (GameInfo) -> Unit,
    onFavorite: (String) -> Unit,
    onSavePerGameSettings: () -> Unit,
    onResetPerGameSettings: () -> Unit,
    connectedTvName: String?,
    onPlayOnTv: (GameInfo) -> Unit,
    onAddHomeShortcut: () -> Unit,
    onDismiss: () -> Unit,
    gameFocusRequester: FocusRequester,
    playFocusRequester: FocusRequester,
    shortHeight: Boolean,
    imageActionsOverlay: Boolean,
) {
    val description = gameDescriptionForDetails(game)
    val context = LocalContext.current
    val sideScrollState = rememberScrollState()
    val detailsSpacing = if (shortHeight) 8.dp else 10.dp
    var gameFocused by remember(game.id) { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxSize()
            .padding(horizontal = if (shortHeight) 18.dp else 24.dp, vertical = if (shortHeight) 16.dp else 22.dp),
        horizontalArrangement = Arrangement.spacedBy(if (shortHeight) 16.dp else 22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .weight(0.92f)
                .fillMaxHeight()
                .focusRequester(gameFocusRequester)
                .focusProperties { right = playFocusRequester }
                .onFocusChanged { gameFocused = it.isFocused }
                .border(
                    width = if (gameFocused) 3.dp else 1.dp,
                    color = if (gameFocused) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(20.dp),
                )
                .clip(RoundedCornerShape(20.dp))
                .clickable {
                    onPlay(game)
                },
        ) {
            UrlImage(gameHeroImageUrl(context, game), Modifier.fillMaxSize(), thumbnailSize = 960)
            GameImageTitleOverlay(
                game = game,
                compact = shortHeight,
                reserveEndSpace = imageActionsOverlay,
                modifier = Modifier.align(Alignment.BottomStart),
            )
            if (imageActionsOverlay) {
                ImageCloseButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                )
            }
            if (imageActionsOverlay) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp)
                        .width(150.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    connectedTvName?.let { tvName ->
                        OutlinedButton(
                            onClick = {
                                onPlayOnTv(game)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.osd_play_on_tv), maxLines = 1)
                        }
                    }
                    LongPressPlayButton(
                        onClick = {
                            onPlay(game)
                        },
                        onLongClick = {
                            onChooseStore(game)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(playFocusRequester),
                    )
                }
            }
        }

        Column(
            Modifier
                .weight(1.08f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(detailsSpacing),
        ) {
            if (imageActionsOverlay) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(sideScrollState),
                    verticalArrangement = Arrangement.spacedBy(detailsSpacing),
                ) {
                    GameDetailsCompactInfoContent(
                        game = game,
                        defaultVariantId = defaultVariantId,
                        description = description,
                        hasPerGameSettings = hasPerGameSettings,
                        onSavePerGameSettings = onSavePerGameSettings,
                        onResetPerGameSettings = onResetPerGameSettings,
                    )
                }
            } else {
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(sideScrollState),
                    verticalArrangement = Arrangement.spacedBy(detailsSpacing),
                ) {
                    GameDetailsCompactInfoContent(
                        game = game,
                        defaultVariantId = defaultVariantId,
                        description = description,
                        hasPerGameSettings = hasPerGameSettings,
                        onSavePerGameSettings = onSavePerGameSettings,
                        onResetPerGameSettings = onResetPerGameSettings,
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    var dismissFocused by remember { mutableStateOf(false) }
                    val accent = MaterialTheme.colorScheme.primary
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, if (dismissFocused) accent else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .onFocusChanged { dismissFocused = it.isFocused }
                    ) {
                        Text(
                            stringResource(R.string.action_dismiss),
                            color = if (dismissFocused) accent else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    LongPressPlayButton(
                        onClick = {
                            onPlay(game)
                        },
                        onLongClick = {
                            onChooseStore(game)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(playFocusRequester),
                    )
                    connectedTvName?.let {
                        OutlinedButton(
                            onClick = {
                                onPlayOnTv(game)
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text(stringResource(R.string.osd_play_on_tv), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameDetailsCompactInfoContent(
    game: GameInfo,
    defaultVariantId: String?,
    description: String?,
    hasPerGameSettings: Boolean,
    onSavePerGameSettings: () -> Unit,
    onResetPerGameSettings: () -> Unit,
) {
    GameMaintenanceBanner(game = game, compact = true)
    OwnershipStatusRow(game = game, compact = true)
    GameGenreChips(game = game, compact = true)
    GameScreenshotGallery(game = game, compact = true)
    GameDescriptionDisclosure(description = description, compact = true)
    CompactDetailRows(game)
    LaunchOptionsList(
        game = game,
        defaultVariantId = defaultVariantId,
        compact = true,
    )
    PerGameSettingsSection(
        hasCustomSettings = hasPerGameSettings,
        onSave = onSavePerGameSettings,
        onReset = onResetPerGameSettings,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameDetailsScrollableContent(
    game: GameInfo,
    favorite: Boolean,
    defaultVariantId: String?,
    hasPerGameSettings: Boolean,
    onPlay: (GameInfo) -> Unit,
    onChooseStore: (GameInfo) -> Unit,
    onFavorite: (String) -> Unit,
    onSavePerGameSettings: () -> Unit,
    onResetPerGameSettings: () -> Unit,
    connectedTvName: String?,
    onPlayOnTv: (GameInfo) -> Unit,
    onAddHomeShortcut: () -> Unit,
    onDismiss: () -> Unit,
    gameFocusRequester: FocusRequester,
    playFocusRequester: FocusRequester,
) {
    val context = LocalContext.current
    var gameFocused by remember(game.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        // Scales with the screen instead of being pinned at 220dp, which was
                        // cramped on a tablet and oversized on a small phone.
                        .aspectRatio(16f / 9f)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .focusRequester(gameFocusRequester)
                        .focusProperties { down = playFocusRequester }
                        .onFocusChanged { gameFocused = it.isFocused }
                        .border(
                            width = if (gameFocused) 3.dp else 1.dp,
                            color = if (gameFocused) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(OpenNowRadius.lg),
                        )
                        .clip(RoundedCornerShape(OpenNowRadius.lg))
                        .clickable {
                            onPlay(game)
                        },
                ) {
                    UrlImage(
                        gameHeroImageUrl(context, game),
                        Modifier.fillMaxSize(),
                        thumbnailSize = 1080,
                    )
                    // Guarantees the title overlay stays legible over bright key art.
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0.4f to Color.Transparent,
                                    1f to Color.Black.copy(alpha = 0.75f),
                                ),
                            ),
                    )
                    GameImageTitleOverlay(
                        game = game,
                        compact = false,
                        reserveEndSpace = false,
                        modifier = Modifier.align(Alignment.BottomStart),
                    )
                }
            }
            item {
                Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val description = gameDescriptionForDetails(game)
                    GameMaintenanceBanner(game = game, compact = false)
                    OwnershipStatusRow(game = game, compact = false)
                    GameGenreChips(game = game, compact = false)
                    GameScreenshotGallery(game = game, compact = false)
                    GameDescriptionDisclosure(description = description, compact = false)
                    DetailRows(game)
                    LaunchOptionsList(
                        game = game,
                        defaultVariantId = defaultVariantId,
                        compact = false,
                    )
                    PerGameSettingsSection(
                        hasCustomSettings = hasPerGameSettings,
                        onSave = onSavePerGameSettings,
                        onReset = onResetPerGameSettings,
                    )
                }
            }
        }
        Surface(color = Panel.copy(alpha = 0.98f), tonalElevation = 8.dp) {
            // Play is the point of the screen, so it takes the width. Dismiss and the secondary
            // actions become fixed-size icons rather than equal-weight buttons that squeezed Play
            // down to a third of the bar whenever a TV was connected.
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                var dismissFocused by remember { mutableStateOf(false) }
                val accent = MaterialTheme.colorScheme.primary
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .onFocusChanged { dismissFocused = it.isFocused },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_clear),
                        contentDescription = stringResource(R.string.action_dismiss),
                        tint = if (dismissFocused) accent else TextMuted,
                    )
                }
                // favorite/onFavorite were already threaded into this composable but never used —
                // on phones the only way to favourite a game was from the grid.
                FavoriteIconButton(
                    favorite = favorite,
                    onClick = { onFavorite(game.id) },
                    size = 48.dp,
                )
                // 1.0.124: pin/customize a launcher shortcut for this game.
                ShortcutIconButton(onClick = onAddHomeShortcut, size = 48.dp)
                LongPressPlayButton(
                    onClick = {
                        onPlay(game)
                    },
                    onLongClick = {
                        onChooseStore(game)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(playFocusRequester),
                )
                connectedTvName?.let { tvName ->
                    IconButton(
                        onClick = {
                            onPlayOnTv(game)
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Cast,
                            contentDescription = stringResource(R.string.action_play_on_tv, tvName),
                            tint = TextPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LaunchOptionsList(
    game: GameInfo,
    defaultVariantId: String?,
    compact: Boolean,
) {
    val variants = launchableGameVariants(game.variants)
    if (variants.size <= 1) return
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
        Text(
            stringResource(R.string.store_selector_launchers),
            color = TextMuted,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
        variants.take(if (compact) 3 else variants.size).forEach { variant ->
            val isDefault = variant.id == defaultVariantId
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
                color = if (isDefault) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else PanelAlt,
                contentColor = TextPrimary,
            ) {
                Row(
                    Modifier.padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 8.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(gameStoreDisplayName(variant.store), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val details = variantDetailsText(variant)
                        Text(
                            if (isDefault) {
                                listOf(stringResource(R.string.store_selector_default), details).filter { it.isNotBlank() }.joinToString(" - ")
                            } else {
                                details.ifBlank { stringResource(R.string.store_selector_available_launcher) }
                            },
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = if (compact) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Per-game stream settings controls shown at the bottom of the game details sheet.
 *
 * "Save as default for this game" snapshots the current global stream settings ([AppSettings.stream])
 * into [AppSettings.perGameSettings] for this game; future launches of this game use that snapshot
 * instead of the global settings. When an override exists, a "Custom settings" badge is shown with a
 * small "Reset to global" action that deletes the override.
 */
@Composable
private fun PerGameSettingsSection(
    hasCustomSettings: Boolean,
    onSave: () -> Unit,
    onReset: () -> Unit,
) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (hasCustomSettings) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accent.copy(alpha = 0.18f),
                    contentColor = accent,
                ) {
                    Text(
                        stringResource(R.string.game_settings_custom),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                TextButton(
                    onClick = {
                        onReset()
                        Toast.makeText(
                            context,
                            context.getString(R.string.game_settings_reset_done),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Text(
                        stringResource(R.string.game_settings_reset),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
        OutlinedButton(
            onClick = {
                onSave()
                Toast.makeText(
                    context,
                    context.getString(R.string.game_settings_saved),
                    Toast.LENGTH_SHORT,
                ).show()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                stringResource(R.string.game_settings_save_default),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LongPressPlayButton(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val controllerFocusEnabled = LocalControllerFocusEnabled.current
    var focused by remember { mutableStateOf(false) }
    val controllerFocused = focused && controllerFocusEnabled
    val shape = RoundedCornerShape(10.dp)
    val accent = MaterialTheme.colorScheme.primary
    val focusScale by animateFloatAsState(
        targetValue = gameDetailsPlayFocusScale(controllerFocused),
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "game-details-play-focus-scale",
    )
    val containerColor by animateColorAsState(
        targetValue = if (controllerFocused) Color.White else accent,
        animationSpec = tween(durationMillis = 120),
        label = "game-details-play-focus-color",
    )
    Surface(
        modifier = modifier
            .height(48.dp)
            .onFocusChanged { focusState -> focused = focusState.isFocused }
            .graphicsLayer {
                scaleX = focusScale
                scaleY = focusScale
            }
            .onPreviewKeyEvent { event ->
                if (isTvActivateKey(event)) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .focusable()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = stringResource(R.string.store_selector_play_long_press),
            )
            .then(
                if (controllerFocused) {
                    Modifier.border(
                        width = gameDetailsPlayFocusBorderWidthDp(controllerFocused).dp,
                        color = accent,
                        shape = shape,
                    )
                } else {
                    Modifier
                },
            ),
        shape = shape,
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = if (controllerFocused) 12.dp else 0.dp,
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ZortosPlayMark(
                modifier = Modifier.size(20.dp),
                ringColor = Color.Black,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.action_play),
                color = Color.Black,
                fontWeight = if (controllerFocused) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal fun gameDetailsPlayFocusScale(focused: Boolean): Float = if (focused) 1.06f else 1f

internal fun gameDetailsPlayFocusBorderWidthDp(focused: Boolean): Float = if (focused) 4f else 0f

private fun variantDetailsText(variant: GameVariant): String =
    listOfNotNull(
        variant.libraryStatus?.takeIf { it.isNotBlank() }?.let(::formatGameMetadataLabel),
        variant.supportedControls.takeIf { it.isNotEmpty() }?.joinToString(", ") { formatGameMetadataLabel(it) },
        variant.lastPlayedDate?.takeIf { it.isNotBlank() }?.let { "Last played $it" },
    ).joinToString(" - ")

@Composable
private fun ImageCloseButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    var focused by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier
            .size(44.dp)
            .onFocusChanged { focused = it.isFocused }
            .border(
                width = 2.dp,
                color = if (focused) accent else Color.Transparent,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.58f),
        tonalElevation = 3.dp,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_clear),
                contentDescription = stringResource(R.string.action_cancel),
                tint = TextPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun FavoriteIconButton(favorite: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val label = stringResource(if (favorite) R.string.action_saved else R.string.action_save)
    var focused by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .onFocusChanged { focused = it.isFocused }
            .semantics {
                contentDescription = label
                role = Role.Button
            }
            .clickable(onClick = onClick)
            .focusable()
            .then(
                if (focused) Modifier.border(2.dp, accent, CircleShape) else Modifier
            ),
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.35f),
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, if (focused) accent else Color.White.copy(alpha = 0.2f)),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(if (favorite) R.drawable.ic_save_filled else R.drawable.ic_save),
                contentDescription = null,
                tint = if (favorite) MaterialTheme.colorScheme.primary else TextPrimary,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

internal fun gameDescriptionForDetails(game: GameInfo): String? =
    game.description?.takeIf { it.isNotBlank() }
        ?: game.longDescription?.takeIf { it.isNotBlank() }

private fun gameHeroImageUrl(context: Context, game: GameInfo?): String? {
    val url = game?.screenshotUrl?.takeIf { it.isNotBlank() }
        ?: game?.tvBannerUrl?.takeIf { it.isNotBlank() }
        ?: game?.imageUrl?.takeIf { it.isNotBlank() }
        ?: return null
    return optimizedNvidiaImageUrl(url, wideImageRequestWidth(context))
}

internal fun gameTvBannerImageUrl(context: Context, game: GameInfo?): String? {
    val url = game?.tvBannerUrl?.takeIf { it.isNotBlank() }
        ?: game?.screenshotUrl?.takeIf { it.isNotBlank() }
        ?: game?.imageUrl?.takeIf { it.isNotBlank() }
        ?: return null
    return optimizedNvidiaImageUrl(url, wideImageRequestWidth(context))
}

internal fun nvidiaImageFormatForSdk(sdkInt: Int = Build.VERSION.SDK_INT): String =
    if (sdkInt < Build.VERSION_CODES.P) "jpg" else "webp"

internal fun optimizedNvidiaImageUrl(url: String, width: Int, sdkInt: Int = Build.VERSION.SDK_INT): String {
    if (!url.contains("img.nvidiagrid.net")) return url
    val base = url
        .substringBefore(";f=")
        .substringBefore(";w=")
        .substringBefore(";h=")
        .substringBefore(";dpr=")
    return "$base;f=${nvidiaImageFormatForSdk(sdkInt)};w=$width"
}

private fun wideImageRequestWidth(context: Context): Int {
    val connectivity = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val capabilities = connectivity?.getNetworkCapabilities(connectivity.activeNetwork)
    val downstreamKbps = capabilities?.linkDownstreamBandwidthKbps ?: 0
    return when {
        downstreamKbps >= 25_000 -> 1920
        downstreamKbps in 10_000 until 25_000 -> 1600
        downstreamKbps in 3_000 until 10_000 -> 1280
        downstreamKbps in 1 until 3_000 -> 960
        capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true -> 1600
        capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> 960
        else -> 1280
    }
}


/**
 * 1.0.124: circular icon button that pins a home-screen shortcut for the game,
 * styled to match FavoriteIconButton.
 */
@Composable
private fun ShortcutIconButton(onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val label = stringResource(R.string.home_shortcut_add)
    var focused by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .onFocusChanged { focused = it.isFocused }
            .semantics {
                contentDescription = label
                role = Role.Button
            }
            .clickable(onClick = onClick)
            .focusable()
            .then(
                if (focused) Modifier.border(2.dp, accent, CircleShape) else Modifier
            ),
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.35f),
        tonalElevation = 0.dp,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_add_home),
            contentDescription = null,
            tint = TextPrimary,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

@Composable
private fun GameImageTitleOverlay(
    game: GameInfo,
    compact: Boolean,
    reserveEndSpace: Boolean,
    modifier: Modifier = Modifier,
) {
    val textShadow = Shadow(
        color = Color.Black,
        offset = Offset(0f, 3f),
        blurRadius = 14f,
    )
    Column(
        modifier
            .fillMaxWidth()
            .padding(
                start = if (compact) 12.dp else 16.dp,
                top = if (compact) 9.dp else 12.dp,
                end = if (reserveEndSpace) 154.dp else if (compact) 12.dp else 16.dp,
                bottom = if (compact) 10.dp else 14.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            game.title,
            color = TextPrimary,
            style = (if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall).copy(
                shadow = textShadow,
            ),
            fontWeight = FontWeight.Bold,
            maxLines = if (compact) 2 else 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            game.publisherName?.takeIf { it.isNotBlank() } ?: "Unknown publisher",
            color = TextPrimary.copy(alpha = 0.88f),
            style = MaterialTheme.typography.bodyMedium.copy(shadow = textShadow),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GameTitleBlock(game: GameInfo, compact: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp)) {
        Text(
            game.title,
            color = TextPrimary,
            style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            maxLines = if (compact) 2 else 3,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            game.publisherName?.takeIf { it.isNotBlank() } ?: "Unknown publisher",
            color = TextMuted,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GameMaintenanceBanner(game: GameInfo, compact: Boolean) {
    val status = game.effectivePlayabilityStatus()
    if (status == GamePlayabilityStatus.NORMAL) return

    val isPatching = status == GamePlayabilityStatus.PATCHING
    val backgroundColor = if (isPatching) Color(0xFF132840) else Color(0xFF4A1810)
    val borderColor = if (isPatching) Color(0xFF388BFD) else Color(0xFFE5534B)
    val iconColor = if (isPatching) Color(0xFF79C0FF) else Color(0xFFFFA198)
    val titleText = stringResource(
        if (isPatching) R.string.game_status_patching_title else R.string.game_status_maintenance_title
    )
    val messageText = stringResource(
        if (isPatching) R.string.game_status_patching_message else R.string.game_status_maintenance_message
    )
    val icon = if (isPatching) Icons.Rounded.Sync else Icons.Rounded.Warning

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.85f)),
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 12.dp else 14.dp, vertical = if (compact) 10.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 32.dp else 36.dp)
                    .clip(CircleShape)
                    .background(borderColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = titleText,
                    tint = iconColor,
                    modifier = Modifier.size(if (compact) 18.dp else 22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = titleText,
                    color = TextPrimary,
                    style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = messageText,
                    color = TextPrimary.copy(alpha = 0.92f),
                    style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun OwnershipStatusRow(game: GameInfo, compact: Boolean) {
    val ownedStores = ownedStoreLabels(game)
    val shape = RoundedCornerShape(if (compact) 12.dp else 14.dp)
    if (ownedStores.isEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = Color(0xff4a1216),
            tonalElevation = 0.dp,
        ) {
            Text(
                stringResource(R.string.store_not_owned),
                color = OpenNowPalette.OnErrorContainer,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 10.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ownedStores.forEach { store ->
            val badge = launcherBadgeForStoreKey(normalizeGameStore(store))
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                tonalElevation = 0.dp,
            ) {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ConnectorStoreIcon(badge)
                    Text(
                        stringResource(R.string.store_owned_on_store, store),
                        color = TextPrimary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun ownedStoreLabels(game: GameInfo): List<String> =
    libraryStoreDisplayNames(game).ifEmpty {
        if (isGameInLibrary(game)) listOf("GeForce NOW") else emptyList()
    }

@Composable
private fun GameGenreChips(game: GameInfo, compact: Boolean) {
    val genres = game.genres
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .map(::formatGameMetadataLabel)
        .filterNot(::isNoisyGameTag)
        .distinctBy { it.lowercase(Locale.US) }
        .take(if (compact) 12 else 20)
    if (genres.isEmpty()) return
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 7.dp),
        contentPadding = PaddingValues(end = if (compact) 6.dp else 8.dp),
    ) {
        items(genres, key = { it }) { label ->
            AssistChip(onClick = {}, label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) })
        }
    }
}

@Composable
private fun GameScreenshotGallery(game: GameInfo, compact: Boolean) {
    val screenshots = game.screenshotUrls
        .map(String::trim)
        .filter(String::isNotBlank)
        .distinct()
    if (screenshots.isEmpty()) return
    val context = LocalContext.current
    val requestWidth = remember(context) { wideImageRequestWidth(context).coerceAtLeast(960) }
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 9.dp),
    ) {
        Text(
            stringResource(R.string.dlg_screenshots),
            color = TextPrimary,
            style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
            contentPadding = PaddingValues(end = 8.dp),
        ) {
            items(screenshots, key = { it }) { screenshot ->
                Surface(
                    modifier = Modifier
                        .width(if (compact) 224.dp else 288.dp)
                        .aspectRatio(16f / 9f),
                    shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
                    color = Color.Black,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                ) {
                    UrlImage(
                        url = optimizedNvidiaImageUrl(screenshot, requestWidth),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                        thumbnailSize = requestWidth.coerceAtMost(960),
                    )
                }
            }
        }
    }
}

@Composable
private fun GameDescriptionDisclosure(description: String?, compact: Boolean) {
    var expanded by remember(description) { mutableStateOf(true) }
    val text = description?.takeIf { it.isNotBlank() } ?: "No description is available for this game yet."
    var focused by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (compact) 12.dp else 14.dp))
            .onFocusChanged { focused = it.isFocused }
            .border(
                width = 1.dp,
                color = if (focused) accent else Color.Transparent,
                shape = RoundedCornerShape(if (compact) 12.dp else 14.dp)
            )
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
        color = if (focused) PanelAlt.copy(alpha = 0.85f) else PanelAlt,
        tonalElevation = 0.dp,
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.dlg_description),
                    color = TextPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = if (expanded) "Hide description" else "Show description",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer(rotationZ = if (expanded) 90f else 0f),
                    )
                }
            }
            if (expanded) {
                Text(
                    text,
                    color = if (description == null) TextMuted else TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = if (compact) 8 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun formatGameMetadataLabel(raw: String): String {
    val compact = raw.trim()
        .removePrefix("GFN_")
        .removePrefix("GAME_")
        .replace(Regex("[_-]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
    if (compact.isBlank()) return ""
    val lower = compact.lowercase(Locale.US)
    return when (lower) {
        "full game" -> "Full game"
        "single player" -> "Single-player"
        "multi player", "multiplayer" -> "Multiplayer"
        "controller", "gamepad" -> "Controller"
        "keyboard mouse", "mouse keyboard" -> "Mouse and keyboard"
        else -> compact.split(" ").joinToString(" ") { word ->
            if (word.length <= 3 && word.all { it.isUpperCase() || it.isDigit() }) {
                word
            } else {
                word.lowercase(Locale.US).replaceFirstChar { char -> char.titlecase(Locale.US) }
            }
        }
    }
}

private fun isNoisyGameTag(label: String): Boolean {
    val normalized = label.trim().lowercase(Locale.US)
    return normalized.isBlank() ||
        normalized == "unknown" ||
        normalized == "gfn" ||
        normalized == "nvidia" ||
        normalized.contains("sku based tag") ||
        normalized.contains("catalog")
}

@Composable
private fun CompactDetailRows(game: GameInfo) {
    val rows = gameDetailRows(game).take(4)
    if (rows.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            DetailRow(row = row, compact = true)
        }
    }
}

@Composable
private fun DetailRows(game: GameInfo) {
    val rows = gameDetailRows(game)
    if (rows.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            DetailRow(row = row, compact = false)
        }
    }
}

private data class GameDetailRow(
    val label: String,
    val value: String,
    val copyValue: String? = null,
)

private fun gameDetailRows(game: GameInfo): List<GameDetailRow> =
    listOfNotNull(
        game.playabilityState?.takeIf { it.isNotBlank() }?.let { GameDetailRow("Status", formatGameMetadataLabel(it)) },
        gameAppIdForDetails(game)?.let { GameDetailRow("App ID", it, copyValue = it) },
        game.contentRatings.takeIf { it.isNotEmpty() }?.joinToString(", ")?.let { GameDetailRow("Rating", it) },
        game.lastPlayed?.takeIf { it.isNotBlank() }?.let { GameDetailRow("Last played", it) },
        game.availableStores.takeIf { it.isNotEmpty() }?.map(::gameStoreDisplayName)?.distinct()?.joinToString(", ")?.let { GameDetailRow("Stores", it) },
    )

private fun gameAppIdForDetails(game: GameInfo): String? =
    game.launchAppId?.takeIf { it.isNotBlank() }
        ?: game.variants.firstNotNullOfOrNull { variant -> variant.id.takeIf { it.isNotBlank() && it.all(Char::isDigit) } }
        ?: game.uuid?.takeIf { it.isNotBlank() }
        ?: game.id.takeIf { it.isNotBlank() }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DetailRow(row: GameDetailRow, compact: Boolean) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val shape = RoundedCornerShape(if (compact) 10.dp else 12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PanelAlt)
            .combinedClickable(
                onClick = {},
                onLongClick = row.copyValue?.let { value ->
                    {
                        clipboard.setText(AnnotatedString(value))
                        Toast.makeText(context, context.getString(R.string.toast_app_id_copied), Toast.LENGTH_SHORT).show()
                    }
                },
            )
            .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 7.dp else 10.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp),
    ) {
        Text(
            row.label,
            color = TextMuted,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(if (compact) 82.dp else 92.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            if (row.copyValue != null) "${row.value}" else row.value,
            color = TextPrimary,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun gameMatchesSearch(game: GameInfo, query: String): Boolean {
    val normalized = query.trim().lowercase()
    if (normalized.isBlank()) return true
    val haystack = buildString {
        append(game.title).append(' ')
        append(game.description.orEmpty()).append(' ')
        append(game.longDescription.orEmpty()).append(' ')
        append(game.publisherName.orEmpty()).append(' ')
        append(game.genres.joinToString(" ")).append(' ')
        append(game.featureLabels.joinToString(" ")).append(' ')
        append(displayStoresForGame(game))
    }.lowercase()
    return normalized.split(Regex("\\s+")).all { it in haystack }
}

private fun favoriteOrderedGames(games: List<GameInfo>, favoriteIds: List<String>): List<GameInfo> {
    val favoriteSet = favoriteIds.toSet()
    val favorites = games.filter { it.id in favoriteSet }
    return if (favorites.isNotEmpty()) favorites + games.filterNot { it.id in favoriteIds } else games
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun StoreLaunchSelector(
    game: GameInfo,
    defaultVariantId: String?,
    onLaunch: (GameInfo, GameVariant) -> Unit,
    onSetDefaultStore: (String, String?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val variants = remember(game) { launchableGameVariants(game.variants) }
    val context = LocalContext.current
    val initialVariantId = remember(game.id, defaultVariantId, variants) {
        defaultVariantId?.takeIf { savedId -> variants.any { it.id == savedId } }
            ?: variants.firstOrNull()?.id
    }
    var selectedVariantId by remember(game.id, initialVariantId) { mutableStateOf(initialVariantId) }
    var rememberDefaultStore by remember(game.id, defaultVariantId) { mutableStateOf(defaultVariantId != null) }
    val selectedVariant = variants.firstOrNull { it.id == selectedVariantId }
    val continueFocusRequester = remember(game.id) { FocusRequester() }
    BackHandler(onBack = onDismiss)
    LaunchedEffect(game.id, variants.size) {
        if (variants.isNotEmpty()) {
            runCatching { continueFocusRequester.requestFocus() }
        }
    }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .lockedFocusGroup()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(enabled = false) {},
    ) {
        val phoneLandscape = isPhoneLandscape(maxWidth, maxHeight)
        val landscape = maxWidth > maxHeight
        Box(
            Modifier.fillMaxSize(),
            contentAlignment = if (phoneLandscape) Alignment.CenterEnd else Alignment.Center,
        ) {
            Card(
                modifier = modifier
                    .then(
                        if (phoneLandscape) {
                            Modifier
                                .padding(end = 12.dp)
                                .fillMaxWidth(0.9f)
                                .fillMaxHeight(0.9f)
                        } else {
                            Modifier
                                .fillMaxWidth(if (landscape) 0.78f else 0.92f)
                                .fillMaxHeight(if (landscape) 0.86f else 0.64f)
                        },
                    ),
                colors = CardDefaults.cardColors(containerColor = Panel, contentColor = TextPrimary),
                shape = RoundedCornerShape(22.dp),
            ) {
                if (phoneLandscape) {
                    Row(
                        Modifier.fillMaxSize().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LaunchGameSummary(
                            game = game,
                            subtitle = stringResource(R.string.store_selector_choose_launcher),
                            modifier = Modifier
                                .width(190.dp)
                                .fillMaxHeight(),
                        )
                        StoreLaunchOptionsColumn(
                            variants = variants,
                            selectedVariantId = selectedVariantId,
                            defaultVariantId = defaultVariantId,
                            rememberDefaultStore = rememberDefaultStore,
                            selectedVariant = selectedVariant,
                            continueFocusRequester = continueFocusRequester,
                            onSelectVariant = { selectedVariantId = it },
                            onRememberDefaultStoreChange = { rememberDefaultStore = it },
                            onDismiss = onDismiss,
                            onContinue = { variant ->
                                if (rememberDefaultStore || defaultVariantId != null) {
                                    onSetDefaultStore(game.id, if (rememberDefaultStore) variant.id else null)
                                }
                                if (rememberDefaultStore) {
                                    Toast.makeText(context, context.getString(R.string.store_selector_long_press_tip), Toast.LENGTH_LONG).show()
                                }
                                onLaunch(game, variant)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                } else {
                    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UrlImage(
                                game.imageUrl,
                                Modifier
                                    .width(58.dp)
                                    .height(76.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                thumbnailSize = 240,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(game.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(stringResource(R.string.store_selector_choose_launcher), color = TextMuted, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        StoreLaunchOptionsColumn(
                            variants = variants,
                            selectedVariantId = selectedVariantId,
                            defaultVariantId = defaultVariantId,
                            rememberDefaultStore = rememberDefaultStore,
                            selectedVariant = selectedVariant,
                            continueFocusRequester = continueFocusRequester,
                            onSelectVariant = { selectedVariantId = it },
                            onRememberDefaultStoreChange = { rememberDefaultStore = it },
                            onDismiss = onDismiss,
                            onContinue = { variant ->
                                if (rememberDefaultStore || defaultVariantId != null) {
                                    onSetDefaultStore(game.id, if (rememberDefaultStore) variant.id else null)
                                }
                                if (rememberDefaultStore) {
                                    Toast.makeText(context, context.getString(R.string.store_selector_long_press_tip), Toast.LENGTH_LONG).show()
                                }
                                onLaunch(game, variant)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LaunchGameSummary(game: GameInfo, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        UrlImage(
            game.imageUrl,
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp)),
            thumbnailSize = 480,
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(game.title, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = TextMuted, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun StoreLaunchOptionsColumn(
    variants: List<GameVariant>,
    selectedVariantId: String?,
    defaultVariantId: String?,
    rememberDefaultStore: Boolean,
    selectedVariant: GameVariant?,
    continueFocusRequester: FocusRequester,
    onSelectVariant: (String) -> Unit,
    onRememberDefaultStoreChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onContinue: (GameVariant) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(variants, key = { it.id }) { variant ->
                StoreLaunchVariantRow(
                    variant = variant,
                    selected = variant.id == selectedVariantId,
                    savedDefault = variant.id == defaultVariantId,
                    onClick = { onSelectVariant(variant.id) },
                )
            }
        }
        var checkFocused by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .onFocusChanged { checkFocused = it.isFocused }
                .background(if (checkFocused) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                .border(
                    width = 1.dp,
                    color = if (checkFocused) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = RoundedCornerShape(14.dp)
                )
                .clickable { onRememberDefaultStoreChange(!rememberDefaultStore) }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Checkbox(
                checked = rememberDefaultStore,
                onCheckedChange = onRememberDefaultStoreChange,
            )
            Text(
                stringResource(R.string.store_selector_default_checkbox),
                color = TextPrimary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.action_cancel))
            }
            Button(
                onClick = {
                    val variant = selectedVariant ?: return@Button
                    onContinue(variant)
                },
                enabled = selectedVariant != null,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(continueFocusRequester),
            ) {
                Text(stringResource(R.string.action_continue), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun StoreLaunchVariantRow(
    variant: GameVariant,
    selected: Boolean,
    savedDefault: Boolean,
    onClick: () -> Unit,
) {
    val badge = launcherBadgeForStoreKey(splitGameStoreKeys(variant.store).firstOrNull())
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .border(
                width = 2.dp,
                color = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = if (focused) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f) else if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else PanelAlt,
        contentColor = TextPrimary,
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ConnectorStoreIcon(badge)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(gameStoreDisplayName(variant.store), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val details = listOf(
                    if (savedDefault) stringResource(R.string.store_selector_default) else "",
                    variantDetailsText(variant),
                ).filter { it.isNotBlank() }.joinToString(" - ")
                if (details.isNotBlank()) {
                    Text(details, color = TextMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (selected) {
                Text(
                    stringResource(R.string.store_selector_selected),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun StreamScreen(state: OpenNowUiState, viewModel: OpenNowViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current
    val audioController = remember(context) { AndroidNerdAudioController(context.applicationContext) }
    val session = state.streamSession
    val game = state.streamGame
    val gameLayoutKey = game?.touchLayoutKey()
    val gameLayouts = state.settings.gameTouchLayouts[gameLayoutKey]
    val activeTouchLayout = gameLayouts?.selected
    val touchSettings = remember(state.settings.androidTouch, activeTouchLayout) {
        state.settings.touchSettingsFor(activeTouchLayout)
    }
    var streamState by remember { mutableStateOf("Preparing") }
    var initialVideoFrameRendered by remember(session?.sessionId) { mutableStateOf(false) }
    val markInitialVideoFrameRendered by rememberUpdatedState<() -> Unit> {
        initialVideoFrameRendered = true
    }
    var controlsOpen by remember { mutableStateOf(false) }
    var exitConfirmOpen by remember { mutableStateOf(false) }
    var keyboardOpen by remember { mutableStateOf(false) }
    var keyboardText by remember { mutableStateOf("") }
    // NanaPlay 1.0.26: floating in-stream browser.
    var browserOpen by remember { mutableStateOf(false) }
    var audioMuted by remember { mutableStateOf(false) }
    var touchLayoutEditing by remember(gameLayoutKey, activeTouchLayout?.id) { mutableStateOf(false) }
    var streamGuideOpen by remember(session?.sessionId) { mutableStateOf(false) }
    var streamGuideStep by remember(session?.sessionId) { mutableStateOf(StreamGuideStep.OpenControls) }
    var statsVisible by remember(state.settings.showStatsOnLaunch) { mutableStateOf(state.settings.showStatsOnLaunch) }
    var streamStats by remember { mutableStateOf(StreamRuntimeStats()) }
    val decodedResolution by remember { derivedStateOf { streamStats.resolution } }
    var videoTransportFallbackReason by remember { mutableStateOf<String?>(null) }
    var controllerMouseAssistEnabled by remember(session?.sessionId) { mutableStateOf(false) }
    var controllerMouseEmulationEnabled by remember(session?.sessionId) { mutableStateOf(state.settings.controllerMouseEmulation) }
    val streamReady = state.isNativeStreamReady()
    val tvProfile = state.androidTvProfile
    LaunchedEffect(session?.sessionId) {
        videoTransportFallbackReason = null
    }
    val physicalControllerConnected = rememberPhysicalControllerConnected(enabled = streamReady)
    var showTouchControlsWithPhysicalController by remember(session?.sessionId) { mutableStateOf(false) }
    var physicalControllerPromptOpen by remember(session?.sessionId) { mutableStateOf(false) }
    var physicalControllerPromptHandled by remember(session?.sessionId) { mutableStateOf(false) }
    var physicalControllerPromptDoNotShowAgain by remember(session?.sessionId) { mutableStateOf(false) }
    val touchInputEnabled = !state.androidPictureInPictureActive
    val touchControlsSuppressedByPhysicalController =
        physicalControllerConnected &&
            state.settings.androidTouch.enabled &&
            !showTouchControlsWithPhysicalController
    // The gamepad overlay and native touch want the same fingers. Native touch wins where it
    // applies: the game is showing its own touch UI, so a virtual pad on top of it is in the way.
    // But if the user explicitly toggles touch controls ON (FAB or panel), their choice wins.
    var touchControlsForceShown by remember(session?.sessionId) { mutableStateOf(false) }
    val nativeTouchActive = !tvProfile && shouldUseNativeTouch(state.settings.androidTouch.nativeTouchMode, state.streamGame)
    val touchControlsVisible = shouldShowAndroidTouchControls(
        tvProfile = tvProfile,
        touchInputEnabled = touchInputEnabled,
        touchControlsEnabled = state.settings.androidTouch.enabled,
        suppressedByPhysicalController = touchControlsSuppressedByPhysicalController,
    ) && (!nativeTouchActive || touchControlsForceShown)
    val fallbackSessionStartedAtMs = remember(session?.sessionId) { System.currentTimeMillis() }
    val sessionStartedAtMs = session?.timerStartedAtMs ?: fallbackSessionStartedAtMs
    var timerNowMs by remember(session?.sessionId) { mutableStateOf(System.currentTimeMillis()) }
    val smartSessionLimit = smartSessionLimitFor(state.subscriptionInfo, state.authSession?.user?.membershipTier)
    val buttonToneEnabled = state.settings.controllerUiSounds
    val stretchToFit = state.settings.stretchStreamToFit
    val playButtonTone = {
        audioController.playButtonTone(buttonToneEnabled)
    }
    val launchStreamSettings = state.activeStreamSettings ?: state.settings.stream
    // activeStreamSettings tracks the transport profile and can deliberately
    // change during safe-codec recovery. Keep the original launch profile so
    // requested, server-selected, decoded, and recovery modes remain distinct.
    val requestedStreamSettings = remember(session?.sessionId) { launchStreamSettings }
    val microphoneRequested = launchStreamSettings.microphoneMode != MicrophoneMode.Disabled
    val initialMicrophonePermissionGranted = remember(session?.sessionId, microphoneRequested) {
        !microphoneRequested ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }
    var microphonePermissionGranted by remember(session?.sessionId, microphoneRequested) {
        mutableStateOf(initialMicrophonePermissionGranted)
    }
    var microphonePermissionResolved by remember(session?.sessionId, microphoneRequested) {
        mutableStateOf(!microphoneRequested || initialMicrophonePermissionGranted)
    }
    var microphoneEnabled by remember(session?.sessionId) { mutableStateOf(false) }
    val microphonePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        microphonePermissionGranted = granted
        microphonePermissionResolved = true
        if (!granted) {
            Toast.makeText(
                context,
                context.getString(R.string.settings_microphone_permission_denied),
                Toast.LENGTH_LONG,
            ).show()
        }
    }
    val streamSettings = launchStreamSettings.copy(
        mouseSensitivity = state.settings.stream.mouseSensitivity,
        mouseAcceleration = state.settings.stream.mouseAcceleration,
        streamSharpeningEnabled = launchStreamSettings.streamSharpeningEnabled && state.settings.stream.streamSharpeningEnabled,
        streamSharpeningAmount = state.settings.stream.streamSharpeningAmount,
        mouseScrollSensitivity = state.settings.stream.mouseScrollSensitivity,
    )
    val statsAlignment = when (state.settings.streamStatsPosition) {
        StreamStatsPosition.Left -> Alignment.TopStart
        StreamStatsPosition.Center -> Alignment.TopCenter
        StreamStatsPosition.Right -> Alignment.TopEnd
    }
    val dismissStreamGuide = {
        streamGuideOpen = false
        if (!state.settings.androidStreamGuideDismissed) {
            viewModel.updateSettings(state.settings.copy(androidStreamGuideDismissed = true))
        }
    }
    val openControlsForGuide = {
        keyboardOpen = false
        touchLayoutEditing = false
        exitConfirmOpen = false
        physicalControllerPromptOpen = false
        if (streamGuideOpen && streamGuideStep == StreamGuideStep.OpenControls) {
            streamGuideStep = StreamGuideStep.PressDone
        }
        controlsOpen = true
    }
    LaunchedEffect(state.remoteStreamMenuRequestToken) {
        if (state.remoteStreamMenuRequestToken > 0 && streamReady) {
            openControlsForGuide()
        }
    }
    LaunchedEffect(state.remoteStatsToggleRequestToken) {
        if (state.remoteStatsToggleRequestToken > 0 && streamReady) {
            statsVisible = !statsVisible
        }
    }
    val streamOverlayOpen = controlsOpen || exitConfirmOpen || keyboardOpen || streamGuideOpen || physicalControllerPromptOpen || touchLayoutEditing || browserOpen
    val externalMousePassthroughActive = streamReady && !streamOverlayOpen
    val handleStreamBack = {
        when {
            streamGuideOpen && streamGuideStep == StreamGuideStep.OpenControls -> openControlsForGuide()
            streamGuideOpen && streamGuideStep == StreamGuideStep.PressDone && controlsOpen -> {
                controlsOpen = false
                dismissStreamGuide()
            }
            streamGuideOpen -> dismissStreamGuide()
            browserOpen -> browserOpen = false
            exitConfirmOpen -> exitConfirmOpen = false
            keyboardOpen -> keyboardOpen = false
            physicalControllerPromptOpen -> physicalControllerPromptOpen = false
            touchLayoutEditing -> touchLayoutEditing = false
            controlsOpen -> controlsOpen = false
            else -> controlsOpen = true
        }
    }
    BackHandler(enabled = streamReady) {
        handleStreamBack()
    }
    BackHandler(enabled = state.videoOfferTimeout) {
        viewModel.retryWithAnotherServer()
    }
    val client = remember {
        NativeStreamClient(
            context = context.applicationContext,
            // F1: read once at construction from the same settings the ViewModel holds.
            lowLatencyGameAudio = state.settings.lowLatencyGameAudio,
            nativeLowLatencyDecoder = state.settings.nativeLowLatencyDecoder,
            onState = {
                streamState = it
                viewModel.recordNativeStreamState(it)
                if (it == "Streaming") viewModel.markStreamConnected()
            },
            onError = {
                streamState = it
                viewModel.markStreamError(it)
            },
            onVideoTransportFallbackApplied = { reason, fallback ->
                streamState = reason
                videoTransportFallbackReason = reason
                viewModel.recordLocalVideoTransportFallback(reason, fallback)
            },
            onSessionRecoveryRequired = {
                streamState = it
                viewModel.recoverStreamSession(it)
            },
            onFirstVideoFrameRendered = {
                markInitialVideoFrameRendered()
            },
            onStats = {
                streamStats = it
                viewModel.updateStreamRuntimeStats(it)
            },
            onControllerMouseAssistChanged = {
                controllerMouseAssistEnabled = it
            },
            onStreamStopped = {
                viewModel.stopStream()
            },
        )
    }
    val setControllerMouseEmulation: (Boolean) -> Unit = { enabled ->
        controllerMouseEmulationEnabled = enabled
        client.setControllerMouseEmulationActive(enabled)
    }
    // Restoring touch controls while mouse emulation is active must also hand controller input back to gamepad mode.
    val toggleTouchGamepadControls = {
        val restoringGamepad = controllerMouseEmulationEnabled
        if (restoringGamepad) {
            setControllerMouseEmulation(false)
        }
        val shouldEnable = if (restoringGamepad) true else !state.settings.androidTouch.enabled
        if (physicalControllerConnected && shouldEnable) {
            showTouchControlsWithPhysicalController = true
        }
        touchControlsForceShown = shouldEnable
        if (state.settings.androidTouch.enabled != shouldEnable) {
            viewModel.updateSettingsTransform {
                it.copy(androidTouch = it.androidTouch.copy(enabled = shouldEnable))
            }
        }
    }

    // ---- Stream recording ----
    val recordingPhase by client.recordingPhase.collectAsStateWithLifecycle()
    val currentRecordingSessionId by rememberUpdatedState(session?.sessionId)
    val currentRecordingStreamReady by rememberUpdatedState(streamReady)
    var pendingRecordingSessionId by remember(session?.sessionId) { mutableStateOf<String?>(null) }
    var pendingRecordingFileName by remember(session?.sessionId) { mutableStateOf<String?>(null) }
    var recordingOutputPending by remember(session?.sessionId) { mutableStateOf(false) }
    val recordingScope = rememberCoroutineScope()
    fun startRecordingInFolder(folder: String, requestedSessionId: String, fileName: String) {
        if (recordingOutputPending) return
        recordingOutputPending = true
        recordingScope.launch {
            var createdUri: Uri? = null
            var started = false
            try {
                val uri = withContext(Dispatchers.IO) {
                    RecordingDestination.createFile(context, folder, fileName).also { createdUri = it }
                }
                val sameActiveSession = requestedSessionId == currentRecordingSessionId && currentRecordingStreamReady
                started = sameActiveSession && client.startStreamRecording(uri)
                if (sameActiveSession && !started && client.recordingError.value.isNullOrBlank()) {
                    Toast.makeText(context, R.string.stream_record_unavailable, Toast.LENGTH_LONG).show()
                }
            } catch (error: Exception) {
                if (error !is CancellationException) {
                    Toast.makeText(context, R.string.stream_record_folder_failed, Toast.LENGTH_LONG).show()
                }
            } finally {
                if (!started) {
                    withContext(NonCancellable + Dispatchers.IO) {
                        createdUri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
                    }
                }
                recordingOutputPending = false
            }
        }
    }
    val recordingFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        val requestedSessionId = pendingRecordingSessionId
        val fileName = pendingRecordingFileName
        pendingRecordingSessionId = null
        pendingRecordingFileName = null
        if (uri != null && requestedSessionId != null && fileName != null) {
            if (RecordingDestination.rememberFolder(context, uri)) {
                viewModel.updateSettings(state.settings.copy(recordingDirectoryUri = uri.toString()))
                startRecordingInFolder(uri.toString(), requestedSessionId, fileName)
            } else {
                Toast.makeText(context, R.string.stream_record_folder_permission_failed, Toast.LENGTH_LONG).show()
            }
        }
    }
    fun toggleStreamRecording() {
        when (recordingPhase) {
            StreamRecorderPhase.Recording -> client.stopStreamRecording()
            StreamRecorderPhase.Starting, StreamRecorderPhase.Finalizing -> Unit
            else -> {
                if (recordingOutputPending || pendingRecordingSessionId != null) {
                    Unit
                } else if (client.canStartStreamRecording()) {
                    val safeTitle = game?.title
                        ?.replace(Regex("[^\\p{L}\\p{N}._-]+"), "_")
                        ?.take(48)
                        .orEmpty()
                        .ifBlank { "Game" }
                    session?.sessionId?.let { activeSessionId ->
                        val fileName = "NanaPlay_${safeTitle}_${System.currentTimeMillis()}.mp4"
                        val folder = state.settings.recordingDirectoryUri
                        if (folder != null) {
                            startRecordingInFolder(folder, activeSessionId, fileName)
                        } else {
                            pendingRecordingSessionId = activeSessionId
                            pendingRecordingFileName = fileName
                            recordingFolderLauncher.launch(null)
                        }
                    }
                } else {
                    Toast.makeText(context, context.getString(R.string.stream_record_unavailable), Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    LaunchedEffect(client) {
        client.recordingError.collect { error ->
            if (!error.isNullOrBlank()) {
                Toast.makeText(context, context.getString(R.string.stream_record_failed), Toast.LENGTH_LONG).show()
            }
        }
    }

    // ---- Stream screenshot ----
    var pendingScreenshotFileName by remember(session?.sessionId) { mutableStateOf<String?>(null) }
    fun captureScreenshotInFolder(folder: String, fileName: String) {
        if (!client.canCaptureScreenshot()) {
            Toast.makeText(context, R.string.stream_screenshot_unavailable, Toast.LENGTH_LONG).show()
            return
        }
        client.captureScreenshot(folder, fileName) { ok ->
            Toast.makeText(
                context,
                if (ok) R.string.stream_screenshot_saved else R.string.stream_screenshot_failed,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    val screenshotFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        val fileName = pendingScreenshotFileName
        pendingScreenshotFileName = null
        if (uri != null && fileName != null) {
            if (RecordingDestination.rememberFolder(context, uri)) {
                viewModel.updateSettings(state.settings.copy(recordingDirectoryUri = uri.toString()))
                captureScreenshotInFolder(uri.toString(), fileName)
            } else {
                Toast.makeText(context, R.string.stream_record_folder_permission_failed, Toast.LENGTH_LONG).show()
            }
        }
    }
    fun takeScreenshot() {
        if (pendingScreenshotFileName != null) return
        if (!client.canCaptureScreenshot()) {
            Toast.makeText(context, R.string.stream_screenshot_unavailable, Toast.LENGTH_LONG).show()
            return
        }
        val safeTitle = game?.title
            ?.replace(Regex("[^\\p{L}\\p{N}._-]+"), "_")
            ?.take(48)
            .orEmpty()
            .ifBlank { "Game" }
        val fileName = "NanaPlay_${safeTitle}_${System.currentTimeMillis()}.png"
        val folder = state.settings.recordingDirectoryUri
        if (folder != null) {
            captureScreenshotInFolder(folder, fileName)
        } else {
            pendingScreenshotFileName = fileName
            // F-01 fix: actually open the folder picker, otherwise the screenshot
            // feature silently dies on first use when no folder is set yet.
            screenshotFolderLauncher.launch(null)
        }
    }

    // ---- NanaPlay 1.0.39: tap-to-translate (removed 1.0.60 — dead code) ----

    DisposableEffect(Unit) {
        val decor = activity?.window?.decorView
        NativeStreamInputRouter.attach(client)
        NativeStreamInputRouter.setAndroidTvProfile(tvProfile)
        NativeStreamInputRouter.setOverlayShortcutButton(state.settings.stream.overlayShortcutButton)
        onDispose {
            if (Build.VERSION.SDK_INT >= 26) {
                decor?.releasePointerCapture()
            }
            NativeStreamInputRouter.clearUiTouchPassthroughBounds()
            NativeStreamInputRouter.clearStreamPanelTouchPassthroughBounds()
            NativeStreamInputRouter.setSystemMenuHandler(null)
            NativeStreamInputRouter.setSystemBackHandler(null)
            NativeStreamInputRouter.resetOverlayShortcut()
            NativeStreamInputRouter.setAndroidTvProfile(false)
            NativeStreamInputRouter.setStreamUiActive(false)
            NativeStreamInputRouter.detach(client)
            client.release()
        }
    }
    DisposableEffect(audioController) {
        onDispose {
            audioController.release()
        }
    }

    LaunchedEffect(state.settings.stream.overlayShortcutButton) {
        NativeStreamInputRouter.setOverlayShortcutButton(state.settings.stream.overlayShortcutButton)
    }

    LaunchedEffect(streamReady, streamOverlayOpen, streamGuideOpen, streamGuideStep, touchLayoutEditing) {
        NativeStreamInputRouter.setStreamUiActive(streamReady && streamOverlayOpen)
        NativeStreamInputRouter.setSystemMenuHandler {
            openControlsForGuide()
        }
        NativeStreamInputRouter.setSystemBackHandler {
            handleStreamBack()
        }
    }

    LaunchedEffect(client, tvProfile) {
        client.updateAndroidTvProfile(tvProfile)
        client.updateControllerMouseAssistAutoArm(tvProfile)
    }

    MobileGyroscopeAim(
        client = client,
        settings = state.settings.androidTouch,
        active = streamReady && !streamOverlayOpen && !state.androidPictureInPictureActive,
    )

    LaunchedEffect(streamReady, state.settings.androidStreamGuideDismissed, session?.sessionId) {
        val shouldOpenGuide = streamReady && !state.settings.androidStreamGuideDismissed
        streamGuideOpen = shouldOpenGuide
        if (shouldOpenGuide) {
            streamGuideStep = StreamGuideStep.OpenControls
            // 1.0.33: mark dismissed the moment it shows — it must never
            // reappear (e.g. after dragging the quick-access bar), even if
            // the user never taps Skip/Open controls.
            viewModel.updateSettingsTransform { it.copy(androidStreamGuideDismissed = true) }
        }
    }

    LaunchedEffect(controlsOpen, streamGuideOpen, streamGuideStep) {
        if (controlsOpen && streamGuideOpen && streamGuideStep == StreamGuideStep.OpenControls) {
            streamGuideStep = StreamGuideStep.PressDone
        }
    }

    LaunchedEffect(
        physicalControllerConnected,
        touchControlsSuppressedByPhysicalController,
        streamGuideOpen,
        controlsOpen,
        exitConfirmOpen,
        keyboardOpen,
    ) {
        if (!physicalControllerConnected) {
            showTouchControlsWithPhysicalController = false
            physicalControllerPromptOpen = false
            return@LaunchedEffect
        }
        if (
            !tvProfile &&
            touchControlsSuppressedByPhysicalController &&
            !state.settings.androidPhysicalControllerPromptDismissed &&
            !physicalControllerPromptHandled &&
            !streamGuideOpen &&
            !controlsOpen &&
            !exitConfirmOpen &&
            !keyboardOpen
        ) {
            physicalControllerPromptOpen = true
        }
    }

    LaunchedEffect(streamReady, state.settings.sessionCounterEnabled, session?.sessionId, sessionStartedAtMs, smartSessionLimit) {
        var previousRemainingSeconds: Int? = null
        val sentSessionWarnings = mutableSetOf<Int>()
        while (streamReady && state.settings.sessionCounterEnabled) {
            val nowMs = System.currentTimeMillis()
            timerNowMs = nowMs
            val remainingSeconds = sessionRemainingSeconds(smartSessionLimit, sessionStartedAtMs, nowMs)
            sessionWarningThresholdCrossed(previousRemainingSeconds, remainingSeconds)?.let { thresholdSeconds ->
                if (sentSessionWarnings.add(thresholdSeconds)) {
                    Toast.makeText(
                        context,
                        "${formatSessionWarningThreshold(thresholdSeconds)} left in this session",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            previousRemainingSeconds = remainingSeconds
            delay(1000L)
        }
    }

    // Also gated on nativeTouchActive: dispatchTouch would take the native branch first anyway, but
    // leaving two input modes both flagged "enabled" is how they end up fighting later.
    LaunchedEffect(streamReady, touchInputEnabled, state.settings.androidTouch.mousePad, nativeTouchActive) {
        NativeStreamInputRouter.setTouchMouseEnabled(
            streamReady && touchInputEnabled && state.settings.androidTouch.mousePad && !nativeTouchActive,
        )
    }
    // Gated on touchInputEnabled as well as the setting: finger touches already stop at
    // setTouchMouseEnabled during PiP, but external mouse and touchpad events reach direct click
    // through their own path and would otherwise be mapped against the tiny PiP window.
    LaunchedEffect(state.settings.androidTouch.mouseDirectClick, touchInputEnabled) {
        NativeStreamInputRouter.setMouseDirectClick(
            state.settings.androidTouch.mouseDirectClick && touchInputEnabled,
        )
    }
    val screenDensity = LocalDensity.current.density
    LaunchedEffect(state.settings.androidTouch.slideDirectClick, touchInputEnabled, screenDensity) {
        NativeStreamInputRouter.setSlideDirectClick(
            state.settings.androidTouch.slideDirectClick && touchInputEnabled,
            screenDensity,
        )
    }
    LaunchedEffect(streamReady, touchInputEnabled, state.settings.androidTouch.nativeTouchMode, state.streamGame?.id) {
        val game = state.streamGame
        val wanted = !tvProfile && shouldUseNativeTouch(state.settings.androidTouch.nativeTouchMode, game)
        val enabled = streamReady && touchInputEnabled && wanted
        NativeStreamInputRouter.setNativeTouchEnabled(enabled)
        // Records what the catalog says about this game even when we leave touch off, so the fixed
        // list in NativeTouchGames.kt can be filled in — and eventually retired — from real data.
        if (game != null && streamReady) {
            NativeInputDiagnostics.add(nativeTouchDiagnostics(game, enabled))
        }
    }

    LaunchedEffect(streamReady, touchInputEnabled, state.settings.androidTouch.mousePad, nativeTouchActive, controlsOpen, exitConfirmOpen, keyboardOpen, streamGuideOpen, touchControlsVisible) {
        NativeStreamInputRouter.setCaptureAllTouch(
            streamReady &&
                touchInputEnabled &&
                (state.settings.androidTouch.mousePad || nativeTouchActive) &&
                !controlsOpen &&
                !exitConfirmOpen &&
                !keyboardOpen &&
                !streamGuideOpen,
        )
    }
    DisposableEffect(Unit) {
        onDispose {
            NativeStreamInputRouter.setCaptureAllTouch(false)
        }
    }

    LaunchedEffect(state.settings.phoneRumbleFallback) {
        client.updateHapticsSettings(state.settings.phoneRumbleFallback)
    }
    LaunchedEffect(streamReady, microphoneRequested, microphonePermissionResolved, session?.sessionId) {
        if (streamReady && microphoneRequested && !microphonePermissionResolved) {
            microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    LaunchedEffect(
        session,
        streamReady,
        microphonePermissionGranted,
        microphonePermissionResolved,
    ) {
        if (session != null && streamReady && microphonePermissionResolved) {
            val captureMicrophone = shouldCaptureMicrophone(
                mode = launchStreamSettings.microphoneMode,
                permissionGranted = microphonePermissionGranted,
            )
            microphoneEnabled = captureMicrophone
            client.setMicrophoneEnabled(captureMicrophone)
            client.start(
                session,
                launchStreamSettings.copy(
                    microphoneMode = if (captureMicrophone) {
                        launchStreamSettings.microphoneMode
                    } else {
                        MicrophoneMode.Disabled
                    },
                ),
            )
        }
    }
    LaunchedEffect(client, controllerMouseEmulationEnabled, streamReady) {
        if (streamReady) {
            client.setControllerMouseEmulationActive(controllerMouseEmulationEnabled)
        }
    }
    val activeStreamMode = activeStreamModeStatus(
        requestedSettings = requestedStreamSettings,
        transportSettings = launchStreamSettings,
        decodedResolution = decodedResolution,
        serverNegotiatedResolution = session?.monitorSnapshot?.returnedResolution
            ?: session?.negotiatedStreamProfile?.resolution,
        serverFinalSelectedResolution = session?.monitorSnapshot?.finalSelectedResolution,
    )
    LaunchedEffect(
        session?.sessionId,
        streamReady,
        activeStreamMode,
    ) {
        if (streamReady && activeStreamMode != null) {
            viewModel.recordActiveStreamMode(activeStreamMode)
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (state.activeSessionDecision != null) {
            ActiveSessionDecisionScreen(
                state = state,
                onResumeSession = viewModel::resumeActiveSession,
                onReplaceSession = viewModel::terminateActiveSessionAndStartNew,
                onCancel = viewModel::dismissActiveSessionDecision,
            )
        } else if (session == null && state.streamStatus != "idle") {
            QueueLoadingScreen(state, viewModel)
        } else if (session == null) {
            NoActiveStreamScreen(
                canResumeSession = state.activeSession != null,
                canEndSession = state.authSession != null,
                onBack = { viewModel.setPage(AppPage.Home) },
                onResumeSession = viewModel::resumeActiveSession,
                onEndSession = viewModel::stopStream,
            )
        } else if (!streamReady) {
            QueueLoadingScreen(state, viewModel)
        } else {
            StreamVideoSurface(
                client = client,
                settings = streamSettings,
                androidTouch = state.settings.androidTouch,
                decodedResolution = decodedResolution,
                serverNegotiatedResolution = session.negotiatedStreamProfile?.resolution,
                hideExternalMousePointer = externalMousePassthroughActive,
                streamStreaming = streamState == "Streaming",
                initialVideoFrameRendered = initialVideoFrameRendered,
                touchMouseEnabled = touchInputEnabled && state.settings.androidTouch.mousePad,
                pinchZoomEnabled = streamPinchZoomEnabled(
                    touchMouseEnabled = touchInputEnabled && state.settings.androidTouch.mousePad,
                    touchControllerVisible = touchControlsVisible,
                ),
                externalMouseRoot = activity?.window?.decorView,
                onMouseCaptureInput = { (activity as? MainActivity)?.enforceStreamSystemUiFromInput() },
                stretchToFit = stretchToFit,
            )
            if (statsVisible) {
                // Draggable status bar: drag to reposition, offset persists in settings.
                var statsDragOffset by remember(
                    state.settings.streamStatsOffsetX,
                    state.settings.streamStatsOffsetY,
                ) {
                    mutableStateOf(
                        Offset(
                            state.settings.streamStatsOffsetX,
                            state.settings.streamStatsOffsetY,
                        )
                    )
                }
                StreamStatsPill(
                    streamStats = streamStats,
                    streamSettings = launchStreamSettings,
                    style = state.settings.streamStatsStyle,
                    metrics = state.settings.streamStatsMetrics,
                    serverLocation = session.zone,
                    sessionLimit = smartSessionLimit,
                    sessionStartedAtMs = sessionStartedAtMs,
                    sessionNowMs = timerNowMs,
                    backgroundOpacity = state.settings.streamStatsBackgroundOpacity,
                    modifier = Modifier
                        .align(statsAlignment)
                        .offset {
                            IntOffset(
                                statsDragOffset.x.roundToInt(),
                                statsDragOffset.y.roundToInt(),
                            )
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = {
                                    viewModel.updateSettingsTransform {
                                        it.copy(
                                            streamStatsOffsetX = statsDragOffset.x,
                                            streamStatsOffsetY = statsDragOffset.y,
                                        )
                                    }
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                statsDragOffset += dragAmount
                            }
                        },
                )
            }
            if (activeStreamMode != null) {
                ActiveStreamModePill(
                    status = activeStreamMode,
                    recoveryReason = videoTransportFallbackReason,
                    bugReportSubmission = state.bugReportSubmission,
                    onBugReportSubmit = viewModel::submitBugReport,
                    onBugReportReset = viewModel::resetBugReportSubmission,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = if (statsVisible && statsAlignment == Alignment.TopCenter) 48.dp else 8.dp),
                )
            }
            if (state.thermalWarning) {
                val baseTopPadding = if (statsVisible && statsAlignment == Alignment.TopCenter) 48.dp else 8.dp
                val extraTopPadding = (if (activeStreamMode != null) 36.dp else 0.dp) +
                    (if (recordingPhase == StreamRecorderPhase.Recording) 36.dp else 0.dp)
                ThermalWarningPill(
                    tempC = state.thermalWarningTempC,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = baseTopPadding + extraTopPadding),
                )
            }
            if (recordingPhase == StreamRecorderPhase.Recording) {
                Surface(
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFFB3261E),
                    contentColor = Color.White,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(Modifier.size(8.dp).background(Color.White, RoundedCornerShape(999.dp)))
                        Text(stringResource(R.string.stream_record_active), fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (touchControlsVisible) {
                StreamTouchLayoutOverlay(
                    client = client,
                    touch = touchSettings.copy(enabled = true),
                    gameKey = gameLayoutKey,
                    layoutId = activeTouchLayout?.id,
                    viewModel = viewModel,
                    onButtonTone = {
                        if (state.settings.phoneRumbleFallback) {
                            view.performHapticFeedback(
                                android.view.HapticFeedbackConstants.KEYBOARD_TAP,
                                android.view.HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
                            )
                        }
                    },
                    layoutEditing = touchLayoutEditing,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
            AnimatedVisibility(
                visible = !initialVideoFrameRendered || state.videoOfferTimeout,
                enter = fadeIn(animationSpec = tween(180)) + scaleIn(initialScale = 0.96f),
                exit = fadeOut(animationSpec = tween(180)) + scaleOut(targetScale = 0.98f),
                modifier = Modifier.align(Alignment.Center),
            ) {
                if (state.videoOfferTimeout) {
                    ServerNotRespondingDialog(
                        game = game,
                        onTryAnotherServer = viewModel::retryWithAnotherServer,
                        onRequeue = viewModel::retryQueue,
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth(0.9f),
                    )
                } else {
                    InitialStreamConnectionOverlay(
                        gameTitle = game?.title,
                        status = initialStreamConnectionStatus(streamState),
                    )
                }
            }
            if (touchLayoutEditing) {
                TouchLayoutEditorPanel(
                    onDone = {
                        playButtonTone()
                        touchLayoutEditing = false
                    },
                    keyboardMode = touchSettings.keyboardModeEnabled,
                    canAddKeyboardButton = touchSettings.keyboardButtons.size < MAX_KEYBOARD_OVERLAY_BUTTONS,
                    onAddKeyboardButton = { actionId ->
                        newKeyboardOverlayButton(actionId)?.let { button ->
                            viewModel.updateTouchLayout(gameLayoutKey, activeTouchLayout?.id) {
                                it.withKeyboardButtonAdded(button)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (streamGuideOpen) {
                AnimatedLaunchOverlay(Modifier.align(Alignment.Center)) {
                    StreamFirstLaunchGuide(
                        step = streamGuideStep,
                        controlsOpen = controlsOpen,
                        touchControlsEnabled = touchControlsVisible,
                        onOpenControls = {
                            playButtonTone()
                            openControlsForGuide()
                        },
                        onSkip = {
                            playButtonTone()
                            controlsOpen = false
                            dismissStreamGuide()
                        },
                    )
                }
            }
            if (physicalControllerPromptOpen) {
                PhysicalControllerTouchControlsDialog(
                    doNotShowAgain = physicalControllerPromptDoNotShowAgain,
                    onDoNotShowAgainChange = { physicalControllerPromptDoNotShowAgain = it },
                    onOk = {
                        physicalControllerPromptHandled = true
                        physicalControllerPromptOpen = false
                        showTouchControlsWithPhysicalController = false
                        if (physicalControllerPromptDoNotShowAgain) {
                            viewModel.updateSettings(
                                state.settings.copy(androidPhysicalControllerPromptDismissed = true),
                            )
                        }
                    },
                    onUndo = {
                        physicalControllerPromptHandled = true
                        physicalControllerPromptOpen = false
                        showTouchControlsWithPhysicalController = true
                        if (physicalControllerPromptDoNotShowAgain) {
                            viewModel.updateSettings(
                                state.settings.copy(androidPhysicalControllerPromptDismissed = true),
                            )
                        }
                    },
                )
            }
            // A wash behind the panel. Backdrop blur is impossible here — the video is a
            // SurfaceView on its own hardware layer, which neither Modifier.blur nor RenderEffect
            // can sample across — so separation comes from a gradient plus the panel's own fill.
            AnimatedVisibility(
                visible = controlsOpen,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.matchParentSize(),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                1f to OpenNowPalette.StreamScrim,
                            ),
                        ),
                )
            }
            AnimatedVisibility(
                visible = controlsOpen,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 4 }) + scaleIn(initialScale = 0.96f),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 4 }) + scaleOut(targetScale = 0.96f),
                modifier = Modifier.align(Alignment.BottomEnd),
            ) {
                StreamControlsPanel(
                    gameTitle = game?.title ?: "Stream",
                    status = (state.queuePosition?.let { "Queue $it" } ?: streamState).takeUnless(::shouldHideStreamStatusText),
                    settings = state.settings,
                    tvProfile = tvProfile,
                    touchControlsVisible = touchControlsVisible,
                    controllerMouseAssistEnabled = controllerMouseAssistEnabled,
                    controllerMouseEmulationEnabled = controllerMouseEmulationEnabled,
                    showSessionTimer = state.settings.sessionCounterEnabled,
                    sessionTimerLimit = smartSessionLimit,
                    sessionStartedAtMs = sessionStartedAtMs,
                    sessionNowMs = timerNowMs,
                    audioMuted = audioMuted,
                    microphoneRequested = microphoneRequested,
                    microphonePermissionGranted = microphonePermissionGranted,
                    microphoneEnabled = microphoneEnabled,
                    statsVisible = statsVisible,
                    touchLayoutEditing = touchLayoutEditing,
                    recordingPhase = recordingPhase,
                    bugReportSubmission = state.bugReportSubmission,
                    bugReportPreflightProvider = {
                        buildBugReportPreflightDeck(
                            BugReportPreflightEvidence(
                                requestedSettings = requestedStreamSettings,
                                runtimeStats = streamStats,
                                runtimeDiagnostics = AndroidRuntimeDiagnostics.snapshot(context),
                                deliveredResolution = activeStreamMode?.displayedResolution
                                    ?: session.monitorSnapshot?.returnedResolution
                                    ?: streamStats.resolution,
                                deliveredCodec = activeStreamMode?.transportCodec?.name
                                    ?: streamStats.codec,
                                codecReport = state.codecReport,
                                androidTvProfile = tvProfile,
                                serverZone = session.zone,
                                inputDiagnostics = NativeInputDiagnostics.snapshot(),
                            ),
                        )
                    },
                    onAudioToggle = {
                        audioMuted = !audioMuted
                        client.setAudioMuted(audioMuted)
                    },
                    onRecordToggle = { toggleStreamRecording() },
                    onMicrophoneToggle = {
                        if (!microphonePermissionGranted) {
                            microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            microphoneEnabled = !microphoneEnabled
                            client.setMicrophoneEnabled(microphoneEnabled)
                        }
                    },
                    onStatsToggle = {
                        statsVisible = !statsVisible
                        viewModel.updateSettings(state.settings.copy(showStatsOnLaunch = statsVisible))
                    },
                    onStatsStyleCycle = {
                        viewModel.updateSettings(state.settings.copy(streamStatsStyle = state.settings.streamStatsStyle.next()))
                    },
                    onStatsPositionCycle = {
                        viewModel.updateSettings(state.settings.copy(streamStatsPosition = state.settings.streamStatsPosition.next()))
                    },
                    onStatsMetricsChange = { metrics ->
                        viewModel.updateSettings(state.settings.copy(streamStatsMetrics = metrics))
                    },
                    onPhoneRumbleFallbackToggle = {
                        viewModel.updateSettings(state.settings.copy(phoneRumbleFallback = !state.settings.phoneRumbleFallback))
                    },
                    onTouchLayoutEditingToggle = {
                        // 1.0.79: a locked layout cannot enter edit mode.
                        if (!touchSettings.layoutLocked) {
                            touchLayoutEditing = !touchLayoutEditing
                        }
                    },
                    onKeyboardOpen = {
                        controlsOpen = false
                        keyboardOpen = true
                    },
                    onEsc = { client.sendKeyCode(KeyEvent.KEYCODE_ESCAPE) },
                    onEnter = { client.sendKeyCode(KeyEvent.KEYCODE_ENTER) },
                    onBackspace = { client.sendKeyCode(KeyEvent.KEYCODE_DEL) },
                    onSteamMenuOpen = {
                        controlsOpen = false
                        client.openSteamMenu()
                    },
                    onControllerMouseAssistToggle = {
                        client.setControllerMouseAssistEnabled(!controllerMouseAssistEnabled)
                    },
                    onControllerMouseEmulationToggle = {
                        setControllerMouseEmulation(!controllerMouseEmulationEnabled)
                    },
                    onExit = {
                        controlsOpen = false
                        exitConfirmOpen = true
                    },
                    onTouchControlsToggle = toggleTouchGamepadControls,
                    onMousePadToggle = {
                        viewModel.updateSettings(
                            state.settings.copy(
                                androidTouch = state.settings.androidTouch.copy(mousePad = !state.settings.androidTouch.mousePad),
                            ),
                        )
                    },
                    onMouseDirectClickToggle = {
                        val newMouseDirectClick = !state.settings.androidTouch.mouseDirectClick
                        viewModel.updateSettings(
                            state.settings.copy(
                                androidTouch = state.settings.androidTouch.copy(
                                    mouseDirectClick = newMouseDirectClick,
                                    slideDirectClick = if (newMouseDirectClick) false else state.settings.androidTouch.slideDirectClick,
                                ),
                            ),
                        )
                    },
                    onSlideDirectClickToggle = {
                        val newSlideDirectClick = !state.settings.androidTouch.slideDirectClick
                        viewModel.updateSettings(
                            state.settings.copy(
                                androidTouch = state.settings.androidTouch.copy(
                                    slideDirectClick = newSlideDirectClick,
                                    mouseDirectClick = if (newSlideDirectClick) false else state.settings.androidTouch.mouseDirectClick,
                                ),
                            ),
                        )
                    },
                    onToggleTouchControllerStyle = {
                        viewModel.updateTouchLayout(gameLayoutKey, activeTouchLayout?.id) { touch ->
                            val nextStyle = if (touch.touchControllerStyle == TouchControllerStyle.V1) {
                                TouchControllerStyle.V2
                            } else {
                                TouchControllerStyle.V1
                            }
                            touch.copy(touchControllerStyle = nextStyle)
                        }
                    },
                    onJoystickModeToggle = {
                        viewModel.updateTouchLayout(gameLayoutKey, activeTouchLayout?.id) { touch ->
                            val nextMode = if (touch.joystickMode == TouchJoystickMode.Fixed) {
                                TouchJoystickMode.Dynamic
                            } else {
                                TouchJoystickMode.Fixed
                            }
                            touch.copy(joystickMode = nextMode)
                        }
                    },
                    onJoystickDeadZoneChange = { value ->
                        viewModel.updateTouchLayout(gameLayoutKey, activeTouchLayout?.id) {
                            it.copy(joystickDeadZone = value)
                        }
                    },
                    onSharpeningToggle = {
                        viewModel.updateStreamSettings { settings ->
                            settings.copy(streamSharpeningEnabled = !settings.streamSharpeningEnabled)
                        }
                    },
                    onSharpeningAmountChange = { value ->
                        viewModel.updateStreamSettings { settings ->
                            settings.copy(streamSharpeningAmount = value)
                        }
                    },
                    onStretchToFitToggle = {
                        val next = !state.settings.stretchStreamToFit
                        viewModel.updateSettings(
                            state.settings.copy(
                                legacyCropStreamToFill = false,
                                stretchStreamToFit = next,
                            ),
                        )
                    },
                    onQuickAccessBarToggle = {
                        viewModel.updateSettings(
                            state.settings.copy(
                                quickAccessBarVisible = !state.settings.quickAccessBarVisible,
                            ),
                        )
                    },
                    onTouchScaleChange = { value ->
                        viewModel.updateTouchLayout(gameLayoutKey, activeTouchLayout?.id) { it.copy(scale = value) }
                    },
                    onButtonScaleChange = { value ->
                        viewModel.updateTouchLayout(gameLayoutKey, activeTouchLayout?.id) { it.copy(buttonScale = value) }
                    },
                    onStickScaleChange = { value ->
                        viewModel.updateTouchLayout(gameLayoutKey, activeTouchLayout?.id) { it.copy(stickScale = value) }
                    },
                    onOpacityChange = { value ->
                        viewModel.updateTouchLayout(gameLayoutKey, activeTouchLayout?.id) { it.copy(opacity = value) }
                    },
                    onMouseSensitivityChange = { value ->
                        viewModel.updateStreamSettings { s -> s.copy(mouseSensitivity = value) }
                    },
                    onMouseScrollSensitivityChange = { value ->
                        viewModel.updateStreamSettings { s -> s.copy(mouseScrollSensitivity = value) }
                    },
                    onNativeTouchScrollScaleChange = { value ->
                        viewModel.updateSettingsTransform { it.copy(androidTouch = it.androidTouch.copy(nativeTouchScrollScale = value)) }
                    },
                    onNativeTouchJitterThresholdChange = { value ->
                        viewModel.updateSettingsTransform { it.copy(androidTouch = it.androidTouch.copy(nativeTouchJitterThresholdDp = value)) }
                    },
                    onTouchEdgePaddingChange = { value ->
                        viewModel.updateTouchLayout(gameLayoutKey, activeTouchLayout?.id) { it.copy(edgePaddingDp = value) }
                    },
                    onTouchBottomPaddingChange = { value ->
                        viewModel.updateTouchLayout(gameLayoutKey, activeTouchLayout?.id) { it.copy(bottomPaddingDp = value) }
                    },
                    onTouchLeftOffsetChange = { value ->
                        viewModel.updateTouchLayout(gameLayoutKey, activeTouchLayout?.id) { it.copy(leftOffsetYDp = value) }
                    },
                    onTouchRightOffsetChange = { value ->
                        viewModel.updateTouchLayout(gameLayoutKey, activeTouchLayout?.id) { it.copy(rightOffsetYDp = value) }
                    },
                    onTouchLayoutReset = {
                        viewModel.updateTouchLayout(gameLayoutKey, activeTouchLayout?.id) { it.withResetOffsets() }
                    },
                    onTouchLayoutLockChange = { locked ->
                        viewModel.updateTouchLayout(gameLayoutKey, activeTouchLayout?.id) { it.copy(layoutLocked = locked) }
                        // Leaving edit mode the moment the layout is locked.
                        if (locked) touchLayoutEditing = false
                    },
                    onKeyboardModeToggle = { enabled ->
                        viewModel.updateTouchLayout(gameLayoutKey, activeTouchLayout?.id) { it.copy(keyboardModeEnabled = enabled) }
                    },
                    touchSettings = touchSettings,
                    gameLayouts = if (gameLayoutKey == null || tvProfile) null else ({
                        key(gameLayoutKey) {
                            GameTouchLayoutPicker(
                                gameKey = gameLayoutKey,
                                gameTitle = game.title,
                                layouts = gameLayouts,
                                touchSettings = touchSettings,
                                keyboardOverlayActive = touchSettings.keyboardModeEnabled,
                                viewModel = viewModel,
                            )
                        }
                    }),
                    onBugReportSubmit = viewModel::submitBugReport,
                    onBugReportReset = viewModel::resetBugReportSubmission,
                    onButtonTone = playButtonTone,
                    highlightDone = streamGuideOpen && streamGuideStep == StreamGuideStep.PressDone,
                    onClose = {
                        controlsOpen = false
                        if (streamGuideOpen && streamGuideStep == StreamGuideStep.PressDone) {
                            dismissStreamGuide()
                        }
                    },
                )
            }
            if (keyboardOpen) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.ime
                                .union(WindowInsets.navigationBars)
                                .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                        ),
                ) {
                    AnimatedLaunchOverlay(Modifier.align(Alignment.BottomCenter)) {
                        StreamKeyboardBar(
                            text = keyboardText,
                            onTextChange = { keyboardText = it },
                            onSend = {
                                val text = keyboardText
                                if (text.isNotBlank()) {
                                    client.sendText(text)
                                    keyboardText = ""
                                    keyboardOpen = false
                                }
                            },
                            onBackspace = { client.sendKeyCode(KeyEvent.KEYCODE_DEL) },
                            onEnter = { client.sendKeyCode(KeyEvent.KEYCODE_ENTER) },
                            onEsc = { client.sendKeyCode(KeyEvent.KEYCODE_ESCAPE) },
                            onDone = { keyboardOpen = false },
                        )
                    }
                }
            }
            if (state.settings.quickAccessBarVisible) {
                QuickAccessFab(
                    fabXFraction = state.settings.quickAccessFabX,
                    fabYFraction = state.settings.quickAccessFabY,
                    touchControlsEnabled = state.settings.androidTouch.enabled,
                    keyboardOpen = keyboardOpen,
                    isRecording = recordingPhase == StreamRecorderPhase.Recording,
                    browserOpen = browserOpen,
                    onFabPositionChange = { x, y ->
                        // F-11: persist via the atomic update-transform, not replace(): the
                        // drag handler is captured by pointerInput(Unit) at first composition,
                        // so a stale state.settings.copy() here would revert every settings
                        // change made since (e.g. androidTouch.enabled, which hides the
                        // touch gamepad) on every drag-end. The transform runs on the
                        // store's latest value (it), never on a composition snapshot.
                        viewModel.updateSettingsTransform {
                            it.copy(quickAccessFabX = x, quickAccessFabY = y)
                        }
                    },
                    onToggleKeyboard = { keyboardOpen = !keyboardOpen },
                    onToggleTouchControls = toggleTouchGamepadControls,
                    onTakeScreenshot = { takeScreenshot() },
                    onToggleRecording = { toggleStreamRecording() },
                    onToggleBrowser = { browserOpen = !browserOpen },
                )
            }
            LaunchedEffect(browserOpen) {
                (activity as? MainActivity)?.enforceStreamSystemUiFromInput(bypassDebounce = true)
            }
            // NanaPlay 1.0.26: floating in-stream browser (interactive maps, etc.).
            if (browserOpen && !state.androidPictureInPictureActive) {
                NanaBrowserPanel(
                    onClose = { browserOpen = false },
                )
            }
            // 1.0.60: tap-to-translate UI removed (dead code)
            if (exitConfirmOpen) {
                AnimatedLaunchOverlay(Modifier.align(Alignment.Center)) {
                    StreamExitConfirmation(
                        gameTitle = game?.title ?: "this game",
                        onKeepPlaying = { exitConfirmOpen = false },
                        onExit = {
                            exitConfirmOpen = false
                            viewModel.stopStream()
                        },
                    )
                }
            }
        }
    }
}

/**
 * Slim vertical quick-access status bar shown during active streams, combining
 * keyboard, touch/gamepad, screenshot and recording actions in one compact
 * container. The user can drag it anywhere on screen (position persists in
 * [AppSettings] as fractions, so it survives rotation). Touches on the bar
 * never reach the game thanks to the touch-passthrough registration.
 * 1.0.33: collapsed to a single floating button — tap to expand the action
 * drawer, tap again to collapse.
 */
@Composable
private fun QuickAccessFab(
    fabXFraction: Float,
    fabYFraction: Float,
    touchControlsEnabled: Boolean,
    keyboardOpen: Boolean,
    isRecording: Boolean,
    browserOpen: Boolean,
    onFabPositionChange: (x: Float, y: Float) -> Unit,
    onToggleKeyboard: () -> Unit,
    onToggleTouchControls: () -> Unit,
    onTakeScreenshot: () -> Unit,
    onToggleRecording: () -> Unit,
    onToggleBrowser: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 1.0.33: drawer collapsed by default — one button, tap to expand.
    var expanded by remember { mutableStateOf(false) }
    // F-11: pointerInput(Unit) below runs its block once and keeps the first-composition
    // callbacks, so onDragEnd would otherwise call a stale onFabPositionChange forever;
    // rememberUpdatedState keeps it pointed at the latest callback. This callback writes
    // through updateSettingsTransform, so even a stale capture cannot replace() settings.
    val currentOnFabPositionChange by rememberUpdatedState(onFabPositionChange)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }
        val barWidth = 48.dp
        val actionSize = 40.dp
        val barWidthPx = with(density) { barWidth.toPx() }
        var offsetPx by remember(fabXFraction, fabYFraction, maxWidthPx, maxHeightPx) {
            mutableStateOf(
                Offset(
                    x = (fabXFraction * maxWidthPx).coerceIn(0f, (maxWidthPx - barWidthPx).coerceAtLeast(0f)),
                    y = (fabYFraction * maxHeightPx).coerceIn(0f, (maxHeightPx - barWidthPx).coerceAtLeast(0f)),
                ),
            )
        }

        Column(
            modifier = Modifier
                .offset { IntOffset(offsetPx.x.roundToInt(), offsetPx.y.roundToInt()) }
                .streamTouchPassthrough(PASSTHROUGH_ID_QUICK_FAB)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            offsetPx = Offset(
                                x = (offsetPx.x + dragAmount.x)
                                    .coerceIn(0f, (maxWidthPx - barWidthPx).coerceAtLeast(0f)),
                                y = (offsetPx.y + dragAmount.y)
                                    .coerceIn(0f, (maxHeightPx - barWidthPx).coerceAtLeast(0f)),
                            )
                        },
                        onDragEnd = {
                            currentOnFabPositionChange(
                                (offsetPx.x / maxWidthPx).coerceIn(0f, 1f),
                                (offsetPx.y / maxHeightPx).coerceIn(0f, 1f),
                            )
                        },
                    )
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (expanded) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = OpenNowPalette.PanelOverVideo.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, OpenNowPalette.AccentDefault.copy(alpha = 0.35f)),
                    tonalElevation = 8.dp,
                ) {
                    Column(
                        Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        QuickBarAction(
                            icon = Icons.Rounded.Keyboard,
                            contentDescription = "Toggle keyboard",
                            active = keyboardOpen,
                            size = actionSize,
                            onClick = onToggleKeyboard,
                        )
                        QuickBarAction(
                            icon = Icons.Rounded.SportsEsports,
                            contentDescription = "Toggle touch controls",
                            active = touchControlsEnabled,
                            size = actionSize,
                            onClick = onToggleTouchControls,
                        )
                        QuickBarAction(
                            icon = Icons.Rounded.PhotoCamera,
                            contentDescription = "Take screenshot",
                            active = false,
                            size = actionSize,
                            onClick = onTakeScreenshot,
                        )
                        QuickBarAction(
                            icon = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                            contentDescription = if (isRecording) "Stop recording" else "Start recording",
                            active = isRecording,
                            activeTint = Color(0xFFB3261E),
                            size = actionSize,
                            onClick = onToggleRecording,
                        )
                        // NanaPlay 1.0.26: floating browser toggle.
                        QuickBarAction(
                            icon = Icons.Rounded.Language,
                            contentDescription = "Toggle browser",
                            active = browserOpen,
                            size = actionSize,
                            onClick = onToggleBrowser,
                        )
                        // 1.0.60: tap-to-translate removed (dead code)
                    }
                }
            }
            // The single floating trigger button (always visible).
            Surface(
                shape = CircleShape,
                color = OpenNowPalette.PanelOverVideo.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, OpenNowPalette.AccentDefault.copy(alpha = 0.5f)),
                tonalElevation = 8.dp,
                modifier = Modifier.size(barWidth),
            ) {
                QuickBarAction(
                    icon = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.MoreVert,
                    contentDescription = if (expanded) "Collapse quick actions" else "Expand quick actions",
                    active = expanded,
                    size = actionSize,
                    onClick = { expanded = !expanded },
                )
            }
        }
    }
}

@Composable
private fun QuickBarAction(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    size: Dp,
    onClick: () -> Unit,
    activeTint: Color = OpenNowPalette.AccentDefault,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (active) activeTint.copy(alpha = 0.18f) else Color.Transparent)
            .focusProperties { canFocus = false }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) activeTint else OpenNowPalette.TextMuted,
            modifier = Modifier.size(22.dp),
        )
    }
}

internal fun shouldShowAndroidTouchControls(
    tvProfile: Boolean,
    touchInputEnabled: Boolean,
    touchControlsEnabled: Boolean,
    suppressedByPhysicalController: Boolean,
): Boolean =
    !tvProfile && touchInputEnabled && touchControlsEnabled && !suppressedByPhysicalController

private data class SessionTimerDisplay(
    val label: String,
    val value: String,
    val detail: String,
    val progress: Float,
    val warning: Boolean,
)

private enum class StreamGuideStep {
    OpenControls,
    PressDone,
}

private fun sessionTimerDisplay(limit: SmartSessionLimit, startedAtMs: Long, nowMs: Long): SessionTimerDisplay {
    val elapsedSeconds = sessionElapsedSeconds(startedAtMs, nowMs)
    val limitSeconds = limit.limitHours * 60 * 60
    val remainingSeconds = sessionRemainingSeconds(limit, startedAtMs, nowMs)
    val warning = remainingSeconds <= 10 * 60
    val progress = if (limitSeconds > 0) (elapsedSeconds.toFloat() / limitSeconds).coerceIn(0f, 1f) else 0f
    return when (limit.mode) {
        SessionTimerMode.Countdown -> SessionTimerDisplay(
            label = "${limit.tierLabel} countdown",
            value = formatSessionTimerDuration(remainingSeconds),
            detail = "${limit.limitHours}h session limit",
            progress = progress,
            warning = warning,
        )
        SessionTimerMode.Stopwatch -> SessionTimerDisplay(
            label = "${limit.tierLabel} session",
            value = "${formatSessionTimerDuration(elapsedSeconds)} / ${limit.limitHours}h",
            detail = "Session stopwatch",
            progress = progress,
            warning = warning,
        )
    }
}

@Composable
private fun StreamSessionTimerMenuRow(
    limit: SmartSessionLimit,
    startedAtMs: Long,
    nowMs: Long,
    modifier: Modifier = Modifier,
) {
    val display = sessionTimerDisplay(limit, startedAtMs, nowMs)
    val progressColor = when {
        display.warning -> OpenNowPalette.StatusNotice
        else -> MaterialTheme.colorScheme.primary
    }
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.osd_session_timer), fontWeight = FontWeight.SemiBold)
                Text(display.label, color = TextMuted, style = MaterialTheme.typography.labelSmall)
            }
            Text(
                display.value,
                color = if (display.warning) OpenNowPalette.StatusNotice else TextPrimary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White.copy(alpha = 0.12f)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(display.progress)
                    .height(4.dp)
                    .background(progressColor),
            )
        }
        Text(display.detail, color = TextMuted, style = MaterialTheme.typography.labelSmall)
    }
}

private fun formatSessionTimerDuration(totalSeconds: Int): String {
    val seconds = totalSeconds.coerceAtLeast(0)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainingSeconds = seconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(Locale.US, hours, minutes, remainingSeconds)
    } else {
        "%d:%02d".format(Locale.US, minutes, remainingSeconds)
    }
}

private fun formatSessionWarningThreshold(thresholdSeconds: Int): String {
    val minutes = thresholdSeconds / 60
    return if (minutes == 1) "1 minute" else "$minutes minutes"
}

@Composable
private fun StreamVideoSurface(
    client: NativeStreamClient,
    settings: StreamSettings,
    androidTouch: AndroidTouchSettings,
    decodedResolution: String?,
    serverNegotiatedResolution: String?,
    hideExternalMousePointer: Boolean,
    streamStreaming: Boolean,
    initialVideoFrameRendered: Boolean,
    touchMouseEnabled: Boolean,
    pinchZoomEnabled: Boolean,
    externalMouseRoot: android.view.View?,
    onMouseCaptureInput: () -> Unit,
    stretchToFit: Boolean,
    modifier: Modifier = Modifier,
) {
    val rootView = LocalView.current
    val configuration = LocalConfiguration.current
    val pointerRootView = externalMouseRoot ?: rootView
    val currentOnMouseCaptureInput by rememberUpdatedState(onMouseCaptureInput)
    val currentHideExternalMousePointer by rememberUpdatedState(hideExternalMousePointer)
    val currentPointerRootView by rememberUpdatedState(pointerRootView)
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var zoomOffset by remember { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val streamAspectRatio = remember(decodedResolution, serverNegotiatedResolution, settings.resolution, settings.aspectRatio) {
        streamRendererAspectRatio(settings, decodedResolution, serverNegotiatedResolution)
    }
    val viewportAspectRatio = remember(viewportSize) {
        if (viewportSize.width > 0 && viewportSize.height > 0) {
            viewportSize.width.toFloat() / viewportSize.height.toFloat()
        } else {
            0f
        }
    }
    val rendererModifier = if (viewportAspectRatio <= 0f) {
        Modifier.fillMaxSize()
    } else if (viewportAspectRatio > streamAspectRatio) {
        // Screen is wider than stream (e.g. 2400×1080 screen, 1920×1080 stream).
        // Fit by height so the renderer has no black bars internally; horizontal
        // stretch (if enabled) is applied later via View.scaleX.
        Modifier
            .fillMaxHeight()
            .aspectRatio(streamAspectRatio)
    } else {
        // Screen is taller than stream — fit by width; vertical stretch via scaleY.
        Modifier
            .fillMaxWidth()
            .aspectRatio(streamAspectRatio)
    }

    // SCALE_ASPECT_FIT preserves every decoded pixel. Stretching the View on only
    // the mismatching axis removes the bars without cropping HUD or edge content.
    val stretchScale = remember(stretchToFit, viewportAspectRatio, streamAspectRatio) {
        streamStretchScale(
            enabled = stretchToFit,
            viewportAspectRatio = viewportAspectRatio,
            streamAspectRatio = streamAspectRatio,
        )
    }
    LaunchedEffect(
        settings.resolution,
        settings.aspectRatio,
        settings.streamSharpeningEnabled,
        touchMouseEnabled,
        pinchZoomEnabled,
        stretchToFit,
        streamAspectRatio,
        configuration.orientation,
        configuration.screenWidthDp,
        configuration.screenHeightDp,
    ) {
        zoomScale = 1f
        zoomOffset = Offset.Zero
    }
    LaunchedEffect(stretchToFit) {
        NativeStreamInputRouter.setStretchToFit(stretchToFit)
    }
    LaunchedEffect(streamAspectRatio) {
        NativeStreamInputRouter.setRenderingAspectRatio(streamAspectRatio)
    }
    LaunchedEffect(
        settings.mouseSensitivity,
        settings.mouseScrollSensitivity,
        settings.mouseAcceleration,
        settings.streamSharpeningEnabled,
        settings.streamSharpeningAmount,
    ) {
        client.updateRendererSettings(settings)
    }
    LaunchedEffect(
        androidTouch.nativeTouchScrollScale,
        androidTouch.nativeTouchJitterThresholdDp,
    ) {
        NativeStreamInputRouter.setNativeTouchSettings(
            scrollScale = androidTouch.nativeTouchScrollScale,
            jitterThresholdDp = androidTouch.nativeTouchJitterThresholdDp,
        )
    }
    DisposableEffect(client, rootView, pointerRootView, hideExternalMousePointer) {
        NativeStreamInputRouter.setPointerCaptureDesired(hideExternalMousePointer)
        if (Build.VERSION.SDK_INT >= 26) {
            rootView.defaultFocusHighlightEnabled = false
            pointerRootView.defaultFocusHighlightEnabled = false
        }
        pointerRootView.configureAndroidMousePointerCapture(hideExternalMousePointer, { currentOnMouseCaptureInput() }) { event ->
            NativeStreamInputRouter.dispatchCapturedMotion(event)
        }
        if (hideExternalMousePointer) {
            pointerRootView.hideAndroidPointerTree()
        } else {
            pointerRootView.showAndroidPointerTree()
        }
        onDispose {
            NativeStreamInputRouter.setPointerCaptureDesired(false)
            pointerRootView.clearAndroidMousePointerCapture()
            pointerRootView.showAndroidPointerTree()
        }
    }
    LaunchedEffect(pointerRootView, hideExternalMousePointer, streamStreaming, initialVideoFrameRendered) {
        if (hideExternalMousePointer && streamStreaming) {
            val reason = if (initialVideoFrameRendered) "first_frame_streaming" else "stream_state_streaming"
            pointerRootView.activateAndroidMousePointerCaptureOnStart(reason) {
                currentOnMouseCaptureInput()
            }
        }
    }
    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged {
                if (viewportSize != it) {
                    viewportSize = it
                    zoomScale = 1f
                    zoomOffset = Offset.Zero
                } else {
                    zoomOffset = clampStreamZoomOffset(zoomOffset, zoomScale, it)
                }
            }
            .clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = zoomOffset.x
                    translationY = zoomOffset.y
                },
            contentAlignment = Alignment.Center,
        ) {
            // AndroidView resizes the SurfaceView in place. Re-keying it as the viewport
            // settles creates overlapping renderer surfaces during stream startup.
            key(settings.streamSharpeningEnabled) {
                var appliedSettings by remember { mutableStateOf<StreamSettings?>(null) }
                var appliedPointerHidden by remember { mutableStateOf<Boolean?>(null) }
                var appliedPointerRoot by remember { mutableStateOf<android.view.View?>(null) }
                AndroidView(
                    modifier = rendererModifier,
                    factory = { ctx ->
                        client.createRenderer(ctx, settings).apply {
                            isFocusable = false
                            isFocusableInTouchMode = false
                            if (Build.VERSION.SDK_INT >= 26) {
                                defaultFocusHighlightEnabled = false
                            }
                            hideAndroidPointerTree()
                            scaleX = stretchScale.first
                            scaleY = stretchScale.second
                            setOnKeyListener(null)
                            setOnGenericMotionListener { _, event ->
                                if (currentHideExternalMousePointer) {
                                    currentPointerRootView.hideAndroidPointerTree()
                                }
                                NativeStreamInputRouter.dispatchMotion(event)
                            }
                            setOnTouchListener { view, event ->
                                NativeStreamInputRouter.dispatchTouch(event, view.width, view.height)
                            }
                        }
                    },
                    update = { renderer ->
                        if (appliedSettings != settings) {
                            client.updateRendererSettings(settings)
                            appliedSettings = settings
                        }
                        if (renderer.scaleX != stretchScale.first) {
                            renderer.scaleX = stretchScale.first
                        }
                        if (renderer.scaleY != stretchScale.second) {
                            renderer.scaleY = stretchScale.second
                        }
                        if (appliedPointerHidden != hideExternalMousePointer || appliedPointerRoot !== pointerRootView) {
                            if (Build.VERSION.SDK_INT >= 26) {
                                renderer.defaultFocusHighlightEnabled = false
                            }
                            if (hideExternalMousePointer) {
                                renderer.hideAndroidPointerTree()
                            } else {
                                renderer.showAndroidPointerTree()
                            }
                            appliedPointerHidden = hideExternalMousePointer
                            appliedPointerRoot = pointerRootView
                        }
                    },
                    onRelease = client::releaseRenderer,
                )
            }
        }
        FingerMouseInputLayer(
            enabled = touchMouseEnabled,
            pinchZoomEnabled = pinchZoomEnabled,
            onZoomGesture = { scaleChange, pan ->
                val nextScale = (zoomScale * scaleChange).coerceIn(1f, 3f)
                zoomScale = nextScale
                zoomOffset = if (nextScale <= 1.001f) {
                    Offset.Zero
                } else {
                    clampStreamZoomOffset(zoomOffset + pan, nextScale, viewportSize)
                }
            },
            modifier = Modifier.matchParentSize(),
        )
    }
}

internal fun streamRendererAspectRatio(
    settings: StreamSettings,
    decodedResolution: String?,
    serverNegotiatedResolution: String? = null,
): Float {
    val expectedPixels = streamResolutionPixels(settings)
    val decodedPixels = parseResolutionPixelsOrNull(decodedResolution)
        ?.takeIf(::isStableDecodedStreamResolution)
    val negotiatedPixels = parseResolutionPixelsOrNull(serverNegotiatedResolution)
        ?.takeIf(::isStableDecodedStreamResolution)
    return streamAspectRatioForPixels(decodedPixels ?: negotiatedPixels ?: expectedPixels)
}

internal fun streamStretchScale(
    enabled: Boolean,
    viewportAspectRatio: Float,
    streamAspectRatio: Float,
): Pair<Float, Float> {
    if (!enabled || viewportAspectRatio <= 0f || streamAspectRatio <= 0f) return 1f to 1f
    return when {
        viewportAspectRatio > streamAspectRatio ->
            (viewportAspectRatio / streamAspectRatio).coerceIn(1f, 3f) to 1f
        viewportAspectRatio < streamAspectRatio ->
            1f to (streamAspectRatio / viewportAspectRatio).coerceIn(1f, 3f)
        else -> 1f to 1f
    }
}

internal fun streamPinchZoomEnabled(
    touchMouseEnabled: Boolean,
    touchControllerVisible: Boolean,
): Boolean = touchMouseEnabled && !touchControllerVisible

private fun streamAspectRatioForPixels(pixels: Pair<Int, Int>): Float {
    val (width, height) = pixels
    if (width <= 0 || height <= 0) return 16f / 9f
    return width.toFloat() / height.toFloat()
}

private fun isStableDecodedStreamResolution(pixels: Pair<Int, Int>): Boolean =
    pixels.first >= MIN_STABLE_DECODED_STREAM_WIDTH_PX &&
        pixels.second >= MIN_STABLE_DECODED_STREAM_HEIGHT_PX

private const val MIN_STABLE_DECODED_STREAM_WIDTH_PX = 320
private const val MIN_STABLE_DECODED_STREAM_HEIGHT_PX = 180

private fun clampStreamZoomOffset(offset: Offset, zoomScale: Float, viewportSize: IntSize): Offset {
    if (zoomScale <= 1.001f || viewportSize.width <= 0 || viewportSize.height <= 0) return Offset.Zero
    val maxX = viewportSize.width * (zoomScale - 1f) / 2f
    val maxY = viewportSize.height * (zoomScale - 1f) / 2f
    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY),
    )
}

private fun androidNullPointerIcon(view: android.view.View): PointerIcon? =
    if (Build.VERSION.SDK_INT >= 24) {
        runCatching { PointerIcon.getSystemIcon(view.context, PointerIcon.TYPE_NULL) }
            .onFailure { error -> NativeInputDiagnostics.add("pointer icon unavailable error=${error.javaClass.simpleName}") }
            .getOrNull()
    } else {
        null
    }

private fun View.configureAndroidMousePointerCapture(enabled: Boolean, onCaptureInput: () -> Unit = {}, onMotion: (MotionEvent) -> Boolean) {
    if (Build.VERSION.SDK_INT < 26) return
    defaultFocusHighlightEnabled = false
    if (!enabled) {
        clearAndroidMousePointerCapture()
        return
    }
    // Keep DecorView non-clickable so Android never draws focus/pressed highlights over the stream.
    setOnClickListener(null)
    isClickable = false
    setOnCapturedPointerListener { _, event ->
        onCaptureInput()
        onMotion(event)
    }
    NativeStreamInputRouter.setCapturedPointerListenerActive(true)
    activateAndroidMousePointerCaptureOnStart("surface_configure", onCaptureInput)
}

private fun View.activateAndroidMousePointerCaptureOnStart(reason: String, onCaptureInput: () -> Unit = {}) {
    if (Build.VERSION.SDK_INT < 26) return
    defaultFocusHighlightEnabled = false
    val requestCapture: () -> Unit = {
        if (isAttachedToWindow && hasWindowFocus()) {
            if (!hasPointerCapture()) {
                isFocusable = true
                isFocusableInTouchMode = true
                requestFocus()
                onCaptureInput()
                runCatching { requestPointerCapture() }
                    .onFailure { error ->
                        NativeInputDiagnostics.add("pointer capture request failed reason=$reason error=${error.javaClass.simpleName}")
                    }
            }
            NativeInputDiagnostics.addRetained(
                key = "mouse.capture-start",
                message = "mouse capture active on stream start reason=$reason captured=${hasPointerCapture()} windowFocus=${hasWindowFocus()}",
            )
        } else {
            NativeInputDiagnostics.addRetained(
                key = "mouse.capture-start",
                message = "mouse capture deferred on stream start reason=$reason attached=$isAttachedToWindow windowFocus=${hasWindowFocus()} captured=${hasPointerCapture()}",
            )
        }
    }
    requestCapture()
    post {
        if (NativeStreamInputRouter.isPointerCaptureDesired() && !hasPointerCapture()) {
            requestCapture()
        }
    }
}

private fun View.clearAndroidMousePointerCapture() {
    if (Build.VERSION.SDK_INT < 26) return
    NativeStreamInputRouter.setCapturedPointerListenerActive(false)
    setOnCapturedPointerListener(null)
    setOnClickListener(null)
    isClickable = false
    runCatching { releasePointerCapture() }
        .onFailure { error -> NativeInputDiagnostics.add("pointer capture release failed error=${error.javaClass.simpleName}") }
}

internal fun android.view.View.hideAndroidPointerTree() {
    if (Build.VERSION.SDK_INT < 24) return
    val icon = androidNullPointerIcon(this)
    applyAndroidPointerIconTree(icon)
}

internal fun android.view.View.showAndroidPointerTree() {
    if (Build.VERSION.SDK_INT < 24) return
    applyAndroidPointerIconTree(null)
}

private fun android.view.View.applyAndroidPointerIconTree(icon: PointerIcon?) {
    if (Build.VERSION.SDK_INT < 24) return
    runCatching { pointerIcon = icon }
        .onFailure { error -> NativeInputDiagnostics.add("pointer icon apply failed error=${error.javaClass.simpleName}") }
    if (this is ViewGroup) {
        for (index in 0 until childCount) {
            getChildAt(index).applyAndroidPointerIconTree(icon)
        }
    }
}

@Composable
private fun FingerMouseInputLayer(
    enabled: Boolean,
    pinchZoomEnabled: Boolean,
    onZoomGesture: (scaleChange: Float, pan: Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return
    var width by remember { mutableStateOf(0) }
    var height by remember { mutableStateOf(0) }
    var pinchActive by remember { mutableStateOf(false) }
    var lastPinchDistance by remember { mutableFloatStateOf(0f) }
    var lastPinchCentroid by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier
            .onSizeChanged {
                width = it.width
                height = it.height
            }
            .pointerInteropFilter { event ->
                if (NativeStreamInputRouter.isNativeUiTouchGestureActive()) {
                    pinchActive = false
                    lastPinchDistance = 0f
                    lastPinchCentroid = Offset.Zero
                    return@pointerInteropFilter true
                }
                if (event.pointerCount >= 2) {
                    // 3-finger touch is reserved for the Direct Click toggle gesture
                    // (handled in NativeStreamInputRouter.dispatchTouch). Do not
                    // interpret it as a pinch-zoom — reset pinch state and let it through.
                    if (event.pointerCount >= 3) {
                        pinchActive = false
                        lastPinchDistance = 0f
                        lastPinchCentroid = Offset.Zero
                        NativeStreamInputRouter.dispatchTouch(event, width, height)
                        return@pointerInteropFilter true
                    }
                    NativeStreamInputRouter.cancelTouchMouse()
                    if (!pinchZoomEnabled) {
                        // Multiple fingers while the touch controller is visible are
                        // controller input, not a request to crop the video surface.
                        pinchActive = true
                        lastPinchDistance = 0f
                        lastPinchCentroid = Offset.Zero
                        return@pointerInteropFilter true
                    }
                    val distance = event.firstTwoPointerDistance()
                    val centroid = event.firstTwoPointerCentroid()
                    if (pinchActive && lastPinchDistance > 0f && distance > 0f) {
                        onZoomGesture(
                            (distance / lastPinchDistance).coerceIn(0.82f, 1.22f),
                            centroid - lastPinchCentroid,
                        )
                    }
                    pinchActive = true
                    lastPinchDistance = distance
                    lastPinchCentroid = centroid
                    return@pointerInteropFilter true
                }
                if (pinchActive) {
                    if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                        pinchActive = false
                        lastPinchDistance = 0f
                        lastPinchCentroid = Offset.Zero
                    }
                    return@pointerInteropFilter true
                }
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    NativeInputDiagnostics.retainTouchRoute("compose.finger-layer") {
                        "compose finger layer down size=${width}x$height"
                    }
                }
                NativeStreamInputRouter.dispatchTouch(event, width, height)
            },
    )
}

private fun MotionEvent.firstTwoPointerDistance(): Float {
    if (pointerCount < 2) return 0f
    val dx = getX(1) - getX(0)
    val dy = getY(1) - getY(0)
    return sqrt(dx * dx + dy * dy)
}

private fun MotionEvent.firstTwoPointerCentroid(): Offset =
    if (pointerCount >= 2) {
        Offset((getX(0) + getX(1)) / 2f, (getY(0) + getY(1)) / 2f)
    } else {
        Offset.Zero
    }

@Composable
private fun ActiveSessionDecisionScreen(
    state: OpenNowUiState,
    onResumeSession: () -> Unit,
    onReplaceSession: () -> Unit,
    onCancel: () -> Unit,
) {
    val decision = state.activeSessionDecision ?: return
    val active = decision.activeSession
    val activeGame = activeSessionGame(state, active)
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
            shape = RoundedCornerShape(18.dp),
            color = PanelAlt.copy(alpha = 0.96f),
            contentColor = TextPrimary,
            tonalElevation = 4.dp,
        ) {
            Column(
                Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    UrlImage(
                        activeGame?.imageUrl ?: state.streamGame?.imageUrl,
                        Modifier
                            .width(56.dp)
                            .height(74.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        thumbnailSize = 240,
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.dlg_cloud_session_active), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            activeGame?.title ?: "App ${active.appId}",
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            activeSessionSummary(active),
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    stringResource(R.string.dlg_resume_or_terminate, decision.requestedGameTitle),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) }
                    OutlinedButton(onClick = onReplaceSession) { Text(stringResource(R.string.dlg_terminate_start_new)) }
                    Button(onClick = onResumeSession) { Text(stringResource(R.string.action_resume)) }
                }
            }
        }
    }
}

@Composable
private fun NoActiveStreamScreen(
    canResumeSession: Boolean,
    canEndSession: Boolean,
    onBack: () -> Unit,
    onResumeSession: () -> Unit,
    onEndSession: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.osd_no_active_stream), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.osd_no_local_stream),
            color = TextMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onBack) { Text(stringResource(R.string.osd_back_to_library)) }
            if (canResumeSession) {
                Button(onClick = onResumeSession) { Text(stringResource(R.string.action_resume)) }
            }
            if (canEndSession) {
                Button(onClick = onEndSession) { Text(stringResource(R.string.osd_end_cloud_session)) }
            }
        }
    }
}

@Composable
private fun StreamControlLauncher(
    controlsOpen: Boolean,
    status: String?,
    onToggle: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .padding(top = 10.dp, end = 10.dp)
            .onGloballyPositioned { coordinates ->
                val bounds = coordinates.boundsInRoot()
                NativeStreamInputRouter.setUiTouchPassthroughBounds(
                    bounds.left.roundToInt(),
                    bounds.top.roundToInt(),
                    bounds.right.roundToInt(),
                    bounds.bottom.roundToInt(),
                )
            },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (status != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Panel.copy(alpha = 0.8f),
                tonalElevation = 3.dp,
            ) {
                Text(
                    status,
                    color = TextMuted,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }
        Button(onClick = onToggle, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
            Text(if (controlsOpen) stringResource(R.string.action_close) else stringResource(R.string.osd_controls))
        }
        OutlinedButton(onClick = onExit, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
            Text(stringResource(R.string.stream_panel_exit))
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            NativeStreamInputRouter.clearUiTouchPassthroughBounds()
        }
    }
}

@Composable
private fun StreamFirstLaunchGuide(
    step: StreamGuideStep,
    controlsOpen: Boolean,
    touchControlsEnabled: Boolean,
    onOpenControls: () -> Unit,
    onSkip: () -> Unit,
) {
    val primaryFocusRequester = remember { FocusRequester() }
    val overlayInteraction = remember { MutableInteractionSource() }
    LaunchedEffect(step, controlsOpen) {
        delay(80)
        if (step == StreamGuideStep.OpenControls || !controlsOpen) {
            runCatching { primaryFocusRequester.requestFocus() }
        }
    }
    BoxWithConstraints(
        if (step == StreamGuideStep.OpenControls) {
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(
                    interactionSource = overlayInteraction,
                    indication = null,
                    onClick = {},
                )
        } else {
            Modifier.fillMaxSize()
        },
    ) {
        val landscape = maxWidth > maxHeight
        if (step == StreamGuideStep.OpenControls) {
            StreamGuideEdgeCue(Modifier.align(Alignment.CenterStart))
            StreamGuideCard(
                stepLabel = "Step 1 of 2",
                title = "Open the stream menu",
                body = "Press Android Back, Menu, or swipe from the left edge. That opens the menu without exiting the stream.",
                details = listOf(
                    "Back or the left-edge gesture opens controls.",
                    if (touchControlsEnabled) {
                        "Touch controls pause while this guide is up."
                    } else {
                        "You can turn touch controls on from the menu."
                    },
                    "Use Skip tutorial if you already know this flow.",
                ),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(18.dp)
                    .fillMaxWidth(if (landscape) 0.54f else 0.92f)
                    .then(if (landscape) Modifier.fillMaxHeight(0.82f) else Modifier),
                primaryLabel = "Open controls",
                primaryFocusRequester = primaryFocusRequester,
                onPrimary = onOpenControls,
                secondaryLabel = "Skip tutorial",
                onSecondary = onSkip,
            )
        } else {
            StreamGuideDoneCallout(
                controlsOpen = controlsOpen,
                onOpenControls = onOpenControls,
                onSkip = onSkip,
                primaryFocusRequester = primaryFocusRequester,
                modifier = Modifier
                    .align(if (landscape) Alignment.TopStart else Alignment.TopCenter)
                    .padding(18.dp)
                    .then(if (landscape) Modifier.fillMaxWidth(0.34f) else Modifier.fillMaxWidth(0.86f))
                    .widthIn(max = 340.dp),
            )
        }
    }
}

@Composable
private fun StreamGuideCard(
    stepLabel: String,
    title: String,
    body: String,
    details: List<String>,
    primaryLabel: String,
    primaryFocusRequester: FocusRequester,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    onSecondary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Panel.copy(alpha = 0.96f),
        contentColor = TextPrimary,
        tonalElevation = 8.dp,
    ) {
        Column(
            Modifier
                .padding(18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stepLabel, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(body, color = TextMuted, style = MaterialTheme.typography.bodyMedium)
            }
            details.forEachIndexed { index, detail ->
                StreamGuidePoint(number = index + 1, body = detail)
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onSecondary,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(primaryFocusRequester),
                ) {
                    Text(primaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun StreamGuideDoneCallout(
    controlsOpen: Boolean,
    onOpenControls: () -> Unit,
    onSkip: () -> Unit,
    primaryFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Panel.copy(alpha = 0.9f),
        tonalElevation = 6.dp,
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(stringResource(R.string.pair_step_2_of_2), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.pair_press_done), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(
                onClick = onSkip,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(stringResource(R.string.action_skip), maxLines = 1)
            }
            if (!controlsOpen) {
                Button(
                    onClick = onOpenControls,
                    modifier = Modifier.focusRequester(primaryFocusRequester),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(stringResource(R.string.action_open), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun PhysicalControllerTouchControlsDialog(
    doNotShowAgain: Boolean,
    onDoNotShowAgainChange: (Boolean) -> Unit,
    onOk: () -> Unit,
    onUndo: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onOk,
        title = { Text(stringResource(R.string.dlg_controller_detected)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.dlg_onscreen_hidden_controller),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onDoNotShowAgainChange(!doNotShowAgain) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Checkbox(
                        checked = doNotShowAgain,
                        onCheckedChange = onDoNotShowAgainChange,
                    )
                    Text(stringResource(R.string.dlg_dont_show_again), color = MaterialTheme.colorScheme.onSurface)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onOk) {
                Text(stringResource(R.string.action_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onUndo) {
                Text(stringResource(R.string.action_undo))
            }
        },
    )
}

@Composable
private fun StreamGuideEdgeCue(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxHeight()
            .width(112.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        Color.Transparent,
                    ),
                ),
            ),
    ) {
        Surface(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 14.dp),
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
            tonalElevation = 6.dp,
        ) {
            Row(
                Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Text(stringResource(R.string.action_back), color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StreamGuidePoint(number: Int, body: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            modifier = Modifier.size(22.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(number.toString(), color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(body, color = TextMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private enum class StreamControlsPage {
    Main,
    StatusBar,
    Joysticks,
    MouseMode,
}

@Composable
private fun StreamControlsPanel(
    gameTitle: String,
    status: String?,
    settings: AppSettings,
    tvProfile: Boolean,
    touchControlsVisible: Boolean,
    controllerMouseAssistEnabled: Boolean,
    controllerMouseEmulationEnabled: Boolean,
    showSessionTimer: Boolean,
    sessionTimerLimit: SmartSessionLimit,
    sessionStartedAtMs: Long,
    sessionNowMs: Long,
    audioMuted: Boolean,
    microphoneRequested: Boolean,
    microphonePermissionGranted: Boolean,
    microphoneEnabled: Boolean,
    statsVisible: Boolean,
    touchLayoutEditing: Boolean,
    recordingPhase: StreamRecorderPhase?,
    bugReportSubmission: BugReportSubmissionState,
    bugReportPreflightProvider: () -> BugReportPreflightDeck,
    onAudioToggle: () -> Unit,
    onMicrophoneToggle: () -> Unit,
    onRecordToggle: () -> Unit,
    onStatsToggle: () -> Unit,
    onStatsStyleCycle: () -> Unit,
    onStatsPositionCycle: () -> Unit,
    onStatsMetricsChange: (StreamStatsMetrics) -> Unit,
    onPhoneRumbleFallbackToggle: () -> Unit,
    onTouchLayoutEditingToggle: () -> Unit,
    onKeyboardOpen: () -> Unit,
    onEsc: () -> Unit,
    onEnter: () -> Unit,
    onBackspace: () -> Unit,
    onSteamMenuOpen: () -> Unit,
    onControllerMouseAssistToggle: () -> Unit,
    onControllerMouseEmulationToggle: () -> Unit,
    onExit: () -> Unit,
    onTouchControlsToggle: () -> Unit,
    onMousePadToggle: () -> Unit,
    onMouseDirectClickToggle: () -> Unit,
    onSlideDirectClickToggle: () -> Unit = {},
    onToggleTouchControllerStyle: () -> Unit,
    onJoystickModeToggle: () -> Unit,
    onJoystickDeadZoneChange: (Float) -> Unit,
    onSharpeningToggle: () -> Unit,
    onSharpeningAmountChange: (Float) -> Unit,
    onStretchToFitToggle: () -> Unit,
    onQuickAccessBarToggle: () -> Unit,
    onTouchScaleChange: (Float) -> Unit,
    onButtonScaleChange: (Float) -> Unit,
    onStickScaleChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onMouseSensitivityChange: (Float) -> Unit,
    onMouseScrollSensitivityChange: (Int) -> Unit,
    onNativeTouchScrollScaleChange: (Float) -> Unit,
    onNativeTouchJitterThresholdChange: (Float) -> Unit,
    onTouchEdgePaddingChange: (Float) -> Unit,
    onTouchBottomPaddingChange: (Float) -> Unit,
    onTouchLeftOffsetChange: (Float) -> Unit,
    onTouchRightOffsetChange: (Float) -> Unit,
    onTouchLayoutReset: () -> Unit,
    onTouchLayoutLockChange: (Boolean) -> Unit,
    onBugReportSubmit: (String, String) -> Unit,
    onBugReportReset: () -> Unit,
    onButtonTone: () -> Unit,
    highlightDone: Boolean = false,
    touchSettings: AndroidTouchSettings = settings.androidTouch,
    gameLayouts: (@Composable () -> Unit)? = null,
    onKeyboardModeToggle: (Boolean) -> Unit = {},
    onClose: () -> Unit,
) {
    val doneFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var page by remember { mutableStateOf(StreamControlsPage.Main) }
    // 1.0.79: confirmation gate before resetting the touch layout.
    var showLayoutResetConfirm by remember { mutableStateOf(false) }
    val reduceMotion = LocalReduceMotion.current
    BackHandler(enabled = page != StreamControlsPage.Main) {
        page = StreamControlsPage.Main
    }
    LaunchedEffect(page) {
        if (page == StreamControlsPage.Main) {
            delay(120)
            runCatching { doneFocusRequester.requestFocus() }
        }
    }
    Surface(
        modifier = Modifier
            .padding(14.dp)
            .fillMaxWidth(0.94f)
            .fillMaxHeight(0.72f)
            .streamTouchPassthrough(PASSTHROUGH_ID_PANEL),
        shape = RoundedCornerShape(OpenNowRadius.lg + 2.dp),
        // Firmer than the old 0.93: at that alpha TextMuted did not reliably clear 4.5:1 over
        // bright gameplay. The hairline keeps the panel's edge visible against a light frame.
        color = OpenNowPalette.PanelOverVideo,
        contentColor = TextPrimary,
        border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
        tonalElevation = 6.dp,
    ) {
        // Every control row inside the panel picks up the denser, over-video styling — and, more
        // importantly, becomes properly focusable. The panel's own row widgets never were.
        CompositionLocalProvider(
            LocalControlRowStyle provides ControlRowStyle.stream(),
            LocalControlSectionStyle provides ControlSectionStyle.stream(),
        ) {
        Column(Modifier.fillMaxSize()) {
        // The header is outside the scrolling area now. It used to be the first LazyColumn item,
        // so it scrolled away and each of the three pages hand-rolled its own copy of it.
        StreamPanelHeader(
            page = page,
            gameTitle = gameTitle,
            status = status,
            highlightDone = highlightDone,
            focusRequester = doneFocusRequester,
            onBack = { page = StreamControlsPage.Main },
            onKeyboardOpen = onKeyboardOpen,
            onExit = onExit,
            onClose = onClose,
            onButtonTone = onButtonTone,
        )
        AnimatedContent(
            targetState = page,
            transitionSpec = { streamPanelPageTransition(initialState, targetState, reduceMotion) },
            label = "stream-controls-page",
        ) { currentPage ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { handleVerticalDpadFocusMove(it, focusManager) },
            contentPadding = PaddingValues(OpenNowSpacing.md + 2.dp),
            verticalArrangement = Arrangement.spacedBy(OpenNowSpacing.md),
        ) {
            when (currentPage) {
                StreamControlsPage.StatusBar -> statusBarPageItems(
                    settings = settings,
                    statsVisible = statsVisible,
                    onStatsToggle = onStatsToggle,
                    onStatsStyleCycle = onStatsStyleCycle,
                    onStatsPositionCycle = onStatsPositionCycle,
                    onStatsMetricsChange = onStatsMetricsChange,
                    onButtonTone = onButtonTone,
                )
                StreamControlsPage.Joysticks -> joystickPageItems(
                    settings = touchSettings,
                    onModeToggle = onJoystickModeToggle,
                    onDeadZoneChange = onJoystickDeadZoneChange,
                    onStickScaleChange = onStickScaleChange,
                    onButtonTone = onButtonTone,
                )
                StreamControlsPage.MouseMode -> mouseModePageItems(
                    settings = settings,
                    controllerMouseEmulationEnabled = controllerMouseEmulationEnabled,
                    onControllerMouseEmulationToggle = onControllerMouseEmulationToggle,
                    onMouseSensitivityChange = onMouseSensitivityChange,
                    onMouseScrollSensitivityChange = onMouseScrollSensitivityChange,
                    onNativeTouchScrollScaleChange = onNativeTouchScrollScaleChange,
                    onNativeTouchJitterThresholdChange = onNativeTouchJitterThresholdChange,
                    onButtonTone = onButtonTone,
                )
                StreamControlsPage.Main -> {
            if (showSessionTimer) {
                item {
                    StreamSessionTimerMenuRow(
                        limit = sessionTimerLimit,
                        startedAtMs = sessionStartedAtMs,
                        nowMs = sessionNowMs,
                    )
                }
            }
            item {
                ControlSection(stringResource(R.string.stream_panel_section_quick_bar)) {
                    ControlSwitchRow(
                        label = stringResource(R.string.stream_panel_quick_bar),
                        checked = settings.quickAccessBarVisible,
                        onCheckedChange = {
                            onButtonTone()
                            onQuickAccessBarToggle()
                        },
                        value = onOffLabel(settings.quickAccessBarVisible),
                    )
                }
            }
            item {
                ControlSection(stringResource(R.string.stream_panel_section_display)) {
                    ControlSwitchRow(
                        label = stringResource(R.string.stream_panel_audio),
                        checked = !audioMuted,
                        onCheckedChange = {
                            onButtonTone()
                            onAudioToggle()
                        },
                        value = if (audioMuted) stringResource(R.string.stream_panel_audio_muted) else onOffLabel(true),
                    )
                    ControlNavigationRow(
                        label = stringResource(R.string.stream_panel_status_bar),
                        onClick = {
                            onButtonTone()
                            page = StreamControlsPage.StatusBar
                        },
                        value = if (!statsVisible) {
                            onOffLabel(false)
                        } else {
                            stringResource(
                                R.string.stream_panel_status_bar_summary,
                                settings.streamStatsStyle.label,
                                settings.streamStatsMetrics.enabledCount(),
                            )
                        },
                    )
                    ControlSwitchRow(
                        label = stringResource(R.string.stream_panel_sharpening),
                        checked = settings.stream.streamSharpeningEnabled,
                        onCheckedChange = {
                            onButtonTone()
                            onSharpeningToggle()
                        },
                        value = onOffLabel(settings.stream.streamSharpeningEnabled),
                    )
                    if (settings.stream.streamSharpeningEnabled) {
                        ControlSliderRow(
                            label = stringResource(R.string.stream_panel_sharpening_amount),
                            value = settings.stream.streamSharpeningAmount,
                            min = 0f,
                            max = 1f,
                            step = SHARPENING_SLIDER_STEP,
                            onChange = onSharpeningAmountChange,
                        )
                    }
                    ControlSwitchRow(
                        label = stringResource(R.string.stream_panel_stretch_to_fit),
                        checked = settings.stretchStreamToFit,
                        onCheckedChange = {
                            onButtonTone()
                            onStretchToFitToggle()
                        },
                        value = onOffLabel(settings.stretchStreamToFit),
                    )
                }
            }
            item {
                ControlSection(stringResource(R.string.stream_panel_section_recording)) {
                    ControlActionRow(
                        label = stringResource(R.string.stream_panel_section_recording),
                        actionLabel = when (recordingPhase) {
                            StreamRecorderPhase.Recording -> stringResource(R.string.stream_record_stop)
                            StreamRecorderPhase.Starting -> stringResource(R.string.stream_record_starting)
                            StreamRecorderPhase.Finalizing -> stringResource(R.string.stream_record_saving)
                            else -> stringResource(R.string.stream_record_start)
                        },
                        onClick = {
                            onButtonTone()
                            onRecordToggle()
                        },
                        value = stringResource(R.string.stream_panel_recording_summary),
                        enabled = recordingPhase != StreamRecorderPhase.Starting &&
                            recordingPhase != StreamRecorderPhase.Finalizing,
                    )
                }
            }
            item {
                ControlSection(stringResource(R.string.stream_panel_section_input)) {
                    if (microphoneRequested) {
                        ControlSwitchRow(
                            label = stringResource(R.string.stream_panel_microphone),
                            checked = microphoneEnabled && microphonePermissionGranted,
                            onCheckedChange = {
                                onButtonTone()
                                onMicrophoneToggle()
                            },
                            value = when {
                                !microphonePermissionGranted -> stringResource(R.string.stream_panel_microphone_permission)
                                microphoneEnabled -> onOffLabel(true)
                                else -> stringResource(R.string.stream_panel_audio_muted)
                            },
                        )
                    }
                    ControlActionRow(
                        label = stringResource(R.string.stream_panel_steam_menu),
                        actionLabel = stringResource(R.string.action_open),
                        onClick = {
                            onButtonTone()
                            onSteamMenuOpen()
                        },
                        value = stringResource(R.string.stream_panel_steam_menu_summary),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(OpenNowSpacing.sm),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StreamPanelKeyButton(stringResource(R.string.stream_panel_key_esc), Modifier.weight(1f)) {
                            onButtonTone()
                            onEsc()
                        }
                        StreamPanelKeyButton(stringResource(R.string.stream_panel_key_enter), Modifier.weight(1f)) {
                            onButtonTone()
                            onEnter()
                        }
                        StreamPanelKeyButton(stringResource(R.string.stream_panel_key_backspace), Modifier.weight(1f)) {
                            onButtonTone()
                            onBackspace()
                        }
                    }
                    if (tvProfile) {
                        ControlSwitchRow(
                            label = stringResource(R.string.stream_panel_controller_mouse),
                            checked = controllerMouseAssistEnabled,
                            onCheckedChange = {
                                onButtonTone()
                                onControllerMouseAssistToggle()
                            },
                            value = if (controllerMouseAssistEnabled) {
                                stringResource(R.string.stream_panel_controller_mouse_summary)
                            } else {
                                onOffLabel(false)
                            },
                        )
                    } else {
                        ControlSwitchRow(
                            label = stringResource(R.string.stream_panel_finger_mouse),
                            checked = settings.androidTouch.mousePad,
                            onCheckedChange = {
                                onButtonTone()
                                onMousePadToggle()
                            },
                            value = onOffLabel(settings.androidTouch.mousePad),
                        )
                        if (settings.androidTouch.mousePad) {
                            ControlSwitchRow(
                                label = stringResource(R.string.stream_panel_direct_click),
                                checked = settings.androidTouch.mouseDirectClick,
                                onCheckedChange = {
                                    onButtonTone()
                                    onMouseDirectClickToggle()
                                },
                                value = onOffLabel(settings.androidTouch.mouseDirectClick),
                                // Reads as a child of Finger mouse; replaces a hand-written Box.
                                indentLevel = 1,
                            )
                            ControlSwitchRow(
                                label = stringResource(R.string.settings_slide_direct_click),
                                checked = settings.androidTouch.slideDirectClick,
                                onCheckedChange = {
                                    onButtonTone()
                                    onSlideDirectClickToggle()
                                },
                                value = onOffLabel(settings.androidTouch.slideDirectClick),
                                indentLevel = 1,
                            )

                            val scrollHint = when {
                                settings.stream.mouseScrollSensitivity <= 20 -> "Fast"
                                settings.stream.mouseScrollSensitivity <= 40 -> "Normal"
                                settings.stream.mouseScrollSensitivity <= 60 -> "Precise"
                                else -> "Slow"
                            }

                            ControlActionRow(
                                label = "Scroll sensitivity",
                                actionLabel = scrollHint,
                                onClick = {
                                    onButtonTone()
                                    val next = when {
                                        settings.stream.mouseScrollSensitivity <= 20 -> 40
                                        settings.stream.mouseScrollSensitivity <= 40 -> 60
                                        settings.stream.mouseScrollSensitivity <= 60 -> 80
                                        else -> 20
                                    }
                                    onMouseScrollSensitivityChange(next)
                                },
                                indentLevel = 1
                            )
                        }
                        ControlSwitchRow(
                            label = stringResource(R.string.stream_panel_touch_controller),
                            checked = touchControlsVisible,
                            onCheckedChange = {
                                onButtonTone()
                                onTouchControlsToggle()
                            },
                            value = stringResource(
                                if (touchControlsVisible) R.string.common_visible else R.string.common_hidden,
                            ),
                        )
                        ControlSwitchRow(
                            label = stringResource(R.string.stream_panel_touch_keyboard_mode),
                            checked = touchSettings.keyboardModeEnabled,
                            onCheckedChange = {
                                onButtonTone()
                                onKeyboardModeToggle(it)
                            },
                            value = onOffLabel(touchSettings.keyboardModeEnabled),
                        )
                        if (!touchSettings.keyboardModeEnabled) {
                            ControlNavigationRow(
                                label = stringResource(R.string.stream_panel_joysticks),
                                onClick = {
                                    onButtonTone()
                                    page = StreamControlsPage.Joysticks
                                },
                                value = stringResource(
                                    when (touchSettings.joystickMode) {
                                        TouchJoystickMode.Fixed -> R.string.stream_panel_joystick_fixed
                                        TouchJoystickMode.Dynamic -> R.string.stream_panel_joystick_dynamic
                                    },
                                ),
                            )
                        }
                        if (touchControlsVisible) {
                            val cleanStyle = touchSettings.touchControllerStyle == TouchControllerStyle.V2
                            ControlSwitchRow(
                                label = stringResource(R.string.stream_panel_clean_style),
                                checked = cleanStyle,
                                onCheckedChange = {
                                    onButtonTone()
                                    onToggleTouchControllerStyle()
                                },
                                value = onOffLabel(cleanStyle),
                            )
                        }
                        ControlSwitchRow(
                            label = stringResource(R.string.stream_panel_phone_rumble),
                            checked = settings.phoneRumbleFallback,
                            onCheckedChange = {
                                onButtonTone()
                                onPhoneRumbleFallbackToggle()
                            },
                            value = onOffLabel(settings.phoneRumbleFallback),
                        )
                    }
                    // Mouse mode (Left stick): shown for all profiles — works with both physical
                    // gamepad and touch controller.
                    ControlNavigationRow(
                        label = stringResource(R.string.stream_panel_mouse_mode),
                        onClick = {
                            onButtonTone()
                            page = StreamControlsPage.MouseMode
                        },
                        value = if (controllerMouseEmulationEnabled) {
                            stringResource(R.string.stream_panel_mouse_mode_summary)
                        } else {
                            onOffLabel(false)
                        },
                    )
                }
            }
            if (!tvProfile) item {
                ControlSection(stringResource(R.string.stream_panel_section_touch_layout)) {
                    if (gameLayouts != null) {
                        gameLayouts()
                    }
                    // 1.0.79: layout lock. When locked, edit mode cannot be entered,
                    // protecting a customized layout from accidental drags/resets.
                    val layoutLocked = touchSettings.layoutLocked
                    ControlSwitchRow(
                        label = stringResource(R.string.stream_panel_lock_layout),
                        checked = layoutLocked,
                        onCheckedChange = {
                            onButtonTone()
                            onTouchLayoutLockChange(it)
                        },
                        value = onOffLabel(layoutLocked),
                    )
                    ControlSwitchRow(
                        label = stringResource(R.string.stream_panel_drag_edit),
                        checked = touchLayoutEditing,
                        onCheckedChange = {
                            onButtonTone()
                            onTouchLayoutEditingToggle()
                        },
                        value = onOffLabel(touchLayoutEditing),
                        enabled = !layoutLocked,
                    )
                    ControlActionRow(
                        label = stringResource(R.string.stream_panel_reset_layout),
                        actionLabel = stringResource(R.string.action_reset),
                        onClick = {
                            onButtonTone()
                            // 1.0.79: confirm before discarding a customized layout.
                            showLayoutResetConfirm = true
                        },
                        value = stringResource(R.string.stream_panel_reset_layout_summary),
                    )
                    // These seven drive the touch overlay live: watching it move while dragging is
                    // the whole point, so they preview on every frame as well as committing.
                    TouchLayoutSlider(R.string.stream_panel_layout_scale, touchSettings.scale, 0.6f, 1.4f, TOUCH_SCALE_SLIDER_STEP, onTouchScaleChange)
                    TouchLayoutSlider(R.string.stream_panel_button_size, touchSettings.buttonScale, 0.65f, 1.5f, TOUCH_SCALE_SLIDER_STEP, onButtonScaleChange)
                    TouchLayoutSlider(R.string.stream_panel_opacity, touchSettings.opacity, 0.15f, 1f, TOUCH_SCALE_SLIDER_STEP, onOpacityChange)
                    TouchLayoutSlider(R.string.stream_panel_edge_padding, touchSettings.edgePaddingDp, 0f, 72f, TOUCH_DP_SLIDER_STEP, onTouchEdgePaddingChange, unit = DP_UNIT)
                    TouchLayoutSlider(R.string.stream_panel_bottom_padding, touchSettings.bottomPaddingDp, 0f, 120f, TOUCH_DP_SLIDER_STEP, onTouchBottomPaddingChange, unit = DP_UNIT)
                    TouchLayoutSlider(R.string.stream_panel_left_position, touchSettings.leftOffsetYDp, -160f, 160f, TOUCH_DP_SLIDER_STEP, onTouchLeftOffsetChange, unit = DP_UNIT)
                    TouchLayoutSlider(R.string.stream_panel_right_position, touchSettings.rightOffsetYDp, -160f, 160f, TOUCH_DP_SLIDER_STEP, onTouchRightOffsetChange, unit = DP_UNIT)
                }
            }
            item {
                StreamBugReporter(
                    submission = bugReportSubmission,
                    onSubmit = onBugReportSubmit,
                    onReset = onBugReportReset,
                    onButtonTone = onButtonTone,
                    preflightProvider = bugReportPreflightProvider,
                )
            }
                } // StreamControlsPage.Main
            } // when (currentPage)
        } // LazyColumn
        } // AnimatedContent
        } // Column
        } // CompositionLocalProvider
    } // Surface
    // 1.0.79: confirm before discarding a customized touch layout.
    if (showLayoutResetConfirm) {
        AlertDialog(
            onDismissRequest = { showLayoutResetConfirm = false },
            title = { Text(stringResource(R.string.stream_panel_reset_layout_confirm_title)) },
            text = { Text(stringResource(R.string.stream_panel_reset_layout_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLayoutResetConfirm = false
                        onButtonTone()
                        onTouchLayoutReset()
                    }
                ) {
                    Text(stringResource(R.string.action_reset))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLayoutResetConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
    DisposableEffect(Unit) {
        onDispose {
            NativeStreamInputRouter.clearStreamPanelTouchPassthroughBounds()
        }
    }
}

@Composable
private fun BugReportDataDisclosure(
    title: String,
    includeTypedTextWarning: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = OpenNowPalette.StatusNotice.copy(alpha = 0.10f),
        contentColor = TextPrimary,
        border = BorderStroke(1.dp, OpenNowPalette.StatusNotice.copy(alpha = 0.38f)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(
                title,
                color = OpenNowPalette.StatusNotice,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                stringResource(R.string.dlg_bugreport_upload_info, ANDROID_BUG_REPORT_ENDPOINT),
                color = TextMuted,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                stringResource(R.string.dlg_bugreport_log_info),
                color = TextPrimary,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
            )
            if (includeTypedTextWarning) {
                Text(
                    stringResource(R.string.dlg_bugreport_typed_info),
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                stringResource(R.string.dlg_bugreport_data_info),
                color = TextPrimary,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(R.string.dlg_bugreport_log_attached),
                color = TextMuted,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

/**
 * The one header for all three panel pages. Replaces three hand-rolled Rows that had drifted apart,
 * and — because it lives outside the scrolling area now — stays put while the page scrolls.
 */
/**
 * Publishes this composable's screen bounds to the native input router so touches landing on it are
 * treated as UI rather than forwarded into the game.
 *
 * Two guards the hand-written version did not have:
 *  - a zero-size measurement is ignored, instead of publishing a degenerate rect;
 *  - the rect is inflated slightly, because boundsInRoot() includes graphicsLayer transforms and
 *    the panel enters under scaleIn(0.96f) — mid-animation it would otherwise under-report and
 *    leak touches around its edge.
 *
 * The caller must keep this on a node whose size does not depend on its content. A content-driven
 * height would shrink the rect during a transition and leak touches into the game.
 */
@Composable
internal fun Modifier.streamTouchPassthrough(id: String, inflate: Dp = 8.dp): Modifier {
    val inflatePx = with(LocalDensity.current) { inflate.roundToPx() }
    DisposableEffect(id) {
        onDispose { NativeStreamInputRouter.clearOverlayTouchPassthroughBound(id) }
    }
    return onGloballyPositioned { coordinates ->
        val bounds = coordinates.boundsInRoot()
        if (bounds.width <= 0f || bounds.height <= 0f) return@onGloballyPositioned
        NativeStreamInputRouter.setOverlayTouchPassthroughBound(
            id,
            bounds.left.roundToInt() - inflatePx,
            bounds.top.roundToInt() - inflatePx,
            bounds.right.roundToInt() + inflatePx,
            bounds.bottom.roundToInt() + inflatePx,
        )
    }
}

private const val PASSTHROUGH_ID_PANEL = "controls-panel"
private const val PASSTHROUGH_ID_KEYBOARD = "keyboard-bar"
private const val PASSTHROUGH_ID_EXIT = "exit-confirmation"
private const val PASSTHROUGH_ID_QUICK_FAB = "quick-access-fab"

@Composable
private fun StreamPanelHeader(
    page: StreamControlsPage,
    gameTitle: String,
    status: String?,
    highlightDone: Boolean,
    focusRequester: FocusRequester,
    onBack: () -> Unit,
    onKeyboardOpen: () -> Unit,
    onExit: () -> Unit,
    onClose: () -> Unit,
    onButtonTone: () -> Unit,
) {
    val onMain = page == StreamControlsPage.Main
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = OpenNowSpacing.md + 2.dp,
                end = OpenNowSpacing.md + 2.dp,
                top = OpenNowSpacing.md + 2.dp,
                bottom = OpenNowSpacing.sm,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OpenNowSpacing.sm),
    ) {
        if (!onMain) {
            StreamPanelHeaderButton(
                onClick = {
                    onButtonTone()
                    onBack()
                },
                modifier = Modifier.focusRequester(focusRequester),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_back), maxLines = 1)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(
                    when (page) {
                        StreamControlsPage.Main -> R.string.stream_panel_title
                        StreamControlsPage.StatusBar -> R.string.stream_statusbar_title
                        StreamControlsPage.Joysticks -> R.string.stream_joysticks_title
                        StreamControlsPage.MouseMode -> R.string.stream_mouse_mode_title
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                when (page) {
                    StreamControlsPage.Main -> gameTitle
                    StreamControlsPage.StatusBar -> stringResource(R.string.stream_statusbar_subtitle)
                    StreamControlsPage.Joysticks -> stringResource(R.string.stream_joysticks_subtitle)
                    StreamControlsPage.MouseMode -> stringResource(R.string.stream_mouse_mode_subtitle)
                },
                color = TextMuted,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onMain) {
            if (status != null) {
                Text(status, color = TextMuted, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            StreamPanelHeaderButton(
                onClick = {
                    onButtonTone()
                    onKeyboardOpen()
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_keyboard),
                    contentDescription = stringResource(R.string.stream_panel_cd_keyboard),
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            StreamPanelHeaderButton(
                onClick = {
                    onButtonTone()
                    onExit()
                },
            ) {
                Text(stringResource(R.string.stream_panel_exit), maxLines = 1)
            }
            val doneAction = {
                onButtonTone()
                onClose()
            }
            if (highlightDone) {
                var doneFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = doneAction,
                    modifier = Modifier
                        .focusRequester(focusRequester)
                        .onFocusChanged { doneFocused = it.isFocused },
                    border = BorderStroke(2.dp, if (doneFocused) MaterialTheme.colorScheme.primary else TextPrimary),
                    contentPadding = PaddingValues(horizontal = OpenNowSpacing.md, vertical = 6.dp),
                ) {
                    Text(stringResource(R.string.stream_panel_done), maxLines = 1)
                }
            } else {
                StreamPanelHeaderButton(onClick = doneAction, modifier = Modifier.focusRequester(focusRequester)) {
                    Text(stringResource(R.string.stream_panel_done), maxLines = 1)
                }
            }
        }
    }
}

/**
 * An outlined button that actually shows a focus ring. OutlinedButton alone gives no visible focus
 * state here, so the panel used to repeat this onFocusChanged + border pattern per button.
 */
@Composable
private fun StreamPanelHeaderButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.onFocusChanged { focused = it.isFocused },
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        content = content,
    )
}

/** Slides forward going into a sub-page and back coming out of one. */
private fun streamPanelPageTransition(
    from: StreamControlsPage,
    to: StreamControlsPage,
    reduceMotion: Boolean,
): ContentTransform {
    if (reduceMotion) {
        return fadeIn(tween(0)) togetherWith fadeOut(tween(0))
    }
    val forward = from == StreamControlsPage.Main && to != StreamControlsPage.Main
    val duration = OpenNowMotion.DurationStandard
    val easing = OpenNowMotion.EasingStandard
    return (
        slideInHorizontally(tween(duration, easing = easing)) { width -> if (forward) width / 6 else -width / 6 } +
            fadeIn(tween(duration, easing = easing))
        ) togetherWith (
        slideOutHorizontally(tween(duration, easing = easing)) { width -> if (forward) -width / 6 else width / 6 } +
            fadeOut(tween(OpenNowMotion.DurationFast, easing = easing))
        )
}

@Composable
private fun BugReportSubmissionRequirements(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.dlg_bugreport_english_only),
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.error,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BugReportPreflightDeckView(
    deck: BugReportPreflightDeck,
    page: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRefresh: () -> Unit,
    onCancel: () -> Unit,
) {
    val card = deck.cards[page]
    val accent = when (card.tone) {
        BugReportPreflightTone.Healthy -> Green
        BugReportPreflightTone.Notice -> MaterialTheme.colorScheme.primary
        BugReportPreflightTone.Warning -> Color(0xffffc266)
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.dlg_before_you_report), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.dlg_live_checks_title),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                "${page + 1} / ${deck.cards.size}",
                color = accent,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            deck.cards.indices.forEach { index ->
                Box(
                    Modifier
                        .height(4.dp)
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (index <= page) accent else Color.White.copy(alpha = 0.10f)),
                )
            }
        }

        AnimatedContent(
            targetState = page,
            transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(100)) },
            label = "bug-report-preflight-card",
        ) { targetPage ->
            val targetCard = deck.cards[targetPage]
            val targetAccent = when (targetCard.tone) {
                BugReportPreflightTone.Healthy -> Green
                BugReportPreflightTone.Notice -> MaterialTheme.colorScheme.primary
                BugReportPreflightTone.Warning -> Color(0xffffc266)
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = targetAccent.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, targetAccent.copy(alpha = 0.34f)),
            ) {
                Column(
                    modifier = Modifier.padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        targetCard.label,
                        color = targetAccent,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        targetCard.title,
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        targetCard.summary,
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (targetCard.facts.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            targetCard.facts.forEach { fact ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = PanelAlt,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                                ) {
                                    Text(
                                        fact,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        color = TextPrimary,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    }
                    if (targetCard.recommendations.isNotEmpty()) {
                        Text(
                            stringResource(R.string.dlg_matched_suggestions),
                            color = targetAccent,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        targetCard.recommendations.forEach { finding ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Surface(
                                    modifier = Modifier.size(7.dp).offset(y = 6.dp),
                                    shape = CircleShape,
                                    color = targetAccent,
                                ) {}
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        finding.title,
                                        color = TextPrimary,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        finding.detail,
                                        color = TextMuted,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            stringResource(R.string.dlg_no_suggestions),
                            color = targetAccent,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        Text(
            stringResource(R.string.dlg_still_happening),
            color = TextMuted,
            style = MaterialTheme.typography.labelSmall,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onRefresh) {
                Text(stringResource(R.string.action_refresh))
            }
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = if (page == 0) onCancel else onPrevious) {
                Text(if (page == 0) stringResource(R.string.action_cancel) else stringResource(R.string.action_back))
            }
            Button(onClick = onNext) {
                Text(if (page == deck.cards.lastIndex) stringResource(R.string.action_continue) else stringResource(R.string.action_next))
            }
        }
    }
}

@Composable
private fun StreamBugReporter(
    submission: BugReportSubmissionState,
    onSubmit: (String, String) -> Unit,
    onReset: () -> Unit,
    onButtonTone: () -> Unit,
    preflightProvider: () -> BugReportPreflightDeck,
    initiallyExpanded: Boolean = false,
    onExpandedClose: () -> Unit = {},
) {
    var expanded by rememberSaveable(initiallyExpanded) { mutableStateOf(initiallyExpanded) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var consentChecked by rememberSaveable { mutableStateOf(false) }
    var confirmationOpen by rememberSaveable { mutableStateOf(false) }
    var preflightReviewed by rememberSaveable { mutableStateOf(false) }
    var preflightPage by rememberSaveable { mutableStateOf(0) }
    var preflightDeck by remember { mutableStateOf<BugReportPreflightDeck?>(null) }

    LaunchedEffect(expanded) {
        if (expanded && !preflightReviewed && preflightDeck == null) {
            preflightDeck = preflightProvider()
        }
    }

    ControlSection(stringResource(R.string.bug_report_section)) {
        if (!expanded) {
            ControlActionRow(
                label = stringResource(R.string.bug_report_open_label),
                actionLabel = stringResource(R.string.action_open),
                onClick = {
                    onButtonTone()
                    preflightReviewed = false
                    preflightPage = 0
                    preflightDeck = preflightProvider()
                    expanded = true
                },
                value = stringResource(R.string.bug_report_open_summary),
            )
            return@ControlSection
        }

        if (submission.submitted) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Green.copy(alpha = 0.12f),
                contentColor = TextPrimary,
                border = BorderStroke(1.dp, Green.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Green)
                        Text(stringResource(R.string.dlg_bug_report_sent), fontWeight = FontWeight.Bold)
                    }
                    Text(
                        submission.reference?.let { "PrintedWaste reference: $it" }
                            ?: "PrintedWaste received your report.",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onButtonTone()
                                title = ""
                                description = ""
                                consentChecked = false
                                confirmationOpen = false
                                preflightReviewed = false
                                preflightPage = 0
                                preflightDeck = preflightProvider()
                                onReset()
                            },
                        ) {
                            Text(stringResource(R.string.dlg_send_another))
                        }
                        TextButton(
                            onClick = {
                                onButtonTone()
                                preflightReviewed = false
                                preflightPage = 0
                                preflightDeck = null
                                expanded = false
                                onExpandedClose()
                            },
                        ) {
                            Text(stringResource(R.string.action_close))
                        }
                    }
                }
            }
            return@ControlSection
        }

        if (!preflightReviewed) {
            val deck = preflightDeck
            if (deck == null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.dlg_checking_session), color = TextMuted)
                }
            } else {
                BugReportPreflightDeckView(
                    deck = deck,
                    page = preflightPage.coerceIn(deck.cards.indices),
                    onPrevious = {
                        onButtonTone()
                        preflightPage = (preflightPage - 1).coerceAtLeast(0)
                    },
                    onNext = {
                        onButtonTone()
                        if (preflightPage < deck.cards.lastIndex) {
                            preflightPage += 1
                        } else {
                            preflightReviewed = true
                        }
                    },
                    onRefresh = {
                        onButtonTone()
                        preflightPage = 0
                        preflightDeck = preflightProvider()
                    },
                    onCancel = {
                        onButtonTone()
                        preflightReviewed = false
                        preflightPage = 0
                        preflightDeck = null
                        expanded = false
                        onExpandedClose()
                    },
                )
            }
            return@ControlSection
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.dlg_report_stream_bug), fontWeight = FontWeight.Bold)
                    Text(
                        stringResource(R.string.dlg_describe_problem),
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                TextButton(
                    enabled = !submission.uploading,
                    onClick = {
                        onButtonTone()
                        preflightReviewed = false
                        preflightPage = 0
                        preflightDeck = preflightProvider()
                    },
                ) {
                    Text(stringResource(R.string.dlg_checks))
                }
                TextButton(
                    enabled = !submission.uploading,
                    onClick = {
                        onButtonTone()
                        preflightReviewed = false
                        preflightPage = 0
                        preflightDeck = null
                        expanded = false
                        onExpandedClose()
                    },
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }

            BugReportSubmissionRequirements()

            BugReportDataDisclosure(
                title = "Before you send",
                includeTypedTextWarning = true,
            )

            OutlinedTextField(
                value = title,
                onValueChange = { value ->
                    title = value
                    if (submission.error != null) onReset()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !submission.uploading,
                singleLine = true,
                label = { Text(stringResource(R.string.dlg_issue_title)) },
                placeholder = { Text(stringResource(R.string.dlg_issue_placeholder)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                value = description,
                onValueChange = { value ->
                    description = value
                    if (submission.error != null) onReset()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp),
                enabled = !submission.uploading,
                minLines = 4,
                maxLines = 7,
                label = { Text(stringResource(R.string.dlg_what_happened)) },
                placeholder = { Text(stringResource(R.string.dlg_description_placeholder)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !submission.uploading) {
                        consentChecked = !consentChecked
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = consentChecked,
                    onCheckedChange = { consentChecked = it },
                    enabled = !submission.uploading,
                )
                Text(
                    stringResource(R.string.dlg_consent_upload),
                    modifier = Modifier.weight(1f),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            submission.error?.let { error ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    contentColor = MaterialTheme.colorScheme.error,
                ) {
                    Text(
                        error,
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            Button(
                onClick = {
                    onButtonTone()
                    confirmationOpen = true
                },
                enabled = title.isNotBlank() &&
                    description.isNotBlank() &&
                    consentChecked &&
                    !submission.uploading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (submission.uploading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.dlg_uploading_report))
                } else {
                    Text(stringResource(R.string.dlg_send_bug_report))
                }
            }
        }
    }

    if (confirmationOpen) {
        AlertDialog(
            onDismissRequest = { confirmationOpen = false },
            title = { Text(stringResource(R.string.dlg_upload_bug_report)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BugReportSubmissionRequirements()
                    Text(
                        stringResource(R.string.dlg_report_uploaded_info),
                    )
                    Text(
                        stringResource(R.string.dlg_report_includes_info),
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        stringResource(R.string.dlg_data_not_sold),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onButtonTone()
                        confirmationOpen = false
                        onSubmit(title, description)
                    },
                ) {
                    Text(stringResource(R.string.dlg_upload_to_printedwaste))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onButtonTone()
                        confirmationOpen = false
                    },
                ) {
                    Text(stringResource(R.string.dlg_go_back))
                }
            },
        )
    }
}

private fun LazyListScope.joystickPageItems(
    settings: AndroidTouchSettings,
    onModeToggle: () -> Unit,
    onDeadZoneChange: (Float) -> Unit,
    onStickScaleChange: (Float) -> Unit,
    onButtonTone: () -> Unit,
) {
    item {
        val dynamic = settings.joystickMode == TouchJoystickMode.Dynamic
        ControlSwitchRow(
            label = stringResource(R.string.stream_joysticks_dynamic),
            checked = dynamic,
            onCheckedChange = {
                onButtonTone()
                onModeToggle()
            },
            value = stringResource(
                if (dynamic) R.string.stream_joysticks_dynamic_on else R.string.stream_joysticks_dynamic_off,
            ),
        )
    }
    item {
        TouchLayoutSlider(R.string.stream_joysticks_stick_size, settings.stickScale, 0.65f, 1.5f, TOUCH_SCALE_SLIDER_STEP, onStickScaleChange)
    }
    item {
        TouchLayoutSlider(R.string.stream_joysticks_dead_zone, settings.joystickDeadZone, 0f, 0.3f, JOYSTICK_DEAD_ZONE_STEP, onDeadZoneChange)
    }
    item {
        Text(
            stringResource(R.string.stream_joysticks_explainer),
            color = TextMuted,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private fun LazyListScope.mouseModePageItems(
    settings: AppSettings,
    controllerMouseEmulationEnabled: Boolean,
    onControllerMouseEmulationToggle: () -> Unit,
    onMouseSensitivityChange: (Float) -> Unit,
    onMouseScrollSensitivityChange: (Int) -> Unit,
    onNativeTouchScrollScaleChange: (Float) -> Unit,
    onNativeTouchJitterThresholdChange: (Float) -> Unit,
    onButtonTone: () -> Unit,
) {
    item {
        ControlSwitchRow(
            label = "Enable Mouse Mode",
            checked = controllerMouseEmulationEnabled,
            onCheckedChange = {
                onButtonTone()
                onControllerMouseEmulationToggle()
            },
            value = onOffLabel(controllerMouseEmulationEnabled),
        )
    }
    if (controllerMouseEmulationEnabled) {
        item {
            ControlSliderRow(
                label = "Mouse sensitivity",
                value = settings.stream.mouseSensitivity,
                min = 0.25f,
                max = 3f,
                step = 0.05f,
                onChange = onMouseSensitivityChange,
                valueFormatter = { "%.2fx".format(it) }
            )
        }
        item {
            val scrollHint = when {
                settings.stream.mouseScrollSensitivity <= 20 -> "Fast"
                settings.stream.mouseScrollSensitivity <= 40 -> "Normal"
                settings.stream.mouseScrollSensitivity <= 60 -> "Precise"
                else -> "Slow"
            }
            ControlSliderRow(
                label = "Scroll sensitivity",
                value = settings.stream.mouseScrollSensitivity.toFloat(),
                min = 10f,
                max = 100f,
                step = 5f,
                onChange = { onMouseScrollSensitivityChange(it.toInt()) },
                descriptionProvider = { "Speed: $scrollHint" }
            )
        }
    }
    if (settings.androidTouch.nativeTouchMode != NativeTouchMode.Off) {
        item {
            val scrollSpeedLabel = when {
                settings.androidTouch.nativeTouchScrollScale <= 0.5f -> "Very slow"
                settings.androidTouch.nativeTouchScrollScale <= 0.8f -> "Slow"
                settings.androidTouch.nativeTouchScrollScale <= 1.2f -> "Normal"
                settings.androidTouch.nativeTouchScrollScale <= 1.6f -> "Fast"
                else -> "Very fast"
            }
            ControlSliderRow(
                label = "Touch scroll speed",
                value = settings.androidTouch.nativeTouchScrollScale,
                min = 0.25f,
                max = 2.0f,
                step = 0.05f,
                onChange = onNativeTouchScrollScaleChange,
                descriptionProvider = { scrollSpeedLabel }
            )
        }
        item {
            ControlSliderRow(
                label = "Touch tap stability",
                value = settings.androidTouch.nativeTouchJitterThresholdDp,
                min = 0f,
                max = 24f,
                step = 1f,
                onChange = onNativeTouchJitterThresholdChange,
                valueFormatter = { "${it.toInt()}dp" }
            )
        }
    }
}


@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.statusBarPageItems(
    settings: AppSettings,
    statsVisible: Boolean,
    onStatsToggle: () -> Unit,
    onStatsStyleCycle: () -> Unit,
    onStatsPositionCycle: () -> Unit,
    onStatsMetricsChange: (StreamStatsMetrics) -> Unit,
    onButtonTone: () -> Unit,
) {
    val metrics = settings.streamStatsMetrics
    item {
        ControlSwitchRow(
            label = stringResource(R.string.common_visible),
            checked = statsVisible,
            onCheckedChange = {
                onButtonTone()
                onStatsToggle()
            },
            value = onOffLabel(statsVisible),
        )
    }
    item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OpenNowSpacing.sm)) {
            ControlActionRow(
                label = stringResource(R.string.stream_statusbar_appearance),
                actionLabel = settings.streamStatsStyle.label,
                onClick = {
                    onButtonTone()
                    onStatsStyleCycle()
                },
                modifier = Modifier.weight(1f),
            )
            ControlActionRow(
                label = stringResource(R.string.stream_statusbar_position),
                actionLabel = settings.streamStatsPosition.label,
                onClick = {
                    onButtonTone()
                    onStatsPositionCycle()
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
    item {
        Text(
            stringResource(R.string.stream_statusbar_items),
            color = TextMuted,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
    }
    item {
        // Ten small toggles side by side; the standard row height would waste the panel.
        val statusBarMetricStyle = ControlRowStyle.stream().copy(
            verticalPadding = 6.dp,
            labelStyle = MaterialTheme.typography.labelMedium,
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = when {
                maxWidth >= 800.dp -> 5
                maxWidth >= 620.dp -> 4
                maxWidth >= 460.dp -> 3
                else -> 2
            }
            val gap = 8.dp
            val itemWidth = (maxWidth - gap * (columns - 1)) / columns.toFloat()
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = columns,
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                ControlSwitchRow(
                    label = stringResource(R.string.stream_statusbar_metric_fps),
                    checked = metrics.fps,
                    onCheckedChange = {
                    onButtonTone()
                    onStatsMetricsChange(metrics.copy(fps = !metrics.fps))
                    },
                    modifier = Modifier.width(itemWidth),
                    style = statusBarMetricStyle,
                )
                ControlSwitchRow(
                    label = stringResource(R.string.stream_statusbar_metric_ping),
                    checked = metrics.ping,
                    onCheckedChange = {
                    onButtonTone()
                    onStatsMetricsChange(metrics.copy(ping = !metrics.ping))
                    },
                    modifier = Modifier.width(itemWidth),
                    style = statusBarMetricStyle,
                )
                ControlSwitchRow(
                    label = stringResource(R.string.stream_statusbar_metric_bitrate),
                    checked = metrics.bitrate,
                    onCheckedChange = {
                    onButtonTone()
                    onStatsMetricsChange(metrics.copy(bitrate = !metrics.bitrate))
                    },
                    modifier = Modifier.width(itemWidth),
                    style = statusBarMetricStyle,
                )
                ControlSwitchRow(
                    label = stringResource(R.string.stream_statusbar_metric_battery),
                    checked = metrics.battery,
                    onCheckedChange = {
                    onButtonTone()
                    onStatsMetricsChange(metrics.copy(battery = !metrics.battery))
                    },
                    modifier = Modifier.width(itemWidth),
                    style = statusBarMetricStyle,
                )
                ControlSwitchRow(
                    label = stringResource(R.string.stream_statusbar_metric_connection),
                    checked = metrics.connection,
                    onCheckedChange = {
                    onButtonTone()
                    onStatsMetricsChange(metrics.copy(connection = !metrics.connection))
                    },
                    modifier = Modifier.width(itemWidth),
                    style = statusBarMetricStyle,
                )
                ControlSwitchRow(
                    label = stringResource(R.string.stream_statusbar_metric_resolution),
                    checked = metrics.resolution,
                    onCheckedChange = {
                    onButtonTone()
                    onStatsMetricsChange(metrics.copy(resolution = !metrics.resolution))
                    },
                    modifier = Modifier.width(itemWidth),
                    style = statusBarMetricStyle,
                )
                ControlSwitchRow(
                    label = stringResource(R.string.stream_statusbar_metric_codec),
                    checked = metrics.codec,
                    onCheckedChange = {
                    onButtonTone()
                    onStatsMetricsChange(metrics.copy(codec = !metrics.codec))
                    },
                    modifier = Modifier.width(itemWidth),
                    style = statusBarMetricStyle,
                )
                ControlSwitchRow(
                    label = stringResource(R.string.stream_statusbar_metric_server),
                    checked = metrics.location,
                    onCheckedChange = {
                    onButtonTone()
                    onStatsMetricsChange(metrics.copy(location = !metrics.location))
                    },
                    modifier = Modifier.width(itemWidth),
                    style = statusBarMetricStyle,
                )
                ControlSwitchRow(
                    label = stringResource(R.string.stream_statusbar_metric_latency),
                    checked = metrics.latency,
                    onCheckedChange = {
                    onButtonTone()
                    onStatsMetricsChange(metrics.copy(latency = !metrics.latency))
                    },
                    modifier = Modifier.width(itemWidth),
                    style = statusBarMetricStyle,
                )
                ControlSwitchRow(
                    label = stringResource(R.string.stream_statusbar_metric_loss),
                    checked = metrics.packetLoss,
                    onCheckedChange = {
                    onButtonTone()
                    onStatsMetricsChange(metrics.copy(packetLoss = !metrics.packetLoss))
                    },
                    modifier = Modifier.width(itemWidth),
                    style = statusBarMetricStyle,
                )
                ControlSwitchRow(
                    label = stringResource(R.string.stream_statusbar_metric_session_time),
                    checked = metrics.sessionTime,
                    onCheckedChange = {
                    onButtonTone()
                    onStatsMetricsChange(metrics.copy(sessionTime = !metrics.sessionTime))
                    },
                    modifier = Modifier.width(itemWidth),
                    style = statusBarMetricStyle,
                )
            }
        }
    }
}

/**
 * The three bare key buttons in the Input section. Extracted so the manual focus-ring pattern the
 * panel needs lives in one place instead of being repeated per button.
 */
@Composable
private fun StreamPanelKeyButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.onFocusChanged { focused = it.isFocused },
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Text(label, maxLines = 1)
    }
}

/**
 * A touch-layout slider. Unlike the settings sliders these preview on every drag frame, because
 * the overlay they are adjusting is on screen underneath the panel and watching it move is the
 * point of the control.
 */
@Composable
private fun TouchLayoutSlider(
    @StringRes labelRes: Int,
    value: Float,
    min: Float,
    max: Float,
    step: Float,
    onChange: (Float) -> Unit,
    unit: String? = null,
) {
    ControlSliderRow(
        label = stringResource(labelRes),
        value = value,
        min = min,
        max = max,
        step = step,
        onChange = onChange,
        onChangePreview = onChange,
        unit = unit,
    )
}

/** "On" / "Off", so the same boolean reads the same way everywhere. */
@Composable
private fun onOffLabel(enabled: Boolean): String =
    stringResource(if (enabled) R.string.common_on else R.string.common_off)

private const val SHARPENING_SLIDER_STEP = 0.05f
private const val TOUCH_SCALE_SLIDER_STEP = 0.05f
private const val TOUCH_DP_SLIDER_STEP = 2f
private const val JOYSTICK_DEAD_ZONE_STEP = 0.01f
private const val DP_UNIT = "dp"

@Composable
private fun StreamKeyboardBar(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onEsc: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inputFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val sendIfReady = {
        if (text.isNotBlank()) {
            onSend()
        }
    }
    LaunchedEffect(Unit) {
        delay(80)
        runCatching { inputFocusRequester.requestFocus() }
        keyboardController?.show()
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            // The keyboard bar registered no passthrough bounds at all, so on a phone every tap on
            // it — including on the text field — was also forwarded into the game as touch input.
            .streamTouchPassthrough(PASSTHROUGH_ID_KEYBOARD),
        // Bottom-anchored, so only the top corners round. It was the one square-cornered overlay.
        shape = RoundedCornerShape(topStart = OpenNowRadius.lg, topEnd = OpenNowRadius.lg),
        color = OpenNowPalette.PanelOverVideo,
        border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
        tonalElevation = 8.dp,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(OpenNowSpacing.md),
            verticalArrangement = Arrangement.spacedBy(OpenNowSpacing.sm),
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(inputFocusRequester),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.osd_type_into_stream), color = TextMuted) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { sendIfReady() }),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = sendIfReady, enabled = text.isNotBlank(), modifier = Modifier.weight(1f)) { Text(stringResource(R.string.action_send)) }
                OutlinedButton(onClick = onBackspace, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.stream_panel_key_backspace)) }
                OutlinedButton(onClick = onEnter, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.stream_panel_key_enter)) }
                OutlinedButton(onClick = onEsc, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.stream_panel_key_esc)) }
                TextButton(
                    onClick = {
                        keyboardController?.hide()
                        onDone()
                    },
                ) { Text(stringResource(R.string.action_done)) }
            }
        }
    }
}

// 1.0.60: TranslateOverlay/TranslateResultCard removed (dead code)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreamStatsPill(
    streamStats: StreamRuntimeStats,
    streamSettings: StreamSettings,
    style: StreamStatsStyle,
    metrics: StreamStatsMetrics,
    serverLocation: String?,
    sessionLimit: SmartSessionLimit?,
    sessionStartedAtMs: Long,
    sessionNowMs: Long,
    backgroundOpacity: Float = 0.52f,
    modifier: Modifier = Modifier,
) {
    if (metrics.enabledCount() == 0) return
    val compact = style == StreamStatsStyle.Compact
    val deviceStatus = rememberCompactStreamDeviceStatus()
    Surface(
        modifier = modifier
            .padding(OpenNowSpacing.sm)
            .widthIn(max = if (compact) 720.dp else 300.dp),
        shape = RoundedCornerShape(if (compact) OpenNowRadius.full else OpenNowRadius.lg),
        // Stays genuinely see-through — this one sits over gameplay by design. The hairline is
        // what keeps its edge readable against a bright frame. Opacity is user-adjustable.
        color = Panel.copy(alpha = backgroundOpacity.coerceIn(0.05f, 1f)),
        border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
        tonalElevation = 0.dp,
    ) {
        if (compact) {
            Row(
                Modifier.padding(horizontal = OpenNowSpacing.md, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(OpenNowSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StreamStatsMetricItems(streamStats, streamSettings, metrics, deviceStatus, serverLocation, sessionLimit, sessionStartedAtMs, sessionNowMs)
            }
        } else {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OpenNowSpacing.md, vertical = OpenNowSpacing.sm),
                maxItemsInEachRow = 2,
                horizontalArrangement = Arrangement.spacedBy(OpenNowSpacing.md),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StreamStatsMetricItems(
                    streamStats,
                    streamSettings,
                    metrics,
                    deviceStatus,
                    serverLocation,
                    sessionLimit,
                    sessionStartedAtMs,
                    sessionNowMs,
                    // Two aligned columns instead of a ragged pair of runs.
                    itemModifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ActiveStreamModePill(
    status: ActiveStreamModeStatus,
    recoveryReason: String?,
    bugReportSubmission: BugReportSubmissionState,
    onBugReportSubmit: (String, String) -> Unit,
    onBugReportReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val changes = remember(status) { activeStreamModeDisplayChanges(status) }
    if (changes.isEmpty()) return
    val causeAssessment = remember(status, recoveryReason) {
        activeStreamModeCauseAssessment(status, recoveryReason)
    }
    val developerReport = remember(status, recoveryReason) {
        activeStreamModeDeveloperReport(status, recoveryReason)
    }
    val headline = changes.first().let { "${it.label} ${it.requestedValue} → ${it.actualValue}" }
    val noticeKey = remember(changes, recoveryReason) {
        changes.joinToString("|") { "${it.label}:${it.requestedValue}:${it.actualValue}" } +
            "|${recoveryReason.orEmpty()}"
    }
    var noticeVisible by remember(noticeKey) { mutableStateOf(true) }
    var detailsOpen by remember(noticeKey) { mutableStateOf(false) }
    var reportConfirmationOpen by remember(noticeKey) { mutableStateOf(false) }

    LaunchedEffect(noticeKey) {
        noticeVisible = true
        delay(ACTIVE_STREAM_MODE_NOTICE_DURATION_MS)
        noticeVisible = false
    }

    AnimatedVisibility(
        visible = noticeVisible,
        modifier = modifier.padding(horizontal = 8.dp),
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Surface(
            modifier = Modifier
                .semantics { contentDescription = "$headline. Tap for details." }
                .clickable {
                    if (!bugReportSubmission.uploading) onBugReportReset()
                    detailsOpen = true
                }
                .focusable(),
            shape = RoundedCornerShape(999.dp),
            color = Color(0xff4a2f0b).copy(alpha = 0.88f),
            tonalElevation = 0.dp,
        ) {
            Text(
                text = headline,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                color = Color(0xffffd38a),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    if (detailsOpen) {
        AlertDialog(
            onDismissRequest = {
                if (!bugReportSubmission.uploading) detailsOpen = false
            },
            title = { Text(stringResource(R.string.dlg_stream_profile_changed)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 560.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = OpenNowPalette.StatusNotice.copy(alpha = 0.10f),
                        contentColor = TextPrimary,
                        border = BorderStroke(1.dp, OpenNowPalette.StatusNotice.copy(alpha = 0.32f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Why it happened",
                                color = OpenNowPalette.StatusNotice,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = causeAssessment.summary,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        changes.forEach { change ->
                            Column {
                                Text(
                                    text = change.label,
                                    color = TextMuted,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                Text(
                                    text = "${change.requestedValue} → ${change.actualValue}",
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                    when {
                        bugReportSubmission.uploading -> Text(
                            text = "Sending the report and redacted diagnostics…",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        bugReportSubmission.submitted -> Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = Green.copy(alpha = 0.12f),
                            contentColor = Green,
                        ) {
                            Text(
                                text = bugReportSubmission.reference?.let { "Sent to developer • Reference $it" }
                                    ?: "Sent to developer",
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        bugReportSubmission.error != null -> Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            contentColor = MaterialTheme.colorScheme.error,
                        ) {
                            Text(
                                text = bugReportSubmission.error,
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    Text(
                        text = "Your saved stream settings were not changed.",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
            confirmButton = {
                when {
                    bugReportSubmission.uploading -> Button(
                        enabled = false,
                        onClick = {},
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.dlg_sending))
                    }
                    bugReportSubmission.submitted -> TextButton(onClick = { detailsOpen = false }) {
                        Text(stringResource(R.string.action_done))
                    }
                    else -> Button(
                        onClick = {
                            onBugReportReset()
                            detailsOpen = false
                            reportConfirmationOpen = true
                        },
                    ) {
                        Text(if (bugReportSubmission.error == null) stringResource(R.string.dlg_send_to_developer) else stringResource(R.string.action_retry))
                    }
                }
            },
            dismissButton = {
                if (!bugReportSubmission.uploading && !bugReportSubmission.submitted) {
                    TextButton(onClick = { detailsOpen = false }) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            },
        )
    }

    if (reportConfirmationOpen) {
        AlertDialog(
            onDismissRequest = {
                reportConfirmationOpen = false
                detailsOpen = true
            },
            title = { Text(stringResource(R.string.dlg_send_stream_diagnostics)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.dlg_profile_change_send_info),
                    )
                    BugReportDataDisclosure(
                        title = "Your device information will also be sent",
                        includeTypedTextWarning = false,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        reportConfirmationOpen = false
                        onBugReportSubmit(developerReport.title, developerReport.description)
                        detailsOpen = true
                    },
                ) {
                    Text(stringResource(R.string.dlg_send_diagnostics))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        reportConfirmationOpen = false
                        detailsOpen = true
                    },
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ThermalWarningPill(
    tempC: Float?,
    modifier: Modifier = Modifier,
) {
    val text = if (tempC != null) {
        stringResource(R.string.thermal_warning_pill, tempC.roundToInt())
    } else {
        stringResource(R.string.thermal_warning_pill_no_temp)
    }

    Surface(
        modifier = modifier.padding(horizontal = 8.dp),
        shape = RoundedCornerShape(999.dp),
        color = Color(0xff4a2f0b).copy(alpha = 0.88f),
        tonalElevation = 0.dp,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            color = Color(0xffffd38a),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal data class ActiveStreamModeDisplayChange(
    val label: String,
    val requestedValue: String,
    val actualValue: String,
)

internal fun activeStreamModeDisplayChanges(status: ActiveStreamModeStatus): List<ActiveStreamModeDisplayChange> {
    val requested = status.requestedProfile
    val actual = status.transportProfile
    return buildList {
        if (status.requestedResolution != status.displayedResolution) {
            add(
                ActiveStreamModeDisplayChange(
                    label = "Resolution",
                    requestedValue = formatRuntimeResolution(status.requestedResolution),
                    actualValue = formatRuntimeResolution(status.displayedResolution),
                ),
            )
        }
        if (requested.codec != actual.codec) {
            add(ActiveStreamModeDisplayChange("Codec", requested.codec.name, actual.codec.name))
        }
        if (requested.fps != actual.fps) {
            add(ActiveStreamModeDisplayChange("FPS", requested.fps.toString(), actual.fps.toString()))
        }
        if (requested.maxBitrateMbps != actual.maxBitrateMbps) {
            add(
                ActiveStreamModeDisplayChange(
                    "Bitrate",
                    "${requested.maxBitrateMbps} Mbps",
                    "${actual.maxBitrateMbps} Mbps",
                ),
            )
        }
        if (requested.hdrEnabled != actual.hdrEnabled) {
            add(ActiveStreamModeDisplayChange("HDR", requested.hdrEnabled.onOffLabel(), actual.hdrEnabled.onOffLabel()))
        }
        if (requested.colorQuality != actual.colorQuality) {
            add(ActiveStreamModeDisplayChange("Color", requested.colorQuality.label, actual.colorQuality.label))
        }
        if (requested.enableCloudGsync != actual.enableCloudGsync) {
            add(
                ActiveStreamModeDisplayChange(
                    "Cloud G-Sync",
                    requested.enableCloudGsync.onOffLabel(),
                    actual.enableCloudGsync.onOffLabel(),
                ),
            )
        }
        if (requested.enableL4S != actual.enableL4S) {
            add(ActiveStreamModeDisplayChange("L4S", requested.enableL4S.onOffLabel(), actual.enableL4S.onOffLabel()))
        }
        if (requested.streamSharpeningEnabled != actual.streamSharpeningEnabled) {
            add(
                ActiveStreamModeDisplayChange(
                    "Sharpening",
                    requested.streamSharpeningEnabled.onOffLabel(),
                    actual.streamSharpeningEnabled.onOffLabel(),
                ),
            )
        }
    }
}

private fun Boolean.onOffLabel(): String = if (this) "On" else "Off"

internal data class ActiveStreamModeCauseAssessment(
    val summary: String,
)

internal fun activeStreamModeCauseAssessment(
    status: ActiveStreamModeStatus,
    recoveryReason: String?,
): ActiveStreamModeCauseAssessment {
    val requestedCodec = status.requestedProfile.codec.name
    val actualCodec = status.transportProfile.codec.name
    val primaryChange = activeStreamModeDisplayChanges(status).firstOrNull()
    val saferProfileSummary = primaryChange?.let {
        "a safer profile (${it.label} ${it.requestedValue} to ${it.actualValue})"
    } ?: "a safer live profile"
    val recordedReason = recoveryReason?.trim()?.takeIf(String::isNotEmpty)
    val lowerReason = recordedReason?.lowercase(Locale.US).orEmpty()
    val summary = when {
        "did not negotiate" in lowerReason ->
            "WebRTC could not negotiate the requested $requestedCodec codec for this connection, so NanaPlay retried the local video transport with $actualCodec."
        "video offer" in lowerReason ->
            "The session did not provide a video offer before the startup timeout, so NanaPlay retried the local video transport with $actualCodec."
        "no frame rendered" in lowerReason || "first video frame" in lowerReason ->
            "Video data arrived, but the device did not render a frame before the recovery timeout. NanaPlay applied $saferProfileSummary to restore video."
        "decoder stalled" in lowerReason || "media stall" in lowerReason ->
            "The device decoder stopped producing video frames during startup. NanaPlay applied $saferProfileSummary while keeping the same cloud session."
        "decoded at" in lowerReason ->
            "The decoder produced an unexpected output size for the requested stream mode, so NanaPlay tried the $actualCodec transport profile. Recorded detail: $recordedReason"
        status.resolutionSource == StreamResolutionChangeSource.ServerNegotiatedFallback ->
            "The cloud server selected ${status.displayedResolution} instead of the requested ${status.requestedResolution}. This was a server/session negotiation decision, not a change to your saved setting."
        status.resolutionSource == StreamResolutionChangeSource.ProviderOrGameModeChange ->
            "The decoded stream changed to ${status.displayedResolution} after startup without matching the server's initial mode. This points to a game or cloud-provider output-mode change."
        recordedReason != null ->
            "NanaPlay recorded this recovery reason: $recordedReason"
        status.safeVideoRecoveryActive ->
            "The original video transport stopped progressing, so NanaPlay adjusted the local profile to keep video playing without ending the cloud session."
        else ->
            "The live stream profile no longer matched the requested profile."
    }
    return ActiveStreamModeCauseAssessment(summary)
}

internal data class ActiveStreamModeDeveloperReport(
    val title: String,
    val description: String,
)

internal fun activeStreamModeDeveloperReport(
    status: ActiveStreamModeStatus,
    recoveryReason: String?,
): ActiveStreamModeDeveloperReport {
    val changes = activeStreamModeDisplayChanges(status)
    val primary = changes.first()
    val cause = activeStreamModeCauseAssessment(status, recoveryReason)
    return ActiveStreamModeDeveloperReport(
        title = "Automatic stream change: ${primary.label} ${primary.requestedValue} to ${primary.actualValue}",
        description = buildString {
            appendLine("NanaPlay detected an automatic stream profile change while the session was active.")
            appendLine()
            appendLine("Cause assessment:")
            appendLine(cause.summary)
            appendLine()
            appendLine("Requested to actual changes:")
            changes.forEach { change ->
                appendLine("- ${change.label}: ${change.requestedValue} -> ${change.actualValue}")
            }
            recoveryReason?.trim()?.takeIf(String::isNotEmpty)?.let { reason ->
                appendLine()
                appendLine("Recorded recovery event:")
                appendLine(reason)
            }
            appendLine()
            append("Sent from the in-stream profile-change notice. The user's saved stream settings were not changed.")
        },
    )
}

@Composable
private fun StreamStatsMetricItems(
    streamStats: StreamRuntimeStats,
    streamSettings: StreamSettings,
    metrics: StreamStatsMetrics,
    deviceStatus: CompactStreamDeviceStatus,
    serverLocation: String?,
    sessionLimit: SmartSessionLimit?,
    sessionStartedAtMs: Long,
    sessionNowMs: Long,
    /** Applied to every item; the expanded layout passes a weight so its two columns line up. */
    itemModifier: Modifier = Modifier,
) {
    // The target is what the user asked for; streamStats.fps is what is actually arriving.
    val targetFps = streamSettings.fps
    if (metrics.fps) {
        val fps = streamStats.fps
        val gameFps = streamStats.gameFps
        StreamStatsText(
            value = "FPS ${fps ?: NO_STAT_VALUE}",
            modifier = itemModifier,
            quality = fps?.let { StreamQuality.frameRate(it.toDouble(), targetFps) },
            contentDescription = fps?.let { stringResource(R.string.stream_stats_cd_fps, it) },
        )
        StreamStatsText(
            value = "Game ${gameFps ?: NO_STAT_VALUE}",
            modifier = itemModifier,
            quality = gameFps?.let { StreamQuality.frameRate(it.toDouble(), targetFps) },
            contentDescription = gameFps?.let { "Game FPS: $it" },
        )
    }
    if (metrics.ping) {
        val ping = streamStats.pingMs
        StreamStatsText(
            value = stringResource(R.string.stream_stats_ping, ping?.let { "${it}ms" } ?: NO_STAT_VALUE),
            modifier = itemModifier,
            quality = ping?.let(StreamQuality::latency),
            contentDescription = ping?.let { stringResource(R.string.stream_stats_cd_ping, it) },
        )
    }
    if (metrics.latency) {
        streamStats.decodeMs?.let { decode ->
            StreamStatsText(
                value = stringResource(R.string.stream_stats_decode, "%.1f".format(Locale.US, decode)),
                modifier = itemModifier,
                quality = StreamQuality.decode(decode, targetFps),
                contentDescription = stringResource(R.string.stream_stats_cd_decode, "%.1f".format(Locale.US, decode)),
            )
        }
        streamStats.jitterMs?.let { jitter ->
            StreamStatsText(
                value = stringResource(R.string.stream_stats_jitter, "%.1f".format(Locale.US, jitter)),
                modifier = itemModifier,
                quality = StreamQuality.jitter(jitter),
                contentDescription = stringResource(R.string.stream_stats_cd_jitter, "%.1f".format(Locale.US, jitter)),
            )
        }
    }
    if (metrics.packetLoss) {
        streamStats.packetLossPct?.let { loss ->
            // %.2f, matching the session report — %.1f hid the 0.5% boundary the ladder cares about.
            val formatted = "%.2f".format(Locale.US, loss)
            StreamStatsText(
                value = stringResource(R.string.stream_stats_loss, formatted),
                modifier = itemModifier,
                quality = StreamQuality.packetLoss(loss),
                contentDescription = stringResource(R.string.stream_stats_cd_loss, formatted),
            )
        }
    }
    if (metrics.bitrate) {
        StreamStatsText(formatRuntimeBitrate(streamStats.bitrateKbps), modifier = itemModifier)
    }
    if (metrics.battery) {
        StreamBatteryIndicator(deviceStatus, itemModifier)
    }
    if (metrics.connection) {
        StreamNetworkIndicator(deviceStatus, itemModifier)
    }
    if (metrics.resolution) {
        StreamStatsText(
            streamStats.resolution?.let(::formatRuntimeResolution)
                ?: formatRuntimeResolution(normalizeStreamResolutionForAspect(streamSettings.resolution, streamSettings.aspectRatio)),
            modifier = itemModifier,
        )
    }
    if (metrics.codec) {
        StreamStatsText(streamStats.codec?.takeIf { it.isNotBlank() } ?: streamSettings.codec.name, modifier = itemModifier)
    }
    if (metrics.location && !serverLocation.isNullOrBlank()) {
        val displayName = serverLocation.removePrefix("NPA-").removePrefix("NP-").uppercase()
        StreamStatsText(displayName, modifier = itemModifier)
    }
    if (metrics.sessionTime && sessionLimit != null) {
        val remainingSeconds = sessionRemainingSeconds(sessionLimit, sessionStartedAtMs, sessionNowMs)
        StreamStatsText(
            value = stringResource(R.string.stream_stats_session_time, formatSessionTimerDuration(remainingSeconds)),
            modifier = itemModifier,
            quality = if (remainingSeconds <= 10 * 60) StreamQualityLevel.Poor else null,
            contentDescription = stringResource(R.string.stream_stats_cd_session_time, formatSessionTimerDuration(remainingSeconds)),
        )
    }
}

/** Shown in place of a metric that has not been measured yet. */
private const val NO_STAT_VALUE = "--"

@Composable
private fun StreamStatsText(
    value: String,
    modifier: Modifier = Modifier,
    quality: StreamQualityLevel? = null,
    contentDescription: String? = null,
) {
    // Colour alone used to carry the warning, which says nothing to a colour-blind user or to
    // TalkBack. The quality level is spelled out in the description instead.
    val qualityLabel = quality?.let { stringResource(it.labelRes()) }
    val describedAs = contentDescription?.let { base ->
        if (qualityLabel != null) "$base, $qualityLabel" else base
    }
    Text(
        value,
        modifier = if (describedAs != null) {
            modifier.semantics { this.contentDescription = describedAs }
        } else {
            modifier
        },
        color = quality?.tint() ?: TextPrimary,
        // Tabular figures: without these every value is a different width each tick, so the whole
        // row reflows roughly once a second.
        style = MaterialTheme.typography.labelSmall.numeric(),
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
    )
}

@StringRes
private fun StreamQualityLevel.labelRes(): Int = when (this) {
    StreamQualityLevel.Good -> R.string.stream_quality_good
    StreamQualityLevel.Fair -> R.string.stream_quality_fair
    StreamQualityLevel.Poor -> R.string.stream_quality_poor
}

private data class CompactStreamDeviceStatus(
    val batteryPercent: Int? = null,
    val batteryCharging: Boolean = false,
    val networkKind: AndroidNetworkKind = AndroidNetworkKind.Unknown,
    val networkBars: Int? = null,
    val cellularGeneration: String? = null,
)

@Composable
private fun rememberCompactStreamDeviceStatus(): CompactStreamDeviceStatus {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    var status by remember(appContext) { mutableStateOf(readCompactStreamDeviceStatus(appContext)) }
    LaunchedEffect(appContext) {
        while (true) {
            status = readCompactStreamDeviceStatus(appContext)
            delay(COMPACT_STREAM_DEVICE_STATUS_REFRESH_MS)
        }
    }
    return status
}

private fun readCompactStreamDeviceStatus(context: Context): CompactStreamDeviceStatus {
    val diagnostics = AndroidRuntimeDiagnostics.snapshot(context)
    return CompactStreamDeviceStatus(
        batteryPercent = diagnostics.batteryPercent,
        batteryCharging = diagnostics.batteryCharging,
        networkKind = diagnostics.networkKind,
        networkBars = diagnostics.networkSignalBars,
        cellularGeneration = diagnostics.cellularGeneration,
    )
}

@Composable
private fun StreamBatteryIndicator(status: CompactStreamDeviceStatus, modifier: Modifier = Modifier) {
    val description = status.batteryPercent?.let { percent ->
        "Battery $percent percent${if (status.batteryCharging) ", charging" else ""}"
    } ?: "Battery unknown"
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.BatteryFull,
            contentDescription = null,
            tint = TextPrimary,
            modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = 90f },
        )
        Text(
            status.batteryPercent?.let { "$it%" } ?: "--%",
            color = TextPrimary,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}

@Composable
private fun StreamNetworkIndicator(status: CompactStreamDeviceStatus, modifier: Modifier = Modifier) {
    val bars = status.networkBars?.coerceIn(0, 4)
    val label = when (status.networkKind) {
        AndroidNetworkKind.Cellular -> status.cellularGeneration ?: status.networkKind.label
        AndroidNetworkKind.Ethernet,
        AndroidNetworkKind.Other,
        AndroidNetworkKind.None,
        AndroidNetworkKind.Unknown,
        -> status.networkKind.label
        AndroidNetworkKind.Wifi -> null
    }
    val description = "${label ?: status.networkKind.label} signal ${bars?.toString() ?: "unknown"} bars"
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (label != null) {
            Text(
                label,
                color = TextPrimary,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
        if (status.networkKind == AndroidNetworkKind.Wifi) {
            Icon(
                imageVector = when (bars) {
                    4 -> Icons.Rounded.Wifi
                    3 -> Icons.Rounded.Wifi
                    2 -> Icons.Rounded.Wifi2Bar
                    1 -> Icons.Rounded.Wifi1Bar
                    0 -> Icons.Rounded.SignalWifi0Bar
                    else -> Icons.Rounded.WifiOff
                },
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(20.dp),
            )
        } else if (status.networkKind == AndroidNetworkKind.Cellular || status.networkKind == AndroidNetworkKind.Other || status.networkKind == AndroidNetworkKind.Unknown) {
            Icon(
                imageVector = when (bars) {
                    4 -> Icons.Rounded.SignalCellular4Bar
                    3 -> Icons.Rounded.SignalCellularAlt
                    2 -> Icons.Rounded.SignalCellularAlt2Bar
                    1 -> Icons.Rounded.SignalCellularAlt1Bar
                    else -> Icons.Rounded.SignalCellular0Bar
                },
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private fun formatRuntimeResolution(resolution: String): String {
    val parts = resolution.lowercase(Locale.US).split("x", limit = 2)
    return if (parts.size == 2 && parts.all { it.trim().isNotBlank() }) {
        "${parts[0].trim()}x${parts[1].trim()}"
    } else {
        resolution
    }
}

private fun formatRuntimeBitrate(bitrateKbps: Int?): String {
    val kbps = bitrateKbps ?: return "--"
    return if (kbps >= 1000) {
        "${(kbps / 1000.0).let { kotlin.math.round(it * 10.0) / 10.0 }} Mbps"
    } else {
        "$kbps Kbps"
    }
}

private fun shouldHideStreamStatusText(status: String): Boolean =
    status.trim().replace('_', ' ').let {
        it.equals("Streaming", ignoreCase = true) ||
            it.equals("ICE CONNECTED", ignoreCase = true) ||
            it.equals("ICE COMPLETED", ignoreCase = true)
    }

internal data class InitialStreamConnectionStatus(
    val phase: String,
    val title: String,
    val detail: String,
)

internal fun initialStreamConnectionStatus(nativeState: String): InitialStreamConnectionStatus {
    val normalized = nativeState.trim().replace('_', ' ')
    return when {
        normalized.equals("Preparing", ignoreCase = true) -> InitialStreamConnectionStatus(
            phase = "Preparing",
            title = "Preparing your stream",
            detail = "Getting the secure video connection ready.",
        )
        normalized.startsWith("Connecting signaling", ignoreCase = true) -> InitialStreamConnectionStatus(
            phase = "Connecting",
            title = "Connecting to your game",
            detail = "Opening a secure connection to the streaming server.",
        )
        normalized.startsWith("Waiting for offer", ignoreCase = true) -> InitialStreamConnectionStatus(
            phase = "Waiting for video",
            title = "Starting the video stream",
            detail = "The server is preparing the first video frame.",
        )
        normalized.equals("ICE CHECKING", ignoreCase = true) ||
            normalized.equals("ICE NEW", ignoreCase = true) -> InitialStreamConnectionStatus(
            phase = "Securing connection",
            title = "Almost ready",
            detail = "Checking the best route for the live video stream.",
        )
        normalized.equals("ICE DISCONNECTED", ignoreCase = true) ||
            normalized.equals("ICE FAILED", ignoreCase = true) -> InitialStreamConnectionStatus(
            phase = "Retrying",
            title = "Connection interrupted",
            detail = "NanaPlay is retrying the initial stream connection.",
        )
        normalized.startsWith("Recovering video", ignoreCase = true) -> InitialStreamConnectionStatus(
            phase = "Recovering video",
            title = "Waiting for a clear frame",
            detail = "Requesting a fresh video frame before showing the stream.",
        )
        normalized.contains("safe H264 profile", ignoreCase = true) -> InitialStreamConnectionStatus(
            phase = "Optimizing video",
            title = "Trying a compatible video mode",
            detail = "Restarting the initial video connection with safer settings.",
        )
        normalized.startsWith("Reconnecting", ignoreCase = true) -> InitialStreamConnectionStatus(
            phase = "Retrying connection",
            title = "Connecting again",
            detail = "The initial connection did not finish, so NanaPlay is retrying it.",
        )
        normalized.startsWith("Recovering cloud session", ignoreCase = true) -> InitialStreamConnectionStatus(
            phase = "Checking session",
            title = "Restoring your game session",
            detail = "Checking the existing cloud session before continuing.",
        )
        normalized.equals("Streaming", ignoreCase = true) -> InitialStreamConnectionStatus(
            phase = "Starting video",
            title = "Connection established",
            detail = "Waiting for the first video frame to appear.",
        )
        else -> InitialStreamConnectionStatus(
            phase = "Starting stream",
            title = "Preparing your game",
            detail = "NanaPlay is waiting for the live video to begin.",
        )
    }
}

@Composable
private fun InitialStreamConnectionOverlay(
    gameTitle: String?,
    status: InitialStreamConnectionStatus,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.18f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        val cardWidthFraction = if (maxWidth > maxHeight) 0.54f else 0.9f
        Surface(
            modifier = Modifier
                .fillMaxWidth(cardWidthFraction)
                .widthIn(max = 560.dp),
            shape = RoundedCornerShape(22.dp),
            color = Panel.copy(alpha = 0.96f),
            contentColor = TextPrimary,
            tonalElevation = 10.dp,
        ) {
            Row(
                Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(38.dp)
                        .semantics { contentDescription = status.phase },
                    strokeWidth = 3.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        gameTitle?.takeIf { it.isNotBlank() } ?: "NanaPlay stream",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        status.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        status.detail,
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        status.phase,
                        color = TextMuted.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamExitConfirmation(
    gameTitle: String,
    onKeepPlaying: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val keepPlayingFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80)
        runCatching { keepPlayingFocusRequester.requestFocus() }
    }
    val scrimInteraction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxSize()
            // The scrim covers everything, so it reports the full screen — otherwise a mis-tap on
            // "Exit Stream" also lands in the game underneath.
            .streamTouchPassthrough(PASSTHROUGH_ID_EXIT, inflate = 0.dp)
            .background(OpenNowPalette.StreamScrim)
            // indication = null: a full-screen ripple is wrong, and without its own interaction
            // source the scrim competes with the two buttons for D-pad focus.
            .clickable(
                interactionSource = scrimInteraction,
                indication = null,
                onClick = onKeepPlaying,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = modifier
                .padding(OpenNowSpacing.xl)
                .fillMaxWidth()
                // Unbounded fillMaxWidth made this enormous on a tablet or TV.
                .widthIn(max = 440.dp),
            // Same radius as the controls panel, so the two overlays read as one family.
            shape = RoundedCornerShape(OpenNowRadius.lg + 2.dp),
            color = OpenNowPalette.PanelOverVideo,
            contentColor = TextPrimary,
            border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
            tonalElevation = 8.dp,
        ) {
            Column(
                Modifier.padding(OpenNowSpacing.lg + 2.dp),
                verticalArrangement = Arrangement.spacedBy(OpenNowSpacing.md),
            ) {
                Text(
                    stringResource(R.string.stream_exit_eyebrow),
                    color = TextMuted,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(stringResource(R.string.stream_exit_title), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.stream_exit_body, gameTitle), color = TextMuted)
                Text(
                    stringResource(R.string.stream_exit_caveat),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(OpenNowSpacing.md),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = onKeepPlaying,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(keepPlayingFocusRequester),
                    ) { Text(stringResource(R.string.stream_exit_keep_playing), maxLines = 1) }
                    Button(onClick = onExit, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.stream_exit_confirm), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueLoadingScreen(state: OpenNowUiState, viewModel: OpenNowViewModel) {
    val context = LocalContext.current
    val session = state.streamSession
    val game = state.streamGame
    val ads = sessionAdItems(session?.adState)
    val ad = ads.firstOrNull { it.adId == state.queueAdActiveId } ?: ads.firstOrNull()
    val mediaUrl = ad?.adMediaFiles?.firstOrNull { !it.mediaFileUrl.isNullOrBlank() }?.mediaFileUrl
        ?: ad?.adUrl
        ?: ad?.mediaUrl
    val queuePosition = activeQueuePosition(state)
    val visibleQueuePosition = rememberStableQueuePosition(session?.sessionId, queuePosition)
    val queueCopy = queueLaunchStatusText(state, visibleQueuePosition)
    val hasPlayableAd = ad != null && mediaUrl != null
    val bannerUrl = remember(game) { gameTvBannerImageUrl(context, game) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        if (!bannerUrl.isNullOrBlank()) {
            UrlImage(
                bannerUrl,
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.32f },
                contentScale = ContentScale.Crop,
                thumbnailSize = 1080,
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.65f),
                                Color.Black.copy(alpha = 0.45f),
                                Color.Black.copy(alpha = 0.88f),
                            ),
                        ),
                    ),
            )
        } else {
            QueueAmbientBackdrop(
                accent = state.settings.uiAccent.color,
                queuePosition = visibleQueuePosition,
            )
        }
        val useLandscapeAdLayout = hasPlayableAd && maxWidth > maxHeight

        Box(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .displayCutoutPadding()
                .padding(18.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (state.videoOfferTimeout) {
                ServerNotRespondingDialog(
                    game = game,
                    onTryAnotherServer = viewModel::retryWithAnotherServer,
                    onRequeue = viewModel::retryQueue,
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth(),
                )
            } else if (state.queueAbandoned) {
                QueueAbandonedPanel(
                    game = game,
                    onRequeue = viewModel::retryQueue,
                    onCancel = viewModel::stopStream,
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth(),
                )
            } else if (ad != null && mediaUrl != null) {
                QueueAdPanel(
                    ad = ad,
                    mediaUrl = mediaUrl,
                    viewModel = viewModel,
                    game = game,
                    queueCopy = queueCopy,
                    queuePosition = visibleQueuePosition,
                    error = state.error,
                    playbackKey = session?.sessionId.orEmpty(),
                    compact = useLandscapeAdLayout,
                    onMinimize = viewModel::minimizeStreamLaunch,
                    onCancel = viewModel::stopStream,
                    modifier = Modifier
                        .fillMaxWidth(if (useLandscapeAdLayout) 0.72f else 1f)
                        .widthIn(max = if (useLandscapeAdLayout) 900.dp else 620.dp),
                )
            } else {
                QueueStatusPanel(
                    game = game,
                    queueCopy = queueCopy,
                    queuePosition = visibleQueuePosition,
                    queueWaitStatus = state.queueWaitStatus,
                    error = state.error,
                    compact = false,
                    onMinimize = viewModel::minimizeStreamLaunch,
                    onCancel = viewModel::stopStream,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            // Warnings never block the queue: high ping suggests a closer server,
            // stuck warning offers a fresh re-queue.
            if (shouldWarnHighPing(state.streamServerPingMs) || state.queueStuckWarning) {
                Column(
                    Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 620.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.streamServerPingMs
                        ?.takeIf(::shouldWarnHighPing)
                        ?.let { QueueHighPingWarningCard(pingMs = it) }
                    if (state.queueStuckWarning) {
                        QueueStuckWarningCard(onRetry = viewModel::retryQueue)
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueAmbientBackdrop(
    accent: Color,
    queuePosition: Int?,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "queue-ambient")
    val driftA by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "queue-ambient-drift-a",
    )
    val driftB by transition.animateFloat(
        initialValue = 1f,
        targetValue = -1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "queue-ambient-drift-b",
    )
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
        ),
        label = "queue-ambient-phase",
    )
    val shimmer by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
        ),
        label = "queue-ambient-shimmer",
    )
    val orbADim by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "queue-ambient-orb-a-dim",
    )
    val orbBDim by transition.animateFloat(
        initialValue = 0.26f,
        targetValue = 0.56f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "queue-ambient-orb-b-dim",
    )

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xff010203),
                        Color(0xff05080a),
                        Color(0xff020304),
                    ),
                ),
            ),
    ) {
        val baseSize = minOf(maxWidth, maxHeight)
        QueueAmbientOrb(
            color = accent,
            size = baseSize * 0.92f,
            alpha = orbADim,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(
                    x = maxWidth * (-0.22f + 0.10f * driftA),
                    y = maxHeight * (0.02f + 0.08f * driftB),
                ),
        )
        QueueAmbientOrb(
            color = Color(0xff2bdcff),
            size = baseSize * 0.7f,
            alpha = orbBDim,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(
                    x = maxWidth * (0.15f + 0.08f * driftB),
                    y = maxHeight * (0.10f + 0.07f * driftA),
                ),
        )
        QueueSignalField(
            accent = accent,
            queuePosition = queuePosition,
            phase = phase,
            shimmer = shimmer,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = 0.34f)),
        )
    }
}

@Composable
private fun QueueAmbientOrb(
    color: Color,
    size: Dp,
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(size)
            .blurCompat(64.dp)
            .graphicsLayer(alpha = alpha.coerceIn(0f, 1f))
            .background(
                Brush.radialGradient(
                    listOf(
                        color.copy(alpha = 0.58f),
                        color.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                ),
                CircleShape,
            ),
    )
}

@Composable
private fun QueueSignalField(
    accent: Color,
    queuePosition: Int?,
    phase: Float,
    shimmer: Float,
    modifier: Modifier = Modifier,
) {
    val heat = queueUrgency(queuePosition)
    Canvas(modifier) {
        val lineCount = 9
        val spacing = size.height / lineCount
        val offset = shimmer * spacing
        for (index in -1..lineCount) {
            val y = index * spacing + offset
            drawLine(
                color = accent.copy(alpha = 0.035f + heat * 0.035f),
                start = Offset(-size.width * 0.12f, y),
                end = Offset(size.width * 1.08f, y - size.height * 0.10f),
                strokeWidth = 1.dp.toPx(),
            )
        }
        repeat(12) { index ->
            val lane = index + 1
            val x = ((lane * 0.173f + phase * (0.08f + lane * 0.006f)) % 1f) * size.width
            val y = ((lane * 0.291f + shimmer * (0.12f + lane * 0.004f)) % 1f) * size.height
            drawCircle(
                color = accent.copy(alpha = 0.05f + heat * 0.04f),
                radius = (1.5f + (index % 4)) * density,
                center = Offset(x, y),
            )
        }
    }
}

@Composable
private fun AnimatedQueueStatusText(
    queueCopy: String,
    queuePosition: Int?,
    compact: Boolean,
    modifier: Modifier = Modifier,
    // Big hero number for the redesigned queue screen.
    bigNumber: Boolean = false,
) {
    if (queuePosition == null) {
        Text(
            queueCopy,
            modifier = modifier,
            color = queueIdleStatusColor(queueCopy),
            style = (if (compact) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleMedium)
                .copy(fontWeight = FontWeight.Normal),
            textAlign = TextAlign.Center,
        )
        return
    }

    var previousQueuePosition by remember { mutableStateOf<Int?>(null) }
    val numberProgress = remember { Animatable(1f) }
    var numberTrigger by remember { mutableStateOf(0) }
    var numberFrom by remember { mutableStateOf(queuePosition.toString()) }
    var numberTo by remember { mutableStateOf(queuePosition.toString()) }
    val heat = queueUrgency(queuePosition)
    val hotQueue = queuePosition < 10
    val transition = rememberInfiniteTransition(label = "queue-status-glow")
    val glow by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (hotQueue) 520 else 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "queue-status-glow-alpha",
    )
    val moleculePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (190 - heat * 95).roundToInt().coerceIn(92, 190),
                easing = LinearEasing,
            ),
        ),
        label = "queue-status-molecule-phase",
    )
    val statusColor by animateColorAsState(
        targetValue = queueUrgencyColor(queuePosition),
        animationSpec = tween(durationMillis = 240),
        label = "queue-status-color",
    )

    LaunchedEffect(queuePosition) {
        val current = queuePosition
        val previous = previousQueuePosition
        if (previous != null && current < previous) {
            numberFrom = previous.toString()
            numberTo = current.toString()
            numberTrigger += 1
        } else {
            numberFrom = current.toString()
            numberTo = current.toString()
        }
        previousQueuePosition = current
    }

    LaunchedEffect(numberTrigger) {
        if (numberTrigger == 0) return@LaunchedEffect
        numberProgress.snapTo(0f)
        numberProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = if (hotQueue) 320 else 420),
        )
    }

    val moleculeCagePx = with(LocalDensity.current) {
        (if (hotQueue) (0.45f + heat * 1.45f).dp else 0.dp).toPx()
    }
    val shakeX = if (hotQueue) {
        (sin(moleculePhase * 31.415928f) * 0.64f + sin(moleculePhase * 106.81416f) * 0.36f) * moleculeCagePx
    } else {
        0f
    }
    val shakeY = if (hotQueue) {
        (sin(moleculePhase * 43.982296f) * 0.55f + sin(moleculePhase * 81.68141f) * 0.45f) * moleculeCagePx * 0.55f
    } else {
        0f
    }
    val parts = queueStatusParts(queueCopy, queuePosition)
    // NanaPlay 1.0.25: the hero number was displayLarge (57sp) — too dominant.
    // displayMedium (45sp) Black stays readable and bold without eating the screen.
    val textStyle = (if (bigNumber) MaterialTheme.typography.displayMedium
        else if (compact) MaterialTheme.typography.bodyLarge
        else MaterialTheme.typography.titleMedium)
        .copy(fontWeight = if (bigNumber) FontWeight.Black else FontWeight.Normal)
    val numberPhase = numberProgress.value
    val numberAnimating = numberPhase < 1f
    val numberTravelPx = with(LocalDensity.current) {
        (if (bigNumber) 32.dp else if (compact) 18.dp else 22.dp).toPx()
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // In hero mode the number is huge but the surrounding label stays small.
        val labelStyle = if (bigNumber) {
            MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal)
        } else {
            textStyle
        }
        Text(
            parts.prefix,
            color = TextMuted,
            style = labelStyle,
            textAlign = TextAlign.Center,
        )
        AnimatedQueueNumber(
            currentNumber = parts.number,
            previousNumber = numberFrom,
            targetNumber = numberTo,
            animating = numberAnimating,
            phase = numberPhase,
            travelPx = numberTravelPx,
            color = statusColor,
            style = textStyle.copy(
                shadow = Shadow(
                    color = statusColor.copy(alpha = heat * (0.38f + 0.42f * glow)),
                    offset = Offset(0f, 0f),
                    blurRadius = 18f + heat * 18f,
                ),
            ),
            shakeX = shakeX,
            shakeY = shakeY,
        )
        Text(
            parts.suffix,
            color = TextMuted,
            style = labelStyle,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AnimatedQueueNumber(
    currentNumber: String,
    previousNumber: String,
    targetNumber: String,
    animating: Boolean,
    phase: Float,
    travelPx: Float,
    color: Color,
    style: TextStyle,
    shakeX: Float,
    shakeY: Float,
) {
    val fromNumber = if (animating) previousNumber else currentNumber
    val toNumber = if (animating) targetNumber else currentNumber
    val slotCount = toNumber.length

    Row(
        modifier = Modifier
            .clipToBounds()
            .graphicsLayer(
                translationX = shakeX,
                translationY = shakeY,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(slotCount) { slotIndex ->
            val fromDigit = fromNumber.rightAlignedCharAt(slotIndex, slotCount)
            val toDigit = toNumber.rightAlignedCharAt(slotIndex, slotCount)
            QueueNumberDigitSlot(
                fromDigit = fromDigit,
                toDigit = toDigit,
                digitChanged = animating && fromDigit != toDigit,
                phase = phase,
                travelPx = travelPx,
                color = color,
                style = style,
            )
        }
    }
}

@Composable
private fun QueueNumberDigitSlot(
    fromDigit: Char?,
    toDigit: Char?,
    digitChanged: Boolean,
    phase: Float,
    travelPx: Float,
    color: Color,
    style: TextStyle,
) {
    val from = fromDigit?.toString().orEmpty()
    val to = toDigit?.toString().orEmpty()
    Box(
        modifier = Modifier.clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        if (from.isNotEmpty()) {
            Text(
                from,
                modifier = Modifier.graphicsLayer(alpha = 0f),
                color = color,
                style = style,
                textAlign = TextAlign.Center,
            )
        }
        if (to.isNotEmpty() && to != from) {
            Text(
                to,
                modifier = Modifier.graphicsLayer(alpha = 0f),
                color = color,
                style = style,
                textAlign = TextAlign.Center,
            )
        }
        if (digitChanged) {
            if (from.isNotEmpty()) {
                Text(
                    from,
                    modifier = Modifier.graphicsLayer(
                        translationY = -travelPx * phase,
                        scaleX = 1f - phase * 0.03f,
                        scaleY = 1f - phase * 0.03f,
                        alpha = 1f - phase,
                    ),
                    color = color,
                    style = style,
                    textAlign = TextAlign.Center,
                )
            }
            if (to.isNotEmpty()) {
                Text(
                    to,
                    modifier = Modifier.graphicsLayer(
                        translationY = travelPx * (1f - phase),
                        scaleX = 0.97f + phase * 0.03f,
                        scaleY = 0.97f + phase * 0.03f,
                        alpha = phase,
                    ),
                    color = color,
                    style = style,
                    textAlign = TextAlign.Center,
                )
            }
        } else if (to.isNotEmpty()) {
            Text(
                to,
                color = color,
                style = style,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun String.rightAlignedCharAt(slotIndex: Int, slotCount: Int): Char? =
    getOrNull(length - slotCount + slotIndex)

private data class QueueStatusParts(
    val prefix: String,
    val number: String,
    val suffix: String,
)

private fun queueStatusParts(queueCopy: String, queuePosition: Int): QueueStatusParts {
    val number = queuePosition.toString()
    val index = queueCopy.indexOf(number)
    if (index < 0) {
        return QueueStatusParts(prefix = "$queueCopy ", number = number, suffix = "")
    }
    return QueueStatusParts(
        prefix = queueCopy.substring(0, index),
        number = number,
        suffix = queueCopy.substring(index + number.length),
    )
}

private fun queueUrgency(queuePosition: Int?): Float {
    val position = queuePosition ?: return 0f
    if (position >= 10) return 0f
    return ((10 - position).toFloat() / 9f).coerceIn(0f, 1f)
}

private fun activeQueuePosition(state: OpenNowUiState): Int? =
    queueDisplayPosition(state)

@Composable
private fun rememberStableQueuePosition(sessionId: String?, queuePosition: Int?): Int? {
    var stableQueuePosition by remember(sessionId) { mutableStateOf(queuePosition) }
    LaunchedEffect(sessionId, queuePosition) {
        val nextPosition = lowerOnlyQueuePosition(stableQueuePosition, queuePosition)
        if (nextPosition == stableQueuePosition) return@LaunchedEffect
        if (nextPosition == null || stableQueuePosition == null) {
            stableQueuePosition = nextPosition
            return@LaunchedEffect
        }
        delay(QUEUE_POSITION_VISUAL_SETTLE_MS)
        stableQueuePosition = lowerOnlyQueuePosition(stableQueuePosition, nextPosition)
    }
    return stableQueuePosition
}

private fun queueLaunchStatusText(state: OpenNowUiState, queuePosition: Int?): String =
    queuePosition?.let { queuePositionText(state, it) } ?: queueLaunchStatusText(state)

private fun queueIdleStatusColor(queueCopy: String): Color =
    if (queueCopy.equals("Starting session", ignoreCase = true)) Green else TextMuted

private fun queueUrgencyColor(queuePosition: Int?): Color {
    val heat = queueUrgency(queuePosition)
    if (heat <= 0f) return TextMuted
    val green = (0.57f - 0.49f * heat).coerceIn(0.06f, 0.57f)
    val blue = (0.25f - 0.17f * heat).coerceIn(0.08f, 0.25f)
    return Color(red = 1f, green = green, blue = blue, alpha = 1f)
}

@Composable
private fun QueueStuckWarningCard(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(OpenNowRadius.lg),
        color = OpenNowPalette.PanelOverVideo,
        border = BorderStroke(1.dp, Color(0xffffb84d)),
        tonalElevation = 8.dp,
    ) {
        Row(
            Modifier.padding(OpenNowSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(OpenNowSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.queue_stuck_warning),
                color = TextPrimary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
        }
    }
}

@Composable
private fun QueueHighPingWarningCard(
    pingMs: Long,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(OpenNowRadius.lg),
        color = OpenNowPalette.PanelOverVideo,
        border = BorderStroke(1.dp, Color(0xffffb84d)),
        tonalElevation = 8.dp,
    ) {
        Row(
            Modifier.padding(OpenNowSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(OpenNowSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.queue_high_ping_warning, pingMs),
                color = TextPrimary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QueueAbandonedPanel(
    game: GameInfo?,
    onRequeue: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val requeueFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80)
        runCatching { requeueFocusRequester.requestFocus() }
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(OpenNowRadius.lg),
        color = OpenNowPalette.PanelOverVideo,
        border = BorderStroke(1.dp, Color(0xffffb84d)),
        tonalElevation = 10.dp,
    ) {
        Column(
            Modifier.padding(OpenNowSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(OpenNowSpacing.md),
        ) {
            Text(
                stringResource(R.string.queue_abandoned_title),
                color = TextPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            game?.title?.takeIf { it.isNotBlank() }?.let { title ->
                Text(
                    title,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                stringResource(R.string.queue_abandoned_message),
                color = TextMuted,
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.action_cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onRequeue,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(requeueFocusRequester),
                ) {
                    Text(stringResource(R.string.action_requeue), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ServerNotRespondingDialog(
    game: GameInfo?,
    onTryAnotherServer: () -> Unit,
    onRequeue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val requeueFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80)
        runCatching { requeueFocusRequester.requestFocus() }
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(OpenNowRadius.lg),
        color = OpenNowPalette.PanelOverVideo,
        border = BorderStroke(1.dp, Color(0xffffb84d)),
        tonalElevation = 10.dp,
    ) {
        Column(
            Modifier.padding(OpenNowSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(OpenNowSpacing.md),
        ) {
            Text(
                stringResource(R.string.server_not_responding_title),
                color = TextPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            game?.title?.takeIf { it.isNotBlank() }?.let { title ->
                Text(
                    title,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                stringResource(R.string.server_not_responding_message),
                color = TextMuted,
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(onClick = onTryAnotherServer, modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.action_try_another_server),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Button(
                    onClick = onRequeue,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(requeueFocusRequester),
                ) {
                    Text(
                        stringResource(R.string.action_requeue_offer_timeout),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueWaitEstimateText(queueWaitStatus: QueueWaitStatus?) {
    val label = when (queueWaitStatus) {
        is QueueWaitStatus.Estimate -> {
            if (queueWaitStatus.lowMinutes >= 61) {
                stringResource(R.string.queue_wait_over_hour)
            } else if (queueWaitStatus.lowMinutes == queueWaitStatus.highMinutes) {
                stringResource(R.string.queue_wait_single_min, queueWaitStatus.lowMinutes)
            } else {
                stringResource(R.string.queue_wait_range_min, queueWaitStatus.lowMinutes, queueWaitStatus.highMinutes)
            }
        }
        QueueWaitStatus.Holding -> stringResource(R.string.queue_wait_holding)
        null -> null
    } ?: return
    Text(
        text = label,
        color = TextMuted,
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun QueueStatusPanel(
    game: GameInfo?,
    queueCopy: String,
    queuePosition: Int?,
    queueWaitStatus: QueueWaitStatus? = null,
    error: String?,
    compact: Boolean,
    onMinimize: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    if (compact) {
        Column(
            modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            UrlImage(
                gameTvBannerImageUrl(context, game),
                Modifier
                    .width(154.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp)),
                thumbnailSize = 360,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                game?.title ?: "Starting stream",
                color = TextPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            AnimatedQueueStatusText(
                queueCopy = queueCopy,
                queuePosition = queuePosition,
                compact = true,
            )
            QueueWaitEstimateText(queueWaitStatus = queueWaitStatus)
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(Modifier.fillMaxWidth(0.9f))
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 380.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onMinimize,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    Text(
                        stringResource(R.string.osd_minimize),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    Text(
                        stringResource(R.string.action_cancel),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            if (queuePosition != null) {
                Spacer(Modifier.height(14.dp))
                LandscapeQueuePositionDock(queuePosition = queuePosition)
            }
            error?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = Color(0xffff9f9f), textAlign = TextAlign.Center)
            }
        }
        return
    }
    // PS5-style full-bleed queue screen: dimmed game art backdrop rendered at root
    // level, giant live queue number, lively progress bar.
    val urgencyColor = queueUrgencyColor(queuePosition)
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                game?.title ?: "Starting stream",
                color = TextPrimary,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            AnimatedQueueStatusText(
                queueCopy = queueCopy,
                queuePosition = queuePosition,
                compact = false,
                bigNumber = true,
            )
            QueueWaitEstimateText(queueWaitStatus = queueWaitStatus)
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .widthIn(max = 380.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = urgencyColor,
            )
            Spacer(Modifier.height(22.dp))
            Row(
                Modifier
                    .fillMaxWidth(0.88f)
                    .widthIn(max = 380.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onMinimize,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    Text(
                        stringResource(R.string.osd_minimize),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    Text(
                        stringResource(R.string.action_cancel),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            error?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = Color(0xffff9f9f), textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun LandscapeQueuePositionDock(queuePosition: Int, modifier: Modifier = Modifier) {
    val accent = queueUrgencyColor(queuePosition)
    val heat = queueUrgency(queuePosition)
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .fillMaxWidth(0.92f)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accent.copy(alpha = 0.18f + heat * 0.16f),
                        PanelAlt.copy(alpha = 0.94f),
                        Color.Black.copy(alpha = 0.36f),
                    ),
                ),
            )
            .border(1.dp, accent.copy(alpha = 0.32f + heat * 0.36f), shape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(R.string.queue_title),
                    color = TextMuted,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(R.string.queue_live_position),
                    color = TextMuted.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                queuePosition.toString(),
                color = accent,
                // NanaPlay 1.0.25: displaySmall (36sp) was too dominant for the dock.
                // headlineLarge (32sp) ExtraBold keeps it punchy but proportionate.
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    shadow = Shadow(
                        color = accent.copy(alpha = 0.24f + heat * 0.42f),
                        offset = Offset(0f, 0f),
                        blurRadius = 18f + heat * 14f,
                    ),
                ),
                maxLines = 1,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
private fun QueueAdPanel(
    ad: SessionAdInfo,
    mediaUrl: String,
    viewModel: OpenNowViewModel,
    game: GameInfo?,
    queueCopy: String,
    queuePosition: Int?,
    error: String?,
    playbackKey: String,
    compact: Boolean,
    onMinimize: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Panel.copy(alpha = 0.95f),
        tonalElevation = 8.dp,
    ) {
        if (compact) {
            Row(
                Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QueueAdPlayback(
                    ad = ad,
                    mediaUrl = mediaUrl,
                    playbackKey = playbackKey,
                    viewModel = viewModel,
                    modifier = Modifier
                        .weight(1.55f)
                        .aspectRatio(16f / 9f),
                )
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QueueAdHeading(game = game, compact = true)
                    QueueStatusAndActions(
                        queueCopy = queueCopy,
                        queuePosition = queuePosition,
                        compact = true,
                        stackActions = true,
                        onMinimize = onMinimize,
                        onCancel = onCancel,
                    )
                    error?.let {
                        Text(it, color = Color(0xffff9f9f), textAlign = TextAlign.Center)
                    }
                }
            }
        } else {
            Column(
                Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QueueAdHeading(game = game, compact = false)
                QueueAdPlayback(
                    ad = ad,
                    mediaUrl = mediaUrl,
                    playbackKey = playbackKey,
                    viewModel = viewModel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                )
                QueueStatusAndActions(
                    queueCopy = queueCopy,
                    queuePosition = queuePosition,
                    compact = false,
                    stackActions = false,
                    onMinimize = onMinimize,
                    onCancel = onCancel,
                )
                error?.let {
                    Text(it, color = Color(0xffff9f9f), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun QueueAdPlayback(
    ad: SessionAdInfo,
    mediaUrl: String,
    playbackKey: String,
    viewModel: OpenNowViewModel,
    modifier: Modifier = Modifier,
) {
    QueueAdPlayer(
        adId = ad.adId,
        url = mediaUrl,
        playbackKey = playbackKey,
        modifier = modifier,
        onStarted = { viewModel.reportQueueAd(ad.adId, "start") },
        onPaused = { viewModel.reportQueueAd(ad.adId, "pause") },
        onResumed = { viewModel.reportQueueAd(ad.adId, "resume") },
        onFinished = { watchedTimeInMs ->
            viewModel.reportQueueAd(ad.adId, "finish", watchedTimeInMs = watchedTimeInMs)
        },
        onError = { watchedTimeInMs, errorInfo ->
            viewModel.reportQueueAd(
                ad.adId,
                "cancel",
                watchedTimeInMs = watchedTimeInMs,
                cancelReason = "error",
                errorInfo = errorInfo,
            )
        },
    )
}

@Composable
private fun QueueAdHeading(game: GameInfo?, compact: Boolean) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.osd_advertisement),
            color = TextMuted,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Text(
            game?.title ?: "Starting stream",
            color = TextPrimary,
            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QueueStatusAndActions(
    queueCopy: String,
    queuePosition: Int?,
    compact: Boolean,
    stackActions: Boolean,
    onMinimize: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth(if (compact) 1f else 0.7f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
    ) {
        AnimatedQueueStatusText(
            queueCopy = queueCopy,
            queuePosition = queuePosition,
            compact = compact,
        )
        LinearProgressIndicator(Modifier.fillMaxWidth())
        if (stackActions) {
            OutlinedButton(
                onClick = onMinimize,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            ) {
                Text(
                    stringResource(R.string.osd_minimize),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            ) {
                Text(
                    stringResource(R.string.action_cancel),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onMinimize,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    Text(
                        stringResource(R.string.osd_minimize),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    Text(
                        stringResource(R.string.action_cancel),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun MinimizedQueueDock(
    state: OpenNowUiState,
    onRestore: () -> Unit,
    onRequeue: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val abandoned = state.queueAbandoned
    val queuePosition = activeQueuePosition(state)
    val visibleQueuePosition = rememberStableQueuePosition(state.streamSession?.sessionId, queuePosition)
    val queueCopy = queueLaunchStatusText(state, visibleQueuePosition)
    val context = LocalContext.current
    val game = state.streamGame
    val bannerUrl = gameTvBannerImageUrl(context, game)
    val urgencyColor = queueUrgencyColor(visibleQueuePosition)
    val shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth(),
        shape = shape,
        color = Panel.copy(alpha = 0.98f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        // Consistent with the redesigned queue screen: dimmed game-art backdrop
        // full-bleed inside the bar + thin lively progress bar on the top edge.
        // Cheap: small thumbnail decode + static gradient scrim, no blur.
        Box(Modifier.clip(shape)) {
            if (!bannerUrl.isNullOrBlank()) {
                UrlImage(
                    bannerUrl,
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = 0.38f },
                    contentScale = ContentScale.Crop,
                    thumbnailSize = 360,
                )
            }
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.55f),
                                Color.Black.copy(alpha = 0.72f),
                            ),
                        ),
                    ),
            )
            Column {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = urgencyColor,
                    trackColor = Color.White.copy(alpha = 0.12f),
                )
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            game?.title ?: "Starting stream",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (abandoned) {
                            Text(
                                stringResource(R.string.queue_abandoned_title),
                                color = Color(0xffffc95a),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            // Same animated status component as the queue screen:
                            // bigger live number with urgency color + glow.
                            AnimatedQueueStatusText(
                                queueCopy = queueCopy,
                                queuePosition = visibleQueuePosition,
                                compact = true,
                            )
                        }
                    }
                    TextButton(
                        onClick = onRestore,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) { Text(stringResource(R.string.action_view), maxLines = 1) }
                    if (abandoned) {
                        Button(
                            onClick = onRequeue,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) { Text(stringResource(R.string.action_requeue), maxLines = 1) }
                    }
                    OutlinedButton(onClick = onCancel, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            }
        }
    }
}

private const val QUEUE_AD_FORCE_PLAY_TIMEOUT_MS = 10_000L
private const val QUEUE_AD_START_TIMEOUT_MS = 30_000L
private const val QUEUE_AD_STUCK_TIMEOUT_MS = 30_000L
private const val QUEUE_AD_PROGRESS_CHECK_INTERVAL_MS = 1_000L

@Composable
private fun QueueAdPlayer(
    adId: String,
    url: String,
    playbackKey: String,
    modifier: Modifier = Modifier,
    onStarted: () -> Unit,
    onPaused: () -> Unit,
    onResumed: () -> Unit,
    onFinished: (watchedTimeInMs: Long) -> Unit,
    onError: (watchedTimeInMs: Long, errorInfo: String) -> Unit,
) {
    val context = LocalContext.current
    var muted by remember { mutableStateOf(false) }
    val player = remember(adId, url, playbackKey) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            volume = if (muted) 0f else 1f
            prepare()
            playWhenReady = true
        }
    }
    var reportedStart by remember(adId, url, playbackKey) { mutableStateOf(false) }
    var reportedFinish by remember(adId, url, playbackKey) { mutableStateOf(false) }
    var reportedPause by remember(adId, url, playbackKey) { mutableStateOf(false) }
    var playing by remember(adId, url, playbackKey) { mutableStateOf(player.playWhenReady) }
    var controlsVisible by remember(adId, url, playbackKey) { mutableStateOf(false) }
    LaunchedEffect(player) {
        val loadStartedAtMs = SystemClock.elapsedRealtime()
        var forcePlayAttempted = false
        var playbackObserved = false
        var lastPositionMs = player.currentPosition.coerceAtLeast(0L)
        var lastProgressAtMs = loadStartedAtMs
        while (!reportedFinish) {
            delay(QUEUE_AD_PROGRESS_CHECK_INTERVAL_MS)
            val nowMs = SystemClock.elapsedRealtime()
            if (!reportedStart) {
                if (!forcePlayAttempted && nowMs - loadStartedAtMs >= QUEUE_AD_FORCE_PLAY_TIMEOUT_MS) {
                    forcePlayAttempted = true
                    player.play()
                }
                if (nowMs - loadStartedAtMs >= QUEUE_AD_START_TIMEOUT_MS) {
                    reportedFinish = true
                    onError(player.currentPosition.coerceAtLeast(0L), "Ad play timeout")
                    break
                }
                continue
            }

            if (!playbackObserved) {
                playbackObserved = true
                lastPositionMs = player.currentPosition.coerceAtLeast(0L)
                lastProgressAtMs = nowMs
            }
            if (!player.playWhenReady || player.playbackState == Player.STATE_ENDED) {
                lastPositionMs = player.currentPosition.coerceAtLeast(0L)
                lastProgressAtMs = nowMs
                continue
            }

            val positionMs = player.currentPosition.coerceAtLeast(0L)
            if (positionMs > lastPositionMs) {
                lastPositionMs = positionMs
                lastProgressAtMs = nowMs
            } else if (nowMs - lastProgressAtMs >= QUEUE_AD_STUCK_TIMEOUT_MS) {
                reportedFinish = true
                onError(positionMs, "Ad video is stuck")
                break
            }
        }
    }
    LaunchedEffect(controlsVisible, playing) {
        if (controlsVisible && playing) {
            delay(2400L)
            controlsVisible = false
        }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
                if (!isPlaying) controlsVisible = true
                if (isPlaying && !reportedStart && !reportedFinish) {
                    reportedStart = true
                    onStarted()
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!reportedStart || reportedFinish) return
                if (playWhenReady && reportedPause) {
                    reportedPause = false
                    onResumed()
                } else if (!playWhenReady && player.playbackState != Player.STATE_ENDED && !reportedPause) {
                    reportedPause = true
                    onPaused()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && !reportedFinish) {
                    reportedFinish = true
                    onFinished(player.currentPosition.coerceAtLeast(0L))
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                if (!reportedFinish) {
                    reportedFinish = true
                    onError(player.currentPosition.coerceAtLeast(0L), error.message ?: "Player error")
                }
            }
        }
        player.addListener(listener)
        listener.onIsPlayingChanged(player.isPlaying)
        listener.onPlaybackStateChanged(player.playbackState)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { controlsVisible = true },
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize(),
            factory = { ctx -> PlayerView(ctx).apply { this.player = player; useController = false } },
            update = { it.player = player; it.useController = false },
        )
        AnimatedVisibility(
            visible = controlsVisible || !playing,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Row(
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.58f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QueueAdIconButton(
                    label = if (playing) "Pause ad" else "Play ad",
                    icon = if (playing) QueueAdControlIcon.Pause else QueueAdControlIcon.Play,
                    onClick = {
                        controlsVisible = true
                        if (playing) {
                            player.pause()
                            playing = false
                        } else {
                            player.play()
                            playing = true
                        }
                    },
                )
                QueueAdIconButton(
                    label = if (muted) "Unmute ad" else "Mute ad",
                    icon = if (muted) QueueAdControlIcon.Muted else QueueAdControlIcon.Volume,
                    onClick = {
                        controlsVisible = true
                        muted = !muted
                        player.volume = if (muted) 0f else 1f
                    },
                )
            }
        }
    }
}

private enum class QueueAdControlIcon { Play, Pause, Volume, Muted }

@Composable
private fun QueueAdIconButton(label: String, icon: QueueAdControlIcon, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(42.dp)
            .semantics { contentDescription = label },
    ) {
        QueueAdControlIconView(icon = icon, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun QueueAdControlIconView(icon: QueueAdControlIcon, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        when (icon) {
            QueueAdControlIcon.Play -> {
                val path = Path().apply {
                    moveTo(w * 0.35f, h * 0.24f)
                    lineTo(w * 0.35f, h * 0.76f)
                    lineTo(w * 0.76f, h * 0.5f)
                    close()
                }
                drawPath(path, Color.White)
            }
            QueueAdControlIcon.Pause -> {
                drawRoundRect(Color.White, Offset(w * 0.28f, h * 0.24f), Size(w * 0.14f, h * 0.52f), CornerRadius(w * 0.04f, w * 0.04f))
                drawRoundRect(Color.White, Offset(w * 0.58f, h * 0.24f), Size(w * 0.14f, h * 0.52f), CornerRadius(w * 0.04f, w * 0.04f))
            }
            QueueAdControlIcon.Volume, QueueAdControlIcon.Muted -> {
                val body = Path().apply {
                    moveTo(w * 0.18f, h * 0.42f)
                    lineTo(w * 0.34f, h * 0.42f)
                    lineTo(w * 0.52f, h * 0.26f)
                    lineTo(w * 0.52f, h * 0.74f)
                    lineTo(w * 0.34f, h * 0.58f)
                    lineTo(w * 0.18f, h * 0.58f)
                    close()
                }
                drawPath(body, Color.White)
                if (icon == QueueAdControlIcon.Volume) {
                    drawLine(Color.White, Offset(w * 0.62f, h * 0.38f), Offset(w * 0.72f, h * 0.5f), strokeWidth = w * 0.08f)
                    drawLine(Color.White, Offset(w * 0.72f, h * 0.5f), Offset(w * 0.62f, h * 0.62f), strokeWidth = w * 0.08f)
                } else {
                    drawLine(Color.White, Offset(w * 0.64f, h * 0.36f), Offset(w * 0.84f, h * 0.64f), strokeWidth = w * 0.08f)
                    drawLine(Color.White, Offset(w * 0.84f, h * 0.36f), Offset(w * 0.64f, h * 0.64f), strokeWidth = w * 0.08f)
                }
            }
        }
    }
}

@Composable
internal fun StreamTouchLayoutOverlay(
    client: NativeStreamClient,
    touch: AndroidTouchSettings,
    gameKey: String?,
    layoutId: String?,
    viewModel: OpenNowViewModel,
    onButtonTone: () -> Unit,
    layoutEditing: Boolean,
    modifier: Modifier = Modifier,
) {
    // Pending drag offsets belong to the layout that was active when editing began.
    key(gameKey, layoutId) {
        TouchOverlay(
            client = client,
            touch = touch,
            onButtonTone = onButtonTone,
            layoutEditing = layoutEditing,
            onSaveAllOffsets = { allOffsets ->
                viewModel.updateTouchLayout(gameKey, layoutId) { current ->
                    var updated = current
                    allOffsets.forEach { (key, offset) ->
                        updated = updated.withOffset(key, offset.x, offset.y)
                    }
                    updated
                }
            },
            onKeyboardButtonLabelChange = { appearanceKey, label ->
                viewModel.updateTouchLayout(gameKey, layoutId) { current ->
                    val existing = current.buttonAppearances[appearanceKey] ?: TouchButtonAppearance()
                    current.withButtonAppearance(appearanceKey, existing.copy(label = label))
                }
            },
            onKeyboardButtonRemove = { buttonId ->
                viewModel.updateTouchLayout(gameKey, layoutId) { it.withKeyboardButtonRemoved(buttonId) }
            },
            modifier = modifier,
        )
    }
}

@Composable
internal fun TouchLayoutEditorPanel(
    onDone: () -> Unit,
    keyboardMode: Boolean = false,
    canAddKeyboardButton: Boolean = false,
    onAddKeyboardButton: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var showButtonPicker by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val maxDragX = with(density) { (maxWidth / 2 - 96.dp).toPx().coerceAtLeast(0f) }
        val maxDragY = with(density) { (maxHeight / 2 - 48.dp).toPx().coerceAtLeast(0f) }
        Surface(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .pointerInput(maxDragX, maxDragY) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount.x).coerceIn(-maxDragX, maxDragX)
                        offsetY = (offsetY + dragAmount.y).coerceIn(-maxDragY, maxDragY)
                    }
                },
            shape = RoundedCornerShape(999.dp),
            color = OpenNowPalette.PanelOverVideo,
            contentColor = TextPrimary,
            border = BorderStroke(1.dp, OpenNowPalette.PanelHairline),
            tonalElevation = 8.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    stringResource(R.string.touch_layout_edit_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (keyboardMode) {
                    OutlinedButton(
                        onClick = { showButtonPicker = true },
                        enabled = canAddKeyboardButton,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(stringResource(R.string.touch_keyboard_add_key))
                    }
                }
                Button(
                    onClick = onDone,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.action_done),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
    if (showButtonPicker) {
        KeyboardButtonPickerDialog(
            onDismiss = { showButtonPicker = false },
            onSelect = { actionId ->
                showButtonPicker = false
                onAddKeyboardButton(actionId)
            },
        )
    }
}

@Composable
private fun KeyboardButtonPickerDialog(
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.touch_keyboard_add_key)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 320.dp)) {
                items(keyboardButtonOptions, key = { it.actionId }) { option ->
                    TextButton(
                        onClick = { onSelect(option.actionId) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(option.capLabel, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun TouchOverlay(
    client: NativeStreamClient,
    touch: AndroidTouchSettings,
    onButtonTone: () -> Unit,
    layoutEditing: Boolean,
    onSaveAllOffsets: (Map<String, TouchOffset>) -> Unit,
    onKeyboardButtonLabelChange: (String, String) -> Unit = { _, _ -> },
    onKeyboardButtonRemove: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val opacity = touch.opacity
    val layoutScale = touch.scale
    val buttonScale = touch.buttonScale
    val stickScale = touch.stickScale
    val editorLayoutDirection = LocalLayoutDirection.current

    // 1.0.80: local drag state. Previously this was remember(touch.offsets),
    // so ANY settings write during edit mode (dragging the quick-bar FAB,
    // the keyboard bar, or the control panel all call updateSettings, and
    // settingsStore.replace() mints brand-new object instances via
    // normalizedForAndroid()) re-initialized the map and silently discarded
    // unsaved drag edits, snapping buttons back to their original spots.
    val localOffsets = remember {
        androidx.compose.runtime.mutableStateMapOf<String, TouchOffset>()
    }
    val latestSavedOffsets by rememberUpdatedState(touch.offsets)
    if (layoutEditing) {
        // Snapshot once when entering edit mode. Drags mutate only this
        // snapshot, so unrelated settings writes can no longer wipe them.
        LaunchedEffect(Unit) {
            localOffsets.clear()
            localOffsets.putAll(latestSavedOffsets)
        }
    } else {
        // Outside edit mode, mirror the saved offsets so external changes
        // (e.g. the reset-layout button) are reflected live.
        LaunchedEffect(latestSavedOffsets) {
            localOffsets.clear()
            localOffsets.putAll(latestSavedOffsets)
        }
    }

    fun getLocalOffset(key: String): TouchOffset {
        val saved = localOffsets[key]
        if (saved != null) return saved
        val baseKey = key.substringBeforeLast("_")
        return when (baseKey) {
            "lt", "lb", "lstick", "dpad", "l3" -> TouchOffset(touch.leftOffsetXDp, touch.leftOffsetYDp)
            "rt", "rb", "rstick", "face", "r3" -> TouchOffset(touch.rightOffsetXDp, touch.rightOffsetYDp)
            else -> TouchOffset()
        }
    }

    val onLocalOffsetChange = { key: String, x: Float, y: Float ->
        localOffsets[key] = TouchOffset(x, y)
    }

    val currentLocalOffsets by rememberUpdatedState(localOffsets.toMap())
    val currentOnSaveAllOffsets by rememberUpdatedState(onSaveAllOffsets)
    DisposableEffect(layoutEditing) {
        onDispose {
            if (layoutEditing) {
                currentOnSaveAllOffsets(currentLocalOffsets)
            }
        }
    }

    LaunchedEffect(client, touch.enabled, touch.keyboardModeEnabled) {
        client.setVirtualControllerVisible(touch.enabled && !touch.keyboardModeEnabled)
        NativeStreamInputRouter.setTouchControllerVisible(touch.enabled)
    }
    DisposableEffect(client) {
        onDispose {
            client.setVirtualControllerVisible(false)
            NativeStreamInputRouter.setTouchControllerVisible(false)
            NativeStreamInputRouter.clearTouchControllerPassthroughBounds()
        }
    }

    CompositionLocalProvider(
        // Control anchors and saved offsets use physical screen coordinates.
        LocalLayoutDirection provides LayoutDirection.Ltr,
        LocalTouchControllerStyle provides touch.touchControllerStyle,
    ) {
        BoxWithConstraints(
            modifier
                .fillMaxSize()
                .padding(
                    start = touch.edgePaddingDp.dp,
                    top = 10.dp,
                    end = touch.edgePaddingDp.dp,
                    bottom = touch.bottomPaddingDp.dp,
                ),
        ) {
            if (touch.enabled) {
                val landscape = maxWidth > maxHeight
                val suffix = if (landscape) "_landscape" else "_portrait"
                val getOrientationLocalOffset = { key: String -> getLocalOffset(key + suffix) }
                val onOrientationLocalOffsetChange = { key: String, x: Float, y: Float ->
                    onLocalOffsetChange(key + suffix, x, y)
                }

                when {
                    touch.keyboardModeEnabled -> {
                        KeyboardTouchControls(
                            client = client,
                            touch = touch,
                            viewportWidth = maxWidth,
                            viewportHeight = maxHeight,
                            layoutEditing = layoutEditing,
                            editorLayoutDirection = editorLayoutDirection,
                            getStoredOffset = { key -> localOffsets[key + suffix] },
                            getLocalOffset = getOrientationLocalOffset,
                            onLocalOffsetChange = onOrientationLocalOffsetChange,
                            onButtonTone = onButtonTone,
                            onKeyboardButtonLabelChange = onKeyboardButtonLabelChange,
                            onKeyboardButtonRemove = onKeyboardButtonRemove,
                        )
                    }
                    landscape -> {
                        LandscapeTouchControls(
                            client = client,
                            opacity = opacity,
                            layoutScale = layoutScale,
                            buttonScale = buttonScale,
                            stickScale = stickScale,
                            joystickMode = touch.joystickMode,
                            joystickDeadZone = touch.joystickDeadZone,
                            viewportHeight = maxHeight,
                            layoutEditing = layoutEditing,
                            getLocalOffset = getOrientationLocalOffset,
                            onLocalOffsetChange = onOrientationLocalOffsetChange,
                            onButtonTone = onButtonTone,
                        )
                    }
                    else -> {
                        PortraitTouchControls(
                            client = client,
                            opacity = opacity,
                            layoutScale = layoutScale,
                            buttonScale = buttonScale,
                            stickScale = stickScale,
                            joystickMode = touch.joystickMode,
                            joystickDeadZone = touch.joystickDeadZone,
                            layoutEditing = layoutEditing,
                            getLocalOffset = getOrientationLocalOffset,
                            onLocalOffsetChange = onOrientationLocalOffsetChange,
                            onButtonTone = onButtonTone,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.KeyboardTouchControls(
    client: NativeStreamClient,
    touch: AndroidTouchSettings,
    viewportWidth: Dp,
    viewportHeight: Dp,
    layoutEditing: Boolean,
    editorLayoutDirection: LayoutDirection,
    getStoredOffset: (String) -> TouchOffset?,
    getLocalOffset: (String) -> TouchOffset,
    onLocalOffsetChange: (String, Float, Float) -> Unit,
    onButtonTone: () -> Unit,
    onKeyboardButtonLabelChange: (String, String) -> Unit,
    onKeyboardButtonRemove: (String) -> Unit,
) {
    var editingButton by remember(layoutEditing) { mutableStateOf<KeyboardOverlayButton?>(null) }
    val baseButtonSize = 50.dp * touch.buttonScale * touch.scale
    val gap = 10.dp * touch.scale
    val stickDiameter = 112.dp * touch.stickScale * touch.scale
    if (touch.isControlVisible(TouchControlGroup.LeftStick)) {
        val stickOffset = getLocalOffset("lstick")
        TouchControlGroup(
            id = "kbd-lstick",
            layoutEditing = layoutEditing,
            offsetX = stickOffset.x.dp,
            offsetY = stickOffset.y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("lstick", x, y) },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 18.dp),
        ) {
            WasdVirtualStick(
                client = client,
                opacity = touch.opacity,
                diameter = stickDiameter,
                mode = touch.joystickMode,
                deadZone = touch.joystickDeadZone,
            )
        }
    }
    touch.keyboardButtons.forEachIndexed { index, button ->
        // key() ties remember state to the button identity, not its list position,
        // so removing a middle button can't swap pressed-state between neighbours.
        key(button.id) {
            val option = keyboardButtonOption(button.actionId) ?: return@forEachIndexed
            val appearance = touch.buttonAppearances[button.appearanceKey()] ?: TouchButtonAppearance()
            val buttonSize = (baseButtonSize * appearance.scale).coerceIn(36.dp, 96.dp)
            val availableX = (viewportWidth.value - buttonSize.value).coerceAtLeast(0f)
            val availableY = (viewportHeight.value - buttonSize.value).coerceAtLeast(0f)
            val offset = keyboardButtonViewportOffset(
                index = button.layoutIndex.takeIf { it >= 0 } ?: index,
                storedOffset = getStoredOffset(button.positionKey()),
                relativePosition = button.relativePosition,
                spacingDp = baseButtonSize.value + gap.value,
                buttonSizeDp = buttonSize.value,
                viewportWidthDp = viewportWidth.value,
                viewportHeightDp = viewportHeight.value,
            )
            val label = appearance.label.takeIf { it.isNotBlank() } ?: option.capLabel
            TouchControlGroup(
                id = "kbd-${button.id}",
                layoutEditing = layoutEditing,
                offsetX = offset.x.dp,
                offsetY = offset.y.dp,
                minOffsetX = -availableX,
                maxOffsetX = 0f,
                minOffsetY = -availableY,
                maxOffsetY = 0f,
                onOffsetChange = { x, y -> onLocalOffsetChange(button.positionKey(), x, y) },
                onEditTap = { editingButton = button },
                modifier = Modifier.align(Alignment.BottomEnd),
            ) {
                KeyboardOverlayKeyButton(
                    buttonId = button.id,
                    label = label,
                    option = option,
                    client = client,
                    opacity = touch.opacity,
                    size = buttonSize,
                    onPressTone = onButtonTone,
                )
            }        }
    }

    editingButton?.let { target ->
        if (layoutEditing) {
            val defaultLabel = keyboardButtonOption(target.actionId)?.capLabel ?: target.actionId
            val currentLabel = touch.buttonAppearances[target.appearanceKey()]?.label.orEmpty()
            CompositionLocalProvider(LocalLayoutDirection provides editorLayoutDirection) {
                KeyboardButtonEditDialog(
                    defaultLabel = defaultLabel,
                    initialLabel = currentLabel,
                    onSave = { nextLabel ->
                        onKeyboardButtonLabelChange(target.appearanceKey(), nextLabel)
                        editingButton = null
                    },
                    onRemove = {
                        onKeyboardButtonRemove(target.id)
                        editingButton = null
                    },
                    onDismiss = { editingButton = null },
                )
            }
        }
    }
}

@Composable
private fun KeyboardButtonEditDialog(
    defaultLabel: String,
    initialLabel: String,
    onSave: (String) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    var label by remember(initialLabel) { mutableStateOf(initialLabel) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.touch_keyboard_edit_button, defaultLabel)) },
        text = {
            OutlinedTextField(
                value = label,
                onValueChange = { label = it.filterNot(Char::isISOControl).take(MAX_TOUCH_BUTTON_LABEL_LENGTH) },
                label = { Text(stringResource(R.string.touch_keyboard_button_label)) },
                placeholder = { Text(defaultLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(label) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onRemove) {
                    Text(stringResource(R.string.touch_keyboard_remove_key))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        },
    )
}

@Composable
private fun WasdVirtualStick(
    client: NativeStreamClient,
    opacity: Float,
    diameter: Dp,
    mode: TouchJoystickMode,
    deadZone: Float,
) {
    var wDown by remember { mutableStateOf(false) }
    var aDown by remember { mutableStateOf(false) }
    var sDown by remember { mutableStateOf(false) }
    var dDown by remember { mutableStateOf(false) }
    fun syncKey(keyCode: Int, pressed: Boolean, current: Boolean): Boolean {
        if (pressed != current) client.setVirtualKey(keyCode, pressed)
        return pressed
    }
    DisposableEffect(client) {
        onDispose {
            if (wDown) client.setVirtualKey(KeyEvent.KEYCODE_W, false)
            if (aDown) client.setVirtualKey(KeyEvent.KEYCODE_A, false)
            if (sDown) client.setVirtualKey(KeyEvent.KEYCODE_S, false)
            if (dDown) client.setVirtualKey(KeyEvent.KEYCODE_D, false)
        }
    }
    VirtualStick(
        label = "WASD",
        client = client,
        opacity = opacity,
        diameter = diameter,
        mode = mode,
        deadZone = deadZone,
    ) { x, y ->
        val threshold = 0.35f
        wDown = syncKey(KeyEvent.KEYCODE_W, y < -threshold, wDown)
        sDown = syncKey(KeyEvent.KEYCODE_S, y > threshold, sDown)
        aDown = syncKey(KeyEvent.KEYCODE_A, x < -threshold, aDown)
        dDown = syncKey(KeyEvent.KEYCODE_D, x > threshold, dDown)
    }
}

@Composable
private fun KeyboardOverlayKeyButton(
    buttonId: String,
    label: String,
    option: KeyboardButtonOption,
    client: NativeStreamClient,
    opacity: Float,
    size: Dp,
    onPressTone: () -> Unit,
) {
    val currentOnPressTone by rememberUpdatedState(onPressTone)
    var pressed by remember { mutableStateOf(false) }
    val sendState: (Boolean) -> Unit = { down ->
        option.mouseButton?.let { client.setVirtualMouseButton(it, down) }
        option.keyCode?.let { client.setVirtualKey(it, down) }
    }
    val currentOnPressedChange = rememberUpdatedState<(Boolean) -> Unit> { down ->
        if (down != pressed) {
            sendState(down)
            pressed = down
            if (down) currentOnPressTone()
        }
    }
    val style = LocalTouchControllerStyle.current
    val buttonColor = if (style == TouchControllerStyle.V2) Color.Transparent else Color.Black.copy(alpha = opacity * 0.6f)
    val pressedColor = OpenNowPalette.AccentDefault.copy(alpha = 0.38f)
    val borderColor = when {
        pressed -> OpenNowPalette.AccentDefault.copy(alpha = 0.95f)
        style == TouchControllerStyle.V2 -> Color.White.copy(alpha = opacity * 0.5f)
        else -> Color.White.copy(alpha = opacity * 0.45f)
    }
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (pressed) pressedColor else buttonColor)
            .border(if (pressed) 2.dp else 1.dp, borderColor, CircleShape)
            .virtualPressInput(client, buttonId, currentOnPressedChange)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = opacity * 0.92f),
            maxLines = 2,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
        )
    }
    DisposableEffect(client, buttonId) {
        onDispose {
            if (pressed) sendState(false)
        }
    }
}

@Composable
private fun PortraitTouchControls(
    client: NativeStreamClient,
    opacity: Float,
    layoutScale: Float,
    buttonScale: Float,
    stickScale: Float,
    joystickMode: TouchJoystickMode,
    joystickDeadZone: Float,
    layoutEditing: Boolean,
    getLocalOffset: (String) -> TouchOffset,
    onLocalOffsetChange: (String, Float, Float) -> Unit,
    onButtonTone: () -> Unit,
) {
    val leftStickDiameter = 116.dp * stickScale * layoutScale
    val rightStickDiameter = 104.dp * stickScale * layoutScale
    val buttonSize48 = 48.dp * buttonScale * layoutScale
    val buttonSize44 = 44.dp * buttonScale * layoutScale
    val faceWidth = buttonSize48 * 2.44f

    Box(
        Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 24.dp)
    ) {
        val scale = buttonScale * layoutScale
        val triggerDiameter = 52.dp * scale

        TouchControlGroup(
            id = "portrait-lt",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("lt").x.dp,
            offsetY = getLocalOffset("lt").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("lt", x, y) },
            modifier = Modifier.align(Alignment.TopStart),
        ) {
            GamepadTriggerButton(
                label = "LT",
                left = true,
                client = client,
                opacity = opacity,
                diameter = triggerDiameter,
                onPressTone = onButtonTone,
            )
        }

        TouchControlGroup(
            id = "portrait-lb",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("lb").x.dp,
            offsetY = getLocalOffset("lb").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("lb", x, y) },
            modifier = Modifier.align(Alignment.TopStart).padding(top = triggerDiameter + 8.dp),
        ) {
            GamepadBumperButton(
                label = "LB",
                mask = 0x0100,
                client = client,
                opacity = opacity,
                diameter = triggerDiameter,
                onPressTone = onButtonTone,
            )
        }

        TouchControlGroup(
            id = "portrait-lstick",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("lstick").x.dp,
            offsetY = getLocalOffset("lstick").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("lstick", x, y) },
            modifier = Modifier.align(Alignment.BottomStart),
        ) {
            VirtualStick(
                label = "L",
                client = client,
                opacity = opacity,
                diameter = leftStickDiameter,
                mode = joystickMode,
                deadZone = joystickDeadZone,
                onChange = client::setVirtualLeftStick,
            )
        }

        TouchControlGroup(
            id = "portrait-l3",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("l3").x.dp,
            offsetY = getLocalOffset("l3").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("l3", x, y) },
            modifier = Modifier.align(Alignment.BottomStart).padding(
                start = (leftStickDiameter - buttonSize48) / 2,
                bottom = leftStickDiameter + 6.dp
            ),
        ) {
            GamepadButton("LS", GamepadButtonMapping.LEFT_THUMB, client, opacity, buttonSize48, onButtonTone)
        }

        TouchControlGroup(
            id = "portrait-dpad",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("dpad").x.dp,
            offsetY = getLocalOffset("dpad").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("dpad", x, y) },
            modifier = Modifier.align(Alignment.BottomStart).padding(start = leftStickDiameter + 12.dp),
        ) {
            DpadCluster(client, opacity, buttonScale * layoutScale, onButtonTone)
        }

        TouchControlGroup(
            id = "portrait-rt",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("rt").x.dp,
            offsetY = getLocalOffset("rt").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("rt", x, y) },
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            GamepadTriggerButton(
                label = "RT",
                left = false,
                client = client,
                opacity = opacity,
                diameter = triggerDiameter,
                onPressTone = onButtonTone,
            )
        }

        TouchControlGroup(
            id = "portrait-rb",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("rb").x.dp,
            offsetY = getLocalOffset("rb").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("rb", x, y) },
            modifier = Modifier.align(Alignment.TopEnd).padding(top = triggerDiameter + 8.dp),
        ) {
            GamepadBumperButton(
                label = "RB",
                mask = 0x0200,
                client = client,
                opacity = opacity,
                diameter = triggerDiameter,
                onPressTone = onButtonTone,
            )
        }

        TouchControlGroup(
            id = "portrait-select",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("select").x.dp,
            offsetY = getLocalOffset("select").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("select", x, y) },
            modifier = Modifier.align(Alignment.TopEnd).padding(top = buttonSize48 + 8.dp, end = buttonSize44 + 8.dp),
        ) {
            GamepadButton("◀", 0x0020, client, opacity, buttonSize44, onButtonTone)
        }

        TouchControlGroup(
            id = "portrait-start",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("start").x.dp,
            offsetY = getLocalOffset("start").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("start", x, y) },
            modifier = Modifier.align(Alignment.TopEnd).padding(top = buttonSize48 + 8.dp),
        ) {
            GamepadButton("▶", 0x0010, client, opacity, buttonSize44, onButtonTone)
        }

        TouchControlGroup(
            id = "portrait-rstick",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("rstick").x.dp,
            offsetY = getLocalOffset("rstick").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("rstick", x, y) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = faceWidth + 12.dp),
        ) {
            VirtualStick(
                label = "R",
                client = client,
                opacity = opacity,
                diameter = rightStickDiameter,
                mode = joystickMode,
                deadZone = joystickDeadZone,
                onChange = client::setVirtualRightStick,
            )
        }

        TouchControlGroup(
            id = "portrait-r3",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("r3").x.dp,
            offsetY = getLocalOffset("r3").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("r3", x, y) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(
                end = faceWidth + 12.dp + (rightStickDiameter - buttonSize48) / 2,
                bottom = rightStickDiameter + 6.dp
            ),
        ) {
            GamepadButton("RS", GamepadButtonMapping.RIGHT_THUMB, client, opacity, buttonSize48, onButtonTone)
        }

        TouchControlGroup(
            id = "portrait-face",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("face").x.dp,
            offsetY = getLocalOffset("face").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("face", x, y) },
            modifier = Modifier.align(Alignment.BottomEnd),
        ) {
            FaceButtonCluster(client, opacity, buttonScale * layoutScale, onButtonTone)
        }
    }
}

@Composable
private fun BoxScope.LandscapeTouchControls(
    client: NativeStreamClient,
    opacity: Float,
    layoutScale: Float,
    buttonScale: Float,
    stickScale: Float,
    joystickMode: TouchJoystickMode,
    joystickDeadZone: Float,
    viewportHeight: Dp,
    layoutEditing: Boolean,
    getLocalOffset: (String) -> TouchOffset,
    onLocalOffsetChange: (String, Float, Float) -> Unit,
    onButtonTone: () -> Unit,
) {
    val controlScale = buttonScale * layoutScale
    val topControlClearance = landscapeTouchTopControlClearanceDp(viewportHeight.value, controlScale).dp
    Box(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 24.dp)) {
        val triggerDiameter = 58.dp * controlScale

        TouchControlGroup(
            id = "landscape-lt",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("lt").x.dp,
            offsetY = getLocalOffset("lt").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("lt", x, y) },
            modifier = Modifier.align(Alignment.TopStart).padding(top = topControlClearance),
        ) {
            GamepadTriggerButton(
                label = "LT",
                left = true,
                client = client,
                opacity = opacity,
                diameter = triggerDiameter,
                onPressTone = onButtonTone,
            )
        }

        TouchControlGroup(
            id = "landscape-lb",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("lb").x.dp,
            offsetY = getLocalOffset("lb").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("lb", x, y) },
            // 1.0.33: side-by-side with LT (not below) — vertical stacking
            // collided with the D-pad on short landscape screens.
            modifier = Modifier.align(Alignment.TopStart).padding(
                top = topControlClearance,
                start = triggerDiameter + 8.dp,
            ),
        ) {
            GamepadBumperButton(
                label = "LB",
                mask = 0x0100,
                client = client,
                opacity = opacity,
                diameter = triggerDiameter,
                onPressTone = onButtonTone,
            )
        }

        val selectSize = 42.dp * controlScale
        TouchControlGroup(
            id = "landscape-select",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("select").x.dp,
            offsetY = getLocalOffset("select").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("select", x, y) },
            modifier = Modifier.align(Alignment.BottomCenter).padding(end = selectSize / 2 + 27.dp),
        ) {
            GamepadButton("◀", 0x0020, client, opacity, selectSize, onButtonTone)
        }

        TouchControlGroup(
            id = "landscape-start",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("start").x.dp,
            offsetY = getLocalOffset("start").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("start", x, y) },
            modifier = Modifier.align(Alignment.BottomCenter).padding(start = selectSize / 2 + 27.dp),
        ) {
            GamepadButton("▶", 0x0010, client, opacity, selectSize, onButtonTone)
        }

        TouchControlGroup(
            id = "landscape-rb",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("rb").x.dp,
            offsetY = getLocalOffset("rb").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("rb", x, y) },
            // 1.0.33: side-by-side with RT (not below) — vertical stacking
            // collided with the face buttons on short landscape screens.
            modifier = Modifier.align(Alignment.TopEnd).padding(
                top = topControlClearance,
                end = triggerDiameter + 8.dp,
            ),
        ) {
            GamepadBumperButton(
                label = "RB",
                mask = 0x0200,
                client = client,
                opacity = opacity,
                diameter = triggerDiameter,
                onPressTone = onButtonTone,
            )
        }

        TouchControlGroup(
            id = "landscape-rt",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("rt").x.dp,
            offsetY = getLocalOffset("rt").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("rt", x, y) },
            modifier = Modifier.align(Alignment.TopEnd).padding(top = topControlClearance),
        ) {
            GamepadTriggerButton(
                label = "RT",
                left = false,
                client = client,
                opacity = opacity,
                diameter = triggerDiameter,
                onPressTone = onButtonTone,
            )
        }

        val dpadScale = controlScale * 0.88f
        val dpadButtonSize = 54.dp * dpadScale
        val dpadWidth = dpadButtonSize * 2.44f
        TouchControlGroup(
            id = "landscape-dpad",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("dpad").x.dp,
            offsetY = getLocalOffset("dpad").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("dpad", x, y) },
            modifier = Modifier.align(Alignment.BottomStart),
        ) {
            DpadCluster(client, opacity, dpadScale, onButtonTone)
        }

        val leftStickDiameter = 112.dp * stickScale * layoutScale
        TouchControlGroup(
            id = "landscape-lstick",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("lstick").x.dp,
            offsetY = getLocalOffset("lstick").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("lstick", x, y) },
            modifier = Modifier.align(Alignment.BottomStart).padding(start = dpadWidth + 14.dp),
        ) {
            VirtualStick(
                label = "L",
                client = client,
                opacity = opacity,
                diameter = leftStickDiameter,
                mode = joystickMode,
                deadZone = joystickDeadZone,
                onChange = client::setVirtualLeftStick,
            )
        }

        val l3Size = 54.dp * controlScale
        TouchControlGroup(
            id = "landscape-l3",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("l3").x.dp,
            offsetY = getLocalOffset("l3").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("l3", x, y) },
            modifier = Modifier.align(Alignment.BottomStart).padding(
                start = dpadWidth + 14.dp + (leftStickDiameter - l3Size) / 2,
                bottom = leftStickDiameter + 6.dp
            ),
        ) {
            GamepadButton("LS", GamepadButtonMapping.LEFT_THUMB, client, opacity, l3Size, onButtonTone)
        }

        val faceScale = controlScale * 0.9f
        val faceButtonSize = 54.dp * faceScale
        val faceWidth = faceButtonSize * 2.44f
        val rightStickDiameter = 112.dp * stickScale * layoutScale
        TouchControlGroup(
            id = "landscape-rstick",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("rstick").x.dp,
            offsetY = getLocalOffset("rstick").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("rstick", x, y) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = faceWidth + 14.dp),
        ) {
            VirtualStick(
                label = "R",
                client = client,
                opacity = opacity,
                diameter = rightStickDiameter,
                mode = joystickMode,
                deadZone = joystickDeadZone,
                onChange = client::setVirtualRightStick,
            )
        }

        val r3Size = 54.dp * controlScale
        TouchControlGroup(
            id = "landscape-r3",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("r3").x.dp,
            offsetY = getLocalOffset("r3").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("r3", x, y) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(
                end = faceWidth + 14.dp + (rightStickDiameter - r3Size) / 2,
                bottom = rightStickDiameter + 6.dp
            ),
        ) {
            GamepadButton("RS", GamepadButtonMapping.RIGHT_THUMB, client, opacity, r3Size, onButtonTone)
        }

        TouchControlGroup(
            id = "landscape-face",
            layoutEditing = layoutEditing,
            offsetX = getLocalOffset("face").x.dp,
            offsetY = getLocalOffset("face").y.dp,
            onOffsetChange = { x, y -> onLocalOffsetChange("face", x, y) },
            modifier = Modifier.align(Alignment.BottomEnd),
        ) {
            FaceButtonCluster(client, opacity, faceScale, onButtonTone)
        }
    }
}

internal fun landscapeTouchTopControlClearanceDp(viewportHeightDp: Float, controlScale: Float): Float {
    val viewportBand = (viewportHeightDp * 0.11f).coerceIn(34f, 58f)
    val scaledBand = viewportBand * controlScale.coerceIn(0.75f, 1.35f)
    return scaledBand.coerceIn(30f, 76f)
}

@Composable
private fun TouchControlGroup(
    id: String,
    layoutEditing: Boolean,
    offsetX: Dp,
    offsetY: Dp,
    onOffsetChange: (Float, Float) -> Unit,
    minOffsetX: Float = -280f,
    maxOffsetX: Float = 280f,
    minOffsetY: Float = -280f,
    maxOffsetY: Float = 280f,
    onEditTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val currentOffsetX by rememberUpdatedState(offsetX)
    val currentOffsetY by rememberUpdatedState(offsetY)
    val currentOnOffsetChange by rememberUpdatedState(onOffsetChange)
    val currentOnEditTap by rememberUpdatedState(onEditTap)
    Box(
        modifier
            .offset(x = offsetX, y = offsetY)
            .onGloballyPositioned { coordinates ->
                val bounds = coordinates.boundsInRoot()
                NativeStreamInputRouter.setTouchControllerPassthroughBound(
                    id,
                    bounds.left.roundToInt(),
                    bounds.top.roundToInt(),
                    bounds.right.roundToInt(),
                    bounds.bottom.roundToInt(),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
        if (layoutEditing) {
            Box(
                Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
                    .pointerInput(onEditTap != null) {
                        if (onEditTap != null) {
                            detectTapGestures { currentOnEditTap?.invoke() }
                        }
                    }
                    .pointerInput(minOffsetX, maxOffsetX, minOffsetY, maxOffsetY) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val deltaXDp = with(density) { dragAmount.x.toDp().value }
                            val deltaYDp = with(density) { dragAmount.y.toDp().value }
                            currentOnOffsetChange(
                                (currentOffsetX.value + deltaXDp).coerceIn(minOffsetX, maxOffsetX),
                                (currentOffsetY.value + deltaYDp).coerceIn(minOffsetY, maxOffsetY),
                            )
                        }
                    },
                contentAlignment = Alignment.TopCenter,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Text(
                        stringResource(R.string.osd_drag),
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
    DisposableEffect(id) {
        onDispose {
            NativeStreamInputRouter.clearTouchControllerPassthroughBound(id)
        }
    }
}

private fun clampStickOffset(offset: Offset, maxRadius: Float): Offset {
    val distance = sqrt(offset.x * offset.x + offset.y * offset.y)
    if (distance <= maxRadius || distance == 0f) return offset
    val scale = maxRadius / distance
    return Offset(offset.x * scale, offset.y * scale)
}

internal fun applyTouchJoystickDeadZone(value: Float, deadZone: Float): Float {
    val clampedValue = value.coerceIn(-1f, 1f)
    val clampedDeadZone = deadZone.coerceIn(0f, 0.95f)
    val magnitude = kotlin.math.abs(clampedValue)
    if (magnitude <= clampedDeadZone) return 0f
    val adjusted = (magnitude - clampedDeadZone) / (1f - clampedDeadZone)
    return if (clampedValue < 0f) -adjusted else adjusted
}

@Composable
private fun StickWithThumbButton(
    stickLabel: String,
    thumbLabel: String,
    thumbMask: Int,
    client: NativeStreamClient,
    opacity: Float,
    diameter: Dp,
    buttonScale: Float,
    mode: TouchJoystickMode = TouchJoystickMode.Fixed,
    deadZone: Float = 0f,
    onButtonTone: () -> Unit,
    onChange: (Float, Float) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        GamepadPillButton(
            label = thumbLabel,
            mask = thumbMask,
            client = client,
            opacity = opacity,
            width = 56.dp * buttonScale,
            height = 34.dp * buttonScale,
            onPressTone = onButtonTone,
        )
        VirtualStick(
            label = stickLabel,
            client = client,
            opacity = opacity,
            diameter = diameter,
            mode = mode,
            deadZone = deadZone,
            onChange = onChange,
        )
    }
}

// 1.0.79: virtual-stick recenter watchdog. If the stick is deflected but no
// touch events arrive within this window (e.g. a lost UP left it stuck
// sideways), the stick is forced back to center. A legitimately held stick
// streams micro-move events from the touchscreen, so the watchdog does not
// fire during normal held input.
// 1.0.83: adaptive timeout - when the finger was last seen OUTSIDE the stick
// circle, a shorter window is used because a missed UP is more likely there
// (the platform may stop routing events for a pointer held still outside the
// original bounds). Inside the circle the full window still applies.
// 1.0.84: no pointer down means a stale deflection is always a missed UP,
// so the watchdog can recenter on the first normal window.
// 1.0.85: when isPointerDown is still true, a finger held perfectly still
// and a lost UP are indistinguishable from event timing alone: both show
// no events. A held finger can resume on its next micro-move, while a lost
// UP never sends another event.
// 1.0.86: because that ambiguity cannot be resolved by timing, require two
// consecutive long windows (about 2.4s) before forcing center. Every
// qualifying detection, including the first window, is logged; a touch event
// or any non-matching condition resets the count.
private const val VIRTUAL_STICK_WATCHDOG_MS = 500L
private const val VIRTUAL_STICK_WATCHDOG_OUTSIDE_MS = 200L
private const val VIRTUAL_STICK_WATCHDOG_LONG_MS = 1200L

@Composable
private fun VirtualStick(
    label: String,
    client: NativeStreamClient,
    opacity: Float,
    diameter: androidx.compose.ui.unit.Dp,
    mode: TouchJoystickMode,
    deadZone: Float,
    onChange: (Float, Float) -> Unit,
) {
    val currentOnChange by rememberUpdatedState(onChange)
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var baseOffset by remember { mutableStateOf(Offset.Zero) }
    var lastStickEventMs by remember { mutableStateOf(0L) }
    // 1.0.83: tracks whether the finger was last seen outside the stick
    // circle, so the watchdog can use the shorter outside timeout.
    var lastWasOutside by remember { mutableStateOf(false) }
    // 1.0.84: tracks whether a pointer is actively down on this stick.
    // While true, the watchdog uses the long path because event staleness
    // alone cannot tell "held still" apart from "missed UP".
    var isPointerDown by remember { mutableStateOf(false) }
    // 1.0.86: consecutive long-timeout windows observed while the pointer
    // still appears down. Two windows (about 2.4s) are required before the
    // watchdog forces center. Reset on every touch event and whenever the
    // watchdog condition stops matching.
    var longTimeoutWindows by remember { mutableStateOf(0) }
    var lastLongTimeoutCountedMs by remember { mutableStateOf(0L) }
    val style = LocalTouchControllerStyle.current

    DisposableEffect(client) {
        onDispose {
            currentOnChange(0f, 0f)
        }
    }

    // 1.0.79: recenter watchdog. Runs alongside the gesture loop and forces
    // the stick back to center if it is deflected but no touch events arrive
    // within the watchdog window. This covers the stuck-sideways case where
    // the release event never reached the gesture loop (lost UP at the
    // platform level). A LaunchedEffect is used because the pointerInput
    // block below runs on AwaitPointerEventScope, which is not a
    // CoroutineScope, so a bare launch call does not compile there.
    // Same keys as pointerInput: restarts together with the gesture loop.
    // 1.0.83: adaptive timeout - the shorter outside window applies when the
    // finger was last seen outside the stick circle (missed UP is likelier).
    LaunchedEffect(client, mode, deadZone) {
        while (true) {
            // 1.0.83: poll at the shorter outside cadence so the adaptive
            // timeout below can actually fire sooner than 500ms.
            delay(VIRTUAL_STICK_WATCHDOG_OUTSIDE_MS)
            val now = SystemClock.uptimeMillis()
            val timeout = if (lastWasOutside) VIRTUAL_STICK_WATCHDOG_OUTSIDE_MS else VIRTUAL_STICK_WATCHDOG_MS
            // 1.0.85: the long timeout applies while a pointer is (or appears
            // to be) down. That covers the lost-UP case where isPointerDown is
            // stuck true because the gesture loop is parked waiting for an
            // event that will never arrive. It also covers a genuinely
            // held-still finger, which is why 1.0.86 waits for two windows.
            val effectiveTimeout = if (isPointerDown) VIRTUAL_STICK_WATCHDOG_LONG_MS else timeout
            val deflected = knobOffset != Offset.Zero || baseOffset != Offset.Zero
            val gapMs = (now - lastStickEventMs).coerceAtLeast(0L)
            if (!deflected || gapMs < effectiveTimeout) {
                longTimeoutWindows = 0
                lastLongTimeoutCountedMs = 0L
                continue
            }
            // Advance the window count at most once per full long window; the
            // loop still ticks every 200ms so the first window and every
            // subsequent detection are logged promptly.
            if (isPointerDown && now - lastLongTimeoutCountedMs >= VIRTUAL_STICK_WATCHDOG_LONG_MS) {
                longTimeoutWindows += 1
                lastLongTimeoutCountedMs = now
            }
            val shouldRecenter = !isPointerDown || longTimeoutWindows >= 2
            val timeoutLabel = when {
                isPointerDown -> "long"
                lastWasOutside -> "outside"
                else -> "standard"
            }
            NativeInputDiagnostics.add(
                "stick.watchdog label=$label timeout=$timeoutLabel timeoutMs=$effectiveTimeout " +
                    "isPointerDown=$isPointerDown gapSinceLastEventMs=$gapMs longTimeoutWindows=$longTimeoutWindows " +
                    "recenter=$shouldRecenter at=$now",
            )
            if (!shouldRecenter) continue
            currentOnChange(0f, 0f)
            knobOffset = Offset.Zero
            baseOffset = Offset.Zero
            lastStickEventMs = now
            lastWasOutside = false
            longTimeoutWindows = 0
            lastLongTimeoutCountedMs = 0L
        }
    }

    Box(
        Modifier
            .size(diameter)
            .pointerInput(client, mode, deadZone) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val fixedCenter = Offset(size.width / 2f, size.height / 2f)
                    val gestureCenter = if (mode == TouchJoystickMode.Dynamic) down.position else fixedCenter
                    val maxRadius = min(size.width, size.height) * 0.34f
                    baseOffset = gestureCenter - fixedCenter

                    fun updateStick(position: Offset) {
                        lastStickEventMs = SystemClock.uptimeMillis()
                        // 1.0.86: a live touch event proves the pointer is
                        // still healthy, so restart the long-window count.
                        longTimeoutWindows = 0
                        lastLongTimeoutCountedMs = 0L
                        // 1.0.83: record whether the finger is outside the
                        // stick circle (before clamping) for the adaptive
                        // watchdog timeout.
                        val rawOffset = position - gestureCenter
                        lastWasOutside = rawOffset.getDistance() > maxRadius
                        val clamped = clampStickOffset(position - gestureCenter, maxRadius)
                        val rawX = (clamped.x / maxRadius).coerceIn(-1f, 1f)
                        val rawY = (clamped.y / maxRadius).coerceIn(-1f, 1f)
                        val magnitude = sqrt(rawX * rawX + rawY * rawY).coerceIn(0f, 1f)
                        val adjustedMagnitude = applyTouchJoystickDeadZone(magnitude, deadZone)
                        val adjustment = if (magnitude > 0f) adjustedMagnitude / magnitude else 0f
                        currentOnChange(rawX * adjustment, rawY * adjustment)
                        knobOffset = clamped
                    }

                    // Every release path below funnels through the finally
                    // block, which recenters the stick: normal UP
                    // (!change.pressed), pointer vanishing from the event,
                    // and coroutine cancellation (pointerInput restart,
                    // composition disposal). A finger sliding out of the
                    // stick bounds keeps delivering events to the ongoing
                    // gesture, so it is covered too.
                    try {
                        isPointerDown = true
                        updateStick(down.position)
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                val now = SystemClock.uptimeMillis()
                                NativeInputDiagnostics.add(
                                    "stick.release label=$label source=UP isPointerDown=$isPointerDown " +
                                        "gapSinceLastEventMs=${(now - lastStickEventMs).coerceAtLeast(0L)} at=$now",
                                )
                                change.consume()
                                break
                            }
                            updateStick(change.position)
                            change.consume()
                        }
                    } finally {
                        isPointerDown = false
                        currentOnChange(0f, 0f)
                        knobOffset = Offset.Zero
                        baseOffset = Offset.Zero
                        longTimeoutWindows = 0
                        lastLongTimeoutCountedMs = 0L
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val knobBackground = if (style == TouchControllerStyle.V2) {
            Color.White.copy(alpha = opacity * 0.2f)
        } else {
            Color.LightGray.copy(alpha = opacity * 0.8f)
        }
        val knobBorderModifier = if (style == TouchControllerStyle.V2) {
            Modifier.border(1.dp, Color.White.copy(alpha = opacity * 0.5f), CircleShape)
        } else {
            Modifier
        }
        Box(
            Modifier
                .size(diameter)
                .graphicsLayer {
                    translationX = baseOffset.x
                    translationY = baseOffset.y
                }
                .clip(CircleShape)
                .background(Color.Transparent)
                .border(1.dp, Color.White.copy(alpha = opacity * 0.3f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(diameter * 0.44f)
                    .graphicsLayer {
                        translationX = knobOffset.x
                        translationY = knobOffset.y
                    }
                    .clip(CircleShape)
                    .background(knobBackground)
                    .then(knobBorderModifier)
            )
        }
    }
}

@Composable
private fun FaceButtonCluster(client: NativeStreamClient, opacity: Float, scale: Float, onButtonTone: () -> Unit) {
    val buttonSize = 54.dp * scale
    val distance = buttonSize * 1.05f
    val boxSize = distance * 2 + buttonSize
    Box(Modifier.size(boxSize)) {
        Box(Modifier.align(Alignment.Center).offset(y = -distance)) {
            GamepadButton("Y", 0x8000, client, opacity, buttonSize, onButtonTone)
        }
        Box(Modifier.align(Alignment.Center).offset(y = distance)) {
            GamepadButton("A", 0x1000, client, opacity, buttonSize, onButtonTone)
        }
        Box(Modifier.align(Alignment.Center).offset(x = -distance)) {
            GamepadButton("X", 0x4000, client, opacity, buttonSize, onButtonTone)
        }
        Box(Modifier.align(Alignment.Center).offset(x = distance)) {
            GamepadButton("B", 0x2000, client, opacity, buttonSize, onButtonTone)
        }
    }
}

@Composable
private fun DpadArrowhead(
    label: String,
    pressed: Boolean,
    opacity: Float,
) {
    val arrowColor = if (pressed) {
        Color.White
    } else {
        Color.White.copy(alpha = opacity * 0.8f)
    }
    Text(
        text = label,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        color = arrowColor
    )
}

@Composable
private fun DpadCluster(client: NativeStreamClient, opacity: Float, scale: Float, onButtonTone: () -> Unit) {
    val currentOnButtonTone by rememberUpdatedState(onButtonTone)
    val buttonSize = 54.dp * scale
    val distance = buttonSize * 1.05f
    val boxSize = distance * 2 + buttonSize

    var upPressed by remember { mutableStateOf(false) }
    var downPressed by remember { mutableStateOf(false) }
    var leftPressed by remember { mutableStateOf(false) }
    var rightPressed by remember { mutableStateOf(false) }

    val style = LocalTouchControllerStyle.current
    val crossColor = if (style == TouchControllerStyle.V2) Color.Transparent else Color.Black.copy(alpha = opacity * 0.6f)
    val crossBorderColor = if (style == TouchControllerStyle.V2) Color.White.copy(alpha = opacity * 0.5f) else Color.White.copy(alpha = opacity * 0.4f)
    val crossBorderWidth = 1.dp

    DisposableEffect(client) {
        onDispose {
            client.setVirtualButton(0x0001, false)
            client.setVirtualButton(0x0002, false)
            client.setVirtualButton(0x0004, false)
            client.setVirtualButton(0x0008, false)
        }
    }

    Box(
        Modifier
            .size(boxSize)
            .pointerInput(client) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)

                    fun updateDirection(position: Offset) {
                        val w = size.width
                        val h = size.height
                        val cx = w / 2f
                        val cy = h / 2f
                        val px = position.x
                        val py = position.y
                        val dx = px - cx
                        val dy = py - cy
                        val touchDist = Math.sqrt((dx * dx + dy * dy).toDouble()).toFloat()
                        val deadzone = 12.dp.toPx()
                        var newUp = false
                        var newDown = false
                        var newLeft = false
                        var newRight = false
                        if (touchDist > deadzone) {
                            val absDx = Math.abs(dx)
                            val absDy = Math.abs(dy)
                            if (dy < 0 && absDy > absDx * 0.414f) newUp = true
                            if (dy > 0 && absDy > absDx * 0.414f) newDown = true
                            if (dx < 0 && absDx > absDy * 0.414f) newLeft = true
                            if (dx > 0 && absDx > absDy * 0.414f) newRight = true
                        }

                        val playTone = (!upPressed && newUp) || (!downPressed && newDown) ||
                                       (!leftPressed && newLeft) || (!rightPressed && newRight)
                        if (upPressed != newUp) { client.setVirtualButton(0x0001, newUp); upPressed = newUp }
                        if (downPressed != newDown) { client.setVirtualButton(0x0002, newDown); downPressed = newDown }
                        if (leftPressed != newLeft) { client.setVirtualButton(0x0004, newLeft); leftPressed = newLeft }
                        if (rightPressed != newRight) { client.setVirtualButton(0x0008, newRight); rightPressed = newRight }
                        if (playTone) currentOnButtonTone()
                    }

                    try {
                        updateDirection(down.position)
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            updateDirection(change.position)
                            change.consume()
                        }
                    } finally {
                        if (upPressed) { client.setVirtualButton(0x0001, false); upPressed = false }
                        if (downPressed) { client.setVirtualButton(0x0002, false); downPressed = false }
                        if (leftPressed) { client.setVirtualButton(0x0004, false); leftPressed = false }
                        if (rightPressed) { client.setVirtualButton(0x0008, false); rightPressed = false }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val armSize = buttonSize.toPx()
            val cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx(), 8.dp.toPx())

            val crossPath = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = (w - armSize) / 2f,
                        top = 0f,
                        right = (w + armSize) / 2f,
                        bottom = h,
                        cornerRadius = cornerRadius
                    )
                )
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = 0f,
                        top = (h - armSize) / 2f,
                        right = w,
                        bottom = (h + armSize) / 2f,
                        cornerRadius = cornerRadius
                    )
                )
            }

            if (style != TouchControllerStyle.V2) {
                drawPath(crossPath, crossColor)
            }

            val pressedColor = if (style == TouchControllerStyle.V2) {
                Color.White.copy(alpha = opacity * 0.15f)
            } else {
                Color.White.copy(alpha = opacity * 0.2f)
            }

            val pressedPath = Path()
            if (upPressed) {
                pressedPath.addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = (w - armSize) / 2f,
                        top = 0f,
                        right = (w + armSize) / 2f,
                        bottom = h / 2f,
                        topLeftCornerRadius = cornerRadius,
                        topRightCornerRadius = cornerRadius
                    )
                )
            }
            if (downPressed) {
                pressedPath.addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = (w - armSize) / 2f,
                        top = h / 2f,
                        right = (w + armSize) / 2f,
                        bottom = h,
                        bottomLeftCornerRadius = cornerRadius,
                        bottomRightCornerRadius = cornerRadius
                    )
                )
            }
            if (leftPressed) {
                pressedPath.addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = 0f,
                        top = (h - armSize) / 2f,
                        right = w / 2f,
                        bottom = (h + armSize) / 2f,
                        topLeftCornerRadius = cornerRadius,
                        bottomLeftCornerRadius = cornerRadius
                    )
                )
            }
            if (rightPressed) {
                pressedPath.addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = w / 2f,
                        top = (h - armSize) / 2f,
                        right = w,
                        bottom = (h + armSize) / 2f,
                        topRightCornerRadius = cornerRadius,
                        bottomRightCornerRadius = cornerRadius
                    )
                )
            }
            drawPath(pressedPath, pressedColor)

            drawPath(
                path = crossPath,
                color = crossBorderColor,
                style = Stroke(width = crossBorderWidth.toPx())
            )
        }

        Box(Modifier.align(Alignment.Center).offset(y = -distance)) {
            DpadArrowhead("▲", upPressed, opacity)
        }
        Box(Modifier.align(Alignment.Center).offset(y = distance)) {
            DpadArrowhead("▼", downPressed, opacity)
        }
        Box(Modifier.align(Alignment.Center).offset(x = -distance)) {
            DpadArrowhead("◀", leftPressed, opacity)
        }
        Box(Modifier.align(Alignment.Center).offset(x = distance)) {
            DpadArrowhead("▶", rightPressed, opacity)
        }
    }
}

private fun Modifier.virtualPressInput(
    client: NativeStreamClient,
    controlKey: Any,
    onPressedChange: State<(Boolean) -> Unit>,
): Modifier = pointerInput(client, controlKey) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        onPressedChange.value(true)
        try {
            down.consume()
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    change.consume()
                    break
                }
                change.consume()
            }
        } finally {
            onPressedChange.value(false)
        }
    }
}

/**
 * NanaPlay 1.0.27 — all-round gamepad redesign (member request, GFN-style).
 * Triggers are now circular like the official GFN overlay, with NanaPlay
 * accent feedback on press. Diameter-based instead of width/height/shape.
 */
@Composable
private fun GamepadTriggerButton(
    label: String,
    left: Boolean,
    client: NativeStreamClient,
    opacity: Float,
    diameter: androidx.compose.ui.unit.Dp,
    onPressTone: () -> Unit = {},
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnPressedChange = rememberUpdatedState<(Boolean) -> Unit> { down ->
        if (down != pressed) {
            client.setVirtualTrigger(left, down)
            pressed = down
            if (down) onPressTone()
        }
    }
    val style = LocalTouchControllerStyle.current
    val buttonColor = if (style == TouchControllerStyle.V2) {
        Color.Transparent
    } else {
        Color.Black.copy(alpha = opacity * 0.55f)
    }
    // NanaPlay identity: accent-tinted press feedback instead of plain white.
    val pressedColor = OpenNowPalette.AccentDefault.copy(alpha = 0.38f)
    val borderColor = when {
        pressed -> OpenNowPalette.AccentDefault.copy(alpha = 0.95f)
        style == TouchControllerStyle.V2 -> Color.White.copy(alpha = opacity * 0.5f)
        else -> Color.White.copy(alpha = opacity * 0.45f)
    }
    Box(
        Modifier
            .size(diameter)
            .clip(CircleShape)
            .background(if (pressed) pressedColor else buttonColor)
            .border(if (pressed) 2.dp else 1.dp, borderColor, CircleShape)
            .virtualPressInput(client, left, currentOnPressedChange),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = opacity * 0.92f))
    }
    DisposableEffect(client, left) {
        onDispose {
            client.setVirtualTrigger(left, false)
        }
    }
}

/**
 * NanaPlay 1.0.27 — circular bumper to match the all-round gamepad redesign.
 */
@Composable
private fun GamepadBumperButton(
    label: String,
    mask: Int,
    client: NativeStreamClient,
    opacity: Float,
    diameter: androidx.compose.ui.unit.Dp,
    onPressTone: () -> Unit = {},
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnPressedChange = rememberUpdatedState<(Boolean) -> Unit> { down ->
        if (down != pressed) {
            client.setVirtualButton(mask, down)
            pressed = down
            if (down) onPressTone()
        }
    }
    val style = LocalTouchControllerStyle.current
    val buttonColor = if (style == TouchControllerStyle.V2) {
        Color.Transparent
    } else {
        Color.Black.copy(alpha = opacity * 0.55f)
    }
    val pressedColor = OpenNowPalette.AccentDefault.copy(alpha = 0.38f)
    val borderColor = when {
        pressed -> OpenNowPalette.AccentDefault.copy(alpha = 0.95f)
        style == TouchControllerStyle.V2 -> Color.White.copy(alpha = opacity * 0.5f)
        else -> Color.White.copy(alpha = opacity * 0.45f)
    }
    Box(
        Modifier
            .size(diameter)
            .clip(CircleShape)
            .background(if (pressed) pressedColor else buttonColor)
            .border(if (pressed) 2.dp else 1.dp, borderColor, CircleShape)
            .virtualPressInput(client, mask, currentOnPressedChange),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = opacity * 0.92f))
    }
    DisposableEffect(client, mask) {
        onDispose {
            client.setVirtualButton(mask, false)
        }
    }
}

@Composable
private fun GamepadButton(
    label: String,
    mask: Int,
    client: NativeStreamClient,
    opacity: Float,
    size: androidx.compose.ui.unit.Dp,
    onPressTone: () -> Unit = {},
) {
    val currentOnPressTone by rememberUpdatedState(onPressTone)
    var pressed by remember { mutableStateOf(false) }
    val currentOnPressedChange = rememberUpdatedState<(Boolean) -> Unit> { down ->
        if (down != pressed) {
            client.setVirtualButton(mask, down)
            pressed = down
            if (down) currentOnPressTone()
        }
    }
    val style = LocalTouchControllerStyle.current
    val buttonColor = if (style == TouchControllerStyle.V2) {
        Color.Transparent
    } else {
        Color.Black.copy(alpha = opacity * 0.55f)
    }
    // NanaPlay 1.0.27: accent-tinted press feedback for the all-round gamepad.
    val pressedColor = OpenNowPalette.AccentDefault.copy(alpha = 0.38f)
    // 1.0.33: electric-blue accent border at idle too, so the gamepad is
    // visibly NanaPlay (not OpenNOW) without pressing anything.
    val borderColor = when {
        pressed -> OpenNowPalette.AccentDefault.copy(alpha = 0.95f)
        style == TouchControllerStyle.V2 -> OpenNowPalette.AccentDefault.copy(alpha = opacity * 0.55f)
        else -> OpenNowPalette.AccentDefault.copy(alpha = opacity * 0.5f)
    }
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (pressed) pressedColor else buttonColor)
            .border(if (pressed) 2.dp else 1.dp, borderColor, CircleShape)
            .virtualPressInput(client, mask, currentOnPressedChange),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            // 1.0.33: accent-tinted labels reinforce the NanaPlay identity at idle.
            color = if (pressed) Color.White.copy(alpha = opacity * 0.95f)
                else OpenNowPalette.AccentDefault.copy(alpha = opacity * 0.9f),
        )
    }
    DisposableEffect(client, mask) {
        onDispose {
            client.setVirtualButton(mask, false)
        }
    }
}

@Composable
private fun GamepadPillButton(
    label: String,
    mask: Int,
    client: NativeStreamClient,
    opacity: Float,
    width: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp,
    onPressTone: () -> Unit = {},
) {
    val currentOnPressTone by rememberUpdatedState(onPressTone)
    var pressed by remember { mutableStateOf(false) }
    val currentOnPressedChange = rememberUpdatedState<(Boolean) -> Unit> { down ->
        if (down != pressed) {
            client.setVirtualButton(mask, down)
            pressed = down
            if (down) currentOnPressTone()
        }
    }
    val style = LocalTouchControllerStyle.current
    val buttonColor = if (style == TouchControllerStyle.V2) {
        Color.Transparent
    } else {
        Color.Black.copy(alpha = opacity * 0.6f)
    }
    val pressedColor = if (style == TouchControllerStyle.V2) {
        Color.White.copy(alpha = opacity * 0.15f)
    } else {
        Color.White.copy(alpha = opacity * 0.2f)
    }
    val borderColor = if (style == TouchControllerStyle.V2) {
        if (pressed) Color.White.copy(alpha = opacity * 0.9f) else Color.White.copy(alpha = opacity * 0.5f)
    } else {
        Color.White.copy(alpha = opacity * 0.4f)
    }
    val borderWidth = if (style == TouchControllerStyle.V2 && pressed) 2.dp else 1.dp
    Box(
        Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(if (pressed) pressedColor else buttonColor)
            .border(borderWidth, borderColor, RoundedCornerShape(999.dp))
            .virtualPressInput(client, mask, currentOnPressedChange),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = opacity * 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    DisposableEffect(client, mask) {
        onDispose {
            client.setVirtualButton(mask, false)
        }
    }
}

@Composable
private fun SortPicker(
    options: List<CatalogSortOption>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val labels = options.ifEmpty { listOf(CatalogSortOption("relevance", "Relevance", "")) }
    val selectedLabel = labels.firstOrNull { it.id == selected }?.label ?: labels.first().label
    var expanded by remember { mutableStateOf(false) }
    val controlShape = RoundedCornerShape(8.dp)
    val controlColor = Color.White.copy(alpha = 0.1f)
    Box(modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth().height(if (compact) TopBarCompactControlHeight else 40.dp),
            shape = controlShape,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = controlColor,
                contentColor = TextPrimary,
            ),
            contentPadding = PaddingValues(horizontal = if (compact) 8.dp else 12.dp),
        ) {
            Text(
                stringResource(R.string.dlg_sort_format, selectedLabel),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            labels.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (option.id == selected) "✓" else "", modifier = Modifier.width(24.dp))
                            Text(option.label)
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelect(option.id)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedFilterChips(options: List<CatalogFilterOption>, selectedIds: List<String>, onToggle: (String) -> Unit) {
    val selectedOptions = options.filter { it.id in selectedIds }
    if (selectedOptions.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        selectedOptions.take(4).forEach { option ->
            AssistChip(onClick = { onToggle(option.id) }, label = { Text(option.label, maxLines = 1, overflow = TextOverflow.Ellipsis) })
        }
        if (selectedOptions.size > 4) {
            AssistChip(onClick = {}, label = { Text("+${selectedOptions.size - 4}") })
        }
    }
}

private fun catalogVisibleFilterGroups(groups: List<CatalogFilterGroup>): List<CatalogFilterGroup> =
    groups.filter { it.id in setOf("digital_store", "genre", "subscriptions") }

private fun catalogFilterOptions(groups: List<CatalogFilterGroup>): List<CatalogFilterOption> =
    groups.flatMap { group -> group.options.take(if (group.id == "genre") 10 else group.options.size) }

@Composable
private fun FilterMenu(
    options: List<CatalogFilterOption>,
    selectedIds: List<String>,
    onToggle: (String) -> Unit,
    compact: Boolean = false,
) {
    var expanded by remember { mutableStateOf(false) }
    val filterControlShape = RoundedCornerShape(8.dp)
    val filterControlColor = Color.White.copy(alpha = 0.1f)
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.height(if (compact) TopBarCompactControlHeight else 36.dp),
            shape = filterControlShape,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = filterControlColor,
                contentColor = TextPrimary,
            ),
            contentPadding = PaddingValues(horizontal = 10.dp),
        ) {
            Text(if (selectedIds.isEmpty()) stringResource(R.string.dlg_filters) else stringResource(R.string.dlg_filters_count, selectedIds.size), maxLines = 1, style = MaterialTheme.typography.labelMedium)
        }
        if (expanded) {
            AlertDialog(
                onDismissRequest = { expanded = false },
                title = {
                    Text(
                        stringResource(R.string.dlg_filters),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                },
                text = {
                    LazyColumn(
                        modifier = Modifier.fillMaxHeight(0.6f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(options, key = { it.id }, contentType = { "filter_option" }) { option ->
                            val isSelected = option.id in selectedIds
                            var rowFocused by remember { mutableStateOf(false) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .onFocusChanged { rowFocused = it.isFocused }
                                    .background(if (rowFocused) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                                    .border(
                                        width = 1.dp,
                                        color = if (rowFocused) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onToggle(option.id) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = null
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    option.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { expanded = false }) {
                        Text(stringResource(R.string.action_done))
                    }
                }
            )
        }
    }
}

@Composable
private fun PrintedWasteSelector(
    state: OpenNowUiState,
    game: GameInfo,
    viewModel: OpenNowViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val dismissSelector = {
        val shouldMinimize = viewModel.dismissPrintedWasteSelector()
        if (shouldMinimize) {
            activity?.moveTaskToBack(true)
        }
        Unit
    }
    BackHandler(onBack = dismissSelector)
    val zones = remember(state.printedWasteQueue, state.printedWasteMapping, state.printedWastePings) {
        state.printedWasteQueue
            .filter { (zoneId, _) -> isStandardPrintedWasteZone(zoneId) && state.printedWasteMapping[zoneId]?.nuked != true }
            .map { (zoneId, zone) ->
                val routingUrl = printedWasteZoneUrl(zoneId)
                PrintedWasteZoneOption(
                    zoneId = zoneId,
                    zone = zone,
                    routingUrl = routingUrl,
                    pingMs = state.printedWastePings[routingUrl],
                )
            }
    }
    val autoZone = remember(zones) { recommendedPrintedWasteZone(zones) }
    val sortedZones = remember(zones, autoZone) {
        val maxPing = zones.mapNotNull { it.pingMs }.maxOrNull()?.coerceAtLeast(1) ?: 1
        val maxQueue = zones.maxOfOrNull { it.zone.QueuePosition }?.coerceAtLeast(1) ?: 1
        zones.sortedWith(
            compareByDescending<PrintedWasteZoneOption> { it.zoneId == autoZone?.zoneId }
                .thenBy { printedWasteScore(it, maxPing, maxQueue) }
                .thenBy { it.zoneId },
        )
    }
    var selectedZoneId by remember(game.id) { mutableStateOf<String?>(null) }
    val selectedZone = sortedZones.firstOrNull { it.zoneId == selectedZoneId } ?: autoZone
    val isFreeTierRouting = remember(state.settings.hideServerSelector, state.authSession, state.subscriptionInfo, state.settings.stream.region) {
        val auth = state.authSession
        if (auth == null || state.settings.hideServerSelector) false
        else if (!auth.provider.supportsRegionSelection()) false
        else {
            val tier = state.subscriptionInfo?.membershipTier ?: auth.user.membershipTier
            tier.isBlank() || tier.equals("FREE", ignoreCase = true)
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .lockedFocusGroup()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(enabled = false) {},
    ) {
        val phoneLandscape = isPhoneLandscape(maxWidth, maxHeight)
        val maxCardHeight = if (phoneLandscape) maxHeight * 0.92f else maxHeight * 0.88f
        Box(
            Modifier.fillMaxSize(),
            contentAlignment = if (phoneLandscape) Alignment.CenterEnd else Alignment.Center,
        ) {
            Card(
                modifier = modifier
                    .then(
                        if (phoneLandscape) {
                            Modifier
                                .padding(end = 12.dp)
                                .fillMaxWidth(0.9f)
                                .widthIn(max = 760.dp)
                                .wrapContentHeight()
                                .heightIn(max = maxCardHeight)
                        } else {
                            Modifier
                                .fillMaxWidth(0.94f)
                                .widthIn(max = 560.dp)
                                .wrapContentHeight()
                                .heightIn(max = maxCardHeight)
                        },
                    ),
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(22.dp),
            ) {
                if (phoneLandscape) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        PrintedWasteGameSummary(
                            game = game,
                            subtitle = stringResource(
                                if (isFreeTierRouting) R.string.queue_free_tier_routing
                                else R.string.quick_launch_subtitle,
                            ),
                            modifier = Modifier.width(190.dp),
                        )
                        PrintedWasteOptionsColumn(
                            game = game,
                            state = state,
                            zones = sortedZones,
                            selectedZoneId = selectedZoneId,
                            selectedZone = selectedZone,
                            autoZone = autoZone,
                            isFreeTierRouting = isFreeTierRouting,
                            compactLandscape = true,
                            onSelectZone = { selectedZoneId = it },
                            onSelectVariant = viewModel::selectPendingPrintedWasteVariant,
                            onRetry = viewModel::refreshPrintedWasteQueues,
                            onDismiss = dismissSelector,
                            onOpenCatalog = viewModel::openCatalogFromQuickLaunch,
                            onDefault = { viewModel.launchWithPrintedWaste(null) },
                            onLaunch = {
                                if (isFreeTierRouting) {
                                    viewModel.launchWithPrintedWaste(selectedZone?.routingUrl, selectedZone?.pingMs)
                                } else {
                                    viewModel.launchWithPrintedWaste(null)
                                }
                            },
                            onLaunchRecommended = { viewModel.launchWithPrintedWaste(autoZone?.routingUrl, autoZone?.pingMs) },
                            onUpdateGlobalStream = viewModel::updateStreamSettings,
                            onUpdateGameStream = { transform -> viewModel.updateGameStreamSettings(game.id, transform) },
                            onResetGameStream = { viewModel.resetGameStreamSettings(game.id) },
                            onOpenFullStreamSettings = viewModel::openStreamSettingsFromGameDialog,
                            onUpdateSessionOverride = viewModel::updatePendingOneSessionOverride,
                            onClearSessionOverride = viewModel::clearPendingOneSessionOverride,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    Column(
                        Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UrlImage(
                                game.imageUrl ?: gameTvBannerImageUrl(context, game),
                                Modifier
                                    .width(56.dp)
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                thumbnailSize = 240,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(game.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    stringResource(
                                        if (isFreeTierRouting) R.string.queue_free_tier_routing
                                        else R.string.quick_launch_subtitle,
                                    ),
                                    color = TextMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (state.quickLaunchMode) {
                                TextButton(
                                    onClick = viewModel::openCatalogFromQuickLaunch,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text(
                                        stringResource(R.string.quick_launch_open_catalog),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                        PrintedWasteOptionsColumn(
                            game = game,
                            state = state,
                            zones = sortedZones,
                            selectedZoneId = selectedZoneId,
                            selectedZone = selectedZone,
                            autoZone = autoZone,
                            isFreeTierRouting = isFreeTierRouting,
                            compactLandscape = false,
                            onSelectZone = { selectedZoneId = it },
                            onSelectVariant = viewModel::selectPendingPrintedWasteVariant,
                            onRetry = viewModel::refreshPrintedWasteQueues,
                            onDismiss = dismissSelector,
                            onOpenCatalog = viewModel::openCatalogFromQuickLaunch,
                            onDefault = { viewModel.launchWithPrintedWaste(null) },
                            onLaunch = {
                                if (isFreeTierRouting) {
                                    viewModel.launchWithPrintedWaste(selectedZone?.routingUrl, selectedZone?.pingMs)
                                } else {
                                    viewModel.launchWithPrintedWaste(null)
                                }
                            },
                            onLaunchRecommended = { viewModel.launchWithPrintedWaste(autoZone?.routingUrl, autoZone?.pingMs) },
                            onUpdateGlobalStream = viewModel::updateStreamSettings,
                            onUpdateGameStream = { transform -> viewModel.updateGameStreamSettings(game.id, transform) },
                            onResetGameStream = { viewModel.resetGameStreamSettings(game.id) },
                            onOpenFullStreamSettings = viewModel::openStreamSettingsFromGameDialog,
                            onUpdateSessionOverride = viewModel::updatePendingOneSessionOverride,
                            onClearSessionOverride = viewModel::clearPendingOneSessionOverride,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrintedWasteGameSummary(
    game: GameInfo,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        UrlImage(
            gameTvBannerImageUrl(context, game),
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp)),
            thumbnailSize = 480,
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(game.title, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = TextMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PrintedWasteOptionsColumn(
    game: GameInfo,
    state: OpenNowUiState,
    zones: List<PrintedWasteZoneOption>,
    selectedZoneId: String?,
    selectedZone: PrintedWasteZoneOption?,
    autoZone: PrintedWasteZoneOption?,
    isFreeTierRouting: Boolean,
    compactLandscape: Boolean,
    onSelectZone: (String) -> Unit,
    onSelectVariant: (String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onOpenCatalog: () -> Unit,
    onDefault: () -> Unit,
    onLaunch: () -> Unit,
    onLaunchRecommended: () -> Unit,
    onUpdateGlobalStream: ((StreamSettings) -> StreamSettings) -> Unit,
    onUpdateGameStream: ((StreamSettings) -> StreamSettings) -> Unit,
    onResetGameStream: () -> Unit,
    onOpenFullStreamSettings: () -> Unit,
    onUpdateSessionOverride: ((StreamSettings) -> StreamSettings) -> Unit,
    onClearSessionOverride: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val zoneListState = rememberLazyListState()
    val defaultFocusRequester = remember { FocusRequester() }
    val launchFocusRequester = remember { FocusRequester() }
    val heroLaunchFocusRequester = remember { FocusRequester() }
    val regionsHeaderFocusRequester = remember { FocusRequester() }
    var regionsExpanded by remember { mutableStateOf(false) }
    val launchVariants = remember(game.variants) { launchableGameVariants(game.variants) }
    val selectedVariant = remember(game.variants, game.selectedVariantIndex) {
        game.variants.getOrNull(game.selectedVariantIndex) ?: launchVariants.firstOrNull()
    }
    LaunchedEffect(state.printedWasteLoading, state.printedWasteError, zones.size, isFreeTierRouting) {
        delay(80)
        if (isFreeTierRouting && !state.printedWasteLoading && state.printedWasteError == null && zones.isNotEmpty()) {
            runCatching { heroLaunchFocusRequester.requestFocus() }
        } else {
            runCatching { launchFocusRequester.requestFocus() }
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Single LazyColumn with fill = false eliminates dead vertical space when collapsed
        // while staying smoothly scrollable whenever regions or quick settings expand.
        LazyColumn(
            state = zoneListState,
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.pendingQuickLaunchResolving) {
                item(key = "resolving") {
                    Box(Modifier.fillMaxWidth().heightIn(min = 100.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(stringResource(R.string.quick_launch_resolving), color = TextMuted)
                        }
                    }
                }
            } else if (isFreeTierRouting) {
                if (state.printedWasteLoading) {
                    item(key = "loading") {
                        Box(Modifier.fillMaxWidth().heightIn(min = 110.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Text(stringResource(R.string.queue_checking_queues), color = TextMuted)
                            }
                        }
                    }
                } else if (state.printedWasteError != null) {
                    item(key = "error") {
                        Box(Modifier.fillMaxWidth().heightIn(min = 110.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(state.printedWasteError, color = Color(0xffff9f9f))
                                OutlinedButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text(stringResource(R.string.action_retry))
                                }
                            }
                        }
                    }
                } else {
                    autoZone?.let { recommended ->
                        item(key = "hero") {
                            RecommendedRouteHeroCard(
                                zoneOption = recommended,
                                appLanguage = state.settings.appLanguage,
                                onLaunch = onLaunchRecommended,
                                launchFocusRequester = heroLaunchFocusRequester,
                            )
                        }
                    }
                }
            } else {
                item(key = "active-server") {
                    val activeProvider = state.authSession?.provider ?: state.selectedProvider
                    val regionLabel = if (activeProvider.supportsRegionSelection() && state.settings.stream.region.isNotBlank()) {
                        state.regions.firstOrNull { it.url == state.settings.stream.region }?.name
                            ?: state.settings.stream.region
                    } else {
                        stringResource(R.string.option_auto)
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = PanelAlt,
                    ) {
                        Column(
                            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                stringResource(R.string.quick_launch_active_server),
                                color = TextMuted,
                                style = MaterialTheme.typography.labelSmall,
                            )
                            Text(
                                regionLabel,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (launchVariants.size > 1) {
                item(key = "store-picker") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            stringResource(R.string.quick_launch_store_label),
                            color = TextMuted,
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            launchVariants.forEach { variant ->
                                FilterChip(
                                    selected = selectedVariant?.id == variant.id,
                                    onClick = { onSelectVariant(variant.id) },
                                    label = { Text(gameStoreDisplayName(variant.store), maxLines = 1) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                }
            }

            item(key = "quick-stream") {
                QuickStreamSettingsCard(
                    game = game,
                    state = state,
                    defaultExpanded = false,
                    onUpdateGlobal = onUpdateGlobalStream,
                    onUpdateGame = onUpdateGameStream,
                    onResetGame = onResetGameStream,
                    onOpenFullSettings = onOpenFullStreamSettings,
                    onUpdateSessionOverride = onUpdateSessionOverride,
                    onClearSessionOverride = onClearSessionOverride,
                )
            }

            if (isFreeTierRouting && !state.printedWasteLoading && state.printedWasteError == null && zones.isNotEmpty()) {
                item(key = "regions-header") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { regionsExpanded = !regionsExpanded }
                            .focusRequester(regionsHeaderFocusRequester)
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            stringResource(R.string.queue_other_regions),
                            color = TextMuted,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${zones.size}",
                            color = TextMuted,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Icon(
                            imageVector = if (regionsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = stringResource(
                                if (regionsExpanded) R.string.action_collapse else R.string.action_expand,
                            ),
                            tint = TextMuted,
                        )
                    }
                }
                if (regionsExpanded) {
                    items(zones, key = { it.zoneId }, contentType = { "printed_waste_zone" }) { zoneOption ->
                        val isCurrent = zoneOption.zoneId == selectedZoneId
                        PrintedWasteZoneRow(
                            zoneOption = zoneOption,
                            appLanguage = state.settings.appLanguage,
                            selected = isCurrent,
                            onClick = { onSelectZone(zoneOption.zoneId) },
                        )
                    }
                }
            }
        }

        if (compactLandscape && state.quickLaunchMode) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onOpenCatalog, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.quick_launch_open_catalog), maxLines = 1)
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel), maxLines = 1)
            }
            if (isFreeTierRouting) {
                OutlinedButton(
                    onClick = onDefault,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .focusRequester(defaultFocusRequester),
                ) {
                    Text(stringResource(R.string.osd_default), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Button(
                onClick = onLaunch,
                enabled = !state.pendingQuickLaunchResolving && (!isFreeTierRouting || (!state.printedWasteLoading && selectedZone != null)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .focusRequester(launchFocusRequester)
                    .focusProperties { if (isFreeTierRouting && !regionsExpanded) up = regionsHeaderFocusRequester },
            ) {
                Text(
                    stringResource(if (isFreeTierRouting) R.string.osd_launch else R.string.quick_launch_play_now),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun RecommendedRouteHeroCard(
    zoneOption: PrintedWasteZoneOption,
    appLanguage: String,
    onLaunch: () -> Unit,
    launchFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    // Compact row instead of the big hero card: keeps badge, route name,
    // ping + bars, wait/queue line and a small Launch button, so the other
    // servers below stay visible without scrolling.
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xff0d1626),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Text(
                            stringResource(R.string.queue_recommended),
                            Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        zoneOption.zoneId,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                serverLocationLabel(zoneOption.zoneId, appLanguage)?.let { location ->
                    Text(
                        location,
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PingSignalBars(zoneOption.pingMs)
                    Text(
                        zoneOption.pingMs?.let { "$it ms" } ?: "--",
                        color = zoneOption.pingMs?.let(::pingColor) ?: TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        stringResource(R.string.queue_hero_queue_count, zoneOption.zone.QueuePosition),
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Button(
                onClick = onLaunch,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .focusRequester(launchFocusRequester),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
            ) {
                Text(
                    stringResource(R.string.osd_launch),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PingSignalBars(pingMs: Long?, modifier: Modifier = Modifier) {
    val filled = when {
        pingMs == null -> 0
        pingMs <= 60L -> 4
        pingMs <= 120L -> 3
        pingMs <= 180L -> 2
        else -> 1
    }
    val color = pingMs?.let(::pingColor) ?: TextMuted
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        repeat(4) { i ->
            Box(
                Modifier
                    .width(4.dp)
                    .height((6 + i * 5).dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(if (i < filled) color else Color.White.copy(alpha = 0.16f))
            )
        }
    }
}

@Composable
private fun PrintedWasteZoneRow(
    zoneOption: PrintedWasteZoneOption,
    appLanguage: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val zone = zoneOption.zone
    var rowFocused by remember { mutableStateOf(false) }
    val pingLabel = stringResource(R.string.queue_metric_ping)
    val aheadLabel = stringResource(R.string.queue_metric_ahead)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { rowFocused = it.isFocused }
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = when {
            rowFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            else -> PanelAlt
        },
        tonalElevation = if (selected) 2.dp else 0.dp,
        border = when {
            rowFocused -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            selected -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            else -> null
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val compact = maxWidth < 520.dp
            if (compact) {
                Column(
                    Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(zoneOption.zoneId, fontWeight = FontWeight.Bold, color = if (selected) MaterialTheme.colorScheme.primary else TextPrimary)
                            Text(
                                serverLocationLabel(zoneOption.zoneId, appLanguage) ?: regionLabel(zone.Region),
                                color = TextMuted,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (selected) {
                            Text(stringResource(R.string.osd_selected), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QueueMetricPill(pingLabel, zoneOption.pingMs?.let { "$it ms" } ?: "--", zoneOption.pingMs?.let(::pingColor) ?: TextMuted)
                        QueueMetricPill(aheadLabel, zone.QueuePosition.toString(), queueColor(zone.QueuePosition))
                    }
                }
            } else {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(zoneOption.zoneId, fontWeight = FontWeight.Bold, color = if (selected) MaterialTheme.colorScheme.primary else TextPrimary)
                        Text(
                            serverLocationLabel(zoneOption.zoneId, appLanguage) ?: regionLabel(zone.Region),
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    QueueMetricPill(pingLabel, zoneOption.pingMs?.let { "$it ms" } ?: "--", zoneOption.pingMs?.let(::pingColor) ?: TextMuted)
                    QueueMetricPill(aheadLabel, zone.QueuePosition.toString(), queueColor(zone.QueuePosition))
                }
            }
        }
    }
}

@Composable
private fun QueueMetricPill(
    label: String,
    value: String,
    valueColor: Color = TextPrimary,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.Black.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
    ) {
        Column(
            Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, color = TextMuted, style = MaterialTheme.typography.labelSmall)
            Text(value, color = valueColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
        }
    }
}

private fun isStandardPrintedWasteZone(zoneId: String): Boolean =
    zoneId.startsWith("NP-") && !zoneId.startsWith("NPA-")

private data class PrintedWasteZoneOption(
    val zoneId: String,
    val zone: PrintedWasteZone,
    val routingUrl: String,
    val pingMs: Long?,
)

private fun recommendedPrintedWasteZone(zones: List<PrintedWasteZoneOption>): PrintedWasteZoneOption? {
    if (zones.isEmpty()) return null
    val pool = zones.filter { it.pingMs != null }.ifEmpty { zones }
    val maxPing = pool.mapNotNull { it.pingMs }.maxOrNull()?.coerceAtLeast(1) ?: 1
    val maxQueue = pool.maxOfOrNull { it.zone.QueuePosition }?.coerceAtLeast(1) ?: 1
    return pool.minWithOrNull(
        compareBy<PrintedWasteZoneOption> { printedWasteScore(it, maxPing, maxQueue) }
            .thenBy { it.pingMs ?: Long.MAX_VALUE }
            .thenBy { it.zone.QueuePosition },
    )
}

private fun printedWasteScore(zone: PrintedWasteZoneOption, maxPing: Long, maxQueue: Int): Double {
    val pingScore = ((zone.pingMs ?: maxPing).toDouble() / maxPing.toDouble()) * 0.75
    val queueScore = (zone.zone.QueuePosition.toDouble() / maxQueue.toDouble()) * 0.25
    return pingScore + queueScore
}

private fun printedWasteZoneUrl(zoneId: String): String =
    "https://${zoneId.lowercase()}.cloudmatchbeta.nvidiagrid.net/"

private fun queueColor(queue: Int): Color = when {
    queue <= 5 -> Green
    queue <= 20 -> Color(0xffc7ef6b)
    queue <= 45 -> Color(0xffffc95a)
    else -> Color(0xffff8d8d)
}

private fun pingColor(pingMs: Long): Color = when {
    pingMs <= 60L -> Green
    pingMs <= 120L -> Color(0xffc7ef6b)
    pingMs <= 180L -> Color(0xffffc95a)
    else -> Color(0xffff8d8d)
}

private fun regionLabel(region: String): String = when (region) {
    "US" -> "North America"
    "CA" -> "Canada"
    "EU" -> "Europe"
    "JP" -> "Japan"
    "KR" -> "South Korea"
    "THAI" -> "Southeast Asia"
    "MY" -> "Malaysia"
    else -> region
}

@Composable
private fun ProviderPicker(providers: List<LoginProvider>, selected: LoginProvider, onSelect: (LoginProvider) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) { Text(selected.displayName) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            providers.forEach { provider ->
                DropdownMenuItem(
                    text = { Text(provider.displayName) },
                    onClick = {
                        expanded = false
                        onSelect(provider)
                    },
                )
            }
        }
    }
}

private sealed interface UrlImageState {
    data object Empty : UrlImageState
    data object Loading : UrlImageState
    data object Failed : UrlImageState
    data object Loaded : UrlImageState
}

private fun imageDataForSource(source: String): Any? {
    val key = source.trim()
    if (key.isBlank()) return null
    val uri = runCatching { Uri.parse(key) }.getOrNull() ?: return null
    val scheme = uri.scheme.orEmpty().lowercase(Locale.US)
    return when {
        scheme == "http" || scheme == "https" -> key
        scheme == "content" || scheme == "android.resource" || scheme == "file" -> uri
        scheme.isBlank() && key.startsWith("/") -> File(key)
        else -> uri
    }
}

@Composable
internal fun UrlImage(
    url: String?,
    modifier: Modifier = Modifier,
    fallbackUrl: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    // When set, decodes the image as a thumbnail of at most this many px per
    // side instead of full-res. Use for small cards/grids so scrolling stays
    // smooth — full-res decode + huge texture upload is the main scroll cost.
    thumbnailSize: Int? = null,
) {
    val source = url?.trim().orEmpty()
    val fallbackSource = fallbackUrl?.trim()?.takeIf { it.isNotBlank() && it != source }
    var activeSource by remember(source, fallbackSource) {
        mutableStateOf(source.takeIf { it.isNotBlank() } ?: fallbackSource)
    }
    var imageState by remember(source, fallbackSource) {
        mutableStateOf(if (activeSource == null) UrlImageState.Empty else UrlImageState.Loading)
    }
    val imageData = remember(activeSource) { activeSource?.let(::imageDataForSource) }
    val context = LocalContext.current
    // Build a sized Coil request once per source so list/grid cards decode a
    // small bitmap instead of the full-res original.
    val request = remember(imageData, thumbnailSize) {
        if (thumbnailSize != null && imageData != null) {
            ImageRequest.Builder(context)
                .data(imageData)
                .size(thumbnailSize)
                .build()
        } else {
            imageData
        }
    }
    LaunchedEffect(activeSource, imageData, fallbackSource, source) {
        if (activeSource == null) {
            imageState = UrlImageState.Empty
        } else if (imageData == null) {
            if (activeSource == source && fallbackSource != null) {
                activeSource = fallbackSource
                imageState = UrlImageState.Loading
            } else {
                imageState = UrlImageState.Failed
            }
        }
    }
    Box(modifier.background(OpenNowPalette.ImagePlaceholder), contentAlignment = Alignment.Center) {
        if (imageData != null) {
            key(activeSource) {
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = contentScale,
                    onLoading = { imageState = UrlImageState.Loading },
                    onSuccess = { imageState = UrlImageState.Loaded },
                    onError = {
                        if (activeSource == source && fallbackSource != null) {
                            activeSource = fallbackSource
                            imageState = UrlImageState.Loading
                        } else {
                            imageState = UrlImageState.Failed
                        }
                    },
                )
            }
        }
        when (imageState) {
            UrlImageState.Loading -> LoadingShimmer(Modifier.fillMaxSize())
            UrlImageState.Loaded -> Unit
            UrlImageState.Empty,
            UrlImageState.Failed,
            -> OpenNowMark(42.dp)
        }
    }
}

@Composable
private fun LoadingShimmer(modifier: Modifier = Modifier) {
    // Use the shared shimmer offset from GameGridSkeleton if available; fall back to a
    // local animation only when LoadingShimmer is used outside a GameGridSkeleton context.
    // Using nullable avoids treating 0f (a valid animation start value) as "not provided".
    val reduceMotion = LocalReduceMotion.current
    val sharedPulse = LocalTvLoadingPulse.current
    val localPulse = if (!reduceMotion && LocalTvLoadingProfile.current && sharedPulse == null) {
        val transition = rememberInfiniteTransition(label = "loading-pulse-local")
        val pulse = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "loading-pulse-local",
        )
        pulse
    } else {
        null
    }
    val pulse = sharedPulse ?: localPulse
    // Same rule as the shared driver above: no perpetual sweep under reduced motion.
    val shimmer = LocalShimmerOffset.current ?: if (pulse == null && !reduceMotion) run {
        val transition = rememberInfiniteTransition(label = "shimmer-local")
        val localOffset = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = SHIMMER_CYCLE_DURATION_MS, easing = LinearEasing),
            ),
            label = "shimmer-offset-local",
        )
        localOffset
    } else null
    val baseColor = OpenNowPalette.ShimmerBase
    val highlightColor1 = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f)
    val highlightColor2 = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)

    Spacer(
        modifier = modifier
            .background(baseColor)
            .drawBehind {
                if (pulse != null) {
                    drawRect(highlightColor1.copy(alpha = 0.08f + pulse.value * 0.18f))
                } else {
                    val width = size.width
                    val height = size.height
                    // Keep the highlight narrow and move it fully beyond both edges. The
                    // repeat seam then joins two identical base-color frames instead of
                    // visibly snapping a full-card gradient back to the beginning.
                    val bandWidth = (width * 0.52f).coerceAtLeast(1f)
                    val bandCenter = -2f * bandWidth + (shimmer?.value ?: 0f) * (width + 4f * bandWidth)
                    val brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            highlightColor1,
                            highlightColor2,
                            highlightColor1,
                            Color.Transparent,
                        ),
                        start = Offset(bandCenter - bandWidth, -height),
                        end = Offset(bandCenter + bandWidth, height * 2f),
                    )
                    drawRect(brush)
                }
            }
    )
}

@Composable
private fun OpenNowMark(size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.opennow_logo_mark),
        contentDescription = "NanaPlay",
        modifier = modifier
            .width(size * 1.85f)
            .height(size),
        contentScale = ContentScale.Fit,
    )
}

@Composable
private fun OpenNowAppIcon(size: androidx.compose.ui.unit.Dp) {
    Image(
        painter = painterResource(R.drawable.opennow_icon),
        contentDescription = "NanaPlay",
        modifier = Modifier.size(size),
        contentScale = ContentScale.Fit,
    )
}

internal val ColorQuality.label: String
    get() = when (this) {
        ColorQuality.EightBit420 -> "8-bit 4:2:0"
        ColorQuality.EightBit444 -> "8-bit 4:4:4"
        ColorQuality.TenBit420 -> "10-bit 4:2:0"
        ColorQuality.TenBit444 -> "10-bit 4:4:4"
    }

private val GameCardOverlayGradient = Brush.verticalGradient(
    colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.95f))
)

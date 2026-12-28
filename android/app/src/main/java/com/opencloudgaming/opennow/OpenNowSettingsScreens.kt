package com.opencloudgaming.opennow
import com.papahchan.nanaplay.R

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Monitor
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import com.opencloudgaming.opennow.ui.theme.OpenNowPalette
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

// Aliases onto the shared token layer — these used to be a byte-for-byte copy of the palette in
// OpenNowScreens.kt, which meant any colour change had to be made twice or the two would drift.
internal val SettingsBackground = OpenNowPalette.Background
internal val SettingsPanel = OpenNowPalette.Panel
internal val SettingsPanelAlt = OpenNowPalette.PanelAlt
internal val SettingsText = OpenNowPalette.TextPrimary
internal val SettingsTextMuted = OpenNowPalette.TextMuted
internal const val DONATE_URL = "https://sociabuzz.com/papahchan/tribe"
internal val PHONE_NAV_RAIL_MAX_SMALLEST_WIDTH = 600.dp
internal val APP_NAV_RAIL_WIDTH = 80.dp
internal const val PHONE_ULTRAWIDE_MIN_STREAM_ASPECT = 2.2f
internal const val PHONE_ULTRAWIDE_MIN_VIEWPORT_ASPECT = 2.0f
internal const val CATALOG_BACKGROUND_IMAGE_FILE_PREFIX = "catalog_background_image"
internal val LocalSettingsControllerNavigationEnabled = androidx.compose.runtime.staticCompositionLocalOf { false }

internal data class SettingsChoiceOption(val value: String, val label: String)
internal data class ChoiceMenuOption(
    val value: String,
    val label: String,
    val enabled: Boolean = true,
    val badge: String? = null,
)

internal enum class SearchTarget {
    Store,
    Library,
    Settings,
}

/**
 * Titles and summaries are string resources rather than hardcoded English constants, so the twelve
 * locales already maintained under the repo-root `locales` directory have somewhere to land.
 *
 * Icons come from `material-icons-extended` (already a dependency) so each category gets a distinct
 * one. The previous set reused `ic_tab_store` for both Interface and Account, `ic_tab_settings` for
 * both General and About, and a magnifying glass for Advanced.
 */
private enum class SettingsCategory(
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
    val icon: ImageVector,
) {
    General(R.string.settings_category_general, R.string.settings_category_general_summary, Icons.Outlined.Tune),
    Stream(R.string.settings_category_stream, R.string.settings_category_stream_summary, Icons.Outlined.Monitor),
    Input(R.string.settings_category_input, R.string.settings_category_input_summary, Icons.Outlined.SportsEsports),
    Interface(R.string.settings_category_interface, R.string.settings_category_interface_summary, Icons.Outlined.Palette),
    Account(R.string.settings_category_account, R.string.settings_category_account_summary, Icons.Outlined.Person),
    TestNetwork(R.string.settings_test_network, R.string.settings_test_network_summary, Icons.Outlined.Speed),
    Advanced(R.string.settings_category_advanced, R.string.settings_category_advanced_summary, Icons.Outlined.Science),
    About(R.string.settings_category_about, R.string.settings_category_about_summary, Icons.Outlined.Info),
}

internal data class LauncherBadge(
    val iconRes: Int,
    val name: String,
    val background: Color,
    val foreground: Color = SettingsText,
)

private val keyboardLayoutOptions = listOf(
    SettingsChoiceOption("en-US", "English (US)"),
    SettingsChoiceOption("en-GB", "English (UK)"),
    SettingsChoiceOption("tr-TR", "Turkish Q"),
    SettingsChoiceOption("de-DE", "German"),
    SettingsChoiceOption("fr-FR", "French"),
    SettingsChoiceOption("es-ES", "Spanish"),
    SettingsChoiceOption("es-MX", "Spanish (Latin America)"),
    SettingsChoiceOption("it-IT", "Italian"),
    SettingsChoiceOption("pt-PT", "Portuguese (Portugal)"),
    SettingsChoiceOption("pt-BR", "Portuguese (Brazil)"),
    SettingsChoiceOption("pl-PL", "Polish"),
    SettingsChoiceOption("ru-RU", "Russian"),
    SettingsChoiceOption("ja-JP", "Japanese"),
    SettingsChoiceOption("ko-KR", "Korean"),
    SettingsChoiceOption("zh-CN", "Chinese (Simplified)"),
    SettingsChoiceOption("zh-TW", "Chinese (Traditional)"),
)

/** App interface language options. Labels stay in their own language by convention. */
private val appLanguageOptions = listOf(
    SettingsChoiceOption(AppLocale.LANGUAGE_ENGLISH, "English"),
    SettingsChoiceOption(AppLocale.LANGUAGE_INDONESIAN, "Bahasa Indonesia"),
)

private val gameLanguageOptions = listOf(
    SettingsChoiceOption("en_US", "English (US)"),
    SettingsChoiceOption("en_GB", "English (UK)"),
    SettingsChoiceOption("de_DE", "Deutsch"),
    SettingsChoiceOption("fr_FR", "Francais"),
    SettingsChoiceOption("es_ES", "Espanol (ES)"),
    SettingsChoiceOption("es_MX", "Espanol (MX)"),
    SettingsChoiceOption("it_IT", "Italiano"),
    SettingsChoiceOption("pt_PT", "Portugues (PT)"),
    SettingsChoiceOption("pt_BR", "Portugues (BR)"),
    SettingsChoiceOption("ru_RU", "Russian"),
    SettingsChoiceOption("pl_PL", "Polish"),
    SettingsChoiceOption("tr_TR", "Turkish"),
    SettingsChoiceOption("ar_SA", "Arabic"),
    SettingsChoiceOption("ja_JP", "Japanese"),
    SettingsChoiceOption("ko_KR", "Korean"),
    SettingsChoiceOption("zh_CN", "Chinese (Simplified)"),
    SettingsChoiceOption("zh_TW", "Chinese (Traditional)"),
    SettingsChoiceOption("th_TH", "Thai"),
    SettingsChoiceOption("vi_VN", "Vietnamese"),
    SettingsChoiceOption("id_ID", "Indonesian"),
    SettingsChoiceOption("cs_CZ", "Czech"),
    SettingsChoiceOption("el_GR", "Greek"),
    SettingsChoiceOption("hu_HU", "Hungarian"),
    SettingsChoiceOption("ro_RO", "Romanian"),
    SettingsChoiceOption("uk_UA", "Ukrainian"),
    SettingsChoiceOption("nl_NL", "Dutch"),
    SettingsChoiceOption("sv_SE", "Swedish"),
    SettingsChoiceOption("da_DK", "Danish"),
    SettingsChoiceOption("fi_FI", "Finnish"),
    SettingsChoiceOption("no_NO", "Norwegian"),
)

@Composable
internal fun SettingsScreen(
    state: OpenNowUiState,
    viewModel: OpenNowViewModel,
    tvProfile: Boolean,
    searchRequested: Boolean,
    searchQuery: String,
    backRequestToken: Int,
    onSearchQueryChange: (String) -> Unit,
    onDetailRouteChange: (Boolean) -> Unit,
) {
    var showSessionProxyWarning by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    val scrollState = rememberScrollState()
    val searchFocusRequester = remember { FocusRequester() }
    val detailFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val physicalControllerConnected = rememberPhysicalControllerConnected(enabled = !tvProfile)
    val controllerNavigationEnabled = tvProfile || physicalControllerConnected
    val showSearch = searchRequested || searchQuery.isNotBlank()
    val categories = remember { settingsCategories() }
    LaunchedEffect(searchRequested) {
        if (searchRequested) {
            delay(90)
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }
    LaunchedEffect(categories) {
        if (selectedCategory != null && selectedCategory !in settingsDetailCategories()) {
            selectedCategory = null
        }
    }
    LaunchedEffect(state.settingsRouteTarget) {
        val routeTarget = state.settingsRouteTarget ?: return@LaunchedEffect
        val routeCategory = when (routeTarget) {
            SettingsRouteTarget.General -> SettingsCategory.General
            SettingsRouteTarget.Stream -> SettingsCategory.Stream
        }
        if (selectedCategory != routeCategory || searchQuery.isNotBlank()) {
            onSearchQueryChange("")
            selectedCategory = routeCategory
        }
        viewModel.consumeSettingsRouteTarget(routeTarget)
    }
    BackHandler(enabled = selectedCategory != null) {
        if (selectedCategory == SettingsCategory.Stream && state.settingsReturnGame != null) {
            viewModel.returnFromStreamSettingsToGameDialog()
        } else {
            selectedCategory = null
        }
    }
    LaunchedEffect(selectedCategory, controllerNavigationEnabled) {
        val detailOpen = selectedCategory != null
        onDetailRouteChange(detailOpen)
        if (detailOpen && controllerNavigationEnabled) {
            delay(90)
            runCatching { detailFocusRequester.requestFocus() }
        }
        if (tvProfile) {
            // Focus can scroll the first control into view while AnimatedContent is
            // still measuring the new route. Reset afterward so every TV detail
            // page opens with its header and remote Back hint fully visible.
            delay(30)
            scrollState.scrollTo(0)
        }
    }
    LaunchedEffect(backRequestToken) {
        if (backRequestToken > 0 && selectedCategory != null) {
            selectedCategory = null
        }
    }
    DisposableEffect(Unit) {
        onDispose { onDetailRouteChange(false) }
    }
    CompositionLocalProvider(LocalSettingsControllerNavigationEnabled provides controllerNavigationEnabled) {
        if (showSessionProxyWarning) {
            SessionProxyWarningDialog(
                onCancel = { showSessionProxyWarning = false },
                onEnable = {
                    viewModel.updateStreamSettings { s -> s.copy(sessionProxyEnabled = true) }
                    showSessionProxyWarning = false
                },
            )
        }
        if (tvProfile) {
            SwipeToRefreshContainer(
                refreshing = state.settingsRefreshing,
                onRefresh = viewModel::refreshSettings,
                modifier = Modifier.fillMaxSize(),
                enabled = false,
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(SettingsBackground)
                        .onPreviewKeyEvent { handleVerticalDpadFocusMove(it, focusManager) }
                        .verticalScroll(scrollState)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    AnimatedVisibility(visible = showSearch) {
                        NativeSearchField(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange,
                            placeholder = stringResource(R.string.search_settings),
                            focusRequester = searchFocusRequester,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    AnimatedContent(targetState = selectedCategory, label = "settings-route") { category ->
                        SettingsBody(
                            state = state,
                            viewModel = viewModel,
                            tvProfile = tvProfile,
                            physicalControllerConnected = physicalControllerConnected,
                            searchQuery = searchQuery,
                            selectedCategory = category,
                            categories = categories,
                            detailFocusRequester = detailFocusRequester,
                            onSelectCategory = { selectedCategory = it },
                            onBack = {
                                if (selectedCategory == SettingsCategory.Stream && state.settingsReturnGame != null) {
                                    viewModel.returnFromStreamSettingsToGameDialog()
                                } else {
                                    selectedCategory = null
                                }
                            },
                            showSessionProxyWarning = { showSessionProxyWarning = true },
                        )
                    }
                }
            }
        } else {
            SwipeToRefreshContainer(
                refreshing = state.settingsRefreshing,
                onRefresh = viewModel::refreshSettings,
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(
                    Modifier
                        .fillMaxSize()
                        .background(SettingsBackground),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        AnimatedVisibility(visible = showSearch) {
                            NativeSearchField(
                                query = searchQuery,
                                onQueryChange = onSearchQueryChange,
                                placeholder = stringResource(R.string.search_settings),
                                focusRequester = searchFocusRequester,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    item {
                        AnimatedContent(targetState = selectedCategory, label = "settings-route") { category ->
                            SettingsBody(
                                state = state,
                                viewModel = viewModel,
                                tvProfile = tvProfile,
                                physicalControllerConnected = physicalControllerConnected,
                                searchQuery = searchQuery,
                                selectedCategory = category,
                                categories = categories,
                                detailFocusRequester = detailFocusRequester,
                                onSelectCategory = { selectedCategory = it },
                                onBack = {
                                    if (selectedCategory == SettingsCategory.Stream && state.settingsReturnGame != null) {
                                        viewModel.returnFromStreamSettingsToGameDialog()
                                    } else {
                                        selectedCategory = null
                                    }
                                },
                                showSessionProxyWarning = { showSessionProxyWarning = true },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsBody(
    state: OpenNowUiState,
    viewModel: OpenNowViewModel,
    tvProfile: Boolean,
    physicalControllerConnected: Boolean,
    searchQuery: String,
    selectedCategory: SettingsCategory?,
    categories: List<SettingsCategory>,
    detailFocusRequester: FocusRequester,
    onSelectCategory: (SettingsCategory) -> Unit,
    onBack: () -> Unit,
    showSessionProxyWarning: () -> Unit,
) {
    when {
        searchQuery.isNotBlank() -> {
            SettingsContent(
                state = state,
                viewModel = viewModel,
                searchQuery = searchQuery,
                selectedCategory = null,
                onSelectCategory = onSelectCategory,
                showSessionProxyWarning = showSessionProxyWarning,
            )
        }
        selectedCategory == null -> {
            SettingsCategoryLanding(
                state = state,
                viewModel = viewModel,
                categories = categories,
                onSelectCategory = onSelectCategory,
            )
        }
        else -> {
            Column(
                Modifier
                    .fillMaxWidth()
                    .lockedFocusGroup(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SettingsDetailHeader(
                    category = selectedCategory,
                    tvProfile = tvProfile,
                    physicalControllerConnected = physicalControllerConnected,
                    onBack = onBack,
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .focusRequester(detailFocusRequester)
                        .focusGroup(),
                ) {
                    SettingsContent(
                        state = state,
                        viewModel = viewModel,
                        searchQuery = searchQuery,
                        selectedCategory = selectedCategory,
                        onSelectCategory = onSelectCategory,
                        showSessionProxyWarning = showSessionProxyWarning,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsContent(
    state: OpenNowUiState,
    viewModel: OpenNowViewModel,
    searchQuery: String,
    selectedCategory: SettingsCategory?,
    onSelectCategory: (SettingsCategory) -> Unit,
    showSessionProxyWarning: () -> Unit,
) {
    val settings = state.settings
    val context = LocalContext.current
    val deviceHasBattery = rememberDeviceHasBattery()
    var isPerformanceWarningDismissed by rememberSaveable { mutableStateOf(false) }
    var pendingMicrophoneMode by remember { mutableStateOf<MicrophoneMode?>(null) }
    val microphonePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val requestedMode = pendingMicrophoneMode
        pendingMicrophoneMode = null
        if (granted && requestedMode != null) {
            viewModel.updateStreamSettings { stream ->
                stream.copy(microphoneMode = requestedMode)
            }
        } else if (!granted) {
            Toast.makeText(
                context,
                context.getString(R.string.settings_microphone_permission_denied),
                Toast.LENGTH_LONG,
            ).show()
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    CategorySettingsSection(selectedCategory, SettingsCategory.General, searchQuery, stringResource(R.string.settings_app_language), "language", "bahasa", "app language", "locale", "indonesia", "english") {
                val activity = context as? Activity
                ChoiceOptionRow(
                    label = stringResource(R.string.settings_app_language),
                    options = appLanguageOptions,
                    selectedValue = AppLocale.getAppLanguage(settings),
                ) { language ->
                    if (language == AppLocale.getAppLanguage(settings)) return@ChoiceOptionRow
                    viewModel.updateSettings(settings.copy(appLanguage = language))
                    // F-04: set in-memory first so recreate() doesn't race the disk write.
                    AppLocale.pendingLanguage = language
                    // Recreate so every resource (including the settings list
                    // itself) reloads with the new locale.
                    activity?.recreate()
                }
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.General, searchQuery, stringResource(R.string.settings_app_updates), "update", "updates", "disable update checking", "checking", "check", "download", "install", "apk") {
                if (state.androidUpdate.apkUpdatesAllowed) {
                    SettingSwitch(stringResource(R.string.settings_disable_update_checking), !settings.autoCheckForUpdates) { disabled ->
                        viewModel.updateSettings(settings.copy(autoCheckForUpdates = !disabled))
                    }
                }
                AndroidUpdatePanel(state = state, viewModel = viewModel)
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.General, searchQuery, stringResource(R.string.settings_nerd_mode), "advanced", "advanced options", "nerd", "experimental", "diagnostics", "catalog", "cave", "background", "wallpaper", "image", "custom") {
                AdvancedOptionsSettings(settings = settings, viewModel = viewModel)
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.General, searchQuery, "Privacy", "privacy", "analytics", "telemetry", "posthog", "usage", "tracking", "opt out") {
                SettingSwitch(stringResource(R.string.settings_share_usage_analytics), settings.analyticsSharingEnabled) { enabled ->
                    viewModel.updateSettings(
                        settings.copy(
                            analyticsConsentAsked = true,
                            analyticsOptOut = !enabled,
                        ),
                    )
                }
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Stream, searchQuery, stringResource(R.string.settings_section_stream), "stream", "preset", "data saver", "low", "medium", "high", "custom", "resolution", "aspect ratio", "fps", "bitrate", "codec", "color", "hdr", "sharpening", "region", "session proxy", "proxy", "reconnect", "persistent reconnect", "poor network", "native streamer", "low latency", "native decoder", "decoder") {
                val fallbackMembershipTier = state.authSession?.user?.membershipTier
                ChoiceMenuRow(
                    label = stringResource(R.string.settings_stream_preset),
                    options = StreamPreset.entries.map { preset ->
                        ChoiceMenuOption(
                            value = preset.name,
                            label = streamPresetLabel(preset),
                        )
                    },
                    selectedLabel = streamPresetLabel(settings.streamPreset),
                ) { value ->
                    viewModel.applyStreamPreset(StreamPreset.valueOf(value))
                }
                val performanceWarningReasons = settings.stream.lowPowerPerformanceWarningReasons(state.codecReport)
                if (performanceWarningReasons.isNotEmpty() && !isPerformanceWarningDismissed) {
                    LowPowerStreamWarning(
                        reasons = performanceWarningReasons,
                        onDismiss = { isPerformanceWarningDismissed = true },
                    )
                }
                val resolutionChoices = streamResolutionChoicesForAspect(settings.stream.aspectRatio).ifEmpty {
                    streamResolutionChoicesForAspect("16:9")
                }
                val selectedResolution = normalizeStreamResolutionForAspectAndPlan(
                    settings.stream.resolution,
                    settings.stream.aspectRatio,
                    state.subscriptionInfo,
                    fallbackMembershipTier,
                )
                ChoiceMenuRow(
                    label = stringResource(R.string.settings_resolution),
                    options = resolutionChoices.map { choice ->
                        val available = choice.isAvailableFor(state.subscriptionInfo, fallbackMembershipTier)
                        ChoiceMenuOption(
                            value = choice.value,
                            label = choice.label,
                            enabled = available,
                            badge = if (available) null else choice.requiredPlanLabel,
                        )
                    },
                    selectedLabel = resolutionChoices.firstOrNull { it.value == selectedResolution }?.label ?: selectedResolution,
                ) {
                    viewModel.updateStreamSettings { s -> s.copy(resolution = it) }
                }
                ChoiceMenuRow(
                    label = stringResource(R.string.settings_aspect_ratio),
                    options = streamAspectRatioOptions().map { aspectRatio ->
                        val choices = streamResolutionChoicesForAspect(aspectRatio)
                        val available = choices.any { it.isAvailableFor(state.subscriptionInfo, fallbackMembershipTier) }
                        ChoiceMenuOption(
                            value = aspectRatio,
                            label = aspectRatio,
                            enabled = available,
                            badge = if (available) null else choices.firstNotNullOfOrNull { it.requiredPlanLabel },
                        )
                    },
                    selectedLabel = settings.stream.aspectRatio,
                ) {
                    viewModel.updateStreamSettings { s ->
                        s.copy(
                            aspectRatio = it,
                            resolution = normalizeStreamResolutionForAspectAndPlan(
                                s.resolution,
                                it,
                                state.subscriptionInfo,
                                fallbackMembershipTier,
                            ),
                        )
                    }
                }
                SettingSwitch(stringResource(R.string.settings_stretch_stream_to_fit), settings.stretchStreamToFit) { enabled ->
                    viewModel.updateSettings(
                        settings.copy(
                            legacyCropStreamToFill = false,
                            stretchStreamToFit = enabled,
                        ),
                    )
                }
                val maxFps = maxStreamFpsFor(state.subscriptionInfo, fallbackMembershipTier)
                NumberSlider(stringResource(R.string.settings_fps), settings.stream.fps.coerceAtMost(maxFps).toFloat(), 30f, maxFps.toFloat(), 30f, unit = "FPS") {
                    val fps = it.roundToInt().coerceIn(30, maxFps)
                    viewModel.updateStreamSettings { s -> s.copy(fps = fps) }
                }
                NumberSlider(
                    label = stringResource(R.string.settings_bitrate),
                    value = settings.stream.maxBitrateMbps.toFloat(),
                    min = 1f,
                    max = 150f,
                    step = 1f,
                    descriptionProvider = { mbps ->
                        "Est. data usage: %.1f GB/hour".format((mbps * 3600f) / (8f * 1000f))
                    }
                ) {
                    viewModel.updateStreamSettings { s -> s.copy(maxBitrateMbps = it.roundToInt()) }
                }
                val comingSoonLabel = stringResource(R.string.option_coming_soon)
                val unavailableLabel = "Unavailable"
                val h264H265OnlyLabel = stringResource(R.string.settings_av1_ten_bit_badge)
                val settingsAvailableStream = settings.stream.withAndroidSettingsAvailability()
                val effectiveCodec = settingsAvailableStream.adjustedForDevice(state.codecReport).codec
                ChoiceMenuRow(
                    label = stringResource(R.string.settings_codec),
                    options = VideoCodec.entries.map { codec ->
                        val launchUsable = state.codecReport
                            ?.capabilities
                            ?.firstOrNull { it.codec == codec }
                            ?.streamingDecoderUsableForLaunch()
                            ?: true
                        val settingsAvailable = codec.availableForAndroidSettings()
                        val available = settingsAvailable && launchUsable
                        ChoiceMenuOption(
                            value = codec.name,
                            label = codec.name,
                            enabled = available,
                            badge = when {
                                available -> null
                                !settingsAvailable -> comingSoonLabel
                                else -> unavailableLabel
                            },
                        )
                    },
                    selectedLabel = if (effectiveCodec == settings.stream.codec) {
                        settings.stream.codec.name
                    } else {
                        "${settings.stream.codec.name} -> ${effectiveCodec.name}"
                    },
                ) { value ->
                    val selectedCodec = VideoCodec.valueOf(value)
                    val downgradedTenBit = selectedCodec == VideoCodec.AV1 &&
                        settings.stream.usesTenBitStreamProfile()
                    viewModel.updateStreamSettings { s ->
                        s.copy(codec = selectedCodec).withCodecColorCompatibility()
                    }
                    if (downgradedTenBit) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.settings_av1_ten_bit_downgraded),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
                val effectiveColorQuality = settingsAvailableStream.withCodecColorCompatibility().colorQuality
                ChoiceMenuRow(
                    label = stringResource(R.string.settings_color),
                    options = ColorQuality.entries.map { quality ->
                        val available = quality.availableForCodec(settingsAvailableStream.codec)
                        ChoiceMenuOption(
                            value = quality.name,
                            label = quality.label,
                            enabled = available,
                            badge = when {
                                available -> null
                                settingsAvailableStream.codec == VideoCodec.AV1 && quality == ColorQuality.TenBit420 -> h264H265OnlyLabel
                                else -> comingSoonLabel
                            },
                        )
                    },
                    selectedLabel = if (effectiveColorQuality == settings.stream.colorQuality) {
                        settings.stream.colorQuality.label
                    } else {
                        "${settings.stream.colorQuality.label} -> ${effectiveColorQuality.label}"
                    },
                ) { value ->
                    viewModel.updateStreamSettings { s ->
                        s.copy(colorQuality = ColorQuality.valueOf(value)).withCodecColorCompatibility()
                    }
                }
                if (settingsAvailableStream.codec == VideoCodec.AV1) {
                    Text(
                        stringResource(R.string.settings_av1_ten_bit_hint),
                        color = SettingsTextMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                val videoOutputDefaultLabel = stringResource(R.string.settings_video_output_default)
                val videoOutputSurfaceLabel = stringResource(R.string.settings_video_output_surface)
                val videoOutputTextureLabel = stringResource(R.string.settings_video_output_texture)
                val videoOutputLabel: (StreamVideoOutput) -> String = { mode ->
                    when (mode) {
                        StreamVideoOutput.Default -> videoOutputDefaultLabel
                        StreamVideoOutput.MediaCodecSurface -> videoOutputSurfaceLabel
                        StreamVideoOutput.WebRtcTexture -> videoOutputTextureLabel
                    }
                }
                ChoiceMenuRow(
                    label = stringResource(R.string.settings_video_output),
                    options = StreamVideoOutput.entries.map { mode ->
                        ChoiceMenuOption(
                            value = mode.name,
                            label = videoOutputLabel(mode),
                            enabled = mode != StreamVideoOutput.MediaCodecSurface ||
                                android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O,
                        )
                    },
                    selectedLabel = videoOutputLabel(settings.stream.videoOutput),
                ) { value ->
                    viewModel.updateStreamSettings { s ->
                        s.copy(videoOutput = StreamVideoOutput.valueOf(value))
                    }
                }
                Text(
                    stringResource(R.string.settings_video_output_hint),
                    color = SettingsTextMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
                val hdrPlanAndProfileAvailable = hasHdrStreamingPlan(state.subscriptionInfo, fallbackMembershipTier) &&
                    hdrAvailableForAndroidProfile(settingsAvailableStream)
                var hdrDeviceSupported by remember(
                    settingsAvailableStream.resolution,
                    settingsAvailableStream.aspectRatio,
                    settingsAvailableStream.fps,
                    settingsAvailableStream.codec,
                    hdrPlanAndProfileAvailable,
                ) { mutableStateOf(false) }
                LaunchedEffect(
                    settingsAvailableStream.resolution,
                    settingsAvailableStream.aspectRatio,
                    settingsAvailableStream.fps,
                    settingsAvailableStream.codec,
                    hdrPlanAndProfileAvailable,
                ) {
                    hdrDeviceSupported = if (!hdrPlanAndProfileAvailable) {
                        false
                    } else {
                        withContext(Dispatchers.Default) {
                            settingsAvailableStream.copy(hdrEnabled = true)
                                .withHdrDeviceSupport(context)
                                .hdrEnabled
                        }
                    }
                }
                val hdrAvailable = hdrPlanAndProfileAvailable && hdrDeviceSupported
                var showHdrWarningDialog by remember { mutableStateOf(false) }
                if (showHdrWarningDialog) {
                    AlertDialog(
                        onDismissRequest = { showHdrWarningDialog = false },
                        title = { Text(stringResource(R.string.settings_hdr_warning_title)) },
                        text = { Text(stringResource(R.string.settings_hdr_warning_body)) },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showHdrWarningDialog = false
                                    viewModel.updateStreamSettings { s ->
                                        s.copy(
                                            hdrEnabled = true,
                                            colorQuality = ColorQuality.TenBit420,
                                            streamSharpeningEnabled = false,
                                        ).withCodecColorCompatibility()
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(stringResource(R.string.settings_hdr_enable_confirm))
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = { showHdrWarningDialog = false },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(stringResource(R.string.action_cancel))
                            }
                        },
                    )
                }
                SettingSwitch(
                    stringResource(R.string.settings_hdr),
                    settings.stream.hdrEnabled && hdrAvailable,
                    enabled = hdrAvailable,
                ) { enabled ->
                    if (enabled) {
                        showHdrWarningDialog = true
                    } else {
                        viewModel.updateStreamSettings { s ->
                            s.withoutHdrTransport().withCodecColorCompatibility()
                        }
                    }
                }
                if (!hdrAvailable) {
                    Text(
                        stringResource(R.string.settings_hdr_unavailable_hint),
                        color = SettingsTextMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                SettingSwitch(stringResource(R.string.settings_stream_sharpening), settings.stream.streamSharpeningEnabled) {
                    viewModel.updateStreamSettings { s -> s.copy(streamSharpeningEnabled = it) }
                }
                if (settings.stream.streamSharpeningEnabled) {
                    NumberSlider(stringResource(R.string.settings_sharpness_amount), settings.stream.streamSharpeningAmount, 0f, 1f, 0.05f) {
                        viewModel.updateStreamSettings { s -> s.copy(streamSharpeningAmount = it) }
                    }
                }
                val activeProvider = state.authSession?.provider ?: state.selectedProvider
                if (activeProvider.supportsRegionSelection()) {
                    val autoLabel = stringResource(R.string.option_auto)
                    val selectedRegion = state.regions.firstOrNull { it.url == settings.stream.region }
                    val selectedRegionPing = selectedRegion?.let { state.regionPings[it.url] }
                    val regionOptions = buildList {
                        add(ChoiceMenuOption(value = "", label = autoLabel))
                        state.regions.forEach { region ->
                            add(
                                ChoiceMenuOption(
                                    value = region.url,
                                    label = region.name,
                                    badge = state.regionPings[region.url]?.let { stringResource(R.string.network_test_ping, it) },
                                ),
                            )
                        }
                    }
                    ChoiceMenuRow(
                        label = stringResource(R.string.settings_region),
                        options = regionOptions,
                        selectedLabel = selectedRegion?.name ?: autoLabel,
                        description = selectedRegionPing?.let { stringResource(R.string.network_test_ping, it) },
                    ) { url ->
                        viewModel.updateStreamSettings { s -> s.copy(region = url) }
                    }
                    if (state.regions.isNotEmpty()) {
                        OutlinedButton(
                            onClick = viewModel::refreshRegionPings,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            enabled = !state.regionPingsLoading,
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
                            Text(
                                stringResource(
                                    if (state.regionPingsLoading) R.string.settings_region_ping_checking
                                    else R.string.settings_region_ping_refresh,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                SettingSwitch(stringResource(R.string.settings_session_proxy), settings.stream.sessionProxyEnabled) { enabled ->
                    if (enabled) {
                        showSessionProxyWarning()
                    } else {
                        viewModel.updateStreamSettings { s -> s.copy(sessionProxyEnabled = false) }
                    }
                }
                Text(
                    stringResource(R.string.settings_session_proxy_hint),
                    color = SettingsTextMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (settings.stream.sessionProxyEnabled) {
                    OutlinedTextField(
                        value = settings.stream.sessionProxyUrl,
                        onValueChange = { value -> viewModel.updateStreamSettings { s -> s.copy(sessionProxyUrl = value) } },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(stringResource(R.string.settings_session_proxy_url)) },
                        placeholder = { Text("http://127.0.0.1:8080") },
                    )
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_persistent_reconnect),
                    checked = settings.stream.persistentReconnect,
                    description = stringResource(R.string.settings_persistent_reconnect_desc),
                ) { enabled ->
                    viewModel.updateStreamSettings { s -> s.copy(persistentReconnect = enabled) }
                }
                ChoiceMenuRow(
                    label = stringResource(R.string.settings_dynamic_network_adjustment),
                    options = listOf(
                        ChoiceMenuOption(DynamicNetworkAdjustment.NoAdjustment.name, stringResource(R.string.network_adjustment_none)),
                        ChoiceMenuOption(DynamicNetworkAdjustment.OptimalQuality.name, stringResource(R.string.network_adjustment_optimal_quality)),
                        ChoiceMenuOption(DynamicNetworkAdjustment.OptimalLatency.name, stringResource(R.string.network_adjustment_optimal_latency)),
                    ),
                    selectedLabel = when (settings.stream.dynamicNetworkAdjustment) {
                        DynamicNetworkAdjustment.NoAdjustment -> stringResource(R.string.network_adjustment_none)
                        DynamicNetworkAdjustment.OptimalQuality -> stringResource(R.string.network_adjustment_optimal_quality)
                        DynamicNetworkAdjustment.OptimalLatency -> stringResource(R.string.network_adjustment_optimal_latency)
                    },
                ) { value ->
                    viewModel.updateStreamSettings { s -> s.copy(dynamicNetworkAdjustment = DynamicNetworkAdjustment.valueOf(value)) }
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_native_streamer),
                    checked = settings.nativeLowLatencyDecoder,
                    description = stringResource(R.string.settings_native_streamer_desc),
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(nativeLowLatencyDecoder = enabled))
                }
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Stream, searchQuery, stringResource(R.string.settings_dlss_overrides), "dlss", "upscaling", "super resolution", "frame generation", "ray reconstruction", "dlaa", "preset", "model", "multiplier") {
                DlssOverrideSettings(
                    overrides = settings.dlssOverrides,
                    subscription = state.subscriptionInfo,
                    signedIn = state.authSession != null,
                    membershipTierFallback = state.authSession?.user?.membershipTier.orEmpty(),
                    onChange = viewModel::updateDlssOverrides,
                )
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Input, searchQuery, "Input", "input", "microphone", "mic", "voice", "audio", "mouse", "sensitivity", "acceleration", "keyboard", "layout", "language", "clipboard", "paste", "rumble", "touch", "finger", "opacity", "edge", "padding", "offset", "controls", "stick", "joystick", "analog", "dynamic", "dead zone", "button", "overlay", "shortcut") {
                SettingSwitch(
                    label = stringResource(R.string.settings_low_latency_game_audio),
                    checked = settings.lowLatencyGameAudio,
                    description = stringResource(R.string.settings_low_latency_game_audio_desc),
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(lowLatencyGameAudio = enabled))
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_microphone),
                    checked = settings.stream.microphoneMode != MicrophoneMode.Disabled,
                    description = stringResource(R.string.settings_microphone_desc),
                ) { enabled ->
                    if (!enabled) {
                        viewModel.updateSettings(
                            settings.copy(
                                stream = settings.stream.copy(microphoneMode = MicrophoneMode.Disabled),
                            ),
                        )
                    } else if (
                        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        viewModel.updateSettings(
                            settings.copy(
                                stream = settings.stream.copy(microphoneMode = MicrophoneMode.VoiceActivity),
                            ),
                        )
                    } else {
                        pendingMicrophoneMode = MicrophoneMode.VoiceActivity
                        microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
                NumberSlider(stringResource(R.string.settings_mouse_sensitivity), settings.stream.mouseSensitivity, 0.25f, 3f, 0.05f, valueFormatter = { "%.2fx".format(it) }) {
                    viewModel.updateStreamSettings { s -> s.copy(mouseSensitivity = it) }
                }
                NumberSlider(stringResource(R.string.settings_mouse_acceleration), settings.stream.mouseAcceleration.toFloat(), 1f, 150f, 1f) {
                    viewModel.updateStreamSettings { s -> s.copy(mouseAcceleration = it.roundToInt()) }
                }
                ChoiceOptionRow(stringResource(R.string.settings_keyboard_layout), keyboardLayoutOptions, settings.stream.keyboardLayout) {
                    viewModel.updateStreamSettings { s -> s.copy(keyboardLayout = it) }
                }
                ChoiceOptionRow(stringResource(R.string.settings_game_language), gameLanguageOptions, settings.stream.gameLanguage) {
                    viewModel.updateGameLanguage(it)
                }
                SettingSwitch(stringResource(R.string.settings_clipboard_paste), settings.clipboardPaste) { enabled -> viewModel.updateSettings(settings.copy(clipboardPaste = enabled)) }
                SettingSwitch(stringResource(R.string.settings_phone_rumble_fallback), settings.phoneRumbleFallback) { enabled -> viewModel.updateSettings(settings.copy(phoneRumbleFallback = enabled)) }
                ChoiceMenuRow(
                    label = stringResource(R.string.settings_overlay_shortcut_button),
                    description = stringResource(R.string.settings_overlay_shortcut_button_desc),
                    options = listOf(
                        ChoiceMenuOption(OverlayShortcutButton.Start.name, stringResource(R.string.overlay_shortcut_start)),
                        ChoiceMenuOption(OverlayShortcutButton.Select.name, stringResource(R.string.overlay_shortcut_select)),
                        ChoiceMenuOption(OverlayShortcutButton.Guide.name, stringResource(R.string.overlay_shortcut_guide)),
                        ChoiceMenuOption(OverlayShortcutButton.L1R1.name, stringResource(R.string.overlay_shortcut_l1r1)),
                        ChoiceMenuOption(OverlayShortcutButton.L3R3.name, stringResource(R.string.overlay_shortcut_l3r3)),
                    ),
                    selectedLabel = when (settings.stream.overlayShortcutButton) {
                        OverlayShortcutButton.Start -> stringResource(R.string.overlay_shortcut_start)
                        OverlayShortcutButton.Select -> stringResource(R.string.overlay_shortcut_select)
                        OverlayShortcutButton.Guide -> stringResource(R.string.overlay_shortcut_guide)
                        OverlayShortcutButton.L1R1 -> stringResource(R.string.overlay_shortcut_l1r1)
                        OverlayShortcutButton.L3R3 -> stringResource(R.string.overlay_shortcut_l3r3)
                    },
                ) { value ->
                    viewModel.updateStreamSettings { s -> s.copy(overlayShortcutButton = OverlayShortcutButton.valueOf(value)) }
                }
                SettingSwitch(
                    label = stringResource(R.string.stream_panel_mouse_mode),
                    checked = settings.controllerMouseEmulation,
                    description = stringResource(R.string.settings_mouse_mode_desc),
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(controllerMouseEmulation = enabled))
                }
                if (settings.controllerMouseEmulation) {
                    Box(Modifier.padding(start = 24.dp)) {
                        Column {
                            NumberSlider(
                                label = stringResource(R.string.settings_mouse_sensitivity),
                                value = settings.stream.mouseSensitivity,
                                min = 0.25f,
                                max = 3f,
                                step = 0.05f,
                                valueFormatter = { "%.2fx".format(it) }
                            ) { value ->
                                viewModel.updateStreamSettings { s -> s.copy(mouseSensitivity = value) }
                            }

                            val scrollHint = when {
                                settings.stream.mouseScrollSensitivity <= 20 -> stringResource(R.string.settings_scroll_very_fast)
                                settings.stream.mouseScrollSensitivity <= 40 -> stringResource(R.string.settings_scroll_standard)
                                settings.stream.mouseScrollSensitivity <= 60 -> stringResource(R.string.settings_scroll_precise)
                                else -> stringResource(R.string.settings_scroll_slow)
                            }

                            NumberSlider(
                                label = stringResource(R.string.settings_mouse_scroll_sensitivity),
                                value = settings.stream.mouseScrollSensitivity.toFloat(),
                                min = 10f,
                                max = 100f,
                                step = 5f,
                                unit = " ($scrollHint)"
                            ) { value ->
                                viewModel.updateStreamSettings { s -> s.copy(mouseScrollSensitivity = value.toInt()) }
                            }
                        }
                    }
                }
                SettingSwitch(stringResource(R.string.settings_touch_controls), settings.androidTouch.enabled) { enabled -> viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(enabled = enabled))) }
                SettingSwitch(
                    label = stringResource(R.string.stream_panel_touch_keyboard_mode),
                    checked = settings.androidTouch.keyboardModeEnabled,
                    description = stringResource(R.string.stream_panel_touch_keyboard_mode_desc),
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(keyboardModeEnabled = enabled)))
                }
                val touchStyleOptions = listOf(
                    SettingsChoiceOption(TouchControllerStyle.V1.name, stringResource(R.string.settings_touch_style_v1)),
                    SettingsChoiceOption(TouchControllerStyle.V2.name, stringResource(R.string.settings_touch_style_v2))
                )
                ChoiceOptionRow(stringResource(R.string.settings_touch_controller_style), touchStyleOptions, settings.androidTouch.touchControllerStyle.name) { styleName ->
                    val style = TouchControllerStyle.valueOf(styleName)
                    viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(touchControllerStyle = style)))
                }
                val joystickModeOptions = listOf(
                    SettingsChoiceOption(TouchJoystickMode.Fixed.name, stringResource(R.string.settings_joystick_fixed)),
                    SettingsChoiceOption(TouchJoystickMode.Dynamic.name, stringResource(R.string.settings_joystick_dynamic)),
                )
                ChoiceOptionRow(stringResource(R.string.settings_touch_joystick), joystickModeOptions, settings.androidTouch.joystickMode.name) { modeName ->
                    val mode = TouchJoystickMode.valueOf(modeName)
                    viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(joystickMode = mode)))
                }
                NumberSlider(stringResource(R.string.settings_joystick_dead_zone), settings.androidTouch.joystickDeadZone, 0f, 0.3f, 0.01f) { value ->
                    viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(joystickDeadZone = value)))
                }
                if (!state.androidTvProfile) {
                    // Sends fingers to the PC as a real touchscreen, so games with a touch mode switch
                    // to it themselves. Auto limits that to games known to react; Always is the escape
                    // hatch for when the built-in list lags behind the catalog.
                    ChoiceMenuRow(
                        label = stringResource(R.string.settings_native_touch),
                        options = NativeTouchMode.entries.map { mode ->
                            ChoiceMenuOption(value = mode.name, label = nativeTouchModeLabel(mode))
                        },
                        selectedLabel = nativeTouchModeLabel(settings.androidTouch.nativeTouchMode),
                    ) { value ->
                        val mode = NativeTouchMode.entries.firstOrNull { it.name == value } ?: NativeTouchMode.Auto
                        viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(nativeTouchMode = mode)))
                    }
                    if (settings.androidTouch.nativeTouchMode != NativeTouchMode.Off) {
                        Box(Modifier.padding(start = 24.dp)) {
                            Column {
                                val scrollSpeedLabel = when {
                                    settings.androidTouch.nativeTouchScrollScale <= 0.5f -> stringResource(R.string.settings_scroll_very_slow)
                                    settings.androidTouch.nativeTouchScrollScale <= 0.8f -> stringResource(R.string.settings_scroll_slow)
                                    settings.androidTouch.nativeTouchScrollScale <= 1.2f -> stringResource(R.string.settings_scroll_normal)
                                    settings.androidTouch.nativeTouchScrollScale <= 1.6f -> stringResource(R.string.settings_scroll_fast)
                                    else -> stringResource(R.string.settings_scroll_very_fast)
                                }
                                NumberSlider(
                                    label = "Native touch scroll speed",
                                    value = settings.androidTouch.nativeTouchScrollScale,
                                    min = 0.25f,
                                    max = 2.0f,
                                    step = 0.05f,
                                    unit = " ($scrollSpeedLabel)",
                                ) { value ->
                                    viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(nativeTouchScrollScale = value)))
                                }
                                NumberSlider(
                                    label = "Native touch tap stability",
                                    value = settings.androidTouch.nativeTouchJitterThresholdDp,
                                    min = 0f,
                                    max = 24f,
                                    step = 1f,
                                    unit = "dp",
                                ) { value ->
                                    viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(nativeTouchJitterThresholdDp = value)))
                                }
                            }
                        }
                    }
                }
                SettingSwitch(stringResource(R.string.settings_finger_mouse), settings.androidTouch.mousePad) { enabled -> viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(mousePad = enabled))) }
                if (settings.androidTouch.mousePad) {
                    Box(Modifier.padding(start = 24.dp)) {
                        Column {
                            SettingSwitch(stringResource(R.string.settings_direct_click), settings.androidTouch.mouseDirectClick) { enabled ->
                                viewModel.updateSettings(
                                    settings.copy(
                                        androidTouch = settings.androidTouch.copy(
                                            mouseDirectClick = enabled,
                                            slideDirectClick = if (enabled) false else settings.androidTouch.slideDirectClick,
                                        ),
                                    ),
                                )
                            }
                            SettingSwitch(
                                label = stringResource(R.string.settings_slide_direct_click),
                                checked = settings.androidTouch.slideDirectClick,
                                description = stringResource(R.string.settings_slide_direct_click_desc),
                            ) { enabled ->
                                viewModel.updateSettings(
                                    settings.copy(
                                        androidTouch = settings.androidTouch.copy(
                                            slideDirectClick = enabled,
                                            mouseDirectClick = if (enabled) false else settings.androidTouch.mouseDirectClick,
                                        ),
                                    ),
                                )
                            }

                            val scrollHint = when {
                                settings.stream.mouseScrollSensitivity <= 20 -> "Very fast"
                                settings.stream.mouseScrollSensitivity <= 40 -> "Standard"
                                settings.stream.mouseScrollSensitivity <= 60 -> "Precise"
                                else -> "Slow"
                            }

                            NumberSlider(
                                label = "Mouse scroll sensitivity",
                                value = settings.stream.mouseScrollSensitivity.toFloat(),
                                min = 10f,
                                max = 100f,
                                step = 5f,
                                unit = " ($scrollHint)"
                            ) { value ->
                                viewModel.updateStreamSettings { s -> s.copy(mouseScrollSensitivity = value.toInt()) }
                            }
                        }
                    }
                }
                val gyroContext = LocalContext.current
                val hasGyroscope = remember(gyroContext) { hasMobileGyroscope(gyroContext) }
                if (hasGyroscope) {
                    SettingSwitch(
                        label = stringResource(R.string.settings_gyroscope_aim),
                        checked = settings.androidTouch.gyroscopeEnabled,
                        description = stringResource(R.string.settings_gyroscope_aim_desc),
                    ) { enabled ->
                        viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(gyroscopeEnabled = enabled)))
                    }
                    if (settings.androidTouch.gyroscopeEnabled) {
                        Box(Modifier.padding(start = 24.dp)) {
                            Column {
                                NumberSlider(
                                    label = stringResource(R.string.settings_gyroscope_sensitivity),
                                    value = settings.androidTouch.gyroscopeSensitivity,
                                    min = 0.25f,
                                    max = 3.0f,
                                    step = 0.05f,
                                ) { value ->
                                    viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(gyroscopeSensitivity = value)))
                                }
                                NumberSlider(
                                    label = stringResource(R.string.settings_gyroscope_deadzone),
                                    value = settings.androidTouch.gyroscopeDeadZone,
                                    min = 0f,
                                    max = 0.2f,
                                    step = 0.01f,
                                ) { value ->
                                    viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(gyroscopeDeadZone = value)))
                                }
                                NumberSlider(
                                    label = stringResource(R.string.settings_gyroscope_smoothing),
                                    value = settings.androidTouch.gyroscopeSmoothing,
                                    min = 0f,
                                    max = 0.9f,
                                    step = 0.05f,
                                ) { value ->
                                    viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(gyroscopeSmoothing = value)))
                                }
                                SettingSwitch(
                                    label = stringResource(R.string.settings_gyroscope_invert_x),
                                    checked = settings.androidTouch.gyroscopeInvertHorizontal,
                                ) { enabled ->
                                    viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(gyroscopeInvertHorizontal = enabled)))
                                }
                                SettingSwitch(
                                    label = stringResource(R.string.settings_gyroscope_invert_y),
                                    checked = settings.androidTouch.gyroscopeInvertVertical,
                                ) { enabled ->
                                    viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(gyroscopeInvertVertical = enabled)))
                                }
                            }
                        }
                    }
                }
                NumberSlider(stringResource(R.string.settings_touch_layout_scale), settings.androidTouch.scale, 0.6f, 1.4f, 0.05f) { value -> viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(scale = value))) }
                NumberSlider(stringResource(R.string.settings_touch_button_size), settings.androidTouch.buttonScale, 0.65f, 1.5f, 0.05f) { value -> viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(buttonScale = value))) }
                NumberSlider(stringResource(R.string.settings_touch_stick_size), settings.androidTouch.stickScale, 0.65f, 1.5f, 0.05f) { value -> viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(stickScale = value))) }
                NumberSlider(stringResource(R.string.settings_touch_opacity), settings.androidTouch.opacity, 0.15f, 1f, 0.05f) { value -> viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(opacity = value))) }
                NumberSlider(stringResource(R.string.settings_touch_edge_padding), settings.androidTouch.edgePaddingDp, 0f, 72f, 1f, unit = "dp") { value -> viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(edgePaddingDp = value))) }
                NumberSlider(stringResource(R.string.settings_touch_bottom_padding), settings.androidTouch.bottomPaddingDp, 0f, 120f, 1f, unit = "dp") { value -> viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(bottomPaddingDp = value))) }
                NumberSlider(stringResource(R.string.settings_left_controls_horizontal_offset), settings.androidTouch.leftOffsetXDp, -220f, 220f, 2f, unit = "dp") { value -> viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(leftOffsetXDp = value))) }
                NumberSlider(stringResource(R.string.settings_left_controls_vertical_offset), settings.androidTouch.leftOffsetYDp, -160f, 160f, 2f, unit = "dp") { value -> viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(leftOffsetYDp = value))) }
                NumberSlider(stringResource(R.string.settings_right_controls_horizontal_offset), settings.androidTouch.rightOffsetXDp, -220f, 220f, 2f, unit = "dp") { value -> viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(rightOffsetXDp = value))) }
                NumberSlider(stringResource(R.string.settings_right_controls_vertical_offset), settings.androidTouch.rightOffsetYDp, -160f, 160f, 2f, unit = "dp") { value -> viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(rightOffsetYDp = value))) }
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Interface, searchQuery, stringResource(R.string.settings_section_interface), "interface", "ui", "theme", "console", "ps5", "system colors", "accent", "launch page", "default page", "store", "library", "nerd", "expressive", "compact", "cards", "store labels", "game card size", "stats", "position", "server selector", "controller", "sounds", "button", "tone", "tv", "safe area", "screen padding", "overscan", "session counter", "intro", "music", "queue", "stretch", "fill") {
                val accentOptions = UiAccent.entries.map { it to uiAccentLabel(it) }
                SettingSwitch(stringResource(R.string.settings_dynamic_color), settings.dynamicColor) { viewModel.updateSettings(settings.copy(dynamicColor = it)) }
                ChoiceRow(stringResource(R.string.settings_accent), accentOptions.map { it.second }, accentOptions.firstOrNull { it.first == settings.uiAccent }?.second ?: accentOptions.first().second) { label ->
                    accentOptions.firstOrNull { it.second == label }?.first?.let { accent ->
                        viewModel.updateSettings(settings.copy(uiAccent = accent))
                    }
                }
                val launchPageOptions = AppLaunchPage.entries.map { page -> page to appLaunchPageLabel(page) }
                ChoiceRow(
                    stringResource(R.string.settings_launch_page),
                    launchPageOptions.map { it.second },
                    launchPageOptions.firstOrNull { it.first == settings.launchPage }?.second
                        ?: launchPageOptions.first().second,
                ) { label ->
                    launchPageOptions.firstOrNull { it.second == label }?.first?.let { page ->
                        viewModel.updateSettings(settings.copy(launchPage = page))
                    }
                }
                val classicLabel = stringResource(R.string.settings_ui_theme_classic)
                val consoleLabel = stringResource(R.string.settings_ui_theme_console)
                ChoiceRow(
                    stringResource(R.string.settings_ui_theme),
                    listOf(classicLabel, consoleLabel),
                    if (settings.consoleModeEnabled) consoleLabel else classicLabel,
                ) { label ->
                    viewModel.updateSettings(settings.copy(consoleModeEnabled = label == consoleLabel))
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_expressive_ui),
                    checked = settings.expressiveUi,
                    description = stringResource(R.string.settings_expressive_ui_desc),
                ) {
                    viewModel.updateSettings(settings.copy(expressiveUi = it))
                }
                SettingSwitch(stringResource(R.string.settings_compact_cards), settings.compactGameCards) { viewModel.updateSettings(settings.copy(compactGameCards = it)) }
                SettingSwitch(stringResource(R.string.settings_show_card_titles), settings.showCardTitles) { viewModel.updateSettings(settings.copy(showCardTitles = it)) }
                SettingSwitch(stringResource(R.string.settings_show_store_labels), settings.showGameStoreLabels) { viewModel.updateSettings(settings.copy(showGameStoreLabels = it)) }
                NumberSlider(stringResource(R.string.settings_card_size), settings.posterSizeScale, MIN_GAME_CARD_SCALE, MAX_GAME_CARD_SCALE, 0.05f) { value ->
                    viewModel.updateSettings(settings.copy(posterSizeScale = value))
                }
                NumberSlider(stringResource(R.string.settings_tv_safe_area), settings.tvSafeAreaPaddingDp, 0f, 72f, 2f, unit = "dp") { value ->
                    viewModel.updateSettings(settings.copy(tvSafeAreaPaddingDp = value))
                }
                SettingSwitch(stringResource(R.string.settings_show_stats), settings.showStatsOnLaunch) { viewModel.updateSettings(settings.copy(showStatsOnLaunch = it)) }
                val styleOptions = StreamStatsStyle.entries.map { it to it.localizedLabel() }
                ChoiceRow(
                    stringResource(R.string.settings_status_bar_appearance),
                    styleOptions.map { it.second },
                    settings.streamStatsStyle.localizedLabel(),
                ) { label ->
                    styleOptions.firstOrNull { it.second == label }?.first?.let { style ->
                        viewModel.updateSettings(settings.copy(streamStatsStyle = style))
                    }
                }
                val positionOptions = StreamStatsPosition.entries.map { it to it.localizedLabel() }
                ChoiceRow(
                    stringResource(R.string.settings_stats_position),
                    positionOptions.map { it.second },
                    settings.streamStatsPosition.localizedLabel(),
                ) { label ->
                    positionOptions.firstOrNull { it.second == label }?.first?.let { position ->
                        viewModel.updateSettings(settings.copy(streamStatsPosition = position))
                    }
                }
                val statsOpacityDesc = stringResource(R.string.settings_stats_opacity_desc)
                NumberSlider(
                    stringResource(R.string.settings_stats_opacity),
                    settings.streamStatsBackgroundOpacity,
                    0.05f, 1f, 0.01f,
                    valueFormatter = { value -> "${(value * 100).roundToInt()}%" },
                    descriptionProvider = { _ -> statsOpacityDesc },
                ) { value ->
                    viewModel.updateSettings(settings.copy(streamStatsBackgroundOpacity = value))
                }
                SettingSwitch(stringResource(R.string.settings_hide_server_selector), settings.hideServerSelector) { viewModel.updateSettings(settings.copy(hideServerSelector = it)) }
                SettingSwitch(
                    label = stringResource(R.string.settings_button_press_tones),
                    checked = settings.controllerUiSounds,
                    description = stringResource(R.string.settings_button_press_tones_desc),
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(controllerUiSounds = enabled))
                }
                SettingSwitch(stringResource(R.string.settings_session_counter), settings.sessionCounterEnabled) { viewModel.updateSettings(settings.copy(sessionCounterEnabled = it)) }
                SettingSwitch(stringResource(R.string.settings_stream_intro_music), settings.streamIntroMusic) { enabled ->
                    viewModel.updateSettings(settings.copy(streamIntroMusic = enabled))
                }
                if (settings.streamIntroMusic) {
                    val introStartOptions = IntroMusicStartMode.entries.map { mode ->
                        mode to introMusicStartModeLabel(mode)
                    }
                    ChoiceRow(
                        stringResource(R.string.settings_stream_intro_music_start),
                        introStartOptions.map { it.second },
                        introStartOptions.firstOrNull { it.first == settings.streamIntroStartMode }?.second
                            ?: introStartOptions.first().second,
                    ) { label ->
                        introStartOptions.firstOrNull { it.second == label }?.first?.let { mode ->
                            viewModel.updateSettings(settings.copy(streamIntroStartMode = mode))
                        }
                    }
                }
                SettingSwitch(stringResource(R.string.settings_queue_ready_music), settings.queueReadyMusic) { enabled ->
                    viewModel.updateSettings(settings.copy(queueReadyMusic = enabled))
                }
                // 1.0.33: let users hide the in-stream floating quick-action button entirely.
                SettingSwitch(stringResource(R.string.settings_show_floating_action_buttons), settings.quickAccessBarVisible) { enabled ->
                    viewModel.updateSettings(settings.copy(quickAccessBarVisible = enabled))
                }
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.General, searchQuery, stringResource(R.string.settings_section_app_data), "app data", "data", "cache", "clear", "reset", "settings", "tutorial", "guide", "wipe", "relaunch", "fresh install") {
                AppDataSettingsPanel(viewModel = viewModel)
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Account, searchQuery, stringResource(R.string.settings_section_account), "account", "login", "logout", "sign in", "saved", "provider", "membership", "subscription") {
                AccountSettingsPanel(state = state, viewModel = viewModel)
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.TestNetwork, searchQuery, stringResource(R.string.settings_test_network), "network", "test", "ping", "speed", "udp", "stun", "jitter", "latency", "region", "cloudflare", "download", "upload") {
                NetworkTestPanel(
                    stream = settings.stream,
                    onOpenStream = { onSelectCategory(SettingsCategory.Stream) },
                    test = viewModel::runNetworkDiagnostics,
                )
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Advanced, searchQuery, stringResource(R.string.settings_experimental_streaming), "experimental", "stream", "l4s", "cloud g-sync", "gsync", "vrr", "session", "launch", "failure") {
                Text(
                    stringResource(R.string.settings_experimental_streaming_warning),
                    color = SettingsTextMuted,
                    style = MaterialTheme.typography.labelSmall,
                )
                SettingSwitch(
                    label = stringResource(R.string.settings_l4s),
                    checked = settings.stream.enableL4S,
                    description = stringResource(R.string.settings_l4s_desc),
                ) {
                    viewModel.updateStreamSettings { s -> s.copy(enableL4S = it) }
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_cloud_gsync),
                    checked = settings.stream.enableCloudGsync,
                    description = stringResource(R.string.settings_cloud_gsync_desc),
                ) {
                    viewModel.updateStreamSettings { s -> s.copy(enableCloudGsync = it) }
                }
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Advanced, searchQuery, "Codec Diagnostics", "codec", "diagnostics", "probe", "av1", "h264", "h265", "hevc", "decode") {
                    CodecDiagnosticsPanel(state.codecReport)
                }
    CategorySettingsSection(selectedCategory, SettingsCategory.Advanced, searchQuery, "Debug Logs", "debug", "logs", "logcat", "events", "export", "json", "cloudmatch", "queue", "stream") {
                    DebugLogsPanel(state = state, viewModel = viewModel)
                }
    if (deviceHasBattery) {
        CategorySettingsSection(selectedCategory, SettingsCategory.Advanced, searchQuery, "Battery Optimization", "battery", "optimization", "background", "activity", "ignore", "allow", "run") {
                    BatteryOptimizationPanel()
                }
    }
    CategorySettingsSection(selectedCategory, SettingsCategory.About, searchQuery, "About", "about", "version", "build", "app", "github", "developer", "kiefer", "zortos", "opennow", "repository") {
                AppVersionPanel()
                OpenNowGitHubPanel()
                DeveloperPanel()
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.About, searchQuery, stringResource(R.string.settings_section_thanks), "thanks", "credits", "contributors", "papahchancommunity", "donate", "paypal", "printedwaste") {
                ThanksPanel()
            }
    }
}

@Composable
private fun LowPowerStreamWarning(
    reasons: List<String>,
    onDismiss: () -> Unit,
) {
    val warningColor = Color(0xffffc266)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = warningColor.copy(alpha = 0.10f),
        contentColor = SettingsText,
        border = BorderStroke(1.dp, warningColor.copy(alpha = 0.38f)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                stringResource(R.string.settings_low_power_title),
                color = warningColor,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                reasons.joinToString(", "),
                color = SettingsText,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(R.string.settings_low_power_body),
                color = SettingsTextMuted,
                style = MaterialTheme.typography.bodySmall,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onDismiss,
                ) {
                    Text(
                        stringResource(R.string.action_got_it),
                        color = warningColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryLanding(
    state: OpenNowUiState,
    viewModel: OpenNowViewModel,
    categories: List<SettingsCategory>,
    onSelectCategory: (SettingsCategory) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingsAccountCard(
            state = state,
            onClick = { onSelectCategory(SettingsCategory.Account) },
        )
        AndroidUpdateNoticeRow(
            update = state.androidUpdate,
            dismissedKey = state.dismissedAndroidUpdateNoticeKey,
            onOpenUpdates = { onSelectCategory(SettingsCategory.General) },
            onDismiss = viewModel::dismissAndroidUpdateNotice,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                categories.forEach { category ->
                    SettingsCategoryRow(
                        category = category,
                        onClick = { onSelectCategory(category) },
                    )
                }
            }
        }
        // About/Thanks used to be pasted in here because the category had no row of its own. It has
        // one now, so this duplicate is gone and About renders once, inside its own category.
    }
}

@Composable
private fun AdvancedOptionsSettings(settings: AppSettings, viewModel: OpenNowViewModel) {
    SettingSwitch(
        label = stringResource(R.string.settings_nerd_mode),
        checked = settings.nerdMode,
        description = stringResource(R.string.settings_nerd_mode_desc),
    ) {
        viewModel.updateSettings(settings.copy(nerdMode = it))
    }
    SettingSwitch(
        label = stringResource(R.string.settings_nerd_catalog_background),
        checked = settings.nerdCatalogBackground,
        description = stringResource(R.string.settings_nerd_catalog_background_desc),
    ) {
        viewModel.updateSettings(settings.copy(nerdCatalogBackground = it))
    }
    if (settings.nerdCatalogBackground) {
        CatalogBackgroundImageSetting(settings = settings, viewModel = viewModel)
    }
}

@Composable
private fun CatalogBackgroundImageSetting(settings: AppSettings, viewModel: OpenNowViewModel) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val currentSettings by rememberUpdatedState(settings)
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        takePersistableImageReadPermission(context, uri)
        scope.launch {
            val newUri = withContext(Dispatchers.IO) {
                persistCatalogBackgroundImage(appContext, uri)
            }
            val previousUri = currentSettings.nerdCatalogBackgroundUri
            if (newUri != uri.toString()) {
                releasePersistableImageReadPermission(context, uri.toString())
            }
            viewModel.updateSettings(
                currentSettings.copy(
                    nerdCatalogBackground = true,
                    nerdCatalogBackgroundUri = newUri,
                ),
            )
            if (!previousUri.isNullOrBlank() && previousUri != newUri) {
                releasePersistableImageReadPermission(context, previousUri)
            }
            pruneStoredCatalogBackgroundImages(appContext, keepUri = newUri)
        }
    }
    val customBackgroundUri = settings.nerdCatalogBackgroundUri?.takeIf { it.isNotBlank() }
    val hasCustomBackground = customBackgroundUri != null
    val presetOptions = listOf(
        CatalogBackgroundPreset.ColorfulAbstract to stringResource(R.string.catalog_background_colorful_abstract),
        CatalogBackgroundPreset.Original to stringResource(R.string.catalog_background_original),
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.76f),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        stringResource(R.string.settings_catalog_background_image),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (hasCustomBackground) {
                            stringResource(R.string.settings_catalog_background_image_custom)
                        } else {
                            presetOptions.first { it.first == settings.catalogBackgroundPreset }.second
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            ChoiceRow(
                label = stringResource(R.string.settings_catalog_background_built_in),
                options = presetOptions.map { it.second },
                selected = presetOptions.first { it.first == settings.catalogBackgroundPreset }.second,
            ) { selectedLabel ->
                val selectedPreset = presetOptions.firstOrNull { it.second == selectedLabel }?.first
                    ?: return@ChoiceRow
                viewModel.updateSettings(
                    settings.copy(
                        catalogBackgroundPreset = selectedPreset,
                        nerdCatalogBackgroundUri = null,
                    ),
                )
                customBackgroundUri?.let { releasePersistableImageReadPermission(context, it) }
                pruneStoredCatalogBackgroundImages(appContext)
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { picker.launch(arrayOf("image/*")) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.action_choose_image), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (hasCustomBackground) {
                    OutlinedButton(
                        onClick = {
                            viewModel.updateSettings(settings.copy(nerdCatalogBackgroundUri = null))
                            releasePersistableImageReadPermission(context, customBackgroundUri)
                            pruneStoredCatalogBackgroundImages(appContext)
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.action_use_default), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

private fun takePersistableImageReadPermission(context: android.content.Context, uri: Uri) {
    runCatching {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

private fun persistCatalogBackgroundImage(context: android.content.Context, uri: Uri): String {
    val uniqueId = UUID.randomUUID().toString()
    val target = File(context.filesDir, "$CATALOG_BACKGROUND_IMAGE_FILE_PREFIX-$uniqueId")
    val temp = File(context.cacheDir, "$CATALOG_BACKGROUND_IMAGE_FILE_PREFIX-$uniqueId.tmp")
    return try {
        val input = context.contentResolver.openInputStream(uri) ?: return uri.toString()
        input.use {
            temp.outputStream().use { output ->
                it.copyTo(output)
            }
        }
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
        }
        Uri.fromFile(target).toString()
    } catch (_: Exception) {
        target.delete()
        uri.toString()
    } finally {
        temp.delete()
    }
}

internal fun isManagedCatalogBackgroundImageFile(filesDir: File, candidate: File): Boolean {
    val normalizedFilesDir = runCatching { filesDir.canonicalFile }.getOrElse { filesDir.absoluteFile }
    val normalizedCandidate = runCatching { candidate.canonicalFile }.getOrElse { candidate.absoluteFile }
    val managedName = normalizedCandidate.name == CATALOG_BACKGROUND_IMAGE_FILE_PREFIX ||
        normalizedCandidate.name.startsWith("$CATALOG_BACKGROUND_IMAGE_FILE_PREFIX-")
    return normalizedCandidate.parentFile == normalizedFilesDir && managedName
}

private fun pruneStoredCatalogBackgroundImages(context: android.content.Context, keepUri: String? = null) {
    val keepFile = keepUri
        ?.let { runCatching { Uri.parse(it) }.getOrNull() }
        ?.takeIf { it.scheme.equals("file", ignoreCase = true) }
        ?.path
        ?.let(::File)
        ?.let { file -> runCatching { file.canonicalFile }.getOrElse { file.absoluteFile } }
    runCatching {
        context.filesDir.listFiles()
            .orEmpty()
            .asSequence()
            .filter { isManagedCatalogBackgroundImageFile(context.filesDir, it) }
            .filterNot { candidate ->
                val normalized = runCatching { candidate.canonicalFile }.getOrElse { candidate.absoluteFile }
                normalized == keepFile
            }
            .forEach(File::delete)
        context.cacheDir.listFiles()
            .orEmpty()
            .asSequence()
            .filter {
                it.name == "$CATALOG_BACKGROUND_IMAGE_FILE_PREFIX.tmp" ||
                    (it.name.startsWith("$CATALOG_BACKGROUND_IMAGE_FILE_PREFIX-") && it.name.endsWith(".tmp"))
            }
            .forEach(File::delete)
    }
}

private fun releasePersistableImageReadPermission(context: android.content.Context, uriString: String) {
    val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return
    runCatching {
        context.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

@Composable
private fun streamPresetLabel(preset: StreamPreset): String =
    when (preset) {
        StreamPreset.Recommended -> stringResource(R.string.stream_preset_recommended)
        StreamPreset.Custom -> stringResource(R.string.stream_preset_custom)
        StreamPreset.LowDataSaver -> stringResource(R.string.stream_preset_low_data_saver)
        StreamPreset.Medium -> stringResource(R.string.stream_preset_medium)
        StreamPreset.High -> stringResource(R.string.stream_preset_high)
        StreamPreset.LowLatency -> stringResource(R.string.stream_preset_low_latency)
    }

@Composable
private fun introMusicStartModeLabel(mode: IntroMusicStartMode): String =
    when (mode) {
        IntroMusicStartMode.Muted -> stringResource(R.string.intro_music_start_muted)
        IntroMusicStartMode.Playing -> stringResource(R.string.intro_music_start_playing)
    }

@Composable
private fun appLaunchPageLabel(page: AppLaunchPage): String =
    when (page) {
        AppLaunchPage.Store -> stringResource(R.string.launch_page_store)
        AppLaunchPage.Library -> stringResource(R.string.launch_page_library)
    }

@Composable
private fun SettingsAccountCard(state: OpenNowUiState, onClick: () -> Unit) {
    val account = state.savedAccounts.firstOrNull { it.userId == state.authSession?.user?.userId }
        ?: state.savedAccounts.firstOrNull()
    val displayName = account?.displayName?.takeIf { it.isNotBlank() }
        ?: state.authSession?.user?.displayName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.settings_account_default_name)
    val email = account?.email?.takeIf { it.isNotBlank() }
        ?: state.authSession?.user?.email?.takeIf { it.isNotBlank() }
    val tier = state.subscriptionInfo?.membershipTier?.takeIf { it.isNotBlank() }
        ?: state.authSession?.user?.membershipTier?.takeIf { it.isNotBlank() }
        ?: account?.membershipTier?.takeIf { it.isNotBlank() }
    val detail = listOfNotNull(email, tier).joinToString(" - ").ifBlank {
        if (state.authSession == null && account == null) {
            stringResource(R.string.settings_account_sign_in_prompt)
        } else {
            stringResource(R.string.settings_account_manage)
        }
    }
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .onFocusChanged { focused = it.isFocused }
            .border(
                width = 2.dp,
                color = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(28.dp)
            )
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = if (focused) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "N",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    displayName,
                    color = SettingsText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    detail,
                    color = SettingsTextMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = SettingsTextMuted,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun SettingsCategoryRow(category: SettingsCategory, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .background(if (focused) accent.copy(alpha = 0.22f) else Color.Transparent)
            .border(
                width = if (focused) 3.dp else 1.dp,
                color = if (focused) accent else Color.Transparent,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Surface(
            modifier = Modifier.size(42.dp),
            shape = RoundedCornerShape(14.dp),
            color = if (focused) accent else accent.copy(alpha = 0.16f),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = null,
                    tint = if (focused) MaterialTheme.colorScheme.onPrimary else accent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(category.titleRes),
                color = if (focused) Color.White else SettingsText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (focused) FontWeight.ExtraBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(category.summaryRes),
                color = if (focused) Color.White.copy(alpha = 0.86f) else SettingsTextMuted,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = if (focused) accent else SettingsTextMuted,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun SettingsDetailHeader(
    category: SettingsCategory,
    tvProfile: Boolean,
    physicalControllerConnected: Boolean,
    onBack: () -> Unit,
) {
    val controllerNavigationEnabled = LocalSettingsControllerNavigationEnabled.current
    val showHardwareBackHint = tvProfile || controllerNavigationEnabled
    var backFocused by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (showHardwareBackHint) {
            Surface(
                modifier = Modifier
                    .onFocusChanged { backFocused = it.isFocused || it.hasFocus }
                    .border(
                        width = if (backFocused) 3.dp else 1.dp,
                        color = if (backFocused) Color.White else Color.Transparent,
                        shape = RoundedCornerShape(999.dp),
                    )
                    .clickable(onClick = onBack),
                shape = RoundedCornerShape(999.dp),
                color = if (backFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f) else Color.Transparent,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .size(42.dp)
                            .border(2.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (tvProfile || !physicalControllerConnected) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_arrow_back),
                                    contentDescription = "Remote Back button",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(21.dp),
                                )
                            } else {
                                Text(
                                    "B",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Black,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                    }
                    Text(
                        stringResource(R.string.action_back).uppercase(Locale.getDefault()),
                        color = SettingsText,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(end = 7.dp),
                    )
                }
            }
        } else {
            Surface(
                modifier = Modifier
                    .size(42.dp)
                    .border(1.dp, SettingsTextMuted.copy(alpha = 0.5f), CircleShape)
                    .clickable(onClick = onBack),
                shape = CircleShape,
                color = Color.Transparent,
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.action_back),
                        tint = SettingsText,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
        Column(Modifier.fillMaxWidth()) {
            Text(
                stringResource(category.titleRes),
                color = SettingsText,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(category.summaryRes),
                color = SettingsTextMuted,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CategorySettingsSection(
    selectedCategory: SettingsCategory?,
    category: SettingsCategory,
    searchQuery: String,
    title: String,
    vararg keywords: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    if (searchQuery.isNotBlank() || selectedCategory == null || selectedCategory == category) {
        SearchableSettingsSection(searchQuery, title, *keywords, content = content)
    }
}

/**
 * All seven. Account was previously reachable only via the account card, and About had no row at
 * all — its content was instead duplicated inline into the landing list, so it rendered twice in
 * the body while being absent from the category list.
 */
private fun settingsCategories(): List<SettingsCategory> = SettingsCategory.entries.toList()

private fun settingsDetailCategories(): List<SettingsCategory> = settingsCategories()

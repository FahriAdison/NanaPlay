package com.opencloudgaming.opennow

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.opencloudgaming.opennow.ui.theme.OpenNowPalette
import com.papahchan.nanaplay.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Compact expandable stream settings card shown inside the PrintedWaste / Quick Launcher dialog.
 * Supports editing Global settings or Per-Game overrides, displaying active one-session shortcut
 * overrides, and jumping directly to Settings -> Stream with return context preserved.
 */
@Composable
internal fun QuickStreamSettingsCard(
    game: GameInfo,
    state: OpenNowUiState,
    defaultExpanded: Boolean,
    onUpdateGlobal: ((StreamSettings) -> StreamSettings) -> Unit,
    onUpdateGame: ((StreamSettings) -> StreamSettings) -> Unit,
    onResetGame: () -> Unit,
    onOpenFullSettings: () -> Unit,
    onUpdateSessionOverride: (((StreamSettings) -> StreamSettings) -> Unit)? = null,
    onClearSessionOverride: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val hasPerGameOverride = state.settings.perGameSettings.containsKey(game.id)
    val sessionOverride = state.pendingOneSessionOverride
    var usePerGame by remember(game.id, hasPerGameOverride) { mutableStateOf(hasPerGameOverride) }
    var expanded by remember(game.id, defaultExpanded) { mutableStateOf(defaultExpanded) }
    var resolutionMenuOpen by remember { mutableStateOf(false) }

    val effective = sessionOverride ?: if (usePerGame) {
        state.settings.perGameSettings[game.id] ?: state.settings.stream
    } else {
        state.settings.stream
    }
    val fallbackTier = state.authSession?.user?.membershipTier
    val maxFps = maxStreamFpsFor(state.subscriptionInfo, fallbackTier)
    val resolutionOptions = remember(effective.aspectRatio) {
        streamResolutionChoicesForAspect(effective.aspectRatio)
    }
    val fpsOptions = remember(maxFps) {
        listOf(30, 60, 120, 240).filter { it <= maxFps }
    }
    val bitratePresets = remember { listOf(15, 35, 50, 75, 100) }
    val applyTransform: ((StreamSettings) -> StreamSettings) -> Unit = { transform ->
        when {
            sessionOverride != null && onUpdateSessionOverride != null -> onUpdateSessionOverride(transform)
            usePerGame -> onUpdateGame(transform)
            else -> onUpdateGlobal(transform)
        }
    }

    val scopeLabel = when {
        sessionOverride != null -> stringResource(R.string.quick_stream_scope_session)
        usePerGame -> stringResource(R.string.quick_stream_scope_game)
        else -> stringResource(R.string.quick_stream_scope_global)
    }
    val shortRes = effective.resolution.substringAfter('x', effective.resolution) + "p"
    val summaryText = "$shortRes · ${effective.fps} FPS · ${effective.maxBitrateMbps} Mbps · ${effective.codec.name}"

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Column(Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            stringResource(R.string.quick_stream_settings_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        ) {
                            Text(
                                scopeLabel,
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        summaryText,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = stringResource(R.string.quick_stream_edit),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (expanded) {
                HorizontalDivider(
                    Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                )
                if (sessionOverride != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            stringResource(R.string.quick_stream_session_override_hint),
                            color = OpenNowPalette.StatusNotice,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f),
                        )
                        if (onClearSessionOverride != null) {
                            TextButton(
                                onClick = onClearSessionOverride,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(
                                    stringResource(R.string.quick_stream_clear_session_override),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }

                // Scope toggle: Global vs This game
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = !usePerGame,
                        onClick = { usePerGame = false },
                        label = {
                            Text(
                                stringResource(R.string.quick_stream_scope_global),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                    FilterChip(
                        selected = usePerGame,
                        onClick = { usePerGame = true },
                        label = {
                            Text(
                                stringResource(R.string.quick_stream_scope_game),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                    if (usePerGame && hasPerGameOverride) {
                        TextButton(
                            onClick = onResetGame,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                stringResource(R.string.quick_stream_reset_to_global),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }

                // Row 1: Resolution & FPS
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        OutlinedButton(
                            onClick = { resolutionMenuOpen = true },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                "${stringResource(R.string.quick_stream_resolution)}: $shortRes",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        DropdownMenu(
                            expanded = resolutionMenuOpen,
                            onDismissRequest = { resolutionMenuOpen = false },
                        ) {
                            resolutionOptions.forEach { option ->
                                val allowed = option.isAvailableFor(state.subscriptionInfo, fallbackTier)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            option.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    enabled = allowed,
                                    onClick = {
                                        resolutionMenuOpen = false
                                        applyTransform { it.copy(resolution = option.value) }
                                    },
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        fpsOptions.forEach { fps ->
                            FilterChip(
                                selected = effective.fps == fps,
                                onClick = { applyTransform { it.copy(fps = fps) } },
                                label = { Text("$fps", maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }

                // Row 2: Bitrate presets & Codec
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    bitratePresets.forEach { mbps ->
                        FilterChip(
                            selected = effective.maxBitrateMbps == mbps,
                            onClick = { applyTransform { it.copy(maxBitrateMbps = mbps) } },
                            label = { Text("${mbps}M", maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VideoCodec.entries.forEach { codec ->
                        val launchUsable = state.codecReport
                            ?.capabilities
                            ?.firstOrNull { it.codec == codec }
                            ?.streamingDecoderUsableForLaunch()
                            ?: true
                        val allowed = codec.availableForAndroidSettings() && launchUsable
                        FilterChip(
                            selected = effective.codec == codec,
                            enabled = allowed,
                            onClick = { applyTransform { it.copy(codec = codec).withCodecColorCompatibility() } },
                            label = { Text(codec.name, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onOpenFullSettings,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            stringResource(R.string.quick_stream_open_full_settings),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dialog opened from the shortcut button in GameDetailsSheet to customize the shortcut's
 * icon (gallery via Photo Picker / reset to artwork) and launch mode (Quick Launcher vs Direct).
 */
@Composable
internal fun ShortcutCustomizationDialog(
    game: GameInfo,
    viewModel: OpenNowViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pinned by remember(game.id) { mutableStateOf(false) }
    var hasCustomIcon by remember(game.id) { mutableStateOf(false) }
    var quickLaunchMode by remember(game.id) { mutableStateOf(true) }
    var pendingRemoveCustomIcon by remember(game.id) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var metadataLoaded by remember(game.id) { mutableStateOf(false) }

    LaunchedEffect(game.id) {
        val loaded = withContext(Dispatchers.IO) {
            Triple(
                GameHomeShortcuts.isShortcutPinned(context, game.id),
                GameHomeShortcuts.hasCustomIcon(context, game.id),
                GameHomeShortcuts.loadMetadata(context, game.id)?.quickLaunchMode ?: true,
            )
        }
        pinned = loaded.first
        hasCustomIcon = loaded.second
        quickLaunchMode = loaded.third
        metadataLoaded = true
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val saved = viewModel.saveCustomShortcutIcon(game, uri)
            val exists = withContext(Dispatchers.IO) { GameHomeShortcuts.hasCustomIcon(context, game.id) }
            hasCustomIcon = exists
            if (saved) pendingRemoveCustomIcon = false
            busy = false
            Toast.makeText(
                context,
                context.getString(if (saved) R.string.shortcut_icon_saved else R.string.shortcut_icon_save_failed),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Text(
                stringResource(R.string.shortcut_dialog_title),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    game.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { quickLaunchMode = true },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = quickLaunchMode, onClick = { quickLaunchMode = true })
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.shortcut_mode_quick_launch),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { quickLaunchMode = false },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = !quickLaunchMode, onClick = { quickLaunchMode = false })
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.shortcut_mode_direct),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.shortcut_icon_pick),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (hasCustomIcon && !pendingRemoveCustomIcon) {
                    TextButton(
                        onClick = { pendingRemoveCustomIcon = true },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(
                            stringResource(R.string.shortcut_icon_remove),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        stringResource(R.string.shortcut_icon_custom_active),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.addGameHomeShortcut(
                        game,
                        quickLaunchMode = quickLaunchMode,
                        removeCustomIconFirst = pendingRemoveCustomIcon,
                    )
                    onDismiss()
                },
                enabled = !busy && metadataLoaded,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    stringResource(if (pinned) R.string.shortcut_update_button else R.string.shortcut_pin_button),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_cancel), maxLines = 1)
            }
        },
    )
}

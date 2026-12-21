package com.opencloudgaming.opennow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.opencloudgaming.opennow.ui.controls.ControlSection
import com.opencloudgaming.opennow.ui.controls.controlRowStyle
import com.opencloudgaming.opennow.ui.theme.LocalReduceMotion
import com.papahchan.nanaplay.R
import kotlinx.coroutines.CancellationException

@Composable
internal fun NetworkTestPanel(
    stream: StreamSettings,
    onOpenStream: () -> Unit,
    test: suspend (Boolean, (NetworkTestStep) -> Unit) -> NetworkTestResult,
) {
    var includeSpeed by remember { mutableStateOf<Boolean?>(null) }
    var result by remember { mutableStateOf<NetworkTestResult?>(null) }
    var failed by remember { mutableStateOf(false) }
    val full = includeSpeed
    val report = result
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (report != null) {
            NetworkTestSummary(report, stream, onOpenStream) {
                result = null
                includeSpeed = null
            }
        } else {
            val step = remember(full) { mutableStateOf(NetworkTestStep.Connection) }
            if (full != null) {
                LaunchedEffect(full) {
                    try {
                        result = test(full) { step.value = it }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        failed = true
                        includeSpeed = null
                    }
                }
            }
            NetworkTestSteps(full, step.value, failed) { mode ->
                failed = false
                includeSpeed = mode
            }
        }
    }
}

private val NetworkTestStep.icon: ImageVector
    get() = when (this) {
        NetworkTestStep.Connection -> Icons.Outlined.Wifi
        NetworkTestStep.Regions -> Icons.Outlined.Public
        NetworkTestStep.Stability -> Icons.Outlined.GraphicEq
        NetworkTestStep.Download -> Icons.Outlined.ArrowDownward
        NetworkTestStep.Upload -> Icons.Outlined.ArrowUpward
    }

@Composable
private fun NetworkTestBadge(icon: ImageVector) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.size(56.dp),
        shape = RoundedCornerShape(18.dp),
        color = colors.primary.copy(alpha = 0.14f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun NetworkTestSteps(
    full: Boolean?,
    step: NetworkTestStep,
    failed: Boolean,
    onMode: (Boolean?) -> Unit,
) {
    val steps = NetworkTestStep.entries.take(if (full == false) 3 else NetworkTestStep.entries.size)
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val running = full != null
    val reduced = LocalReduceMotion.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(
                    lerp(colors.surfaceVariant, colors.primary, 0.08f),
                    RoundedCornerShape(24.dp, 24.dp, 8.dp, 8.dp),
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (running && !reduced) {
                    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(40.dp), strokeWidth = 3.dp)
                    }
                } else {
                    NetworkTestBadge(if (running) step.icon else Icons.Outlined.Speed)
                }
                Column(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
                    if (running) {
                        Text(
                            stringResource(R.string.network_test_progress, step.ordinal + 1, steps.size),
                            style = type.labelLarge,
                            color = colors.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        stringResource(if (running) step.label else R.string.network_test_intro),
                        style = type.headlineSmall,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (running) {
                val progress = (step.ordinal + 0.5f) / steps.size
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Text(
                    stringResource(R.string.network_test_compare),
                    style = type.bodyMedium,
                    color = colors.onSurface,
                )
            }
        }
        for (item in steps) {
            val active = running && item == step
            val done = running && item < step
            val end = if (item == steps.last()) 24.dp else 6.dp
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(
                        if (active) colors.primary else colors.surfaceVariant,
                        RoundedCornerShape(6.dp, 6.dp, end, end),
                    )
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(
                    item.icon,
                    contentDescription = null,
                    tint = if (active) colors.onPrimary else colors.onSurfaceVariant,
                )
                Text(
                    stringResource(item.label),
                    modifier = Modifier.weight(1f),
                    style = type.titleMedium,
                    color = if (active) colors.onPrimary else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (done) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = colors.primary)
                } else {
                    Text(
                        (item.ordinal + 1).toString(),
                        style = type.labelLarge,
                        color = if (active) colors.onPrimary else colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
    if (running) {
        OutlinedButton(
            onClick = { onMode(null) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.action_cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        if (failed) {
            Text(stringResource(R.string.network_test_error), color = colors.error, style = type.bodyMedium)
        }
        Text(
            stringResource(R.string.network_test_data),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = type.bodySmall,
            color = colors.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onMode(true) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.network_test_full),
                    style = type.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(
                onClick = { onMode(false) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(
                    stringResource(R.string.network_test_basic),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NetworkTestSummary(
    result: NetworkTestResult,
    stream: StreamSettings,
    onOpenStream: () -> Unit,
    onRetry: () -> Unit,
) {
    val best = result.best
    val advice = result.recommendations(stream)
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (best?.ping != null) {
            val bottom = if (result.speedRequested) 8.dp else 24.dp
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(
                        lerp(colors.surfaceVariant, colors.primary, 0.12f),
                        RoundedCornerShape(24.dp, 24.dp, bottom, bottom),
                    )
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.network_test_best),
                        style = type.labelLarge,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        best.region.name,
                        style = type.headlineSmall,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        stringResource(R.string.network_test_ping, best.ping),
                        style = type.displaySmall,
                        color = colors.onSurface,
                        maxLines = 1,
                    )
                }
                NetworkTestBadge(Icons.Outlined.Public)
            }
        }
        if (result.speedRequested) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            ) {
                SpeedTile(NetworkTestStep.Download, result.download, Modifier.weight(1f))
                SpeedTile(NetworkTestStep.Upload, result.upload, Modifier.weight(1f))
            }
        }
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (advice.isEmpty()) {
            Text(stringResource(R.string.network_test_healthy), color = colors.onSurface, style = type.titleMedium)
        } else {
            Text(stringResource(R.string.network_test_suggestions), color = colors.onSurface, style = type.titleLarge)
            advice.forEachIndexed { index, tip ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(28.dp).background(colors.primary.copy(alpha = 0.14f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text((index + 1).toString(), color = colors.primary, style = type.labelLarge)
                    }
                    Text(
                        tip.value?.let { stringResource(tip.message, it) } ?: stringResource(tip.message),
                        style = type.bodyMedium,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onRetry,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.network_test_again), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (best != null) {
                OutlinedButton(
                    onClick = onOpenStream,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.network_test_settings), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    if (result.networkChanged || result.network.networkKind == AndroidNetworkKind.None) return
    ControlSection(stringResource(R.string.network_test_measurements)) {
        val network = result.network
        val connection = when (network.networkKind) {
            AndroidNetworkKind.Wifi -> listOfNotNull(
                "Wi-Fi",
                network.wifiBand.takeUnless { it == AndroidWifiBand.Unknown }?.label,
            ).joinToString(" ")
            AndroidNetworkKind.Cellular -> network.cellularGeneration ?: network.networkKind.label
            else -> network.networkKind.label
        }
        MeasurementRow(
            stringResource(R.string.network_test_connection),
            listOfNotNull(
                connection,
                result.wifiDbm?.let { stringResource(R.string.network_test_signal, it) },
                "VPN".takeIf { result.vpn },
                stringResource(R.string.network_test_metered).takeIf { result.metered },
            ).joinToString(" · "),
        )
        if (best != null) {
            MeasurementRow(
                stringResource(R.string.stream_statusbar_metric_ping),
                stringResource(R.string.network_test_range, best.samples.min(), best.samples.max()),
            )
        }
        result.udp?.let { udp ->
            MeasurementRow(
                stringResource(R.string.network_test_stability),
                if (udp.sent == 0) {
                    stringResource(R.string.network_test_unavailable)
                } else {
                    stringResource(R.string.network_test_missed, udp.repliesMs.size, udp.sent)
                },
            )
            udp.jitterMs?.let {
                MeasurementRow(stringResource(R.string.network_test_jitter), stringResource(R.string.network_test_ping, it))
            }
        }
        if (result.speedRequested) {
            MeasurementRow(
                stringResource(R.string.network_test_load_ping),
                result.loadedPingMs?.let { stringResource(R.string.network_test_ping, it) }
                    ?: stringResource(R.string.network_test_unavailable),
            )
            MeasurementRow(
                stringResource(R.string.network_test_target),
                stringResource(R.string.network_test_target_value, stream.resolution, stream.fps, networkTargetMbps(stream)),
            )
        }
    }
    if (result.regions.isNotEmpty()) {
        ControlSection(stringResource(R.string.network_test_regions)) {
            result.regions.forEach { measurement ->
                MeasurementRow(
                    measurement.region.name,
                    measurement.ping?.let { stringResource(R.string.network_test_ping, it) }
                        ?: stringResource(R.string.network_test_unreachable),
                )
            }
        }
    }
}

@Composable
private fun MeasurementRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            value,
            modifier = Modifier.widthIn(max = 160.dp),
            textAlign = TextAlign.End,
            color = controlRowStyle().supportingColor,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SpeedTile(step: NetworkTestStep, speed: TransferMeasurement?, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val left = step == NetworkTestStep.Download
    val shape = RoundedCornerShape(8.dp, 8.dp, if (left) 8.dp else 24.dp, if (left) 24.dp else 8.dp)
    Column(
        modifier.fillMaxHeight().background(colors.surfaceVariant, shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(step.icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.primary)
            Text(
                stringResource(step.label),
                style = type.labelLarge,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            speed?.let { stringResource(R.string.network_test_mbps, it.kbps / 1000.0) }
                ?: stringResource(R.string.network_test_unavailable),
            style = if (speed == null) type.bodyMedium else type.titleLarge,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

package com.batteryhealth.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.batteryhealth.app.UiState
import com.batteryhealth.app.data.BatterySnapshot
import com.batteryhealth.app.data.HealthState
import com.batteryhealth.app.data.ShizukuStatus
import com.batteryhealth.app.data.state
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatteryHealthScreen(
    state: UiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSync: () -> Unit,
    onLearnMore: () -> Unit,
    onClearHistory: () -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val surface = MaterialTheme.colorScheme.surface

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = surface,
        topBar = {
            LargeTopAppBar(
                title = { Text("Battery health") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = surface,
                    scrolledContainerColor = surface
                ),
                scrollBehavior = scrollBehavior
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(bottom = padding.calculateBottomPadding() + 24.dp)
        ) {
            SyncGroup(state, onSync)
            BatteryStatusGroup(state.latest, onLearnMore)
            CapacityGroup(state.latest)
            DegradationGroup(state.history, onClearHistory)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 1. Sync & calibration
// ---------------------------------------------------------------------------------------------

@Composable
private fun SyncGroup(state: UiState, onSync: () -> Unit) {
    PreferenceCategory("Sync & calibration")
    PreferenceGroup {
        ListItem(
            colors = TransparentListItemColors(),
            headlineContent = { Text("Read battery data") },
            supportingContent = {
                Column {
                    Text(shizukuStatusText(state.shizuku))
                    Text(
                        "After syncing, close Shizuku to keep RAM usage at 0 MB. Your results stay saved on this device.",
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    FilledTonalButton(
                        onClick = onSync,
                        enabled = !state.syncing,
                        modifier = Modifier.padding(top = 12.dp)
                    ) {
                        if (state.syncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Text("Syncing…", modifier = Modifier.padding(start = 8.dp))
                        } else {
                            Text("Sync now")
                        }
                    }
                }
            }
        )
    }
}

private fun shizukuStatusText(status: ShizukuStatus) = when (status) {
    ShizukuStatus.Ready -> "Shizuku is connected and authorized."
    ShizukuStatus.NeedsPermission -> "Shizuku is running. Tap Sync now to grant access."
    ShizukuStatus.NotRunning -> "Shizuku is not running. Start it, then tap Sync now."
    ShizukuStatus.NotInstalled -> "Shizuku is not installed. Install and start it to sync."
    ShizukuStatus.Unsupported -> "This Shizuku version is too old. Please update it."
}

// ---------------------------------------------------------------------------------------------
// 2. Battery status
// ---------------------------------------------------------------------------------------------

@Composable
private fun BatteryStatusGroup(latest: BatterySnapshot?, onLearnMore: () -> Unit) {
    val healthState = latest?.state ?: HealthState.Unknown
    val badge = healthState.badge()

    PreferenceCategory("Battery status")
    PreferenceGroup {
        ListItem(
            colors = TransparentListItemColors(),
            headlineContent = { Text("Battery health") },
            supportingContent = { Text(badge.description) },
            trailingContent = {
                Surface(color = badge.container, contentColor = badge.content, shape = CircleShape) {
                    Text(
                        badge.label,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        )
    }

    val primary = MaterialTheme.colorScheme.primary
    FooterText(
        buildAnnotatedString {
            append("Don't know about your battery life? ")
            withLink(
                LinkAnnotation.Clickable(
                    tag = "learn_more",
                    styles = TextLinkStyles(
                        style = SpanStyle(
                            color = primary,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline
                        )
                    ),
                    linkInteractionListener = { onLearnMore() }
                )
            ) { append("Learn more") }
        }
    )
}

private data class Badge(val label: String, val description: String, val container: Color, val content: Color)

@Composable
private fun HealthState.badge(): Badge {
    val cs = MaterialTheme.colorScheme
    val dark = cs.surface.luminance() < 0.5f
    return when (this) {
        HealthState.Normal -> Badge(
            "Normal", "Your battery is holding a healthy charge and supports normal performance.",
            if (dark) Color(0xFF1F4D2E) else Color(0xFFC8F0D2),
            if (dark) Color(0xFFA8E6B8) else Color(0xFF0B3D1B)
        )
        HealthState.Degraded -> Badge(
            "Degraded", "Battery capacity has dropped noticeably. You may need to charge more often.",
            if (dark) Color(0xFF5C4400) else Color(0xFFFFE08A),
            if (dark) Color(0xFFFFDF9A) else Color(0xFF3D2E00)
        )
        HealthState.ServiceRecommended -> Badge(
            "Service recommended", "Capacity is significantly reduced. Consider a battery replacement.",
            cs.errorContainer, cs.onErrorContainer
        )
        HealthState.Unknown -> Badge(
            "Not synced", "Tap Sync now to read your battery health.",
            cs.surfaceContainerHighest, cs.onSurfaceVariant
        )
    }
}

// ---------------------------------------------------------------------------------------------
// 3. Capacity & usage
// ---------------------------------------------------------------------------------------------

@Composable
private fun CapacityGroup(s: BatterySnapshot?) {
    val number = NumberFormat.getIntegerInstance()
    val notSynced = "Not synced yet"
    val notExposed = "Not exposed by device"

    PreferenceCategory("Capacity & usage")
    PreferenceGroup {
        // Maximum capacity
        ListItem(
            colors = TransparentListItemColors(),
            headlineContent = { Text("Maximum capacity") },
            supportingContent = {
                if (s?.healthPercent != null) {
                    LinearProgressIndicator(
                        progress = { s.healthPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .height(8.dp)
                    )
                } else {
                    Text(if (s == null) notSynced else notExposed)
                }
            },
            trailingContent = s?.healthPercent?.let {
                {
                    Text(
                        formatPercent(it),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        )
        GroupDivider()
        SummaryRow(
            "Cycle count",
            when {
                s == null -> notSynced
                s.cycleCount != null -> number.format(s.cycleCount)
                else -> notExposed
            }
        )
        GroupDivider()
        SummaryRow(
            "Learned full capacity",
            when {
                s == null -> notSynced
                s.learnedMah != null -> "${number.format(s.learnedMah)} mAh"
                else -> notExposed
            }
        )
        GroupDivider()
        SummaryRow(
            "Factory design capacity",
            when {
                s == null -> notSynced
                s.designMah != null -> "${number.format(s.designMah)} mAh"
                else -> notExposed
            }
        )
        GroupDivider()
        SummaryRow("Battery technology", s?.technology ?: if (s == null) notSynced else "Unknown")
        GroupDivider()
        ListItem(
            colors = TransparentListItemColors(),
            headlineContent = { Text("Last synced") },
            supportingContent = {
                Column {
                    Text(
                        s?.let {
                            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                                .format(Date(it.timestamp))
                        } ?: "Never"
                    )
                    if (s != null && s.source.isNotBlank()) {
                        Text("Source: ${s.source}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        )
    }
    FooterText(
        "Maximum capacity compares how much charge your battery can hold today with when it was new. " +
            "A lower percentage means shorter battery life between charges."
    )
}

private fun formatPercent(v: Float): String =
    if (v % 1f == 0f) "${v.toInt()}%" else String.format(Locale.getDefault(), "%.1f%%", v)

// ---------------------------------------------------------------------------------------------
// 4. Degradation over time
// ---------------------------------------------------------------------------------------------

@Composable
private fun DegradationGroup(history: List<BatterySnapshot>, onClear: () -> Unit) {
    var confirmClear by remember { mutableStateOf(false) }
    val number = NumberFormat.getIntegerInstance()
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

    PreferenceCategory("Degradation over time")
    PreferenceGroup {
        if (history.isEmpty()) {
            ListItem(
                colors = TransparentListItemColors(),
                headlineContent = { Text("No snapshots yet") },
                supportingContent = { Text("Every time you tap Sync now, a snapshot is saved here so you can track how your battery ages.") }
            )
        } else {
            Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp)) {
                HealthChart(history)
            }
            val shown = history.asReversed().take(30)
            shown.forEachIndexed { index, snap ->
                GroupDivider()
                val older = shown.getOrNull(index + 1)
                val delta = if (snap.healthPercent != null && older?.healthPercent != null)
                    snap.healthPercent - older.healthPercent else null
                ListItem(
                    colors = TransparentListItemColors(),
                    headlineContent = {
                        Text(
                            buildString {
                                append(snap.healthPercent?.let { formatPercent(it) } ?: "—")
                                snap.learnedMah?.let { append("  ·  ${number.format(it)} mAh") }
                            }
                        )
                    },
                    supportingContent = {
                        Text(
                            dateFormat.format(Date(snap.timestamp)) +
                                (snap.cycleCount?.let { "  ·  ${number.format(it)} cycles" } ?: "")
                        )
                    },
                    trailingContent = delta?.let { d ->
                        {
                            val color = when {
                                d < -0.05f -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val text = when {
                                d > 0.05f -> "+" + String.format(Locale.getDefault(), "%.1f%%", d)
                                d < -0.05f -> "−" + String.format(Locale.getDefault(), "%.1f%%", -d)
                                else -> "No change"
                            }
                            Text(text, color = color, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                )
            }
            GroupDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { confirmClear = true }) { Text("Clear history") }
            }
        }
    }
    FooterText("Snapshots are stored only on this device. Syncing is manual — nothing runs in the background.")

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear history?") },
            text = { Text("This deletes all saved snapshots. Your latest readings stay visible.") },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; onClear() }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }
}

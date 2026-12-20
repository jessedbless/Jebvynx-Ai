package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AgentConfig
import com.example.data.AgentNotification
import com.example.data.AgentStatus
import com.example.data.BrandProfile
import com.example.data.ContentItem
import com.example.data.ContentStatus
import com.example.data.ExecutionLog
import com.example.data.NotificationSeverity
import com.example.data.OperatingMode
import com.example.ui.CycleProgress
import com.example.ui.components.AgentStatusBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.OperatingModeSelector
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralAlertContainer
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.ElectricTealContainer
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OnElectricTeal
import com.example.ui.theme.OrbitalSky
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarAmberContainer

@Composable
fun TodayScreen(
    brand: BrandProfile?,
    agent: AgentConfig?,
    content: List<ContentItem>,
    logs: List<ExecutionLog>,
    notifications: List<AgentNotification>,
    cycleProgress: CycleProgress,
    onRunCycle: () -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onSelectMode: (OperatingMode) -> Unit,
    onOpenContent: () -> Unit,
    onMarkNotificationRead: (String) -> Unit
) {
    val status = AgentStatus.fromRaw(agent?.status ?: AgentStatus.ACTIVE.name)
    val mode = OperatingMode.fromRaw(agent?.operatingMode ?: OperatingMode.ASSISTED.name)
    val isPaused = status == AgentStatus.PAUSED

    val createdCount = content.size
    val reviewCount = content.count { it.status == ContentStatus.NEEDS_APPROVAL.name }
    val readyOrSharedCount = content.count {
        it.status == ContentStatus.READY.name || it.status == ContentStatus.PUBLISHED.name
    }
    val researchedCount = logs.count { it.stepName.contains("Research", ignoreCase = true) }
    val unreadNotifications = notifications.filter { !it.read }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Greeting Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = brand?.brandName?.ifBlank { "My Workspace" } ?: "My Workspace",
                            style = MaterialTheme.typography.headlineLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tell us what you want. Your helper handles the rest.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AgentStatusBadge(status = status)
                }
            }

            // MY AGENT Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(
                        1.dp,
                        if (isPaused) CoralAlert.copy(alpha = 0.55f) else ElectricTeal.copy(alpha = 0.38f)
                    )
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_agent_1797770599142),
                                contentDescription = "Agent hero artwork",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                ObsidianBg.copy(alpha = 0.15f),
                                                ObsidianSurface.copy(alpha = 0.96f)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 18.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = "MY AGENT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPaused) CoralAlert else ElectricTeal
                                )
                                Text(
                                    text = agent?.agentName ?: "Jebvynx Pilot",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = agent?.objective ?: "Build genuine trust with helpful, consistent posts.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ActivityMiniBox(
                                    label = "Last step",
                                    value = agent?.lastActivitySummary ?: "Ready",
                                    icon = Icons.Rounded.CheckCircle,
                                    tint = MintSuccess,
                                    modifier = Modifier.weight(1f)
                                )
                                ActivityMiniBox(
                                    label = "Up next",
                                    value = agent?.nextActivitySummary ?: "Run a cycle",
                                    icon = Icons.Rounded.Schedule,
                                    tint = OrbitalSky,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OperatingModeSelector(
                                selectedMode = mode,
                                onSelect = onSelectMode
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onRunCycle,
                                    enabled = !isPaused && !cycleProgress.running,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricTeal,
                                        contentColor = OnElectricTeal
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .heightIn(min = 50.dp)
                                        .testTag("run_cycle_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (cycleProgress.running) "Working..." else "Run Agent Cycle",
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = { onTogglePause(!isPaused) },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isPaused) MintSuccess else CoralAlert.copy(alpha = 0.7f)
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .testTag("safe_pause_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.PauseCircle,
                                        contentDescription = null,
                                        tint = if (isPaused) MintSuccess else CoralAlert,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isPaused) "Resume" else "Safe Pause",
                                        color = if (isPaused) MintSuccess else CoralAlert,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live Operating Cycle Progress Card
            item {
                AnimatedVisibility(visible = cycleProgress.running) {
                    GlassCard(
                        containerColor = ElectricTealContainer.copy(alpha = 0.45f),
                        borderColor = ElectricTeal.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Step ${cycleProgress.stepIndex} of ${cycleProgress.totalSteps}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricTeal
                            )
                            StatusPill(
                                label = "Live AI Cycle",
                                tint = ElectricTeal,
                                background = ObsidianBg
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(cycleProgress.stepLabel, style = MaterialTheme.typography.titleMedium)
                        Text(
                            cycleProgress.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { cycleProgress.stepIndex.toFloat() / cycleProgress.totalSteps.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = ElectricTeal,
                            trackColor = ObsidianSurface
                        )
                    }
                }
            }

            // Honest Background Execution Note
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SolarAmberContainer.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = SolarAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Real AI cycles run live from this app and save straight to your cloud workspace. For 24/7 execution while your phone is off, connect a cloud scheduler worker to your Firestore queue.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // TODAY Metrics Grid (100% real Firestore counts)
            item {
                SectionHeader(title = "Today's workspace", subtitle = "Live counts from your saved queue & runs")
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "Topics Researched",
                        value = researchedCount.toString(),
                        tint = OrbitalSky,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Content Created",
                        value = createdCount.toString(),
                        tint = ElectricTeal,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "Needs Review",
                        value = reviewCount.toString(),
                        tint = SolarAmber,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Ready / Shared",
                        value = readyOrSharedCount.toString(),
                        tint = MintSuccess,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Actionable Alerts Preview
            if (unreadNotifications.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Alerts for you",
                        trailing = {
                            if (reviewCount > 0) {
                                TextButton(onClick = onOpenContent) {
                                    Text("Review ($reviewCount)")
                                }
                            }
                        }
                    )
                }
                items(unreadNotifications.take(3), key = { it.id }) { note ->
                    val severity = NotificationSeverity.fromRaw(note.severity)
                    val tint = when (severity) {
                        NotificationSeverity.WARNING -> CoralAlert
                        NotificationSeverity.ACTION -> SolarAmber
                        NotificationSeverity.INFO -> ElectricTeal
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianSurfaceElevated,
                        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = when (severity) {
                                    NotificationSeverity.WARNING -> Icons.Rounded.WarningAmber
                                    NotificationSeverity.ACTION -> Icons.Rounded.Notifications
                                    NotificationSeverity.INFO -> Icons.Rounded.TrendingUp
                                },
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(note.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    note.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { onMarkNotificationRead(note.id) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Got it")
                            }
                        }
                    }
                }
            }

            // Execution Activity Log
            item {
                SectionHeader(
                    title = "Recent agent activity",
                    subtitle = "${agent?.cycleCount ?: 0} completed cycle(s)"
                )
            }

            if (logs.isEmpty()) {
                item {
                    EmptyStatePanel(
                        title = "No runs yet",
                        message = "Tap Run Agent Cycle above and your AI helper will research ideas, write a post, run a quality check, and log every step here.",
                        actionLabel = "Run First Cycle",
                        onAction = if (!isPaused) onRunCycle else null
                    )
                }
            } else {
                items(logs.take(10), key = { it.id }) { log ->
                    val logColor = when (log.status) {
                        "ERROR" -> CoralAlert
                        "WARNING" -> SolarAmber
                        else -> MintSuccess
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = when (log.status) {
                                    "ERROR" -> Icons.Rounded.ErrorOutline
                                    "WARNING" -> Icons.Rounded.WarningAmber
                                    else -> Icons.Rounded.CheckCircle
                                },
                                contentDescription = log.status,
                                tint = logColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(log.stepName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (log.cycleNumber > 0) "Cycle #${log.cycleNumber}" else "Setup",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    log.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    formatTimestampShort(log.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun ActivityMiniBox(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurfaceElevated
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
                Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = tint)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(tint)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

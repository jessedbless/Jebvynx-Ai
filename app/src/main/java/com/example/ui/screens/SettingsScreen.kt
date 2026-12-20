package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AgentConfig
import com.example.data.AgentNotification
import com.example.data.AgentStatus
import com.example.data.OperatingMode
import com.example.data.WorkspaceProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.OperatingModeSelector
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.ElectricTealContainer
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OrbitalSky
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarAmberContainer

@Composable
fun SettingsScreen(
    userEmail: String?,
    workspace: WorkspaceProfile?,
    agent: AgentConfig?,
    notifications: List<AgentNotification>,
    showAdminEntry: Boolean,
    onSelectMode: (OperatingMode) -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onSavePreferences: (String, String, Boolean) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    val isPaused = agent?.status == AgentStatus.PAUSED.name
    val mode = OperatingMode.fromRaw(agent?.operatingMode ?: OperatingMode.ASSISTED.name)
    var agentName by remember(agent?.agentName) { mutableStateOf(agent?.agentName ?: "Jebvynx Pilot") }
    var objective by remember(agent?.objective) { mutableStateOf(agent?.objective ?: "") }
    var sensitiveApproval by remember(agent?.requireSensitiveApproval) {
        mutableStateOf(agent?.requireSensitiveApproval ?: true)
    }
    var showArchitectureDialog by remember { mutableStateOf(false) }

    val aiUsed = workspace?.aiCallsUsed ?: 0L
    val aiLimit = (workspace?.monthlyAiLimit ?: 120L).coerceAtLeast(1L)
    val usageRatio = (aiUsed.toFloat() / aiLimit.toFloat()).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SectionHeader(
                    title = "Settings & Controls",
                    subtitle = "Safety permissions, usage guardrails & account"
                )
            }

            // Agent Safety & Pause
            item {
                GlassCard(borderColor = if (isPaused) CoralAlert.copy(alpha = 0.5f) else ObsidianBorder) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = if (isPaused) CoralAlert else ElectricTeal)
                        Text("Operating Mode & Safety", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(10.dp))
                    OperatingModeSelector(selectedMode = mode, onSelect = onSelectMode)
                    Spacer(Modifier.height(6.dp))
                    Text(mode.shortHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onTogglePause(!isPaused) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPaused) MintSuccess else CoralAlert,
                            contentColor = MaterialTheme.colorScheme.background
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("settings_pause_button")
                    ) {
                        Icon(
                            if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.PauseCircle,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (isPaused) "Resume Agent" else "Emergency Safe Pause", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Preferences Form
            item {
                GlassCard {
                    Text("Agent Preferences", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = agentName,
                        onValueChange = { agentName = it },
                        label = { Text("Agent name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = objective,
                        onValueChange = { objective = it },
                        label = { Text("Current objective") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Review sensitive topics", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Always ask before queuing financial, health, legal, or political claims.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = sensitiveApproval, onCheckedChange = { sensitiveApproval = it })
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onSavePreferences(agentName, objective, sensitiveApproval) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Save Preferences")
                    }
                }
            }

            // Usage & Cost Management
            item {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Plan & AI Usage", style = MaterialTheme.typography.titleMedium)
                        StatusPill(
                            label = workspace?.planTier ?: "STARTER",
                            tint = ElectricTeal,
                            background = ElectricTealContainer,
                            showDot = false
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "$aiUsed / $aiLimit AI text cycles used • ${workspace?.imageCallsUsed ?: 0} image call(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { usageRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (usageRatio > 0.85f) SolarAmber else ElectricTeal,
                        trackColor = ObsidianSurfaceElevated
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Built with Gemini Hydrogen + Flash-Lite failover to keep token costs low and predictable.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Architecture & External Requirements Button
            item {
                Surface(
                    onClick = { showArchitectureDialog = true },
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Architecture, contentDescription = null, tint = OrbitalSky)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cloud Architecture & API Status", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "See what runs live now vs. what needs external approvals.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Super Admin Entry (only shown to verified admin email)
            if (showAdminEntry) {
                item {
                    Surface(
                        onClick = onOpenAdmin,
                        shape = RoundedCornerShape(18.dp),
                        color = SolarAmberContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_admin_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = SolarAmber)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Jebvynx Super-Admin Workspace", style = MaterialTheme.typography.titleSmall, color = SolarAmber)
                                Text("Manage global AI providers, limits & platform flags.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // Notifications Inbox
            item {
                SectionHeader(
                    title = "Notifications",
                    subtitle = "${notifications.count { !it.read }} unread"
                )
            }
            if (notifications.isEmpty()) {
                item {
                    Text(
                        "No notifications yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(notifications.take(10), key = { it.id }) { note ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (note.read) ObsidianSurface else ObsidianSurfaceElevated,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = if (note.read) MaterialTheme.colorScheme.onSurfaceVariant else ElectricTeal,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(note.title, style = MaterialTheme.typography.titleSmall)
                                Text(note.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatTimestampShort(note.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                            }
                            if (!note.read) {
                                TextButton(onClick = { onMarkNotificationRead(note.id) }) {
                                    Text("Read")
                                }
                            }
                        }
                    }
                }
            }

            // Account & Sign Out
            item {
                GlassCard {
                    Text("Account", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = userEmail ?: "Signed in with Google",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CoralAlert)
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out", color = CoralAlert)
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (showArchitectureDialog) {
        AlertDialog(
            onDismissRequest = { showArchitectureDialog = false },
            containerColor = ObsidianSurfaceElevated,
            title = { Text("Architecture & Boundaries") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Live right now:", style = MaterialTheme.typography.titleSmall, color = MintSuccess)
                    Text("• Google Sign-In & strict per-user Firestore isolation\n• Real Gemini AI onboarding, niche research, content drafting & quality checks\n• Persistent cloud brand profile, queue, memory & execution logs\n• Optional Nano Banana image generation (requires Blaze plan)", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text("Requires external backend / platform approval:", style = MaterialTheme.typography.titleSmall, color = SolarAmber)
                    Text("• 24/7 execution while phone is offline (deploy Cloud Scheduler + Cloud Functions/Run worker)\n• Auto-posting & live follower analytics (Meta, TikTok & YouTube OAuth App Review + server-side encrypted token vault)\n• Billing subscriptions & automated video rendering providers", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showArchitectureDialog = false }) {
                    Text("Understood")
                }
            }
        )
    }
}

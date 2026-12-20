package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BrandProfile
import com.example.data.ContentItem
import com.example.data.ContentStatus
import com.example.data.MemoryCategory
import com.example.data.MemoryNote
import com.example.data.SocialPlatform
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrowthScreen(
    brand: BrandProfile?,
    content: List<ContentItem>,
    memories: List<MemoryNote>,
    onAddMemory: (MemoryCategory, String, String) -> Unit,
    onToggleMemory: (String, Boolean) -> Unit,
    onDeleteMemory: (String) -> Unit
) {
    var showAddMemoryDialog by remember { mutableStateOf(false) }

    val platformCounts = remember(content) {
        SocialPlatform.entries.map { p ->
            p to content.count { it.platform == p.name }
        }
    }
    val avgQuality = remember(content) {
        if (content.isEmpty()) 0 else content.map { it.qualityScore }.average().toInt()
    }
    val readyCount = content.count {
        it.status == ContentStatus.READY.name || it.status == ContentStatus.PUBLISHED.name
    }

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
                    title = "Growth & Memory",
                    subtitle = "Honest workspace momentum and what your AI remembers"
                )
            }

            // Honest analytics boundary disclosure (no fabricated followers/reach!)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SolarAmberContainer.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(18.dp))
                        Text(
                            text = "We never show fake follower or reach numbers. Live audience analytics appear here only after official social platform read permissions are connected and approved.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Real Workspace Output Chart (Canvas)
            item {
                GlassCard {
                    Text("Real Content Distribution", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${content.size} total posts • $readyCount approved/shared • Avg quality $avgQuality/100",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    PlatformDistributionChart(counts = platformCounts)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        platformCounts.forEach { (platform, count) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(count.toString(), style = MaterialTheme.typography.titleSmall, color = ElectricTeal)
                                Text(platform.shortCode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Zero-Follower Launch Roadmap
            item {
                GlassCard(borderColor = ElectricTeal.copy(alpha = 0.35f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = ElectricTeal)
                        Text("Starting From Zero Followers", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = brand?.zeroFollowerStrategy?.ifBlank {
                            "Focus on helpful, consistent posts that answer real beginner questions. Track what resonates once your accounts connect."
                        } ?: "Finish your brand chat to generate a personalized zero-follower roadmap.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Persistent Agent Memory Section
            item {
                SectionHeader(
                    title = "Long-term AI memory",
                    subtitle = "${memories.count { it.active }} active notes saved in cloud",
                    trailing = {
                        Button(
                            onClick = { showAddMemoryDialog = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("add_memory_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Teach")
                        }
                    }
                )
            }

            if (memories.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Psychology,
                        title = "No saved lessons yet",
                        message = "Run an agent cycle or tap Teach to tell your helper what to remember, repeat, or avoid.",
                        actionLabel = "Add First Note",
                        onAction = { showAddMemoryDialog = true }
                    )
                }
            } else {
                items(memories, key = { it.id }) { note ->
                    val cat = MemoryCategory.fromRaw(note.category)
                    val tint = when (cat) {
                        MemoryCategory.STRATEGY -> ElectricTeal
                        MemoryCategory.LEARNING -> MintSuccess
                        MemoryCategory.PREFERENCE -> OrbitalSky
                        MemoryCategory.AVOID -> CoralAlert
                        MemoryCategory.EXPERIMENT -> SolarAmber
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(label = cat.label, tint = tint, background = tint.copy(alpha = 0.14f), showDot = false)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = note.active,
                                        onCheckedChange = { onToggleMemory(note.id, it) }
                                    )
                                    IconButton(onClick = { onDeleteMemory(note.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory", tint = CoralAlert)
                                    }
                                }
                            }
                            Text(note.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                note.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (note.outcome.isNotBlank()) {
                                Text(
                                    "Outcome: ${note.outcome}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintSuccess
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (showAddMemoryDialog) {
        var category by remember { mutableStateOf(MemoryCategory.PREFERENCE) }
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddMemoryDialog = false },
            containerColor = ObsidianSurfaceElevated,
            title = { Text("Teach your AI helper", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MemoryCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Short title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("What should it remember?") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddMemory(category, title, body)
                        showAddMemoryDialog = false
                    },
                    enabled = title.isNotBlank() && body.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddMemoryDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PlatformDistributionChart(counts: List<Pair<SocialPlatform, Int>>) {
    val maxCount = (counts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    val barColors = listOf(ElectricTeal, OrbitalSky, SolarAmber, MintSuccess)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        val slotWidth = size.width / counts.size.coerceAtLeast(1)
        val barWidth = slotWidth * 0.48f
        val baseline = size.height - 6.dp.toPx()

        // Track line
        drawLine(
            color = ObsidianBorder,
            start = Offset(0f, baseline),
            end = Offset(size.width, baseline),
            strokeWidth = 2f
        )

        counts.forEachIndexed { idx, (_, count) ->
            val ratio = count.toFloat() / maxCount.toFloat()
            val barHeight = (baseline - 12.dp.toPx()) * ratio
            val x = idx * slotWidth + (slotWidth - barWidth) / 2f

            // Background ghost track
            drawRoundRect(
                color = ObsidianSurfaceElevated,
                topLeft = Offset(x, 8.dp.toPx()),
                size = Size(barWidth, baseline - 8.dp.toPx()),
                cornerRadius = CornerRadius(12f, 12f)
            )
            if (count > 0) {
                drawRoundRect(
                    color = barColors[idx % barColors.size],
                    topLeft = Offset(x, baseline - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BrandProfile
import com.example.data.PlatformConnection
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.ElectricTealContainer
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OrbitalSky
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarAmberContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrandScreen(
    brand: BrandProfile?,
    platforms: List<PlatformConnection>,
    onSaveBrand: (BrandProfile) -> Unit,
    onRedoOnboarding: () -> Unit,
    onUpdatePlatform: (String, String, Boolean) -> Unit
) {
    var showEditSheet by remember { mutableStateOf(false) }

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
                    title = "My Brand & Accounts",
                    subtitle = "Identity, style rules & official platform status"
                )
            }

            item {
                GlassCard(borderColor = ElectricTeal.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("BRAND PROFILE", style = MaterialTheme.typography.labelSmall, color = ElectricTeal)
                            Text(
                                text = brand?.brandName?.ifBlank { "Unnamed Brand" } ?: "Not set up yet",
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }
                        StatusPill(label = brand?.language ?: "English", tint = OrbitalSky, background = ObsidianBorder, showDot = false)
                    }
                    Spacer(Modifier.height(10.dp))
                    if (brand != null) {
                        Text(brand.businessSummary, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(12.dp))
                        BrandField("Niche", brand.niche)
                        BrandField("Audience", "${brand.targetAudience} (${brand.countryRegion})")
                        BrandField("Goal", brand.contentGoal)
                        BrandField("Tone & Voice", brand.communicationStyle.ifBlank { brand.contentStyle })
                        BrandField("Visual Look", brand.visualIdentity)
                        BrandField("Safety Boundaries", brand.boundaries)
                        if (brand.contentPillars.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                brand.contentPillars.forEach { pillar ->
                                    StatusPill(label = pillar, tint = SolarAmber, background = SolarAmberContainer, showDot = false)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showEditSheet = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("edit_brand_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Brand")
                        }
                        OutlinedButton(
                            onClick = onRedoOnboarding,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI Re-Setup")
                        }
                    }
                }
            }

            // Social Platform Connections (100% honest OAuth boundaries, ZERO password inputs!)
            item {
                SectionHeader(
                    title = "Connected Social Accounts",
                    subtitle = "Official OAuth only — we never ask for your passwords"
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElectricTealContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, ElectricTeal.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = ElectricTeal, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Direct auto-posting requires approved Meta, TikTok, or YouTube developer apps and server-side OAuth tokens. Until connected, save your handle below and share posts in one tap from Content Studio.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            items(platforms, key = { it.id }) { platform ->
                PlatformBoundaryCard(
                    connection = platform,
                    onSave = { handle, autoPub ->
                        onUpdatePlatform(platform.id, handle, autoPub)
                    }
                )
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (showEditSheet) {
        EditBrandSheet(
            initial = brand ?: BrandProfile(),
            onDismiss = { showEditSheet = false },
            onSave = { updated ->
                onSaveBrand(updated)
                showEditSheet = false
            }
        )
    }
}

@Composable
private fun BrandField(label: String, value: String) {
    if (value.isBlank()) return
    Column(modifier = Modifier.padding(vertical = 3.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = ElectricTeal)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PlatformBoundaryCard(
    connection: PlatformConnection,
    onSave: (String, Boolean) -> Unit
) {
    var handle by remember(connection.id, connection.handle) { mutableStateOf(connection.handle) }
    var autoPublish by remember(connection.id, connection.autoPublishEnabled) { mutableStateOf(connection.autoPublishEnabled) }

    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Link, contentDescription = null, tint = OrbitalSky, modifier = Modifier.size(20.dp))
                Text(connection.displayName, style = MaterialTheme.typography.titleMedium)
            }
            StatusPill(
                label = if (connection.connectionStatus == "APPROVAL_REQUIRED") "Needs API Approval" else "Not Connected",
                tint = SolarAmber,
                background = SolarAmberContainer
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = connection.accountRequirement,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = connection.approvalNote,
            style = MaterialTheme.typography.labelSmall,
            color = OrbitalSky
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = handle,
            onValueChange = { handle = it },
            label = { Text("Your page handle (for captions & notes)") },
            placeholder = { Text("@yourbrand") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Allow auto-publish once OAuth is approved",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            Switch(checked = autoPublish, onCheckedChange = { autoPublish = it })
        }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(
            onClick = { onSave(handle, autoPublish) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text("Save ${connection.displayName} Preferences")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditBrandSheet(
    initial: BrandProfile,
    onDismiss: () -> Unit,
    onSave: (BrandProfile) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var brandName by remember { mutableStateOf(initial.brandName) }
    var summary by remember { mutableStateOf(initial.businessSummary) }
    var niche by remember { mutableStateOf(initial.niche) }
    var audience by remember { mutableStateOf(initial.targetAudience) }
    var country by remember { mutableStateOf(initial.countryRegion) }
    var language by remember { mutableStateOf(initial.language) }
    var goal by remember { mutableStateOf(initial.contentGoal) }
    var style by remember { mutableStateOf(initial.contentStyle) }
    var boundaries by remember { mutableStateOf(initial.boundaries) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Edit Brand Profile", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(brandName, { brandName = it }, label = { Text("Brand name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(summary, { summary = it }, label = { Text("Short description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(niche, { niche = it }, label = { Text("Niche") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(audience, { audience = it }, label = { Text("Target audience") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(country, { country = it }, label = { Text("Country / region") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(language, { language = it }, label = { Text("Language") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(goal, { goal = it }, label = { Text("Main goal") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(style, { style = it }, label = { Text("Tone & style") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(boundaries, { boundaries = it }, label = { Text("Topics to avoid or review") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            brandName = brandName,
                            businessSummary = summary,
                            niche = niche,
                            targetAudience = audience,
                            countryRegion = country,
                            language = language,
                            contentGoal = goal,
                            contentStyle = style,
                            boundaries = boundaries
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                Text("Save Brand Details", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

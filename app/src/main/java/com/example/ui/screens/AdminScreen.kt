package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.SystemConfig
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.OnElectricTeal
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarAmberContainer

@Composable
fun AdminScreen(
    config: SystemConfig?,
    onBack: () -> Unit,
    onSave: (String, String, String, Long, String) -> Unit
) {
    BackHandler(onBack = onBack)

    var textProvider by remember(config?.activeTextProvider) {
        mutableStateOf(config?.activeTextProvider ?: "gemini-4-hydrogen")
    }
    var imageProvider by remember(config?.activeImageProvider) {
        mutableStateOf(config?.activeImageProvider ?: "gemini-nano-banana-2.1")
    }
    var researchProvider by remember(config?.activeResearchProvider) {
        mutableStateOf(config?.activeResearchProvider ?: "gemini-4-hydrogen")
    }
    var defaultLimitText by remember(config?.defaultMonthlyAiLimit) {
        mutableStateOf((config?.defaultMonthlyAiLimit ?: 120L).toString())
    }
    var maintenanceMessage by remember(config?.maintenanceMessage) {
        mutableStateOf(config?.maintenanceMessage ?: "")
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Settings")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Super-Admin Console", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Global provider routing & workspace limits",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(label = "ADMIN", tint = SolarAmber, background = SolarAmberContainer)
                }
            }

            item {
                GlassCard(borderColor = SolarAmber.copy(alpha = 0.45f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = SolarAmber)
                        Text("AI Providers & Quotas", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = textProvider,
                        onValueChange = { textProvider = it },
                        label = { Text("Active text generation model") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = imageProvider,
                        onValueChange = { imageProvider = it },
                        label = { Text("Active image generation model") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = researchProvider,
                        onValueChange = { researchProvider = it },
                        label = { Text("Active research model") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = defaultLimitText,
                        onValueChange = { defaultLimitText = it.filter(Char::isDigit) },
                        label = { Text("Default monthly AI cycle limit") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = maintenanceMessage,
                        onValueChange = { maintenanceMessage = it },
                        label = { Text("Global notice / maintenance message (optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            val limit = defaultLimitText.toLongOrNull()?.coerceIn(10L, 100000L) ?: 120L
                            onSave(textProvider, imageProvider, researchProvider, limit, maintenanceMessage)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricTeal,
                            contentColor = OnElectricTeal
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Save Global Configuration", fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                GlassCard {
                    Text("SaaS Operations Roadmap", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "• Multi-tenant Firestore isolation is active via security rules.\n• Cross-tenant user management, subscription billing (Stripe/Play Billing), and server-side error telemetry require a dedicated admin backend service with Firebase Admin SDK.\n• OAuth app credentials for Meta, TikTok, and YouTube must live strictly in backend secret storage, never inside this Android APK.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

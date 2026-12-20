package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.OnboardingAnswers
import com.example.data.BrandProfile
import com.example.data.OperatingMode
import com.example.ui.components.GlassCard
import com.example.ui.components.OperatingModeSelector
import com.example.ui.components.StatusPill
import com.example.ui.components.VoiceInputButton
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.ElectricTealContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OnElectricTeal
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarAmberContainer

private data class OnboardingStep(
    val title: String,
    val subtitle: String,
    val placeholder: String,
    val suggestions: List<String>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    previewBrand: BrandProfile?,
    busyMessage: String?,
    errorMessage: String?,
    onGenerateBrand: (OnboardingAnswers) -> Unit,
    onConfirmBrand: (BrandProfile, String, OperatingMode) -> Unit,
    onBackToSteps: () -> Unit,
    onDismissError: (String) -> Unit,
    onCancelRedo: (() -> Unit)? = null
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    var promoteWhat by remember { mutableStateOf("") }
    var aboutPage by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("Global") }
    var language by remember { mutableStateOf("English") }
    var style by remember { mutableStateOf("Friendly & helpful") }
    var goal by remember { mutableStateOf("More followers & trust") }

    var agentName by remember { mutableStateOf("Jebvynx Pilot") }
    var selectedMode by remember { mutableStateOf(OperatingMode.ASSISTED) }

    val steps = remember {
        listOf(
            OnboardingStep(
                title = "What do you want to promote?",
                subtitle = "Tell us in plain words — a shop, skill, page, or idea.",
                placeholder = "Example: My home bakery, fitness coaching, or tech tips...",
                suggestions = listOf("Small clothing brand", "Hair & beauty salon", "Food & baking page", "Online coaching", "Local café", "Faith & motivation page")
            ),
            OnboardingStep(
                title = "Tell us a little about it",
                subtitle = "One or two simple sentences is plenty.",
                placeholder = "Example: I bake fresh sourdough and cakes every weekend for busy families.",
                suggestions = listOf("We help beginners save time", "Handmade products made with care", "Daily simple tips and stories", "Affordable services for locals")
            ),
            OnboardingStep(
                title = "Who do you want to reach?",
                subtitle = "Think about the kind of people who will enjoy your posts.",
                placeholder = "Example: Young parents, students, small business owners...",
                suggestions = listOf("Busy parents", "Young adults (18–30)", "Local shoppers", "New business owners", "Fitness beginners")
            ),
            OnboardingStep(
                title = "Where are they & what language?",
                subtitle = "Your AI helper adapts tone and posting tips to your audience.",
                placeholder = "Example: United Kingdom, Nigeria, United States, Global...",
                suggestions = listOf("Global", "United States", "United Kingdom", "Nigeria", "Canada", "South Africa")
            ),
            OnboardingStep(
                title = "What style & main goal fit best?",
                subtitle = "Pick your favorite feel and what matters most right now.",
                placeholder = "Example: Warm, short tips to attract more customers.",
                suggestions = listOf("More followers & trust", "More brand awareness", "More customers & sales", "More comments & community")
            )
        )
    }

    BackHandler(enabled = previewBrand != null || stepIndex > 0 || onCancelRedo != null) {
        when {
            previewBrand != null -> onBackToSteps()
            stepIndex > 0 -> stepIndex--
            onCancelRedo != null -> onCancelRedo()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = if (previewBrand == null) "Step ${stepIndex + 1} of ${steps.size}" else "Review Brand Plan",
                        tint = ElectricTeal,
                        background = ElectricTealContainer
                    )
                    if (onCancelRedo != null && previewBrand == null) {
                        TextButton(onClick = onCancelRedo) {
                            Text("Cancel")
                        }
                    }
                }

                if (previewBrand == null) {
                    LinearProgressIndicator(
                        progress = { (stepIndex + 1).toFloat() / steps.size.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = ElectricTeal,
                        trackColor = ObsidianSurfaceElevated
                    )
                }

                if (busyMessage != null) {
                    GlassCard(
                        containerColor = ElectricTealContainer.copy(alpha = 0.45f),
                        borderColor = ElectricTeal.copy(alpha = 0.5f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = ElectricTeal,
                                strokeWidth = 2.5.dp
                            )
                            Text(
                                text = busyMessage,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    GlassCard(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }

                AnimatedContent(
                    targetState = previewBrand,
                    label = "onboarding_content"
                ) { generated ->
                    if (generated != null) {
                        // Brand Preview & Activation
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                text = "Meet your new brand plan",
                                style = MaterialTheme.typography.headlineLarge
                            )
                            Text(
                                text = "You can change any of this later in plain language.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            GlassCard(borderColor = ElectricTeal.copy(alpha = 0.4f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ElectricTeal)
                                    Text(
                                        text = generated.brandName,
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(generated.businessSummary, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(12.dp))
                                PreviewLine("Audience", generated.targetAudience)
                                PreviewLine("Voice & Style", generated.communicationStyle.ifBlank { generated.contentStyle })
                                PreviewLine("Visual Mood", generated.visualIdentity)
                                PreviewLine("Starter Growth Plan", generated.zeroFollowerStrategy)
                                Spacer(Modifier.height(10.dp))
                                Text("Content Pillars", style = MaterialTheme.typography.labelMedium, color = SolarAmber)
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    generated.contentPillars.forEach { pillar ->
                                        StatusPill(label = pillar, tint = SolarAmber, background = SolarAmberContainer, showDot = false)
                                    }
                                }
                            }

                            GlassCard {
                                Text("Choose your AI helper name", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = agentName,
                                    onValueChange = { agentName = it },
                                    singleLine = true,
                                    label = { Text("Agent name") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("agent_name_input")
                                )
                                Spacer(Modifier.height(14.dp))
                                Text("How should it work for you?", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(6.dp))
                                OperatingModeSelector(
                                    selectedMode = selectedMode,
                                    onSelect = { selectedMode = it }
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = selectedMode.shortHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Button(
                                onClick = {
                                    onConfirmBrand(generated, agentName.trim(), selectedMode)
                                },
                                enabled = busyMessage == null,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricTeal,
                                    contentColor = OnElectricTeal
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .testTag("activate_agent_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Activate My AI Helper", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = onBackToSteps,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("Adjust My Answers")
                            }
                        }
                    } else {
                        val current = steps[stepIndex]
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            if (stepIndex == 0) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_onboarding_orbit_1797770600218),
                                    contentDescription = "AI helper guiding content cards",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(168.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                )
                            }

                            Text(
                                text = current.title,
                                style = MaterialTheme.typography.headlineLarge
                            )
                            Text(
                                text = current.subtitle,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            GlassCard {
                                when (stepIndex) {
                                    0 -> InputWithVoice(
                                        value = promoteWhat,
                                        onValueChange = { promoteWhat = it },
                                        placeholder = current.placeholder,
                                        hint = "What do you want to promote?",
                                        onUnavailable = onDismissError
                                    )
                                    1 -> InputWithVoice(
                                        value = aboutPage,
                                        onValueChange = { aboutPage = it },
                                        placeholder = current.placeholder,
                                        hint = "Tell us about your page",
                                        minLines = 3,
                                        onUnavailable = onDismissError
                                    )
                                    2 -> InputWithVoice(
                                        value = audience,
                                        onValueChange = { audience = it },
                                        placeholder = current.placeholder,
                                        hint = "Who do you want to reach?",
                                        onUnavailable = onDismissError
                                    )
                                    3 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = country,
                                            onValueChange = { country = it },
                                            label = { Text("Country or region") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = language,
                                            onValueChange = { language = it },
                                            label = { Text("Content language") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = style,
                                            onValueChange = { style = it },
                                            label = { Text("Content style (e.g. calm, fun, bold)") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = goal,
                                            onValueChange = { goal = it },
                                            label = { Text("Main goal") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = "Tap a quick idea if you're not sure:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    current.suggestions.forEach { idea ->
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                when (stepIndex) {
                                                    0 -> promoteWhat = idea
                                                    1 -> aboutPage = idea
                                                    2 -> audience = idea
                                                    3 -> country = idea
                                                    else -> goal = idea
                                                }
                                            },
                                            label = { Text(idea, style = MaterialTheme.typography.bodySmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = ObsidianSurfaceElevated,
                                                labelColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = false,
                                                borderColor = ObsidianBorder
                                            ),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (stepIndex > 0) {
                                    OutlinedButton(
                                        onClick = { stepIndex-- },
                                        modifier = Modifier
                                            .heightIn(min = 52.dp)
                                            .weight(1f)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Back")
                                    }
                                }

                                val isLast = stepIndex == steps.lastIndex
                                Button(
                                    onClick = {
                                        if (isLast) {
                                            onGenerateBrand(
                                                OnboardingAnswers(
                                                    promoteWhat = promoteWhat.ifBlank { "Helpful brand page" },
                                                    aboutPage = aboutPage.ifBlank { promoteWhat.ifBlank { "Sharing useful updates and tips." } },
                                                    audience = audience.ifBlank { "People interested in ${promoteWhat.ifBlank { "this topic" }}" },
                                                    country = country.ifBlank { "Global" },
                                                    language = language.ifBlank { "English" },
                                                    style = style.ifBlank { "Friendly & simple" },
                                                    goal = goal.ifBlank { "More followers & trust" }
                                                )
                                            )
                                        } else {
                                            stepIndex++
                                        }
                                    },
                                    enabled = busyMessage == null,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricTeal,
                                        contentColor = OnElectricTeal
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .heightIn(min = 52.dp)
                                        .weight(1.4f)
                                        .testTag("onboarding_next_button")
                                ) {
                                    Text(
                                        text = if (isLast) "Build My Brand Plan" else "Next",
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        if (isLast) Icons.Rounded.AutoAwesome else Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun InputWithVoice(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    hint: String,
    minLines: Int = 2,
    onUnavailable: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder) },
        minLines = minLines,
        trailingIcon = {
            VoiceInputButton(
                promptHint = hint,
                onTextResult = { spoken ->
                    onValueChange(if (value.isBlank()) spoken else "$value $spoken")
                },
                onUnavailable = onUnavailable
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_text_input")
    )
}

@Composable
private fun PreviewLine(label: String, value: String) {
    if (value.isBlank()) return
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = ElectricTeal)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BrandProfile
import com.example.data.ContentFormat
import com.example.data.ContentItem
import com.example.data.ContentStatus
import com.example.data.SocialPlatform
import com.example.ui.ImageGenState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.VoiceInputButton
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralAlertContainer
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.ElectricTealContainer
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.MintSuccessContainer
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OnElectricTeal
import com.example.ui.theme.OrbitalSky
import com.example.ui.theme.OrbitalSkyContainer
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarAmberContainer

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContentScreen(
    brand: BrandProfile?,
    items: List<ContentItem>,
    busyMessage: String?,
    imageGenState: ImageGenState,
    onCreatePost: (SocialPlatform, ContentFormat, String, String) -> Unit,
    onGenerateImage: (String) -> Unit,
    onResetImage: () -> Unit,
    onUpdateStatus: (String, ContentStatus) -> Unit,
    onSaveEdits: (String, String, String, String) -> Unit,
    onDeletePost: (String) -> Unit,
    onInfoNotice: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf<ContentStatus?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<ContentItem?>(null) }

    val filteredItems = remember(items, selectedFilter) {
        if (selectedFilter == null) items else items.filter { it.status == selectedFilter!!.name }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "Content Studio",
                    subtitle = "Drafts, reviews, schedules & quality checks"
                )
            }

            if (busyMessage != null) {
                item {
                    GlassCard(
                        containerColor = ElectricTealContainer.copy(alpha = 0.45f),
                        borderColor = ElectricTeal.copy(alpha = 0.5f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = ElectricTeal,
                                strokeWidth = 2.5.dp
                            )
                            Text(busyMessage, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedFilter == null,
                            onClick = { selectedFilter = null },
                            label = { Text("All (${items.size})") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    items(ContentStatus.entries.filter { it != ContentStatus.FAILED }) { st ->
                        val count = items.count { it.status == st.name }
                        FilterChip(
                            selected = selectedFilter == st,
                            onClick = { selectedFilter = st },
                            label = { Text("${st.label} ($count)") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                item {
                    Image(
                        painter = painterResource(id = R.drawable.img_content_canvas_1797770600321),
                        contentDescription = "Content studio canvas artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(22.dp))
                    )
                    Spacer(Modifier.height(12.dp))
                    EmptyStatePanel(
                        title = if (selectedFilter == null) "Your content queue is ready" else "No ${selectedFilter!!.label.lowercase()} posts",
                        message = "Tap Create Post to generate captions, scripts, carousels, or visuals checked against your brand voice.",
                        actionLabel = "Create With AI",
                        onAction = { showCreateSheet = true }
                    )
                }
            } else {
                items(filteredItems, key = { it.id }) { post ->
                    ContentItemCard(
                        item = post,
                        onOpen = { selectedItem = post },
                        onApprove = { onUpdateStatus(post.id, ContentStatus.READY) },
                        onShare = { sharePostExternally(context, post) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateSheet = true },
            containerColor = ElectricTeal,
            contentColor = OnElectricTeal,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("create_post_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create content with AI")
        }
    }

    if (showCreateSheet) {
        CreateStudioBottomSheet(
            brand = brand,
            imageGenState = imageGenState,
            busy = busyMessage != null,
            onDismiss = { showCreateSheet = false },
            onGeneratePost = { platform, format, pillar, prompt ->
                onCreatePost(platform, format, pillar, prompt)
                showCreateSheet = false
            },
            onGenerateImage = onGenerateImage,
            onResetImage = onResetImage,
            onVoiceError = onInfoNotice
        )
    }

    selectedItem?.let { current ->
        ContentDetailSheet(
            item = current,
            onDismiss = { selectedItem = null },
            onSave = { title, caption, scheduled ->
                onSaveEdits(current.id, title, caption, scheduled)
                selectedItem = null
            },
            onSetStatus = { status ->
                onUpdateStatus(current.id, status)
                selectedItem = null
            },
            onDelete = {
                onDeletePost(current.id)
                selectedItem = null
            },
            onCopy = {
                copyText(context, buildFullCaption(current))
                onInfoNotice("Caption copied to clipboard.")
            },
            onShare = { sharePostExternally(context, current) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContentItemCard(
    item: ContentItem,
    onOpen: () -> Unit,
    onApprove: () -> Unit,
    onShare: () -> Unit
) {
    val status = ContentStatus.fromRaw(item.status)
    val platform = SocialPlatform.fromRaw(item.platform)
    val format = ContentFormat.fromRaw(item.format)
    val (statusTint, statusBg) = when (status) {
        ContentStatus.READY -> MintSuccess to MintSuccessContainer
        ContentStatus.PUBLISHED -> OrbitalSky to OrbitalSkyContainer
        ContentStatus.NEEDS_APPROVAL -> SolarAmber to SolarAmberContainer
        ContentStatus.FAILED -> CoralAlert to CoralAlertContainer
        ContentStatus.DRAFT -> ElectricTeal to ElectricTealContainer
    }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(22.dp),
        color = ObsidianSurface,
        border = BorderStroke(
            1.dp,
            if (item.sensitiveFlag) SolarAmber.copy(alpha = 0.5f) else ObsidianBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("content_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(label = platform.displayName, tint = OrbitalSky, background = OrbitalSkyContainer, showDot = false)
                StatusPill(label = format.label, tint = ElectricTeal, background = ElectricTealContainer, showDot = false)
                StatusPill(label = status.label, tint = statusTint, background = statusBg)
                StatusPill(label = "Quality ${item.qualityScore}", tint = MintSuccess, background = MintSuccessContainer, showDot = false)
            }

            if (item.sensitiveFlag) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SolarAmberContainer.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Human review requested: ${item.sensitiveReason.ifBlank { "Sensitive claim detected" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SolarAmber
                        )
                    }
                }
            }

            Text(item.title, style = MaterialTheme.typography.titleMedium)
            if (item.caption.isNotBlank()) {
                Text(
                    text = item.caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.scheduledLabel.ifBlank { "Unscheduled" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (status == ContentStatus.NEEDS_APPROVAL || status == ContentStatus.DRAFT) {
                        OutlinedButton(
                            onClick = onApprove,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Approve")
                        }
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share post", tint = ElectricTeal)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CreateStudioBottomSheet(
    brand: BrandProfile?,
    imageGenState: ImageGenState,
    busy: Boolean,
    onDismiss: () -> Unit,
    onGeneratePost: (SocialPlatform, ContentFormat, String, String) -> Unit,
    onGenerateImage: (String) -> Unit,
    onResetImage: () -> Unit,
    onVoiceError: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var platform by remember { mutableStateOf(SocialPlatform.INSTAGRAM) }
    var format by remember { mutableStateOf(ContentFormat.POST) }
    var pillar by remember { mutableStateOf(brand?.contentPillars?.firstOrNull() ?: "Quick Tips") }
    var prompt by remember { mutableStateOf("") }
    var imagePrompt by remember { mutableStateOf("") }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Create With AI Studio", style = MaterialTheme.typography.headlineSmall)

            Text("Platform", style = MaterialTheme.typography.labelMedium, color = ElectricTeal)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SocialPlatform.entries.forEach { p ->
                    FilterChip(
                        selected = platform == p,
                        onClick = { platform = p },
                        label = { Text(p.displayName) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Text("Format", style = MaterialTheme.typography.labelMedium, color = ElectricTeal)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ContentFormat.entries.forEach { f ->
                    FilterChip(
                        selected = format == f,
                        onClick = { format = f },
                        label = { Text(f.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("What should this post talk about?") },
                placeholder = { Text("Example: 3 simple mistakes beginners make...") },
                minLines = 2,
                trailingIcon = {
                    VoiceInputButton(
                        promptHint = "Describe your post idea",
                        onTextResult = { spoken -> prompt = if (prompt.isBlank()) spoken else "$prompt $spoken" },
                        onUnavailable = onVoiceError
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_prompt_input")
            )

            OutlinedTextField(
                value = pillar,
                onValueChange = { pillar = it },
                label = { Text("Content pillar / theme") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onGeneratePost(platform, format, pillar, prompt) },
                enabled = !busy && prompt.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricTeal,
                    contentColor = OnElectricTeal
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("generate_post_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Write & Check Quality", fontWeight = FontWeight.Bold)
            }

            // Optional Runtime AI Image Generator (Nano Banana 2.1)
            GlassCard(containerColor = ObsidianSurfaceElevated) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, tint = SolarAmber)
                    Text("Optional AI Graphic (Nano Banana)", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = imagePrompt,
                    onValueChange = { imagePrompt = it },
                    label = { Text("Describe the image") },
                    placeholder = { Text("Warm minimalist photo of fresh coffee and notebook") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                when (imageGenState) {
                    is ImageGenState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = SolarAmber, strokeWidth = 2.dp)
                            Text("Creating image (may take 30–60s)...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is ImageGenState.Success -> {
                        Image(
                            bitmap = imageGenState.bitmap.asImageBitmap(),
                            contentDescription = "AI generated brand visual",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = onResetImage, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Clear Image")
                        }
                    }
                    is ImageGenState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CoralAlertContainer
                        ) {
                            Text(
                                text = imageGenState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = CoralAlert,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    ImageGenState.Idle -> Unit
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onGenerateImage(imagePrompt) },
                    enabled = imagePrompt.isNotBlank() && imageGenState !is ImageGenState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("generate_image_button")
                ) {
                    Text("Generate Image Preview")
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContentDetailSheet(
    item: ContentItem,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
    onSetStatus: (ContentStatus) -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editing by remember { mutableStateOf(false) }
    var title by remember(item.id) { mutableStateOf(item.title) }
    var caption by remember(item.id) { mutableStateOf(item.caption) }
    var scheduled by remember(item.id) { mutableStateOf(item.scheduledLabel) }
    val isPublished = item.status == ContentStatus.PUBLISHED.name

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = ContentStatus.fromRaw(item.status).label,
                    tint = ElectricTeal,
                    background = ElectricTealContainer
                )
                Row {
                    if (!isPublished) {
                        IconButton(onClick = { editing = !editing }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit post")
                        }
                    }
                    IconButton(onClick = onCopy) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy caption")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete post", tint = CoralAlert)
                    }
                }
            }

            if (editing && !isPublished) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Caption") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = scheduled,
                    onValueChange = { scheduled = it },
                    label = { Text("Preferred schedule note") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onSave(title, caption, scheduled) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                ) {
                    Text("Save Changes")
                }
            } else {
                Text(item.title, style = MaterialTheme.typography.headlineSmall)
                if (item.hook.isNotBlank()) {
                    Text("Hook: ${item.hook}", style = MaterialTheme.typography.titleSmall, color = SolarAmber)
                }
                Text(item.caption, style = MaterialTheme.typography.bodyLarge)
                if (item.hashtags.isNotEmpty()) {
                    Text(
                        item.hashtags.joinToString(" "),
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricTeal
                    )
                }
                if (item.scriptOutline.isNotBlank()) {
                    GlassCard(containerColor = ObsidianSurfaceElevated) {
                        Text("OUTLINE / SCRIPT", style = MaterialTheme.typography.labelSmall, color = OrbitalSky)
                        Spacer(Modifier.height(4.dp))
                        Text(item.scriptOutline, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (item.visualPrompt.isNotBlank()) {
                    GlassCard(containerColor = ObsidianSurfaceElevated) {
                        Text("VISUAL DIRECTION", style = MaterialTheme.typography.labelSmall, color = SolarAmber)
                        Spacer(Modifier.height(4.dp))
                        Text(item.visualPrompt, style = MaterialTheme.typography.bodySmall)
                    }
                }
                GlassCard(containerColor = ObsidianSurfaceElevated) {
                    Text("QUALITY CHECK — ${item.qualityScore}/100", style = MaterialTheme.typography.labelSmall, color = MintSuccess)
                    Spacer(Modifier.height(4.dp))
                    Text(item.qualitySummary.ifBlank { "Reviewed against brand guidelines." }, style = MaterialTheme.typography.bodySmall)
                    if (item.researchBasis.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text("Why this fits: ${item.researchBasis}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (!isPublished) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onSetStatus(ContentStatus.READY) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricTeal, contentColor = OnElectricTeal),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                    ) {
                        Text("Approve Ready", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onSetStatus(ContentStatus.PUBLISHED) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                    ) {
                        Text("Mark Shared")
                    }
                }
            }

            OutlinedButton(
                onClick = onShare,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Share to Social App")
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun buildFullCaption(item: ContentItem): String = buildString {
    if (item.caption.isNotBlank()) append(item.caption)
    if (item.hashtags.isNotEmpty()) {
        append("\n\n")
        append(item.hashtags.joinToString(" "))
    }
}

private fun copyText(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Jebvynx Post", text))
}

private fun sharePostExternally(context: Context, item: ContentItem) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, item.title)
        putExtra(Intent.EXTRA_TEXT, buildFullCaption(item))
    }
    context.startActivity(Intent.createChooser(intent, "Share post"))
}

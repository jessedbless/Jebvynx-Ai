package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AgentStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    ATTENTION("Needs Attention");

    companion object {
        fun fromRaw(raw: String): AgentStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class OperatingMode(val label: String, val shortHint: String) {
    AUTOPILOT("Autopilot", "Creates, checks & queues automatically"),
    ASSISTED("Assisted", "Creates drafts & waits for your okay"),
    MANUAL("Manual", "Only creates when you ask");

    companion object {
        fun fromRaw(raw: String): OperatingMode =
            entries.firstOrNull { it.name == raw } ?: ASSISTED
    }
}

enum class SocialPlatform(val displayName: String, val shortCode: String) {
    INSTAGRAM("Instagram", "IG"),
    FACEBOOK("Facebook", "FB"),
    TIKTOK("TikTok", "TT"),
    YOUTUBE("YouTube", "YT");

    companion object {
        fun fromRaw(raw: String): SocialPlatform =
            entries.firstOrNull { it.name == raw.uppercase() } ?: INSTAGRAM
    }
}

enum class ContentFormat(val label: String) {
    POST("Text Post"),
    REEL_SHORT("Reel / Short"),
    CAROUSEL("Carousel"),
    STORY("Story"),
    PROMO("Promo"),
    EDUCATION("Quick Tip");

    companion object {
        fun fromRaw(raw: String): ContentFormat =
            entries.firstOrNull { it.name == raw.uppercase() } ?: POST
    }
}

enum class ContentStatus(val label: String) {
    DRAFT("Draft"),
    NEEDS_APPROVAL("Needs Review"),
    READY("Ready"),
    PUBLISHED("Shared"),
    FAILED("Retry Needed");

    companion object {
        fun fromRaw(raw: String): ContentStatus =
            entries.firstOrNull { it.name == raw.uppercase() } ?: DRAFT
    }
}

enum class MemoryCategory(val label: String) {
    STRATEGY("Strategy"),
    LEARNING("Learning"),
    PREFERENCE("Preference"),
    AVOID("Avoid"),
    EXPERIMENT("Experiment");

    companion object {
        fun fromRaw(raw: String): MemoryCategory =
            entries.firstOrNull { it.name == raw.uppercase() } ?: LEARNING
    }
}

enum class NotificationSeverity(val label: String) {
    INFO("Update"),
    ACTION("Action"),
    WARNING("Alert");

    companion object {
        fun fromRaw(raw: String): NotificationSeverity =
            entries.firstOrNull { it.name == raw.uppercase() } ?: INFO
    }
}

@Keep
@IgnoreExtraProperties
data class WorkspaceProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Creator",
    val planTier: String = "STARTER",
    val onboardingCompleted: Boolean = false,
    val aiCallsUsed: Long = 0L,
    val imageCallsUsed: Long = 0L,
    val monthlyAiLimit: Long = 120L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BrandProfile(
    val userId: String = "",
    val brandName: String = "",
    val businessSummary: String = "",
    val niche: String = "",
    val targetAudience: String = "",
    val countryRegion: String = "",
    val language: String = "English",
    val contentGoal: String = "",
    val contentStyle: String = "",
    val brandIdentity: String = "",
    val contentDirection: String = "",
    val communicationStyle: String = "",
    val visualIdentity: String = "",
    val zeroFollowerStrategy: String = "",
    val contentPillars: List<String> = emptyList(),
    val boundaries: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgentConfig(
    val userId: String = "",
    val agentName: String = "Jebvynx Pilot",
    val status: String = AgentStatus.ACTIVE.name,
    val operatingMode: String = OperatingMode.ASSISTED.name,
    val objective: String = "Build genuine awareness with helpful, consistent posts.",
    val requireSensitiveApproval: Boolean = true,
    val lastActivitySummary: String = "Workspace ready",
    val nextActivitySummary: String = "Run your first agent cycle to research topics.",
    val cycleCount: Long = 0L,
    val lastCycleAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val caption: String = "",
    val hook: String = "",
    val platform: String = SocialPlatform.INSTAGRAM.name,
    val format: String = ContentFormat.POST.name,
    val pillar: String = "",
    val hashtags: List<String> = emptyList(),
    val visualPrompt: String = "",
    val scriptOutline: String = "",
    val status: String = ContentStatus.NEEDS_APPROVAL.name,
    val qualityScore: Long = 0L,
    val qualitySummary: String = "",
    val sensitiveFlag: Boolean = false,
    val sensitiveReason: String = "",
    val researchBasis: String = "",
    val scheduledLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformConnection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val platformKey: String = SocialPlatform.INSTAGRAM.name,
    val displayName: String = "",
    val handle: String = "",
    val connectionStatus: String = "APPROVAL_REQUIRED",
    val autoPublishEnabled: Boolean = false,
    val accountRequirement: String = "",
    val approvalNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExecutionLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val stepName: String = "",
    val status: String = "OK",
    val detail: String = "",
    val durationMs: Long = 0L,
    val cycleNumber: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemoryNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = MemoryCategory.LEARNING.name,
    val title: String = "",
    val content: String = "",
    val outcome: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgentNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val severity: String = NotificationSeverity.INFO.name,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SystemConfig(
    @DocumentId val id: String = "",
    val activeTextProvider: String = "gemini-4-hydrogen (fallback: gemini-3.5-flash-lite)",
    val activeImageProvider: String = "gemini-nano-banana-2.1",
    val activeResearchProvider: String = "gemini-4-hydrogen",
    val defaultMonthlyAiLimit: Long = 120L,
    val maintenanceMessage: String = "",
    val oauthReadyPlatforms: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

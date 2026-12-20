package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.JebvynxAiEngine
import com.example.ai.OnboardingAnswers
import com.example.data.AgentConfig
import com.example.data.AgentNotification
import com.example.data.AgentStatus
import com.example.data.BrandProfile
import com.example.data.ContentFormat
import com.example.data.ContentItem
import com.example.data.ContentStatus
import com.example.data.ExecutionLog
import com.example.data.JebvynxRepository
import com.example.data.MemoryCategory
import com.example.data.MemoryNote
import com.example.data.NotificationSeverity
import com.example.data.OperatingMode
import com.example.data.PlatformConnection
import com.example.data.SocialPlatform
import com.example.data.SystemConfig
import com.example.data.UiState
import com.example.data.WorkspaceProfile
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "JebvynxViewModel"

sealed interface ImageGenState {
    data object Idle : ImageGenState
    data object Loading : ImageGenState
    data class Success(val bitmap: Bitmap, val prompt: String) : ImageGenState
    data class Error(val message: String) : ImageGenState
}

data class CycleProgress(
    val running: Boolean = false,
    val stepIndex: Int = 0,
    val totalSteps: Int = 5,
    val stepLabel: String = "",
    val detail: String = ""
)

class JebvynxViewModel(
    private val uid: String,
    private val userDisplayName: String,
    private val repository: JebvynxRepository,
    private val aiEngine: JebvynxAiEngine = JebvynxAiEngine()
) : ViewModel() {

    private fun <T> observeSafe(
        flow: kotlinx.coroutines.flow.Flow<T>,
        fallbackMsg: String
    ): StateFlow<UiState<T>> = flow
        .map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.e(TAG, fallbackMsg, root)
            emit(UiState.Error(root.message ?: fallbackMsg))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val workspaceState: StateFlow<UiState<WorkspaceProfile?>> =
        observeSafe(repository.observeWorkspace(uid), "Could not load workspace")
    val brandState: StateFlow<UiState<BrandProfile?>> =
        observeSafe(repository.observeBrand(uid), "Could not load brand profile")
    val agentState: StateFlow<UiState<AgentConfig?>> =
        observeSafe(repository.observeAgent(uid), "Could not load agent config")
    val contentState: StateFlow<UiState<List<ContentItem>>> =
        observeSafe(repository.observeContent(uid), "Could not load content queue")
    val platformsState: StateFlow<UiState<List<PlatformConnection>>> =
        observeSafe(repository.observePlatforms(uid), "Could not load platform connections")
    val logsState: StateFlow<UiState<List<ExecutionLog>>> =
        observeSafe(repository.observeLogs(uid), "Could not load activity logs")
    val memoryState: StateFlow<UiState<List<MemoryNote>>> =
        observeSafe(repository.observeMemory(uid), "Could not load agent memory")
    val notificationsState: StateFlow<UiState<List<AgentNotification>>> =
        observeSafe(repository.observeNotifications(uid), "Could not load notifications")
    val systemConfigState: StateFlow<UiState<SystemConfig?>> =
        observeSafe(repository.observeSystemConfig(), "Could not load system settings")

    private val _cycleProgress = MutableStateFlow(CycleProgress())
    val cycleProgress: StateFlow<CycleProgress> = _cycleProgress.asStateFlow()

    private val _busyMessage = MutableStateFlow<String?>(null)
    val busyMessage: StateFlow<String?> = _busyMessage.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _onboardingPreview = MutableStateFlow<BrandProfile?>(null)
    val onboardingPreview: StateFlow<BrandProfile?> = _onboardingPreview.asStateFlow()

    private val _imageGenState = MutableStateFlow<ImageGenState>(ImageGenState.Idle)
    val imageGenState: StateFlow<ImageGenState> = _imageGenState.asStateFlow()

    init {
        viewModelScope.launch {
            val result = repository.ensureWorkspaceInitialized(userDisplayName)
            result.onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Workspace setup hit an issue."
            }
        }
    }

    fun clearBannerMessages() {
        _feedbackMessage.value = null
        _errorMessage.value = null
    }

    fun clearOnboardingPreview() {
        _onboardingPreview.value = null
    }

    fun resetImageState() {
        _imageGenState.value = ImageGenState.Idle
    }

    private fun currentWorkspace(): WorkspaceProfile? =
        (workspaceState.value as? UiState.Success)?.data

    private fun currentBrand(): BrandProfile? =
        (brandState.value as? UiState.Success)?.data

    private fun currentAgent(): AgentConfig? =
        (agentState.value as? UiState.Success)?.data

    private fun currentContent(): List<ContentItem> =
        (contentState.value as? UiState.Success)?.data.orEmpty()

    private fun currentMemory(): List<MemoryNote> =
        (memoryState.value as? UiState.Success)?.data.orEmpty()

    // --- ONBOARDING ---
    fun generateOnboardingBrand(answers: OnboardingAnswers) {
        if (answers.promoteWhat.isBlank() || answers.aboutPage.isBlank()) {
            _errorMessage.value = "Please tell us what you want to promote and a sentence about it."
            return
        }
        viewModelScope.launch {
            _busyMessage.value = "Building your brand profile with AI..."
            _errorMessage.value = null
            try {
                val profile = aiEngine.buildBrandProfile(answers)
                _onboardingPreview.value = profile
                repository.incrementUsage(aiDelta = 1L)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Onboarding brand build timed out", e)
                _errorMessage.value = "AI took too long to respond. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Onboarding brand build failed", e)
                _errorMessage.value = e.localizedMessage ?: "Could not build your brand profile."
            } finally {
                _busyMessage.value = null
            }
        }
    }

    fun confirmAndActivateBrand(profile: BrandProfile, agentName: String, mode: OperatingMode) {
        viewModelScope.launch {
            _busyMessage.value = "Saving your workspace & activating agent..."
            val savedBrand = repository.saveBrandProfile(profile, markOnboardingDone = true)
            if (savedBrand.isFailure) {
                _busyMessage.value = null
                _errorMessage.value = savedBrand.exceptionOrNull()?.localizedMessage ?: "Could not save brand."
                return@launch
            }
            repository.updateAgentConfig(
                agentName = agentName.ifBlank { "${profile.brandName.take(18)} Pilot" },
                status = AgentStatus.ACTIVE,
                operatingMode = mode,
                objective = profile.contentGoal.ifBlank { "Grow genuine audience trust consistently." },
                lastActivitySummary = "Brand identity & starter growth plan created.",
                nextActivitySummary = "Ready to research niche topics and create posts."
            )
            repository.addMemoryNote(
                category = MemoryCategory.STRATEGY,
                title = "Initial zero-follower plan",
                content = profile.zeroFollowerStrategy.ifBlank { "Publish helpful, honest posts consistently." },
                outcome = "Baseline set during onboarding"
            )
            repository.addNotification(
                title = "Agent Activated",
                message = "Your AI helper is ready in ${mode.label} mode for ${profile.brandName}.",
                severity = NotificationSeverity.INFO
            )
            repository.appendLog(
                stepName = "Onboarding Completed",
                status = "OK",
                detail = "Brand profile saved for ${profile.brandName} in ${mode.label} mode.",
                durationMs = 0L,
                cycleNumber = 0L
            )
            _onboardingPreview.value = null
            _busyMessage.value = null
            _feedbackMessage.value = "Your AI helper is active!"
        }
    }

    fun saveBrandEdits(profile: BrandProfile) {
        viewModelScope.launch {
            _busyMessage.value = "Updating brand profile..."
            val res = repository.saveBrandProfile(profile, markOnboardingDone = true)
            _busyMessage.value = null
            res.onSuccess {
                repository.addMemoryNote(
                    category = MemoryCategory.PREFERENCE,
                    title = "Brand details updated",
                    content = "Goal: ${profile.contentGoal}. Style: ${profile.contentStyle}. Boundaries: ${profile.boundaries}"
                )
                _feedbackMessage.value = "Brand profile updated."
            }.onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Failed to update brand profile."
            }
        }
    }

    // --- AGENT CONTROLS ---
    fun setOperatingMode(mode: OperatingMode) {
        viewModelScope.launch {
            repository.updateAgentConfig(
                operatingMode = mode,
                lastActivitySummary = "Switched to ${mode.label} mode."
            ).onSuccess {
                _feedbackMessage.value = "Mode set to ${mode.label}."
            }.onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Could not change mode."
            }
        }
    }

    fun toggleEmergencyPause(pause: Boolean) {
        viewModelScope.launch {
            val newStatus = if (pause) AgentStatus.PAUSED else AgentStatus.ACTIVE
            repository.updateAgentConfig(
                status = newStatus,
                lastActivitySummary = if (pause) "Safe Pause activated immediately." else "Agent resumed by owner.",
                nextActivitySummary = if (pause) "All new agent cycles and auto-queues are paused." else "Ready for the next cycle."
            ).onSuccess {
                repository.appendLog(
                    stepName = if (pause) "Emergency Safe Pause" else "Agent Resumed",
                    status = if (pause) "WARNING" else "OK",
                    detail = if (pause) "User paused all new autonomous actions." else "User resumed agent operations.",
                    durationMs = 0L,
                    cycleNumber = currentAgent()?.cycleCount ?: 0L
                )
                repository.addNotification(
                    title = if (pause) "Agent Paused" else "Agent Resumed",
                    message = if (pause) "No new posts will be queued until you resume." else "Your AI helper is active again.",
                    severity = if (pause) NotificationSeverity.WARNING else NotificationSeverity.INFO
                )
                _feedbackMessage.value = if (pause) "Agent safely paused." else "Agent resumed."
            }.onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Could not update pause state."
            }
        }
    }

    fun updateAgentPreferences(name: String, objective: String, requireSensitiveApproval: Boolean) {
        viewModelScope.launch {
            repository.updateAgentConfig(
                agentName = name,
                objective = objective,
                requireSensitiveApproval = requireSensitiveApproval
            ).onSuccess {
                _feedbackMessage.value = "Agent preferences saved."
            }.onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Could not save agent preferences."
            }
        }
    }

    // --- AUTONOMOUS OPERATING CYCLE (REAL GEMINI + FIRESTORE LOGGING) ---
    fun runAutonomousCycle() {
        val brand = currentBrand()
        val agent = currentAgent()
        val workspace = currentWorkspace()
        if (brand == null) {
            _errorMessage.value = "Please finish your brand profile first."
            return
        }
        if (agent?.status == AgentStatus.PAUSED.name) {
            _errorMessage.value = "Your agent is safely paused. Resume it before running a cycle."
            return
        }
        if (workspace != null && workspace.aiCallsUsed >= workspace.monthlyAiLimit) {
            _errorMessage.value = "Monthly AI limit reached (${workspace.aiCallsUsed}/${workspace.monthlyAiLimit})."
            return
        }
        if (_cycleProgress.value.running) return

        val mode = OperatingMode.fromRaw(agent?.operatingMode ?: OperatingMode.ASSISTED.name)
        val requireSensitive = agent?.requireSensitiveApproval ?: true
        val cycleNumber = (agent?.cycleCount ?: 0L) + 1L

        viewModelScope.launch {
            try {
                // Step 1: Review Objectives & Memory
                _cycleProgress.value = CycleProgress(true, 1, 5, "Reviewing goals & memory", "Reading saved brand direction and past topics.")
                val t1 = System.currentTimeMillis()
                val recentTitles = currentContent().map { it.title }
                val memories = currentMemory()
                repository.appendLog(
                    stepName = "Review Objectives",
                    status = "OK",
                    detail = "Checked ${memories.count { it.active }} active memory notes and ${recentTitles.size} past posts.",
                    durationMs = System.currentTimeMillis() - t1,
                    cycleNumber = cycleNumber
                )

                // Step 2: Research Opportunities
                _cycleProgress.value = CycleProgress(true, 2, 5, "Researching niche ideas", "Finding fresh, non-repetitive content angles.")
                val t2 = System.currentTimeMillis()
                val (opportunities, learning) = aiEngine.researchOpportunities(brand, memories, recentTitles)
                repository.incrementUsage(aiDelta = 1L)
                val chosen = opportunities.firstOrNull()
                    ?: throw IllegalStateException("Research did not return a topic idea.")
                repository.appendLog(
                    stepName = "Research Opportunities",
                    status = "OK",
                    detail = "Found ${opportunities.size} fresh topics. Selected: ${chosen.topic}",
                    durationMs = System.currentTimeMillis() - t2,
                    cycleNumber = cycleNumber
                )

                // Step 3: Create Draft + Quality Control
                _cycleProgress.value = CycleProgress(true, 3, 5, "Creating & checking content", "Drafting for ${chosen.suggestedPlatform.displayName} and running quality review.")
                val t3 = System.currentTimeMillis()
                val draft = aiEngine.generatePostWithQualityCheck(
                    brand = brand,
                    platform = chosen.suggestedPlatform,
                    format = chosen.suggestedFormat,
                    pillar = chosen.pillar,
                    topicRequest = "${chosen.topic} — ${chosen.angle}",
                    memories = memories
                )
                repository.incrementUsage(aiDelta = 1L)
                repository.appendLog(
                    stepName = "Create & Quality Check",
                    status = if (draft.sensitiveFlag) "WARNING" else "OK",
                    detail = "Score ${draft.qualityScore}/100. ${draft.qualitySummary}".take(900),
                    durationMs = System.currentTimeMillis() - t3,
                    cycleNumber = cycleNumber
                )

                // Step 4: Respect Operating Mode & Sensitivity Gates
                _cycleProgress.value = CycleProgress(true, 4, 5, "Saving to your queue", "Applying ${mode.label} mode permissions.")
                val finalStatus = when {
                    draft.sensitiveFlag && requireSensitive -> ContentStatus.NEEDS_APPROVAL
                    mode == OperatingMode.AUTOPILOT -> ContentStatus.READY
                    mode == OperatingMode.ASSISTED -> ContentStatus.NEEDS_APPROVAL
                    else -> ContentStatus.DRAFT
                }
                val item = aiEngine.toContentItem(
                    draft = draft,
                    platform = chosen.suggestedPlatform,
                    format = chosen.suggestedFormat,
                    pillar = chosen.pillar,
                    status = finalStatus.name
                )
                repository.createContentItem(item).getOrThrow()

                // Step 5: Persist Memory & Notification
                _cycleProgress.value = CycleProgress(true, 5, 5, "Updating memory", "Saving strategy insights for future cycles.")
                repository.addMemoryNote(
                    category = MemoryCategory.LEARNING,
                    title = "Cycle #$cycleNumber insight",
                    content = learning,
                    outcome = "Created '${draft.title}' (${draft.qualityScore}/100)"
                )
                repository.updateAgentConfig(
                    lastActivitySummary = "Cycle #$cycleNumber created '${draft.title}' (${finalStatus.label}).",
                    nextActivitySummary = "Review in Content tab or run another cycle anytime.",
                    incrementCycle = true
                )
                repository.addNotification(
                    title = if (finalStatus == ContentStatus.NEEDS_APPROVAL) "Ready for Your Review" else "New Content Ready",
                    message = if (draft.sensitiveFlag) {
                        "'${draft.title}' was paused for review because: ${draft.sensitiveReason.ifBlank { "sensitive topic" }}"
                    } else {
                        "Your helper created '${draft.title}' for ${chosen.suggestedPlatform.displayName} (Score ${draft.qualityScore}/100)."
                    },
                    severity = if (finalStatus == ContentStatus.NEEDS_APPROVAL) NotificationSeverity.ACTION else NotificationSeverity.INFO
                )
                _feedbackMessage.value = "Cycle #$cycleNumber complete! Added '${draft.title}'."
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Cycle timed out", e)
                repository.appendLog("Agent Cycle", "ERROR", "Timed out waiting for AI model.", 0L, cycleNumber)
                _errorMessage.value = "Agent cycle timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Cycle failed", e)
                repository.appendLog("Agent Cycle", "ERROR", e.localizedMessage ?: "Unknown error", 0L, cycleNumber)
                repository.addNotification("Cycle Needed Attention", e.localizedMessage ?: "Could not finish cycle.", NotificationSeverity.WARNING)
                _errorMessage.value = e.localizedMessage ?: "Agent cycle could not complete."
            } finally {
                _cycleProgress.value = CycleProgress(running = false)
            }
        }
    }

    // --- ON-DEMAND CONTENT STUDIO ---
    fun generateSinglePost(
        platform: SocialPlatform,
        format: ContentFormat,
        pillar: String,
        topicPrompt: String
    ) {
        val brand = currentBrand() ?: BrandProfile(brandName = "My Brand", niche = "General")
        val mode = OperatingMode.fromRaw(currentAgent()?.operatingMode ?: OperatingMode.ASSISTED.name)
        val requireSensitive = currentAgent()?.requireSensitiveApproval ?: true

        if (topicPrompt.isBlank()) {
            _errorMessage.value = "Please describe what you want this post to be about."
            return
        }
        viewModelScope.launch {
            _busyMessage.value = "Writing & quality-checking your ${format.label}..."
            try {
                val draft = aiEngine.generatePostWithQualityCheck(
                    brand = brand,
                    platform = platform,
                    format = format,
                    pillar = pillar.ifBlank { brand.contentPillars.firstOrNull() ?: "Quick Tips" },
                    topicRequest = topicPrompt,
                    memories = currentMemory()
                )
                val targetStatus = when {
                    draft.sensitiveFlag && requireSensitive -> ContentStatus.NEEDS_APPROVAL
                    mode == OperatingMode.AUTOPILOT -> ContentStatus.READY
                    else -> ContentStatus.NEEDS_APPROVAL
                }
                repository.createContentItem(
                    aiEngine.toContentItem(draft, platform, format, pillar.ifBlank { "General" }, targetStatus.name)
                ).getOrThrow()
                repository.incrementUsage(aiDelta = 1L)
                _feedbackMessage.value = "Saved '${draft.title}' (Quality ${draft.qualityScore}/100)."
            } catch (e: TimeoutCancellationException) {
                _errorMessage.value = "Content generation timed out. Please retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Single post generation failed", e)
                _errorMessage.value = e.localizedMessage ?: "Failed to generate content."
            } finally {
                _busyMessage.value = null
            }
        }
    }

    fun generateVisualImage(prompt: String) {
        if (prompt.isBlank()) {
            _errorMessage.value = "Enter a short picture description first."
            return
        }
        viewModelScope.launch {
            _imageGenState.value = ImageGenState.Loading
            try {
                val bitmap = aiEngine.generateBrandVisual(prompt)
                repository.incrementUsage(imageDelta = 1L)
                _imageGenState.value = ImageGenState.Success(bitmap, prompt)
            } catch (e: TimeoutCancellationException) {
                _imageGenState.value = ImageGenState.Error("Image generation timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageGenState.value = ImageGenState.Error(
                    e.localizedMessage ?: "Image generation unavailable (may require Firebase Blaze billing or quota)."
                )
            }
        }
    }

    fun setContentStatus(contentId: String, status: ContentStatus) {
        viewModelScope.launch {
            repository.updateContentStatus(contentId, status)
                .onSuccess { _feedbackMessage.value = "Marked as ${status.label}." }
                .onFailure { e -> _errorMessage.value = e.localizedMessage ?: "Could not update status." }
        }
    }

    fun saveContentEdits(contentId: String, title: String, caption: String, scheduledLabel: String) {
        viewModelScope.launch {
            repository.updateContentText(contentId, title, caption, scheduledLabel)
                .onSuccess { _feedbackMessage.value = "Post updated." }
                .onFailure { e -> _errorMessage.value = e.localizedMessage ?: "Could not save edits." }
        }
    }

    fun deleteContent(contentId: String) {
        viewModelScope.launch {
            repository.deleteContentItem(contentId)
                .onSuccess { _feedbackMessage.value = "Post removed." }
                .onFailure { e -> _errorMessage.value = e.localizedMessage ?: "Could not delete post." }
        }
    }

    // --- PLATFORMS ---
    fun updatePlatform(docId: String, handle: String, autoPublish: Boolean) {
        viewModelScope.launch {
            repository.updatePlatformConnection(docId, handle, autoPublish)
                .onSuccess { _feedbackMessage.value = "Platform settings saved." }
                .onFailure { e -> _errorMessage.value = e.localizedMessage ?: "Could not update platform." }
        }
    }

    // --- MEMORY & NOTIFICATIONS ---
    fun addMemory(category: MemoryCategory, title: String, content: String) {
        if (title.isBlank() || content.isBlank()) {
            _errorMessage.value = "Please enter both a short title and note."
            return
        }
        viewModelScope.launch {
            repository.addMemoryNote(category, title, content)
                .onSuccess { _feedbackMessage.value = "Saved to agent memory." }
                .onFailure { e -> _errorMessage.value = e.localizedMessage ?: "Could not save memory." }
        }
    }

    fun toggleMemory(id: String, active: Boolean) {
        viewModelScope.launch { repository.toggleMemoryActive(id, active) }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch { repository.deleteMemoryNote(id) }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    // --- SUPER ADMIN ---
    fun saveSystemConfig(
        textProvider: String,
        imageProvider: String,
        researchProvider: String,
        defaultLimit: Long,
        maintenanceMessage: String
    ) {
        viewModelScope.launch {
            repository.saveSystemConfig(
                textProvider, imageProvider, researchProvider, defaultLimit, maintenanceMessage
            ).onSuccess {
                _feedbackMessage.value = "Global system settings updated."
            }.onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Admin access required to save settings."
            }
        }
    }

    companion object {
        fun provideFactory(
            uid: String,
            displayName: String,
            db: FirebaseFirestore
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                JebvynxViewModel(
                    uid = uid,
                    userDisplayName = displayName,
                    repository = JebvynxRepository(db)
                )
            }
        }
    }
}

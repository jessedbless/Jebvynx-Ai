package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val ESTIMATE_DOC_TAG = "global"

class JebvynxRepository(
    private val db: FirebaseFirestore
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your workspace.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun brandDoc(uid: String) = userDoc(uid).collection("brand").document("profile")
    private fun agentDoc(uid: String) = userDoc(uid).collection("agent").document("config")
    private fun contentCol(uid: String) = userDoc(uid).collection("content")
    private fun platformsCol(uid: String) = userDoc(uid).collection("platforms")
    private fun logsCol(uid: String) = userDoc(uid).collection("logs")
    private fun memoryCol(uid: String) = userDoc(uid).collection("memory")
    private fun notificationsCol(uid: String) = userDoc(uid).collection("notifications")
    private fun systemConfigDoc() = db.collection("systemConfig").document(ESTIMATE_DOC_TAG)

    private fun <T> Flow<T>.guardFirestore(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- BOOTSTRAP WORKSPACE ---
    suspend fun ensureWorkspaceInitialized(defaultDisplayName: String): Result<Unit> {
        var currentPath = "users"
        return try {
            val uid = requireUserId()
            val safeName = defaultDisplayName.trim().ifBlank { "Creator" }.take(80)
            currentPath = "users/$uid"
            val workspaceSnap = userDoc(uid).get().await()
            if (!workspaceSnap.exists()) {
                userDoc(uid).set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "planTier" to "STARTER",
                        "onboardingCompleted" to false,
                        "aiCallsUsed" to 0L,
                        "imageCallsUsed" to 0L,
                        "monthlyAiLimit" to 120L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            currentPath = "users/$uid/agent/config"
            val agentSnap = agentDoc(uid).get().await()
            if (!agentSnap.exists()) {
                agentDoc(uid).set(
                    mapOf(
                        "userId" to uid,
                        "agentName" to "Jebvynx Pilot",
                        "status" to AgentStatus.ACTIVE.name,
                        "operatingMode" to OperatingMode.ASSISTED.name,
                        "objective" to "Grow genuine audience trust with consistent helpful content.",
                        "requireSensitiveApproval" to true,
                        "lastActivitySummary" to "Workspace created and protected.",
                        "nextActivitySummary" to "Complete your quick brand chat to unlock your AI helper.",
                        "cycleCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            currentPath = "users/$uid/platforms"
            val existingPlatforms = platformsCol(uid).get().await()
            if (existingPlatforms.isEmpty) {
                seedPlatformBoundaries(uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    private suspend fun seedPlatformBoundaries(uid: String) {
        val defaults = listOf(
            mapOf(
                "docId" to "instagram",
                "platformKey" to SocialPlatform.INSTAGRAM.name,
                "displayName" to "Instagram",
                "connectionStatus" to "APPROVAL_REQUIRED",
                "accountRequirement" to "Requires a Business or Creator account linked to a Facebook Page.",
                "approvalNote" to "Official publishing uses Meta Graph API OAuth + instagram_content_publish App Review."
            ),
            mapOf(
                "docId" to "facebook",
                "platformKey" to SocialPlatform.FACEBOOK.name,
                "displayName" to "Facebook Pages",
                "connectionStatus" to "APPROVAL_REQUIRED",
                "accountRequirement" to "Requires a Facebook Page (personal profiles do not allow API auto-posting).",
                "approvalNote" to "Official publishing uses Meta OAuth + pages_manage_posts App Review."
            ),
            mapOf(
                "docId" to "tiktok",
                "platformKey" to SocialPlatform.TIKTOK.name,
                "displayName" to "TikTok",
                "connectionStatus" to "APPROVAL_REQUIRED",
                "accountRequirement" to "Requires a TikTok Creator/Business account approved for Content Posting API.",
                "approvalNote" to "Unreviewed apps post as drafts/private only until TikTok audits your backend."
            ),
            mapOf(
                "docId" to "youtube",
                "platformKey" to SocialPlatform.YOUTUBE.name,
                "displayName" to "YouTube",
                "connectionStatus" to "NOT_CONNECTED",
                "accountRequirement" to "Requires a YouTube channel and Google OAuth 2.0 youtube.upload scope.",
                "approvalNote" to "API uploads require quota approval and backend OAuth token refresh handling."
            )
        )
        defaults.forEach { spec ->
            val docId = spec["docId"] as String
            platformsCol(uid).document(docId).set(
                mapOf(
                    "userId" to uid,
                    "platformKey" to spec["platformKey"]!!,
                    "displayName" to spec["displayName"]!!,
                    "handle" to "",
                    "connectionStatus" to spec["connectionStatus"]!!,
                    "autoPublishEnabled" to false,
                    "accountRequirement" to spec["accountRequirement"]!!,
                    "approvalNote" to spec["approvalNote"]!!,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // --- REAL-TIME STREAMS ---
    fun observeWorkspace(uid: String): Flow<WorkspaceProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap -> snap.toObject(WorkspaceProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestore(uid, OperationType.GET, path)
        )
    }

    fun observeBrand(uid: String): Flow<BrandProfile?> = flow {
        val path = "users/$uid/brand/profile"
        emitAll(
            brandDoc(uid).snapshots()
                .map { snap -> snap.toObject(BrandProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestore(uid, OperationType.GET, path)
        )
    }

    fun observeAgent(uid: String): Flow<AgentConfig?> = flow {
        val path = "users/$uid/agent/config"
        emitAll(
            agentDoc(uid).snapshots()
                .map { snap -> snap.toObject(AgentConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestore(uid, OperationType.GET, path)
        )
    }

    fun observeContent(uid: String): Flow<List<ContentItem>> = flow {
        val path = "users/$uid/content"
        emitAll(
            contentCol(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(ContentItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestore(uid, OperationType.LIST, path)
        )
    }

    fun observePlatforms(uid: String): Flow<List<PlatformConnection>> = flow {
        val path = "users/$uid/platforms"
        emitAll(
            platformsCol(uid)
                .snapshots()
                .map { snap -> snap.toObjects(PlatformConnection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestore(uid, OperationType.LIST, path)
        )
    }

    fun observeLogs(uid: String): Flow<List<ExecutionLog>> = flow {
        val path = "users/$uid/logs"
        emitAll(
            logsCol(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap -> snap.toObjects(ExecutionLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestore(uid, OperationType.LIST, path)
        )
    }

    fun observeMemory(uid: String): Flow<List<MemoryNote>> = flow {
        val path = "users/$uid/memory"
        emitAll(
            memoryCol(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(MemoryNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestore(uid, OperationType.LIST, path)
        )
    }

    fun observeNotifications(uid: String): Flow<List<AgentNotification>> = flow {
        val path = "users/$uid/notifications"
        emitAll(
            notificationsCol(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap -> snap.toObjects(AgentNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestore(uid, OperationType.LIST, path)
        )
    }

    fun observeSystemConfig(): Flow<SystemConfig?> = flow {
        val uid = requireUserId()
        val path = "systemConfig/$ESTIMATE_DOC_TAG"
        emitAll(
            systemConfigDoc().snapshots()
                .map { snap -> snap.toObject(SystemConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestore(uid, OperationType.GET, path)
        )
    }

    // --- MUTATIONS ---
    suspend fun saveBrandProfile(profile: BrandProfile, markOnboardingDone: Boolean): Result<Unit> {
        var path = "users/unknown/brand/profile"
        return try {
            val uid = requireUserId()
            val ref = brandDoc(uid)
            path = ref.path
            val existing = ref.get().await()
            val payload = mutableMapOf<String, Any?>(
                "brandName" to profile.brandName.trim().ifBlank { "My Brand" }.take(100),
                "businessSummary" to profile.businessSummary.trim().take(1200),
                "niche" to profile.niche.trim().take(150),
                "targetAudience" to profile.targetAudience.trim().take(600),
                "countryRegion" to profile.countryRegion.trim().take(120),
                "language" to profile.language.trim().ifBlank { "English" }.take(80),
                "contentGoal" to profile.contentGoal.trim().take(160),
                "contentStyle" to profile.contentStyle.trim().take(200),
                "brandIdentity" to profile.brandIdentity.trim().take(1000),
                "contentDirection" to profile.contentDirection.trim().take(1000),
                "communicationStyle" to profile.communicationStyle.trim().take(800),
                "visualIdentity" to profile.visualIdentity.trim().take(800),
                "zeroFollowerStrategy" to profile.zeroFollowerStrategy.trim().take(1800),
                "contentPillars" to profile.contentPillars.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(8),
                "boundaries" to profile.boundaries.trim().take(800),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                ref.update(payload.filterValues { it != null } as Map<String, Any>).await()
            } else {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload.filterValues { it != null } as Map<String, Any>).await()
            }

            if (markOnboardingDone) {
                userDoc(uid).update(
                    mapOf(
                        "onboardingCompleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAgentConfig(
        agentName: String? = null,
        status: AgentStatus? = null,
        operatingMode: OperatingMode? = null,
        objective: String? = null,
        requireSensitiveApproval: Boolean? = null,
        lastActivitySummary: String? = null,
        nextActivitySummary: String? = null,
        incrementCycle: Boolean = false
    ): Result<Unit> {
        var path = "users/unknown/agent/config"
        return try {
            val uid = requireUserId()
            val ref = agentDoc(uid)
            path = ref.path
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            agentName?.let { updates["agentName"] = it.trim().ifBlank { "Jebvynx Pilot" }.take(60) }
            status?.let { updates["status"] = it.name }
            operatingMode?.let { updates["operatingMode"] = it.name }
            objective?.let { updates["objective"] = it.trim().take(300) }
            requireSensitiveApproval?.let { updates["requireSensitiveApproval"] = it }
            lastActivitySummary?.let { updates["lastActivitySummary"] = it.trim().take(400) }
            nextActivitySummary?.let { updates["nextActivitySummary"] = it.trim().take(400) }
            if (incrementCycle) {
                updates["cycleCount"] = FieldValue.increment(1L)
                updates["lastCycleAt"] = FieldValue.serverTimestamp()
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementUsage(aiDelta: Long = 0L, imageDelta: Long = 0L): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (aiDelta > 0L) updates["aiCallsUsed"] = FieldValue.increment(aiDelta)
            if (imageDelta > 0L) updates["imageCallsUsed"] = FieldValue.increment(imageDelta)
            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createContentItem(item: ContentItem): Result<String> {
        var path = "users/unknown/content"
        return try {
            val uid = requireUserId()
            val ref = contentCol(uid).document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to item.title.trim().ifBlank { "Untitled Post" }.take(160),
                "caption" to item.caption.trim().take(3500),
                "hook" to item.hook.trim().take(400),
                "platform" to SocialPlatform.fromRaw(item.platform).name,
                "format" to ContentFormat.fromRaw(item.format).name,
                "pillar" to item.pillar.trim().ifBlank { "General" }.take(120),
                "hashtags" to item.hashtags.map { it.trim().take(50) }.filter { it.isNotEmpty() }.take(15),
                "visualPrompt" to item.visualPrompt.trim().take(1200),
                "scriptOutline" to item.scriptOutline.trim().take(2500),
                "status" to ContentStatus.fromRaw(item.status).name,
                "qualityScore" to item.qualityScore.coerceIn(0L, 100L),
                "qualitySummary" to item.qualitySummary.trim().take(800),
                "sensitiveFlag" to item.sensitiveFlag,
                "sensitiveReason" to item.sensitiveReason.trim().take(500),
                "researchBasis" to item.researchBasis.trim().take(800),
                "scheduledLabel" to item.scheduledLabel.trim().take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateContentStatus(contentId: String, status: ContentStatus): Result<Unit> {
        var path = "users/unknown/content/$contentId"
        return try {
            val uid = requireUserId()
            require(contentId.isNotBlank()) { "Content ID required" }
            val ref = contentCol(uid).document(contentId)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateContentText(
        contentId: String,
        title: String,
        caption: String,
        scheduledLabel: String
    ): Result<Unit> {
        var path = "users/unknown/content/$contentId"
        return try {
            val uid = requireUserId()
            val ref = contentCol(uid).document(contentId)
            path = ref.path
            ref.update(
                mapOf(
                    "title" to title.trim().ifBlank { "Untitled Post" }.take(160),
                    "caption" to caption.trim().take(3500),
                    "scheduledLabel" to scheduledLabel.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteContentItem(contentId: String): Result<Unit> {
        var path = "users/unknown/content/$contentId"
        return try {
            val uid = requireUserId()
            val ref = contentCol(uid).document(contentId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlatformConnection(
        docId: String,
        handle: String,
        autoPublishEnabled: Boolean
    ): Result<Unit> {
        var path = "users/unknown/platforms/$docId"
        return try {
            val uid = requireUserId()
            val ref = platformsCol(uid).document(docId)
            path = ref.path
            ref.update(
                mapOf(
                    "handle" to handle.trim().take(100),
                    "autoPublishEnabled" to autoPublishEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendLog(
        stepName: String,
        status: String,
        detail: String,
        durationMs: Long,
        cycleNumber: Long
    ): Result<Unit> {
        var path = "users/unknown/logs"
        return try {
            val uid = requireUserId()
            val ref = logsCol(uid).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "stepName" to stepName.trim().ifBlank { "Step" }.take(100),
                    "status" to if (status in listOf("OK", "WARNING", "ERROR")) status else "OK",
                    "detail" to detail.trim().take(1000),
                    "durationMs" to durationMs.coerceIn(0L, 600000L),
                    "cycleNumber" to cycleNumber.coerceIn(0L, 1000000L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMemoryNote(
        category: MemoryCategory,
        title: String,
        content: String,
        outcome: String = ""
    ): Result<Unit> {
        var path = "users/unknown/memory"
        return try {
            val uid = requireUserId()
            val ref = memoryCol(uid).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "category" to category.name,
                    "title" to title.trim().ifBlank { "Memory Note" }.take(140),
                    "content" to content.trim().ifBlank { "Updated direction" }.take(1200),
                    "outcome" to outcome.trim().take(600),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMemoryActive(memoryId: String, active: Boolean): Result<Unit> {
        var path = "users/unknown/memory/$memoryId"
        return try {
            val uid = requireUserId()
            val ref = memoryCol(uid).document(memoryId)
            path = ref.path
            ref.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemoryNote(memoryId: String): Result<Unit> {
        var path = "users/unknown/memory/$memoryId"
        return try {
            val uid = requireUserId()
            val ref = memoryCol(uid).document(memoryId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addNotification(
        title: String,
        message: String,
        severity: NotificationSeverity
    ): Result<Unit> {
        var path = "users/unknown/notifications"
        return try {
            val uid = requireUserId()
            val ref = notificationsCol(uid).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "Agent Update" }.take(120),
                    "message" to message.trim().ifBlank { "Your workspace has a new update." }.take(600),
                    "severity" to severity.name,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var path = "users/unknown/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            val ref = notificationsCol(uid).document(notificationId)
            path = ref.path
            ref.update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSystemConfig(
        textProvider: String,
        imageProvider: String,
        researchProvider: String,
        defaultLimit: Long,
        maintenanceMessage: String
    ): Result<Unit> {
        val path = "systemConfig/$ESTIMATE_DOC_TAG"
        return try {
            requireUserId()
            val ref = systemConfigDoc()
            val existing = ref.get().await()
            val updates = mutableMapOf<String, Any>(
                "activeTextProvider" to textProvider.trim().ifBlank { "gemini-4-hydrogen" }.take(100),
                "activeImageProvider" to imageProvider.trim().ifBlank { "gemini-nano-banana-2.1" }.take(100),
                "activeResearchProvider" to researchProvider.trim().ifBlank { "gemini-4-hydrogen" }.take(100),
                "defaultMonthlyAiLimit" to defaultLimit.coerceIn(10L, 100000L),
                "maintenanceMessage" to maintenanceMessage.trim().take(400),
                "oauthReadyPlatforms" to emptyList<String>(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                ref.update(updates).await()
            } else {
                updates["createdAt"] = FieldValue.serverTimestamp()
                ref.set(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}

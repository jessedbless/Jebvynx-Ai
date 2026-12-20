package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.BrandProfile
import com.example.data.ContentFormat
import com.example.data.ContentItem
import com.example.data.MemoryNote
import com.example.data.SocialPlatform
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "JebvynxAiEngine"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL = "gemini-nano-banana-2.1"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class ResearchOpportunity(
    val topic: String,
    val angle: String,
    val suggestedPlatform: SocialPlatform,
    val suggestedFormat: ContentFormat,
    val pillar: String,
    val whyItFits: String
)

data class GeneratedPostDraft(
    val title: String,
    val hook: String,
    val caption: String,
    val hashtags: List<String>,
    val visualPrompt: String,
    val scriptOutline: String,
    val qualityScore: Long,
    val qualitySummary: String,
    val sensitiveFlag: Boolean,
    val sensitiveReason: String,
    val researchBasis: String,
    val scheduledLabel: String
)

data class OnboardingAnswers(
    val promoteWhat: String,
    val aboutPage: String,
    val audience: String,
    val country: String,
    val language: String,
    val style: String,
    val goal: String
)

class JebvynxAiEngine {

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; trying fallback.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; trying fallback.", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun jsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 4096,
        sysPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(sysPrompt) },
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    // --- 1. Brand Profile Synthesis ---
    private val brandSchema = Schema.obj(
        properties = mapOf(
            "brandName" to Schema.string("Short friendly brand or page name"),
            "businessSummary" to Schema.string("2-sentence plain-language summary"),
            "niche" to Schema.string("Clear niche label"),
            "targetAudience" to Schema.string("Who this page helps and reaches"),
            "brandIdentity" to Schema.string("Brand personality and core promise"),
            "contentDirection" to Schema.string("What topics and formats to publish"),
            "communicationStyle" to Schema.string("Simple tone rules for writing captions"),
            "visualIdentity" to Schema.string("Color palette, framing, and photo mood guidance"),
            "zeroFollowerStrategy" to Schema.string("Honest starter plan for growing from 0 followers without gimmicks"),
            "contentPillars" to Schema.array(Schema.string(), "4 concise content pillar names"),
            "boundaries" to Schema.string("Topics to avoid or flag for human review")
        )
    )

    private val brandSystem = """
        You are Jebvynx, a friendly brand strategist helping everyday non-technical people build a genuine social media presence.
        Use simple, warm, clear everyday language with zero marketing jargon.
        Never promise guaranteed followers or viral growth.
        Output strictly valid JSON matching the requested schema.
    """.trimIndent()

    private val primaryBrandModel by lazy {
        jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, brandSchema, 4096, brandSystem)
    }
    private val fallbackBrandModel by lazy {
        jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, brandSchema, 4096, brandSystem)
    }

    suspend fun buildBrandProfile(answers: OnboardingAnswers): BrandProfile {
        val prompt = """
            Create a complete brand profile from these simple answers:
            - What they promote: ${answers.promoteWhat}
            - About their business/page: ${answers.aboutPage}
            - Who they want to reach: ${answers.audience}
            - Country/region: ${answers.country}
            - Language: ${answers.language}
            - Preferred content style: ${answers.style}
            - Main goal: ${answers.goal}
        """.trimIndent()

        val jsonText = runWithFallback(primaryBrandModel, fallbackBrandModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        val json = JSONObject(jsonText)
        val pillarsArray = json.optJSONArray("contentPillars")
        val pillars = mutableListOf<String>()
        if (pillarsArray != null) {
            for (i in 0 until minOf(pillarsArray.length(), 6)) {
                val p = pillarsArray.optString(i).trim()
                if (p.isNotEmpty()) pillars.add(p)
            }
        }
        if (pillars.isEmpty()) {
            pillars.addAll(listOf("Quick Tips", "Behind the Scenes", "Helpful Answers", "Community"))
        }

        return BrandProfile(
            brandName = json.optString("brandName", answers.promoteWhat.take(40)).ifBlank { "My Brand" },
            businessSummary = json.optString("businessSummary", answers.aboutPage),
            niche = json.optString("niche", answers.promoteWhat),
            targetAudience = json.optString("targetAudience", answers.audience),
            countryRegion = answers.country.ifBlank { "Global" },
            language = answers.language.ifBlank { "English" },
            contentGoal = answers.goal.ifBlank { "Build genuine awareness" },
            contentStyle = answers.style.ifBlank { "Helpful and friendly" },
            brandIdentity = json.optString("brandIdentity"),
            contentDirection = json.optString("contentDirection"),
            communicationStyle = json.optString("communicationStyle"),
            visualIdentity = json.optString("visualIdentity"),
            zeroFollowerStrategy = json.optString("zeroFollowerStrategy"),
            contentPillars = pillars,
            boundaries = json.optString("boundaries", "Flag financial, medical, legal, or political claims for human review.")
        )
    }

    // --- 2. Independent Niche Research ---
    private val researchSchema = Schema.obj(
        properties = mapOf(
            "opportunities" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "topic" to Schema.string("Specific post idea title"),
                        "angle" to Schema.string("Fresh approach that stands out"),
                        "suggestedPlatform" to Schema.enumeration(listOf("INSTAGRAM", "FACEBOOK", "TIKTOK", "YOUTUBE")),
                        "suggestedFormat" to Schema.enumeration(listOf("POST", "REEL_SHORT", "CAROUSEL", "STORY", "PROMO", "EDUCATION")),
                        "pillar" to Schema.string("Which content pillar this belongs to"),
                        "whyItFits" to Schema.string("Plain-language reason this helps the audience")
                    )
                ),
                "3 distinct content opportunities"
            ),
            "memoryLearning" to Schema.string("One short sentence strategy insight worth remembering")
        )
    )

    private val researchSystem = """
        You are an autonomous social media researcher inside Jebvynx Autopilot AI.
        Propose evergreen, helpful, non-repetitive content ideas relevant to the user's niche, country, and language.
        Do not fabricate live web search citations, trending numbers, or fake competitor metrics; clearly frame ideas as strategic topic opportunities.
    """.trimIndent()

    private val primaryResearchModel by lazy {
        jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, researchSchema, 4096, researchSystem)
    }
    private val fallbackResearchModel by lazy {
        jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, researchSchema, 4096, researchSystem)
    }

    suspend fun researchOpportunities(
        brand: BrandProfile,
        memories: List<MemoryNote>,
        recentTitles: List<String>
    ): Pair<List<ResearchOpportunity>, String> {
        val memoryText = memories.filter { it.active }.take(8)
            .joinToString("\n") { "- [${it.category}] ${it.title}: ${it.content}" }
            .ifBlank { "No prior memory notes yet." }
        val avoidTitles = recentTitles.take(12).joinToString("; ")
            .ifBlank { "None yet." }

        val prompt = """
            Brand: ${brand.brandName}
            Niche: ${brand.niche}
            Audience: ${brand.targetAudience}
            Region: ${brand.countryRegion} | Language: ${brand.language}
            Goal: ${brand.contentGoal}
            Style: ${brand.contentStyle}
            Pillars: ${brand.contentPillars.joinToString(", ")}
            Boundaries: ${brand.boundaries}

            Persistent Memory:
            $memoryText

            Avoid repeating these recent topics:
            $avoidTitles

            Generate 3 fresh, balanced content opportunities (mixing education, engagement, and gentle promotion).
        """.trimIndent()

        val jsonText = runWithFallback(primaryResearchModel, fallbackResearchModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        val json = JSONObject(jsonText)
        val arr = json.optJSONArray("opportunities")
        val list = mutableListOf<ResearchOpportunity>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    ResearchOpportunity(
                        topic = obj.optString("topic", "Helpful Niche Tip"),
                        angle = obj.optString("angle"),
                        suggestedPlatform = SocialPlatform.fromRaw(obj.optString("suggestedPlatform")),
                        suggestedFormat = ContentFormat.fromRaw(obj.optString("suggestedFormat")),
                        pillar = obj.optString("pillar", brand.contentPillars.firstOrNull() ?: "Quick Tips"),
                        whyItFits = obj.optString("whyItFits")
                    )
                )
            }
        }
        val learning = json.optString("memoryLearning", "Keep balancing helpful education with clear next steps.")
        return Pair(list, learning)
    }

    // --- 3. Content Generation + Autonomous Quality Control ---
    private val draftSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Short readable title for the content queue"),
            "hook" to Schema.string("Opening line that earns attention honestly"),
            "caption" to Schema.string("Ready-to-post caption in the user's preferred language and voice"),
            "hashtags" to Schema.array(Schema.string(), "Up to 8 relevant hashtags"),
            "visualPrompt" to Schema.string("Detailed prompt to create an accompanying image or graphic"),
            "scriptOutline" to Schema.string("Step-by-step outline for reel/short, carousel slides, or post layout"),
            "qualityScore" to Schema.integer("Self-review quality score from 0 to 100"),
            "qualitySummary" to Schema.string("Brief check covering clarity, brand match, grammar, and accuracy"),
            "sensitiveFlag" to Schema.boolean("True if topic touches finance, medical, legal, political, or high-stakes claims"),
            "sensitiveReason" to Schema.string("Empty string if not sensitive, otherwise brief explanation"),
            "researchBasis" to Schema.string("Short note explaining why this topic serves the audience"),
            "scheduledLabel" to Schema.string("Suggested posting window like 'Wed 6:00 PM local'")
        )
    )

    private val draftSystem = """
        You are Jebvynx Content Studio & Quality Control.
        Write clear, human-sounding social content matched to the user's brand voice and language.
        Perform an honest quality control check inside the same output:
        - Check relevance, clarity, grammar, copyright safety, and brand boundaries.
        - Set sensitiveFlag = true for any financial, medical, legal, political, or unverifiable factual claim so a human reviews it before sharing.
        - Never invent fake statistics, fake testimonials, or guaranteed promises.
    """.trimIndent()

    private val primaryDraftModel by lazy {
        jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, draftSchema, 6144, draftSystem)
    }
    private val fallbackDraftModel by lazy {
        jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, draftSchema, 6144, draftSystem)
    }

    suspend fun generatePostWithQualityCheck(
        brand: BrandProfile,
        platform: SocialPlatform,
        format: ContentFormat,
        pillar: String,
        topicRequest: String,
        memories: List<MemoryNote>
    ): GeneratedPostDraft {
        val memSnippet = memories.filter { it.active }.take(6)
            .joinToString("\n") { "- ${it.title}: ${it.content}" }
            .ifBlank { "No saved preferences yet." }

        val prompt = """
            Brand: ${brand.brandName} (${brand.niche})
            About: ${brand.businessSummary}
            Audience: ${brand.targetAudience} (${brand.countryRegion})
            Language: ${brand.language}
            Voice/Style: ${brand.communicationStyle.ifBlank { brand.contentStyle }}
            Visual Identity: ${brand.visualIdentity}
            Boundaries: ${brand.boundaries}

            Saved Memory:
            $memSnippet

            Target Platform: ${platform.displayName}
            Format: ${format.label}
            Content Pillar: $pillar
            Topic / Request: $topicRequest

            Generate one polished, ready-to-share piece of content and evaluate its quality and sensitivity honestly.
        """.trimIndent()

        val jsonText = runWithFallback(primaryDraftModel, fallbackDraftModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        val json = JSONObject(jsonText)
        val tagsArr = json.optJSONArray("hashtags")
        val tags = mutableListOf<String>()
        if (tagsArr != null) {
            for (i in 0 until minOf(tagsArr.length(), 10)) {
                val raw = tagsArr.optString(i).trim()
                if (raw.isNotEmpty()) tags.add(if (raw.startsWith("#")) raw else "#$raw")
            }
        }
        return GeneratedPostDraft(
            title = json.optString("title", topicRequest.take(60)).ifBlank { "New Post Idea" },
            hook = json.optString("hook"),
            caption = json.optString("caption"),
            hashtags = tags,
            visualPrompt = json.optString("visualPrompt"),
            scriptOutline = json.optString("scriptOutline"),
            qualityScore = json.optLong("qualityScore", 84L).coerceIn(0L, 100L),
            qualitySummary = json.optString("qualitySummary", "Reviewed for clarity and brand match."),
            sensitiveFlag = json.optBoolean("sensitiveFlag", false),
            sensitiveReason = json.optString("sensitiveReason"),
            researchBasis = json.optString("researchBasis", "Aligned with brand niche and audience goal."),
            scheduledLabel = json.optString("scheduledLabel", "Next best evening window")
        )
    }

    // --- 4. Runtime AI Image Generation (Nano Banana 2.1 — NO MOCK FALLBACK) ---
    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    suspend fun generateBrandVisual(visualPrompt: String): Bitmap {
        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            imageModel.generateContent(visualPrompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts
            ?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: throw IllegalStateException("No image was returned by $IMAGE_MODEL.")
    }

    fun toContentItem(
        draft: GeneratedPostDraft,
        platform: SocialPlatform,
        format: ContentFormat,
        pillar: String,
        status: String
    ): ContentItem = ContentItem(
        title = draft.title,
        hook = draft.hook,
        caption = draft.caption,
        platform = platform.name,
        format = format.name,
        pillar = pillar,
        hashtags = draft.hashtags,
        visualPrompt = draft.visualPrompt,
        scriptOutline = draft.scriptOutline,
        status = status,
        qualityScore = draft.qualityScore,
        qualitySummary = draft.qualitySummary,
        sensitiveFlag = draft.sensitiveFlag,
        sensitiveReason = draft.sensitiveReason,
        researchBasis = draft.researchBasis,
        scheduledLabel = draft.scheduledLabel
    )
}

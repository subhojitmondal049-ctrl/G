package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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

private const val TAG = "AdAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AdAiService {

    private val slideSchema = Schema.obj(
        properties = mapOf(
            "layout" to Schema.enumeration(
                values = SlideLayout.entries.map { it.name },
                description = "Slide visual layout type",
            ),
            "kicker" to Schema.string(description = "Short uppercase eyebrow label, 1-3 words"),
            "headline" to Schema.string(description = "Punchy advertising headline, max 8 words"),
            "subheadline" to Schema.string(description = "Supporting persuasion line, max 18 words"),
            "bullets" to Schema.array(
                items = Schema.string(),
                description = "0 to 3 crisp benefit bullets, each under 8 words",
            ),
            "cta" to Schema.string(description = "Short action phrase, 2-4 words"),
            "visualPrompt" to Schema.string(description = "Art direction prompt describing ideal commercial photo/visual for this slide"),
            "speakerNote" to Schema.string(description = "Concise 1-2 sentence presenter talking point for pitching this slide live"),
        ),
    )

    private val deckSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Campaign deck title, 3-6 words"),
            "tagline" to Schema.string(description = "Signature one-line campaign tagline"),
            "slides" to Schema.array(
                items = slideSchema,
                description = "Ordered ad presentation slides",
            ),
        ),
    )

    private val rewriteSlideSchema = Schema.obj(
        properties = mapOf(
            "kicker" to Schema.string(description = "Short uppercase eyebrow label, 1-3 words"),
            "headline" to Schema.string(description = "Rewritten headline, max 8 words"),
            "subheadline" to Schema.string(description = "Rewritten supporting copy, max 18 words"),
            "bullets" to Schema.array(
                items = Schema.string(),
                description = "0 to 3 crisp benefit bullets",
            ),
            "cta" to Schema.string(description = "Short call to action, 2-4 words"),
            "speakerNote" to Schema.string(description = "Updated presenter talking point"),
        ),
    )

    private val systemPrompt = content {
        text(
            "You are a senior creative director at an elite advertising agency. " +
                "Generate razor-sharp, presentation-ready ad decks with distinctive hooks, " +
                "concise copy that looks gorgeous on large slides, actionable CTAs, " +
                "rich visual art direction prompts, and confident live presenter notes. " +
                "Avoid generic buzzwords, emojis, or filler prose."
        )
    }

    private fun deckConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = deckSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun rewriteConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = rewriteSlideSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    // Primary flagship model (LOW thinking to prevent tail timeouts)
    private val primaryDeckModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = deckConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    // Automatic failover model for transient latency/503/429
    private val fallbackDeckModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = deckConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private val primaryRewriteModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = rewriteConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackRewriteModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = rewriteConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val imageModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            },
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateDeck(
        request: AdGenerationRequest,
        productBitmap: Bitmap? = null,
        onStatus: (String) -> Unit = {},
    ): AdDeck {
        val promptText = buildString {
            appendLine("Create a ${request.platform.slideCount}-slide advertising presentation.")
            appendLine("Brand / Product: ${request.brandName.trim()}")
            appendLine("Offer & Brief: ${request.productBrief.trim()}")
            appendLine("Format: ${request.platform.label} (${request.platform.description})")
            appendLine("Tone: ${request.tone.label} — ${request.tone.guidance}")
            if (productBitmap != null) {
                appendLine(
                    "A real product photo is attached. Observe its visual mood, materials, " +
                        "colors, and subject carefully and tailor headlines, visual art direction prompts, " +
                        "and storytelling directly to what appears in the photo."
                )
            }
            appendLine(
                "Ensure slide progression moves purposefully: open with HERO, build with FEATURE and " +
                    "SOCIAL_PROOF or OFFER, and finish with a decisive CTA slide."
            )
        }

        val promptContent: Content = content {
            if (productBitmap != null) {
                image(productBitmap)
            }
            text(promptText)
        }

        onStatus("Crafting campaign angle...")
        val jsonString = runWithFallback(
            primary = primaryDeckModel,
            fallback = fallbackDeckModel,
        ) { model ->
            val buffer = StringBuilder()
            var announcedCopy = false
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    if (!announcedCopy && buffer.length > 60) {
                        announcedCopy = true
                        onStatus("Writing slides & art direction...")
                    }
                }
            }
            buffer.toString()
        }

        check(jsonString.isNotBlank()) { "Model returned an empty response. Please try again." }
        onStatus("Assembling presentation...")
        return parseDeckJson(jsonString, request)
    }

    private fun parseDeckJson(jsonString: String, request: AdGenerationRequest): AdDeck {
        val root = JSONObject(jsonString)
        val title = root.optString("title").trim().take(120)
            .ifBlank { "${request.brandName.trim()} Campaign" }
        val tagline = root.optString("tagline").trim().take(160)
        val slidesJson = root.getJSONArray("slides")

        val slides = buildList {
            for (i in 0 until slidesJson.length().coerceAtMost(8)) {
                val obj = slidesJson.getJSONObject(i)
                val bulletsArr = obj.optJSONArray("bullets")
                val bullets = buildList {
                    if (bulletsArr != null) {
                        for (b in 0 until bulletsArr.length().coerceAtMost(5)) {
                            val value = bulletsArr.optString(b).trim()
                            if (value.isNotBlank()) add(value.take(120))
                        }
                    }
                }
                add(
                    AdSlide(
                        layout = SlideLayout.fromRaw(obj.optString("layout")).name,
                        kicker = obj.optString("kicker").trim().uppercase().take(60),
                        headline = obj.optString("headline").trim().take(120),
                        subheadline = obj.optString("subheadline").trim().take(240),
                        bullets = bullets,
                        cta = obj.optString("cta").trim().take(60),
                        visualPrompt = obj.optString("visualPrompt").trim().take(400),
                        speakerNote = obj.optString("speakerNote").trim().take(400),
                    )
                )
            }
        }

        check(slides.isNotEmpty()) { "Generated presentation contained no slides." }

        return AdDeck(
            title = title,
            brandName = request.brandName.trim().take(80),
            productBrief = request.productBrief.trim().take(600),
            platform = request.platform.name,
            tone = request.tone.name,
            themeId = request.themeId,
            tagline = tagline,
            slides = slides,
        )
    }

    suspend fun rewriteSlide(
        deck: AdDeck,
        slide: AdSlide,
        style: RewriteStyle,
    ): AdSlide {
        val prompt = buildString {
            appendLine("Rewrite this single ad presentation slide for ${deck.brandName}.")
            appendLine("Campaign Brief: ${deck.productBrief}")
            appendLine("Brand Tone: ${deck.toneEnum.label}")
            appendLine("Rewrite Goal: ${style.instruction}")
            appendLine("Current Kicker: ${slide.kicker}")
            appendLine("Current Headline: ${slide.headline}")
            appendLine("Current Subheadline: ${slide.subheadline}")
            appendLine("Current Bullets: ${slide.bullets.joinToString(" | ")}")
            appendLine("Current CTA: ${slide.cta}")
            appendLine("Current Speaker Note: ${slide.speakerNote}")
        }

        val jsonString = runWithFallback(
            primary = primaryRewriteModel,
            fallback = fallbackRewriteModel,
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        check(jsonString.isNotBlank()) { "Model returned an empty rewrite." }
        val obj = JSONObject(jsonString)
        val bulletsArr = obj.optJSONArray("bullets")
        val bullets = buildList {
            if (bulletsArr != null) {
                for (b in 0 until bulletsArr.length().coerceAtMost(5)) {
                    val value = bulletsArr.optString(b).trim()
                    if (value.isNotBlank()) add(value.take(120))
                }
            }
        }
        return slide.copy(
            kicker = obj.optString("kicker", slide.kicker).trim().uppercase().take(60),
            headline = obj.optString("headline", slide.headline).trim().take(120),
            subheadline = obj.optString("subheadline", slide.subheadline).trim().take(240),
            bullets = bullets,
            cta = obj.optString("cta", slide.cta).trim().take(60),
            speakerNote = obj.optString("speakerNote", slide.speakerNote).trim().take(400),
        )
    }

    suspend fun generateSlideVisual(
        brandName: String,
        slide: AdSlide,
    ): Bitmap {
        val prompt = buildString {
            append("Commercial advertising photography for ")
            append(brandName)
            append(". ")
            append(slide.visualPrompt.ifBlank { slide.headline })
            append(" Editorial art direction, dramatic studio lighting, ultra-clean composition, no text, no watermarks, no logos.")
        }

        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            imageModel.generateContent(prompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()

        return imagePart?.image
            ?: error("No visual was returned by the image model.")
    }
}

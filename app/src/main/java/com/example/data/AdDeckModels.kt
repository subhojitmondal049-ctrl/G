package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AdPlatform(
    val label: String,
    val shortLabel: String,
    val slideCount: Int,
    val description: String,
) {
    PITCH_DECK("Pitch Deck", "Pitch", 5, "5-slide agency campaign pitch"),
    INSTAGRAM_CAROUSEL("Social Carousel", "Carousel", 5, "Swipeable 5-card feed story"),
    VIDEO_STORYBOARD("Video Storyboard", "Video", 5, "Hook-to-CTA 30s spot script"),
    PRINT_BILLBOARD("Hero & Print", "Print", 4, "High-impact outdoor & press suite");

    companion object {
        fun fromRaw(raw: String?): AdPlatform =
            entries.firstOrNull { it.name == raw } ?: PITCH_DECK
    }
}

enum class AdTone(
    val label: String,
    val guidance: String,
) {
    BOLD("Bold", "Punchy, high-energy, unmistakable conviction, short rhythmic sentences"),
    LUXURY("Luxury", "Minimalist, refined, understated prestige, sensory vocabulary"),
    PLAYFUL("Playful", "Clever, warm, witty, memorable wordplay, approachable energy"),
    CORPORATE("Executive", "Sharp, credible, outcome-driven, metric-focused clarity");

    companion object {
        fun fromRaw(raw: String?): AdTone =
            entries.firstOrNull { it.name == raw } ?: BOLD
    }
}

enum class SlideLayout(val label: String) {
    HERO("Hero"),
    FEATURE("Spotlight"),
    SOCIAL_PROOF("Proof"),
    OFFER("Offer"),
    CTA("Action");

    companion object {
        fun fromRaw(raw: String?): SlideLayout =
            entries.firstOrNull { it.name == raw } ?: HERO
    }
}

enum class RewriteStyle(val label: String, val instruction: String) {
    PUNCHIER("Punchier", "Make the headline sharper, bolder, and more memorable with stronger verbs."),
    SHORTER("Shorter", "Tighten every line to be ultra-scannable while keeping maximum impact."),
    URGENT("Urgent", "Add genuine immediacy and compelling FOMO without sounding spammy."),
}

@Keep
@IgnoreExtraProperties
data class AdSlide(
    val layout: String = SlideLayout.HERO.name,
    val kicker: String = "",
    val headline: String = "",
    val subheadline: String = "",
    val bullets: List<String> = emptyList(),
    val cta: String = "",
    val visualPrompt: String = "",
    val speakerNote: String = "",
) {
    fun toMap(): Map<String, Any> = mapOf(
        "layout" to SlideLayout.fromRaw(layout).name,
        "kicker" to kicker.take(60),
        "headline" to headline.take(120),
        "subheadline" to subheadline.take(240),
        "bullets" to bullets.take(5).map { it.take(120) },
        "cta" to cta.take(60),
        "visualPrompt" to visualPrompt.take(400),
        "speakerNote" to speakerNote.take(400),
    )

    val layoutEnum: SlideLayout
        get() = SlideLayout.fromRaw(layout)
}

@Keep
@IgnoreExtraProperties
data class AdDeck(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val brandName: String = "",
    val productBrief: String = "",
    val platform: String = AdPlatform.PITCH_DECK.name,
    val tone: String = AdTone.BOLD.name,
    val themeId: String = "OBSIDIAN_CORAL",
    val tagline: String = "",
    val slides: List<AdSlide> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val platformEnum: AdPlatform
        get() = AdPlatform.fromRaw(platform)

    val toneEnum: AdTone
        get() = AdTone.fromRaw(tone)
}

data class AdGenerationRequest(
    val brandName: String,
    val productBrief: String,
    val platform: AdPlatform,
    val tone: AdTone,
    val themeId: String,
    val hasProductPhoto: Boolean = false,
)

package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

data class QuickIdeaPreset(
    val chipLabel: String,
    val brandName: String,
    val brief: String,
    val platform: AdPlatform,
    val tone: AdTone,
    val themeId: String,
)

data class DeckTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val brandSuggestion: String,
    val briefSuggestion: String,
    val platform: AdPlatform,
    val tone: AdTone,
    val themeId: String,
    @DrawableRes val imageRes: Int?,
    val badge: String,
)

val QuickIdeaPresets = listOf(
    QuickIdeaPreset(
        chipLabel = "Coffee Launch",
        brandName = "Solstice Brew",
        brief = "Cold-pressed espresso cans with zero refined sugar and 200mg natural caffeine for creators.",
        platform = AdPlatform.PITCH_DECK,
        tone = AdTone.BOLD,
        themeId = "OBSIDIAN_CORAL",
    ),
    QuickIdeaPreset(
        chipLabel = "Fitness App",
        brandName = "Tempo Run",
        brief = "Adaptive 20-minute guided outdoor workouts that match coaching pace to your favorite playlist.",
        platform = AdPlatform.INSTAGRAM_CAROUSEL,
        tone = AdTone.BOLD,
        themeId = "COBALT_STUDIO",
    ),
    QuickIdeaPreset(
        chipLabel = "Weekend Sale",
        brandName = "Atelier Linen",
        brief = "48-hour seasonal drop: 30% off breathable Belgian linen bedding sets with free express shipping.",
        platform = AdPlatform.PRINT_BILLBOARD,
        tone = AdTone.LUXURY,
        themeId = "EDITORIAL_CREAM",
    ),
    QuickIdeaPreset(
        chipLabel = "SaaS Demo",
        brandName = "LedgerFlow",
        brief = "Automated invoice matching and instant cashflow forecasting built for independent studios.",
        platform = AdPlatform.VIDEO_STORYBOARD,
        tone = AdTone.CORPORATE,
        themeId = "EMERALD_FRESH",
    ),
)

val StarterTemplates = listOf(
    DeckTemplate(
        id = "product_launch",
        title = "Flagship Product Launch",
        subtitle = "Hero reveal, standout craftsmanship, proof point, scarcity offer, and bold closing CTA.",
        brandSuggestion = "Verve Audio",
        briefSuggestion = "Sculptural wireless studio headphones with 50-hour battery and warm spatial acoustics.",
        platform = AdPlatform.PITCH_DECK,
        tone = AdTone.LUXURY,
        themeId = "EDITORIAL_CREAM",
        imageRes = R.drawable.img_template_launch,
        badge = "5 SLIDES • PITCH",
    ),
    DeckTemplate(
        id = "social_carousel",
        title = "High-Save Social Carousel",
        subtitle = "Thumb-stopping hook card followed by swipeable benefits and a shareable final offer.",
        brandSuggestion = "Kindred Matcha",
        briefSuggestion = "Ceremonial-grade single-origin matcha whisk starter kit designed for calm morning rituals.",
        platform = AdPlatform.INSTAGRAM_CAROUSEL,
        tone = AdTone.PLAYFUL,
        themeId = "COBALT_STUDIO",
        imageRes = R.drawable.img_template_social,
        badge = "5 CARDS • SOCIAL",
    ),
    DeckTemplate(
        id = "video_spot",
        title = "30-Second Video Storyboard",
        subtitle = "Scene-by-scene hook, tension, product reveal, proof moment, and high-converting end frame.",
        brandSuggestion = "Pulse Cycle",
        briefSuggestion = "Ultra-light foldable electric commuter bike built for tight city apartments.",
        platform = AdPlatform.VIDEO_STORYBOARD,
        tone = AdTone.BOLD,
        themeId = "OBSIDIAN_CORAL",
        imageRes = R.drawable.img_studio_banner,
        badge = "5 SCENES • VIDEO",
    ),
    DeckTemplate(
        id = "flash_sale",
        title = "Limited Flash Sale Suite",
        subtitle = "High-contrast outdoor billboard headlines engineered for instant 3-second comprehension.",
        brandSuggestion = "Nordic Roast",
        briefSuggestion = "Summer subscriber drop: save 35% on small-batch single-origin coffee deliveries.",
        platform = AdPlatform.PRINT_BILLBOARD,
        tone = AdTone.BOLD,
        themeId = "SUNSET_GOLD",
        imageRes = R.drawable.img_auth_hero,
        badge = "4 BOARDS • PRINT",
    ),
)

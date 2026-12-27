package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Editorial Warm Gallery Paper (Light) & Screening Room (Dark)
val VermilionCoral = Color(0xFFE8452A)
val VermilionCoralDark = Color(0xFFFF6B52)
val VermilionContainer = Color(0xFFFFE5DF)
val VermilionContainerDark = Color(0xFF54180E)

val ElectricCobalt = Color(0xFF2948FF)
val ElectricCobaltDark = Color(0xFF7B93FF)
val CobaltContainer = Color(0xFFE3E8FF)
val CobaltContainerDark = Color(0xFF142466)

val WarmGalleryBg = Color(0xFFF7F5F0)
val CrispSurface = Color(0xFFFFFFFF)
val SoftStoneSurface = Color(0xFFEDEAE2)
val WarmDivider = Color(0xFFDED9CE)
val ObsidianInk = Color(0xFF111318)
val CharcoalMuted = Color(0xFF565A64)

val ScreeningRoomBg = Color(0xFF0E1015)
val ScreeningSurface = Color(0xFF171A22)
val ScreeningElevated = Color(0xFF212632)
val ScreeningDivider = Color(0xFF2C3240)
val CreamInk = Color(0xFFF5F2EC)
val SlateMuted = Color(0xFF9EA4B2)

val StatusSuccess = Color(0xFF15803D)
val StatusError = Color(0xFFB91C1C)
val StatusErrorDark = Color(0xFFFF897D)
val StatusErrorContainer = Color(0xFFFFE4E1)
val StatusErrorContainerDark = Color(0xFF5A1612)

// Slide presentation palette presets
data class SlidePalette(
    val id: String,
    val label: String,
    val background: Color,
    val surface: Color,
    val onBackground: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val secondaryAccent: Color,
    val divider: Color,
)

val SlidePalettes: Map<String, SlidePalette> = mapOf(
    "OBSIDIAN_CORAL" to SlidePalette(
        id = "OBSIDIAN_CORAL",
        label = "Obsidian",
        background = Color(0xFF111318),
        surface = Color(0xFF1D212B),
        onBackground = Color(0xFFF7F5F0),
        muted = Color(0xFFA7ADBC),
        accent = Color(0xFFFF593D),
        onAccent = Color(0xFFFFFFFF),
        secondaryAccent = Color(0xFF5B7AFF),
        divider = Color(0xFF2E3443),
    ),
    "EDITORIAL_CREAM" to SlidePalette(
        id = "EDITORIAL_CREAM",
        label = "Editorial",
        background = Color(0xFFF7F3EB),
        surface = Color(0xFFFFFFFF),
        onBackground = Color(0xFF131418),
        muted = Color(0xFF5F6169),
        accent = Color(0xFFE8452A),
        onAccent = Color(0xFFFFFFFF),
        secondaryAccent = Color(0xFF111318),
        divider = Color(0xFFE0D9CC),
    ),
    "COBALT_STUDIO" to SlidePalette(
        id = "COBALT_STUDIO",
        label = "Cobalt",
        background = Color(0xFF1A34D8),
        surface = Color(0xFF2543F0),
        onBackground = Color(0xFFFFFFFF),
        muted = Color(0xFFD2DBFF),
        accent = Color(0xFFFFD84D),
        onAccent = Color(0xFF111318),
        secondaryAccent = Color(0xFFFF6B52),
        divider = Color(0xFF425CFF),
    ),
    "EMERALD_FRESH" to SlidePalette(
        id = "EMERALD_FRESH",
        label = "Emerald",
        background = Color(0xFF0D2E24),
        surface = Color(0xFF154234),
        onBackground = Color(0xFFF1F7F4),
        muted = Color(0xFFA4C3B7),
        accent = Color(0xFF5EF0A5),
        onAccent = Color(0xFF0A241C),
        secondaryAccent = Color(0xFFFFDF73),
        divider = Color(0xFF245947),
    ),
    "SUNSET_GOLD" to SlidePalette(
        id = "SUNSET_GOLD",
        label = "Sunset",
        background = Color(0xFFFFF0DE),
        surface = Color(0xFFFFFFFF),
        onBackground = Color(0xFF221610),
        muted = Color(0xFF705344),
        accent = Color(0xFFD94A1E),
        onAccent = Color(0xFFFFFFFF),
        secondaryAccent = Color(0xFFE8A217),
        divider = Color(0xFFEDD6BE),
    ),
)

fun slidePaletteFor(themeId: String): SlidePalette =
    SlidePalettes[themeId] ?: SlidePalettes.getValue("OBSIDIAN_CORAL")

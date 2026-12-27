package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = VermilionCoral,
    onPrimary = Color.White,
    primaryContainer = VermilionContainer,
    onPrimaryContainer = Color(0xFF4A1006),
    secondary = ElectricCobalt,
    onSecondary = Color.White,
    secondaryContainer = CobaltContainer,
    onSecondaryContainer = Color(0xFF0A1B66),
    tertiary = ObsidianInk,
    onTertiary = Color.White,
    background = WarmGalleryBg,
    onBackground = ObsidianInk,
    surface = WarmGalleryBg,
    onSurface = ObsidianInk,
    surfaceVariant = SoftStoneSurface,
    onSurfaceVariant = CharcoalMuted,
    surfaceContainerLowest = CrispSurface,
    surfaceContainerLow = Color(0xFFFAF8F4),
    surfaceContainer = CrispSurface,
    surfaceContainerHigh = SoftStoneSurface,
    surfaceContainerHighest = Color(0xFFE3DED3),
    outline = WarmDivider,
    outlineVariant = Color(0xFFE5E0D6),
    error = StatusError,
    onError = Color.White,
    errorContainer = StatusErrorContainer,
    onErrorContainer = Color(0xFF5A0F0A),
)

private val DarkColorScheme = darkColorScheme(
    primary = VermilionCoralDark,
    onPrimary = Color(0xFF280702),
    primaryContainer = VermilionContainerDark,
    onPrimaryContainer = Color(0xFFFFDBD3),
    secondary = ElectricCobaltDark,
    onSecondary = Color(0xFF0B174D),
    secondaryContainer = CobaltContainerDark,
    onSecondaryContainer = Color(0xFFDDE3FF),
    tertiary = CreamInk,
    onTertiary = ObsidianInk,
    background = ScreeningRoomBg,
    onBackground = CreamInk,
    surface = ScreeningRoomBg,
    onSurface = CreamInk,
    surfaceVariant = ScreeningElevated,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = Color(0xFF0A0C10),
    surfaceContainerLow = ScreeningRoomBg,
    surfaceContainer = ScreeningSurface,
    surfaceContainerHigh = ScreeningElevated,
    surfaceContainerHighest = Color(0xFF2B3140),
    outline = ScreeningDivider,
    outlineVariant = Color(0xFF242936),
    error = StatusErrorDark,
    onError = Color(0xFF3E0A07),
    errorContainer = StatusErrorContainerDark,
    onErrorContainer = Color(0xFFFFDAD5),
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AdDeckTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}

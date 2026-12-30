package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class ReaderPalette(
    val correct: Color,
    val correctContainer: Color,
    val onCorrectContainer: Color,
    val incorrect: Color,
    val incorrectContainer: Color,
    val onIncorrectContainer: Color,
    val highlightYellow: Color,
    val highlightGreen: Color,
    val highlightPink: Color,
    val quoteSpotlight: Color,
    val isDark: Boolean
)

val LocalReaderPalette = staticCompositionLocalOf {
    ReaderPalette(
        correct = CorrectGreen,
        correctContainer = CorrectGreenContainer,
        onCorrectContainer = OnCorrectGreenContainer,
        incorrect = IncorrectRed,
        incorrectContainer = IncorrectRedContainer,
        onIncorrectContainer = OnIncorrectRedContainer,
        highlightYellow = HighlightYellowLight,
        highlightGreen = HighlightGreenLight,
        highlightPink = HighlightPinkLight,
        quoteSpotlight = QuoteSpotlightLight,
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = InkTeal,
    onPrimary = Color.White,
    primaryContainer = InkTealContainer,
    onPrimaryContainer = OnInkTealContainer,
    secondary = WarmAmber,
    onSecondary = Color.White,
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = OnWarmAmberContainer,
    tertiary = ScholarSlate,
    onTertiary = Color.White,
    tertiaryContainer = ScholarSlateContainer,
    onTertiaryContainer = OnScholarSlateContainer,
    background = PaperBackground,
    onBackground = InkText,
    surface = PaperSurface,
    onSurface = InkText,
    surfaceVariant = PaperSurfaceMuted,
    onSurfaceVariant = InkTextMuted,
    surfaceContainerLowest = PaperSurface,
    surfaceContainerLow = PaperBackground,
    surfaceContainer = PaperSurfaceMuted,
    surfaceContainerHigh = PaperSurfaceElevated,
    outline = HairlineStrongLight,
    outlineVariant = HairlineLight,
    error = IncorrectRed,
    onError = Color.White,
    errorContainer = IncorrectRedContainer,
    onErrorContainer = OnIncorrectRedContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = TealGlow,
    onPrimary = OnTealGlow,
    primaryContainer = TealGlowContainer,
    onPrimaryContainer = OnTealGlowContainer,
    secondary = AmberGlow,
    onSecondary = OnAmberGlow,
    secondaryContainer = AmberGlowContainer,
    onSecondaryContainer = OnAmberGlowContainer,
    tertiary = SlateGlow,
    onTertiary = OnSlateGlow,
    tertiaryContainer = SlateGlowContainer,
    onTertiaryContainer = OnSlateGlowContainer,
    background = NightBackground,
    onBackground = ParchmentText,
    surface = NightSurface,
    onSurface = ParchmentText,
    surfaceVariant = NightSurfaceMuted,
    onSurfaceVariant = ParchmentMuted,
    surfaceContainerLowest = NightBackground,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurfaceMuted,
    surfaceContainerHigh = NightSurfaceElevated,
    outline = HairlineStrongDark,
    outlineVariant = HairlineDark,
    error = IncorrectRedDark,
    onError = Color(0xFF3E0A0A),
    errorContainer = IncorrectRedContainerDark,
    onErrorContainer = OnIncorrectRedContainerDark
)

@Composable
fun CloseReadTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val readerPalette = if (darkTheme) {
        ReaderPalette(
            correct = CorrectGreenDark,
            correctContainer = CorrectGreenContainerDark,
            onCorrectContainer = OnCorrectGreenContainerDark,
            incorrect = IncorrectRedDark,
            incorrectContainer = IncorrectRedContainerDark,
            onIncorrectContainer = OnIncorrectRedContainerDark,
            highlightYellow = HighlightYellowDark,
            highlightGreen = HighlightGreenDark,
            highlightPink = HighlightPinkDark,
            quoteSpotlight = QuoteSpotlightDark,
            isDark = true
        )
    } else {
        ReaderPalette(
            correct = CorrectGreen,
            correctContainer = CorrectGreenContainer,
            onCorrectContainer = OnCorrectGreenContainer,
            incorrect = IncorrectRed,
            incorrectContainer = IncorrectRedContainer,
            onIncorrectContainer = OnIncorrectRedContainer,
            highlightYellow = HighlightYellowLight,
            highlightGreen = HighlightGreenLight,
            highlightPink = HighlightPinkLight,
            quoteSpotlight = QuoteSpotlightLight,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalReaderPalette provides readerPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SoundBoxDarkColorScheme = darkColorScheme(
    primary = DeckACyan,
    onPrimary = ConsoleBackgroundDeep,
    primaryContainer = DeckACyanDim,
    onPrimaryContainer = TextPrimary,
    secondary = DeckBCrimson,
    onSecondary = TextPrimary,
    secondaryContainer = DeckBCrimsonDim,
    onSecondaryContainer = TextPrimary,
    tertiary = FilterAmber,
    onTertiary = ConsoleBackgroundDeep,
    background = ConsoleBackground,
    onBackground = TextPrimary,
    surface = ConsoleElevatedCard,
    onSurface = TextPrimary,
    surfaceVariant = ConsoleControlSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ConsoleBackgroundDeep,
    surfaceContainerLow = ConsoleDeckSurface,
    surfaceContainer = ConsoleElevatedCard,
    surfaceContainerHigh = ConsoleControlSurface,
    surfaceContainerHighest = ConsoleControlPressed,
    outline = ConsoleBorder,
    outlineVariant = ConsoleBorderSubtle,
    error = DeckBCrimson,
    onError = TextPrimary
)

val SoundBoxShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun SoundBoxTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SoundBoxDarkColorScheme,
        typography = SoundBoxTypography,
        shapes = SoundBoxShapes,
        content = content
    )
}

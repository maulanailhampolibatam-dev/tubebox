package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TubeBoxColorScheme =
  lightColorScheme(
    primary = SlateAccent,
    onPrimary = Color.White,
    primaryContainer = SlateAccentContainer,
    onPrimaryContainer = SlateAccentOnContainer,
    secondary = TextPrimary,
    onSecondary = Color.White,
    secondaryContainer = SoftNeutralSurface,
    onSecondaryContainer = TextPrimary,
    tertiary = DoneGreen,
    onTertiary = Color.White,
    tertiaryContainer = DoneGreenContainer,
    onTertiaryContainer = DoneGreen,
    background = OffWhiteBackground,
    onBackground = TextPrimary,
    surface = PureWhiteSurface,
    onSurface = TextPrimary,
    surfaceVariant = SoftNeutralSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = PureWhiteSurface,
    surfaceContainerLow = PureWhiteSurface,
    surfaceContainer = OffWhiteBackground,
    surfaceContainerHigh = SoftNeutralSurface,
    surfaceContainerHighest = SubtleBorder,
    outline = StrongBorder,
    outlineVariant = SubtleBorder,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerRedContainer,
    onErrorContainer = DangerRed,
  )

// Restrained editorial corner radii (no extreme pills on cards/dialogs)
val TubeBoxShapes =
  Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
  )

@Composable
fun TubeBoxTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = TubeBoxColorScheme,
    typography = Typography,
    shapes = TubeBoxShapes,
    content = content,
  )
}

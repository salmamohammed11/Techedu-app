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

private val TechEduDarkColorScheme = darkColorScheme(
    primary = IndigoLightPrimary,
    onPrimary = NavyDeep,
    primaryContainer = IndigoDeep,
    onPrimaryContainer = InkLight,
    secondary = CyanSpark,
    onSecondary = NavyDeep,
    secondaryContainer = Color(0xFF0E3A4D),
    onSecondaryContainer = CyanSoft,
    tertiary = EmeraldSuccess,
    background = NavyBackgroundDark,
    onBackground = InkLight,
    surface = NavySurfaceDark,
    onSurface = InkLight,
    surfaceVariant = NavyCardDark,
    onSurfaceVariant = InkMutedDark,
    outline = OutlineDark,
    error = CoralError,
    onError = Color.White,
    errorContainer = Color(0xFF4C1111),
    onErrorContainer = CoralContainer
)

private val TechEduLightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = IndigoDeep,
    secondary = CyanSpark,
    onSecondary = Color.White,
    secondaryContainer = CyanSoft,
    onSecondaryContainer = Color(0xFF0E4A5C),
    tertiary = EmeraldSuccess,
    background = SurfaceLavender,
    onBackground = InkPrimary,
    surface = SurfaceCardLight,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceMutedLight,
    onSurfaceVariant = InkSecondary,
    outline = OutlineLight,
    error = CoralError,
    onError = Color.White,
    errorContainer = CoralContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val TechEduShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TechEduTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TechEduDarkColorScheme else TechEduLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = TechEduShapes,
        content = content
    )
}

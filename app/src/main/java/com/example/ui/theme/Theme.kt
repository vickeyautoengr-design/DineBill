package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DineBillLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = SaffronSecondary,
    onSecondary = OnSaffronSecondary,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = OnSaffronContainer,
    tertiary = UpiTealTertiary,
    onTertiary = OnUpiTealTertiary,
    tertiaryContainer = UpiTealContainer,
    onTertiaryContainer = OnUpiTealContainer,
    background = BackgroundWhite,
    onBackground = InkDark,
    surface = SurfaceWhite,
    onSurface = InkDark,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = BackgroundWhite,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceSubtle,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = OutlineHairline,
    outline = OutlineHairline,
    outlineVariant = OutlineVariantSoft,
    error = ErrorRed,
    onError = OnErrorRed,
    errorContainer = ErrorContainerSoft,
    onErrorContainer = OnErrorContainerDark
)

val DineBillShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun DineBillTheme(
    content: @Composable () -> Unit
) {
    // Intentionally light-first white background theme as requested by the restaurant owner
    MaterialTheme(
        colorScheme = DineBillLightColorScheme,
        typography = DineBillTypography,
        shapes = DineBillShapes,
        content = content
    )
}

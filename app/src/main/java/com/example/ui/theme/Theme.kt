package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DashCamDarkColorScheme = darkColorScheme(
    primary = OpticalCyan,
    onPrimary = OnOpticalCyan,
    primaryContainer = OpticalCyanContainer,
    onPrimaryContainer = OnOpticalCyanContainer,
    secondary = DashAmber,
    onSecondary = OnDashAmber,
    secondaryContainer = DashAmberContainer,
    onSecondaryContainer = OnDashAmberContainer,
    tertiary = SuccessEmerald,
    onTertiary = DeepNight,
    error = RecordCoral,
    onError = OnRecordCoral,
    errorContainer = RecordCoralContainer,
    onErrorContainer = OnRecordCoralContainer,
    background = DeepNight,
    onBackground = TextPrimary,
    surface = CockpitSurface,
    onSurface = TextPrimary,
    surfaceVariant = CockpitSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = DeepNight,
    surfaceContainerLow = CockpitSurface,
    surfaceContainer = CockpitSurfaceVariant,
    surfaceContainerHigh = CockpitSurfaceHigh,
    outline = CockpitOutline,
    outlineVariant = CockpitOutlineSubtle,
)

private val DashCamShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DashCamTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DashCamDarkColorScheme,
        typography = Typography,
        shapes = DashCamShapes,
        content = content,
    )
}

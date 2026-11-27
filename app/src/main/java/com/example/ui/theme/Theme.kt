package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class PyqSemanticColors(
    val cobaltContainer: Color,
    val onCobaltContainer: Color,
    val emeraldContainer: Color,
    val onEmeraldContainer: Color,
    val emeraldAccent: Color,
    val amberContainer: Color,
    val onAmberContainer: Color,
    val amberAccent: Color,
    val coralContainer: Color,
    val onCoralContainer: Color,
    val coralAccent: Color,
    val neutralAccentContainer: Color,
    val onNeutralAccentContainer: Color,
    val neutralAccent: Color,
    val subtleSurface: Color,
    val progressTrack: Color,
    val selectedCardBg: Color,
    val userBubbleBg: Color,
    val onUserBubble: Color
)

private val LightPyqSemanticColors = PyqSemanticColors(
    cobaltContainer = Color(0xFFEFF6FF),
    onCobaltContainer = Color(0xFF1E3A8A),
    emeraldContainer = Color(0xFFECFDF5),
    onEmeraldContainer = Color(0xFF065F46),
    emeraldAccent = Color(0xFF047857),
    amberContainer = Color(0xFFFFFBEB),
    onAmberContainer = Color(0xFF92400E),
    amberAccent = Color(0xFFB45309),
    coralContainer = Color(0xFFFEF2F2),
    onCoralContainer = Color(0xFF991B1B),
    coralAccent = Color(0xFFDC2626),
    neutralAccentContainer = Color(0xFFF1F5F9),
    onNeutralAccentContainer = Color(0xFF334155),
    neutralAccent = Color(0xFF475569),
    subtleSurface = Color(0xFFF1F5F9),
    progressTrack = Color(0xFFE2E8F0),
    selectedCardBg = Color(0xFFEFF6FF),
    userBubbleBg = Color(0xFFDBEAFE),
    onUserBubble = Color(0xFF1E3A8A)
)

private val DarkPyqSemanticColors = PyqSemanticColors(
    cobaltContainer = Color(0xFF172554),
    onCobaltContainer = Color(0xFFDBEAFE),
    emeraldContainer = Color(0xFF064E3B),
    onEmeraldContainer = Color(0xFFA7F3D0),
    emeraldAccent = Color(0xFF34D399),
    amberContainer = Color(0xFF451A03),
    onAmberContainer = Color(0xFFFDE68A),
    amberAccent = Color(0xFFFBBF24),
    coralContainer = Color(0xFF450A0A),
    onCoralContainer = Color(0xFFFECACA),
    coralAccent = Color(0xFFF87171),
    neutralAccentContainer = Color(0xFF1E293B),
    onNeutralAccentContainer = Color(0xFFCBD5E1),
    neutralAccent = Color(0xFF94A3B8),
    subtleSurface = Color(0xFF1E293B),
    progressTrack = Color(0xFF1F2937),
    selectedCardBg = Color(0xFF172554),
    userBubbleBg = Color(0xFF1E3A8A),
    onUserBubble = Color(0xFFF8FAFC)
)

val LocalPyqColors = staticCompositionLocalOf { LightPyqSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = OnCobaltContainer,
    secondary = SlateAccent,
    onSecondary = Color.White,
    secondaryContainer = SurfaceMutedLight,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = SlateAccent,
    onTertiary = Color.White,
    tertiaryContainer = SlateAccentContainer,
    onTertiaryContainer = TextPrimaryLight,
    background = SurfaceCanvasLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceCardLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceMutedLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineSubtleLight,
    outlineVariant = OutlineHairlineLight,
    error = ErrorCoral,
    onError = Color.White,
    errorContainer = ErrorCoralContainer,
    onErrorContainer = Color(0xFF991B1B)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF0B1120),
    primaryContainer = Color(0xFF172554),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0B1120),
    secondaryContainer = SurfaceMutedDark,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = Color(0xFFCBD5E1),
    onTertiary = Color(0xFF0B1120),
    tertiaryContainer = SurfaceMutedDark,
    onTertiaryContainer = TextPrimaryDark,
    background = SurfaceCanvasDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceCardDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceMutedDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineSubtleDark,
    outlineVariant = OutlineHairlineDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = Color(0xFFFECACA)
)

val PyqShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun PyqCopilotTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkPyqSemanticColors else LightPyqSemanticColors
    CompositionLocalProvider(LocalPyqColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = PyqShapes,
            content = content
        )
    }
}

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
    cobaltContainer = CobaltContainer,
    onCobaltContainer = OnCobaltContainer,
    emeraldContainer = VerifiedEmeraldContainer,
    onEmeraldContainer = OnVerifiedEmeraldContainer,
    emeraldAccent = VerifiedEmerald,
    amberContainer = WarningAmberContainer,
    onAmberContainer = OnWarningAmberContainer,
    amberAccent = WarningAmber,
    coralContainer = ErrorCoralContainer,
    onCoralContainer = OnErrorCoralContainer,
    coralAccent = ErrorCoral,
    neutralAccentContainer = SurfaceMutedLight,
    onNeutralAccentContainer = Color(0xFF1E293B),
    neutralAccent = TextSecondaryLight,
    subtleSurface = SurfaceMutedLight,
    progressTrack = OutlineHairlineLight,
    selectedCardBg = CobaltContainer,
    userBubbleBg = CobaltPrimary,
    onUserBubble = Color.White
)

private val DarkPyqSemanticColors = PyqSemanticColors(
    cobaltContainer = Color(0xFF155EEF),
    onCobaltContainer = Color.White,
    emeraldContainer = Color(0xFF064E3B),
    onEmeraldContainer = Color(0xFFBBF7D0),
    emeraldAccent = VerifiedEmeraldDark,
    amberContainer = Color(0xFF451A03),
    onAmberContainer = Color(0xFFFEF3C7),
    amberAccent = Color(0xFFFBBF24),
    coralContainer = Color(0xFF93000A),
    onCoralContainer = Color(0xFFFFDAD6),
    coralAccent = Color(0xFFFFB4AB),
    neutralAccentContainer = SurfaceMutedDark,
    onNeutralAccentContainer = Color(0xFFE2E8F0),
    neutralAccent = TextSecondaryDark,
    subtleSurface = SurfaceMutedDark,
    progressTrack = OutlineHairlineDark,
    selectedCardBg = Color(0xFF131C31),
    userBubbleBg = CobaltPrimary,
    onUserBubble = Color.White
)

val LocalPyqColors = staticCompositionLocalOf { LightPyqSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = OnCobaltContainer,
    secondary = TextSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = SurfaceMutedLight,
    onSecondaryContainer = Color(0xFF1E293B),
    tertiary = DarkNavySurface,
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
    onErrorContainer = OnErrorCoralContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = CobaltLight,
    onPrimary = Color(0xFF002979),
    primaryContainer = CobaltPrimary,
    onPrimaryContainer = Color.White,
    secondary = TextSecondaryDark,
    onSecondary = DarkNavySurface,
    secondaryContainer = SurfaceMutedDark,
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFFCBD5E1),
    onTertiary = DarkNavySurface,
    tertiaryContainer = OutlineHairlineDark,
    onTertiaryContainer = Color(0xFFF8FAFC),
    background = SurfaceCanvasDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceCardDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceMutedDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineSubtleDark,
    outlineVariant = OutlineHairlineDark,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val PyqShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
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

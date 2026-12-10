package com.velotube.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class VeloTubeExtendedColors(
    val brandRed: Color = Color(0xFFFF3B4E),
    val syncEmerald: Color = Color(0xFF34D399),
    val sponsorGreen: Color = Color(0xFF22C55E),
    val onDarkScrim: Color = Color(0xCC090B10)
)

val LocalVeloTubeColors = staticCompositionLocalOf { VeloTubeExtendedColors() }

private val VeloTubeDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF4F6FB),
    onPrimary = Color(0xFF0B0D12),
    primaryContainer = Color(0xFF293042),
    onPrimaryContainer = Color(0xFFF4F6FB),
    secondary = Color(0xFFC5CEE0),
    onSecondary = Color(0xFF12151D),
    secondaryContainer = Color(0xFF202533),
    onSecondaryContainer = Color(0xFFE6ECF8),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF052E1E),
    tertiaryContainer = Color(0xFF0F3527),
    onTertiaryContainer = Color(0xFF9DF2CE),
    error = Color(0xFFFB7185),
    onError = Color(0xFF2B0710),
    errorContainer = Color(0xFF45121D),
    onErrorContainer = Color(0xFFFFD9DF),
    background = Color(0xFF0B0D12),
    onBackground = Color(0xFFF4F6FB),
    surface = Color(0xFF0B0D12),
    onSurface = Color(0xFFF4F6FB),
    surfaceVariant = Color(0xFF202533),
    onSurfaceVariant = Color(0xFF9AA4B8),
    surfaceContainerLowest = Color(0xFF07090D),
    surfaceContainerLow = Color(0xFF12151D),
    surfaceContainer = Color(0xFF171B24),
    surfaceContainerHigh = Color(0xFF202533),
    surfaceContainerHighest = Color(0xFF293042),
    outline = Color(0xFF3B4358),
    outlineVariant = Color(0xFF242A3A)
)

private val VeloTubeLightColorScheme = lightColorScheme(
    primary = Color(0xFF11141C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE1E6F2),
    onPrimaryContainer = Color(0xFF11141C),
    secondary = Color(0xFF4B5569),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEAEEF7),
    onSecondaryContainer = Color(0xFF171B24),
    tertiary = Color(0xFF0E9F6E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    error = Color(0xFFE11D48),
    onError = Color(0xFFFFFFFF),
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF0F131C),
    surface = Color(0xFFF7F9FC),
    onSurface = Color(0xFF0F131C),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F4FA),
    surfaceContainer = Color(0xFFEAEFF7),
    surfaceContainerHigh = Color(0xFFE1E7F2),
    surfaceContainerHighest = Color(0xFFD6DEEC),
    outline = Color(0xFFB4BED2),
    outlineVariant = Color(0xFFD8DFEC)
)

private val VeloTubeTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.25).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.25.sp
    )
)

private val VeloTubeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VeloTubeExpressiveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> VeloTubeDarkColorScheme
        else -> VeloTubeLightColorScheme
    }

    CompositionLocalProvider(LocalVeloTubeColors provides VeloTubeExtendedColors()) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            typography = VeloTubeTypography,
            shapes = VeloTubeShapes,
            content = content
        )
    }
}

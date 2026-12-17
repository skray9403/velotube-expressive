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
    val brandRed: Color = Color(0xFFFF2D55),
    val brandCoral: Color = Color(0xFFFF5E3A),
    val syncEmerald: Color = Color(0xFF34D399),
    val sponsorGreen: Color = Color(0xFF22C55E),
    val onDarkScrim: Color = Color(0xCC09090B)
)

val LocalVeloTubeColors = staticCompositionLocalOf { VeloTubeExtendedColors() }

// Monolith Matte Dark Scheme — crisp zero-gradient architectural charcoal
private val VeloTubeDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF4F4F6),
    onPrimary = Color(0xFF0C0C0E),
    primaryContainer = Color(0xFF26262C),
    onPrimaryContainer = Color(0xFFF4F4F6),
    secondary = Color(0xFFC8C8D2),
    onSecondary = Color(0xFF121216),
    secondaryContainer = Color(0xFF1E1E24),
    onSecondaryContainer = Color(0xFFEAEAEE),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF052E1E),
    tertiaryContainer = Color(0xFF0F2F23),
    onTertiaryContainer = Color(0xFF9DF2CE),
    error = Color(0xFFFF4D6D),
    onError = Color(0xFF2B0710),
    errorContainer = Color(0xFF3E111B),
    onErrorContainer = Color(0xFFFFD9DF),
    background = Color(0xFF0C0C0E),
    onBackground = Color(0xFFF4F4F6),
    surface = Color(0xFF0C0C0E),
    onSurface = Color(0xFFF4F4F6),
    surfaceVariant = Color(0xFF1B1B1F),
    onSurfaceVariant = Color(0xFF9696A4),
    surfaceContainerLowest = Color(0xFF09090B),
    surfaceContainerLow = Color(0xFF141417),
    surfaceContainer = Color(0xFF1B1B1F),
    surfaceContainerHigh = Color(0xFF242429),
    surfaceContainerHighest = Color(0xFF2E2E35),
    outline = Color(0xFF3A3A44),
    outlineVariant = Color(0xFF23232A)
)

// Monolith Matte Light Scheme — crisp matte paper
private val VeloTubeLightColorScheme = lightColorScheme(
    primary = Color(0xFF121216),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE4E4EA),
    onPrimaryContainer = Color(0xFF121216),
    secondary = Color(0xFF52525E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFECECF1),
    onSecondaryContainer = Color(0xFF18181D),
    tertiary = Color(0xFF0E9F6E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    error = Color(0xFFE11D48),
    onError = Color(0xFFFFFFFF),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF121216),
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF121216),
    surfaceVariant = Color(0xFFEAEAEE),
    onSurfaceVariant = Color(0xFF5C5C68),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F2F4),
    surfaceContainer = Color(0xFFEAEAEE),
    surfaceContainerHigh = Color(0xFFE0E0E6),
    surfaceContainerHighest = Color(0xFFD6D6DE),
    outline = Color(0xFFB4B4C2),
    outlineVariant = Color(0xFFDDDDE5)
)

private val VeloTubeTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.45).sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.45).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.15).sp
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
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    )
)

// Crisp Monolith Matte architectural radii
private val VeloTubeShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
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

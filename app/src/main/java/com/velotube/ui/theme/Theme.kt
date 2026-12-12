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
    val onDarkScrim: Color = Color(0xCC060608)
)

val LocalVeloTubeColors = staticCompositionLocalOf { VeloTubeExtendedColors() }

// True OLED Obsidian Cinema Dark Scheme (warm neutral carbon, zero muddy blue-gray)
private val VeloTubeDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF5F5F7),
    onPrimary = Color(0xFF09090B),
    primaryContainer = Color(0xFF27272E),
    onPrimaryContainer = Color(0xFFF5F5F7),
    secondary = Color(0xFFD1D1DB),
    onSecondary = Color(0xFF101014),
    secondaryContainer = Color(0xFF1C1C22),
    onSecondaryContainer = Color(0xFFEBEBF0),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF052E1E),
    tertiaryContainer = Color(0xFF0F2F23),
    onTertiaryContainer = Color(0xFF9DF2CE),
    error = Color(0xFFFF4D6D),
    onError = Color(0xFF2B0710),
    errorContainer = Color(0xFF3E111B),
    onErrorContainer = Color(0xFFFFD9DF),
    background = Color(0xFF08080A),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF08080A),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF1A1A20),
    onSurfaceVariant = Color(0xFF9898A6),
    surfaceContainerLowest = Color(0xFF050507),
    surfaceContainerLow = Color(0xFF111115),
    surfaceContainer = Color(0xFF17171C),
    surfaceContainerHigh = Color(0xFF202026),
    surfaceContainerHighest = Color(0xFF2A2A32),
    outline = Color(0xFF3A3A46),
    outlineVariant = Color(0xFF23232B)
)

private val VeloTubeLightColorScheme = lightColorScheme(
    primary = Color(0xFF111115),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE5E5EC),
    onPrimaryContainer = Color(0xFF111115),
    secondary = Color(0xFF52525E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEEEEF3),
    onSecondaryContainer = Color(0xFF18181D),
    tertiary = Color(0xFF0E9F6E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    error = Color(0xFFE11D48),
    onError = Color(0xFFFFFFFF),
    background = Color(0xFFFAFAFC),
    onBackground = Color(0xFF111115),
    surface = Color(0xFFFAFAFC),
    onSurface = Color(0xFF111115),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3F7),
    surfaceContainer = Color(0xFFECECF1),
    surfaceContainerHigh = Color(0xFFE3E3EA),
    surfaceContainerHighest = Color(0xFFD9D9E2),
    outline = Color(0xFFB8B8C6),
    outlineVariant = Color(0xFFDDDDE6)
)

private val VeloTubeTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.45).sp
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
        fontSize = 15.sp,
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
        fontSize = 12.5.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

private val VeloTubeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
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

package com.anxinkong.launcher.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

data class GlassTokens(
    val isDark: Boolean,
    val surface: Color,
    val surfaceStrong: Color,
    val border: Color,
    val onWallpaper: Color,
    val onWallpaperMuted: Color,
    val scrimTop: Color,
    val scrimBottom: Color,
    val okGreen: Color,
    val warnAmber: Color,
    val blockRed: Color
)

private val DarkGlassTokens = GlassTokens(
    isDark = true,
    surface = Color(0x66121722),
    surfaceStrong = Color(0xCC171D29),
    border = Color(0x33FFFFFF),
    onWallpaper = Color(0xFFF6F9FF),
    onWallpaperMuted = Color(0xCCDCE5F2),
    scrimTop = Color(0x5205080F),
    scrimBottom = Color(0x6B05080F),
    okGreen = Color(0xFF6DD5A0),
    warnAmber = Color(0xFFF4C16D),
    blockRed = Color(0xFFF28B82)
)

private val LightGlassTokens = GlassTokens(
    isDark = false,
    surface = Color(0x8CF4F8FF),
    surfaceStrong = Color(0xE6F7FAFF),
    border = Color(0x5CFFFFFF),
    onWallpaper = Color(0xFFFFFFFF),
    onWallpaperMuted = Color(0xE6EEF4FF),
    scrimTop = Color(0x3D0A1628),
    scrimBottom = Color(0x520A1628),
    okGreen = Color(0xFF2E9A67),
    warnAmber = Color(0xFFC8821D),
    blockRed = Color(0xFFC64747)
)

val LocalGlassTokens = staticCompositionLocalOf { DarkGlassTokens }

private val FallbackDarkColors = darkColorScheme(
    primary = Color(0xFF9ACBFF),
    onPrimary = Color(0xFF00325A),
    primaryContainer = Color(0xFF0D497C),
    onPrimaryContainer = Color(0xFFD0E4FF),
    secondary = Color(0xFFB7C8DB),
    tertiary = Color(0xFF8CD6C2),
    background = Color(0xFF0F141C),
    surface = Color(0xFF141B24),
    surfaceContainer = Color(0xFF1B232F),
    surfaceContainerHigh = Color(0xFF232D3B)
)

private val FallbackLightColors = lightColorScheme(
    primary = Color(0xFF1E5F9E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E4FF),
    onPrimaryContainer = Color(0xFF001C3A),
    secondary = Color(0xFF516072),
    tertiary = Color(0xFF2D6B59),
    background = Color(0xFFF6F9FE),
    surface = Color(0xFFF6F9FE),
    surfaceContainer = Color(0xFFECF1F9),
    surfaceContainerHigh = Color(0xFFE3EAF5)
)

private val AuraTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 21.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun AnXinKongTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> FallbackDarkColors
        else -> FallbackLightColors
    }
    val glass = if (darkTheme) DarkGlassTokens else LightGlassTokens

    CompositionLocalProvider(LocalGlassTokens provides glass) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AuraTypography,
            content = content
        )
    }
}

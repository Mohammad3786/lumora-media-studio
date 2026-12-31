package com.lumora.media.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.lumora.media.data.model.ThemeMode

private val LumoraDarkColors = darkColorScheme(
    primary = LumoraViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF281F55),
    onPrimaryContainer = LumoraVioletSoft,
    secondary = LumoraCyan,
    onSecondary = Color(0xFF042224),
    secondaryContainer = Color(0xFF0F2D33),
    onSecondaryContainer = Color(0xFF7BE8EC),
    tertiary = LumoraAmber,
    onTertiary = Color(0xFF261900),
    background = ObsidianVoid,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = Color(0xFF252A3C),
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = LumoraCoral,
    onError = Color.White
)

private val LumoraLightColors = lightColorScheme(
    primary = Color(0xFF6342F5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEAE5FF),
    onPrimaryContainer = Color(0xFF24126B),
    secondary = Color(0xFF009AA0),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6F7F8),
    onSecondaryContainer = Color(0xFF00373A),
    tertiary = Color(0xFFD18A00),
    onTertiary = Color.White,
    background = DaylightBg,
    onBackground = TextPrimaryLight,
    surface = DaylightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = DaylightElevated,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = DaylightSurface,
    surfaceContainer = Color(0xFFF1F3FA),
    surfaceContainerHigh = DaylightElevated,
    outline = DaylightOutline,
    error = Color(0xFFDC354E),
    onError = Color.White
)

val LumoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LumoraTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> LumoraDarkColors
        else -> LumoraLightColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LumoraTypography,
        shapes = LumoraShapes,
        content = content
    )
}

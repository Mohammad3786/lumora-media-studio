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
    primary = XBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0D283A),
    onPrimaryContainer = Color(0xFF8CD0FC),
    secondary = XWhite,
    onSecondary = Color.Black,
    secondaryContainer = ObsidianElevated,
    onSecondaryContainer = XWhite,
    tertiary = XGold,
    onTertiary = Color.Black,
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
    surfaceContainerHighest = ObsidianInput,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = XHeart,
    onError = Color.White
)

private val LumoraLightColors = lightColorScheme(
    primary = XBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8F5FD),
    onPrimaryContainer = Color(0xFF0C5280),
    secondary = TextPrimaryLight,
    onSecondary = Color.White,
    secondaryContainer = DaylightElevated,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = Color(0xFFC28E00),
    onTertiary = Color.White,
    background = DaylightBg,
    onBackground = TextPrimaryLight,
    surface = DaylightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = DaylightElevated,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = DaylightSurface,
    surfaceContainer = Color(0xFFF7F9F9),
    surfaceContainerHigh = DaylightElevated,
    outline = Color(0xFFCFD9DE),
    outlineVariant = DaylightOutline,
    error = XHeart,
    onError = Color.White
)

val LumoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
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

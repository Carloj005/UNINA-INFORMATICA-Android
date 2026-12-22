package it.unina.informatica.app.ui.theme

import android.app.Activity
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import it.unina.informatica.app.data.model.ThemeMode

// Palette brand UNINA Informatica allineata al portale web (blue/slate)
val UninaBlue = Color(0xFF1D4ED8)
val UninaBlueDeep = Color(0xFF0F2C59)
val UninaBlueLight = Color(0xFF60A5FA)
val UninaSlateBgLight = Color(0xFFF3F6FB)
val UninaSlateSurfaceLight = Color(0xFFFFFFFF)
val UninaSlateSurfaceVariantLight = Color(0xFFE7EEF8)

val UninaSlateBgDark = Color(0xFF0A111F)
val UninaSlateSurfaceDark = Color(0xFF111C30)
val UninaSlateSurfaceVariantDark = Color(0xFF1A2942)

// Status semantic colors (Light & Dark WCAG AA >= 4.5:1)
val StatusOnlineGreen = Color(0xFF15803D)
val StatusOnlineGreenDark = Color(0xFF4ADE80)
val StatusDegradedAmber = Color(0xFFB45309)
val StatusDegradedAmberDark = Color(0xFFFBBF24)
val StatusMaintenancePurple = Color(0xFF7C3AED)
val StatusMaintenancePurpleDark = Color(0xFFC084FC)
val StatusDownRed = Color(0xFFDC2626)
val StatusDownRedDark = Color(0xFFF87171)

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val UninaLightColors = lightColorScheme(
    primary = UninaBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = UninaBlueDeep,
    secondary = Color(0xFF334155),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2EBF6),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF0C4A6E),
    background = UninaSlateBgLight,
    onBackground = Color(0xFF0F172A),
    surface = UninaSlateSurfaceLight,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = UninaSlateSurfaceVariantLight,
    onSurfaceVariant = Color(0xFF475569),
    surfaceDim = Color(0xFFE5ECF5),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFD),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF0F5FC),
    surfaceContainerHighest = Color(0xFFFFFFFF),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFDDE5F0),
    error = Color(0xFFB91C1C),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val UninaDarkColors = darkColorScheme(
    primary = UninaBlueLight,
    onPrimary = Color(0xFF071E42),
    primaryContainer = Color(0xFF16356B),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF1A2942),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF082F49),
    tertiaryContainer = Color(0xFF0C4A6E),
    onTertiaryContainer = Color(0xFFE0F2FE),
    background = UninaSlateBgDark,
    onBackground = Color(0xFFF1F5F9),
    surface = UninaSlateSurfaceDark,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = UninaSlateSurfaceVariantDark,
    onSurfaceVariant = Color(0xFFA3B3C9),
    surfaceDim = Color(0xFF080E1A),
    surfaceBright = Color(0xFF1E2F4C),
    surfaceContainerLowest = Color(0xFF080E1A),
    surfaceContainerLow = Color(0xFF0F1A2C),
    surfaceContainer = Color(0xFF111D31),
    surfaceContainerHigh = Color(0xFF16243D),
    surfaceContainerHighest = Color(0xFF15233A),
    outline = Color(0xFF334766),
    outlineVariant = Color(0xFF21324E),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5C1515),
    onErrorContainer = Color(0xFFFECACA),
)

private val UninaTypography = Typography(
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp),
    headlineSmall = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp),
)

@Composable
fun UninaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    useDynamicColor: Boolean = false,
    amoledDark: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val baseScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> UninaDarkColors
        else -> UninaLightColors
    }
    val colorScheme = if (isDark && amoledDark) {
        baseScheme.copy(
            background = Color.Black,
            surface = Color(0xFF0A0C12),
            surfaceVariant = Color(0xFF151924),
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF090B10),
            surfaceContainer = Color(0xFF0D1017),
            surfaceContainerHigh = Color(0xFF131722),
            surfaceContainerHighest = Color(0xFF10141E),
        )
    } else {
        baseScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalIsDarkTheme provides isDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = UninaTypography,
            content = content,
        )
    }
}

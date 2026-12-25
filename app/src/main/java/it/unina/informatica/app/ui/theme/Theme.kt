package it.unina.informatica.app.ui.theme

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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import it.unina.informatica.app.R
import it.unina.informatica.app.data.model.ThemeMode
import it.unina.informatica.app.ui.components.findActivityWindow

// Palette Design System UNINA Informatica (Michela Della Gatta)
val UninaBlue = Color(0xFF1D4ED8)
val UninaBlueDeep = Color(0xFF0F2C59)
val UninaBlueDeepDark = Color(0xFF143468)
val UninaBlueLight = Color(0xFF60A5FA)

val UninaBgLight = Color(0xFFF3F6FB)
val UninaSurfaceLight = Color(0xFFFFFFFF)
val UninaTileLight = Color(0xFFE2EBF6)
val UninaNavLight = Color(0xFFE9F0FA)
val UninaLineLight = Color(0xFFCBD7E7)
val UninaOnLight = Color(0xFF0F172A)
val UninaOn2Light = Color(0xFF475569)

val UninaBgDark = Color(0xFF0A111F)
val UninaSurfaceDark = Color(0xFF111C30)
val UninaTileDark = Color(0xFF16243D)
val UninaNavDark = Color(0xFF0F1A2C)
val UninaLineDark = Color(0xFF2A3D5E)
val UninaOnDark = Color(0xFFF1F5F9)
val UninaOn2Dark = Color(0xFFA3B3C9)

val DarkCanvasBg = Color(0xFF0B1019)
val DarkCanvasTile = Color(0xFF1B2638)

// Semantic status colors (WCAG AA >= 4.5:1)
val StatusOnlineGreen = Color(0xFF15803D)
val StatusOnlineGreenDark = Color(0xFF4ADE80)
val StatusDegradedAmber = Color(0xFFB45309)
val StatusDegradedAmberDark = Color(0xFFFBBF24)
val StatusMaintenancePurple = Color(0xFF7C3AED)
val StatusMaintenancePurpleDark = Color(0xFFC084FC)
val StatusDownRed = Color(0xFFB91C1C)
val StatusDownRedDark = Color(0xFFF87171)

@Immutable
data class UninaExtendedColors(
    val tile: Color,
    val nav: Color,
    val deep: Color,
    val line: Color,
    val ok: Color,
    val warn: Color,
    val err: Color,
    val tower1: Color,
    val tower2: Color,
    val tower3: Color,
    val tower4: Color,
    val onTower1: Color,
    val onTower2: Color,
    val onTower3: Color,
    val highlightBg: Color = Color(0xFFF9D976),
    val onHighlight: Color = Color(0xFF2B1D00),
)

private val LightExtendedColors = UninaExtendedColors(
    tile = UninaTileLight,
    nav = UninaNavLight,
    deep = UninaBlueDeep,
    line = UninaLineLight,
    ok = StatusOnlineGreen,
    warn = StatusDegradedAmber,
    err = StatusDownRed,
    tower1 = Color(0xFFC3D4FB),
    tower2 = Color(0xFF7FA3F5),
    tower3 = Color(0xFF1D4ED8),
    tower4 = Color(0xFF0F2C59),
    onTower1 = Color(0xFF071E42),
    onTower2 = Color(0xFF071E42),
    onTower3 = Color.White,
)

private val DarkExtendedColors = UninaExtendedColors(
    tile = UninaTileDark,
    nav = UninaNavDark,
    deep = UninaBlueDeepDark,
    line = UninaLineDark,
    ok = StatusOnlineGreenDark,
    warn = StatusDegradedAmberDark,
    err = StatusDownRedDark,
    tower1 = Color(0xFFD3E4FE),
    tower2 = Color(0xFF8DBBFB),
    tower3 = Color(0xFF2A62BD),
    tower4 = Color(0xFF1D4488),
    onTower1 = Color(0xFF071E42),
    onTower2 = Color(0xFF071E42),
    onTower3 = Color.White,
)

@Immutable
data class CourseTone(
    val fill: Color,
    val onFill: Color,
    val inkLight: Color,
    val inkDark: Color,
) {
    fun ink(isDark: Boolean): Color = if (isDark) inkDark else inkLight
    val isLightFill: Boolean get() = onFill != Color.White
}

/**
 * Identità cromatica univoca per ogni insegnamento del CdL (11 toni ad alto contrasto WCAG).
 */
object CoursePalette {
    val palette: List<CourseTone> = listOf(
        CourseTone(Color(0xFFB3392B), Color.White, Color(0xFFB3392B), Color(0xFFF0806F)), // 0 rosso mattone
        CourseTone(Color(0xFF0B6E5B), Color.White, Color(0xFF0B6E5B), Color(0xFF3FC3A6)), // 1 verde petrolio
        CourseTone(Color(0xFFF2B632), Color(0xFF2B1D00), Color(0xFFA06A00), Color(0xFFF2B632)), // 2 ocra oro
        CourseTone(Color(0xFF6F3184), Color.White, Color(0xFF6F3184), Color(0xFFC58ADB)), // 3 prugna
        CourseTone(Color(0xFF0D6A94), Color.White, Color(0xFF0D6A94), Color(0xFF56B9E6)), // 4 ceruleo
        CourseTone(Color(0xFFAD4707), Color.White, Color(0xFFAD4707), Color(0xFFF58B4C)), // 5 ambra bruciata
        CourseTone(Color(0xFF5C6B12), Color.White, Color(0xFF5C6B12), Color(0xFFB5C650)), // 6 oliva
        CourseTone(Color(0xFFA83261), Color.White, Color(0xFFA83261), Color(0xFFF2A0BE)), // 7 magenta scuro
        CourseTone(Color(0xFF0A656E), Color.White, Color(0xFF0A656E), Color(0xFF6CCBD3)), // 8 ciano profondo
        CourseTone(Color(0xFF85571C), Color.White, Color(0xFF85571C), Color(0xFFD9AE70)), // 9 bronzo
        CourseTone(Color(0xFF3F4A9E), Color.White, Color(0xFF3F4A9E), Color(0xFFA5AEF0)), // 10 indaco
    )

    private val fixedCourseIndex: Map<String, Int> = mapOf(
        "analisi matematica 1" to 5,
        "analisi matematica i" to 5,
        "architettura degli elaboratori" to 6,
        "architettura degli elaboratori i" to 6,
        "programmazione 1" to 7,
        "programmazione" to 7,
        "algebra" to 8,
        "basi di dati" to 9,
        "programmazione object oriented" to 10,
        "programmazione object-oriented" to 10,
        "object orientation" to 10,
        "analisi e progettazione di strutture dati" to 2,
        "elementi di informatica teorica" to 1,
        "fisica generale 1" to 0,
        "fisica generale i" to 0,
        "geometria" to 4,
        "analisi e progettazione di algoritmi" to 5,
        "algoritmi i" to 5,
        "linguaggi di programmazione 1" to 7,
        "linguaggi di programmazione" to 7,
        "metodi statistici per l'informazione" to 6,
        "sistemi operativi" to 10,
        "calcolo numerico" to 3,
        "ingegneria del software" to 4,
        "reti e programmazione distribuita" to 1,
        "tecnologie web" to 5,
        "economia e organizzazione aziendale" to 9,
    )

    private val shortNames: Map<String, String> = mapOf(
        "Analisi Matematica 1" to "Analisi 1",
        "Architettura degli Elaboratori" to "Architettura",
        "Programmazione Object Oriented" to "Object Oriented",
        "Analisi e Progettazione di Strutture Dati" to "Strutture Dati",
        "Elementi di Informatica Teorica" to "Informatica Teorica",
        "Fisica Generale 1" to "Fisica 1",
        "Analisi e Progettazione di Algoritmi" to "Algoritmi",
        "Linguaggi di Programmazione 1" to "Linguaggi 1",
        "Metodi Statistici per l'Informazione" to "Metodi Statistici",
        "Reti e Programmazione Distribuita" to "Reti",
        "Tecniche di Programmazione Avanzata" to "Tecniche Avanzate",
        "Istituzioni di Matematica II" to "Istituzioni II",
        "Operating Systems for Mobile, Cloud and IoT" to "OS Mobile e IoT",
        "Economia e Organizzazione Aziendale" to "Economia",
        "Diritto dell'Informatica" to "Diritto",
        "Multimedia Information Systems" to "Multimedia",
        "Logics for Computer Science" to "Logics",
        "Parallel and Distributed Computing" to "Parallel Computing",
    )

    private val PAREN_SUFFIX_REGEX = Regex("""\s*\([^)]*\)""")

    fun toneFor(courseName: String): CourseTone {
        val key = courseName.replace(PAREN_SUFFIX_REGEX, "").trim().lowercase()
        val fixed = fixedCourseIndex[key]
        if (fixed != null) return palette[fixed % palette.size]
        val hash = (key.hashCode() and 0x7fffffff) % palette.size
        return palette[hash]
    }

    fun shortName(courseName: String): String {
        shortNames[courseName]?.let { return it }
        return shortNames.entries.firstOrNull { it.key.equals(courseName, ignoreCase = true) }?.value
            ?: courseName
    }

    fun compactTileName(courseName: String): String =
        if (courseName.length < 32) courseName else shortName(courseName)
}

/**
 * Font variabile Archivo con assi `wght` (100..900) e `wdth` (62..125).
 * Supportato nativamente su Android API 26+ (minSdk = 26).
 */
@OptIn(ExperimentalTextApi::class)
object ArchivoFonts {
    val body: FontFamily = FontFamily(
        Font(
            resId = R.font.archivo_variable,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(450), FontVariation.width(100f)),
        ),
        Font(
            resId = R.font.archivo_variable,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(550), FontVariation.width(100f)),
        ),
        Font(
            resId = R.font.archivo_variable,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(650), FontVariation.width(100f)),
        ),
        Font(
            resId = R.font.archivo_variable,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(740), FontVariation.width(100f)),
        ),
        Font(
            resId = R.font.archivo_variable,
            weight = FontWeight.ExtraBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(800), FontVariation.width(100f)),
        ),
    )

    val displayWide: FontFamily = FontFamily(
        Font(
            resId = R.font.archivo_variable,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(750), FontVariation.width(104f)),
        ),
        Font(
            resId = R.font.archivo_variable,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(720), FontVariation.width(104f)),
        ),
    )

    val condensedNum: FontFamily = FontFamily(
        Font(
            resId = R.font.archivo_variable,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(780), FontVariation.width(74f)),
        ),
        Font(
            resId = R.font.archivo_variable,
            weight = FontWeight.ExtraBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(800), FontVariation.width(72f)),
        ),
    )

    val ultraCondensedNum: FontFamily = FontFamily(
        Font(
            resId = R.font.archivo_variable,
            weight = FontWeight.ExtraBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(800), FontVariation.width(68f)),
        ),
    )

    val condensedTime: FontFamily = FontFamily(
        Font(
            resId = R.font.archivo_variable,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(520), FontVariation.width(88f)),
        ),
        Font(
            resId = R.font.archivo_variable,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(660), FontVariation.width(88f)),
        ),
    )
}

val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalDesignColors = staticCompositionLocalOf { LightExtendedColors }

private val UninaLightColors = lightColorScheme(
    primary = UninaBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = UninaBlueDeep,
    secondary = Color(0xFF334155),
    onSecondary = Color.White,
    secondaryContainer = UninaTileLight,
    onSecondaryContainer = UninaOnLight,
    tertiary = Color(0xFF0D6A94),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF0C4A6E),
    background = UninaBgLight,
    onBackground = UninaOnLight,
    surface = UninaSurfaceLight,
    onSurface = UninaOnLight,
    surfaceVariant = UninaTileLight,
    onSurfaceVariant = UninaOn2Light,
    surfaceDim = Color(0xFFE5ECF5),
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFD),
    surfaceContainer = UninaNavLight,
    surfaceContainerHigh = UninaTileLight,
    surfaceContainerHighest = UninaSurfaceLight,
    outline = UninaLineLight,
    outlineVariant = UninaLineLight,
    error = StatusDownRed,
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
    secondaryContainer = UninaTileDark,
    onSecondaryContainer = UninaOnDark,
    tertiary = Color(0xFF56B9E6),
    onTertiary = Color(0xFF071E42),
    tertiaryContainer = Color(0xFF0C4A6E),
    onTertiaryContainer = Color(0xFFE0F2FE),
    background = UninaBgDark,
    onBackground = UninaOnDark,
    surface = UninaSurfaceDark,
    onSurface = UninaOnDark,
    surfaceVariant = UninaTileDark,
    onSurfaceVariant = UninaOn2Dark,
    surfaceDim = Color(0xFF070D19),
    surfaceBright = Color(0xFF1E2F4C),
    surfaceContainerLowest = Color(0xFF070D19),
    surfaceContainerLow = UninaNavDark,
    surfaceContainer = UninaNavDark,
    surfaceContainerHigh = UninaTileDark,
    surfaceContainerHighest = UninaSurfaceDark,
    outline = UninaLineDark,
    outlineVariant = UninaLineDark,
    error = StatusDownRedDark,
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5C1515),
    onErrorContainer = Color(0xFFFECACA),
)

private val UninaTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = ArchivoFonts.displayWide,
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 33.sp,
        letterSpacing = (-0.25).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = ArchivoFonts.displayWide,
        fontSize = 25.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 29.sp,
        letterSpacing = (-0.2).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = ArchivoFonts.displayWide,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 25.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = ArchivoFonts.displayWide,
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 25.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = ArchivoFonts.body,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 21.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = ArchivoFonts.body,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = ArchivoFonts.body,
        fontSize = 15.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = ArchivoFonts.body,
        fontSize = 14.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = ArchivoFonts.body,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = ArchivoFonts.body,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 19.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = ArchivoFonts.body,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 17.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = ArchivoFonts.body,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 16.sp,
    ),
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
            surface = Color(0xFF0A0D14),
            surfaceVariant = Color(0xFF141B29),
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF080B11),
            surfaceContainer = Color(0xFF0A0E16),
            surfaceContainerHigh = Color(0xFF141B29),
            surfaceContainerHighest = Color(0xFF0E131F),
        )
    } else {
        baseScheme
    }

    val extended = if (isDark) {
        when {
            amoledDark -> DarkExtendedColors.copy(
                tile = Color(0xFF141B29),
                nav = Color(0xFF0A0E16),
                line = Color(0xFF22304A),
            )
            useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> DarkExtendedColors.copy(
                tile = colorScheme.surfaceVariant,
                nav = colorScheme.surfaceContainer,
                line = colorScheme.outlineVariant,
            )
            else -> DarkExtendedColors
        }
    } else if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        LightExtendedColors.copy(
            tile = colorScheme.surfaceVariant,
            nav = colorScheme.surfaceContainer,
            line = colorScheme.outlineVariant,
        )
    } else {
        LightExtendedColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(view, isDark) {
            val window = view.context.findActivityWindow()
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
            onDispose { }
        }
    }

    CompositionLocalProvider(
        LocalIsDarkTheme provides isDark,
        LocalDesignColors provides extended,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = UninaTypography,
            content = content,
        )
    }
}

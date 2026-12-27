package com.focusblock.ui.theme

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.focusblock.R

object Palette {
    val Lime = Color(0xFFA8F04F)
    val LimeDeep = Color(0xFF6FA92C)
    val LimeInk = Color(0xFF0C1606)

    val Red = Color(0xFFE5484D)
    val Purple = Color(0xFF7C5CFF)
    val Blue = Color(0xFF4C8DFF)
    val Orange = Color(0xFFFF8A3D)
    val Teal = Color(0xFF35D0BA)

    val DarkBg = Color(0xFF060806)
    val DarkSurface = Color(0xFF0E120E)
    val DarkSurfaceHigh = Color(0xFF171D17)
    val DarkOutline = Color(0xFF232A23)
    val DarkText = Color(0xFFF1F6F1)
    val DarkMuted = Color(0xFF8A968A)

    val LightBg = Color(0xFFF4F7F1)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceHigh = Color(0xFFEBF0E6)
    val LightOutline = Color(0xFFD9E1D2)
    val LightText = Color(0xFF0E140E)
    val LightMuted = Color(0xFF5E6A5E)
}

private val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private val AppTypography: Typography = Typography().let { base ->
    Typography(
        displayLarge = base.displayLarge.copy(fontFamily = Inter),
        displayMedium = base.displayMedium.copy(fontFamily = Inter),
        displaySmall = base.displaySmall.copy(fontFamily = Inter),
        headlineLarge = base.headlineLarge.copy(fontFamily = Inter),
        headlineMedium = base.headlineMedium.copy(fontFamily = Inter),
        headlineSmall = base.headlineSmall.copy(fontFamily = Inter),
        titleLarge = base.titleLarge.copy(fontFamily = Inter),
        titleMedium = base.titleMedium.copy(fontFamily = Inter),
        titleSmall = base.titleSmall.copy(fontFamily = Inter),
        bodyLarge = base.bodyLarge.copy(fontFamily = Inter),
        bodyMedium = base.bodyMedium.copy(fontFamily = Inter),
        bodySmall = base.bodySmall.copy(fontFamily = Inter),
        labelLarge = base.labelLarge.copy(fontFamily = Inter),
        labelMedium = base.labelMedium.copy(fontFamily = Inter),
        labelSmall = base.labelSmall.copy(fontFamily = Inter),
    )
}

private val DarkScheme = darkColorScheme(
    primary = Palette.Lime,
    onPrimary = Palette.LimeInk,
    primaryContainer = Color(0xFF1B2913),
    onPrimaryContainer = Palette.Lime,
    secondary = Palette.Teal,
    onSecondary = Color(0xFF04231C),
    background = Palette.DarkBg,
    onBackground = Palette.DarkText,
    surface = Palette.DarkSurface,
    onSurface = Palette.DarkText,
    surfaceVariant = Palette.DarkSurfaceHigh,
    onSurfaceVariant = Palette.DarkMuted,
    outline = Palette.DarkOutline,
    error = Palette.Red,
    onError = Color(0xFF2A0505),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF4C8A16),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBF3C0),
    onPrimaryContainer = Color(0xFF1B2913),
    secondary = Color(0xFF0F7F6E),
    onSecondary = Color.White,
    background = Palette.LightBg,
    onBackground = Palette.LightText,
    surface = Palette.LightSurface,
    onSurface = Palette.LightText,
    surfaceVariant = Palette.LightSurfaceHigh,
    onSurfaceVariant = Palette.LightMuted,
    outline = Palette.LightOutline,
    error = Color(0xFFB3261E),
    onError = Color.White,
)

enum class AccentPreset(
    val key: String,
    val label: String,
    val light: Color,
    val base: Color,
    val dark: Color,
    val lip: Color,
    val gradStartDark: Color,
    val gradEndDark: Color,
    val gradStartLight: Color,
    val gradEndLight: Color,
    val darkPrimary: Color,
    val lightPrimary: Color,
    val darkContainer: Color,
    val lightContainer: Color,
) {
    LIME(
        key = "lime",
        label = "Lime",
        light = Color(0xFF96CE58),
        base = Color(0xFF81B64C),
        dark = Color(0xFF6FA63B),
        lip = Color(0xFF457524),
        gradStartDark = Color(0xFF92CB54),
        gradEndDark = Color(0xFF5D9A2E),
        gradStartLight = Color(0xFF8FD14F),
        gradEndLight = Color(0xFF4E8621),
        darkPrimary = Color(0xFF96CE58),
        lightPrimary = Color(0xFF4C8A16),
        darkContainer = Color(0xFF1B2913),
        lightContainer = Color(0xFFDBF3C0),
    ),
    EMERALD(
        key = "emerald",
        label = "Emerald",
        light = Color(0xFF4BD4A0),
        base = Color(0xFF22B582),
        dark = Color(0xFF139468),
        lip = Color(0xFF0B6244),
        gradStartDark = Color(0xFF19C38D),
        gradEndDark = Color(0xFF0A8472),
        gradStartLight = Color(0xFF1AB881),
        gradEndLight = Color(0xFF0E6E58),
        darkPrimary = Color(0xFF45E0A8),
        lightPrimary = Color(0xFF0F7F5B),
        darkContainer = Color(0xFF0E2920),
        lightContainer = Color(0xFFCFF5E6),
    ),
    OCEAN(
        key = "ocean",
        label = "Ocean",
        light = Color(0xFF69B4FF),
        base = Color(0xFF3E8EF7),
        dark = Color(0xFF2872D6),
        lip = Color(0xFF194B8F),
        gradStartDark = Color(0xFF3E8EF7),
        gradEndDark = Color(0xFF00A6B8),
        gradStartLight = Color(0xFF3580E8),
        gradEndLight = Color(0xFF1B56B3),
        darkPrimary = Color(0xFF66B2FF),
        lightPrimary = Color(0xFF1E66CC),
        darkContainer = Color(0xFF102238),
        lightContainer = Color(0xFFD6E9FF),
    ),
    AMETHYST(
        key = "amethyst",
        label = "Amethyst",
        light = Color(0xFFB392FF),
        base = Color(0xFF8B62F0),
        dark = Color(0xFF7045D6),
        lip = Color(0xFF4A2A94),
        gradStartDark = Color(0xFF966EFF),
        gradEndDark = Color(0xFF6344D4),
        gradStartLight = Color(0xFF845AE6),
        gradEndLight = Color(0xFF532FB0),
        darkPrimary = Color(0xFFB191FF),
        lightPrimary = Color(0xFF6438CC),
        darkContainer = Color(0xFF1F1636),
        lightContainer = Color(0xFFE7DEFF),
    ),
    CORAL(
        key = "coral",
        label = "Coral",
        light = Color(0xFFFF9671),
        base = Color(0xFFF06A4B),
        dark = Color(0xFFD14F34),
        lip = Color(0xFF8F311D),
        gradStartDark = Color(0xFFFF8661),
        gradEndDark = Color(0xFFE04843),
        gradStartLight = Color(0xFFF06546),
        gradEndLight = Color(0xFFBD3724),
        darkPrimary = Color(0xFFFF906E),
        lightPrimary = Color(0xFFC9442A),
        darkContainer = Color(0xFF331812),
        lightContainer = Color(0xFFFFDDD4),
    );

    companion object {
        fun fromKey(key: String?): AccentPreset =
            entries.firstOrNull { it.key == key } ?: LIME
    }
}

val LocalIsDarkTheme = compositionLocalOf { true }
val LocalAccentPreset = compositionLocalOf { AccentPreset.LIME }

/** Updated by [FocusBlockTheme] so legacy `greenGradientBrush(darkTheme)` callers stay accent-synced live. */
@Volatile
var activeAccentPreset: AccentPreset = AccentPreset.LIME

fun greenGradientBrush(
    darkTheme: Boolean,
    accent: AccentPreset = activeAccentPreset,
): Brush = Brush.horizontalGradient(
    colors = if (darkTheme) {
        listOf(accent.gradStartDark, accent.gradEndDark)
    } else {
        listOf(accent.gradStartLight, accent.gradEndLight)
    },
)

@Composable
fun accentGradientBrush(): Brush =
    greenGradientBrush(darkTheme = LocalIsDarkTheme.current, accent = LocalAccentPreset.current)

@Composable
fun FocusBlockTheme(
    darkTheme: Boolean = true,
    accentKey: String = AccentPreset.LIME.key,
    content: @Composable () -> Unit,
) {
    val accent = AccentPreset.fromKey(accentKey)
    activeAccentPreset = accent
    val scheme = if (darkTheme) {
        DarkScheme.copy(
            primary = accent.darkPrimary,
            primaryContainer = accent.darkContainer,
            onPrimaryContainer = accent.darkPrimary,
        )
    } else {
        LightScheme.copy(
            primary = accent.lightPrimary,
            primaryContainer = accent.lightContainer,
            onPrimaryContainer = accent.lightPrimary,
        )
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = AppTypography,
    ) {
        CompositionLocalProvider(
            LocalIsDarkTheme provides darkTheme,
            LocalAccentPreset provides accent,
            LocalTextStyle provides AppTypography.bodyMedium,
        ) {
            content()
        }
    }
}

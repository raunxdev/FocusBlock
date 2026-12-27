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

val LocalIsDarkTheme = compositionLocalOf { true }

fun greenGradientBrush(darkTheme: Boolean): Brush = Brush.horizontalGradient(
    colors = if (darkTheme) {
        listOf(Color(0xFF80A900), Color(0xFF009D7B))
    } else {
        listOf(Color(0xFF7AD626), Color(0xFF2B5E0B))
    },
)

@Composable
fun FocusBlockTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = AppTypography,
    ) {
        CompositionLocalProvider(
            LocalIsDarkTheme provides darkTheme,
            LocalTextStyle provides AppTypography.bodyMedium,
        ) {
            content()
        }
    }
}

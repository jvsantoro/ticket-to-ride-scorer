package com.jvsantoro.ttrscore.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.jvsantoro.ttrscore.R
import com.jvsantoro.ttrscore.model.TrainColor

// ---- Fonts (both SIL Open Font License, see /licenses) ----

val Playfair = FontFamily(
    Font(R.font.playfair_semibold, FontWeight.SemiBold),
    Font(R.font.playfair_extrabold, FontWeight.ExtraBold),
)
val SourceSans = FontFamily(
    Font(R.font.sourcesans_regular, FontWeight.Normal),
    Font(R.font.sourcesans_semibold, FontWeight.SemiBold),
    Font(R.font.sourcesans_bold, FontWeight.Bold),
)

private val base = Typography()
private fun TextStyle.serif(weight: FontWeight = FontWeight.ExtraBold) = copy(fontFamily = Playfair, fontWeight = weight)
private fun TextStyle.sans(weight: FontWeight = FontWeight.Normal) = copy(fontFamily = SourceSans, fontWeight = weight)

private val RailTypography = Typography(
    displayLarge = base.displayLarge.serif(),
    displayMedium = base.displayMedium.serif(),
    displaySmall = base.displaySmall.serif(),
    headlineLarge = base.headlineLarge.serif(),
    headlineMedium = base.headlineMedium.serif(),
    headlineSmall = base.headlineSmall.serif(),
    titleLarge = base.titleLarge.serif(FontWeight.SemiBold).copy(fontSize = 22.sp),
    titleMedium = base.titleMedium.sans(FontWeight.Bold),
    titleSmall = base.titleSmall.sans(FontWeight.Bold),
    bodyLarge = base.bodyLarge.sans(),
    bodyMedium = base.bodyMedium.sans(),
    bodySmall = base.bodySmall.sans().copy(fontSize = 13.sp),
    labelLarge = base.labelLarge.sans(FontWeight.Bold).copy(fontSize = 15.sp),
    labelMedium = base.labelMedium.sans(FontWeight.SemiBold),
    labelSmall = base.labelSmall.sans(FontWeight.SemiBold),
)

// ---- Colors ----

/** Extra colors the vintage look needs beyond Material's scheme. */
@Immutable
data class RailColors(
    val header: Color,
    val onHeader: Color,
    val headerMuted: Color,
    val brass: Color,
    val track: Color,
    val rail: Color,
    val paperLine: Color,
    val stubDark: Color,
    val onStubDark: Color,
    val stubAccent: Color,
    val buttonFill: Color,
    val done: Color,
    val missed: Color,
)

private val LightRail = RailColors(
    header = Color(0xFF7A1F1F),
    onHeader = Color(0xFFFBF5E6),
    headerMuted = Color(0xFFE9D9B4),
    brass = Color(0xFFD9B96A),
    track = Color(0xFF8B6A3E),
    rail = Color(0xFF3B2E22),
    paperLine = Color(0x0F7A1F1F),
    stubDark = Color(0xFF2B2118),
    onStubDark = Color(0xFFF3E9D2),
    stubAccent = Color(0xFFE9C46A),
    buttonFill = Color(0xFFF3E9D2),
    done = Color(0xFF2F6B3A),
    missed = Color(0xFF7A1F1F),
)

private val NightRail = RailColors(
    header = Color(0xFF3A1414),
    onHeader = Color(0xFFF1E6CF),
    headerMuted = Color(0xFFC9B48A),
    brass = Color(0xFFB08D3E),
    track = Color(0xFF6B5236),
    rail = Color(0xFF9C8462),
    paperLine = Color(0x14E9C46A),
    stubDark = Color(0xFF0F0C09),
    onStubDark = Color(0xFFF1E6CF),
    stubAccent = Color(0xFFE9C46A),
    buttonFill = Color(0xFF1C1814),
    done = Color(0xFF3F8A4D),
    missed = Color(0xFF9E3A30),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF7A1F1F),
    onPrimary = Color(0xFFFBF5E6),
    primaryContainer = Color(0xFFF1DCCB),
    onPrimaryContainer = Color(0xFF4A1010),
    secondary = Color(0xFF7A5F1E),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFF2F6B3A),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF3E9D2),
    onBackground = Color(0xFF2B2118),
    surface = Color(0xFFFBF5E6),
    onSurface = Color(0xFF2B2118),
    surfaceVariant = Color(0xFFEFE3C6),
    onSurfaceVariant = Color(0xFF6B5A45),
    surfaceContainer = Color(0xFFFBF5E6),
    surfaceContainerHigh = Color(0xFFF7EEDA),
    outline = Color(0xFFC9B48A),
    outlineVariant = Color(0xFFDCCBA4),
    error = Color(0xFFA3261C),
    errorContainer = Color(0xFFF6D9CF),
    onErrorContainer = Color(0xFF4A1010),
)

private val NightScheme = darkColorScheme(
    primary = Color(0xFFE9C46A),
    onPrimary = Color(0xFF2B2118),
    primaryContainer = Color(0xFF4A3A1C),
    onPrimaryContainer = Color(0xFFF6E3B0),
    secondary = Color(0xFFD9B96A),
    onSecondary = Color(0xFF2B2118),
    tertiary = Color(0xFF7FBF8A),
    onTertiary = Color(0xFF0F2A14),
    background = Color(0xFF1C1814),
    onBackground = Color(0xFFF1E6CF),
    surface = Color(0xFF26211B),
    onSurface = Color(0xFFF1E6CF),
    surfaceVariant = Color(0xFF2F2921),
    onSurfaceVariant = Color(0xFFC9B48A),
    surfaceContainer = Color(0xFF26211B),
    surfaceContainerHigh = Color(0xFF2F2921),
    outline = Color(0xFF5A4C3A),
    outlineVariant = Color(0xFF453A2C),
    error = Color(0xFFF2A08F),
    errorContainer = Color(0xFF5A1C14),
    onErrorContainer = Color(0xFFFBDAD2),
)

val LocalRailColors = staticCompositionLocalOf { LightRail }

object Rail {
    val colors: RailColors
        @Composable get() = LocalRailColors.current
}

@Composable
fun ScorerTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    CompositionLocalProvider(LocalRailColors provides if (dark) NightRail else LightRail) {
        MaterialTheme(
            colorScheme = if (dark) NightScheme else LightScheme,
            typography = RailTypography,
            content = content,
        )
    }
}

val TrainColor.color: Color get() = Color(argb)

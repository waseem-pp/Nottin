package com.nottin.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.nottin.app.data.AppTheme
import com.nottin.app.data.Prefs

data class ThemePalette(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val stroke: Color,
    val primary: Color,
    val primaryDeep: Color,
    val light: Color,
    val text: Color,
    val muted: Color,
    val green: Color,
    val amber: Color,
    val red: Color,
    val glowTop: Color,
    val glowBottom: Color,
    val arcTop: Color,
    val arcBottom: Color,
    val heroGradient: List<Color>,
    val heroBorder: List<Color>,
    val heroPillBg: Color,
    val heroPillBorder: Color,
    val heroTrendBg: Color,
    val heroDivider: Color,
    val cardGradient: List<Color>,
    val cardBorder: Color,
    val tileGradient: List<Color>,
    val tileBorder: Color,
    val iconTileGradient: List<Color>,
    val iconCircleGradient: List<Color>,
    val barGradient: List<Color>,
    val barBorder: List<Color>,
    val activeTabGradient: List<Color>,
    val activeTabBorder: Color,
    val centerBtnGradient: List<Color>,
    val centerBtnBorder: List<Color>,
    val badgeBgGradient: List<Color>,
    val badgeBorder: Color,
    val dotAccent: Color,
    val chartLine: Color,
    val logoGlow: Color,
    val logoBackGradient: List<Color>,
    val logoFrontGradient: List<Color>,
    val logoArrowGradient: List<Color>,
    val logoHeadGradient: List<Color>,
)

private val MidnightPurplePalette = ThemePalette(
    bg = Color(0xFF07040F),
    surface = Color(0xFF130B24),
    surface2 = Color(0xFF1D1136),
    stroke = Color(0x407C3AED),
    primary = Color(0xFF8B5CF6),
    primaryDeep = Color(0xFF6D28D9),
    light = Color(0xFFC4B5FD),
    text = Color.White,
    muted = Color(0xFF9C93B5),
    green = Color(0xFF34D399),
    amber = Color(0xFFFBBF24),
    red = Color(0xFFF87171),
    glowTop = Color(0x597C3AED),
    glowBottom = Color(0x406D28D9),
    arcTop = Color(0x99A78BFA),
    arcBottom = Color(0x80A78BFA),
    heroGradient = listOf(Color(0xFF281652), Color(0xFF140B29), Color(0xFF2D1659)),
    heroBorder = listOf(Color(0x55A78BFA), Color(0xAA8B5CF6)),
    heroPillBg = Color(0x66110A24),
    heroPillBorder = Color(0x44A78BFA),
    heroTrendBg = Color(0x552E1862),
    heroDivider = Color(0x33A78BFA),
    cardGradient = listOf(Color(0xFF1C1238), Color(0xFF110A24)),
    cardBorder = Color(0x4DA78BFA),
    tileGradient = listOf(Color(0xFFA855F7), Color(0xFF6D28D9)),
    tileBorder = Color(0x66E9D5FF),
    iconTileGradient = listOf(Color(0xFF3B1F72), Color(0xFF1F1240)),
    iconCircleGradient = listOf(Color(0xFF4C2A8A), Color(0xFF1F1240)),
    barGradient = listOf(Color(0xEB1A1035), Color(0xF50E081E)),
    barBorder = listOf(Color(0x66A78BFA), Color(0x287C3AED)),
    activeTabGradient = listOf(Color(0xFFA855F7), Color(0xFF6D28D9)),
    activeTabBorder = Color(0x77E9D5FF),
    centerBtnGradient = listOf(Color(0xFF9F67FF), Color(0xFF4C1D95)),
    centerBtnBorder = listOf(Color(0xE6F3E8FF), Color(0x88A78BFA)),
    badgeBgGradient = listOf(Color(0xFF28174E), Color(0xFF170D30)),
    badgeBorder = Color(0x55A78BFA),
    dotAccent = Color(0xFFA855F7),
    chartLine = Color(0xFFC4A6FF),
    logoGlow = Color(0x558B5CF6),
    logoBackGradient = listOf(Color(0xFF9F67FF), Color(0xFF5B21B6)),
    logoFrontGradient = listOf(Color(0xFFF3E8FF), Color(0xFFC084FC), Color(0xFF8B5CF6), Color(0xFF6D28D9)),
    logoArrowGradient = listOf(Color(0xFFF3E8FF), Color(0xFFA855F7), Color(0xFF6D28D9)),
    logoHeadGradient = listOf(Color(0xFFF5F3FF), Color(0xFFA855F7)),
)

private val ObsidianDarkPalette = ThemePalette(
    bg = Color(0xFF060709),
    surface = Color(0xFF111217),
    surface2 = Color(0xFF1B1D24),
    stroke = Color(0x36FFFFFF),
    primary = Color(0xFF636875),
    primaryDeep = Color(0xFF2B2E36),
    light = Color(0xFFE5E7EB),
    text = Color.White,
    muted = Color(0xFF9CA3AF),
    green = Color(0xFF34D399),
    amber = Color(0xFFFBBF24),
    red = Color(0xFFF87171),
    glowTop = Color(0x33D1D5DB),
    glowBottom = Color(0x286B7280),
    arcTop = Color(0x66D1D5DB),
    arcBottom = Color(0x559CA3AF),
    heroGradient = listOf(Color(0xFF1B1D24), Color(0xFF0E0F13), Color(0xFF181A20)),
    heroBorder = listOf(Color(0x4DFFFFFF), Color(0x22FFFFFF)),
    heroPillBg = Color(0x660B0C10),
    heroPillBorder = Color(0x38FFFFFF),
    heroTrendBg = Color(0x5523262F),
    heroDivider = Color(0x26FFFFFF),
    cardGradient = listOf(Color(0xFF16181E), Color(0xFF0C0D11)),
    cardBorder = Color(0x30FFFFFF),
    tileGradient = listOf(Color(0xFF525663), Color(0xFF262830)),
    tileBorder = Color(0x55FFFFFF),
    iconTileGradient = listOf(Color(0xFF2A2D36), Color(0xFF14161B)),
    iconCircleGradient = listOf(Color(0xFF2D303A), Color(0xFF14161B)),
    barGradient = listOf(Color(0xEB15171D), Color(0xF5090A0D)),
    barBorder = listOf(Color(0x4DFFFFFF), Color(0x1EFFFFFF)),
    activeTabGradient = listOf(Color(0xFF4D525E), Color(0xFF262932)),
    activeTabBorder = Color(0x59FFFFFF),
    centerBtnGradient = listOf(Color(0xFF3E424D), Color(0xFF181A20)),
    centerBtnBorder = listOf(Color(0xE6FFFFFF), Color(0x669CA3AF)),
    badgeBgGradient = listOf(Color(0xFF1F222A), Color(0xFF121318)),
    badgeBorder = Color(0x38FFFFFF),
    dotAccent = Color(0xFF8B5CF6),
    chartLine = Color(0xFFE5E7EB),
    logoGlow = Color(0x33E5E7EB),
    logoBackGradient = listOf(Color(0xFF6B7280), Color(0xFF374151)),
    logoFrontGradient = listOf(Color(0xFFFFFFFF), Color(0xFFD1D5DB), Color(0xFF6B7280), Color(0xFF374151)),
    logoArrowGradient = listOf(Color(0xFFFFFFFF), Color(0xFF9CA3AF), Color(0xFF4B5563)),
    logoHeadGradient = listOf(Color(0xFFFFFFFF), Color(0xFF9CA3AF)),
)

object NColors {
    val palette: ThemePalette
        get() = when (Prefs.appTheme) {
            AppTheme.MIDNIGHT_PURPLE -> MidnightPurplePalette
            AppTheme.OBSIDIAN_DARK -> ObsidianDarkPalette
        }

    val Bg get() = palette.bg
    val Surface get() = palette.surface
    val Surface2 get() = palette.surface2
    val Stroke get() = palette.stroke
    val Primary get() = palette.primary
    val PrimaryDeep get() = palette.primaryDeep
    val Light get() = palette.light
    val Text get() = palette.text
    val Muted get() = palette.muted
    val Green get() = palette.green
    val Amber get() = palette.amber
    val Red get() = palette.red
}

@Composable
fun NottinTheme(content: @Composable () -> Unit) {
    val p = NColors.palette
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = p.primary,
            onPrimary = Color.White,
            secondary = p.light,
            background = p.bg,
            onBackground = p.text,
            surface = p.surface,
            onSurface = p.text,
            surfaceVariant = p.surface2,
            onSurfaceVariant = p.muted,
            surfaceContainerHigh = p.surface2,
            error = p.red,
        ),
        typography = Typography(),
        content = content,
    )
}

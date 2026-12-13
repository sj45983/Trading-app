package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class TerminalAccentPreset(
    val label: String,
    val primary: Color,
    val light: Color,
    val container: Color
) {
    OBSIDIAN_GOLD(
        label = "VIP Gold",
        primary = GoldPrimary,
        light = GoldLight,
        container = GoldContainer
    ),
    EMERALD_ALPHA(
        label = "Emerald",
        primary = Color(0xFF00F5A0),
        light = Color(0xFF8CFFD6),
        container = Color(0xFF0A2E23)
    ),
    CYAN_LIQUIDITY(
        label = "Cyan",
        primary = Color(0xFF00D9F5),
        light = Color(0xFF9BEFFF),
        container = Color(0xFF0A2B38)
    ),
    ROYAL_AMETHYST(
        label = "Amethyst",
        primary = Color(0xFFA855F7),
        light = Color(0xFFD8B4FE),
        container = Color(0xFF28133D)
    ),
    CRIMSON_PULSE(
        label = "Crimson",
        primary = Color(0xFFFF477E),
        light = Color(0xFFFFA3BE),
        container = Color(0xFF3A1221)
    );

    companion object {
        fun fromNameOrDefault(name: String?): TerminalAccentPreset =
            entries.find { it.name == name } ?: OBSIDIAN_GOLD
    }
}

enum class CandleColorPreset(
    val label: String,
    val bullArgb: Long,
    val bearArgb: Long
) {
    CLASSIC_EMERALD("Classic", 0xFF00F5A0L, 0xFFFF3B6BL),
    CYBER_NEON("Cyber Neon", 0xFF00D9F5L, 0xFFEC4899L),
    IMPERIAL_GOLD("Gold/Slate", 0xFFF5C542L, 0xFF94A3B8L),
    COLORBLIND_SAFE("Colorblind", 0xFF3B82F6L, 0xFFF97316L),
    MATRIX_TERMINAL("Matrix", 0xFF22C55EL, 0xFFEF4444L)
}

val BullCandleSwatches: List<Pair<String, Long>> = listOf(
    "Emerald" to 0xFF00F5A0L,
    "Cyan" to 0xFF00D9F5L,
    "Azure" to 0xFF3B82F6L,
    "Gold" to 0xFFF5C542L,
    "Mint" to 0xFF22C55EL,
    "Violet" to 0xFFA855F7L
)

val BearCandleSwatches: List<Pair<String, Long>> = listOf(
    "Crimson" to 0xFFFF3B6BL,
    "Magenta" to 0xFFEC4899L,
    "Orange" to 0xFFF97316L,
    "Red" to 0xFFEF4444L,
    "Slate" to 0xFF94A3B8L,
    "Amber" to 0xFFF59E0BL
)

data class TerminalAppearanceConfig(
    val accentPreset: TerminalAccentPreset = TerminalAccentPreset.OBSIDIAN_GOLD,
    val bullCandleArgb: Long = CandleColorPreset.CLASSIC_EMERALD.bullArgb,
    val bearCandleArgb: Long = CandleColorPreset.CLASSIC_EMERALD.bearArgb,
    val hollowBullCandles: Boolean = false,
    val showChartGrid: Boolean = true
) {
    val bullColor: Color get() = Color(bullCandleArgb)
    val bearColor: Color get() = Color(bearCandleArgb)
    val accentColor: Color get() = accentPreset.primary
    val accentLight: Color get() = accentPreset.light
    val accentContainer: Color get() = accentPreset.container
}

val LocalTerminalAppearance = staticCompositionLocalOf { TerminalAppearanceConfig() }

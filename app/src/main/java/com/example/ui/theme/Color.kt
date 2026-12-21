package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.model.AccentPreset

@Immutable
data class PrismColors(
    val background: Color,
    val cardBackground: Color,
    val secondarySurface: Color,
    val cardBorder: Color,
    val divider: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val inactiveBlock: Color,
    val memoryAccent: Color,
    val storageAccent: Color,
    val networkAccent: Color,
    val batteryAccent: Color,
    val temperatureAccent: Color,
    val criticalWarning: Color,
    val isDark: Boolean
) {
    fun withAccentPreset(preset: AccentPreset): PrismColors {
        if (!isDark && preset == AccentPreset.PRISM_DEFAULT) {
            return this
        }
        return copy(
            memoryAccent = Color(preset.memoryHex),
            storageAccent = Color(preset.storageHex),
            networkAccent = Color(preset.networkHex),
            batteryAccent = Color(preset.batteryHex),
            temperatureAccent = Color(preset.tempHex)
        )
    }
}

val DarkCharcoalPrismColors = PrismColors(
    background = Color(0xFF101010),
    cardBackground = Color(0xFF191919),
    secondarySurface = Color(0xFF222222),
    cardBorder = Color(0xFF303030),
    divider = Color(0xFF262626),
    primaryText = Color(0xFFF2F2F2),
    secondaryText = Color(0xFF999999),
    mutedText = Color(0xFF666666),
    inactiveBlock = Color(0xFF2A2A2A),
    memoryAccent = Color(0xFF78A9FA),
    storageAccent = Color(0xFFB39AF5),
    networkAccent = Color(0xFF5DD6C0),
    batteryAccent = Color(0xFF8BCB88),
    temperatureAccent = Color(0xFFF2AC63),
    criticalWarning = Color(0xFFF07878),
    isDark = true
)

val AmoledPrismColors = DarkCharcoalPrismColors.copy(
    background = Color(0xFF000000),
    cardBackground = Color(0xFF0E0E0E),
    secondarySurface = Color(0xFF171717),
    cardBorder = Color(0xFF262626),
    divider = Color(0xFF1F1F1F),
    inactiveBlock = Color(0xFF202020),
    isDark = true
)

val LightPrismColors = PrismColors(
    background = Color(0xFFF3F4F6),
    cardBackground = Color(0xFFFFFFFF),
    secondarySurface = Color(0xFFECEEF2),
    cardBorder = Color(0xFFDCDFE6),
    divider = Color(0xFFE7E9EF),
    primaryText = Color(0xFF141518),
    secondaryText = Color(0xFF555B66),
    mutedText = Color(0xFF838A96),
    inactiveBlock = Color(0xFFE2E5EC),
    memoryAccent = Color(0xFF2E6CE6),
    storageAccent = Color(0xFF7B57E0),
    networkAccent = Color(0xFF179982),
    batteryAccent = Color(0xFF349444),
    temperatureAccent = Color(0xFFD47412),
    criticalWarning = Color(0xFFD64545),
    isDark = false
)

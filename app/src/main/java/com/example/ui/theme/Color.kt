package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.model.AccentPreset

@Immutable
data class PrismColors(
    val background: Color,
    val cardBackground: Color,
    val glassBaseTint: Color,
    val glassSpecular: Color,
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
    val orbBlue: Color,
    val orbViolet: Color,
    val orbTeal: Color,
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
    background = Color(0xFF0A0B10),
    cardBackground = Color(0xFF171922),
    glassBaseTint = Color(0xFF1E2230),
    glassSpecular = Color(0xFFFFFFFF),
    secondarySurface = Color(0xFF232736),
    cardBorder = Color(0xFF3A3F52),
    divider = Color(0xFF292E3D),
    primaryText = Color(0xFFF5F7FB),
    secondaryText = Color(0xFFA7B0C0),
    mutedText = Color(0xFF70798A),
    inactiveBlock = Color(0xFF272C3B),
    memoryAccent = Color(0xFF78A9FA),
    storageAccent = Color(0xFFB39AF5),
    networkAccent = Color(0xFF5DD6C0),
    batteryAccent = Color(0xFF8BCB88),
    temperatureAccent = Color(0xFFF2AC63),
    criticalWarning = Color(0xFFF07878),
    orbBlue = Color(0xFF3E78E0),
    orbViolet = Color(0xFF7B57E0),
    orbTeal = Color(0xFF299C92),
    isDark = true
)

val AmoledPrismColors = DarkCharcoalPrismColors.copy(
    background = Color(0xFF000000),
    cardBackground = Color(0xFF0D0E14),
    glassBaseTint = Color(0xFF141722),
    secondarySurface = Color(0xFF1A1D29),
    cardBorder = Color(0xFF2D3242),
    divider = Color(0xFF202430),
    inactiveBlock = Color(0xFF1E222E),
    orbBlue = Color(0xFF2B5BB8),
    orbViolet = Color(0xFF5E3EB8),
    orbTeal = Color(0xFF1E7B73),
    isDark = true
)

val LightPrismColors = PrismColors(
    background = Color(0xFFEEF1F7),
    cardBackground = Color(0xFFFFFFFF),
    glassBaseTint = Color(0xFFF7F9FD),
    glassSpecular = Color(0xFFFFFFFF),
    secondarySurface = Color(0xFFE4E8F1),
    cardBorder = Color(0xFFD0D6E4),
    divider = Color(0xFFDFE4EF),
    primaryText = Color(0xFF12151C),
    secondaryText = Color(0xFF505969),
    mutedText = Color(0xFF7A8394),
    inactiveBlock = Color(0xFFDDE2EE),
    memoryAccent = Color(0xFF2E6CE6),
    storageAccent = Color(0xFF7350DE),
    networkAccent = Color(0xFF14947E),
    batteryAccent = Color(0xFF2F9142),
    temperatureAccent = Color(0xFFD17210),
    criticalWarning = Color(0xFFD64545),
    orbBlue = Color(0xFF7AAAF8),
    orbViolet = Color(0xFFB39AF5),
    orbTeal = Color(0xFF5ED4C0),
    isDark = false
)

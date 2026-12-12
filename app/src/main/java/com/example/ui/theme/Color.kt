package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

object TestKoshPalette {
    // Brand: Rajasthani Maroon + Saffron
    val Primary = Color(0xFF8B1E3F)
    val PrimaryHover = Color(0xFF741833)
    val Accent = Color(0xFFD97706)

    // Light mode surfaces
    val Background = Color(0xFFFBF7F3)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceSoft = Color(0xFFF5EEE7)
    val Border = Color(0xFFEADFD6)

    // Light mode text
    val TextPrimary = Color(0xFF2B1B1F)
    val TextSecondary = Color(0xFF7A6A6A)
    val TextMuted = Color(0xFFA39595)

    // Dark mode surfaces and text
    val DarkPrimary = Color(0xFFF08CA8)
    val DarkAccent = Color(0xFFFBBF24)
    val DarkBackground = Color(0xFF170F12)
    val DarkSurface = Color(0xFF22171B)
    val DarkSurfaceSoft = Color(0xFF2C2025)
    val DarkBorder = Color(0xFF3A2A30)
    val DarkTextPrimary = Color(0xFFF6ECEE)
    val DarkTextSecondary = Color(0xFFB7A3A8)
    val DarkTextMuted = Color(0xFF8C7A80)

    // Status colors (light)
    val Success = Color(0xFF15803D)
    val Error = Color(0xFFDC2626)
    val Warning = Color(0xFFD97706)
    val Info = Color(0xFF0284C7)

    // Status colors (dark)
    val DarkSuccess = Color(0xFF4ADE80)
    val DarkError = Color(0xFFF87171)
    val DarkWarning = Color(0xFFFBBF24)
    val DarkInfo = Color(0xFF38BDF8)

    // Soft status / selection surfaces
    val PrimarySoft = Color(0xFFF6E7EC)
    val AccentSoft = Color(0xFFFEF3C7)
    val SuccessSoft = Color(0xFFE8F5EC)
    val ErrorSoft = Color(0xFFFEECEC)
    val WarningSoft = Color(0xFFFFF4DF)
    val InfoSoft = Color(0xFFE8F4FA)

    // Podium & Medal colors
    val RankGold = Color(0xFFD99B00)
    val RankGoldSoft = Color(0xFFFFF6D6)
    val RankSilver = Color(0xFF64748B)
    val RankSilverSoft = Color(0xFFF1F5F9)
    val RankBronze = Color(0xFFB45309)
    val RankBronzeSoft = Color(0xFFFFEDD5)

    val DarkRankGold = Color(0xFFFACC15)
    val DarkRankGoldSoft = Color(0xFF3A3010)
    val DarkRankSilver = Color(0xFFCBD5E1)
    val DarkRankSilverSoft = Color(0xFF28303D)
    val DarkRankBronze = Color(0xFFFB923C)
    val DarkRankBronzeSoft = Color(0xFF3A2414)
}

@Immutable
data class TestKoshColors(
    val primary: Color,
    val accent: Color,
    val background: Color,
    val surface: Color,
    val surfaceSoft: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val error: Color,
    val warning: Color,
    val info: Color,
    val primarySoft: Color,
    val accentSoft: Color,
    val successSoft: Color,
    val errorSoft: Color,
    val warningSoft: Color,
    val infoSoft: Color,
    val rankGold: Color,
    val rankGoldSoft: Color,
    val rankSilver: Color,
    val rankSilverSoft: Color,
    val rankBronze: Color,
    val rankBronzeSoft: Color,
    val onPrimary: Color,
    val header: Color,
    val onHeader: Color,
    val isDark: Boolean,
) {
    val goldSoft: Color get() = accentSoft

    companion object {
        val Light = TestKoshColors(
            primary = TestKoshPalette.Primary,
            accent = TestKoshPalette.Accent,
            background = TestKoshPalette.Background,
            surface = TestKoshPalette.Surface,
            surfaceSoft = TestKoshPalette.SurfaceSoft,
            border = TestKoshPalette.Border,
            textPrimary = TestKoshPalette.TextPrimary,
            textSecondary = TestKoshPalette.TextSecondary,
            textMuted = TestKoshPalette.TextMuted,
            success = TestKoshPalette.Success,
            error = TestKoshPalette.Error,
            warning = TestKoshPalette.Warning,
            info = TestKoshPalette.Info,
            primarySoft = TestKoshPalette.PrimarySoft,
            accentSoft = TestKoshPalette.AccentSoft,
            successSoft = TestKoshPalette.SuccessSoft,
            errorSoft = TestKoshPalette.ErrorSoft,
            warningSoft = TestKoshPalette.WarningSoft,
            infoSoft = TestKoshPalette.InfoSoft,
            rankGold = TestKoshPalette.RankGold,
            rankGoldSoft = TestKoshPalette.RankGoldSoft,
            rankSilver = TestKoshPalette.RankSilver,
            rankSilverSoft = TestKoshPalette.RankSilverSoft,
            rankBronze = TestKoshPalette.RankBronze,
            rankBronzeSoft = TestKoshPalette.RankBronzeSoft,
            onPrimary = Color.White,
            header = TestKoshPalette.Primary,
            onHeader = Color.White,
            isDark = false,
        )

        val Dark = TestKoshColors(
            primary = TestKoshPalette.DarkPrimary,
            accent = TestKoshPalette.DarkAccent,
            background = TestKoshPalette.DarkBackground,
            surface = TestKoshPalette.DarkSurface,
            surfaceSoft = TestKoshPalette.DarkSurfaceSoft,
            border = TestKoshPalette.DarkBorder,
            textPrimary = TestKoshPalette.DarkTextPrimary,
            textSecondary = TestKoshPalette.DarkTextSecondary,
            textMuted = TestKoshPalette.DarkTextMuted,
            success = TestKoshPalette.DarkSuccess,
            error = TestKoshPalette.DarkError,
            warning = TestKoshPalette.DarkWarning,
            info = TestKoshPalette.DarkInfo,
            primarySoft = Color(0xFF3A2029),
            accentSoft = Color(0xFF3A2E12),
            successSoft = Color(0xFF14301F),
            errorSoft = Color(0xFF3A1A1A),
            warningSoft = Color(0xFF3A2C12),
            infoSoft = Color(0xFF12303F),
            rankGold = TestKoshPalette.DarkRankGold,
            rankGoldSoft = TestKoshPalette.DarkRankGoldSoft,
            rankSilver = TestKoshPalette.DarkRankSilver,
            rankSilverSoft = TestKoshPalette.DarkRankSilverSoft,
            rankBronze = TestKoshPalette.DarkRankBronze,
            rankBronzeSoft = TestKoshPalette.DarkRankBronzeSoft,
            onPrimary = Color(0xFF3A0A1B),
            header = TestKoshPalette.DarkSurface,
            onHeader = TestKoshPalette.DarkPrimary,
            isDark = true,
        )
    }
}

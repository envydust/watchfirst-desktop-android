package com.nuvio.app.core.ui

import androidx.compose.ui.graphics.Color

data class ThemeColorPalette(
    val secondary: Color,
    val secondaryVariant: Color,
    val accentGradient: List<Color> = listOf(secondary),
    val nativeAccentHex: String,
    val onSecondary: Color = Color.White,
    val onSecondaryVariant: Color = Color.White,
    val focusRing: Color,
    val focusBackground: Color,
    val background: Color = Color(0xFF0D0D0D),
    val backgroundElevated: Color = Color(0xFF1A1A1A),
    val backgroundCard: Color = Color(0xFF242424),
    /** Dark text over light surfaces (Frutiger Aero). */
    val light: Boolean = false,
    val textPrimary: Color = Color(0xFFF5F7F8),
    val textSecondary: Color = Color(0xFFB8BEC5),
    val textMuted: Color = Color(0xFF969CA3),
    val borderDefault: Color = Color(0xFF2C3843),
) {
    /** Colour of translucent lines and veils: white over dark screens, deep blue over light ones. */
    val veil: Color get() = if (light) textPrimary else Color.White
}

object ThemeColors {

    val Gold = ThemeColorPalette(
        secondary = Color(0xFFE8A91C),
        secondaryVariant = Color(0xFF9A6200),
        accentGradient = listOf(
            Color(0xFF8A5700),
            Color(0xFFE8A91C),
            Color(0xFFFFF1A8),
            Color(0xFFFFD45C),
            Color(0xFF9A6200),
        ),
        nativeAccentHex = "#FFD45C",
        onSecondary = Color(0xFF111111),
        onSecondaryVariant = Color.White,
        focusRing = Color(0xFFFFD45C),
        focusBackground = Color(0xFF3D2D1A),
        background = Color(0xFF0F0E0B),
        backgroundElevated = Color(0xFF1D1A14),
        backgroundCard = Color(0xFF262116),
    )

    val Jade = ThemeColorPalette(
        secondary = Color(0xFF22D37C),
        secondaryVariant = Color(0xFF0BBF9A),
        accentGradient = listOf(Color(0xFF7BF08D), Color(0xFF22D37C), Color(0xFF0BBF9A)),
        nativeAccentHex = "#7BF08D",
        onSecondary = Color(0xFF111111),
        onSecondaryVariant = Color(0xFF111111),
        focusRing = Color(0xFF7BF08D),
        focusBackground = Color(0xFF153A2C),
        background = Color(0xFF0B0F0D),
        backgroundElevated = Color(0xFF141D18),
        backgroundCard = Color(0xFF16251D),
    )

    val RoseGold = ThemeColorPalette(
        secondary = Color(0xFFEC70A9),
        secondaryVariant = Color(0xFFB75AFF),
        accentGradient = listOf(Color(0xFFB75AFF), Color(0xFFEC70A9), Color(0xFFFFB37A)),
        nativeAccentHex = "#FFB37A",
        onSecondary = Color(0xFF111111),
        onSecondaryVariant = Color.White,
        focusRing = Color(0xFFFFB37A),
        focusBackground = Color(0xFF442037),
        background = Color(0xFF100C0F),
        backgroundElevated = Color(0xFF1F161D),
        backgroundCard = Color(0xFF281A24),
    )

    val ArcticBlue = ThemeColorPalette(
        secondary = Color(0xFF3185F5),
        secondaryVariant = Color(0xFF4D55E8),
        accentGradient = listOf(Color(0xFF4DE3FF), Color(0xFF3185F5), Color(0xFF4D55E8)),
        nativeAccentHex = "#4DE3FF",
        onSecondary = Color.White,
        onSecondaryVariant = Color.White,
        focusRing = Color(0xFF4DE3FF),
        focusBackground = Color(0xFF172844),
        background = Color(0xFF0B0E14),
        backgroundElevated = Color(0xFF141A24),
        backgroundCard = Color(0xFF161E2A),
    )

    val Graphite = ThemeColorPalette(
        secondary = Color(0xFFAAB2BE),
        secondaryVariant = Color(0xFF687381),
        accentGradient = listOf(Color(0xFFF3F5F7), Color(0xFFAAB2BE), Color(0xFF687381)),
        nativeAccentHex = "#F3F5F7",
        onSecondary = Color(0xFF111111),
        onSecondaryVariant = Color(0xFFFFFFFF),
        focusRing = Color(0xFFF3F5F7),
        focusBackground = Color(0xFF30343A),
        background = Color(0xFF0C0D0F),
        backgroundElevated = Color(0xFF17191D),
        backgroundCard = Color(0xFF20242A),
    )

    val Crimson = ThemeColorPalette(
        secondary = Color(0xFFE53935),
        secondaryVariant = Color(0xFFC62828),
        nativeAccentHex = "#E53935",
        focusRing = Color(0xFFFF5252),
        focusBackground = Color(0xFF3D1A1A),
        background = Color(0xFF0D0D0D),
        backgroundElevated = Color(0xFF1A1A1A),
        backgroundCard = Color(0xFF241A1A),
    )

    val Ocean = ThemeColorPalette(
        secondary = Color(0xFF1E88E5),
        secondaryVariant = Color(0xFF1565C0),
        nativeAccentHex = "#1E88E5",
        focusRing = Color(0xFF42A5F5),
        focusBackground = Color(0xFF1A2D3D),
        background = Color(0xFF0D0D0F),
        backgroundElevated = Color(0xFF1A1A1E),
        backgroundCard = Color(0xFF1A1F24),
    )

    val Violet = ThemeColorPalette(
        secondary = Color(0xFF8E24AA),
        secondaryVariant = Color(0xFF6A1B9A),
        nativeAccentHex = "#8E24AA",
        focusRing = Color(0xFFAB47BC),
        focusBackground = Color(0xFF2D1A3D),
        background = Color(0xFF0D0D0F),
        backgroundElevated = Color(0xFF1A1A1E),
        backgroundCard = Color(0xFF1F1A24),
    )

    val Emerald = ThemeColorPalette(
        secondary = Color(0xFF43A047),
        secondaryVariant = Color(0xFF2E7D32),
        nativeAccentHex = "#43A047",
        focusRing = Color(0xFF66BB6A),
        focusBackground = Color(0xFF1A3D1E),
        background = Color(0xFF0D0D0D),
        backgroundElevated = Color(0xFF1A1A1A),
        backgroundCard = Color(0xFF1A241A),
    )

    val Amber = ThemeColorPalette(
        secondary = Color(0xFFFB8C00),
        secondaryVariant = Color(0xFFEF6C00),
        nativeAccentHex = "#FB8C00",
        focusRing = Color(0xFFFFA726),
        focusBackground = Color(0xFF3D2D1A),
        background = Color(0xFF0F0D0D),
        backgroundElevated = Color(0xFF1E1A1A),
        backgroundCard = Color(0xFF24201A),
    )

    val Rose = ThemeColorPalette(
        secondary = Color(0xFFD81B60),
        secondaryVariant = Color(0xFFC2185B),
        nativeAccentHex = "#D81B60",
        focusRing = Color(0xFFEC407A),
        focusBackground = Color(0xFF3D1A2D),
        background = Color(0xFF0D0D0D),
        backgroundElevated = Color(0xFF1A1A1A),
        backgroundCard = Color(0xFF241A1F),
    )

    val White = ThemeColorPalette(
        // Same palette as the WATCHFIRST PC app.
        secondary = Color(0xFF39FF14),
        secondaryVariant = Color(0xFF20C987),
        accentGradient = listOf(Color(0xFF39FF14), Color(0xFF20C987)),
        nativeAccentHex = "#39FF14",
        onSecondary = Color(0xFF071108),
        onSecondaryVariant = Color(0xFF071108),
        focusRing = Color(0xFF7CFF64),
        focusBackground = Color(0xFF153523),
        background = Color(0xFF080C10),
        backgroundElevated = Color(0xFF111820),
        backgroundCard = Color(0xFF17212B),
    )

    val Neon = ThemeColorPalette(
        secondary = Color(0xFFFF6FDB),
        secondaryVariant = Color(0xFF29E0FF),
        accentGradient = listOf(Color(0xFFFF4FCE), Color(0xFF29E0FF)),
        nativeAccentHex = "#FF6FDB",
        onSecondary = Color(0xFF21021C),
        onSecondaryVariant = Color(0xFF04202A),
        focusRing = Color(0xFF29E0FF),
        focusBackground = Color(0xFF33155F),
        background = Color(0xFF0B0620),
        backgroundElevated = Color(0xFF150A31),
        backgroundCard = Color(0xFF1D0F42),
        textSecondary = Color(0xFFC9BFE8),
        textMuted = Color(0xFFA79BCB),
        borderDefault = Color(0xFF3A2770),
    )

    val Cinema = ThemeColorPalette(
        secondary = Color(0xFFF3CF7E),
        secondaryVariant = Color(0xFFC68F33),
        accentGradient = listOf(Color(0xFFFFE9B0), Color(0xFFC68F33)),
        nativeAccentHex = "#F3CF7E",
        onSecondary = Color(0xFF2A1402),
        onSecondaryVariant = Color(0xFF2A1402),
        focusRing = Color(0xFFFFE19A),
        focusBackground = Color(0xFF47141B),
        background = Color(0xFF120306),
        backgroundElevated = Color(0xFF1F060B),
        backgroundCard = Color(0xFF2A070D),
        textSecondary = Color(0xFFDCC4B4),
        textMuted = Color(0xFFB59A8B),
        borderDefault = Color(0xFF57262A),
    )

    val PretoPuro = ThemeColorPalette(
        secondary = Color(0xFF39FF14),
        secondaryVariant = Color(0xFF20C987),
        accentGradient = listOf(Color(0xFF39FF14), Color(0xFF20C987)),
        nativeAccentHex = "#39FF14",
        onSecondary = Color(0xFF071108),
        onSecondaryVariant = Color(0xFF071108),
        focusRing = Color.White,
        focusBackground = Color(0xFF1C1C1C),
        background = Color.Black,
        backgroundElevated = Color(0xFF0A0A0A),
        backgroundCard = Color(0xFF0C0C0C),
        borderDefault = Color(0xFF2A2A2A),
    )

    val VerdeOuro = ThemeColorPalette(
        secondary = Color(0xFF3DDC84),
        secondaryVariant = Color(0xFFE6BF68),
        accentGradient = listOf(Color(0xFF3DDC84), Color(0xFFE6BF68)),
        nativeAccentHex = "#3DDC84",
        onSecondary = Color(0xFF04130A),
        onSecondaryVariant = Color(0xFF1C1302),
        focusRing = Color(0xFFF1D083),
        focusBackground = Color(0xFF123A25),
        background = Color(0xFF030806),
        backgroundElevated = Color(0xFF05110B),
        backgroundCard = Color(0xFF07180F),
        textSecondary = Color(0xFFC3D2C4),
        textMuted = Color(0xFF94A897),
        borderDefault = Color(0xFF2C4A33),
    )

    val FrutigerAero = ThemeColorPalette(
        secondary = Color(0xFF0A5F9E),
        secondaryVariant = Color(0xFF2F7D12),
        accentGradient = listOf(Color(0xFF1596E8), Color(0xFF54C11F)),
        nativeAccentHex = "#0A5F9E",
        focusRing = Color(0xFF0A7FD0),
        focusBackground = Color(0xFFC4E6F9),
        background = Color(0xFF8FD3F7),
        backgroundElevated = Color(0xFFE9F6FE),
        backgroundCard = Color(0xFFF4FBFF),
        light = true,
        textPrimary = Color(0xFF06304D),
        textSecondary = Color(0xFF1B4C69),
        textMuted = Color(0xFF214F6A),
        borderDefault = Color(0xFFA9D3EA),
    )

    fun getColorPalette(
        theme: AppTheme,
        customColors: CustomThemeColors = CustomThemeColors.Default,
    ): ThemeColorPalette = when (theme) {
        AppTheme.CUSTOM -> customColors.toColorPalette()
        AppTheme.GOLD -> Gold
        AppTheme.JADE -> Jade
        AppTheme.ROSE_GOLD -> RoseGold
        AppTheme.ARCTIC_BLUE -> ArcticBlue
        AppTheme.GRAPHITE -> Graphite
        AppTheme.CRIMSON -> Crimson
        AppTheme.OCEAN -> Ocean
        AppTheme.VIOLET -> Violet
        AppTheme.EMERALD -> Emerald
        AppTheme.AMBER -> Amber
        AppTheme.ROSE -> Rose
        AppTheme.WHITE -> White
        AppTheme.NEON -> Neon
        AppTheme.CINEMA -> Cinema
        AppTheme.PRETO_PURO -> PretoPuro
        AppTheme.VERDE_OURO -> VerdeOuro
        AppTheme.FRUTIGER_AERO -> FrutigerAero
    }
}

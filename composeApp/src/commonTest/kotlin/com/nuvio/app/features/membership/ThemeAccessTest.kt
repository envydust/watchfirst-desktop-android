package com.nuvio.app.features.membership

import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.core.ui.AppTheme
import com.nuvio.app.core.ui.CustomThemeColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ThemeAccessTest {
    private val complete = listOf(AppTheme.WHITE) + watchfirstThemes

    @Test
    fun basicPlanOnlyHasTheWatchfirstTheme() {
        val entitled = CosmeticEntitlements(setOf(CosmeticEntitlement.GOLD_THEME))

        assertEquals(listOf(AppTheme.WHITE), availableAppThemes(entitled, max = false))
        AppTheme.entries.forEach { theme ->
            assertEquals(AppTheme.WHITE, resolveAppTheme(theme, entitled, max = false))
        }
    }

    @Test
    fun maxPlanGetsTheCompleteThemesFirst() {
        val themes = availableAppThemes(CosmeticEntitlements.None, max = true)

        assertEquals(complete, themes.take(complete.size))
        assertEquals(themes.size, themes.distinct().size)
        watchfirstThemes.forEach { theme ->
            assertEquals(theme, resolveAppTheme(theme, CosmeticEntitlements.None, max = true))
        }
    }

    @Test
    fun nothingSavedMeansTheWatchfirstTheme() {
        assertEquals(AppTheme.WHITE, resolveAppTheme(null, CosmeticEntitlements.None, max = true))
        assertEquals(AppTheme.WHITE, resolveAppTheme(null, CosmeticEntitlements.None, max = false))
    }

    @Test
    fun buttonColorsFollowTheBuildSwitch() {
        val themes = availableAppThemes(CosmeticEntitlements.None, max = true)

        assertEquals(AppFeaturePolicy.themeSelectionEnabled, AppTheme.CRIMSON in themes)
        assertEquals(AppFeaturePolicy.themeSelectionEnabled, AppTheme.CUSTOM in themes)
        assertTrue(AppTheme.GOLD !in themes)
        assertEquals(AppTheme.WHITE, resolveAppTheme(AppTheme.JADE, CosmeticEntitlements.None, max = true))
    }

    @Test
    fun savedGradientUsesItsMainColorAfterMembershipLossAndReturnsOnRenewal() {
        val saved = CustomThemeColors(0x112233, 0x445566, 0x778899)

        assertEquals(CustomThemeColors.solid(0x445566), resolveCustomThemeColors(saved, null))
        assertEquals(saved, resolveCustomThemeColors(saved, MemberTier.SUPPORTER))
        assertEquals("#112233,#445566,#778899", saved.encode())
    }

    @Test
    fun bothMemberTiersKeepAllGradientStops() {
        val colors = CustomThemeColors(0xFF0000, 0x00FF00, 0x0000FF)

        MemberTier.entries.forEach { tier ->
            assertEquals(colors, resolveCustomThemeColors(colors, tier))
        }
    }

    @Test
    fun solidColorsStayTheSameAcrossMembershipChanges() {
        val colors = CustomThemeColors.solid(0x123456)

        (listOf(null) + MemberTier.entries).forEach { tier ->
            assertEquals(colors, resolveCustomThemeColors(colors, tier))
        }
    }
}

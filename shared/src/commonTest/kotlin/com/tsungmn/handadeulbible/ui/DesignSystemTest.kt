package com.tsungmn.handadeulbible.ui

import com.tsungmn.handadeulbible.ui.components.BibleTranslationOrder
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulTab
import com.tsungmn.handadeulbible.ui.components.RecordingStatus
import com.tsungmn.handadeulbible.ui.components.VerseSelectionMode
import com.tsungmn.handadeulbible.ui.navigation.GlobalAppState
import com.tsungmn.handadeulbible.ui.navigation.HandadeulRoute
import com.tsungmn.handadeulbible.ui.navigation.HandadeulThemeMode
import com.tsungmn.handadeulbible.ui.navigation.resolveDarkTheme
import com.tsungmn.handadeulbible.ui.navigation.resolveScriptureScale
import com.tsungmn.handadeulbible.ui.navigation.toRoute
import com.tsungmn.handadeulbible.ui.navigation.toTabOrNull
import com.tsungmn.handadeulbible.ui.theme.DarkHandadeulExtendedColors
import com.tsungmn.handadeulbible.ui.theme.HandadeulDarkColorScheme
import com.tsungmn.handadeulbible.ui.theme.HandadeulLightColorScheme
import com.tsungmn.handadeulbible.ui.theme.HandadeulScriptType
import com.tsungmn.handadeulbible.ui.theme.LightHandadeulExtendedColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesignSystemTest {

    @Test
    fun bottomBarHasFinalFourTabsInOrder() {
        assertEquals(
            listOf(
                HandadeulTab.HOME,
                HandadeulTab.BIBLE,
                HandadeulTab.RECORDING,
                HandadeulTab.HYMN,
            ),
            HandadeulTab.entries,
        )
    }

    @Test
    fun buttonVariantsIncludeAllFigmaStatesAndDestructive() {
        val variants = HandadeulButtonVariant.entries.toSet()
        assertEquals(6, variants.size)
        assertTrue(HandadeulButtonVariant.Confirm in variants)
        assertTrue(HandadeulButtonVariant.Disabled in variants)
        assertTrue(HandadeulButtonVariant.Default in variants)
        assertTrue(HandadeulButtonVariant.Cancel in variants)
        assertTrue(HandadeulButtonVariant.Selected in variants)
        assertTrue(HandadeulButtonVariant.Destructive in variants)
    }

    @Test
    fun domainComponentEnumsCoverExpectedStates() {
        assertEquals(
            setOf(
                BibleTranslationOrder.None,
                BibleTranslationOrder.Primary,
                BibleTranslationOrder.Secondary,
            ),
            BibleTranslationOrder.entries.toSet(),
        )
        assertEquals(
            setOf(
                VerseSelectionMode.None,
                VerseSelectionMode.Unselected,
                VerseSelectionMode.Selected,
            ),
            VerseSelectionMode.entries.toSet(),
        )
        assertEquals(
            setOf(RecordingStatus.Recording, RecordingStatus.Paused),
            RecordingStatus.entries.toSet(),
        )
    }

    @Test
    fun scriptTypesCoverMultiLanguageTargets() {
        assertEquals(
            setOf(
                HandadeulScriptType.HANGUL,
                HandadeulScriptType.LATIN_CYRILLIC,
                HandadeulScriptType.CJK,
            ),
            HandadeulScriptType.entries.toSet(),
        )
    }

    @Test
    fun lightAndDarkColorSystemsAreDistinctAndOpaque() {
        assertNotEquals(HandadeulLightColorScheme.primary, HandadeulDarkColorScheme.primary)
        assertNotEquals(HandadeulLightColorScheme.background, HandadeulDarkColorScheme.background)
        assertNotEquals(HandadeulLightColorScheme.surface, HandadeulDarkColorScheme.surface)
        assertNotEquals(LightHandadeulExtendedColors.textMuted, DarkHandadeulExtendedColors.textMuted)

        assertEquals(1f, HandadeulLightColorScheme.primary.alpha)
        assertEquals(1f, HandadeulDarkColorScheme.primary.alpha)
        assertEquals(1f, HandadeulLightColorScheme.background.alpha)
        assertEquals(1f, HandadeulDarkColorScheme.background.alpha)
    }

    @Test
    fun worshipModeOverridesThemeAndScalesScripture() {
        val worshipLight = GlobalAppState(
            themeMode = HandadeulThemeMode.LIGHT,
            isWorshipMode = true,
        )
        assertTrue(worshipLight.resolveDarkTheme(systemDark = false))
        assertEquals(1.15f, worshipLight.resolveScriptureScale())

        val normalLight = GlobalAppState(
            themeMode = HandadeulThemeMode.LIGHT,
            isWorshipMode = false,
        )
        assertFalse(normalLight.resolveDarkTheme(systemDark = true))
        assertEquals(1.0f, normalLight.resolveScriptureScale())

        val normalDark = GlobalAppState(
            themeMode = HandadeulThemeMode.DARK,
            isWorshipMode = false,
        )
        assertTrue(normalDark.resolveDarkTheme(systemDark = false))

        val followSystem = GlobalAppState(
            themeMode = HandadeulThemeMode.SYSTEM,
            isWorshipMode = false,
        )
        assertTrue(followSystem.resolveDarkTheme(systemDark = true))
        assertFalse(followSystem.resolveDarkTheme(systemDark = false))
    }

    @Test
    fun tabAndRouteConversionRoundTripsCleanly() {
        HandadeulTab.entries.forEach { tab ->
            assertEquals(tab, tab.toRoute().toTabOrNull())
        }
        assertNull(HandadeulRoute.Appendix.toTabOrNull())
        assertNull(HandadeulRoute.Settings.toTabOrNull())
        assertNull(HandadeulRoute.BibleSearch.toTabOrNull())
        assertNull(HandadeulRoute.BibleTranslations.toTabOrNull())
        assertNull(HandadeulRoute.BibleBookIntro.toTabOrNull())
        assertNull(HandadeulRoute.BibleMemoEditor.toTabOrNull())
        assertNull(HandadeulRoute.ActiveRecording.toTabOrNull())
        assertNull(HandadeulRoute.SermonDetail("s1").toTabOrNull())
        assertNull(HandadeulRoute.BiblePassagePicker("s1").toTabOrNull())
        assertNull(HandadeulRoute.ReadingPlan.toTabOrNull())
        assertNull(HandadeulRoute.ReadingPlanWizard.toTabOrNull())
    }
}

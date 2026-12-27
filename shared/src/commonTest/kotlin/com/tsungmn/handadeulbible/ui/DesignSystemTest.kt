package com.tsungmn.handadeulbible.ui

import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulTab
import com.tsungmn.handadeulbible.ui.theme.DarkHandadeulExtendedColors
import com.tsungmn.handadeulbible.ui.theme.HandadeulDarkColorScheme
import com.tsungmn.handadeulbible.ui.theme.HandadeulLightColorScheme
import com.tsungmn.handadeulbible.ui.theme.HandadeulScriptType
import com.tsungmn.handadeulbible.ui.theme.LightHandadeulExtendedColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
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
}

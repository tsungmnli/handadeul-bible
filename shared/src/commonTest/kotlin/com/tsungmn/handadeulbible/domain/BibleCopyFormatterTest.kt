package com.tsungmn.handadeulbible.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BibleCopyFormatterTest {

    private val sampleEntries = listOf(
        CopyVerseEntry(1, "태초에 하나님이 천지를 창조하시니라", "Эхэнд Бурхан тэнгэр ба газрыг бүтээжээ."),
        CopyVerseEntry(2, "땅이 혼돈하고 공허하며", null),
    )

    @Test
    fun defaultFormatUsesFullNameTopReferenceAndParallelText() {
        val result = BibleCopyFormatter.format(
            bookFullName = "창세기",
            bookShortName = "창",
            chapter = 1,
            entries = sampleEntries,
            settings = BibleCopyFormatSettings(),
        )
        assertTrue(result.startsWith("창세기 1:1~2\n"))
        assertTrue(result.contains("1 태초에 하나님이 천지를 창조하시니라\nЭхэнд Бурхан"))
        assertTrue(result.contains("2 땅이 혼돈하고 공허하며"))
    }

    @Test
    fun shortNameBottomReferenceWithoutNumbersOrSecondary() {
        val result = BibleCopyFormatter.format(
            bookFullName = "창세기",
            bookShortName = "창",
            chapter = 1,
            entries = sampleEntries,
            settings = BibleCopyFormatSettings(
                useShortBookName = true,
                includeVerseNumbers = false,
                includeSecondaryTranslation = false,
                referencePosition = CopyReferencePosition.BOTTOM,
            ),
        )
        assertEquals(
            "태초에 하나님이 천지를 창조하시니라\n땅이 혼돈하고 공허하며\n- 창 1:1~2",
            result,
        )
    }

    @Test
    fun singleVerseNoReferenceOmitsHeaderAndFooter() {
        val result = BibleCopyFormatter.format(
            bookFullName = "창세기",
            bookShortName = "창",
            chapter = 1,
            entries = listOf(sampleEntries.first()),
            settings = BibleCopyFormatSettings(
                includeSecondaryTranslation = false,
                referencePosition = CopyReferencePosition.NONE,
            ),
        )
        assertEquals("1 태초에 하나님이 천지를 창조하시니라", result)
        assertFalse(result.contains("창세기"))
    }
}

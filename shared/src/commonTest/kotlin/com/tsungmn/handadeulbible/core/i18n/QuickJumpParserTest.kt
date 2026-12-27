package com.tsungmn.handadeulbible.core.i18n

import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class QuickJumpParserTest {

    private val sampleBooks = listOf(
        BibleBookInfo(1, "OT", 50, "ko", "창세기", "창", "ㅊ"),
        BibleBookInfo(2, "OT", 40, "ko", "출애굽기", "출", "ㅊ"),
        BibleBookInfo(20, "OT", 31, "ko", "잠언", "잠", "ㅈ"),
        BibleBookInfo(1, "OT", 50, "mn", "Эхлэл", "Эх", "Э"),
        BibleBookInfo(2, "OT", 40, "mn", "Гэтлэл", "Гэт", "Г"),
        BibleBookInfo(1, "OT", 50, "en", "Genesis", "Gen", "G"),
        BibleBookInfo(20, "OT", 31, "en", "Proverbs", "Prov", "P"),
        BibleBookInfo(1, "OT", 50, "zh-Hans", "创世记", "创", "C"),
        BibleBookInfo(20, "OT", 31, "zh-Hans", "箴言", "箴", "Z"),
    )

    @Test
    fun parsesKoreanPatterns() {
        val r1 = QuickJumpParser.parse("창 1:1", sampleBooks)
        assertNotNull(r1)
        assertEquals(1, r1.book.bookId)
        assertEquals(1, r1.chapter)
        assertEquals(1, r1.verse)

        val r2 = QuickJumpParser.parse("창세기 1장 2절", sampleBooks)
        assertNotNull(r2)
        assertEquals(1, r2.book.bookId)
        assertEquals(1, r2.chapter)
        assertEquals(2, r2.verse)

        val r3 = QuickJumpParser.parse("출 25", sampleBooks)
        assertNotNull(r3)
        assertEquals(2, r3.book.bookId)
        assertEquals(25, r3.chapter)
        assertNull(r3.verse)
    }

    @Test
    fun parsesMongolianEnglishAndChinesePatterns() {
        val mn = QuickJumpParser.parse("Эхлэл 1:2", sampleBooks)
        assertNotNull(mn)
        assertEquals(1, mn.book.bookId)
        assertEquals(1, mn.chapter)
        assertEquals(2, mn.verse)

        val en = QuickJumpParser.parse("Prov 16:9", sampleBooks)
        assertNotNull(en)
        assertEquals(20, en.book.bookId)
        assertEquals(16, en.chapter)
        assertEquals(9, en.verse)

        val zh = QuickJumpParser.parse("创 1:1", sampleBooks)
        assertNotNull(zh)
        assertEquals(1, zh.book.bookId)
        assertEquals(1, zh.chapter)
        assertEquals(1, zh.verse)
    }

    @Test
    fun rejectsOutOfRangeAndInvalidInputs() {
        assertNull(QuickJumpParser.parse("", sampleBooks))
        assertNull(QuickJumpParser.parse("창 0:1", sampleBooks))
        assertNull(QuickJumpParser.parse("창 99:1", sampleBooks))
        assertNull(QuickJumpParser.parse("창 1:0", sampleBooks))
        assertNull(QuickJumpParser.parse("없는책 1:1", sampleBooks))
    }
}

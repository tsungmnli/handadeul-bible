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

    @Test
    fun matchesKoreanChoseongAndMultiLanguageNames() {
        val books = listOf(
            BibleBookInfo(1, "OT", 50, "ko", "창세기", "창", "ㅊ"),
            BibleBookInfo(21, "OT", 12, "ko", "전도서", "전", "ㅈ"),
            BibleBookInfo(52, "NT", 5, "ko", "데살로니가전서", "살전", "ㄷ"),
            BibleBookInfo(53, "NT", 3, "ko", "데살로니가후서", "살후", "ㄷ"),
            BibleBookInfo(1, "OT", 50, "en", "Genesis", "Gen", "G"),
        )
        assertEquals("ㅊㅅㄱ", KoreanChoseongMatcher.extractChoseong("창세기"))
        assertEquals(listOf(1), books.filter { KoreanChoseongMatcher.matchesBook(it, "ㅊㅅㄱ") }.map { it.bookId })
        assertEquals(listOf(52, 53), books.filter { KoreanChoseongMatcher.matchesBook(it, "ㄷㅅ") }.map { it.bookId })
        assertEquals(listOf(21), books.filter { KoreanChoseongMatcher.matchesBook(it, "ㅈㄷㅅ") }.map { it.bookId })
        assertEquals(listOf(1), books.filter { it.languageCode == "en" && KoreanChoseongMatcher.matchesBook(it, "gen") }.map { it.bookId })
    }

    @Test
    fun parsesAndNormalizesVerseRanges() {
        val r1 = QuickJumpParser.parse("창 1:15-30", sampleBooks)
        assertNotNull(r1)
        assertEquals(15, r1.verse)
        assertEquals(30, r1.verseEnd)

        val r2 = QuickJumpParser.parse("창세기 1장 15절~30절", sampleBooks)
        assertNotNull(r2)
        assertEquals(15, r2.verse)
        assertEquals(30, r2.verseEnd)

        val r3 = QuickJumpParser.parse("Gen 1:15-30", sampleBooks)
        assertNotNull(r3)
        assertEquals(1, r3.book.bookId)
        assertEquals(15, r3.verse)
        assertEquals(30, r3.verseEnd)

        val reversed = QuickJumpParser.parse("창 1:30-15", sampleBooks)
        assertNotNull(reversed)
        assertEquals(15, reversed.verse)
        assertEquals(30, reversed.verseEnd)
    }

    @Test
    fun parsesAndNormalizesCrossChapterRanges() {
        val r1 = QuickJumpParser.parse("창 1:29-2:1", sampleBooks)
        assertNotNull(r1)
        assertEquals(1, r1.chapter)
        assertEquals(29, r1.verse)
        assertEquals(2, r1.chapterEnd)
        assertEquals(1, r1.verseEnd)

        val r2 = QuickJumpParser.parse("창세기 1장 29절~2장 1절", sampleBooks)
        assertNotNull(r2)
        assertEquals(1, r2.chapter)
        assertEquals(29, r2.verse)
        assertEquals(2, r2.chapterEnd)
        assertEquals(1, r2.verseEnd)

        val r3 = QuickJumpParser.parse("Gen 1:29-2:1", sampleBooks)
        assertNotNull(r3)
        assertEquals(1, r3.book.bookId)
        assertEquals(1, r3.chapter)
        assertEquals(29, r3.verse)
        assertEquals(2, r3.chapterEnd)
        assertEquals(1, r3.verseEnd)

        val reversed = QuickJumpParser.parse("창 2:1-1:29", sampleBooks)
        assertNotNull(reversed)
        assertEquals(1, reversed.chapter)
        assertEquals(29, reversed.verse)
        assertEquals(2, reversed.chapterEnd)
        assertEquals(1, reversed.verseEnd)
    }
}

package com.tsungmn.handadeulbible.core.i18n

import androidx.compose.runtime.Immutable
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo

@Immutable
data class QuickJumpResult(
    val book: BibleBookInfo,
    val chapter: Int,
    val verse: Int? = null,
    val verseEnd: Int? = null,
    val chapterEnd: Int? = null,
)

/**
 * N개 언어(한국어 · 몽골어 · 영어 · 중국어 등) 공통 한 줄 성경 퀵점프 파서
 * 지원 예시:
 * - 한국어: "창 1:1", "창 1:15-30", "창 1:29-2:1", "창세기 1장 29절~2장 1절", "잠 16 9", "출 25"
 * - 몽골어: "Эхлэл 1:1", "Эх 1:2", "Гэт 25:10"
 * - 영어: "Gen 1:1", "Gen 1:15-30", "Gen 1:29-2:1", "Genesis 1 2", "Exod 25:10", "Prov 16:9"
 * - 중국어: "创 1:1", "创世记 1:2", "箴 16:9"
 */
object QuickJumpParser {
    private val CROSS_CHAPTER_REGEX = Regex(
        """^\s*([^\d]+?)\s*(\d+)\s*(?:장\s*|[:.]\s*)(\d+)\s*(?:절)?\s*[~-]\s*(\d+)\s*(?:장\s*|[:.]\s*)(\d+)\s*(?:절)?\s*$""",
    )
    private val PASSAGE_REGEX = Regex(
        """^\s*([^\d]+?)\s*(\d+)\s*(?:장|[:.\s]\s*)?\s*(?:(\d+)\s*(?:절)?\s*(?:[~-]\s*(\d+)\s*(?:절)?)?)?\s*$""",
    )

    fun parse(
        rawInput: String,
        books: List<BibleBookInfo>,
    ): QuickJumpResult? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty() || books.isEmpty()) return null

        CROSS_CHAPTER_REGEX.matchEntire(trimmed)?.let { crossMatch ->
            val rawBookQuery = crossMatch.groupValues[1].trim().lowercase()
            val ch1 = crossMatch.groupValues[2].toIntOrNull() ?: return null
            val v1 = crossMatch.groupValues[3].toIntOrNull() ?: return null
            val ch2 = crossMatch.groupValues[4].toIntOrNull() ?: return null
            val v2 = crossMatch.groupValues[5].toIntOrNull() ?: return null
            if (rawBookQuery.isEmpty() || ch1 <= 0 || v1 <= 0 || ch2 <= 0 || v2 <= 0) return null
            val matchedBook = matchBook(rawBookQuery, books) ?: return null
            if (ch1 > matchedBook.chapterCount || ch2 > matchedBook.chapterCount) return null

            val isReversed = ch1 > ch2 || (ch1 == ch2 && v1 > v2)
            val startCh = if (isReversed) ch2 else ch1
            val startV = if (isReversed) v2 else v1
            val endCh = if (isReversed) ch1 else ch2
            val endV = if (isReversed) v1 else v2

            return QuickJumpResult(
                book = matchedBook,
                chapter = startCh,
                verse = startV,
                verseEnd = endV,
                chapterEnd = endCh.takeIf { it != startCh },
            )
        }

        val match = PASSAGE_REGEX.matchEntire(trimmed) ?: return null
        val rawBookQuery = match.groupValues[1].trim().lowercase()
        val chapter = match.groupValues[2].toIntOrNull() ?: return null
        val rawVerseStart = match.groupValues.getOrNull(3)?.takeIf { it.isNotBlank() }?.toIntOrNull()
        val rawVerseEnd = match.groupValues.getOrNull(4)?.takeIf { it.isNotBlank() }?.toIntOrNull()

        if (rawBookQuery.isEmpty() || chapter <= 0) return null

        val matchedBook = matchBook(rawBookQuery, books) ?: return null
        if (chapter > matchedBook.chapterCount) return null
        if (rawVerseStart != null && rawVerseStart <= 0) return null
        if (rawVerseEnd != null && rawVerseEnd <= 0) return null

        val (verseStart, verseEnd) = if (rawVerseStart != null && rawVerseEnd != null) {
            minOf(rawVerseStart, rawVerseEnd) to maxOf(rawVerseStart, rawVerseEnd)
        } else {
            rawVerseStart to null
        }

        return QuickJumpResult(
            book = matchedBook,
            chapter = chapter,
            verse = verseStart,
            verseEnd = verseEnd,
        )
    }

    private fun matchBook(
        queryLower: String,
        books: List<BibleBookInfo>,
    ): BibleBookInfo? {
        // 1. 정확 일치 우선 (약칭 or 전체 이름)
        books.firstOrNull {
            it.shortName.lowercase() == queryLower || it.fullName.lowercase() == queryLower
        }?.let { return it }

        // 2. 접두사 일치 (예: "창세" -> 창세기, "Gene" -> Genesis, "Эхл" -> Эхлэл)
        return books.firstOrNull {
            it.fullName.lowercase().startsWith(queryLower) ||
                it.shortName.lowercase().startsWith(queryLower)
        }
    }
}

/**
 * 한국어 초성 검색 및 다국어 책 이름 매칭 유틸리티
 * 예: "ㅊㅅㄱ" -> 창세기, "ㄷㅅ" -> 데살로니가전서/후서, "ㅈㄷㅅ" -> 전도서, "gen" -> Genesis
 */
object KoreanChoseongMatcher {
    private const val HANGUL_BASE = 0xAC00
    private const val HANGUL_END = 0xD7A3
    private const val JUNG_JONG_COUNT = 21 * 28

    private val CHOSEONG_LIST = charArrayOf(
        'ㄱ', 'ㄲ', 'ㄴ', 'ㄷ', 'ㄸ', 'ㄹ', 'ㅁ', 'ㅂ', 'ㅃ', 'ㅅ',
        'ㅆ', 'ㅇ', 'ㅈ', 'ㅉ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ',
    )

    private val CHOSEONG_SET = CHOSEONG_LIST.toSet()

    fun extractChoseong(text: String): String = buildString(text.length) {
        for (ch in text) {
            val code = ch.code
            if (code in HANGUL_BASE..HANGUL_END) {
                val index = (code - HANGUL_BASE) / JUNG_JONG_COUNT
                append(CHOSEONG_LIST[index])
            } else if (ch in CHOSEONG_SET) {
                append(ch)
            }
        }
    }

    fun isChoseongOnly(query: String): Boolean {
        val trimmed = query.trim()
        return trimmed.isNotEmpty() && trimmed.all { it in CHOSEONG_SET }
    }

    fun matchesBook(book: BibleBookInfo, rawQuery: String): Boolean {
        val query = rawQuery.trim()
        if (query.isEmpty()) return true
        val lower = query.lowercase()

        if (isChoseongOnly(query)) {
            return extractChoseong(book.fullName).startsWith(query) ||
                extractChoseong(book.shortName).startsWith(query)
        }
        return book.fullName.lowercase().contains(lower) ||
            book.shortName.lowercase().contains(lower)
    }
}

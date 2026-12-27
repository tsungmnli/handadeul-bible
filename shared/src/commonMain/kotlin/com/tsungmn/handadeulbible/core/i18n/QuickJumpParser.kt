package com.tsungmn.handadeulbible.core.i18n

import androidx.compose.runtime.Immutable
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo

@Immutable
data class QuickJumpResult(
    val book: BibleBookInfo,
    val chapter: Int,
    val verse: Int? = null,
)

/**
 * N개 언어(한국어 · 몽골어 · 영어 · 중국어 등) 공통 한 줄 성경 퀵점프 파서
 * 지원 예시:
 * - 한국어: "창 1:1", "창세기 1장 2절", "창1:1", "잠 16 9", "출 25"
 * - 몽골어: "Эхлэл 1:1", "Эх 1:2", "Гэт 25:10"
 * - 영어: "Gen 1:1", "Genesis 1 2", "Exod 25:10", "Prov 16:9"
 * - 중국어: "创 1:1", "创世记 1:2", "箴 16:9"
 */
object QuickJumpParser {
    private val PASSAGE_REGEX = Regex(
        """^\s*([^\d]+?)\s*(\d+)\s*(?:장|[:.\s]\s*)?\s*(\d+)?\s*(?:절)?\s*$""",
    )

    fun parse(
        rawInput: String,
        books: List<BibleBookInfo>,
    ): QuickJumpResult? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty() || books.isEmpty()) return null

        val match = PASSAGE_REGEX.matchEntire(trimmed) ?: return null
        val rawBookQuery = match.groupValues[1].trim().lowercase()
        val chapter = match.groupValues[2].toIntOrNull() ?: return null
        val verse = match.groupValues.getOrNull(3)?.takeIf { it.isNotBlank() }?.toIntOrNull()

        if (rawBookQuery.isEmpty() || chapter <= 0) return null

        val matchedBook = matchBook(rawBookQuery, books) ?: return null
        if (chapter > matchedBook.chapterCount) return null
        if (verse != null && verse <= 0) return null

        return QuickJumpResult(
            book = matchedBook,
            chapter = chapter,
            verse = verse,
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

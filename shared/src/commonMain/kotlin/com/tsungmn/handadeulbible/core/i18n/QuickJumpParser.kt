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

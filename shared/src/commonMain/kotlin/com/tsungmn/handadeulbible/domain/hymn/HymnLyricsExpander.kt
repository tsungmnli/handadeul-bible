package com.tsungmn.handadeulbible.domain.hymn

import androidx.compose.runtime.Immutable

enum class HymnLyricsSectionKind {
    VERSE,
    REFRAIN,
}

@Immutable
data class HymnLyricsSection(
    val kind: HymnLyricsSectionKind,
    val label: String,
    val body: String,
)

/**
 * 찬송가 가사를 실제 예배 부르는 순서대로 선형 전개합니다.
 * - 후렴 있음/없음 × 아멘 있음/없음 4가지 조합 모두 자동 처리
 * - 마지막에 아멘이 있으면 별도 카드 없이 마지막 절 또는 마지막 후렴 안에 "\n아멘" 한 줄로 포함
 */
object HymnLyricsExpander {
    private val VERSE_PREFIX_REGEX = Regex("""^(\d+)\s*[.)]\s*""")
    private val REFRAIN_PREFIX_REGEX = Regex("""^(\[?후렴\]?|Refrain)\s*[:.]?\s*""", RegexOption.IGNORE_CASE)
    private val STANDALONE_AMEN_REGEX = Regex("""^(아멘|amen)\.?$""", RegexOption.IGNORE_CASE)
    private val TRAILING_AMEN_REGEX = Regex("""[\s\n]+(아멘|amen)\.?$""", RegexOption.IGNORE_CASE)

    fun expandLinear(rawLyrics: String): List<HymnLyricsSection> {
        val rawBlocks = rawLyrics
            .replace("\r\n", "\n")
            .split(Regex("""\n\s*\n"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (rawBlocks.isEmpty()) return emptyList()

        var hasAmen = false
        var refrainBody: String? = null
        val verseBlocks = mutableListOf<String>()

        rawBlocks.forEach { block ->
            when {
                STANDALONE_AMEN_REGEX.matches(block) -> {
                    hasAmen = true
                }
                REFRAIN_PREFIX_REGEX.containsMatchIn(block) -> {
                    val cleaned = block.replaceFirst(REFRAIN_PREFIX_REGEX, "").trim()
                    if (TRAILING_AMEN_REGEX.containsMatchIn(cleaned)) {
                        hasAmen = true
                        refrainBody = cleaned.replace(TRAILING_AMEN_REGEX, "").trim()
                    } else {
                        refrainBody = cleaned
                    }
                }
                else -> {
                    if (TRAILING_AMEN_REGEX.containsMatchIn(block)) {
                        hasAmen = true
                        verseBlocks.add(block.replace(TRAILING_AMEN_REGEX, "").trim())
                    } else {
                        verseBlocks.add(block)
                    }
                }
            }
        }

        val result = mutableListOf<HymnLyricsSection>()
        val multiVerse = verseBlocks.size > 1
        verseBlocks.forEachIndexed { idx, block ->
            val match = VERSE_PREFIX_REGEX.find(block)
            val label = when {
                match != null -> "${match.groupValues[1]}절"
                multiVerse -> "${idx + 1}절"
                else -> ""
            }
            val cleanBody = if (match != null) block.removeRange(match.range).trim() else block
            if (cleanBody.isNotEmpty()) {
                result.add(
                    HymnLyricsSection(
                        kind = HymnLyricsSectionKind.VERSE,
                        label = label,
                        body = cleanBody,
                    ),
                )
                if (!refrainBody.isNullOrBlank()) {
                    result.add(
                        HymnLyricsSection(
                            kind = HymnLyricsSectionKind.REFRAIN,
                            label = "후렴",
                            body = refrainBody,
                        ),
                    )
                }
            }
        }

        // 마지막에 아멘이 있으면 별도 블록 대신 마지막 절/후렴 카드 안에 "\n아멘" 한 줄로 포함
        if (hasAmen && result.isNotEmpty()) {
            val last = result.last()
            result[result.lastIndex] = last.copy(body = "${last.body}\n아멘")
        }
        return result
    }

    /**
     * 가사 미리보기 카드용 순수 텍스트 줄 추출 ("1.", "후렴." 같은 접두어 제거)
     */
    fun extractPreviewLines(rawLyrics: String, maxLines: Int = 4): List<String> {
        val sections = expandLinear(rawLyrics)
        val lines = mutableListOf<String>()
        sections.forEach { section ->
            section.body.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !STANDALONE_AMEN_REGEX.matches(it) }
                .forEach { lines.add(it) }
        }
        return if (lines.isEmpty()) {
            rawLyrics.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(maxLines)
        } else {
            lines.take(maxLines)
        }
    }

    fun formatLinearPlainText(rawLyrics: String): String =
        expandLinear(rawLyrics).joinToString("\n\n") { section ->
            when (section.kind) {
                HymnLyricsSectionKind.VERSE ->
                    if (section.label.isNotEmpty()) "${section.label}\n${section.body}" else section.body
                HymnLyricsSectionKind.REFRAIN -> "[후렴]\n${section.body}"
            }
        }
}

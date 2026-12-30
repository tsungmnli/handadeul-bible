package com.tsungmn.handadeulbible.domain.sermon

import androidx.compose.runtime.Immutable
import com.tsungmn.handadeulbible.domain.model.formatDurationMs

@Immutable
data class LiveTranscriptParagraph(
    val id: String,
    val offsetMs: Long,
    val text: String,
    val lastUpdatedOffsetMs: Long = offsetMs,
)

@Immutable
data class ParsedTranscriptParagraph(
    val index: Int,
    val offsetMs: Long?,
    val timestampLabel: String?,
    val text: String,
)

/**
 * 실시간 STT 어절 스트리밍 병합 및 문단별 타임스탬프 그룹핑 유틸리티.
 * - 중복 버스트 방지
 * - 일시정지/긴 침묵(4.5초 이상)/30초 경과/220자 초과 시 자동 문단 분리
 */
object LiveTranscriptAggregator {
    const val MAX_PARAGRAPH_DURATION_MS = 30_000L
    const val PARAGRAPH_PAUSE_GAP_MS = 4_500L
    const val MIN_CHARS_FOR_TIME_BREAK = 60
    const val MAX_PARAGRAPH_CHARS = 220
    const val DUPLICATE_WINDOW_MS = 2_500L

    fun mergePartialSegments(stable: String, unstable: String): String {
        val s = stable.trim()
        val u = unstable.trim()
        return when {
            s.isEmpty() -> u
            u.isEmpty() -> s
            s == u -> s
            s.endsWith(u) -> s
            u.startsWith(s) -> u
            else -> "$s $u"
        }
    }

    fun shouldStartNewParagraph(
        paragraphs: List<LiveTranscriptParagraph>,
        offsetMs: Long,
        forceNewParagraph: Boolean = false,
        nextPhraseLength: Int = 0,
    ): Boolean {
        if (paragraphs.isEmpty() || forceNewParagraph) return true
        val last = paragraphs.last()
        val safeOffset = offsetMs.coerceAtLeast(last.lastUpdatedOffsetMs)
        val pauseGap = safeOffset - last.lastUpdatedOffsetMs
        val duration = safeOffset - last.offsetMs
        val projectedLen = if (nextPhraseLength > 0) last.text.length + 1 + nextPhraseLength else last.text.length
        return pauseGap >= PARAGRAPH_PAUSE_GAP_MS ||
            (duration >= MAX_PARAGRAPH_DURATION_MS && last.text.length >= MIN_CHARS_FOR_TIME_BREAK) ||
            projectedLen > MAX_PARAGRAPH_CHARS
    }

    fun appendPhrase(
        paragraphs: List<LiveTranscriptParagraph>,
        phrase: String,
        offsetMs: Long,
        forceNewParagraph: Boolean = false,
        nextId: () -> String,
    ): List<LiveTranscriptParagraph> {
        val clean = phrase.trim()
        if (clean.isEmpty()) return paragraphs
        val safeOffset = offsetMs.coerceAtLeast(0L)

        if (!forceNewParagraph && paragraphs.isNotEmpty()) {
            val last = paragraphs.last()
            val gap = safeOffset - last.lastUpdatedOffsetMs
            if (gap in 0L..DUPLICATE_WINDOW_MS &&
                (last.text == clean || last.text.endsWith(" $clean"))
            ) {
                return paragraphs
            }
        }

        if (shouldStartNewParagraph(paragraphs, safeOffset, forceNewParagraph, clean.length)) {
            return paragraphs + LiveTranscriptParagraph(
                id = nextId(),
                offsetMs = safeOffset,
                text = clean,
                lastUpdatedOffsetMs = safeOffset,
            )
        }

        val last = paragraphs.last()
        val updatedLast = last.copy(
            text = "${last.text} $clean",
            lastUpdatedOffsetMs = maxOf(last.lastUpdatedOffsetMs, safeOffset),
        )
        return paragraphs.dropLast(1) + updatedLast
    }

    fun formatTimestampedTranscript(
        paragraphs: List<LiveTranscriptParagraph>,
        trailingPartial: String = "",
        trailingOffsetMs: Long = 0L,
    ): String {
        var seq = 0
        val merged = if (trailingPartial.isNotBlank()) {
            appendPhrase(
                paragraphs = paragraphs,
                phrase = trailingPartial,
                offsetMs = trailingOffsetMs,
                nextId = { "tail_${++seq}" },
            )
        } else {
            paragraphs
        }
        return merged.joinToString("\n\n") { p ->
            "[${formatDurationMs(p.offsetMs)}]\n${p.text}"
        }
    }

    private val STANDALONE_TIMESTAMP_REGEX = Regex("""^\s*\[(\d{1,2}):(\d{2})(?::(\d{2}))?\]\s*$""")
    private val INLINE_TIMESTAMP_REGEX = Regex("""^\s*\[(\d{1,2}):(\d{2})(?::(\d{2}))?\]\s+(.+)$""")

    fun parseTimestampedTranscript(raw: String): List<ParsedTranscriptParagraph> {
        if (raw.isBlank()) return emptyList()
        val results = mutableListOf<ParsedTranscriptParagraph>()
        val textBuffer = mutableListOf<String>()
        var pendingOffsetMs: Long? = null
        var pendingLabel: String? = null

        fun flush() {
            val body = textBuffer.joinToString("\n").trim()
            if (body.isNotEmpty()) {
                results.add(
                    ParsedTranscriptParagraph(
                        index = results.size,
                        offsetMs = pendingOffsetMs,
                        timestampLabel = pendingLabel,
                        text = body,
                    ),
                )
            }
            textBuffer.clear()
            pendingOffsetMs = null
            pendingLabel = null
        }

        raw.lines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) {
                flush()
                return@forEach
            }
            val standaloneMatch = STANDALONE_TIMESTAMP_REGEX.matchEntire(trimmed)
            if (standaloneMatch != null) {
                flush()
                val parsed = parseTimestampMatch(standaloneMatch)
                pendingOffsetMs = parsed.first
                pendingLabel = parsed.second
                return@forEach
            }
            val inlineMatch = INLINE_TIMESTAMP_REGEX.matchEntire(trimmed)
            if (inlineMatch != null) {
                flush()
                val parsed = parseTimestampMatch(inlineMatch)
                pendingOffsetMs = parsed.first
                pendingLabel = parsed.second
                textBuffer.add(inlineMatch.groupValues[4].trim())
                return@forEach
            }
            textBuffer.add(trimmed)
        }
        flush()
        return results
    }

    private fun parseTimestampMatch(match: MatchResult): Pair<Long, String> {
        val g1 = match.groupValues[1].toLongOrNull() ?: 0L
        val g2 = match.groupValues[2].toLongOrNull() ?: 0L
        val g3 = match.groupValues[3].takeIf { it.isNotEmpty() }?.toLongOrNull()
        val offsetMs = if (g3 != null) {
            (g1 * 3600L + g2 * 60L + g3) * 1_000L
        } else {
            (g1 * 60L + g2) * 1_000L
        }
        return offsetMs to formatDurationMs(offsetMs)
    }
}

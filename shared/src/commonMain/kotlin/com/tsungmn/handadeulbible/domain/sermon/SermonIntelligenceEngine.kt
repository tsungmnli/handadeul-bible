package com.tsungmn.handadeulbible.domain.sermon

import androidx.compose.runtime.Immutable
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.SermonPassageRef
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Immutable
@Serializable
data class TranslatedSermonSummary(
    val languageCode: String,
    val oneLineSummary: String,
    val keyPoints: List<String> = emptyList(),
    val localizedPassages: List<String> = emptyList(),
    val glossaryPairs: List<String> = emptyList(),
    val isManualEdited: Boolean = false,
)

@Immutable
@Serializable
data class SermonAiSummary(
    val version: Int = 1,
    val sourceLanguageCode: String = "ko",
    val oneLineSummary: String = "",
    val keyPoints: List<String> = emptyList(),
    val keywords: List<String> = emptyList(),
    val suggestedApplication: String? = null,
    val translations: Map<String, TranslatedSermonSummary> = emptyMap(),
)

@Immutable
data class SuggestedSermonPassage(
    val bookId: Int,
    val bookName: String,
    val chapterStart: Int,
    val verseStart: Int?,
    val chapterEnd: Int? = null,
    val verseEnd: Int? = null,
    val displayLabel: String,
)

object SermonAiSummaryCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(summary: SermonAiSummary): String = json.encodeToString(summary)

    fun decode(rawJson: String?): SermonAiSummary? {
        val trimmed = rawJson?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return runCatching { json.decodeFromString<SermonAiSummary>(trimmed) }.getOrNull()
    }
}

/**
 * ₩0 온디바이스 설교 본문 자동 추출 · 추출 요약 · 다국어 초안 엔진
 * - 외부 유료 API 없이 기기 내부에서 즉시 동작
 * - 사용자가 직접 수정한 요약/번역(`isManualEdited = true`)을 항상 최우선으로 보존
 */
object SermonIntelligenceEngine {

    private val KOREAN_SPOKEN_RANGE_REGEX = Regex(
        """([가-힣]{1,8})\s*(\d+)\s*(?:장|편)\s*(\d+)\s*절\s*(?:에서|부터|[~-])\s*(?:(\d+)\s*(?:장|편)\s*)?(\d+)\s*절""",
    )
    private val KOREAN_SPOKEN_SINGLE_REGEX = Regex(
        """([가-힣]{1,8})\s*(\d+)\s*(?:장|편)(?:\s*(\d+)\s*절)?""",
    )
    private val NUMERIC_CROSS_CHAPTER_REGEX = Regex(
        """([A-Za-zА-Яа-яӨөҮүЁё가-힣\u4e00-\u9fff\u3040-\u30ff]{1,16})\s*(\d+)\s*[:.]\s*(\d+)\s*[~-]\s*(\d+)\s*[:.]\s*(\d+)""",
    )
    private val NUMERIC_SAME_CHAPTER_REGEX = Regex(
        """([A-Za-zА-Яа-яӨөҮүЁё가-힣\u4e00-\u9fff\u3040-\u30ff]{1,16})\s*(\d+)\s*[:.]\s*(\d+)(?:\s*[~-]\s*(\d+))?""",
    )

    private val STOPWORDS = setOf(
        "그리고", "그러나", "그래서", "하지만", "또한", "우리", "오늘", "지금", "함께", "정말", "아주",
        "있는", "없는", "하는", "되는", "위해", "대한", "통해", "에서", "으로", "입니다", "합니다",
        "있습니다", "됩니다", "합니다", "것입니다", "바랍니다", "아멘",
        "the", "and", "for", "that", "this", "with", "are", "was", "from", "have", "your", "our", "will",
    )

    private val CUE_TERMS = setOf(
        "핵심", "중요", "적용", "결론", "기억", "기도", "은혜", "믿음", "말씀", "사랑",
        "순종", "감사", "소망", "평안", "구원", "회개", "성령", "예배", "하나님", "주님",
        "therefore", "remember", "grace", "faith", "pray", "love", "obey", "hope", "peace",
    )

    private val APPLICATION_CUES = listOf("적용", "실천", "이번 주", "기도합시다", "살아가", "therefore", "let us", "pray")
    private val TIMESTAMP_LINE_REGEX = Regex("""^\s*\[?\d{1,2}:\d{2}(?::\d{2})?\]?\s*$""")
    private val TIMESTAMP_PREFIX_REGEX = Regex("""^\s*\[\d{1,2}:\d{2}(?::\d{2})?\]\s*""")

    // 오프라인 ₩0 신학·설교 핵심 용어 다국어 용어집
    private val GLOSSARY: Map<String, Map<String, String>> = mapOf(
        "en" to mapOf(
            "하나님" to "God", "예수님" to "Jesus", "주님" to "the Lord", "성령" to "Holy Spirit",
            "은혜" to "grace", "믿음" to "faith", "소망" to "hope", "사랑" to "love",
            "평안" to "peace", "감사" to "gratitude", "기도" to "prayer", "말씀" to "the Word",
            "순종" to "obedience", "구원" to "salvation", "회개" to "repentance", "예배" to "worship",
            "교회" to "church", "창조" to "creation", "빛" to "light", "생명" to "life",
            "적용" to "application", "핵심" to "key point", "오늘" to "today", "우리" to "we",
        ),
        "ja" to mapOf(
            "하나님" to "神", "예수님" to "イエス様", "주님" to "主", "성령" to "聖霊",
            "은혜" to "恵み", "믿음" to "信仰", "소망" to "希望", "사랑" to "愛",
            "평안" to "平安", "감사" to "感謝", "기도" to "祈り", "말씀" to "み言葉",
            "순종" to "従順", "구원" to "救い", "회개" to "悔い改め", "예배" to "礼拝",
            "교회" to "教会", "창조" to "創造", "빛" to "光", "생명" to "命",
            "적용" to "適用", "핵심" to "要点", "오늘" to "今日", "우리" to "私たち",
        ),
        "zh-Hant" to mapOf(
            "하나님" to "神", "예수님" to "耶穌", "주님" to "主", "성령" to "聖靈",
            "은혜" to "恩典", "믿음" to "信心", "소망" to "盼望", "사랑" to "愛",
            "평안" to "平安", "감사" to "感恩", "기도" to "禱告", "말씀" to "話語",
            "순종" to "順服", "구원" to "救恩", "회개" to "悔改", "예배" to "敬拜",
            "교회" to "教會", "창조" to "創造", "빛" to "光", "생명" to "生命",
            "적용" to "應用", "핵심" to "重點", "오늘" to "今天", "우리" to "我們",
        ),
        "zh-Hans" to mapOf(
            "하나님" to "神", "예수님" to "耶稣", "주님" to "主", "성령" to "圣灵",
            "은혜" to "恩典", "믿음" to "信心", "소망" to "盼望", "사랑" to "爱",
            "평안" to "平安", "감사" to "感恩", "기도" to "祷告", "말씀" to "话语",
            "순종" to "顺服", "구원" to "救恩", "회개" to "悔改", "예배" to "敬拜",
            "교회" to "教会", "창조" to "创造", "빛" to "光", "생명" to "生命",
            "적용" to "应用", "핵심" to "重点", "오늘" to "今天", "우리" to "我们",
        ),
        "mn" to mapOf(
            "하나님" to "Бурхан", "예수님" to "Есүс", "주님" to "Эзэн", "성령" to "Ариун Сүнс",
            "은혜" to "нигүүлсэл", "믿음" to "итгэл", "소망" to "найдвар", "사랑" to "хайр",
            "평안" to "амар тайван", "감사" to "талархал", "기도" to "залбирал", "말씀" to "Үг",
            "순종" to "дуулгавартай байдал", "구원" to "аврал", "회개" to "гэмшил", "예배" to "мөргөл",
            "교회" to "чуулган", "창조" to "бүтээл", "빛" to "гэрэл", "생명" to "амь",
            "적용" to "хэрэгжүүлэлт", "핵심" to "гол санаа", "오늘" to "өнөөдөр", "우리" to "бид",
        ),
    )

    fun extractSuggestedPassages(
        transcript: String,
        books: List<BibleBookInfo>,
    ): List<SuggestedSermonPassage> {
        val cleanedTranscript = stripTimestampMarkers(transcript)
        if (cleanedTranscript.isBlank() || books.isEmpty()) return emptyList()
        val found = LinkedHashMap<String, SuggestedSermonPassage>()

        fun addIfValid(
            bookQuery: String,
            ch1: Int,
            v1: Int?,
            ch2: Int? = ch1,
            v2: Int? = v1,
        ) {
            val book = findBestBook(bookQuery, books) ?: return
            val endChRaw = ch2 ?: ch1
            if (ch1 !in 1..book.chapterCount || endChRaw !in 1..book.chapterCount) return
            if (v1 != null && v1 <= 0) return
            if (v2 != null && v2 <= 0) return

            val reversed = ch1 > endChRaw || (ch1 == endChRaw && v1 != null && v2 != null && v1 > v2)
            val startCh = if (reversed) endChRaw else ch1
            val endCh = if (reversed) ch1 else endChRaw
            val startV = if (reversed) v2 else v1
            val endV = if (reversed) v1 else v2
            val storedEndCh = endCh.takeIf { it != startCh }

            val key = "${book.bookId}:$startCh:${startV ?: 0}:${storedEndCh ?: startCh}:${endV ?: 0}"
            if (key in found) return

            val label = formatPassageLabel(book.fullName, startCh, startV, storedEndCh, endV)
            found[key] = SuggestedSermonPassage(
                bookId = book.bookId,
                bookName = book.fullName,
                chapterStart = startCh,
                verseStart = startV,
                chapterEnd = storedEndCh,
                verseEnd = endV,
                displayLabel = label,
            )
        }

        // 1. 장을 넘는 숫자 범위 (예: 창 1:29~2:1, Genesis 1:29-2:1)
        NUMERIC_CROSS_CHAPTER_REGEX.findAll(cleanedTranscript).forEach { m ->
            val q = m.groupValues[1]
            val c1 = m.groupValues[2].toIntOrNull() ?: return@forEach
            val v1 = m.groupValues[3].toIntOrNull() ?: return@forEach
            val c2 = m.groupValues[4].toIntOrNull() ?: return@forEach
            val v2 = m.groupValues[5].toIntOrNull() ?: return@forEach
            addIfValid(q, c1, v1, c2, v2)
        }

        // 2. 한국어 구어체 범위 (예: 창세기 1장 1절에서 5절, 창세기 1장 29절부터 2장 1절)
        KOREAN_SPOKEN_RANGE_REGEX.findAll(cleanedTranscript).forEach { m ->
            val q = m.groupValues[1]
            val c1 = m.groupValues[2].toIntOrNull() ?: return@forEach
            val v1 = m.groupValues[3].toIntOrNull() ?: return@forEach
            val c2 = m.groupValues[4].takeIf { it.isNotBlank() }?.toIntOrNull() ?: c1
            val v2 = m.groupValues[5].toIntOrNull() ?: return@forEach
            addIfValid(q, c1, v1, c2, v2)
        }

        // 3. 동일 장 숫자 표기 (예: 창 1:1-5, Genesis 1:1-5, 創世記 1:1, Эхлэл 1:1)
        NUMERIC_SAME_CHAPTER_REGEX.findAll(cleanedTranscript).forEach { m ->
            val q = m.groupValues[1]
            val c1 = m.groupValues[2].toIntOrNull() ?: return@forEach
            val v1 = m.groupValues[3].toIntOrNull() ?: return@forEach
            val v2 = m.groupValues[4].takeIf { it.isNotBlank() }?.toIntOrNull() ?: v1
            val keyAlreadyCovered = found.values.any {
                it.bookId == findBestBook(q, books)?.bookId &&
                    it.chapterStart == c1 &&
                    it.chapterEnd != null &&
                    it.verseStart == v1
            }
            if (!keyAlreadyCovered) {
                addIfValid(q, c1, v1, c1, v2)
            }
        }

        // 4. 한국어 구어체 단일 장/절 (예: 시편 23편 1절, 요한복음 3장 16절)
        KOREAN_SPOKEN_SINGLE_REGEX.findAll(cleanedTranscript).forEach { m ->
            val q = m.groupValues[1]
            val c1 = m.groupValues[2].toIntOrNull() ?: return@forEach
            val v1 = m.groupValues[3].takeIf { it.isNotBlank() }?.toIntOrNull()
            val book = findBestBook(q, books) ?: return@forEach
            val coveredByRange = found.values.any {
                it.bookId == book.bookId &&
                    it.chapterStart == c1 &&
                    ((v1 == null && it.verseStart != null) ||
                        (v1 != null && it.verseStart == v1 && (it.verseEnd != v1 || it.chapterEnd != null)))
            }
            if (!coveredByRange) {
                addIfValid(q, c1, v1, c1, v1)
            }
        }

        return found.values.toList()
    }

    fun generateSummary(
        transcript: String,
        title: String,
        timestampNotes: List<String> = emptyList(),
        sourceLanguageCode: String = "ko",
        existingTranslations: Map<String, TranslatedSermonSummary> = emptyMap(),
    ): SermonAiSummary {
        val sentences = splitSentences(transcript)
        if (sentences.isEmpty()) {
            return SermonAiSummary(
                sourceLanguageCode = sourceLanguageCode,
                oneLineSummary = title.trim().ifEmpty { "전사 원문을 입력하면 핵심 요약을 만들어 드려요." },
                keyPoints = timestampNotes.map { it.trim() }.filter { it.isNotEmpty() }.take(4),
                keywords = emptyList(),
                translations = existingTranslations,
            )
        }

        val tokenFreq = mutableMapOf<String, Int>()
        sentences.forEach { sentence ->
            tokenize(sentence).forEach { token ->
                tokenFreq[token] = (tokenFreq[token] ?: 0) + 1
            }
        }
        val tsKeywords = timestampNotes.flatMap { tokenize(it) }.toSet()

        val ranked = sentences.mapIndexed { idx, sentence ->
            val tokens = tokenize(sentence)
            val tfScore = tokens.sumOf { tokenFreq[it] ?: 0 }.toDouble() / tokens.size.coerceAtLeast(1)
            val cueBoost = tokens.count { it in CUE_TERMS } * 1.6
            val tsBoost = tokens.count { it in tsKeywords } * 2.0
            val positionBoost = when {
                idx == 0 -> 1.0
                idx == sentences.lastIndex -> 0.8
                else -> 0.0
            }
            val lengthPenalty = if (sentence.length < 10) -2.0 else 0.0
            IndexedSentence(idx, sentence, tfScore + cueBoost + tsBoost + positionBoost + lengthPenalty)
        }

        val topSentences = ranked
            .sortedByDescending { it.score }
            .take(4)
            .sortedBy { it.index }
            .map { it.text }

        val oneLine = topSentences.firstOrNull()
            ?: sentences.first()

        val keywords = tokenFreq.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenByDescending { it.key in CUE_TERMS })
            .take(6)
            .map { it.key }

        val suggestedApp = sentences.firstOrNull { sentence ->
            val lower = sentence.lowercase()
            APPLICATION_CUES.any { lower.contains(it) }
        }

        val preservedManual = existingTranslations.filterValues { it.isManualEdited }

        return SermonAiSummary(
            version = 1,
            sourceLanguageCode = sourceLanguageCode,
            oneLineSummary = oneLine,
            keyPoints = topSentences,
            keywords = keywords,
            suggestedApplication = suggestedApp,
            translations = preservedManual,
        )
    }

    fun buildTranslationDraft(
        summary: SermonAiSummary,
        targetLanguageCode: String,
        passages: List<SermonPassageRef>,
        targetBooks: List<BibleBookInfo>,
    ): TranslatedSermonSummary {
        val localizedPassages = passages.map { p ->
            val bookName = targetBooks.firstOrNull { it.bookId == p.bookId }?.fullName ?: "Bible"
            formatPassageLabel(bookName, p.chapter, p.verseStart, p.chapterEnd, p.verseEnd, targetLanguageCode)
        }.distinct()

        if (targetLanguageCode == summary.sourceLanguageCode) {
            return TranslatedSermonSummary(
                languageCode = targetLanguageCode,
                oneLineSummary = summary.oneLineSummary,
                keyPoints = summary.keyPoints,
                localizedPassages = localizedPassages,
                isManualEdited = false,
            )
        }

        val glossary = GLOSSARY[targetLanguageCode].orEmpty()
        val sourceCorpus = buildString {
            appendLine(summary.oneLineSummary)
            summary.keyPoints.forEach { appendLine(it) }
            summary.keywords.forEach { appendLine(it) }
        }
        val glossaryPairs = extractGlossaryPairs(sourceCorpus, glossary)

        // 어설픈 반한글/반영문 단어 치환 대신 정확한 현지 본문 표기와 신학 어휘 대역쌍을 제공
        return TranslatedSermonSummary(
            languageCode = targetLanguageCode,
            oneLineSummary = "",
            keyPoints = emptyList(),
            localizedPassages = localizedPassages,
            glossaryPairs = glossaryPairs,
            isManualEdited = false,
        )
    }

    private fun extractGlossaryPairs(text: String, glossary: Map<String, String>): List<String> {
        if (text.isBlank() || glossary.isEmpty()) return emptyList()
        return glossary.entries
            .filter { (src, _) -> src != "오늘" && src != "우리" && text.contains(src) }
            .distinctBy { it.key }
            .take(8)
            .map { (src, dst) -> "$src → $dst" }
    }

    private fun formatPassageLabel(
        bookName: String,
        chapter: Int,
        verseStart: Int?,
        chapterEnd: Int?,
        verseEnd: Int?,
        languageCode: String = "ko",
    ): String {
        val endCh = chapterEnd?.takeIf { it != chapter }
        return when {
            endCh != null && verseStart != null && verseEnd != null ->
                "$bookName $chapter:$verseStart~$endCh:$verseEnd"
            endCh != null ->
                if (languageCode == "ko") "$bookName ${chapter}~${endCh}장" else "$bookName $chapter~$endCh"
            verseStart == null ->
                if (languageCode == "ko") "$bookName ${chapter}장" else "$bookName $chapter"
            verseEnd == null || verseEnd == verseStart ->
                "$bookName $chapter:$verseStart"
            else ->
                "$bookName $chapter:$verseStart~$verseEnd"
        }
    }

    private fun findBestBook(query: String, books: List<BibleBookInfo>): BibleBookInfo? {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return null
        return books.firstOrNull {
            it.fullName.lowercase() == q || it.shortName.lowercase() == q
        } ?: books.firstOrNull {
            q.length >= 2 && (it.fullName.lowercase().startsWith(q) || it.shortName.lowercase() == q)
        }
    }

    private fun stripTimestampMarkers(text: String): String = text
        .lines()
        .filterNot { TIMESTAMP_LINE_REGEX.matches(it) }
        .map { it.replace(TIMESTAMP_PREFIX_REGEX, "").trim() }
        .filter { it.isNotEmpty() }
        .joinToString("\n")

    private fun splitSentences(text: String): List<String> {
        val cleaned = stripTimestampMarkers(text)
        val raw = cleaned
            .split(Regex("""[\n\r]+|(?<=[.!?。！？])\s*"""))
            .map { it.trim() }
            .filter { it.length >= 4 }
        // 실시간 STT처럼 문장부호가 없는 긴 원문은 어절 기준으로 자연스럽게 분할
        return raw.flatMap { chunk ->
            if (chunk.length <= 120) {
                listOf(chunk)
            } else {
                val words = chunk.split(Regex("""\s+""")).filter { it.isNotBlank() }
                val clauses = mutableListOf<String>()
                var current = StringBuilder()
                for (w in words) {
                    if (current.isNotEmpty() && current.length + w.length + 1 > 65) {
                        clauses.add(current.toString())
                        current = StringBuilder()
                    }
                    if (current.isNotEmpty()) current.append(' ')
                    current.append(w)
                }
                if (current.isNotEmpty()) clauses.add(current.toString())
                clauses
            }
        }
    }

    private fun tokenize(sentence: String): List<String> = sentence
        .lowercase()
        .split(Regex("""[^\p{L}\p{N}]+"""))
        .map { it.trim() }
        .filter { it.length >= 2 && it !in STOPWORDS }

    private data class IndexedSentence(
        val index: Int,
        val text: String,
        val score: Double,
    )
}

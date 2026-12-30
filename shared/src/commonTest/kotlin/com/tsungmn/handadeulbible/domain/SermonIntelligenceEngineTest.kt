package com.tsungmn.handadeulbible.domain

import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.SermonPassageRef
import com.tsungmn.handadeulbible.domain.sermon.SermonAiSummaryCodec
import com.tsungmn.handadeulbible.domain.sermon.SermonIntelligenceEngine
import com.tsungmn.handadeulbible.domain.sermon.TranslatedSermonSummary
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SermonIntelligenceEngineTest {

    private val sampleBooks = listOf(
        BibleBookInfo(1, "OT", 50, "ko", "창세기", "창", "ㅊ"),
        BibleBookInfo(1, "OT", 50, "en", "Genesis", "Gen", "G"),
        BibleBookInfo(1, "OT", 50, "ja", "創世記", "創", "さ"),
        BibleBookInfo(1, "OT", 50, "zh-Hant", "創世記", "創", "C"),
        BibleBookInfo(1, "OT", 50, "mn", "Эхлэл", "Эх", "Э"),
        BibleBookInfo(19, "OT", 150, "ko", "시편", "시", "ㅅ"),
        BibleBookInfo(43, "NT", 21, "ko", "요한복음", "요", "ㅇ"),
    )

    @Test
    fun extractsSpokenAndMultilingualBiblePassages() {
        val transcript = """
            오늘 설교 본문은 창세기 1장 1절에서 5절입니다.
            또 시편 23편 1절과 창 1:29~2:1, Genesis 1:1-5, 創世記 1:1, Эхлэл 1:1 말씀을 함께 봅니다.
            핵심 말씀은 요한복음 3장 16절입니다.
        """.trimIndent()

        val found = SermonIntelligenceEngine.extractSuggestedPassages(transcript, sampleBooks)
        assertTrue(found.any { it.bookId == 1 && it.chapterStart == 1 && it.verseStart == 1 && it.verseEnd == 5 })
        assertTrue(found.any { it.bookId == 1 && it.chapterStart == 1 && it.chapterEnd == 2 && it.verseStart == 29 && it.verseEnd == 1 })
        assertTrue(found.any { it.bookId == 19 && it.chapterStart == 23 && it.verseStart == 1 })
        assertTrue(found.any { it.bookId == 43 && it.chapterStart == 3 && it.verseStart == 16 })
    }

    @Test
    fun generatesExtractiveSummaryAndPreservesManualTranslations() {
        val transcript = """
            오늘 하나님은 어둠 속에 빛을 창조하시며 우리에게 소망을 주십니다.
            핵심은 어떤 상황에서도 믿음과 은혜 안에서 순종하는 것입니다.
            이번 주 적용으로 매일 아침 기도와 말씀으로 하루를 시작합시다.
            주님의 평안과 사랑이 여러분과 함께하기를 축복합니다.
        """.trimIndent()

        val manualMn = TranslatedSermonSummary(
            languageCode = "mn",
            oneLineSummary = "Гараар зассан орчуулга",
            keyPoints = listOf("Чухал санаа"),
            isManualEdited = true,
        )

        val summary = SermonIntelligenceEngine.generateSummary(
            transcript = transcript,
            title = "빛의 창조",
            timestampNotes = listOf("믿음과 순종"),
            sourceLanguageCode = "ko",
            existingTranslations = mapOf("mn" to manualMn),
        )

        assertTrue(summary.oneLineSummary.isNotBlank())
        assertTrue(summary.keyPoints.isNotEmpty())
        assertTrue(summary.keywords.isNotEmpty())
        assertNotNull(summary.suggestedApplication)
        assertEquals(manualMn, summary.translations["mn"])

        val encoded = SermonAiSummaryCodec.encode(summary)
        val decoded = SermonAiSummaryCodec.decode(encoded)
        assertEquals(summary, decoded)
    }

    @Test
    fun buildsLocalizedTranslationDraftsWithGlossaryPairsAndNoMixedText() {
        val summary = SermonIntelligenceEngine.generateSummary(
            transcript = "오늘 하나님께서 우리에게 은혜와 믿음, 사랑의 말씀을 주십니다.",
            title = "은혜의 말씀",
            sourceLanguageCode = "ko",
        )
        val passages = listOf(SermonPassageRef("p1", "s1", 1, 1, 1, 5))

        val enDraft = SermonIntelligenceEngine.buildTranslationDraft(
            summary = summary,
            targetLanguageCode = "en",
            passages = passages,
            targetBooks = sampleBooks.filter { it.languageCode == "en" },
        )
        assertEquals(listOf("Genesis 1:1~5"), enDraft.localizedPassages)
        assertEquals("", enDraft.oneLineSummary)
        assertTrue(enDraft.glossaryPairs.any { it == "하나님 → God" })
        assertTrue(enDraft.glossaryPairs.any { it == "은혜 → grace" })

        val mnDraft = SermonIntelligenceEngine.buildTranslationDraft(
            summary = summary,
            targetLanguageCode = "mn",
            passages = passages,
            targetBooks = sampleBooks.filter { it.languageCode == "mn" },
        )
        assertEquals(listOf("Эхлэл 1:1~5"), mnDraft.localizedPassages)
        assertEquals("", mnDraft.oneLineSummary)
        assertTrue(mnDraft.glossaryPairs.any { it == "하나님 → Бурхан" })
    }

    @Test
    fun summarizesPunctuationFreeLiveSttTranscriptByClauses() {
        val longLiveStt = buildString {
            append("오늘 하나님은 어둠 속에 빛을 창조하시며 우리 모두에게 새로운 소망과 생명의 길을 열어 주십니다 ")
            append("핵심은 어떤 상황에서도 흔들리지 않고 믿음과 은혜 안에서 말씀에 순종하며 살아가는 것입니다 ")
            append("이번 주 적용으로 매일 아침 기도와 말씀으로 하루를 시작하며 이웃에게 사랑을 실천합시다 ")
            append("주님의 평안과 감사가 우리 가정과 교회 가운데 가득하기를 진심으로 소망합니다")
        }
        val summary = SermonIntelligenceEngine.generateSummary(
            transcript = longLiveStt,
            title = "라이브 설교",
            sourceLanguageCode = "ko",
        )
        assertTrue(summary.oneLineSummary.isNotBlank())
        assertTrue(summary.keyPoints.size >= 2)
        assertNotNull(summary.suggestedApplication)
    }

    @Test
    fun stripsParagraphTimestampsBeforeSummarizingAndExtractingPassages() {
        val timestamped = """
            [00:00]
            오늘 본문은 창세기 1장 1절에서 5절입니다. 하나님은 빛을 창조하셨습니다.

            [01:12]
            핵심은 믿음과 은혜 안에서 순종하는 삶을 살아가는 것입니다.

            [02:30] 말씀의 능력으로 이번 주 기도와 실천으로 나아갑시다.
        """.trimIndent()

        val passages = SermonIntelligenceEngine.extractSuggestedPassages(timestamped, sampleBooks)
        assertTrue(passages.any { it.bookId == 1 && it.chapterStart == 1 && it.verseStart == 1 && it.verseEnd == 5 })

        val summary = SermonIntelligenceEngine.generateSummary(
            transcript = timestamped,
            title = "빛의 창조",
            sourceLanguageCode = "ko",
        )
        assertTrue(!summary.oneLineSummary.contains("[00:00]"))
        assertTrue(summary.keyPoints.none { it.contains("[01:12]") || it.contains("[02:30]") })
        assertTrue(summary.keywords.none { it.contains("00") || it.contains("01") || it.contains("02") })
    }
}

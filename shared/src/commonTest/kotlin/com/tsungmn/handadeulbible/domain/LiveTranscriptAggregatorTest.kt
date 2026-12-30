package com.tsungmn.handadeulbible.domain

import com.tsungmn.handadeulbible.domain.sermon.LiveTranscriptAggregator
import com.tsungmn.handadeulbible.domain.sermon.LiveTranscriptParagraph
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LiveTranscriptAggregatorTest {

    @Test
    fun mergesPartialSegmentsWithoutDuplicatingOverlap() {
        assertEquals("안녕하십니까 반갑습니다", LiveTranscriptAggregator.mergePartialSegments("안녕하십니까", "반갑습니다"))
        assertEquals("안녕하십니까", LiveTranscriptAggregator.mergePartialSegments("안녕하십니까", "안녕하십니까"))
        assertEquals("오늘 말씀은 은혜입니다", LiveTranscriptAggregator.mergePartialSegments("오늘 말씀은", "오늘 말씀은 은혜입니다"))
        assertEquals("오늘 말씀은 은혜", LiveTranscriptAggregator.mergePartialSegments("오늘 말씀은 은혜", "은혜"))
        assertEquals("테스트", LiveTranscriptAggregator.mergePartialSegments("", "테스트"))
        assertEquals("테스트", LiveTranscriptAggregator.mergePartialSegments("테스트", ""))
    }

    @Test
    fun groupsPhrasesAndBreaksOnPauseDurationLengthOrForce() {
        var seq = 0
        val nextId = { "p_${++seq}" }

        var list = emptyList<LiveTranscriptParagraph>()
        list = LiveTranscriptAggregator.appendPhrase(list, "태초에 하나님이 천지를 창조하시니라", 0L, nextId = nextId)
        assertEquals(1, list.size)

        // 짧은 간격(2초) -> 같은 문단에 병합
        list = LiveTranscriptAggregator.appendPhrase(list, "빛이 있으라 하시니 빛이 있었고", 2_000L, nextId = nextId)
        assertEquals(1, list.size)
        assertTrue(list[0].text.contains("태초에"))
        assertTrue(list[0].text.contains("빛이 있으라"))

        // 긴 침묵(5초) -> 새 문단 시작
        list = LiveTranscriptAggregator.appendPhrase(list, "두 번째 문단입니다", 7_000L, nextId = nextId)
        assertEquals(2, list.size)
        assertEquals(7_000L, list[1].offsetMs)

        // forceNewParagraph -> 강제 새 문단
        list = LiveTranscriptAggregator.appendPhrase(list, "일시정지 후 재개", 8_000L, forceNewParagraph = true, nextId = nextId)
        assertEquals(3, list.size)

        // 30초 경과 + 60자 이상 -> 새 문단
        val longBase = listOf(
            LiveTranscriptParagraph(
                id = "t1",
                offsetMs = 0L,
                text = "오늘 하나님께서 우리에게 크신 은혜와 믿음과 사랑의 말씀을 허락하여 주셨음을 감사드립니다 정말 귀한 말씀입니다",
                lastUpdatedOffsetMs = 28_000L,
            ),
        )
        val afterTimeBreak = LiveTranscriptAggregator.appendPhrase(longBase, "다음 이야기", 31_000L, nextId = nextId)
        assertEquals(2, afterTimeBreak.size)

        // 220자 초과 -> 새 문단
        val maxLenBase = listOf(
            LiveTranscriptParagraph(
                id = "m1",
                offsetMs = 0L,
                text = "가".repeat(215),
                lastUpdatedOffsetMs = 1_000L,
            ),
        )
        val afterMaxBreak = LiveTranscriptAggregator.appendPhrase(maxLenBase, "나".repeat(10), 2_000L, nextId = nextId)
        assertEquals(2, afterMaxBreak.size)
    }

    @Test
    fun deduplicatesImmediateBurstButAllowsRepeatAfterGap() {
        var seq = 0
        val nextId = { "p_${++seq}" }

        var list = LiveTranscriptAggregator.appendPhrase(emptyList(), "아멘", 1_000L, nextId = nextId)
        // 2.5초 이내 동일 문구 -> 중복 방지
        list = LiveTranscriptAggregator.appendPhrase(list, "아멘", 2_000L, nextId = nextId)
        assertEquals(1, list.size)
        assertEquals("아멘", list[0].text)

        // 2.5초 초과 후 동일 문구 -> 정상 추가
        list = LiveTranscriptAggregator.appendPhrase(list, "아멘", 4_000L, nextId = nextId)
        assertEquals(1, list.size)
        assertEquals("아멘 아멘", list[0].text)
    }

    @Test
    fun formatsTimestampedTranscriptWithTrailingPartial() {
        val paragraphs = listOf(
            LiveTranscriptParagraph("p1", 0L, "안녕하세요 반갑습니다"),
            LiveTranscriptParagraph("p2", 65_000L, "오늘 본문은 창세기 1장입니다"),
        )
        val formatted = LiveTranscriptAggregator.formatTimestampedTranscript(
            paragraphs = paragraphs,
            trailingPartial = "함께 읽겠습니다",
            trailingOffsetMs = 68_000L,
        )
        assertEquals("[00:00]\n안녕하세요 반갑습니다\n\n[01:05]\n오늘 본문은 창세기 1장입니다 함께 읽겠습니다", formatted)
    }

    @Test
    fun parsesTimestampedInlineAndPlainParagraphs() {
        val raw = """
            [00:00]
            안녕하세요 반갑습니다

            [01:05]
            오늘 본문은 창세기 1장입니다

            [1:02:03] 마지막 기도 시간입니다

            타임스탬프 없는 일반 메모 문단
        """.trimIndent()

        val parsed = LiveTranscriptAggregator.parseTimestampedTranscript(raw)
        assertEquals(4, parsed.size)

        assertEquals(0L, parsed[0].offsetMs)
        assertEquals("00:00", parsed[0].timestampLabel)
        assertEquals("안녕하세요 반갑습니다", parsed[0].text)

        assertEquals(65_000L, parsed[1].offsetMs)
        assertEquals("01:05", parsed[1].timestampLabel)
        assertEquals("오늘 본문은 창세기 1장입니다", parsed[1].text)

        assertEquals(3_723_000L, parsed[2].offsetMs)
        assertEquals("1:02:03", parsed[2].timestampLabel)
        assertEquals("마지막 기도 시간입니다", parsed[2].text)

        assertEquals(null, parsed[3].offsetMs)
        assertEquals(null, parsed[3].timestampLabel)
        assertEquals("타임스탬프 없는 일반 메모 문단", parsed[3].text)
    }
}

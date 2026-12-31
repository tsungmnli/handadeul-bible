package com.tsungmn.handadeulbible.domain

import com.tsungmn.handadeulbible.domain.share.ShareCardTypographyScale
import com.tsungmn.handadeulbible.domain.share.ShareVerseLine
import com.tsungmn.handadeulbible.domain.share.VerseShareCardFormatter
import com.tsungmn.handadeulbible.domain.share.VerseShareCardPayload
import com.tsungmn.handadeulbible.domain.share.VerseShareCardRatio
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VerseShareCardFormatterTest {

    @Test
    fun formatsVerseNumbersRangeCorrectly() {
        assertEquals("", VerseShareCardFormatter.formatVerseNumbersRange(emptyList()))
        assertEquals("1", VerseShareCardFormatter.formatVerseNumbersRange(listOf(1)))
        assertEquals("1~3", VerseShareCardFormatter.formatVerseNumbersRange(listOf(3, 1, 2)))
        assertEquals("1, 3, 5", VerseShareCardFormatter.formatVerseNumbersRange(listOf(5, 1, 3)))
        assertEquals("1~2, 5~6, 9", VerseShareCardFormatter.formatVerseNumbersRange(listOf(1, 2, 5, 6, 9, 5)))
    }

    @Test
    fun formatsSingleAndBilingualReferenceAndSubtitle() {
        val payload = VerseShareCardPayload(
            bookId = 1,
            bookName = "창세기",
            chapter = 1,
            verses = listOf(
                ShareVerseLine(1, "태초에 하나님이 천지를 창조하시니라", "Эхэнд Бурхан тэнгэр ба газрыг бүтээжээ."),
                ShareVerseLine(2, "땅이 혼돈하고 공허하며", "Газар нь хэлбэржээгүй, хоосон байлаа."),
            ),
            primaryTranslationName = "개역개정",
            secondaryTranslationName = "Ариун Библи (MBS)",
            secondaryBookName = "Эхлэл",
        )

        assertEquals("창세기 1:1~2", VerseShareCardFormatter.formatReference(payload, includeSecondary = false))
        assertEquals("창세기 1:1~2 · Эхлэл 1:1~2", VerseShareCardFormatter.formatReference(payload, includeSecondary = true))
        assertEquals("개역개정", VerseShareCardFormatter.formatTranslationSubtitle(payload, includeSecondary = false))
        assertEquals(
            "개역개정 · Ариун Библи (MBS)",
            VerseShareCardFormatter.formatTranslationSubtitle(payload, includeSecondary = true),
        )
    }

    @Test
    fun resolvesTypographyScaleBasedOnLengthAndRatio() {
        val shortSingle = VerseShareCardPayload(
            bookId = 1,
            bookName = "창세기",
            chapter = 1,
            verses = listOf(ShareVerseLine(1, "태초에 하나님이 천지를 창조하시니라")),
            primaryTranslationName = "개역개정",
        )
        assertEquals(
            ShareCardTypographyScale.LARGE,
            VerseShareCardFormatter.resolveTypographyScale(shortSingle, false, VerseShareCardRatio.SQUARE),
        )

        val longBilingual = VerseShareCardPayload(
            bookId = 19,
            bookName = "시편",
            chapter = 119,
            verses = (1..4).map { n ->
                ShareVerseLine(
                    verseNumber = n,
                    primaryText = "행위가 온전하여 여호와의 율법을 따라 행하는 자들은 복이 있음이여 여호와의 증거들을 지키고 전심으로 여호와를 구하는 자는 복이 있도다",
                    secondaryText = "ЭЗЭНий хуулиар замнадаг, зам нь гэм зэмгүй хүмүүс ерөөлтэй еэ.",
                )
            },
            primaryTranslationName = "개역개정",
            secondaryTranslationName = "Ариун Библи (MBS)",
        )
        assertEquals(
            ShareCardTypographyScale.COMPACT,
            VerseShareCardFormatter.resolveTypographyScale(longBilingual, true, VerseShareCardRatio.SQUARE),
        )
    }

    @Test
    fun buildsSafeFileNameAndPlainShareText() {
        val payload = VerseShareCardPayload(
            bookId = 20,
            bookName = "잠언",
            chapter = 16,
            verses = listOf(
                ShareVerseLine(9, "사람이 마음으로 자기의 길을 계획할지라도 그 걸음을 인도하는 자는 여호와시니라"),
            ),
            primaryTranslationName = "개역개정",
            primaryLanguageCode = "ko",
        )
        assertEquals("handadeul_b20_c16_v9", VerseShareCardFormatter.buildSafeFileName(payload))
        val plainWithTranslation = VerseShareCardFormatter.buildPlainShareText(
            payload = payload,
            includeSecondary = false,
            includeTranslationName = true,
        )
        assertTrue(plainWithTranslation.contains("사람이 마음으로"))
        assertTrue(plainWithTranslation.contains("잠언 16:9 (개역개정)"))

        val plainMinimal = VerseShareCardFormatter.buildPlainShareText(
            payload = payload,
            includeSecondary = false,
            includeTranslationName = false,
        )
        assertTrue(plainMinimal.contains("잠언 16:9"))
        assertTrue(!plainMinimal.contains("(개역개정)"))
    }

    @Test
    fun exposesFiveAtmosphericThemesAndFourKeepsakeLayouts() {
        assertEquals(5, com.tsungmn.handadeulbible.domain.share.VerseShareCardTheme.entries.size)
        assertEquals(4, com.tsungmn.handadeulbible.domain.share.VerseShareCardLayout.entries.size)
        assertEquals("창세기 1:2", VerseShareCardFormatter.formatSingleLanguageReference("창세기", 1, listOf(2)))
        assertEquals("創世記 1:2", VerseShareCardFormatter.formatSingleLanguageReference("創世記", 1, listOf(2)))
    }

    @Test
    fun scalesProportionallyByRatioAndPreviewWidth() {
        val squareScale = VerseShareCardFormatter.computeTargetTypographyScale(
            ratio = VerseShareCardRatio.SQUARE,
            textSize = com.tsungmn.handadeulbible.domain.share.VerseShareCardTextSize.STANDARD,
            cardWidthDp = 340f,
        )
        val narrowStoryScale = VerseShareCardFormatter.computeTargetTypographyScale(
            ratio = VerseShareCardRatio.STORY,
            textSize = com.tsungmn.handadeulbible.domain.share.VerseShareCardTextSize.STANDARD,
            cardWidthDp = 190f,
        )
        assertTrue(narrowStoryScale < squareScale)
        assertEquals(1.00f, VerseShareCardRatio.SQUARE.baseFontScale)
        assertEquals(1.02f, VerseShareCardRatio.PORTRAIT.baseFontScale)
        assertEquals(0.94f, VerseShareCardRatio.STORY.baseFontScale)
    }

    @Test
    fun exposesKakaoTalkRatioLabelsFontStylesAndTextSizes() {
        assertEquals("카톡 추천", VerseShareCardRatio.SQUARE.purposeLabel)
        assertEquals("카톡 세로", VerseShareCardRatio.PORTRAIT.purposeLabel)
        assertEquals("스토리", VerseShareCardRatio.STORY.purposeLabel)
        assertEquals(2, com.tsungmn.handadeulbible.domain.share.VerseShareCardFontStyle.entries.size)
        assertEquals(3, com.tsungmn.handadeulbible.domain.share.VerseShareCardTextSize.entries.size)

        val shortSingle = VerseShareCardPayload(
            bookId = 1,
            bookName = "창세기",
            chapter = 1,
            verses = listOf(ShareVerseLine(1, "태초에 하나님이 천지를 창조하시니라")),
            primaryTranslationName = "개역개정",
        )
        val (compactP, compactS) = VerseShareCardFormatter.resolveEffectiveScales(
            payload = shortSingle,
            includeSecondary = false,
            ratio = VerseShareCardRatio.SQUARE,
            textSize = com.tsungmn.handadeulbible.domain.share.VerseShareCardTextSize.COMPACT,
        )
        val (standardP, standardS) = VerseShareCardFormatter.resolveEffectiveScales(
            payload = shortSingle,
            includeSecondary = false,
            ratio = VerseShareCardRatio.SQUARE,
            textSize = com.tsungmn.handadeulbible.domain.share.VerseShareCardTextSize.STANDARD,
        )
        val (largeP, largeS) = VerseShareCardFormatter.resolveEffectiveScales(
            payload = shortSingle,
            includeSecondary = false,
            ratio = VerseShareCardRatio.SQUARE,
            textSize = com.tsungmn.handadeulbible.domain.share.VerseShareCardTextSize.LARGE,
        )

        assertTrue(compactP < standardP && standardP < largeP)
        assertTrue(compactS < standardS && standardS < largeS)
        assertTrue(largeP <= 1.24f && largeS <= 1.18f)
        assertTrue(compactP >= 0.76f && compactS >= 0.76f)
    }

    @Test
    fun computesConcentricArchGeometryWithGuaranteedTextClearance() {
        val cases = listOf(
            Triple(312f, 312f, 1.0f),   // 1:1 canonical
            Triple(312f, 397f, 1.0f),   // 4:5 portrait
            Triple(186f, 344f, 0.63f),  // 9:16 narrow preview
        )
        cases.forEach { (width, height, scale) ->
            val innerPadH = 24f * scale
            val clearance = 8f * scale
            val inset = 4f * scale
            val crownSize = 6f * scale
            val geo = VerseShareCardFormatter.computeArchGeometry(
                archWidthDp = width,
                archHeightDp = height,
                innerPadHDp = innerPadH,
                clearanceDp = clearance,
                innerHairlineInsetDp = inset,
                crownDiamondSizeDp = crownSize,
            )
            val innerIntrusion = VerseShareCardFormatter.computeArchIntrusionAtY(
                radiusDp = geo.innerRadiusDp,
                yDp = geo.safeTopPaddingDp - inset,
            )
            assertTrue(
                innerIntrusion + inset <= innerPadH - clearance + 0.05f,
                "Arch intrusion violated clearance for ${width}x${height}: intrusion=${innerIntrusion + inset}, max=${innerPadH - clearance}",
            )
            val diamondDiag = crownSize * 1.4142f
            assertTrue(
                geo.safeTopPaddingDp >= geo.crownDiamondTopDp + diamondDiag + clearance - 0.05f,
                "Crown diamond violated clearance for ${width}x${height}",
            )
        }
    }
}

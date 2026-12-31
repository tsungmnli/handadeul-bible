package com.tsungmn.handadeulbible.domain.share

import androidx.compose.runtime.Immutable

@Immutable
data class ShareVerseLine(
    val verseNumber: Int,
    val primaryText: String,
    val secondaryText: String? = null,
)

@Immutable
data class VerseShareCardPayload(
    val bookId: Int,
    val bookName: String,
    val chapter: Int,
    val verses: List<ShareVerseLine>,
    val primaryTranslationName: String,
    val secondaryTranslationName: String? = null,
    val secondaryBookName: String? = null,
    val primaryLanguageCode: String = "ko",
    val secondaryLanguageCode: String? = null,
) {
    val hasSecondaryText: Boolean
        get() = verses.any { !it.secondaryText.isNullOrBlank() }
}

/**
 * 감성 페이퍼 & 밤하늘 대기 5종 팔레트 (Phase 5.4 v4)
 */
enum class VerseShareCardTheme(val label: String) {
    MORNING("아침햇살"),
    DAWN("새벽안개"),
    SAGE("평안의숲"),
    SUNSET("노을빛"),
    NIGHT("고요한밤"),
}

/**
 * 4종 엽서/기념 카드 레이아웃 아키타입
 */
enum class VerseShareCardLayout(val label: String) {
    POSTCARD("엽서"),
    ARCH("아치"),
    FRAMED("프레임"),
    BOOK("시집"),
}

enum class VerseShareCardRatio(
    val label: String,
    val purposeLabel: String,
    val aspectRatio: Float,
    val baseFontScale: Float,
) {
    SQUARE("1:1", "카톡 추천", 1f, 1.00f),
    PORTRAIT("4:5", "카톡 세로", 0.8f, 1.02f),
    STORY("9:16", "스토리", 9f / 16f, 0.94f),
}

enum class VerseShareCardFontStyle(val label: String) {
    SERIF("명조"),
    SANS("고딕"),
}

enum class VerseShareCardTextSize(
    val label: String,
    val multiplier: Float,
) {
    COMPACT("작게", 0.88f),
    STANDARD("보통", 1.0f),
    LARGE("크게", 1.14f),
}

/**
 * 어르신 가독성 + 카카오톡 채팅방 최적 타이포그래피 스케일
 */
enum class ShareCardTypographyScale(
    val primaryScale: Float,
    val secondaryScale: Float,
) {
    LARGE(1.06f, 1.00f),
    MEDIUM(0.95f, 0.92f),
    COMPACT(0.84f, 0.84f),
}

@Immutable
data class ArchGeometry(
    val archRadiusDp: Float,
    val innerRadiusDp: Float,
    val safeTopPaddingDp: Float,
    val crownDiamondTopDp: Float,
)

/**
 * 에디토리얼 다국어 말씀 공유 카드 포맷터 (Phase 5.4)
 */
object VerseShareCardFormatter {

    fun formatVerseNumbersRange(verseNumbers: List<Int>): String {
        val sorted = verseNumbers.distinct().sorted()
        if (sorted.isEmpty()) return ""
        val parts = mutableListOf<String>()
        var start = sorted.first()
        var prev = start
        for (i in 1 until sorted.size) {
            val current = sorted[i]
            if (current == prev + 1) {
                prev = current
            } else {
                parts.add(if (start == prev) "$start" else "$start~$prev")
                start = current
                prev = current
            }
        }
        parts.add(if (start == prev) "$start" else "$start~$prev")
        return parts.joinToString(", ")
    }

    fun formatSingleLanguageReference(
        bookName: String,
        chapter: Int,
        verseNumbers: List<Int>,
    ): String {
        val range = formatVerseNumbersRange(verseNumbers)
        return if (range.isEmpty()) {
            "$bookName $chapter"
        } else {
            "$bookName $chapter:$range"
        }
    }

    fun formatReference(
        payload: VerseShareCardPayload,
        includeSecondary: Boolean,
    ): String {
        val verseNumbers = payload.verses.map { it.verseNumber }
        val primaryRef = formatSingleLanguageReference(payload.bookName, payload.chapter, verseNumbers)
        val secondaryBook = payload.secondaryBookName?.takeIf { it.isNotBlank() && it != payload.bookName }
        return if (includeSecondary && payload.hasSecondaryText && secondaryBook != null) {
            val secondaryRef = formatSingleLanguageReference(secondaryBook, payload.chapter, verseNumbers)
            "$primaryRef · $secondaryRef"
        } else {
            primaryRef
        }
    }

    fun formatTranslationSubtitle(
        payload: VerseShareCardPayload,
        includeSecondary: Boolean,
    ): String {
        val names = buildList {
            if (payload.primaryTranslationName.isNotBlank()) add(payload.primaryTranslationName)
            if (includeSecondary && payload.hasSecondaryText && !payload.secondaryTranslationName.isNullOrBlank()) {
                add(payload.secondaryTranslationName)
            }
        }
        return names.joinToString(" · ")
    }

    fun resolveTypographyScale(
        payload: VerseShareCardPayload,
        includeSecondary: Boolean,
        ratio: VerseShareCardRatio,
    ): ShareCardTypographyScale {
        val primaryChars = payload.verses.sumOf { it.primaryText.length }
        val secondaryChars = if (includeSecondary && payload.hasSecondaryText) {
            payload.verses.sumOf { it.secondaryText.orEmpty().length }
        } else {
            0
        }
        val linePenalty = (payload.verses.size - 1).coerceAtLeast(0) * 26
        val effectiveLen = primaryChars + (secondaryChars * 0.85f).toInt() + linePenalty
        val ratioBonus = when (ratio) {
            VerseShareCardRatio.SQUARE -> 0
            VerseShareCardRatio.PORTRAIT -> 20
            VerseShareCardRatio.STORY -> 10
        }
        return when {
            effectiveLen <= 85 + ratioBonus -> ShareCardTypographyScale.LARGE
            effectiveLen <= 190 + ratioBonus -> ShareCardTypographyScale.MEDIUM
            else -> ShareCardTypographyScale.COMPACT
        }
    }

    fun resolveEffectiveScales(
        payload: VerseShareCardPayload,
        includeSecondary: Boolean,
        ratio: VerseShareCardRatio,
        textSize: VerseShareCardTextSize,
    ): Pair<Float, Float> {
        val base = resolveTypographyScale(payload, includeSecondary, ratio)
        val primary = (base.primaryScale * ratio.baseFontScale * textSize.multiplier).coerceIn(0.72f, 1.24f)
        val secondary = (base.secondaryScale * ratio.baseFontScale * textSize.multiplier).coerceIn(0.72f, 1.18f)
        return primary to secondary
    }

    fun computeTargetTypographyScale(
        ratio: VerseShareCardRatio,
        textSize: VerseShareCardTextSize,
        cardWidthDp: Float,
        canonicalWidthDp: Float = 340f,
    ): Float {
        val widthFactor = (cardWidthDp / canonicalWidthDp).coerceIn(0.54f, 1.35f)
        return widthFactor * ratio.baseFontScale * textSize.multiplier
    }

    /**
     * 동심 내부 아치 헤어라인까지 고려한 안전 본문 시작선 및 크라운 다이아몬드 좌표 계산
     */
    fun computeArchGeometry(
        archWidthDp: Float,
        archHeightDp: Float,
        innerPadHDp: Float,
        clearanceDp: Float,
        innerHairlineInsetDp: Float,
        crownDiamondSizeDp: Float,
    ): ArchGeometry {
        val archRadius = minOf(archWidthDp * 0.40f, archHeightDp * 0.34f).coerceAtLeast(1f)
        val innerRadius = (archRadius - innerHairlineInsetDp).coerceAtLeast(1f)
        val pPrime = (innerPadHDp - clearanceDp - innerHairlineInsetDp).coerceAtLeast(1f)
        val radicand = (2f * innerRadius * pPrime - pPrime * pPrime).coerceAtLeast(0f)
        val curveSafeTop = (archRadius - kotlin.math.sqrt(radicand.toDouble()).toFloat())
            .coerceAtLeast(innerHairlineInsetDp + clearanceDp)
        val diamondDiag = crownDiamondSizeDp * 1.4142f
        val crownTop = ((curveSafeTop - diamondDiag) * 0.45f)
            .coerceAtLeast(innerHairlineInsetDp + clearanceDp * 0.5f)
        val safeTop = maxOf(curveSafeTop, crownTop + diamondDiag + clearanceDp)
        return ArchGeometry(
            archRadiusDp = archRadius,
            innerRadiusDp = innerRadius,
            safeTopPaddingDp = safeTop,
            crownDiamondTopDp = crownTop,
        )
    }

    fun computeArchIntrusionAtY(
        radiusDp: Float,
        yDp: Float,
    ): Float {
        if (radiusDp <= 0f || yDp >= radiusDp) return 0f
        val dy = radiusDp - yDp.coerceAtLeast(0f)
        return radiusDp - kotlin.math.sqrt((radiusDp * radiusDp - dy * dy).coerceAtLeast(0f).toDouble()).toFloat()
    }

    fun buildSafeFileName(payload: VerseShareCardPayload): String {
        val firstVerse = payload.verses.minOfOrNull { it.verseNumber } ?: 1
        return "handadeul_b${payload.bookId}_c${payload.chapter}_v$firstVerse"
    }

    fun buildPlainShareText(
        payload: VerseShareCardPayload,
        includeSecondary: Boolean,
        includeTranslationName: Boolean = true,
    ): String = buildString {
        val showNumbers = payload.verses.size > 1
        payload.verses.forEachIndexed { idx, line ->
            if (idx > 0) appendLine()
            if (showNumbers) {
                append("${line.verseNumber} ")
            }
            appendLine(line.primaryText.trim())
            if (includeSecondary && !line.secondaryText.isNullOrBlank()) {
                appendLine(line.secondaryText.trim())
            }
        }
        appendLine()
        append(formatReference(payload, includeSecondary))
        if (includeTranslationName) {
            val subtitle = formatTranslationSubtitle(payload, includeSecondary)
            if (subtitle.isNotBlank()) {
                append(" ($subtitle)")
            }
        }
    }.trim()
}

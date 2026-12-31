package com.tsungmn.handadeulbible.ui.screens.hymn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.tsungmn.handadeulbible.domain.model.HymnItem
import com.tsungmn.handadeulbible.domain.model.HymnSheetDarkStyle
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulHymnSheetColors
import com.tsungmn.handadeulbible.ui.theme.HandadeulHymnSheetPalette
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme

/**
 * 다크 모드 악보 이미지 실시간 ColorFilter 헬퍼 (향후 로컬 WebP/PNG 악보 로드 시 즉시 적용)
 * - DARK_INVERTED: 흰 배경·검정 음표를 #1B1B26 다크 서피스 + 따뜻한 아이보리 음표로 부드럽게 반전
 * - WARM_PAPER: 밝기 ~88% 따뜻한 미색 종이 톤으로 눈부심 완화
 */
fun resolveSheetImageColorFilter(
    isDarkTheme: Boolean,
    darkSheetStyle: HymnSheetDarkStyle,
): ColorFilter? {
    if (!isDarkTheme) return null
    return when (darkSheetStyle) {
        HymnSheetDarkStyle.DARK_INVERTED -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.82f, 0f, 0f, 0f, 236f,
                    0f, -0.82f, 0f, 0f, 234f,
                    0f, 0f, -0.78f, 0f, 244f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
        HymnSheetDarkStyle.WARM_PAPER -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.92f, 0f, 0f, 0f, 0f,
                    0f, 0.90f, 0f, 0f, 0f,
                    0f, 0f, 0.85f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
    }
}

fun resolveSheetPalette(
    isDarkTheme: Boolean,
    darkSheetStyle: HymnSheetDarkStyle,
): HandadeulHymnSheetPalette = when {
    !isDarkTheme -> HandadeulHymnSheetColors.LightPaper
    darkSheetStyle == HymnSheetDarkStyle.WARM_PAPER -> HandadeulHymnSheetColors.WarmDimPaper
    else -> HandadeulHymnSheetColors.DarkInverted
}

/**
 * 스포티파이 스타일 히어로 악보 카드 (탭 시 전체화면 핀치-줌 악보 뷰어로 진입)
 * - 오선·음표·가사 행을 깔끔한 인쇄 악보 형태로 렌더링하며 라이트/다크/종이 모드에 즉시 대응합니다.
 */
@Composable
fun HymnSheetPreviewCard(
    hymn: HymnItem,
    isDarkTheme: Boolean,
    darkSheetStyle: HymnSheetDarkStyle,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    footer: (@Composable () -> Unit)? = null,
) {
    val palette = resolveSheetPalette(isDarkTheme, darkSheetStyle)
    val lyricStanzas = hymn.lyrics
        .split("\n\n")
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(HandadeulRadii.lg),
        color = palette.paperBackground,
        border = BorderStroke(HandadeulBorders.defaultWidth, palette.border),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) HandadeulSpacing.md else HandadeulSpacing.lg,
                    vertical = if (compact) HandadeulSpacing.md else HandadeulSpacing.lg,
                ),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
        ) {
            // 악보 헤더 (곡 번호 / 제목 / 성구)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${hymn.number}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.inkPrimary,
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = HandadeulSpacing.xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                ) {
                    Text(
                        text = hymn.title,
                        style = HandadeulTheme.scriptureTypography.scriptureTitle.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = palette.inkPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!hymn.referenceVerse.isNullOrBlank()) {
                        Text(
                            text = "(${hymn.referenceVerse})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                            color = palette.inkMuted,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(modifier = Modifier.size(HandadeulSizes.iconDefault))
            }

            // 1단 오선 + 음표 + 1~2절 가사
            HymnStaffSystem(
                palette = palette,
                seed = hymn.number,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HandadeulSizes.hymnSheetStaffGap * 4 + HandadeulSpacing.md),
            )
            if (lyricStanzas.isNotEmpty()) {
                Text(
                    text = lyricStanzas.first(),
                    style = HandadeulTheme.scriptureTypography.scriptureSecondary,
                    color = palette.inkPrimary,
                    maxLines = if (compact) 3 else 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // 2단 오선 + 후렴/다음 절
            HymnStaffSystem(
                palette = palette,
                seed = hymn.number + 17,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HandadeulSizes.hymnSheetStaffGap * 4 + HandadeulSpacing.md),
            )
            if (lyricStanzas.size >= 2) {
                Text(
                    text = lyricStanzas[1],
                    style = HandadeulTheme.scriptureTypography.scriptureSecondary,
                    color = palette.inkMuted,
                    maxLines = if (compact) 2 else 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (!compact && lyricStanzas.size >= 3) {
                Spacer(modifier = Modifier.height(HandadeulSpacing.xs))
                Text(
                    text = lyricStanzas[2],
                    style = HandadeulTheme.scriptureTypography.scriptureSecondary,
                    color = palette.inkMuted,
                )
            }

            if (footer != null) {
                Spacer(modifier = Modifier.height(HandadeulSpacing.xxs))
                footer()
            }
        }
    }
}

@Composable
private fun HymnStaffSystem(
    palette: HandadeulHymnSheetPalette,
    seed: Int,
    modifier: Modifier = Modifier,
) {
    val staffGap = HandadeulSizes.hymnSheetStaffGap
    val lineStroke = HandadeulSizes.hymnSheetStaffLineThickness
    val noteRadius = HandadeulSizes.hymnSheetNoteRadius
    val barlineWidth = HandadeulSizes.hymnSheetBarlineWidth

    Canvas(modifier = modifier) {
        val gapPx = staffGap.toPx()
        val strokePx = lineStroke.toPx()
        val barPx = barlineWidth.toPx()
        val rPx = noteRadius.toPx()
        val topOffset = (size.height - gapPx * 4f) / 2f

        // 5줄 오선
        for (i in 0..4) {
            val y = topOffset + i * gapPx
            drawLine(
                color = palette.staffLine,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = strokePx,
            )
        }

        // 마디 세로선 (시작, 중앙, 끝)
        listOf(0f, size.width * 0.50f, size.width).forEach { x ->
            drawLine(
                color = palette.staffLine,
                start = Offset(x, topOffset),
                end = Offset(x, topOffset + gapPx * 4f),
                strokeWidth = barPx,
            )
        }

        // 결정론적 미니 음표 시퀀스 (곡 번호별 자연스러운 선율 윤곽)
        val noteCount = 10
        val stepX = (size.width * 0.86f) / (noteCount - 1)
        val startX = size.width * 0.08f
        for (i in 0 until noteCount) {
            val pitchStep = ((seed + i * 3 + (i % 2)) % 9) * 0.5f
            val y = topOffset + gapPx * 4f - pitchStep * gapPx
            val x = startX + i * stepX
            drawCircle(
                color = palette.inkPrimary.copy(alpha = 0.78f),
                radius = rPx,
                center = Offset(x, y),
            )
            // 기둥(stem)
            val stemDir = if (pitchStep > 2f) 1f else -1f
            drawLine(
                color = palette.inkPrimary.copy(alpha = 0.72f),
                start = Offset(x + if (stemDir > 0) -rPx * 0.85f else rPx * 0.85f, y),
                end = Offset(x + if (stemDir > 0) -rPx * 0.85f else rPx * 0.85f, y + stemDir * gapPx * 2.2f),
                strokeWidth = strokePx * 1.2f,
            )
        }
    }
}

/**
 * 좋아요/최근/검색 리스트용 정사각형 미니 악보 썸네일
 */
@Composable
fun HymnMiniThumbnail(
    hymn: HymnItem,
    isDarkTheme: Boolean,
    darkSheetStyle: HymnSheetDarkStyle,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = resolveSheetPalette(isDarkTheme, darkSheetStyle)
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = palette.paperBackground,
        border = BorderStroke(HandadeulBorders.defaultWidth, palette.border),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(HandadeulSpacing.xs),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "${hymn.number}장",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.inkPrimary,
                maxLines = 1,
            )
            HymnStaffSystem(
                palette = palette,
                seed = hymn.number,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(size * 0.42f),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(HandadeulBorders.defaultWidth)
                    .background(palette.staffLine),
            )
        }
    }
}

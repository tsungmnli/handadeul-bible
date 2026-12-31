package com.tsungmn.handadeulbible.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.ui.screens.bible.VerseGroupPosition
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulMotion
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulScriptType
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import com.tsungmn.handadeulbible.ui.theme.VerseHighlightColor
import com.tsungmn.handadeulbible.ui.theme.rememberHandadeulScriptureFontFamily
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_bookmark
import handadeul_bible.shared.generated.resources.ic_check_small
import handadeul_bible.shared.generated.resources.ic_edit
import handadeul_bible.shared.generated.resources.ic_mic
import handadeul_bible.shared.generated.resources.ic_visibility
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * 말씀 블럭 선택 상태 (Figma: 말씀 블럭)
 */
enum class VerseSelectionMode {
    None,
    Unselected,
    Selected,
}

/**
 * 한다들성경 말씀 블럭 (Figma: 말씀 블럭 6상태 + 다국어 병렬 + 확장 슬롯)
 *
 * - UI 절 번호: Pretendard (25dp 고정 폭)
 * - 성경 본문(1차·2차 병렬): Noto Serif 전용 (scriptType별 한글/라틴·키릴/CJK 폴백)
 * - 확장 슬롯:
 *   - hasVisualMedia: Phase 7 성막·성전 등 3D/도면 시각화 구절 배지
 *   - relatedSermonCount: 성경 ↔ 설교 양방향 연결 배지
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun VerseBlock(
    verseNumber: Int,
    primaryText: String,
    modifier: Modifier = Modifier,
    secondaryText: String? = null,
    primaryScriptType: HandadeulScriptType = HandadeulScriptType.HANGUL,
    secondaryScriptType: HandadeulScriptType = HandadeulScriptType.LATIN_CYRILLIC,
    selectionMode: VerseSelectionMode = VerseSelectionMode.None,
    isBookmarked: Boolean = false,
    isHighlighted: Boolean = false,
    highlightColorKey: String? = null,
    memoCount: Int = 0,
    memoGroupPosition: VerseGroupPosition = VerseGroupPosition.None,
    hasVisualMedia: Boolean = false,
    relatedSermonCount: Int = 0,
    fontScaleMultiplier: Float = 1f,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    onVisualMediaClick: (() -> Unit)? = null,
    onRelatedSermonClick: (() -> Unit)? = null,
    onMemoClick: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val scriptureTypography = HandadeulTheme.scriptureTypography
    val primaryFontFamily = rememberHandadeulScriptureFontFamily(primaryScriptType)
    val secondaryFontFamily = rememberHandadeulScriptureFontFamily(secondaryScriptType)

    val effectiveHighlightKey = highlightColorKey ?: if (isHighlighted) VerseHighlightColor.YELLOW.key else null
    val highlightColors = extendedColors.highlightFor(effectiveHighlightKey)

    val containerColor by animateColorAsState(
        targetValue = when {
            highlightColors != null -> highlightColors.container
            selectionMode == VerseSelectionMode.Selected -> extendedColors.selectedSurface
            isBookmarked -> colorScheme.surface
            else -> colorScheme.background
        },
        animationSpec = HandadeulMotion.colorSpec(),
        label = "verseContainerColor",
    )
    val primaryTextColor by animateColorAsState(
        targetValue = highlightColors?.content ?: colorScheme.onSurface,
        animationSpec = HandadeulMotion.colorSpec(),
        label = "versePrimaryTextColor",
    )
    val secondaryTextColor by animateColorAsState(
        targetValue = if (highlightColors != null) {
            highlightColors.content.copy(alpha = 0.85f)
        } else {
            colorScheme.onSurfaceVariant
        },
        animationSpec = HandadeulMotion.colorSpec(),
        label = "verseSecondaryTextColor",
    )
    val border = if (selectionMode == VerseSelectionMode.Selected) {
        BorderStroke(HandadeulBorders.selectedWidth, colorScheme.primary)
    } else {
        null
    }

    val safeScale = fontScaleMultiplier.coerceIn(0.8f, 1.8f)
    val primaryStyle = scriptureTypography.scriptureBody.copy(
        fontFamily = primaryFontFamily,
        fontSize = scriptureTypography.scriptureBody.fontSize * safeScale,
        lineHeight = scriptureTypography.scriptureBody.lineHeight * safeScale,
    )
    val secondaryStyle = scriptureTypography.scriptureSecondary.copy(
        fontFamily = secondaryFontFamily,
        fontSize = scriptureTypography.scriptureSecondary.fontSize * safeScale,
        lineHeight = scriptureTypography.scriptureSecondary.lineHeight * safeScale,
    )

    val hasFooterBadges = memoCount > 0 || hasVisualMedia || relatedSermonCount > 0

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HandadeulRadii.md))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .semantics {
                if (selectionMode != VerseSelectionMode.None) {
                    selected = selectionMode == VerseSelectionMode.Selected
                }
            },
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = containerColor,
        border = border,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(
                    horizontal = HandadeulSpacing.sm,
                    vertical = HandadeulSpacing.sm,
                ),
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            verticalAlignment = Alignment.Top,
        ) {
            if (memoGroupPosition != VerseGroupPosition.None) {
                Box(
                    modifier = Modifier
                        .width(HandadeulSizes.verseGroupBarWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(HandadeulRadii.xs))
                        .background(colorScheme.primary.copy(alpha = 0.7f)),
                )
            }

            // 절 번호 (Pretendard, 25dp 정렬)
            Column(
                modifier = Modifier.width(HandadeulSizes.verseNumberWidth),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
            ) {
                Text(
                    text = verseNumber.toString(),
                    style = scriptureTypography.verseNumber,
                    color = secondaryTextColor,
                )
                AnimatedVisibility(
                    visible = isBookmarked,
                    enter = scaleIn(
                        animationSpec = HandadeulMotion.SpringSnappy,
                    ) + fadeIn(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationFast,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    ),
                    exit = scaleOut(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationInstant,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    ) + fadeOut(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationInstant,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    ),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_bookmark),
                        contentDescription = "북마크됨",
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                        tint = colorScheme.primary,
                    )
                }
            }

            // 본문 + 보조 역본 + 확장 배지
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            ) {
                Text(
                    text = primaryText,
                    style = primaryStyle,
                    color = primaryTextColor,
                )
                if (!secondaryText.isNullOrBlank()) {
                    Text(
                        text = secondaryText,
                        style = secondaryStyle,
                        color = secondaryTextColor,
                    )
                }

                if (hasFooterBadges) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    ) {
                        if (memoCount > 0) {
                            VerseMetaBadge(
                                iconRes = Res.drawable.ic_edit,
                                label = "메모 $memoCount",
                                onClick = onMemoClick,
                            )
                        }
                        if (relatedSermonCount > 0) {
                            VerseMetaBadge(
                                iconRes = Res.drawable.ic_mic,
                                label = "설교 $relatedSermonCount",
                                onClick = onRelatedSermonClick,
                            )
                        }
                        if (hasVisualMedia) {
                            VerseMetaBadge(
                                iconRes = Res.drawable.ic_visibility,
                                label = "3D 보기",
                                emphasize = true,
                                onClick = onVisualMediaClick,
                            )
                        }
                    }
                }
            }

            // 선택 모드 체크 원 (부드러운 색 채움 + 체크 팝 모션)
            if (selectionMode != VerseSelectionMode.None) {
                val isSelected = selectionMode == VerseSelectionMode.Selected
                val circleFill by animateColorAsState(
                    targetValue = if (isSelected) colorScheme.primary else colorScheme.surface.copy(alpha = 0f),
                    animationSpec = HandadeulMotion.colorSpec(),
                    label = "verseCheckFill",
                )
                Box(
                    modifier = Modifier
                        .padding(top = HandadeulSpacing.xxs, start = HandadeulSpacing.xs)
                        .size(HandadeulSizes.selectionBadgeSize)
                        .clip(CircleShape)
                        .background(circleFill)
                        .then(
                            if (!isSelected) {
                                Modifier.border(
                                    width = HandadeulBorders.selectionCircleWidth,
                                    color = colorScheme.outline,
                                    shape = CircleShape,
                                )
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isSelected,
                        enter = scaleIn(
                            animationSpec = HandadeulMotion.SpringSnappy,
                        ) + fadeIn(
                            animationSpec = tween(
                                durationMillis = HandadeulMotion.DurationInstant,
                                easing = HandadeulMotion.EaseOutStrong,
                            ),
                        ),
                        exit = scaleOut(
                            animationSpec = tween(
                                durationMillis = HandadeulMotion.DurationInstant,
                                easing = HandadeulMotion.EaseOutStrong,
                            ),
                        ) + fadeOut(
                            animationSpec = tween(
                                durationMillis = HandadeulMotion.DurationInstant,
                                easing = HandadeulMotion.EaseOutStrong,
                            ),
                        ),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_check_small),
                            contentDescription = "선택됨",
                            modifier = Modifier.size(HandadeulSizes.iconInline),
                            tint = colorScheme.onPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerseMetaBadge(
    iconRes: DrawableResource,
    label: String,
    emphasize: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val contentColor = if (emphasize) colorScheme.primary else colorScheme.onSurfaceVariant
    val bgColor = if (emphasize) colorScheme.primaryContainer else HandadeulTheme.colors.surfaceSubtle

    if (onClick != null) {
        CompositionLocalProvider(
            LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
        ) {
            Surface(
                onClick = onClick,
                shape = HandadeulRadii.Chip,
                color = bgColor,
                contentColor = contentColor,
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
                modifier = Modifier
                    .defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight)
                    .semantics { role = Role.Button },
            ) {
                VerseMetaBadgeContent(iconRes = iconRes, label = label, contentColor = contentColor)
            }
        }
    } else {
        Surface(
            shape = HandadeulRadii.Chip,
            color = bgColor,
            contentColor = contentColor,
            tonalElevation = HandadeulElevation.flat,
            shadowElevation = HandadeulElevation.flat,
            modifier = Modifier.defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight),
        ) {
            VerseMetaBadgeContent(iconRes = iconRes, label = label, contentColor = contentColor)
        }
    }
}

@Composable
private fun VerseMetaBadgeContent(
    iconRes: DrawableResource,
    label: String,
    contentColor: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier.padding(
            horizontal = HandadeulSpacing.sm,
            vertical = HandadeulSpacing.xxs,
        ),
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(HandadeulSizes.iconInline),
            tint = contentColor,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
        )
    }
}

@Preview
@Composable
private fun VerseBlockLightPreview() {
    HandadeulTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                VerseBlock(
                    verseNumber = 1,
                    primaryText = "태초에 하나님이 천지를 창조하시니라",
                    secondaryText = "Эхэнд Бурхан тэнгэр ба газрыг бүтээжээ.",
                    isBookmarked = true,
                    relatedSermonCount = 2,
                )
                VerseBlock(
                    verseNumber = 2,
                    primaryText = "땅이 혼돈하고 공허하며 흑암이 깊음 위에 있고 하나님의 영은 수면 위에 운행하시니라",
                    secondaryText = "Газар нь хэлбэржээгүй, хоосон төдийгүй оёоргүй гүний гадаргууд харанхуй бүрхэж байлаа.",
                    highlightColorKey = VerseHighlightColor.YELLOW.key,
                    selectionMode = VerseSelectionMode.Selected,
                    memoCount = 1,
                    memoGroupPosition = VerseGroupPosition.Start,
                )
                VerseBlock(
                    verseNumber = 3,
                    primaryText = "하나님이 이르시되 빛이 있으라 하시니 빛이 있었고",
                    highlightColorKey = VerseHighlightColor.MINT.key,
                    memoCount = 1,
                    memoGroupPosition = VerseGroupPosition.End,
                )
                VerseBlock(
                    verseNumber = 10,
                    primaryText = "그들은 조각목으로 궤를 짜되 길이는 두 규빗 반, 너비는 한 규빗 반, 높이는 한 규빗 반이 되게 하고",
                    hasVisualMedia = true,
                    selectionMode = VerseSelectionMode.Unselected,
                    onVisualMediaClick = {},
                )
            }
        }
    }
}

@Preview
@Composable
private fun VerseBlockDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                VerseBlock(
                    verseNumber = 1,
                    primaryText = "태초에 하나님이 천지를 창조하시니라",
                    secondaryText = "Эхэнд Бурхан тэнгэр ба газрыг бүтээжээ.",
                    isBookmarked = true,
                    isHighlighted = true,
                    fontScaleMultiplier = 1.15f,
                )
                VerseBlock(
                    verseNumber = 10,
                    primaryText = "그들은 조각목으로 궤를 짜되 길이는 두 규빗 반, 너비는 한 규빗 반, 높이는 한 규빗 반이 되게 하고",
                    hasVisualMedia = true,
                    relatedSermonCount = 1,
                    onVisualMediaClick = {},
                )
            }
        }
    }
}

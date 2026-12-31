package com.tsungmn.handadeulbible.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulMotion
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import com.tsungmn.handadeulbible.ui.theme.handadeulPressScale

/**
 * 통독 방식 / 프리셋 선택 카드 (Figma: 통독 방식 카드)
 */
@Composable
fun ReadingPlanCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    enabled: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    val interactionSource = remember { MutableInteractionSource() }
    val containerColor by animateColorAsState(
        targetValue = if (selected) extendedColors.selectedSurface else colorScheme.surface,
        animationSpec = HandadeulMotion.colorSpec(),
        label = "readingPlanCardContainer",
    )
    val border = if (selected) {
        BorderStroke(HandadeulBorders.selectedWidth, colorScheme.primary)
    } else {
        BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant)
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(HandadeulRadii.lg),
        color = containerColor,
        contentColor = colorScheme.onSurface,
        border = border,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
        interactionSource = interactionSource,
        modifier = modifier
            .handadeulPressScale(
                interactionSource = interactionSource,
                enabled = enabled,
                targetScale = HandadeulMotion.PressScaleSubtle,
            )
            .fillMaxWidth()
            .defaultMinSize(minHeight = HandadeulSizes.readingPlanCardMinHeight)
            .semantics {
                this.selected = selected
                this.role = Role.RadioButton
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = HandadeulSpacing.xl,
                    vertical = HandadeulSpacing.lg,
                ),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                    color = if (enabled) colorScheme.onSurface else extendedColors.textInactive,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (badgeText != null) {
                    Surface(
                        shape = HandadeulRadii.Chip,
                        color = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(
                                horizontal = HandadeulSpacing.sm,
                                vertical = HandadeulSpacing.xxs,
                            ),
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Light),
                color = if (enabled) colorScheme.onSurfaceVariant else extendedColors.textInactive,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 단계별 진행 상태바 (Figma: 5단계 상태바 — 3단계 커스텀 통독 마법사 등 임의 totalSteps 지원)
 */
@Composable
fun FiveStepProgressBar(
    currentStep: Int,
    modifier: Modifier = Modifier,
    totalSteps: Int = 5,
) {
    val safeTotal = totalSteps.coerceAtLeast(1)
    val clampedStep = currentStep.coerceIn(0, safeTotal)
    val targetProgress = clampedStep.toFloat() / safeTotal.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(
            durationMillis = HandadeulMotion.DurationStandard,
            easing = HandadeulMotion.EaseOutStrong,
        ),
        label = "stepProgressFill",
    )
    val trackColor = HandadeulTheme.colors.progressTrack
    val fillColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(HandadeulSizes.progressBarHeight)
            .clip(HandadeulRadii.ProgressTrack)
            .drawBehind {
                drawRect(color = trackColor)
                val fillWidth = size.width * animatedProgress.coerceIn(0f, 1f)
                if (fillWidth > 0f) {
                    drawRect(
                        color = fillColor,
                        size = Size(width = fillWidth, height = size.height),
                    )
                }
            }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = clampedStep.toFloat(),
                    range = 0f..safeTotal.toFloat(),
                    steps = (safeTotal - 1).coerceAtLeast(0),
                )
            },
    )
}

@Preview
@Composable
private fun ReadingPlanCardLightPreview() {
    HandadeulTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
            ) {
                FiveStepProgressBar(currentStep = 2, totalSteps = 3)
                ReadingPlanCard(
                    title = "1년 1독",
                    subtitle = "하루 약 3~4장씩 성경 전체를 완독해요",
                    badgeText = "추천",
                    selected = true,
                    onClick = {},
                )
                ReadingPlanCard(
                    title = "신약 90일 집중",
                    subtitle = "복음서부터 요한계시록까지 가볍게 시작해요",
                    selected = false,
                    onClick = {},
                )
            }
        }
    }
}

@Preview
@Composable
private fun ReadingPlanCardDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
            ) {
                FiveStepProgressBar(currentStep = 4, totalSteps = 5)
                ReadingPlanCard(
                    title = "Шинэ Гэрээ 90 хоног",
                    subtitle = "Өдөрт дунджаар 3 бүлэг уншина",
                    selected = true,
                    onClick = {},
                )
            }
        }
    }
}

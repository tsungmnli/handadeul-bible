package com.tsungmn.handadeulbible.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_close
import handadeul_bible.shared.generated.resources.ic_mic
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * 한다들성경 로딩 스켈레톤 카드 (Loading 상태)
 * - 화려한 그라데이션 시머 대신 차분한 단색 알파 펄스만 사용
 * - 실제 카드와 동일한 라운딩·패딩·높이를 유지하여 레이아웃 점프를 방지
 */
@Composable
fun HandadeulSkeletonCard(
    modifier: Modifier = Modifier,
    height: Dp = HandadeulSizes.skeletonCardDefault,
    shape: Shape = RoundedCornerShape(HandadeulRadii.md),
    contentPadding: Dp = HandadeulSpacing.lg,
    content: (@Composable ColumnScope.(pulseAlpha: Float) -> Unit)? = null,
) {
    val transition = rememberInfiniteTransition(label = "skeletonPulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeletonPulseAlpha",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (content == null) Modifier.height(height) else Modifier),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = HandadeulBorders.defaultWidth,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        if (content != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                content(pulseAlpha)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                HandadeulSkeletonLine(
                    pulseAlpha = pulseAlpha,
                    widthFraction = 0.45f,
                    height = HandadeulSizes.skeletonLineTitle,
                )
                HandadeulSkeletonLine(pulseAlpha = pulseAlpha, widthFraction = 0.92f)
                HandadeulSkeletonLine(pulseAlpha = pulseAlpha, widthFraction = 0.68f)
            }
        }
    }
}

@Composable
fun HandadeulSkeletonLine(
    pulseAlpha: Float,
    modifier: Modifier = Modifier,
    widthFraction: Float = 1f,
    height: Dp = HandadeulSizes.skeletonLineBody,
) {
    Box(
        modifier = modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .clip(RoundedCornerShape(HandadeulRadii.sm))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = pulseAlpha)),
    )
}

/**
 * 한다들성경 빈 상태 컴포넌트 (Empty 상태)
 * - Figma 기준("녹음 파일이 없습니다", "설정한 통독 목표가 아직 없어요")의 차분한 안내 톤 유지
 */
@Composable
fun HandadeulEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    iconRes: DrawableResource? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val extendedColors = HandadeulTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = HandadeulSpacing.lg,
                vertical = HandadeulSpacing.xl,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(HandadeulSizes.iconHero),
                tint = extendedColors.textMuted,
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (description != null) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = extendedColors.textMuted,
                textAlign = TextAlign.Center,
            )
        }
        if (actionText != null && onActionClick != null) {
            HandadeulButton(
                text = actionText,
                onClick = onActionClick,
                variant = HandadeulButtonVariant.Confirm,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HandadeulSpacing.sm),
            )
        }
    }
}

/**
 * 한다들성경 오류 상태 컴포넌트 (Error 상태)
 * - 화면 전체를 붉은색으로 채우지 않고, surface 카드 내부의 아이콘과 재시도 액션으로 차분하게 안내
 */
@Composable
fun HandadeulErrorState(
    title: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    retryText: String = "다시 시도",
    iconRes: DrawableResource = Res.drawable.ic_close,
) {
    val extendedColors = HandadeulTheme.colors

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HandadeulRadii.lg),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = HandadeulBorders.defaultWidth,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HandadeulSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(HandadeulSizes.iconChrome),
                tint = extendedColors.recordingAccent,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textMuted,
                    textAlign = TextAlign.Center,
                )
            }
            HandadeulButton(
                text = retryText,
                onClick = onRetry,
                variant = HandadeulButtonVariant.Default,
                compactShape = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HandadeulSpacing.xs),
            )
        }
    }
}

@Preview
@Composable
private fun HandadeulStateViewsLightPreview() {
    HandadeulTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
            ) {
                HandadeulSkeletonCard()
                HandadeulEmptyState(
                    iconRes = Res.drawable.ic_mic,
                    title = "녹음 파일이 없습니다",
                    description = "예배 말씀을 바로 녹음하고 본문과 함께 정리해보세요.",
                    actionText = "첫 녹음 시작하기",
                    onActionClick = {},
                )
                HandadeulErrorState(
                    title = "본문을 불러오지 못했어요",
                    description = "오프라인 역본 데이터를 확인한 뒤 다시 시도해주세요.",
                    onRetry = {},
                )
            }
        }
    }
}

@Preview
@Composable
private fun HandadeulStateViewsDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
            ) {
                HandadeulSkeletonCard()
                HandadeulEmptyState(
                    iconRes = Res.drawable.ic_mic,
                    title = "Бичлэг одоогоор алга байна",
                    description = "Номлолын бичлэгийг эхлүүлж, ишлэлтэй хамт хадгалаарай.",
                )
                HandadeulErrorState(
                    title = "Өгөгдлийг ачаалж чадсангүй",
                    description = "Дахин оролдоно уу.",
                    retryText = "Дахин оролдох",
                    onRetry = {},
                )
            }
        }
    }
}

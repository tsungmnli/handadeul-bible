package com.tsungmn.handadeulbible.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_bookmark
import handadeul_bible.shared.generated.resources.ic_ink_highlighter
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * 한다들성경 토스트 / 스낵바(실행 취소 액션 포함) 공통 데이터
 */
@Immutable
data class HandadeulToastData(
    val message: String,
    val iconRes: DrawableResource? = null,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

/**
 * 차분하고 즉각적인 피드백 토스트/스낵바 호스트
 * - 진입: 아래에서 가볍게 떠오르며 fade + 미세 scale(0.94 -> 1.0)
 * - 퇴장: 직전 데이터를 유지한 채 자연스럽게 내려가며 fadeOut
 */
@Composable
fun HandadeulToastHost(
    toast: HandadeulToastData?,
    modifier: Modifier = Modifier,
) {
    var lastToast by remember { mutableStateOf<HandadeulToastData?>(null) }
    if (toast != null) {
        lastToast = toast
    }

    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically(animationSpec = tween(durationMillis = 200)) { it / 2 } +
            fadeIn(animationSpec = tween(durationMillis = 180)) +
            scaleIn(animationSpec = tween(durationMillis = 200), initialScale = 0.94f),
        exit = slideOutVertically(animationSpec = tween(durationMillis = 160)) { it / 2 } +
            fadeOut(animationSpec = tween(durationMillis = 150)) +
            scaleOut(animationSpec = tween(durationMillis = 160), targetScale = 0.96f),
        modifier = modifier,
    ) {
        val displayed = lastToast ?: return@AnimatedVisibility
        Surface(
            shape = HandadeulRadii.Chip,
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            tonalElevation = HandadeulElevation.flat,
            shadowElevation = HandadeulElevation.floatingDock,
        ) {
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
                    .padding(
                        start = HandadeulSpacing.md,
                        end = if (displayed.actionLabel != null && displayed.onAction != null) {
                            HandadeulSpacing.xs
                        } else {
                            HandadeulSpacing.md
                        },
                        top = HandadeulSpacing.xs,
                        bottom = HandadeulSpacing.xs,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                if (displayed.iconRes != null) {
                    Icon(
                        painter = painterResource(displayed.iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                        tint = MaterialTheme.colorScheme.inverseOnSurface,
                    )
                }
                Text(
                    text = displayed.message,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (displayed.actionLabel != null && displayed.onAction != null) {
                    Surface(
                        onClick = displayed.onAction,
                        shape = HandadeulRadii.Chip,
                        color = MaterialTheme.colorScheme.inverseSurface,
                        contentColor = MaterialTheme.colorScheme.inversePrimary,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                    ) {
                        Text(
                            text = displayed.actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.inversePrimary,
                            modifier = Modifier.padding(
                                horizontal = HandadeulSpacing.sm,
                                vertical = HandadeulSpacing.xs,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun HandadeulToastHostLightPreview() {
    HandadeulTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                HandadeulToastHost(
                    toast = HandadeulToastData(
                        message = "하이라이트 색상을 적용했어요.",
                        iconRes = Res.drawable.ic_ink_highlighter,
                        actionLabel = "실행 취소",
                        onAction = {},
                    ),
                )
                HandadeulToastHost(
                    toast = HandadeulToastData(
                        message = "북마크에 추가했어요.",
                        iconRes = Res.drawable.ic_bookmark,
                    ),
                )
            }
        }
    }
}

@Preview
@Composable
private fun HandadeulToastHostDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                HandadeulToastHost(
                    toast = HandadeulToastData(
                        message = "북마크에 추가했어요.",
                        iconRes = Res.drawable.ic_bookmark,
                        actionLabel = "실행 취소",
                        onAction = {},
                    ),
                )
            }
        }
    }
}

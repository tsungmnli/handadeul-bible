package com.tsungmn.handadeulbible.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_close
import handadeul_bible.shared.generated.resources.ic_dark_mode
import handadeul_bible.shared.generated.resources.ic_music_note
import handadeul_bible.shared.generated.resources.ic_pause
import handadeul_bible.shared.generated.resources.ic_play_arrow
import org.jetbrains.compose.resources.painterResource

/**
 * 전역 미니 플레이어 현재 표시 높이 (하단 4탭 화면의 FAB·리스트 여백 자동 조정용)
 */
val LocalMiniPlayerInset = compositionLocalOf { HandadeulElevation.flat }

/**
 * 전역 미니 플레이어 슬롯 (HandadeulBottomBar 바로 위 배치, Phase 6 연동)
 * - 성경 읽기 중 화면을 이동해도 끊기지 않는 오디오 제어 바
 */
@Composable
fun GlobalMiniPlayer(
    visible: Boolean,
    title: String,
    subtitle: String,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    supportsLyricMode: Boolean = false,
    isWithLyrics: Boolean = true,
    onToggleLyricMode: (() -> Unit)? = null,
    applyNavigationBarPadding: Boolean = false,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = tween(
                durationMillis = HandadeulMotion.DurationStandard,
                easing = HandadeulMotion.EaseOutStrong,
            ),
        ) { it } + fadeIn(
            animationSpec = tween(
                durationMillis = HandadeulMotion.DurationFast,
                easing = HandadeulMotion.EaseOutStrong,
            ),
        ),
        exit = slideOutVertically(
            animationSpec = tween(
                durationMillis = HandadeulMotion.DurationFast,
                easing = HandadeulMotion.EaseOutStrong,
            ),
        ) { it } + fadeOut(
            animationSpec = tween(
                durationMillis = HandadeulMotion.DurationInstant,
                easing = HandadeulMotion.EaseOutStrong,
            ),
        ),
        modifier = modifier,
    ) {
        val colorScheme = MaterialTheme.colorScheme

        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = HandadeulBorders.defaultWidth,
                color = colorScheme.outlineVariant,
            )
            Surface(
                color = colorScheme.surface,
                contentColor = colorScheme.onSurface,
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .let { if (applyNavigationBarPadding) it.navigationBarsPadding() else it }
                        .horizontalSafeDrawingPadding()
                        .defaultMinSize(minHeight = HandadeulSizes.miniPlayerHeight)
                        .clickable(role = Role.Button, onClick = onOpenPlayer)
                        .padding(
                            start = HandadeulSpacing.md,
                            end = HandadeulSpacing.xs,
                            top = HandadeulSpacing.xs,
                            bottom = HandadeulSpacing.xs,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_music_note),
                        contentDescription = null,
                        modifier = Modifier.size(HandadeulSizes.iconDefault),
                        tint = colorScheme.primary,
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = HandadeulSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = HandadeulTheme.colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (supportsLyricMode && onToggleLyricMode != null) {
                        ClipChip(
                            text = if (isWithLyrics) "가사" else "멜로디",
                            selected = isWithLyrics,
                            onClick = onToggleLyricMode,
                        )
                    }

                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isPlaying) Res.drawable.ic_pause else Res.drawable.ic_play_arrow,
                            ),
                            contentDescription = if (isPlaying) "일시정지" else "재생",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = colorScheme.onSurface,
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_close),
                            contentDescription = "플레이어 닫기",
                            modifier = Modifier.size(HandadeulSizes.iconInline),
                            tint = HandadeulTheme.colors.textMuted,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 예배 모드 원탭 토글 (어두운 예배당: 화면 꺼짐 방지 + 다크 톤 강제 + 본문 글자 1단계 확대)
 * - Surface(onClick)을 직접 사용해 48dp 최소 터치 영역을 보장하면서도
 *   클릭 리플이 둥근 필 영역 바깥으로 넘치지 않도록 클리핑합니다.
 */
@Composable
fun WorshipModeToggle(
    isWorshipMode: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "예배 모드",
) {
    val colorScheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val containerColor by animateColorAsState(
        targetValue = if (isWorshipMode) colorScheme.primary else colorScheme.surface,
        animationSpec = HandadeulMotion.colorSpec(),
        label = "worshipToggleContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isWorshipMode) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
        animationSpec = HandadeulMotion.colorSpec(),
        label = "worshipToggleContent",
    )
    val border = if (!isWorshipMode) {
        BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant)
    } else {
        null
    }

    Surface(
        onClick = onToggle,
        shape = HandadeulRadii.Chip,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
        interactionSource = interactionSource,
        modifier = modifier
            .handadeulPressScale(interactionSource = interactionSource)
            .semantics {
                selected = isWorshipMode
                role = Role.Switch
            },
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = HandadeulSpacing.sm,
                vertical = HandadeulSpacing.xs,
            ),
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_dark_mode),
                contentDescription = if (isWorshipMode) "예배 모드 켜짐" else "예배 모드 꺼짐",
                modifier = Modifier.size(HandadeulSizes.iconInline),
                tint = contentColor,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview
@Composable
private fun GlobalMiniPlayerLightPreview() {
    HandadeulTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md)) {
                Box(modifier = Modifier.padding(HandadeulSpacing.md)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                        WorshipModeToggle(isWorshipMode = false, onToggle = {})
                        WorshipModeToggle(isWorshipMode = true, onToggle = {})
                    }
                }
                GlobalMiniPlayer(
                    visible = true,
                    title = "115장 기쁘다 구주 오셨네",
                    subtitle = "새찬송가 · 오디오 재생 중",
                    isPlaying = true,
                    supportsLyricMode = true,
                    isWithLyrics = true,
                    onToggleLyricMode = {},
                    onTogglePlayPause = {},
                    onClose = {},
                    onOpenPlayer = {},
                )
            }
        }
    }
}

@Preview
@Composable
private fun GlobalMiniPlayerDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            GlobalMiniPlayer(
                visible = true,
                title = "Эхлэл 1-р бүлэг (창세기 1장)",
                subtitle = "성경 오디오",
                isPlaying = false,
                onTogglePlayPause = {},
                onClose = {},
                onOpenPlayer = {},
            )
        }
    }
}

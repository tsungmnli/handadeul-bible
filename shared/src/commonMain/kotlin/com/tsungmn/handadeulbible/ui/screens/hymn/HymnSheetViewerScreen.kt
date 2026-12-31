package com.tsungmn.handadeulbible.ui.screens.hymn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_chevron_backward
import handadeul_bible.shared.generated.resources.ic_chevron_forward
import handadeul_bible.shared.generated.resources.ic_pause
import handadeul_bible.shared.generated.resources.ic_play_arrow
import org.jetbrains.compose.resources.painterResource

/**
 * Phase 6.2 전체화면 악보 뷰어 (Depth-1)
 * - 핀치 줌(1x ~ 3.5x) + 더블 탭 확대/초기화 + 드래그 패닝
 * - 다크 모드에서 원탭 `다크 악보 ↔ 종이 악보` 전환 지원
 */
@Composable
fun HymnSheetViewerScreen(
    uiState: HymnUiState,
    isDarkTheme: Boolean,
    onToggleDarkSheetStyle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenLyrics: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val hymn = uiState.currentHymn
    var scale by remember(hymn?.id) { mutableFloatStateOf(1f) }
    var offset by remember(hymn?.id) { mutableStateOf(Offset.Zero) }

    PlatformBackHandler(enabled = true) { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .navigationBarsPadding(),
    ) {
        HandadeulTopBar(
            title = hymn?.let { "${it.formattedNumber} ${it.title}" } ?: "악보",
            onNavigateBack = onNavigateBack,
            actions = {
                if (isDarkTheme) {
                    ClipChip(
                        text = uiState.darkSheetStyle.label,
                        selected = uiState.darkSheetStyle == com.tsungmn.handadeulbible.domain.model.HymnSheetDarkStyle.WARM_PAPER,
                        onClick = onToggleDarkSheetStyle,
                    )
                }
            },
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .pointerInput(hymn?.id) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.2f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.0f
                            }
                        },
                    )
                }
                .pointerInput(hymn?.id) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 3.5f)
                        scale = nextScale
                        offset = if (nextScale <= 1.01f) {
                            Offset.Zero
                        } else {
                            offset + pan
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (hymn != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState(), enabled = scale <= 1.01f)
                        .horizontalSafeDrawingPadding()
                        .padding(
                            horizontal = HandadeulSpacing.screenHorizontal,
                            vertical = HandadeulSpacing.md,
                        ),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    HymnSheetPreviewCard(
                        hymn = hymn,
                        isDarkTheme = isDarkTheme,
                        darkSheetStyle = uiState.darkSheetStyle,
                        compact = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y,
                            ),
                    )
                }
            }
        }

        // 하단 컴팩트 컨트롤 스트립
        HorizontalDivider(
            thickness = HandadeulBorders.defaultWidth,
            color = colorScheme.outlineVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colorScheme.surface)
                .horizontalSafeDrawingPadding()
                .padding(
                    horizontal = HandadeulSpacing.screenHorizontal,
                    vertical = HandadeulSpacing.xs,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            ) {
                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_chevron_backward),
                        contentDescription = "이전 곡",
                        tint = colorScheme.onSurface,
                        modifier = Modifier.size(HandadeulSizes.iconDefault),
                    )
                }
                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = colorScheme.primaryContainer,
                    border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.primary.copy(alpha = 0.35f)),
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                    modifier = Modifier.size(HandadeulSizes.hymnMiniPlayButtonSize),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(
                                if (uiState.isPlaying) Res.drawable.ic_pause else Res.drawable.ic_play_arrow,
                            ),
                            contentDescription = if (uiState.isPlaying) "일시정지" else "재생",
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                        )
                    }
                }
                IconButton(
                    onClick = onNext,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_chevron_forward),
                        contentDescription = "다음 곡",
                        tint = colorScheme.onSurface,
                        modifier = Modifier.size(HandadeulSizes.iconDefault),
                    )
                }
            }
            ClipChip(
                text = "가사 보기",
                selected = false,
                onClick = onOpenLyrics,
            )
        }
    }
}

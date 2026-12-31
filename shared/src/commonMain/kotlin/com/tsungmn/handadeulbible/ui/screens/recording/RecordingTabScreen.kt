package com.tsungmn.handadeulbible.ui.screens.recording

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.core.audio.RecorderState
import com.tsungmn.handadeulbible.core.audio.RecordingSessionSnapshot
import com.tsungmn.handadeulbible.domain.model.SermonPassageRef
import com.tsungmn.handadeulbible.domain.model.SermonRecordingItem
import com.tsungmn.handadeulbible.domain.model.WorshipType
import com.tsungmn.handadeulbible.domain.model.formatDurationMs
import com.tsungmn.handadeulbible.ui.components.AdaptiveContentContainer
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulErrorState
import com.tsungmn.handadeulbible.ui.components.HandadeulSkeletonCard
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.components.HandadeulToastData
import com.tsungmn.handadeulbible.ui.components.HandadeulToastHost
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.LocalBottomChromeInset
import com.tsungmn.handadeulbible.ui.components.LocalMiniPlayerInset
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import com.tsungmn.handadeulbible.ui.theme.handadeulPressScale
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_bookmark
import handadeul_bible.shared.generated.resources.ic_close
import handadeul_bible.shared.generated.resources.ic_graphic_eq
import handadeul_bible.shared.generated.resources.ic_mic
import handadeul_bible.shared.generated.resources.ic_search
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource

/**
 * 설교 녹음 아카이브 탭 화면 (Phase 4.2 & 4.3)
 * - 검색, 예배 종류별 필터(주일/수요/구역/새벽/기타)
 * - 녹음 중일 때 상단 라이브 복귀 배너
 * - 우측 하단 72dp 원형 마이크 FAB (1탭 즉시 녹음 시작)
 */
@Composable
fun RecordingTabScreen(
    uiState: RecordingListUiState,
    recorderSnapshot: RecordingSessionSnapshot,
    onSelectWorshipType: (WorshipType?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddCustomWorshipType: (String) -> WorshipType? = { null },
    onRemoveCustomWorshipType: (WorshipType) -> Unit = {},
    onStartRecording: () -> Unit,
    onOpenActiveRecording: () -> Unit,
    onOpenSermonDetail: (String) -> Unit,
    onClearSnackbar: () -> Unit = {},
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomChromeInset = LocalBottomChromeInset.current
    val miniPlayerInset = LocalMiniPlayerInset.current
    var isSearchVisible by remember { mutableStateOf(false) }

    val listSnackbarMessage = (uiState as? RecordingListUiState.Success)?.content?.snackbarMessage
    LaunchedEffect(listSnackbarMessage) {
        if (listSnackbarMessage != null) {
            delay(2000L)
            onClearSnackbar()
        }
    }

    val isRecordingLive = recorderSnapshot.state == RecorderState.RECORDING ||
        recorderSnapshot.state == RecorderState.PAUSED

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HandadeulTopBar(
                title = "녹음",
                actions = {
                    IconButton(
                        onClick = {
                            if (isSearchVisible) onSearchQueryChange("")
                            isSearchVisible = !isSearchVisible
                        },
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isSearchVisible) Res.drawable.ic_close else Res.drawable.ic_search,
                            ),
                            contentDescription = if (isSearchVisible) "검색 닫기" else "설교 검색",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = colorScheme.onBackground,
                        )
                    }
                },
            )

            // 백그라운드 녹음 진행 중 복귀 배너
            AnimatedVisibility(
                visible = isRecordingLive,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Surface(
                    onClick = onOpenActiveRecording,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalSafeDrawingPadding()
                        .padding(
                            horizontal = HandadeulSpacing.screenHorizontal,
                            vertical = HandadeulSpacing.xs,
                        ),
                    shape = RoundedCornerShape(HandadeulRadii.lg),
                    color = colorScheme.primaryContainer,
                    border = BorderStroke(
                        HandadeulBorders.defaultWidth,
                        colorScheme.primary.copy(alpha = 0.45f),
                    ),
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HandadeulSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(HandadeulSizes.recordingStatusDotSize)
                                .clip(CircleShape)
                                .background(
                                    if (recorderSnapshot.state == RecorderState.RECORDING) {
                                        extendedColors.recordingAccent
                                    } else {
                                        extendedColors.textMuted
                                    },
                                ),
                        )
                        Text(
                            text = if (recorderSnapshot.state == RecorderState.RECORDING) {
                                "설교 녹음 진행 중 · 탭하여 돌아가기"
                            } else {
                                "설교 녹음 일시정지됨 · 탭하여 돌아가기"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = formatDurationMs(recorderSnapshot.elapsedMs),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = colorScheme.primary,
                        )
                    }
                }
            }

            AdaptiveContentContainer(
                maxWidth = HandadeulSizes.dashboardMaxWidth,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .horizontalSafeDrawingPadding(),
            ) {
                when (uiState) {
                    is RecordingListUiState.Loading -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(HandadeulSpacing.screenHorizontal),
                            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                        ) {
                            repeat(3) { HandadeulSkeletonCard() }
                        }
                    }

                    is RecordingListUiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(HandadeulSpacing.screenHorizontal),
                        ) {
                            HandadeulErrorState(
                                title = "녹음 목록을 불러오지 못했어요",
                                description = uiState.message,
                                onRetry = onRetry,
                            )
                        }
                    }

                    is RecordingListUiState.Success -> {
                        val content = uiState.content

                        Column(modifier = Modifier.fillMaxSize()) {
                            AnimatedVisibility(visible = isSearchVisible) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = HandadeulSpacing.screenHorizontal,
                                            vertical = HandadeulSpacing.xs,
                                        ),
                                ) {
                                    HandadeulTextField(
                                        value = content.searchQuery,
                                        onValueChange = onSearchQueryChange,
                                        placeholder = "제목 · 설교자 · 본문 · 기도제목 검색",
                                        singleLine = true,
                                        compact = true,
                                    )
                                }
                            }

                            // 예배 종류 가로 슬라이드 필터 + 사용자 추가
                            WorshipTypeHorizontalRow(
                                types = content.availableWorshipTypes,
                                selected = content.selectedWorshipType,
                                includeAllOption = true,
                                onSelect = onSelectWorshipType,
                                onAddCustomType = onAddCustomWorshipType,
                                onRemoveCustomType = onRemoveCustomWorshipType,
                                contentPadding = PaddingValues(
                                    horizontal = HandadeulSpacing.screenHorizontal,
                                    vertical = HandadeulSpacing.xs,
                                ),
                            )

                            if (content.filteredSermons.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(
                                            start = HandadeulSpacing.screenHorizontal,
                                            end = HandadeulSpacing.screenHorizontal,
                                            bottom = bottomChromeInset + navBarBottom + HandadeulSpacing.xl + miniPlayerInset,
                                        ),
                                ) {
                                    HandadeulEmptyState(
                                        iconRes = Res.drawable.ic_mic,
                                        title = if (content.sermons.isEmpty()) {
                                            "녹음 파일이 없습니다"
                                        } else {
                                            "조건에 맞는 설교가 없어요"
                                        },
                                        description = if (content.sermons.isEmpty()) {
                                            "예배 중 빨간 마이크 버튼 1탭으로 바로 녹음을 시작하고, 본문과 기도제목을 정리해보세요."
                                        } else {
                                            "필터나 검색어를 변경해보세요."
                                        },
                                        actionText = if (content.sermons.isEmpty()) "지금 녹음 시작" else null,
                                        onActionClick = if (content.sermons.isEmpty()) onStartRecording else null,
                                    )
                                }
                            } else {
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                ) {
                                    val isWideGrid = maxWidth >= HandadeulSizes.adaptiveWideBreakpoint
                                    val sermonRows = remember(content.filteredSermons, isWideGrid) {
                                        if (isWideGrid) content.filteredSermons.chunked(2) else emptyList()
                                    }
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(
                                            start = HandadeulSpacing.screenHorizontal,
                                            end = HandadeulSpacing.screenHorizontal,
                                            top = HandadeulSpacing.sm,
                                            bottom = bottomChromeInset +
                                                HandadeulSizes.recordingMicFabSize +
                                                HandadeulSpacing.xl +
                                                navBarBottom +
                                                miniPlayerInset,
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                    ) {
                                        item(key = "sermon_count", contentType = "sermon_count") {
                                            Text(
                                                text = "총 ${content.filteredSermons.size}개",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = extendedColors.textMuted,
                                            )
                                        }
                                        if (isWideGrid) {
                                            items(
                                                items = sermonRows,
                                                key = { row -> "sermon_row_${row.first().id}" },
                                                contentType = { "sermon_grid_row" },
                                            ) { rowItems ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                                ) {
                                                    rowItems.forEach { sermon ->
                                                        SermonArchiveCard(
                                                            sermon = sermon,
                                                            onClick = { onOpenSermonDetail(sermon.id) },
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                    }
                                                    if (rowItems.size == 1) {
                                                        Spacer(modifier = Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        } else {
                                            items(
                                                items = content.filteredSermons,
                                                key = { it.id },
                                                contentType = { "sermon_card" },
                                            ) { sermon ->
                                                SermonArchiveCard(
                                                    sermon = sermon,
                                                    onClick = { onOpenSermonDetail(sermon.id) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 우측 하단 72dp 원형 마이크 FAB (1탭 즉시 녹음 시작 또는 진행 중 녹음 복귀)
        val fabInteractionSource = remember { MutableInteractionSource() }
        Surface(
            onClick = if (isRecordingLive) onOpenActiveRecording else onStartRecording,
            interactionSource = fabInteractionSource,
            shape = CircleShape,
            color = extendedColors.recordingAccent,
            contentColor = colorScheme.onError,
            tonalElevation = HandadeulElevation.flat,
            shadowElevation = HandadeulElevation.floatingDock,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .horizontalSafeDrawingPadding()
                .padding(
                    end = HandadeulSpacing.screenHorizontal,
                    bottom = bottomChromeInset + HandadeulSpacing.md + navBarBottom + miniPlayerInset,
                )
                .size(HandadeulSizes.recordingMicFabSize)
                .handadeulPressScale(fabInteractionSource),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(
                        if (isRecordingLive) Res.drawable.ic_graphic_eq else Res.drawable.ic_mic,
                    ),
                    contentDescription = if (isRecordingLive) "녹음 화면으로 돌아가기" else "설교 녹음 시작",
                    modifier = Modifier.size(HandadeulSizes.homeMicIconSize),
                    tint = colorScheme.onError,
                )
            }
        }

        HandadeulToastHost(
            toast = listSnackbarMessage?.let { HandadeulToastData(message = it) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = HandadeulSpacing.md,
                    end = HandadeulSpacing.md,
                    bottom = bottomChromeInset + navBarBottom + HandadeulSpacing.md + miniPlayerInset,
                ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SermonArchiveCard(
    sermon: SermonRecordingItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .handadeulPressScale(interactionSource),
        shape = RoundedCornerShape(HandadeulRadii.lg),
        color = colorScheme.surface,
        border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Column(
            modifier = Modifier.padding(HandadeulSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = HandadeulRadii.Chip,
                    color = colorScheme.primaryContainer,
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                ) {
                    Text(
                        text = sermon.worshipType.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(
                            horizontal = HandadeulSpacing.sm,
                            vertical = HandadeulSpacing.xxs,
                        ),
                    )
                }
                Text(
                    text = formatDurationMs(sermon.durationMs),
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = extendedColors.textMuted,
                )
            }

            Text(
                text = sermon.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                if (!sermon.speaker.isNullOrBlank()) {
                    Text(
                        text = sermon.speaker,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (sermon.timestampCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_bookmark),
                            contentDescription = null,
                            modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                            tint = colorScheme.primary,
                        )
                        Text(
                            text = "${sermon.timestampCount}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = colorScheme.primary,
                        )
                    }
                }
            }

            if (sermon.passages.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    sermon.passages.forEach { passage ->
                        Surface(
                            shape = HandadeulRadii.Chip,
                            color = extendedColors.surfaceSubtle,
                            tonalElevation = HandadeulElevation.flat,
                            shadowElevation = HandadeulElevation.flat,
                        ) {
                            Text(
                                text = passage.displayLabel.ifBlank { "${passage.chapter}장" },
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(
                                    horizontal = HandadeulSpacing.sm,
                                    vertical = HandadeulSpacing.xxs,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun RecordingTabLightPreview() {
    HandadeulTheme(darkTheme = false) {
        RecordingTabScreen(
            uiState = RecordingListUiState.Success(
                RecordingListContent(
                    sermons = sampleSermonList(),
                    filteredSermons = sampleSermonList(),
                ),
            ),
            recorderSnapshot = RecordingSessionSnapshot(),
            onSelectWorshipType = {},
            onSearchQueryChange = {},
            onStartRecording = {},
            onOpenActiveRecording = {},
            onOpenSermonDetail = {},
            onRetry = {},
        )
    }
}

@Preview
@Composable
private fun RecordingTabDarkLivePreview() {
    HandadeulTheme(darkTheme = true) {
        RecordingTabScreen(
            uiState = RecordingListUiState.Success(
                RecordingListContent(
                    sermons = sampleSermonList(),
                    filteredSermons = sampleSermonList(),
                ),
            ),
            recorderSnapshot = RecordingSessionSnapshot(
                state = RecorderState.RECORDING,
                elapsedMs = 754_000L,
            ),
            onSelectWorshipType = {},
            onSearchQueryChange = {},
            onStartRecording = {},
            onOpenActiveRecording = {},
            onOpenSermonDetail = {},
            onRetry = {},
        )
    }
}

private fun sampleSermonList() = listOf(
    SermonRecordingItem(
        id = "s1",
        title = "광야에서 길을 내시는 하나님",
        speaker = "김목사님",
        worshipType = WorshipType.SUNDAY,
        audioPath = "",
        durationMs = 2_412_000L,
        recordedAt = 100L,
        passages = listOf(
            SermonPassageRef("p1", "s1", 2, 25, 10, 11, displayLabel = "출애굽기 25:10~11"),
        ),
        timestampCount = 3,
    ),
    SermonRecordingItem(
        id = "s2",
        title = "지혜의 근본과 순종",
        speaker = "이목사님",
        worshipType = WorshipType.CELL,
        audioPath = "",
        durationMs = 1_120_000L,
        recordedAt = 90L,
        passages = listOf(
            SermonPassageRef("p2", "s2", 20, 16, 9, 9, displayLabel = "잠언 16:9"),
        ),
        timestampCount = 1,
    ),
)

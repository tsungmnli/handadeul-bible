package com.tsungmn.handadeulbible.ui.screens.recording

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.core.audio.RecorderState
import com.tsungmn.handadeulbible.core.audio.RecordingSessionSnapshot
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.domain.model.SermonTimestampItem
import com.tsungmn.handadeulbible.domain.model.WorshipType
import com.tsungmn.handadeulbible.domain.model.formatDurationMs
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulBottomSheet
import com.tsungmn.handadeulbible.ui.components.HandadeulErrorState
import com.tsungmn.handadeulbible.ui.components.HandadeulSheetActionRow
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.components.RecordingStatus
import com.tsungmn.handadeulbible.ui.components.SermonRecordingToolbar
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_bookmark
import handadeul_bible.shared.generated.resources.ic_close
import handadeul_bible.shared.generated.resources.ic_delete_forever
import handadeul_bible.shared.generated.resources.ic_keyboard_arrow_down
import handadeul_bible.shared.generated.resources.ic_save
import org.jetbrains.compose.resources.painterResource

/**
 * 실시간 설교 녹음 전체 페이지 (Phase 4.2)
 * - 백그라운드 최소화(`↓`) 시 녹음 유지하며 성경 탭 열람 가능
 * - 실시간 파형(Canvas) + 원탭 타임스탬프 북마크 + 한 줄 메모
 * - 취소 확인 시트 / 저장 폼 시트(설교자 최근 기록 자동완성 칩 + 예배 종류 선택)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ActiveRecordingScreen(
    recorderSnapshot: RecordingSessionSnapshot,
    draft: ActiveRecordingDraft,
    recentSpeakers: List<String>,
    availableWorshipTypes: List<WorshipType> = WorshipType.DEFAULTS,
    onAddCustomWorshipType: (String) -> WorshipType? = { null },
    onRemoveCustomWorshipType: (WorshipType) -> Unit = {},
    onMinimize: () -> Unit,
    onRequestPermissionAgain: () -> Unit,
    onTogglePauseResume: () -> Unit,
    onQuickNoteChange: (String) -> Unit,
    onAddTimestamp: (String?) -> Unit,
    onRemoveTimestamp: (String) -> Unit,
    onConfirmCancel: () -> Unit,
    onFinishAndSave: (title: String, speaker: String, worshipType: WorshipType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    var showCancelSheet by remember { mutableStateOf(false) }
    var showSaveSheet by remember { mutableStateOf(false) }
    var saveTitle by remember { mutableStateOf("") }
    var saveSpeaker by remember { mutableStateOf("") }
    var saveWorshipType by remember { mutableStateOf(WorshipType.SUNDAY) }

    val isRecording = recorderSnapshot.state == RecorderState.RECORDING
    val isPaused = recorderSnapshot.state == RecorderState.PAUSED
    val isPermissionIssue = draft.permissionDenied || recorderSnapshot.state == RecorderState.ERROR

    PlatformBackHandler(enabled = true) {
        when {
            showSaveSheet -> showSaveSheet = false
            showCancelSheet -> showCancelSheet = false
            else -> onMinimize()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // 상단 바: 최소화(백그라운드 녹음 유지) · 제목 · 취소
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(extendedColors.backgroundTinted)
                .statusBarsPadding()
                .horizontalSafeDrawingPadding()
                .padding(
                    horizontal = HandadeulSpacing.xs,
                    vertical = HandadeulSpacing.xs,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            IconButton(
                onClick = onMinimize,
                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_keyboard_arrow_down),
                    contentDescription = "백그라운드로 최소화",
                    modifier = Modifier.size(HandadeulSizes.iconChrome),
                    tint = colorScheme.onSurface,
                )
            }
            Text(
                text = "설교 녹음",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { showCancelSheet = true }) {
                Text(
                    text = "취소",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.error,
                )
            }
        }

        HorizontalDivider(
            thickness = HandadeulBorders.defaultWidth,
            color = extendedColors.divider,
        )

        if (isPermissionIssue) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalSafeDrawingPadding()
                    .padding(HandadeulSpacing.screenHorizontal),
            ) {
                HandadeulErrorState(
                    title = if (draft.permissionDenied) {
                        "마이크 권한이 필요합니다"
                    } else {
                        "녹음을 시작할 수 없어요"
                    },
                    description = recorderSnapshot.errorMessage
                        ?: "예배 설교를 녹음하려면 기기 설정에서 마이크 접근을 허용해주세요.",
                    onRetry = onRequestPermissionAgain,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .horizontalSafeDrawingPadding()
                    .padding(horizontal = HandadeulSpacing.screenHorizontal),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
            ) {
                // 상태 배지 + 대형 타이머 (tnum)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = HandadeulSpacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                ) {
                    Surface(
                        shape = HandadeulRadii.Pill,
                        color = if (isRecording) colorScheme.primaryContainer else extendedColors.surfaceSubtle,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = HandadeulSpacing.md,
                                vertical = HandadeulSpacing.xs,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(HandadeulSizes.recordingDotSize)
                                    .clip(CircleShape)
                                    .background(
                                        if (isRecording) extendedColors.recordingAccent else extendedColors.textMuted,
                                    ),
                            )
                            Text(
                                text = when {
                                    isRecording -> "녹음 중"
                                    isPaused -> "일시정지됨"
                                    else -> "대기 중"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isRecording) colorScheme.onPrimaryContainer else extendedColors.textMuted,
                            )
                        }
                    }

                    Text(
                        text = formatDurationMs(recorderSnapshot.elapsedMs),
                        style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                        color = colorScheme.onBackground,
                    )

                    Text(
                        text = "화면 상단 ↓ 버튼으로 성경을 보며 녹음을 이어갈 수 있어요.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extendedColors.textMuted,
                    )
                }

                // 실시간 진폭 파형
                LiveWaveformBars(
                    bars = recorderSnapshot.waveformHistory,
                    isActive = isRecording,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(HandadeulSizes.recordingWaveformHeight),
                )

                // 녹음 중 한 줄 시점 메모 입력 (설교 상세와 동일한 컴팩트 바 · 높이 고정)
                TimestampMemoComposer(
                    timestampText = formatDurationMs(recorderSnapshot.elapsedMs),
                    value = draft.quickNoteInput,
                    onValueChange = onQuickNoteChange,
                    placeholder = "현재 시점 한 줄 메모",
                    actionLabel = "저장",
                    onSubmit = { onAddTimestamp(null) },
                )

                // 기록된 타임스탬프 목록
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    items(draft.timestamps.reversed(), key = { it.id }) { ts ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(HandadeulRadii.md),
                            color = colorScheme.surface,
                            border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                            tonalElevation = HandadeulElevation.flat,
                            shadowElevation = HandadeulElevation.flat,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
                                    .padding(
                                        start = HandadeulSpacing.md,
                                        end = HandadeulSpacing.xs,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                            ) {
                                Surface(
                                    shape = HandadeulRadii.Chip,
                                    color = colorScheme.primaryContainer,
                                    tonalElevation = HandadeulElevation.flat,
                                    shadowElevation = HandadeulElevation.flat,
                                ) {
                                    Text(
                                        text = formatDurationMs(ts.offsetMs),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(
                                            horizontal = HandadeulSpacing.sm,
                                            vertical = HandadeulSpacing.xxs,
                                        ),
                                    )
                                }
                                Text(
                                    text = ts.note.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(HandadeulSizes.minTouchTarget)
                                        .clip(CircleShape)
                                        .clickable { onRemoveTimestamp(ts.id) }
                                        .padding(end = HandadeulSpacing.sm),
                                    contentAlignment = Alignment.CenterEnd,
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_close),
                                        contentDescription = "시점 메모 삭제",
                                        modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                                        tint = extendedColors.textMuted,
                                    )
                                }
                            }
                        }
                    }
                }

                // 하단 설교 녹음 툴바
                SermonRecordingToolbar(
                    status = if (isPaused) RecordingStatus.Paused else RecordingStatus.Recording,
                    elapsedTimeText = formatDurationMs(recorderSnapshot.elapsedMs),
                    onTogglePauseResume = onTogglePauseResume,
                    onStopClick = {
                        if (isRecording) onTogglePauseResume()
                        showSaveSheet = true
                    },
                    onBookmarkTimestamp = { onAddTimestamp("중요 시점") },
                    modifier = Modifier.padding(bottom = HandadeulSpacing.md),
                )
            }
        }
    }

    if (showCancelSheet) {
        HandadeulBottomSheet(
            onDismissRequest = { showCancelSheet = false },
            isFormSheet = true,
            iconRes = Res.drawable.ic_delete_forever,
            iconTint = colorScheme.error,
            title = "녹음을 취소하고 삭제할까요?",
        ) {
            Text(
                text = "지금까지 녹음된 파일과 시점 메모는 저장되지 않습니다.",
                style = MaterialTheme.typography.bodyLarge,
                color = colorScheme.onSurfaceVariant,
            )
            HandadeulSheetActionRow(
                cancelText = "계속 녹음",
                confirmText = "삭제",
                isDestructive = true,
                onCancel = { showCancelSheet = false },
                onConfirm = {
                    showCancelSheet = false
                    onConfirmCancel()
                },
            )
        }
    }

    if (showSaveSheet) {
        HandadeulBottomSheet(
            onDismissRequest = { showSaveSheet = false },
            isFormSheet = true,
        ) {
            // 인라인 헤더: 제목 + 녹음 시간 배지
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "설교 녹음 저장",
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                )
                Surface(
                    shape = HandadeulRadii.Chip,
                    color = colorScheme.primaryContainer,
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                ) {
                    Text(
                        text = formatDurationMs(recorderSnapshot.elapsedMs),
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(
                            horizontal = HandadeulSpacing.sm,
                            vertical = HandadeulSpacing.xxs,
                        ),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                Text(
                    text = "예배 종류",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant,
                )
                WorshipTypeHorizontalRow(
                    types = availableWorshipTypes,
                    selected = saveWorshipType,
                    includeAllOption = false,
                    onSelect = { selected ->
                        if (selected != null) saveWorshipType = selected
                    },
                    onAddCustomType = onAddCustomWorshipType,
                    onRemoveCustomType = onRemoveCustomWorshipType,
                )
            }

            HandadeulTextField(
                value = saveTitle,
                onValueChange = { saveTitle = it },
                label = "설교 제목",
                placeholder = "비워두면 예배 이름으로 자동 생성",
                singleLine = true,
                compact = true,
            )

            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                HandadeulTextField(
                    value = saveSpeaker,
                    onValueChange = { saveSpeaker = it },
                    label = "설교자",
                    placeholder = "설교자 이름 (선택)",
                    singleLine = true,
                    compact = true,
                )
                if (recentSpeakers.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(recentSpeakers, key = { it }) { name ->
                            ClipChip(
                                text = name,
                                selected = saveSpeaker == name,
                                onClick = { saveSpeaker = name },
                            )
                        }
                    }
                }
            }

            HandadeulSheetActionRow(
                cancelText = "계속 녹음",
                confirmText = "저장",
                onCancel = { showSaveSheet = false },
                onConfirm = {
                    showSaveSheet = false
                    onFinishAndSave(saveTitle, saveSpeaker, saveWorshipType)
                },
            )
        }
    }
}

@Composable
private fun LiveWaveformBars(
    bars: List<Float>,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val trackColor = HandadeulTheme.colors.surfaceSubtle
    val displayed = if (bars.isEmpty()) List(28) { 0.12f } else bars

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(HandadeulRadii.lg),
        color = trackColor,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = HandadeulSpacing.md, vertical = HandadeulSpacing.sm),
        ) {
            val count = displayed.size.coerceAtLeast(1)
            val barWidthPx = HandadeulSizes.recordingWaveformBarWidth.toPx()
            val step = if (count > 1) (size.width - barWidthPx) / (count - 1) else 0f
            val midY = size.height / 2f
            val corner = CornerRadius(barWidthPx / 2f, barWidthPx / 2f)

            displayed.forEachIndexed { idx, amp ->
                val clamped = amp.coerceIn(0.08f, 1f)
                val barHeight = (size.height * clamped).coerceAtLeast(barWidthPx)
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(x = idx * step, y = midY - barHeight / 2f),
                    size = Size(width = barWidthPx, height = barHeight),
                    cornerRadius = corner,
                )
            }
        }
    }
}

@Preview
@Composable
private fun ActiveRecordingLightPreview() {
    HandadeulTheme(darkTheme = false) {
        ActiveRecordingScreen(
            recorderSnapshot = RecordingSessionSnapshot(
                state = RecorderState.RECORDING,
                elapsedMs = 83_000L,
                waveformHistory = listOf(0.2f, 0.5f, 0.8f, 0.4f, 0.6f, 0.9f, 0.3f, 0.7f, 0.5f, 0.2f),
            ),
            draft = ActiveRecordingDraft(
                recordingId = "r1",
                timestamps = listOf(
                    SermonTimestampItem("t1", "r1", 42_000L, "00:42", "핵심 예화 시작"),
                ),
            ),
            recentSpeakers = listOf("김목사님", "이목사님"),
            onMinimize = {},
            onRequestPermissionAgain = {},
            onTogglePauseResume = {},
            onQuickNoteChange = {},
            onAddTimestamp = {},
            onRemoveTimestamp = {},
            onConfirmCancel = {},
            onFinishAndSave = { _, _, _ -> },
        )
    }
}

@Preview
@Composable
private fun ActiveRecordingDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        ActiveRecordingScreen(
            recorderSnapshot = RecordingSessionSnapshot(
                state = RecorderState.PAUSED,
                elapsedMs = 740_000L,
                waveformHistory = listOf(0.15f, 0.35f, 0.55f, 0.4f, 0.25f, 0.6f, 0.3f, 0.2f),
            ),
            draft = ActiveRecordingDraft(recordingId = "r1"),
            recentSpeakers = listOf("김목사님"),
            onMinimize = {},
            onRequestPermissionAgain = {},
            onTogglePauseResume = {},
            onQuickNoteChange = {},
            onAddTimestamp = {},
            onRemoveTimestamp = {},
            onConfirmCancel = {},
            onFinishAndSave = { _, _, _ -> },
        )
    }
}

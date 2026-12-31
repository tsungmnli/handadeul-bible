package com.tsungmn.handadeulbible.ui.screens.recording

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.core.audio.LiveSpeechSnapshot
import com.tsungmn.handadeulbible.core.audio.LiveSpeechStatus
import com.tsungmn.handadeulbible.core.audio.RecorderState
import com.tsungmn.handadeulbible.core.audio.RecordingSessionSnapshot
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.domain.model.SermonTimestampItem
import com.tsungmn.handadeulbible.domain.model.WorshipType
import com.tsungmn.handadeulbible.domain.model.formatDurationMs
import com.tsungmn.handadeulbible.domain.sermon.LiveTranscriptAggregator
import com.tsungmn.handadeulbible.domain.sermon.LiveTranscriptParagraph
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulBottomSheet
import com.tsungmn.handadeulbible.ui.components.HandadeulErrorState
import com.tsungmn.handadeulbible.ui.components.HandadeulSheetActionRow
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.components.RecordingStatus
import com.tsungmn.handadeulbible.ui.components.SermonRecordingToolbar
import com.tsungmn.handadeulbible.ui.components.bottomSystemOrImePadding
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_close
import handadeul_bible.shared.generated.resources.ic_delete_forever
import handadeul_bible.shared.generated.resources.ic_graphic_eq
import handadeul_bible.shared.generated.resources.ic_help
import handadeul_bible.shared.generated.resources.ic_keyboard_arrow_down
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource

private sealed interface RecordingTimelineEntry {
    val sortOffsetMs: Long
    val entryKey: String

    @Immutable
    data class TranscriptBlock(
        val paragraph: LiveTranscriptParagraph,
        val streamingPartial: String = "",
    ) : RecordingTimelineEntry {
        override val sortOffsetMs: Long get() = paragraph.offsetMs
        override val entryKey: String get() = "tp_${paragraph.id}"
    }

    @Immutable
    data class BookmarkRow(
        val item: SermonTimestampItem,
    ) : RecordingTimelineEntry {
        override val sortOffsetMs: Long get() = item.offsetMs
        override val entryKey: String get() = "bm_${item.id}"
    }
}

/**
 * 실시간 설교 녹음 전체 페이지
 * - 상단 컴팩트 텔레메트리(타이머 + 파형 + 받아쓰기 토글) + `?` 도움말 배너
 * - 개방형 문서 스타일 실시간 받아쓰기 캔버스 (줄 수 제한 없음, 문단별 타임스탬프 자동 기록)
 * - 인라인 타임스탬프 북마크 및 스마트 자동 스크롤("최신으로")
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveRecordingScreen(
    recorderSnapshot: RecordingSessionSnapshot,
    draft: ActiveRecordingDraft,
    recentSpeakers: List<String>,
    availableWorshipTypes: List<WorshipType> = WorshipType.DEFAULTS,
    onAddCustomWorshipType: (String) -> WorshipType? = { null },
    onRemoveCustomWorshipType: (WorshipType) -> Unit = {},
    speechSnapshot: LiveSpeechSnapshot = LiveSpeechSnapshot(),
    onToggleLiveStt: () -> Unit = {},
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
    val coroutineScope = rememberCoroutineScope()

    var showHelp by remember { mutableStateOf(false) }
    var showCancelSheet by remember { mutableStateOf(false) }
    var showSaveSheet by remember { mutableStateOf(false) }
    var saveTitle by remember { mutableStateOf("") }
    var saveSpeaker by remember { mutableStateOf("") }
    var saveWorshipType by remember { mutableStateOf(WorshipType.SUNDAY) }

    val isRecording = recorderSnapshot.state == RecorderState.RECORDING
    val isPaused = recorderSnapshot.state == RecorderState.PAUSED
    val isPermissionIssue = draft.permissionDenied || recorderSnapshot.state == RecorderState.ERROR
    val isSttActive = speechSnapshot.status == LiveSpeechStatus.LISTENING ||
        speechSnapshot.status == LiveSpeechStatus.PAUSED
    val errorMsg = speechSnapshot.errorMessage?.takeIf { it.isNotBlank() }

    val effectivePartialOffsetMs = if (draft.activePartialOffsetMs == null && speechSnapshot.partialText.isNotBlank()) {
        recorderSnapshot.elapsedMs
    } else {
        draft.activePartialOffsetMs
    }

    val timelineEntries = remember(
        draft.transcriptParagraphs,
        draft.timestamps,
        effectivePartialOffsetMs,
        speechSnapshot.partialText,
    ) {
        val partial = speechSnapshot.partialText.trim()
        val partialOffset = effectivePartialOffsetMs ?: 0L
        val blocks = if (partial.isEmpty()) {
            draft.transcriptParagraphs.map { RecordingTimelineEntry.TranscriptBlock(it) }
        } else if (LiveTranscriptAggregator.shouldStartNewParagraph(
                paragraphs = draft.transcriptParagraphs,
                offsetMs = partialOffset,
                forceNewParagraph = false,
                nextPhraseLength = partial.length,
            )
        ) {
            draft.transcriptParagraphs.map { RecordingTimelineEntry.TranscriptBlock(it) } +
                RecordingTimelineEntry.TranscriptBlock(
                    paragraph = LiveTranscriptParagraph(
                        id = "streaming_tail",
                        offsetMs = partialOffset,
                        text = "",
                        lastUpdatedOffsetMs = partialOffset,
                    ),
                    streamingPartial = partial,
                )
        } else {
            draft.transcriptParagraphs.mapIndexed { idx, p ->
                if (idx == draft.transcriptParagraphs.lastIndex) {
                    RecordingTimelineEntry.TranscriptBlock(p, streamingPartial = partial)
                } else {
                    RecordingTimelineEntry.TranscriptBlock(p)
                }
            }
        }
        val bookmarks = draft.timestamps.map { RecordingTimelineEntry.BookmarkRow(it) }
        (blocks + bookmarks).sortedBy { it.sortOffsetMs }
    }

    val listState = rememberLazyListState()
    val isNearBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount <= 1 || lastVisible >= info.totalItemsCount - 2
        }
    }

    LaunchedEffect(timelineEntries.size, speechSnapshot.partialText) {
        if (timelineEntries.isNotEmpty() && isNearBottom) {
            listState.animateScrollToItem(timelineEntries.lastIndex)
        }
    }

    PlatformBackHandler(enabled = true) {
        when {
            showSaveSheet -> showSaveSheet = false
            showCancelSheet -> showCancelSheet = false
            showHelp -> showHelp = false
            else -> onMinimize()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .bottomSystemOrImePadding(),
    ) {
        // 상단 바: 최소화 · 제목 · ? 도움말 · 취소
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
            IconButton(
                onClick = { showHelp = !showHelp },
                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_help),
                    contentDescription = "녹음 화면 도움말",
                    modifier = Modifier.size(HandadeulSizes.iconDefault),
                    tint = if (showHelp) colorScheme.primary else colorScheme.onSurfaceVariant,
                )
            }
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
            val sttTogglePill: @Composable () -> Unit = {
                CompositionLocalProvider(
                    LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                ) {
                    Surface(
                        onClick = onToggleLiveStt,
                        shape = HandadeulRadii.Chip,
                        color = if (isSttActive) colorScheme.primaryContainer else extendedColors.surfaceSubtle,
                        contentColor = if (isSttActive) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                        modifier = Modifier.defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight),
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = HandadeulSpacing.sm,
                                vertical = HandadeulSpacing.xxs,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                        ) {
                            if (isSttActive) {
                                Box(
                                    modifier = Modifier
                                        .size(HandadeulSizes.speedStepDotSize)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isPaused || speechSnapshot.status == LiveSpeechStatus.PAUSED ->
                                                    extendedColors.textMuted
                                                speechSnapshot.isSpeechDetected ->
                                                    extendedColors.recordingAccent
                                                else -> colorScheme.primary
                                            },
                                        ),
                                )
                            } else {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_graphic_eq),
                                    contentDescription = null,
                                    modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                                    tint = extendedColors.textMuted,
                                )
                            }
                            Text(
                                text = when {
                                    isSttActive && (isPaused || speechSnapshot.status == LiveSpeechStatus.PAUSED) ->
                                        "일시정지됨"
                                    isSttActive -> "받아쓰기"
                                    else -> "받아쓰기 꺼짐"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            val timelineCanvas: @Composable (Modifier) -> Unit = { canvasModifier ->
                Box(modifier = canvasModifier) {
                    if (timelineEntries.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (isSttActive) {
                                    "말씀이 시작되면 문단별로 자동 기록돼요."
                                } else {
                                    "받아쓰기를 켜면 말씀이 문단별로 자동 기록돼요."
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = extendedColors.textMuted,
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = HandadeulSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg),
                        ) {
                            items(
                                items = timelineEntries,
                                key = { it.entryKey },
                                contentType = { entry ->
                                    when (entry) {
                                        is RecordingTimelineEntry.TranscriptBlock -> "transcript_block"
                                        is RecordingTimelineEntry.BookmarkRow -> "bookmark_row"
                                    }
                                },
                            ) { entry ->
                                when (entry) {
                                    is RecordingTimelineEntry.TranscriptBlock -> {
                                        val committed = entry.paragraph.text
                                        val streaming = entry.streamingPartial
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                                        ) {
                                            Text(
                                                text = formatDurationMs(entry.paragraph.offsetMs),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Normal,
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                color = extendedColors.textMuted,
                                            )
                                            val styled = buildAnnotatedString {
                                                if (committed.isNotEmpty()) {
                                                    withStyle(SpanStyle(color = colorScheme.onSurface)) {
                                                        append(committed)
                                                    }
                                                }
                                                if (streaming.isNotEmpty()) {
                                                    if (committed.isNotEmpty()) append(" ")
                                                    withStyle(
                                                        SpanStyle(
                                                            color = colorScheme.primary,
                                                            fontWeight = FontWeight.Medium,
                                                        ),
                                                    ) {
                                                        append(streaming)
                                                    }
                                                }
                                            }
                                            Text(
                                                text = styled,
                                                style = MaterialTheme.typography.bodyLarge,
                                            )
                                        }
                                    }

                                    is RecordingTimelineEntry.BookmarkRow -> {
                                        val ts = entry.item
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(HandadeulRadii.md),
                                            color = colorScheme.surface,
                                            border = BorderStroke(
                                                HandadeulBorders.defaultWidth,
                                                colorScheme.outlineVariant,
                                            ),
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
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFeatureSettings = "tnum",
                                                        ),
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
                            }
                        }
                    }

                    // 위로 스크롤했을 때만 표시되는 "최신으로" 점프 필
                    androidx.compose.animation.AnimatedVisibility(
                        visible = timelineEntries.isNotEmpty() && !isNearBottom,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = HandadeulSpacing.sm),
                    ) {
                        CompositionLocalProvider(
                            LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                        ) {
                            Surface(
                                onClick = {
                                    coroutineScope.launch {
                                        if (timelineEntries.isNotEmpty()) {
                                            listState.animateScrollToItem(timelineEntries.lastIndex)
                                        }
                                    }
                                },
                                shape = HandadeulRadii.Pill,
                                color = colorScheme.primaryContainer,
                                contentColor = colorScheme.onPrimaryContainer,
                                tonalElevation = HandadeulElevation.flat,
                                shadowElevation = HandadeulElevation.flat,
                                modifier = Modifier.defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight),
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = HandadeulSpacing.sm,
                                        vertical = HandadeulSpacing.xs,
                                    ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_keyboard_arrow_down),
                                        contentDescription = null,
                                        modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                                        tint = colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = "최신으로",
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .horizontalSafeDrawingPadding(),
            ) {
                val isWideDesk = maxWidth >= HandadeulSizes.adaptiveWideBreakpoint

                if (isWideDesk) {
                    // 넓은 화면 2단 녹음 데스크: 좌측(타이머·파형·STT 토글·컨트롤) / 우측(실시간 받아쓰기·타임라인·빠른 메모)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                horizontal = HandadeulSpacing.screenHorizontal,
                                vertical = HandadeulSpacing.sm,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.42f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                        ) {
                            AnimatedVisibility(
                                visible = showHelp,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                RecordingHelpBanner(onDismiss = { showHelp = false })
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(HandadeulRadii.lg),
                                color = colorScheme.surface,
                                border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                                tonalElevation = HandadeulElevation.flat,
                                shadowElevation = HandadeulElevation.flat,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(HandadeulSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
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
                                                text = if (isRecording) "녹음 중" else "일시정지됨",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = extendedColors.textMuted,
                                            )
                                        }
                                        sttTogglePill()
                                    }

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                                    ) {
                                        Text(
                                            text = formatDurationMs(recorderSnapshot.elapsedMs),
                                            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                                            color = colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                        LiveWaveformBars(
                                            bars = recorderSnapshot.waveformHistory,
                                            isActive = isRecording,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(HandadeulSizes.recordingWaveformHeight),
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = errorMsg != null,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut(),
                                    ) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(HandadeulRadii.md),
                                            color = colorScheme.errorContainer,
                                            tonalElevation = HandadeulElevation.flat,
                                            shadowElevation = HandadeulElevation.flat,
                                        ) {
                                            Text(
                                                text = errorMsg.orEmpty(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colorScheme.onErrorContainer,
                                                modifier = Modifier.padding(
                                                    horizontal = HandadeulSpacing.md,
                                                    vertical = HandadeulSpacing.xs,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }

                            SermonRecordingToolbar(
                                status = if (isPaused) RecordingStatus.Paused else RecordingStatus.Recording,
                                elapsedTimeText = formatDurationMs(recorderSnapshot.elapsedMs),
                                onTogglePauseResume = onTogglePauseResume,
                                onStopClick = {
                                    if (isRecording) onTogglePauseResume()
                                    showSaveSheet = true
                                },
                                onBookmarkTimestamp = { onAddTimestamp("중요 시점") },
                                modifier = Modifier.padding(bottom = HandadeulSpacing.xs),
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.58f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                        ) {
                            timelineCanvas(
                                Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            )
                            TimestampMemoComposer(
                                timestampText = formatDurationMs(recorderSnapshot.elapsedMs),
                                value = draft.quickNoteInput,
                                onValueChange = onQuickNoteChange,
                                placeholder = "현재 시점 한 줄 메모",
                                actionLabel = "저장",
                                onSubmit = { onAddTimestamp(null) },
                                modifier = Modifier.padding(bottom = HandadeulSpacing.xs),
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = HandadeulSpacing.screenHorizontal),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                    ) {
                        // 인라인 `?` 도움말 배너
                        AnimatedVisibility(
                            visible = showHelp,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            RecordingHelpBanner(
                                onDismiss = { showHelp = false },
                                modifier = Modifier.padding(top = HandadeulSpacing.sm),
                            )
                        }

                        // 1행 컴팩트 텔레메트리 바: [상태 점 · 타이머 · 파형] | [받아쓰기 토글]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = HandadeulSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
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
                                text = formatDurationMs(recorderSnapshot.elapsedMs),
                                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                color = colorScheme.onBackground,
                                maxLines = 1,
                            )
                            LiveWaveformBars(
                                bars = recorderSnapshot.waveformHistory,
                                isActive = isRecording,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(HandadeulSizes.recordingCompactWaveformHeight),
                            )
                            sttTogglePill()
                        }

                        // STT 오류 배너 (인식된 문단은 절대 가리지 않음)
                        AnimatedVisibility(
                            visible = errorMsg != null,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(HandadeulRadii.md),
                                color = colorScheme.errorContainer,
                                tonalElevation = HandadeulElevation.flat,
                                shadowElevation = HandadeulElevation.flat,
                            ) {
                                Text(
                                    text = errorMsg.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(
                                        horizontal = HandadeulSpacing.md,
                                        vertical = HandadeulSpacing.xs,
                                    ),
                                )
                            }
                        }

                        // 개방형 문서 스타일 실시간 받아쓰기 + 타임스탬프 북마크 캔버스
                        timelineCanvas(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )

                        // 하단 한 줄 시점 메모 입력 바
                        TimestampMemoComposer(
                            timestampText = formatDurationMs(recorderSnapshot.elapsedMs),
                            value = draft.quickNoteInput,
                            onValueChange = onQuickNoteChange,
                            placeholder = "현재 시점 한 줄 메모",
                            actionLabel = "저장",
                            onSubmit = { onAddTimestamp(null) },
                        )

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
                        items(
                            items = recentSpeakers,
                            key = { it },
                            contentType = { "recent_speaker_chip" },
                        ) { name ->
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
private fun RecordingHelpBanner(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = HandadeulSpacing.md,
                    end = HandadeulSpacing.xs,
                    top = HandadeulSpacing.sm,
                    bottom = HandadeulSpacing.sm,
                ),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = HandadeulSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            ) {
                RecordingHelpBullet("상단 ↓ 버튼으로 성경을 보며 백그라운드 녹음을 이어갈 수 있어요.")
                RecordingHelpBullet("무료 온디바이스로 실시간 받아쓰기가 진행되며 문단마다 시간이 자동 기록돼요.")
                RecordingHelpBullet("중요한 시점은 하단 메모나 북마크로 남겨두면 나중에 바로 이동할 수 있어요.")
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_close),
                    contentDescription = "도움말 닫기",
                    modifier = Modifier.size(HandadeulSizes.iconInline),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun RecordingHelpBullet(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LiveWaveformBars(
    bars: List<Float>,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val displayed = if (bars.isEmpty()) List(18) { 0.14f } else bars.takeLast(20)

    Canvas(
        modifier = modifier.padding(horizontal = HandadeulSpacing.xs),
    ) {
        val count = displayed.size.coerceAtLeast(1)
        val barWidthPx = HandadeulSizes.recordingWaveformBarWidth.toPx()
        val step = if (count > 1) (size.width - barWidthPx) / (count - 1) else 0f
        val midY = size.height / 2f
        val corner = CornerRadius(barWidthPx / 2f, barWidthPx / 2f)

        displayed.forEachIndexed { idx, amp ->
            val clamped = amp.coerceIn(0.12f, 1f)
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
                transcriptParagraphs = listOf(
                    LiveTranscriptParagraph(
                        id = "p1",
                        offsetMs = 0L,
                        text = "태초에 하나님이 천지를 창조하시니라 오늘 우리가 함께 나눌 말씀은 창세기 1장입니다.",
                    ),
                    LiveTranscriptParagraph(
                        id = "p2",
                        offsetMs = 34_000L,
                        text = "어둠 가운데 빛을 비추시는 하나님의 은혜를 기억하며 한 주를 살아가기를 소망합니다.",
                    ),
                ),
                timestamps = listOf(
                    SermonTimestampItem("t1", "r1", 42_000L, "00:42", "핵심 예화 시작"),
                ),
            ),
            speechSnapshot = LiveSpeechSnapshot(
                status = LiveSpeechStatus.LISTENING,
                partialText = "함께 기도하겠습니다",
                isSpeechDetected = true,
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

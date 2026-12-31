package com.tsungmn.handadeulbible.ui.screens.recording

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.core.audio.LiveSpeechSnapshot
import com.tsungmn.handadeulbible.core.audio.PlaybackSnapshot
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.domain.model.ParallelVerse
import com.tsungmn.handadeulbible.domain.model.SermonDetailData
import com.tsungmn.handadeulbible.domain.model.SermonPassageRef
import com.tsungmn.handadeulbible.domain.model.SermonRecordingItem
import com.tsungmn.handadeulbible.domain.model.SermonTimestampItem
import com.tsungmn.handadeulbible.domain.model.WorshipType
import com.tsungmn.handadeulbible.domain.model.formatDurationMs
import com.tsungmn.handadeulbible.domain.sermon.SuggestedSermonPassage
import com.tsungmn.handadeulbible.domain.sync.SmallGroupShareFormatter
import com.tsungmn.handadeulbible.domain.sync.SmallGroupShareOptions
import com.tsungmn.handadeulbible.ui.components.AdaptiveContentContainer
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulBottomSheet
import com.tsungmn.handadeulbible.ui.components.HandadeulButton
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulErrorState
import com.tsungmn.handadeulbible.ui.components.HandadeulSheetActionRow
import com.tsungmn.handadeulbible.ui.components.HandadeulSkeletonCard
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.components.HandadeulToastData
import com.tsungmn.handadeulbible.ui.components.HandadeulToastHost
import com.tsungmn.handadeulbible.ui.components.bottomSystemOrImePadding
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulMotion
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_add
import handadeul_bible.shared.generated.resources.ic_arrow_back
import handadeul_bible.shared.generated.resources.ic_book_2
import handadeul_bible.shared.generated.resources.ic_bookmark
import handadeul_bible.shared.generated.resources.ic_close
import handadeul_bible.shared.generated.resources.ic_delete_forever
import handadeul_bible.shared.generated.resources.ic_edit
import handadeul_bible.shared.generated.resources.ic_forward_10
import handadeul_bible.shared.generated.resources.ic_more_vert
import handadeul_bible.shared.generated.resources.ic_pause
import handadeul_bible.shared.generated.resources.ic_play_arrow
import handadeul_bible.shared.generated.resources.ic_replay_10
import handadeul_bible.shared.generated.resources.ic_share
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource

/**
 * 설교 상세 및 정리 전체 페이지 (Phase 4.3 & 4.4)
 * - 오디오 재생(재생/일시정지, -10s/+10s, 시크 바, 배속)
 * - 타임스탬프 원탭 점프 & 추가/삭제
 * - 연결 본문 칩(탭 시 화면 이탈 없는 인라인 다국어 성경 바텀시트) + 본문 연결 픽커
 * - 구역예배 나눔 · 적용 · 기도제목 자동 저장
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SermonDetailScreen(
    uiState: SermonDetailUiState,
    playbackSnapshot: PlaybackSnapshot,
    scriptureScale: Float = 1.0f,
    onNavigateBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipBy: (Long) -> Unit,
    onCycleSpeed: () -> Unit,
    onAddTimestamp: (String) -> Unit,
    onDeleteTimestamp: (String) -> Unit,
    onOpenPassagePicker: (sermonId: String) -> Unit,
    onPreviewPassage: (SermonPassageRef) -> Unit,
    onDismissPassagePreview: () -> Unit,
    onRemovePassage: (String) -> Unit,
    onOpenPassageInBible: (bookId: Int, chapter: Int, verse: Int?) -> Unit,
    onUpdateMetadata: (title: String, speaker: String, worshipType: WorshipType) -> Unit,
    onAddCustomWorshipType: (String) -> WorshipType? = { null },
    onRemoveCustomWorshipType: (WorshipType) -> Unit = {},
    onUpdateNotes: (applicationNote: String, prayerRequest: String) -> Unit,
    onDeleteSermon: () -> Unit,
    onShareSmallGroupNote: (title: String, content: String) -> Unit = { _, _ -> },
    speechSnapshot: LiveSpeechSnapshot = LiveSpeechSnapshot(),
    onToggleDictation: (String) -> Unit = {},
    onUpdateTranscript: (String) -> Unit = {},
    onAcceptSuggestedPassage: (SuggestedSermonPassage) -> Unit = {},
    onStopDetailDictationIfActive: () -> Unit = {},
    onShowDetailSnackbar: (String) -> Unit = {},
    onClearSnackbar: () -> Unit = {},
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val clipboardManager = LocalClipboardManager.current

    var showEditSheet by remember { mutableStateOf(false) }
    var showDeleteSheet by remember { mutableStateOf(false) }
    var showSmallGroupShareSheet by remember { mutableStateOf(false) }
    var shareOptions by remember { mutableStateOf(SmallGroupShareOptions()) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var newTimestampNote by remember { mutableStateOf("") }

    val successState = uiState as? SermonDetailUiState.Success
    val sermon = successState?.detail?.sermon

    var applicationDraft by remember(sermon?.id) { mutableStateOf(sermon?.applicationNote.orEmpty()) }
    var prayerDraft by remember(sermon?.id) { mutableStateOf(sermon?.prayerRequest.orEmpty()) }
    val detailSnackbarMessage = successState?.snackbarMessage
    val scrollState = rememberScrollState()
    val leftPaneScrollState = rememberScrollState()
    var isWideLayout by remember { mutableStateOf(false) }
    var heroPlayerBottomPx by remember(sermon?.id) { mutableIntStateOf(0) }
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val showCompactPlayer by remember(successState != null, isImeVisible) {
        derivedStateOf {
            val activeScrollValue = if (isWideLayout) leftPaneScrollState.value else scrollState.value
            successState != null &&
                heroPlayerBottomPx > 0 &&
                activeScrollValue >= heroPlayerBottomPx &&
                !isImeVisible
        }
    }

    LaunchedEffect(sermon?.applicationNote) {
        val remote = sermon?.applicationNote.orEmpty()
        if (remote != applicationDraft) {
            applicationDraft = remote
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopDetailDictationIfActive()
        }
    }

    LaunchedEffect(detailSnackbarMessage) {
        if (detailSnackbarMessage != null) {
            delay(2000L)
            onClearSnackbar()
        }
    }

    fun saveNotesAndExit() {
        if (sermon != null && (applicationDraft != sermon.applicationNote.orEmpty() || prayerDraft != sermon.prayerRequest.orEmpty())) {
            onUpdateNotes(applicationDraft, prayerDraft)
        }
        onNavigateBack()
    }

    PlatformBackHandler(enabled = true) {
        when {
            successState?.inlinePreview != null -> onDismissPassagePreview()
            showEditSheet -> showEditSheet = false
            showDeleteSheet -> showDeleteSheet = false
            else -> saveNotesAndExit()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .bottomSystemOrImePadding(),
    ) {
    Column(modifier = Modifier.fillMaxSize()) {
        // 상단 헤더
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(extendedColors.backgroundTinted)
                .statusBarsPadding()
                .horizontalSafeDrawingPadding()
                .padding(horizontal = HandadeulSpacing.xs, vertical = HandadeulSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            IconButton(
                onClick = ::saveNotesAndExit,
                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_arrow_back),
                    contentDescription = "뒤로 가기",
                    modifier = Modifier.size(HandadeulSizes.iconDefault),
                    tint = colorScheme.onSurface,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sermon?.title ?: "설교 상세",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (sermon != null) {
                    Text(
                        text = buildString {
                            append(sermon.worshipType.label)
                            if (!sermon.speaker.isNullOrBlank()) append(" · ${sermon.speaker}")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                        color = extendedColors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (sermon != null) {
                IconButton(
                    onClick = { showEditSheet = true },
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_edit),
                        contentDescription = "설교 정보 수정",
                        modifier = Modifier.size(HandadeulSizes.iconDefault),
                        tint = colorScheme.onSurfaceVariant,
                    )
                }
                Box {
                    IconButton(
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_more_vert),
                            contentDescription = "더보기",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        containerColor = colorScheme.surface,
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "구역 나눔 공유",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colorScheme.onSurface,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_share),
                                    contentDescription = null,
                                    modifier = Modifier.size(HandadeulSizes.iconInline),
                                    tint = colorScheme.onSurfaceVariant,
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                showSmallGroupShareSheet = true
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "설교 정보 수정",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colorScheme.onSurface,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_edit),
                                    contentDescription = null,
                                    modifier = Modifier.size(HandadeulSizes.iconInline),
                                    tint = colorScheme.onSurfaceVariant,
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                showEditSheet = true
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "설교 삭제",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colorScheme.error,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_delete_forever),
                                    contentDescription = null,
                                    modifier = Modifier.size(HandadeulSizes.iconInline),
                                    tint = colorScheme.error,
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                showDeleteSheet = true
                            },
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = HandadeulBorders.defaultWidth,
            color = extendedColors.divider,
        )

        when (uiState) {
            is SermonDetailUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalSafeDrawingPadding()
                        .padding(HandadeulSpacing.screenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                ) {
                    repeat(3) { HandadeulSkeletonCard() }
                }
            }

            is SermonDetailUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalSafeDrawingPadding()
                        .padding(HandadeulSpacing.screenHorizontal),
                ) {
                    HandadeulErrorState(
                        title = "설교 정보를 불러오지 못했어요",
                        description = uiState.message,
                        onRetry = onRetry,
                    )
                }
            }

            is SermonDetailUiState.Success -> {
                val detail = uiState.detail
                val isThisPlaying = playbackSnapshot.audioPath == detail.sermon.audioPath &&
                    playbackSnapshot.isPlaying
                val currentPosMs = if (playbackSnapshot.audioPath == detail.sermon.audioPath) {
                    playbackSnapshot.positionMs
                } else {
                    0L
                }
                val totalDurMs = if (playbackSnapshot.audioPath == detail.sermon.audioPath &&
                    playbackSnapshot.durationMs > 0L
                ) {
                    playbackSnapshot.durationMs
                } else {
                    detail.sermon.durationMs.coerceAtLeast(1L)
                }

                val audioPlayerCard: @Composable () -> Unit = {
                    // 1. 오디오 플레이어 히어로 카드
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                heroPlayerBottomPx = coords.positionInParent().y.toInt() + coords.size.height
                            },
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
                            // 시크 바
                            val progress = (currentPosMs.toFloat() / totalDurMs.toFloat()).coerceIn(0f, 1f)
                            val activeBarColor = colorScheme.primary
                            val trackColor = extendedColors.progressTrack

                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(HandadeulSizes.audioScrubTouchHeight)
                                    .pointerInput(totalDurMs) {
                                        detectTapGestures { offset ->
                                            val ratio = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                                            onSeekTo((ratio * totalDurMs).toLong())
                                        }
                                    },
                            ) {
                                val trackH = HandadeulSizes.audioScrubTrackHeight.toPx()
                                val y = (size.height - trackH) / 2f
                                val r = CornerRadius(trackH / 2f, trackH / 2f)
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(0f, y),
                                    size = Size(size.width, trackH),
                                    cornerRadius = r,
                                )
                                drawRoundRect(
                                    color = activeBarColor,
                                    topLeft = Offset(0f, y),
                                    size = Size(size.width * progress, trackH),
                                    cornerRadius = r,
                                )
                                drawCircle(
                                    color = activeBarColor,
                                    radius = trackH * 1.25f,
                                    center = Offset(size.width * progress, size.height / 2f),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = formatDurationMs(currentPosMs),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = extendedColors.textMuted,
                                )
                                Text(
                                    text = formatDurationMs(totalDurMs),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = extendedColors.textMuted,
                                )
                            }

                            // 3영역 대칭 트랜스포트: [배속] | [-10s  ▶  +10s] | [현재 시점 북마크]
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = HandadeulSpacing.xs),
                            ) {
                                Surface(
                                    onClick = onCycleSpeed,
                                    shape = HandadeulRadii.Chip,
                                    color = extendedColors.surfaceSubtle,
                                    tonalElevation = HandadeulElevation.flat,
                                    shadowElevation = HandadeulElevation.flat,
                                    modifier = Modifier.align(Alignment.CenterStart),
                                ) {
                                    Text(
                                        text = "${playbackSnapshot.speed}x",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        color = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(
                                            horizontal = HandadeulSpacing.sm,
                                            vertical = HandadeulSpacing.xs,
                                        ),
                                    )
                                }

                                Row(
                                    modifier = Modifier.align(Alignment.Center),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                ) {
                                    IconButton(
                                        onClick = { onSkipBy(-10_000L) },
                                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_replay_10),
                                            contentDescription = "10초 뒤로",
                                            modifier = Modifier.size(HandadeulSizes.iconChrome),
                                            tint = colorScheme.onSurface,
                                        )
                                    }
                                    Surface(
                                        onClick = onTogglePlayPause,
                                        shape = CircleShape,
                                        color = colorScheme.primary,
                                        contentColor = colorScheme.onPrimary,
                                        tonalElevation = HandadeulElevation.flat,
                                        shadowElevation = HandadeulElevation.flat,
                                        modifier = Modifier.size(HandadeulSizes.audioPlayButtonSize),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                painter = painterResource(
                                                    if (isThisPlaying) Res.drawable.ic_pause else Res.drawable.ic_play_arrow,
                                                ),
                                                contentDescription = if (isThisPlaying) "일시정지" else "재생",
                                                modifier = Modifier.size(HandadeulSizes.iconChrome),
                                                tint = colorScheme.onPrimary,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onSkipBy(10_000L) },
                                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_forward_10),
                                            contentDescription = "10초 앞으로",
                                            modifier = Modifier.size(HandadeulSizes.iconChrome),
                                            tint = colorScheme.onSurface,
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { onAddTimestamp("") },
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .size(HandadeulSizes.minTouchTarget),
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_bookmark),
                                        contentDescription = "현재 시점 북마크",
                                        modifier = Modifier.size(HandadeulSizes.iconDefault),
                                        tint = colorScheme.primary,
                                    )
                                }
                            }

                            if (!playbackSnapshot.errorMessage.isNullOrBlank() &&
                                playbackSnapshot.audioPath == detail.sermon.audioPath
                            ) {
                                Text(
                                    text = playbackSnapshot.errorMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.error,
                                )
                            }
                        }
                    }
                }

                val connectedPassagesSection: @Composable () -> Unit = {
                    // 2. 연결 본문 구절 (헤더 외부 배치 + 분할 클릭 존 칩)
                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                        SermonSectionHeader(
                            title = "연결 본문 구절",
                            badge = if (detail.passages.isNotEmpty()) "${detail.passages.size}" else null,
                            trailingContent = {
                                CompositionLocalProvider(
                                    LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                                ) {
                                    Surface(
                                        onClick = { onOpenPassagePicker(detail.sermon.id) },
                                        shape = HandadeulRadii.Chip,
                                        color = extendedColors.surfaceSubtle,
                                        border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outline),
                                        tonalElevation = HandadeulElevation.flat,
                                        shadowElevation = HandadeulElevation.flat,
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight)
                                                .padding(
                                                    horizontal = HandadeulSpacing.sm,
                                                    vertical = HandadeulSpacing.xxs,
                                                ),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                                        ) {
                                            Icon(
                                                painter = painterResource(Res.drawable.ic_add),
                                                contentDescription = null,
                                                modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                                                tint = colorScheme.primary,
                                            )
                                            Text(
                                                text = "본문 추가",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            },
                        )

                        if (detail.passages.isEmpty() && uiState.suggestedPassages.isEmpty()) {
                            Surface(
                                onClick = { onOpenPassagePicker(detail.sermon.id) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(HandadeulRadii.lg),
                                color = colorScheme.surface,
                                border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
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
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_book_2),
                                        contentDescription = null,
                                        modifier = Modifier.size(HandadeulSizes.iconInline),
                                        tint = colorScheme.primary,
                                    )
                                    Text(
                                        text = "예배 본문 구절을 연결해 보세요",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = extendedColors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        } else if (detail.passages.isEmpty()) {
                            // 연결된 본문이 없고 감지 제안만 있을 때는 단일 차분한 카드로 통합
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(HandadeulRadii.lg),
                                color = colorScheme.surface,
                                border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                                tonalElevation = HandadeulElevation.flat,
                                shadowElevation = HandadeulElevation.flat,
                            ) {
                                Column(
                                    modifier = Modifier.padding(HandadeulSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                ) {
                                    Text(
                                        text = "전사에서 감지된 본문 · 탭하여 연결",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                                        color = extendedColors.textMuted,
                                        maxLines = 1,
                                    )
                                    CompositionLocalProvider(
                                        LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                                    ) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                        ) {
                                            uiState.suggestedPassages.forEach { suggestion ->
                                                SuggestedPassageChip(
                                                    label = suggestion.displayLabel,
                                                    onClick = { onAcceptSuggestedPassage(suggestion) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                            ) {
                                detail.passages.forEach { passage ->
                                    Surface(
                                        modifier = Modifier
                                            .height(HandadeulSizes.passageChipHeight)
                                            .clip(HandadeulRadii.Chip),
                                        shape = HandadeulRadii.Chip,
                                        color = colorScheme.primaryContainer,
                                        tonalElevation = HandadeulElevation.flat,
                                        shadowElevation = HandadeulElevation.flat,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .clickable { onPreviewPassage(passage) }
                                                    .padding(
                                                        start = HandadeulSpacing.sm,
                                                        end = HandadeulSpacing.sm,
                                                    ),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                                            ) {
                                                Icon(
                                                    painter = painterResource(Res.drawable.ic_book_2),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                                                    tint = colorScheme.onPrimaryContainer,
                                                )
                                                Text(
                                                    text = passage.displayLabel.ifBlank { "${passage.chapter}장" },
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = colorScheme.onPrimaryContainer,
                                                    maxLines = 1,
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .width(HandadeulBorders.defaultWidth)
                                                    .height(HandadeulSizes.tabCloseDividerHeight)
                                                    .background(colorScheme.onPrimaryContainer.copy(alpha = 0.25f)),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .width(HandadeulSizes.passageChipRemoveWidth)
                                                    .clickable { onRemovePassage(passage.id) },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    painter = painterResource(Res.drawable.ic_close),
                                                    contentDescription = "본문 연결 해제",
                                                    modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                                                    tint = colorScheme.onPrimaryContainer,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            AnimatedVisibility(
                                visible = uiState.suggestedPassages.isNotEmpty(),
                                enter = expandVertically(
                                    animationSpec = tween(
                                        durationMillis = HandadeulMotion.DurationStandard,
                                        easing = HandadeulMotion.EaseOutStrong,
                                    ),
                                ) + fadeIn(
                                    animationSpec = tween(
                                        durationMillis = HandadeulMotion.DurationFast,
                                        easing = HandadeulMotion.EaseOutStrong,
                                    ),
                                ),
                                exit = shrinkVertically(
                                    animationSpec = tween(
                                        durationMillis = HandadeulMotion.DurationFast,
                                        easing = HandadeulMotion.EaseOutStrong,
                                    ),
                                ) + fadeOut(
                                    animationSpec = tween(
                                        durationMillis = HandadeulMotion.DurationFast,
                                        easing = HandadeulMotion.EaseOutStrong,
                                    ),
                                ),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                                    Text(
                                        text = "전사에서 감지된 본문 · 탭하여 연결",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                                        color = extendedColors.textMuted,
                                        maxLines = 1,
                                    )
                                    CompositionLocalProvider(
                                        LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                                    ) {
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            items(
                                                items = uiState.suggestedPassages,
                                                key = { it.displayLabel },
                                                contentType = { "suggested_passage_chip" },
                                            ) { suggestion ->
                                                SuggestedPassageChip(
                                                    label = suggestion.displayLabel,
                                                    onClick = { onAcceptSuggestedPassage(suggestion) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val timestampsSection: @Composable () -> Unit = {
                    // 3. 타임스탬프 메모 (컴팩트 14sp 인라인 컴포저 + 구분선 리스트)
                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                        SermonSectionHeader(
                            title = "타임스탬프 메모",
                            badge = "${detail.timestamps.size}",
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(HandadeulRadii.lg),
                            color = colorScheme.surface,
                            border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                            tonalElevation = HandadeulElevation.flat,
                            shadowElevation = HandadeulElevation.flat,
                        ) {
                            Column(
                                modifier = Modifier.padding(HandadeulSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                            ) {
                                TimestampMemoComposer(
                                    timestampText = formatDurationMs(currentPosMs),
                                    value = newTimestampNote,
                                    onValueChange = { newTimestampNote = it },
                                    placeholder = "현재 시점 메모 입력",
                                    actionLabel = "추가",
                                    onSubmit = {
                                        onAddTimestamp(newTimestampNote)
                                        newTimestampNote = ""
                                    },
                                )

                                if (detail.timestamps.isEmpty()) {
                                    Text(
                                        text = "재생 중 중요한 시점을 남기면 탭 한 번으로 이동해요.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = extendedColors.textMuted,
                                    )
                                } else {
                                    Column {
                                        detail.timestamps.forEachIndexed { idx, ts ->
                                            if (idx > 0) {
                                                HorizontalDivider(
                                                    thickness = HandadeulBorders.defaultWidth,
                                                    color = extendedColors.divider,
                                                )
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
                                                    .clickable { onSeekTo(ts.offsetMs) }
                                                    .padding(start = HandadeulSpacing.xs),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                            ) {
                                                Text(
                                                    text = formatDurationMs(ts.offsetMs),
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontFeatureSettings = "tnum",
                                                    ),
                                                    color = colorScheme.primary,
                                                )
                                                Text(
                                                    text = ts.note.orEmpty(),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(HandadeulSizes.minTouchTarget)
                                                        .clip(CircleShape)
                                                        .clickable { onDeleteTimestamp(ts.id) }
                                                        .padding(end = HandadeulSpacing.xs),
                                                    contentAlignment = Alignment.CenterEnd,
                                                ) {
                                                    Icon(
                                                        painter = painterResource(Res.drawable.ic_close),
                                                        contentDescription = "타임스탬프 삭제",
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
                }

                val reflectionNotesSection: @Composable () -> Unit = {
                    // 4. 말씀 묵상 · 구역 나눔 (단일 통합 카드 + 자동 저장 표시)
                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                        SermonSectionHeader(
                            title = "말씀 묵상 · 구역 나눔",
                            trailingContent = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                ) {
                                    Text(
                                        text = "자동 저장",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Normal,
                                        ),
                                        color = extendedColors.textMuted,
                                    )
                                    CompositionLocalProvider(
                                        LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                                    ) {
                                        Surface(
                                            onClick = { showSmallGroupShareSheet = true },
                                            shape = HandadeulRadii.Chip,
                                            color = colorScheme.primaryContainer,
                                            border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.primary),
                                            tonalElevation = HandadeulElevation.flat,
                                            shadowElevation = HandadeulElevation.flat,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(
                                                    horizontal = HandadeulSpacing.sm,
                                                    vertical = HandadeulSpacing.xxs,
                                                ),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                                            ) {
                                                Icon(
                                                    painter = painterResource(Res.drawable.ic_share),
                                                    contentDescription = null,
                                                    tint = colorScheme.primary,
                                                    modifier = Modifier.size(HandadeulSizes.iconInline),
                                                )
                                                Text(
                                                    text = "나눔 공유",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colorScheme.primary,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(HandadeulRadii.lg),
                            color = colorScheme.surface,
                            border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                            tonalElevation = HandadeulElevation.flat,
                            shadowElevation = HandadeulElevation.flat,
                        ) {
                            Column(
                                modifier = Modifier.padding(HandadeulSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                                    Text(
                                        text = "적용 한 줄 · 구역 나눔",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                    SermonMultilineField(
                                        value = applicationDraft,
                                        onValueChange = {
                                            applicationDraft = it
                                            onUpdateNotes(it, prayerDraft)
                                        },
                                        placeholder = "오늘 말씀의 핵심 적용이나 구역 나눔을 적어보세요.",
                                    )
                                }
                                HorizontalDivider(
                                    thickness = HandadeulBorders.defaultWidth,
                                    color = extendedColors.divider,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                                    Text(
                                        text = "기도제목",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                    SermonMultilineField(
                                        value = prayerDraft,
                                        onValueChange = {
                                            prayerDraft = it
                                            onUpdateNotes(applicationDraft, it)
                                        },
                                        placeholder = "말씀을 붙들고 드리는 기도제목을 남겨보세요.",
                                    )
                                }
                            }
                        }
                    }
                }

                val transcriptSection: @Composable () -> Unit = {
                    // 5. Phase 5.3: 설교 전사 (실시간 받아쓰기 · 문단 타임스탬프 점프 · 전사 내 검색)
                    SermonTranscriptSection(
                        sermonId = detail.sermon.id,
                        sourceLanguageCode = detail.sermon.sourceLang,
                        transcriptText = detail.sermon.transcriptText.orEmpty(),
                        speechSnapshot = speechSnapshot,
                        offlineModelInfo = uiState.offlineModelInfo,
                        onToggleDictation = onToggleDictation,
                        onTranscriptChange = onUpdateTranscript,
                        onSeekToTimestamp = onSeekTo,
                        onCopyTranscript = { text ->
                            clipboardManager.setText(AnnotatedString(text))
                            onShowDetailSnackbar("전사 원문을 복사했어요.")
                        },
                        activePlaybackPositionMs = if (playbackSnapshot.audioPath == detail.sermon.audioPath) {
                            currentPosMs
                        } else {
                            null
                        },
                        isAudioPlaying = isThisPlaying,
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .horizontalSafeDrawingPadding(),
                ) {
                    val isWideDetail = maxWidth >= HandadeulSizes.adaptiveWideBreakpoint
                    LaunchedEffect(isWideDetail) {
                        isWideLayout = isWideDetail
                    }
                    if (isWideDetail) {
                        AdaptiveContentContainer(
                            maxWidth = HandadeulSizes.dashboardMaxWidth,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        horizontal = HandadeulSpacing.screenHorizontal,
                                        vertical = HandadeulSpacing.md,
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg),
                            ) {
                                // 좌측 0.45f: 오디오 플레이어 + 연결 본문 + 타임스탬프 메모
                                Column(
                                    modifier = Modifier
                                        .weight(0.45f)
                                        .fillMaxHeight()
                                        .verticalScroll(leftPaneScrollState),
                                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg),
                                ) {
                                    audioPlayerCard()
                                    connectedPassagesSection()
                                    timestampsSection()
                                }
                                // 우측 0.55f: 설교 전사 + 말씀 묵상/구역 나눔
                                Column(
                                    modifier = Modifier
                                        .weight(0.55f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg),
                                ) {
                                    transcriptSection()
                                    reflectionNotesSection()
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                                .padding(
                                    horizontal = HandadeulSpacing.screenHorizontal,
                                    vertical = HandadeulSpacing.md,
                                ),
                            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg),
                        ) {
                            audioPlayerCard()
                            connectedPassagesSection()
                            timestampsSection()
                            reflectionNotesSection()
                            transcriptSection()
                            if (!isImeVisible) {
                                Spacer(modifier = Modifier.height(HandadeulSizes.miniPlayerHeight))
                            }
                        }
                    }
                }

                // 인라인 다국어 성경 본문 미리보기 바텀시트 (화면 이탈 없음 · 전체 범위 표시)
                val preview = uiState.inlinePreview
                if (preview != null) {
                    HandadeulBottomSheet(
                        onDismissRequest = onDismissPassagePreview,
                        isFormSheet = true,
                        iconRes = Res.drawable.ic_book_2,
                        iconTint = colorScheme.primary,
                        title = preview.passage.displayLabel.ifBlank {
                            "${preview.bookName} ${preview.passage.chapter}장"
                        },
                    ) {
                        val isCrossChapter = preview.passage.chapterEnd != null &&
                            preview.passage.chapterEnd != preview.passage.chapter
                        Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                            preview.verses.forEach { pv ->
                                val versePrefix = if (isCrossChapter) "${pv.chapter}:${pv.verse}" else "${pv.verse}"
                                Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs)) {
                                    Text(
                                        text = "$versePrefix ${pv.primaryText}",
                                        style = HandadeulTheme.scriptureTypography.scriptureBody.copy(
                                            fontSize = HandadeulTheme.scriptureTypography.scriptureBody.fontSize * scriptureScale,
                                            lineHeight = HandadeulTheme.scriptureTypography.scriptureBody.lineHeight * scriptureScale,
                                        ),
                                        color = colorScheme.onSurface,
                                    )
                                    if (!pv.secondaryText.isNullOrBlank()) {
                                        Text(
                                            text = pv.secondaryText,
                                            style = HandadeulTheme.scriptureTypography.scriptureSecondary.copy(
                                                fontSize = HandadeulTheme.scriptureTypography.scriptureSecondary.fontSize * scriptureScale,
                                                lineHeight = HandadeulTheme.scriptureTypography.scriptureSecondary.lineHeight * scriptureScale,
                                            ),
                                            color = colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            HandadeulButton(
                                text = "성경 탭에서 열기",
                                onClick = {
                                    onDismissPassagePreview()
                                    onOpenPassageInBible(
                                        preview.passage.bookId,
                                        preview.passage.chapter,
                                        preview.passage.verseStart,
                                    )
                                },
                                variant = HandadeulButtonVariant.Confirm,
                                compactShape = true,
                            )
                        }
                    }
                }

                // 설교 메타 수정 시트
                if (showEditSheet) {
                    var editTitle by remember(detail.sermon.id) { mutableStateOf(detail.sermon.title) }
                    var editSpeaker by remember(detail.sermon.id) { mutableStateOf(detail.sermon.speaker.orEmpty()) }
                    var editType by remember(detail.sermon.id) { mutableStateOf(detail.sermon.worshipType) }
                    HandadeulBottomSheet(
                        onDismissRequest = { showEditSheet = false },
                        isFormSheet = true,
                        title = "설교 정보 수정",
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                            Text(
                                text = "예배 종류",
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.onSurfaceVariant,
                            )
                            WorshipTypeHorizontalRow(
                                types = uiState.availableWorshipTypes,
                                selected = editType,
                                includeAllOption = false,
                                onSelect = { selected ->
                                    if (selected != null) editType = selected
                                },
                                onAddCustomType = onAddCustomWorshipType,
                                onRemoveCustomType = onRemoveCustomWorshipType,
                            )
                            HandadeulTextField(
                                value = editTitle,
                                onValueChange = { editTitle = it },
                                label = "설교 제목",
                                placeholder = "설교 제목",
                                singleLine = true,
                                compact = true,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                                HandadeulTextField(
                                    value = editSpeaker,
                                    onValueChange = { editSpeaker = it },
                                    label = "설교자",
                                    placeholder = "설교자 이름",
                                    singleLine = true,
                                    compact = true,
                                )
                                if (uiState.recentSpeakers.isNotEmpty()) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        items(
                                            items = uiState.recentSpeakers,
                                            key = { it },
                                            contentType = { "recent_speaker_chip" },
                                        ) { name ->
                                            ClipChip(
                                                text = name,
                                                selected = editSpeaker == name,
                                                onClick = { editSpeaker = name },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        HandadeulSheetActionRow(
                            cancelText = "취소",
                            confirmText = "저장",
                            onCancel = { showEditSheet = false },
                            onConfirm = {
                                showEditSheet = false
                                onUpdateMetadata(editTitle, editSpeaker, editType)
                            },
                        )
                    }
                }

                // 구역예배 나눔 공유 시트 (Phase 6.3)
                val shareDetail = successState?.detail
                if (showSmallGroupShareSheet && shareDetail != null) {
                    val sharePreviewText = remember(
                        shareDetail,
                        applicationDraft,
                        prayerDraft,
                        shareOptions,
                    ) {
                        SmallGroupShareFormatter.format(
                            detail = shareDetail,
                            worshipTypeLabel = shareDetail.sermon.worshipType.label,
                            applicationNoteOverride = applicationDraft,
                            prayerRequestOverride = prayerDraft,
                            options = shareOptions,
                        )
                    }
                    HandadeulBottomSheet(
                        onDismissRequest = { showSmallGroupShareSheet = false },
                        isFormSheet = true,
                        iconRes = Res.drawable.ic_share,
                        iconTint = colorScheme.primary,
                        title = "구역예배 나눔 공유",
                    ) {
                        Text(
                            text = "공유할 항목을 선택한 뒤 복사하거나 카카오톡으로 전달해보세요.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extendedColors.textMuted,
                        )
                        CompositionLocalProvider(
                            LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                            ) {
                                val toggles = listOf(
                                    Triple("본문", shareOptions.includePassages) {
                                        shareOptions = shareOptions.copy(includePassages = !shareOptions.includePassages)
                                    },
                                    Triple("적용·나눔", shareOptions.includeApplication) {
                                        shareOptions = shareOptions.copy(includeApplication = !shareOptions.includeApplication)
                                    },
                                    Triple("기도제목", shareOptions.includePrayer) {
                                        shareOptions = shareOptions.copy(includePrayer = !shareOptions.includePrayer)
                                    },
                                    Triple("타임스탬프", shareOptions.includeTimestamps) {
                                        shareOptions = shareOptions.copy(includeTimestamps = !shareOptions.includeTimestamps)
                                    },
                                )
                                toggles.forEach { (label, checked, onToggle) ->
                                    Surface(
                                        onClick = onToggle,
                                        shape = HandadeulRadii.Chip,
                                        color = if (checked) colorScheme.primaryContainer else colorScheme.surface,
                                        border = BorderStroke(
                                            width = HandadeulBorders.defaultWidth,
                                            color = if (checked) colorScheme.primary else colorScheme.outlineVariant,
                                        ),
                                        tonalElevation = HandadeulElevation.flat,
                                        shadowElevation = HandadeulElevation.flat,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal,
                                            ),
                                            color = if (checked) colorScheme.primary else extendedColors.textMuted,
                                            maxLines = 1,
                                            modifier = Modifier.padding(
                                                horizontal = HandadeulSpacing.sm,
                                                vertical = HandadeulSpacing.xs,
                                            ),
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(HandadeulRadii.md),
                            color = colorScheme.surface,
                            border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                            tonalElevation = HandadeulElevation.flat,
                            shadowElevation = HandadeulElevation.flat,
                        ) {
                            Text(
                                text = sharePreviewText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurface,
                                modifier = Modifier.padding(HandadeulSpacing.md),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HandadeulButton(
                                text = "복사",
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(sharePreviewText))
                                    showSmallGroupShareSheet = false
                                    onShowDetailSnackbar("구역 나눔 노트를 복사했어요.")
                                },
                                variant = HandadeulButtonVariant.Default,
                                compactShape = true,
                                fillWidth = false,
                            )
                            HandadeulButton(
                                text = "공유하기",
                                onClick = {
                                    val shareTitle = shareDetail.sermon.title
                                        ?.takeIf { it.isNotBlank() }
                                        ?: "구역예배 말씀 나눔"
                                    showSmallGroupShareSheet = false
                                    onShareSmallGroupNote(shareTitle, sharePreviewText)
                                },
                                variant = HandadeulButtonVariant.Confirm,
                                compactShape = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // 삭제 확인 시트
                if (showDeleteSheet) {
                    HandadeulBottomSheet(
                        onDismissRequest = { showDeleteSheet = false },
                        isFormSheet = true,
                        iconRes = Res.drawable.ic_delete_forever,
                        iconTint = colorScheme.error,
                        title = "이 설교 기록을 삭제할까요?",
                    ) {
                        Text(
                            text = "연결된 본문 정보와 타임스탬프, 기도제목이 모두 삭제됩니다.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colorScheme.onSurfaceVariant,
                        )
                        HandadeulSheetActionRow(
                            cancelText = "취소",
                            confirmText = "삭제",
                            isDestructive = true,
                            onCancel = { showDeleteSheet = false },
                            onConfirm = {
                                showDeleteSheet = false
                                onDeleteSermon()
                            },
                        )
                    }
                }
            }
        }
    }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HandadeulToastHost(
                toast = detailSnackbarMessage?.let { HandadeulToastData(message = it) },
                modifier = Modifier.padding(HandadeulSpacing.md),
            )
            AnimatedVisibility(
                visible = showCompactPlayer && successState != null,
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
                        durationMillis = HandadeulMotion.DurationFast,
                        easing = HandadeulMotion.EaseOutStrong,
                    ),
                ),
            ) {
                val activeDetail = successState?.detail
                if (activeDetail != null) {
                    val isPlayingCompact = playbackSnapshot.audioPath == activeDetail.sermon.audioPath &&
                        playbackSnapshot.isPlaying
                    val compactPosMs = if (playbackSnapshot.audioPath == activeDetail.sermon.audioPath) {
                        playbackSnapshot.positionMs
                    } else {
                        0L
                    }
                    val compactDurMs = if (playbackSnapshot.audioPath == activeDetail.sermon.audioPath &&
                        playbackSnapshot.durationMs > 0L
                    ) {
                        playbackSnapshot.durationMs
                    } else {
                        activeDetail.sermon.durationMs.coerceAtLeast(1L)
                    }
                    SermonCompactBottomPlayer(
                        positionMs = compactPosMs,
                        durationMs = compactDurMs,
                        speed = playbackSnapshot.speed,
                        isPlaying = isPlayingCompact,
                        onCycleSpeed = onCycleSpeed,
                        onSkipBack = { onSkipBy(-10_000L) },
                        onTogglePlayPause = onTogglePlayPause,
                        onSkipForward = { onSkipBy(10_000L) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SermonCompactBottomPlayer(
    positionMs: Long,
    durationMs: Long,
    speed: Float,
    isPlaying: Boolean,
    onCycleSpeed: () -> Unit,
    onSkipBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipForward: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val progress = (positionMs.toFloat() / durationMs.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colorScheme.surface,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = HandadeulBorders.defaultWidth,
                color = extendedColors.divider,
            )
            // 상단 2dp 실시간 재생 진행 바
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HandadeulSizes.indicatorHeight)
                    .background(extendedColors.progressTrack),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = progress)
                        .height(HandadeulSizes.indicatorHeight)
                        .background(colorScheme.primary),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalSafeDrawingPadding()
                    .defaultMinSize(minHeight = HandadeulSizes.miniPlayerHeight)
                    .padding(
                        start = HandadeulSpacing.screenHorizontal,
                        end = HandadeulSpacing.sm,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                ) {
                    Text(
                        text = "${formatDurationMs(positionMs)} / ${formatDurationMs(durationMs)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                    )
                    CompositionLocalProvider(
                        LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                    ) {
                        Surface(
                            onClick = onCycleSpeed,
                            shape = HandadeulRadii.Chip,
                            color = extendedColors.surfaceSubtle,
                            tonalElevation = HandadeulElevation.flat,
                            shadowElevation = HandadeulElevation.flat,
                        ) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight)
                                    .padding(horizontal = HandadeulSpacing.sm),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${speed}x",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                ) {
                    IconButton(
                        onClick = onSkipBack,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_replay_10),
                            contentDescription = "10초 뒤로",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = colorScheme.onSurface,
                        )
                    }
                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = colorScheme.primary,
                        contentColor = colorScheme.onPrimary,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                        modifier = Modifier.size(HandadeulSizes.utilityBarPillHeight),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(
                                    if (isPlaying) Res.drawable.ic_pause else Res.drawable.ic_play_arrow,
                                ),
                                contentDescription = if (isPlaying) "일시정지" else "재생",
                                modifier = Modifier.size(HandadeulSizes.iconDefault),
                                tint = colorScheme.onPrimary,
                            )
                        }
                    }
                    IconButton(
                        onClick = onSkipForward,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_forward_10),
                            contentDescription = "10초 앞으로",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestedPassageChip(
    label: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    Surface(
        onClick = onClick,
        shape = HandadeulRadii.Chip,
        color = extendedColors.surfaceSubtle,
        border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outline),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight)
                .padding(
                    horizontal = HandadeulSpacing.sm,
                    vertical = HandadeulSpacing.xxs,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_add),
                contentDescription = null,
                modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                tint = colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SermonSectionHeader(
    title: String,
    badge: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight)
            .padding(horizontal = HandadeulSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onBackground,
            )
            if (!badge.isNullOrBlank()) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = colorScheme.primary,
                )
            }
        }
        trailingContent?.invoke()
    }
}

@Composable
private fun SermonMultilineField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val clipboardManager = LocalClipboardManager.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = HandadeulSizes.sermonNoteMinHeight),
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = extendedColors.surfaceSubtle,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Box(modifier = Modifier.padding(HandadeulSpacing.md)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textMuted,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colorScheme.onSurface),
                cursorBrush = SolidColor(colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = HandadeulSizes.sermonNoteMinHeight),
            )
        }
    }
}

@Preview
@Composable
private fun SermonDetailLightPreview() {
    HandadeulTheme(darkTheme = false) {
        SermonDetailScreen(
            uiState = SermonDetailUiState.Success(
                detail = sampleSermonDetail(),
                recentSpeakers = listOf("김목사님", "이목사님"),
            ),
            playbackSnapshot = PlaybackSnapshot(durationMs = 2_412_000L, positionMs = 412_000L),
            onNavigateBack = {},
            onTogglePlayPause = {},
            onSeekTo = {},
            onSkipBy = {},
            onCycleSpeed = {},
            onAddTimestamp = {},
            onDeleteTimestamp = {},
            onOpenPassagePicker = {},
            onPreviewPassage = {},
            onDismissPassagePreview = {},
            onRemovePassage = {},
            onOpenPassageInBible = { _, _, _ -> },
            onUpdateMetadata = { _, _, _ -> },
            onUpdateNotes = { _, _ -> },
            onDeleteSermon = {},
            onRetry = {},
        )
    }
}

@Preview
@Composable
private fun SermonDetailDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        SermonDetailScreen(
            uiState = SermonDetailUiState.Success(
                detail = sampleSermonDetail(),
                inlinePreview = InlineScripturePreview(
                    passage = SermonPassageRef("p1", "s1", 2, 25, 10, 10, displayLabel = "출애굽기 25:10"),
                    bookName = "출애굽기",
                    verses = listOf(
                        ParallelVerse(
                            2,
                            25,
                            10,
                            "그들은 조각목으로 궤를 짜되 길이는 두 규빗 반, 너비는 한 규빗 반, 높이는 한 규빗 반이 되게 하고",
                            "Тэд хуайс модоор хоёр тохой хагас урт, нэг тохой хагас өргөн, нэг тохой хагас өндөртэй авдар хийг.",
                        ),
                    ),
                ),
            ),
            playbackSnapshot = PlaybackSnapshot(isPlaying = true, durationMs = 2_412_000L, positionMs = 412_000L),
            onNavigateBack = {},
            onTogglePlayPause = {},
            onSeekTo = {},
            onSkipBy = {},
            onCycleSpeed = {},
            onAddTimestamp = {},
            onDeleteTimestamp = {},
            onOpenPassagePicker = {},
            onPreviewPassage = {},
            onDismissPassagePreview = {},
            onRemovePassage = {},
            onOpenPassageInBible = { _, _, _ -> },
            onUpdateMetadata = { _, _, _ -> },
            onUpdateNotes = { _, _ -> },
            onDeleteSermon = {},
            onRetry = {},
        )
    }
}

private fun sampleSermonDetail() = SermonDetailData(
    sermon = SermonRecordingItem(
        id = "s1",
        title = "광야에서 길을 내시는 하나님",
        speaker = "김목사님",
        worshipType = WorshipType.SUNDAY,
        audioPath = "",
        durationMs = 2_412_000L,
        recordedAt = 100L,
        applicationNote = "이번 주 매일 아침 10분 말씀 묵상으로 시작하기.",
        prayerRequest = "구역 식구들의 건강과 가정의 평안을 위해.",
    ),
    passages = listOf(
        SermonPassageRef("p1", "s1", 2, 25, 10, 11, displayLabel = "출애굽기 25:10~11"),
    ),
    timestamps = listOf(
        SermonTimestampItem("t1", "s1", 252_000L, "04:12", "성막 설계의 의미"),
        SermonTimestampItem("t2", "s1", 910_000L, "15:10", "광야에서의 동행"),
    ),
)

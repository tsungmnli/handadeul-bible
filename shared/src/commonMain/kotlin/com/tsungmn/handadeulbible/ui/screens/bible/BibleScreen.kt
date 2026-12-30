package com.tsungmn.handadeulbible.ui.screens.bible

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.BookIntroSection
import com.tsungmn.handadeulbible.domain.model.BookIntroduction
import com.tsungmn.handadeulbible.domain.model.TranslationInfo
import com.tsungmn.handadeulbible.domain.model.VisualMediaAttachment
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulBottomSheet
import com.tsungmn.handadeulbible.ui.components.HandadeulButton
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulErrorState
import com.tsungmn.handadeulbible.ui.components.HandadeulSheetActionRow
import com.tsungmn.handadeulbible.ui.components.HandadeulSkeletonCard
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.components.HandadeulToastData
import com.tsungmn.handadeulbible.ui.components.HandadeulToastHost
import com.tsungmn.handadeulbible.ui.components.VerseBlock
import com.tsungmn.handadeulbible.ui.components.VerseSelectionMode
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulScriptType
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import com.tsungmn.handadeulbible.ui.theme.VerseHighlightColor
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_add
import handadeul_bible.shared.generated.resources.ic_block
import handadeul_bible.shared.generated.resources.ic_book_2
import handadeul_bible.shared.generated.resources.ic_bookmark
import handadeul_bible.shared.generated.resources.ic_chevron_backward
import handadeul_bible.shared.generated.resources.ic_chevron_forward
import handadeul_bible.shared.generated.resources.ic_close
import handadeul_bible.shared.generated.resources.ic_content_copy
import handadeul_bible.shared.generated.resources.ic_edit
import handadeul_bible.shared.generated.resources.ic_import_contacts
import handadeul_bible.shared.generated.resources.ic_ink_highlighter
import handadeul_bible.shared.generated.resources.ic_keyboard_arrow_down
import handadeul_bible.shared.generated.resources.ic_keyboard_double_arrow_down
import handadeul_bible.shared.generated.resources.ic_lightbulb
import handadeul_bible.shared.generated.resources.ic_pause
import handadeul_bible.shared.generated.resources.ic_play_arrow
import handadeul_bible.shared.generated.resources.ic_remove
import handadeul_bible.shared.generated.resources.ic_search
import handadeul_bible.shared.generated.resources.ic_share
import handadeul_bible.shared.generated.resources.ic_text_decrease
import handadeul_bible.shared.generated.resources.ic_text_increase
import handadeul_bible.shared.generated.resources.ic_visibility
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private val AUTO_SCROLL_SPEEDS = listOf(0.5f, 1.0f, 1.5f, 2.0f, 2.5f)
private const val AUTO_SCROLL_DEFAULT_INDEX = 1 // 1.0x
private const val AUTO_SCROLL_BASE_DP_PER_SEC = 44f
private const val AUTO_SCROLL_MAX_DT_SEC = 0.05f
private const val TOOLBAR_HIDE_DRAG_DP = 48f
private const val TOOLBAR_SHOW_DRAG_DP = 32f

/**
 * 한다들성경 다국어 병렬 성경 리더 화면 (Phase 2.5a)
 * - 상단 유틸리티 바: 이전/다음 장, 자동 스크롤(속도·일시정지·종료), 글자 크기, 검색 직행
 * - 본문 스크롤 시 유틸리티 바 자동 접힘으로 가시 영역 확보
 * - 1장 상단 `성경 이해하기` 배너 + 2장 이상 헤더 `lightbulb` 이중 진입
 * - 구절 선택 시 하단 고정 액션 바(6색 하이라이트 팔레트 + 지우기 + 5종 액션)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleScreen(
    uiState: BibleUiState,
    baseScriptureScale: Float,
    onOpenPassage: (bookId: Int, chapter: Int, targetVerse: Int?) -> Unit,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onToggleVerseSelection: (Int) -> Unit,
    onClearSelection: () -> Unit,
    onToggleBookmarkSelected: () -> Unit,
    onApplyHighlightColor: (String?) -> Unit,
    onSaveMemoForSelected: (String) -> Unit,
    onBuildCopyTextForSelected: () -> String?,
    onIncreaseFontScale: () -> Unit,
    onDecreaseFontScale: () -> Unit,
    onOpenSearchPage: () -> Unit,
    onOpenSearchInQueryMode: () -> Unit,
    onOpenTranslationsPage: () -> Unit,
    onOpenBookIntroPage: () -> Unit,
    onOpenSheet: (BibleActiveSheet, VisualMediaAttachment?) -> Unit,
    onDismissSheet: () -> Unit,
    onClearSnackbar: () -> Unit,
    onUndoSnackbar: () -> Unit = {},
    onShowMessage: (String) -> Unit,
    onAutoScrollActiveChanged: (Boolean) -> Unit = {},
    stopAutoScrollSignal: Int = 0,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var utilityBarVisible by remember { mutableStateOf(true) }
    var isAutoScrolling by remember { mutableStateOf(false) }
    var isAutoScrollPaused by remember { mutableStateOf(false) }
    var autoScrollSpeedIndex by remember { mutableIntStateOf(AUTO_SCROLL_DEFAULT_INDEX) }

    // 0프레임 지연을 위해 상태 변경과 동시에 상단 NavGraph(하단 탭 바)에 즉시 통지
    fun updateAutoScroll(active: Boolean, paused: Boolean = false) {
        val changed = isAutoScrolling != active
        isAutoScrolling = active
        isAutoScrollPaused = paused
        if (changed) onAutoScrollActiveChanged(active)
    }

    LaunchedEffect(stopAutoScrollSignal) {
        if (stopAutoScrollSignal > 0 && isAutoScrolling) {
            updateAutoScroll(active = false, paused = false)
        }
    }

    val successContent = (uiState as? BibleUiState.Success)?.content
    val hasHeaderIntroIcon = successContent != null &&
        successContent.chapter > 1 &&
        successContent.bookIntroduction != null
    val isUtilityBarExpanded = successContent != null &&
        utilityBarVisible &&
        !isAutoScrolling &&
        successContent.selectedVerses.isEmpty()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 상단 2-pill 헤더: [책·장 ▾] + [1차/2차 역본 ▾] + (2장 이상) 이해하기
            BibleReaderTopBar(
                title = when (uiState) {
                    is BibleUiState.Success -> "${uiState.content.currentBook.fullName} ${uiState.content.chapter}장"
                    else -> "성경"
                },
                primaryTranslationName = successContent?.primaryTranslation?.name,
                secondaryTranslationName = successContent?.secondaryTranslation?.name,
                showIntroAction = hasHeaderIntroIcon,
                isUtilityBarExpanded = isUtilityBarExpanded,
                onTitleClick = {
                    if (uiState is BibleUiState.Success) {
                        onOpenSearchPage()
                    }
                },
                onOpenIntro = onOpenBookIntroPage,
                onOpenTranslations = {
                    if (uiState is BibleUiState.Success) {
                        onOpenTranslationsPage()
                    }
                },
            )

            when (uiState) {
                is BibleUiState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(HandadeulSpacing.screenHorizontal),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                    ) {
                        repeat(4) { HandadeulSkeletonCard() }
                    }
                }

                is BibleUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HandadeulSpacing.screenHorizontal),
                    ) {
                        HandadeulErrorState(
                            title = "성경을 불러오지 못했어요",
                            description = uiState.message,
                            onRetry = onRetry,
                        )
                    }
                }

                is BibleUiState.Success -> {
                    val content = uiState.content
                    val listState = rememberLazyListState()
                    val density = LocalDensity.current

                    // 장 이동 시 자동 스크롤 종료 및 유틸리티 바 복귀
                    LaunchedEffect(content.currentBook.bookId, content.chapter) {
                        updateAutoScroll(active = false, paused = false)
                        utilityBarVisible = true
                    }

                    // 타깃 절로 점프
                    LaunchedEffect(content.currentBook.bookId, content.chapter, content.highlightedVerseNumber) {
                        val target = content.highlightedVerseNumber ?: return@LaunchedEffect
                        val idx = content.verses.indexOfFirst { it.verseNumber == target }
                        if (idx >= 0) {
                            val headerOffset = if (content.chapter == 1 && content.bookIntroduction != null) 1 else 0
                            listState.animateScrollToItem(idx + headerOffset)
                        }
                    }

                    val currentIsAutoScrolling by rememberUpdatedState(isAutoScrolling)
                    val hideThresholdPx = with(density) { TOOLBAR_HIDE_DRAG_DP * this.density }
                    val showThresholdPx = with(density) { TOOLBAR_SHOW_DRAG_DP * this.density }

                    // 사용자 실제 손가락 드래그(UserInput)에만 반응해 툴바 접힘/펼침 제어
                    // (프로그래매틱 자동 스크롤 및 툴바 접힘으로 인한 레이아웃 높이 변화 반동 제거)
                    val toolbarNestedScroll = remember(listState, hideThresholdPx, showThresholdPx) {
                        var accumulatedDragPx = 0f
                        object : NestedScrollConnection {
                            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                if (source != NestedScrollSource.UserInput || currentIsAutoScrolling) {
                                    return Offset.Zero
                                }
                                val dy = available.y
                                if (dy == 0f) return Offset.Zero
                                if ((dy > 0f && accumulatedDragPx < 0f) || (dy < 0f && accumulatedDragPx > 0f)) {
                                    accumulatedDragPx = 0f
                                }
                                accumulatedDragPx += dy
                                if (accumulatedDragPx <= -hideThresholdPx && listState.canScrollForward) {
                                    utilityBarVisible = false
                                    accumulatedDragPx = 0f
                                } else if (accumulatedDragPx >= showThresholdPx) {
                                    utilityBarVisible = true
                                    accumulatedDragPx = 0f
                                }
                                return Offset.Zero
                            }
                        }
                    }

                    // 최상단(0, 0) 복귀 시에만 안전하게 툴바 표시
                    LaunchedEffect(listState) {
                        snapshotFlow {
                            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                        }
                            .distinctUntilChanged()
                            .collect { atTop ->
                                if (atTop) {
                                    utilityBarVisible = true
                                }
                            }
                    }

                    // 사용자 직접 드래그 시 자동 스크롤 일시정지
                    LaunchedEffect(listState.interactionSource) {
                        listState.interactionSource.interactions.collect { interaction ->
                            if (interaction is DragInteraction.Start && isAutoScrolling && !isAutoScrollPaused) {
                                isAutoScrollPaused = true
                            }
                        }
                    }

                    // 부드러운 자동 스크롤 루프
                    LaunchedEffect(isAutoScrolling, isAutoScrollPaused, autoScrollSpeedIndex) {
                        if (!isAutoScrolling || isAutoScrollPaused) return@LaunchedEffect
                        val speed = AUTO_SCROLL_SPEEDS[autoScrollSpeedIndex]
                        val pxPerSecond = with(density) {
                            (AUTO_SCROLL_BASE_DP_PER_SEC * speed * this.density)
                        }
                        var lastFrameNanos = 0L
                        while (isAutoScrolling && !isAutoScrollPaused) {
                            val dtSec = withFrameNanos { frameNanos ->
                                val dt = if (lastFrameNanos == 0L) 0f else (frameNanos - lastFrameNanos) / 1_000_000_000f
                                lastFrameNanos = frameNanos
                                dt.coerceIn(0f, AUTO_SCROLL_MAX_DT_SEC)
                            }
                            if (dtSec > 0f) {
                                if (!listState.canScrollForward) {
                                    // 장 끝 도달 시 상단 툴바를 강제로 꺼내지 않고 조용히 자동 스크롤만 종료
                                    updateAutoScroll(active = false, paused = false)
                                    break
                                }
                                listState.scrollBy(pxPerSecond * dtSec)
                            }
                        }
                    }

                    // 상단 유틸리티 바 (스크롤/자동 스크롤/구절 선택 시 자동 접힘)
                    AnimatedVisibility(
                        visible = isUtilityBarExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        BibleUtilityBar(
                            canGoPrevious = content.chapter > 1,
                            canGoNext = content.chapter < content.currentBook.chapterCount,
                            onPreviousChapter = onPreviousChapter,
                            onNextChapter = onNextChapter,
                            onStartAutoScroll = {
                                if (!listState.canScrollForward) {
                                    onShowMessage("이미 이 장의 마지막이에요.")
                                } else {
                                    updateAutoScroll(active = true, paused = false)
                                }
                            },
                            onDecreaseFont = onDecreaseFontScale,
                            onIncreaseFont = onIncreaseFontScale,
                            onSearchClick = onOpenSearchInQueryMode,
                        )
                    }

                    // 장 스크롤 진행 바 (2dp 절제된 헤어라인 모션)
                    val targetProgress = remember(
                        listState.firstVisibleItemIndex,
                        listState.firstVisibleItemScrollOffset,
                        listState.canScrollForward,
                        content.verses.size,
                    ) {
                        val total = listState.layoutInfo.totalItemsCount
                        when {
                            total <= 0 -> 0f
                            !listState.canScrollForward && listState.canScrollBackward -> 1f
                            else -> {
                                val visibleCount = listState.layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
                                val scrollable = (total - visibleCount).coerceAtLeast(1)
                                (listState.firstVisibleItemIndex.toFloat() / scrollable.toFloat()).coerceIn(0f, 1f)
                            }
                        }
                    }
                    val animatedProgress by animateFloatAsState(
                        targetValue = targetProgress,
                        animationSpec = tween(durationMillis = 150),
                        label = "bibleScrollProgress",
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(HandadeulSizes.indicatorHeight)
                            .background(HandadeulTheme.colors.divider),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress)
                                .height(HandadeulSizes.indicatorHeight)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)),
                        )
                    }

                    if (content.verses.isEmpty()) {
                        HandadeulEmptyState(
                            iconRes = Res.drawable.ic_book_2,
                            title = "아직 등록되지 않은 장이에요",
                            description = "샘플 데이터는 창세기 1장, 출애굽기 25장, 잠언 16장, 전도서 1장에서 확인할 수 있어요.",
                            actionText = "창세기 1장으로 이동",
                            onActionClick = { onOpenPassage(1, 1, null) },
                        )
                    } else {
                        val selectionActive = content.selectedVerses.isNotEmpty()
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(toolbarNestedScroll),
                            contentPadding = PaddingValues(
                                start = HandadeulSpacing.sm,
                                end = HandadeulSpacing.sm,
                                top = HandadeulSpacing.sm,
                                bottom = if (selectionActive) {
                                    HandadeulSizes.bottomBarHeight + HandadeulSpacing.xxl + HandadeulSpacing.xl + navBarBottom
                                } else {
                                    HandadeulSizes.bottomBarHeight + HandadeulSpacing.xl + navBarBottom
                                },
                            ),
                            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                        ) {
                            // 1장에만 본문 상단 `성경 이해하기` 배너 표시
                            if (content.chapter == 1 && content.bookIntroduction != null) {
                                item(key = "chapter_intro_banner") {
                                    BookIntroBanner(
                                        title = content.bookIntroduction.title,
                                        onClick = onOpenBookIntroPage,
                                        modifier = Modifier.padding(
                                            horizontal = HandadeulSpacing.xs,
                                            vertical = HandadeulSpacing.xs,
                                        ),
                                    )
                                }
                            }

                            items(content.verses, key = { it.verseNumber }) { verse ->
                                val mode = when {
                                    !selectionActive -> VerseSelectionMode.None
                                    verse.verseNumber in content.selectedVerses -> VerseSelectionMode.Selected
                                    else -> VerseSelectionMode.Unselected
                                }
                                VerseBlock(
                                    verseNumber = verse.verseNumber,
                                    primaryText = verse.primaryText,
                                    secondaryText = verse.secondaryText,
                                    primaryScriptType = verse.primaryScriptType,
                                    secondaryScriptType = verse.secondaryScriptType,
                                    selectionMode = mode,
                                    isBookmarked = verse.isBookmarked,
                                    highlightColorKey = verse.highlightColorKey,
                                    memoCount = verse.memoCount,
                                    memoGroupPosition = verse.memoGroupPosition,
                                    hasVisualMedia = verse.hasVisualMedia,
                                    relatedSermonCount = verse.relatedSermonCount,
                                    fontScaleMultiplier = content.userFontScale * baseScriptureScale,
                                    onClick = {
                                        if (isAutoScrolling) {
                                            updateAutoScroll(active = false, paused = false)
                                        }
                                        onToggleVerseSelection(verse.verseNumber)
                                    },
                                    onLongClick = {
                                        if (isAutoScrolling) {
                                            updateAutoScroll(active = false, paused = false)
                                        }
                                        onToggleVerseSelection(verse.verseNumber)
                                    },
                                    onVisualMediaClick = {
                                        val attachment = content.chapterMediaAttachments.firstOrNull {
                                            verse.verseNumber in it.verseStart..it.verseEnd
                                        }
                                        onOpenSheet(BibleActiveSheet.VisualMedia, attachment)
                                    },
                                    onMemoClick = { onOpenSheet(BibleActiveSheet.MemoEditor, null) },
                                )
                            }

                            item(key = "chapter_nav_footer") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = HandadeulSpacing.sm,
                                            vertical = HandadeulSpacing.lg,
                                        ),
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                ) {
                                    HandadeulButton(
                                        text = "이전 장",
                                        onClick = onPreviousChapter,
                                        variant = HandadeulButtonVariant.Default,
                                        compactShape = true,
                                        enabled = content.chapter > 1,
                                        modifier = Modifier.weight(1f),
                                    )
                                    HandadeulButton(
                                        text = "다음 장",
                                        onClick = onNextChapter,
                                        variant = HandadeulButtonVariant.Default,
                                        compactShape = true,
                                        enabled = content.chapter < content.currentBook.chapterCount,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    // 스낵바 자동 해제
                    val msg = content.snackbarMessage
                    if (msg != null) {
                        LaunchedEffect(msg) {
                            kotlinx.coroutines.delay(2000L)
                            onClearSnackbar()
                        }
                    }

                    // 모달 최소화: 3D 메타 미리보기 & 메모 작성(Step B에서 전용 전체 페이지 리치 에디터로 업그레이드 예정)
                    when (content.activeSheet) {
                        BibleActiveSheet.VisualMedia -> {
                            val attachment = content.selectedMediaAttachment
                            HandadeulBottomSheet(
                                onDismissRequest = onDismissSheet,
                                isFormSheet = true,
                                iconRes = Res.drawable.ic_visibility,
                                iconTint = MaterialTheme.colorScheme.primary,
                                title = "3D 성경 시각화 (Phase 7 예정)",
                            ) {
                                Text(
                                    text = "이 구절은 성막·성전 규빗 크기와 재료를 3D/도면으로 확인할 수 있도록 메타데이터가 연결되어 있습니다.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (attachment?.dimensionsMetaJson != null) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(HandadeulRadii.md),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = if (isDark) {
                                            BorderStroke(HandadeulBorders.defaultWidth, HandadeulTheme.colors.divider)
                                        } else null,
                                        tonalElevation = HandadeulElevation.flat,
                                        shadowElevation = HandadeulElevation.flat,
                                    ) {
                                        Text(
                                            text = "출애굽기 ${attachment.chapter}:${attachment.verseStart}~${attachment.verseEnd} · 길이 2.5규빗(약 114cm) × 너비 1.5규빗(약 69cm) × 높이 1.5규빗(약 69cm)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(HandadeulSpacing.md),
                                        )
                                    }
                                }
                                HandadeulButton(
                                    text = "닫기",
                                    onClick = onDismissSheet,
                                    variant = HandadeulButtonVariant.Confirm,
                                    compactShape = true,
                                )
                            }
                        }

                        BibleActiveSheet.MemoEditor -> {
                            var memoText by remember { mutableStateOf("") }
                            HandadeulBottomSheet(
                                onDismissRequest = onDismissSheet,
                                isFormSheet = true,
                                title = "구절 메모 작성",
                            ) {
                                HandadeulTextField(
                                    value = memoText,
                                    onValueChange = { memoText = it },
                                    placeholder = "묵상 내용을 남겨보세요",
                                    singleLine = false,
                                )
                                HandadeulSheetActionRow(
                                    cancelText = "취소",
                                    confirmText = "저장",
                                    confirmEnabled = memoText.isNotBlank(),
                                    onCancel = onDismissSheet,
                                    onConfirm = {
                                        onSaveMemoForSelected(memoText)
                                        onDismissSheet()
                                    },
                                )
                            }
                        }

                        BibleActiveSheet.None,
                        BibleActiveSheet.QuickJump,
                        BibleActiveSheet.TranslationPicker,
                        BibleActiveSheet.BookIntro,
                        -> Unit
                    }
                }
            }
        }

        // 선택된 구절이 있을 때 나타나는 하단 고정 액션 패널 (6색 하이라이트 + 5종 액션)
        val activeHighlightKeys = remember(successContent?.verses, successContent?.selectedVerses) {
            if (successContent == null) emptySet()
            else successContent.verses
                .filter { it.verseNumber in successContent.selectedVerses }
                .mapNotNull { it.highlightColorKey }
                .toSet()
        }
        val activeHighlightKey = if (activeHighlightKeys.size == 1) activeHighlightKeys.first() else null
        val anySelectedBookmarked = remember(successContent?.verses, successContent?.selectedVerses) {
            successContent?.verses?.any { it.verseNumber in successContent.selectedVerses && it.isBookmarked } == true
        }

        AnimatedVisibility(
            visible = successContent != null && successContent.selectedVerses.isNotEmpty(),
            enter = slideInVertically(
                animationSpec = tween(
                    durationMillis = 220,
                    delayMillis = 60,
                    easing = FastOutSlowInEasing,
                ),
            ) { it } + fadeIn(
                animationSpec = tween(durationMillis = 180, delayMillis = 60),
            ),
            exit = slideOutVertically(
                animationSpec = tween(
                    durationMillis = 180,
                    easing = FastOutSlowInEasing,
                ),
            ) { it } + fadeOut(
                animationSpec = tween(durationMillis = 150),
            ),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            VerseSelectionBottomPanel(
                selectedCount = successContent?.selectedVerses?.size ?: 0,
                activeHighlightKey = activeHighlightKey,
                isAnyBookmarked = anySelectedBookmarked,
                onClearSelection = onClearSelection,
                onApplyHighlightColor = onApplyHighlightColor,
                onCopy = {
                    onBuildCopyTextForSelected()?.let { copied ->
                        clipboardManager.setText(AnnotatedString(copied))
                    }
                },
                onOpenDictionary = {
                    onShowMessage("다국어 형태소 사전은 Phase 5에서 연결됩니다.")
                },
                onToggleBookmark = onToggleBookmarkSelected,
                onOpenMemo = { onOpenSheet(BibleActiveSheet.MemoEditor, null) },
                onShare = {
                    onBuildCopyTextForSelected()?.let { copied ->
                        clipboardManager.setText(AnnotatedString(copied))
                        onShowMessage("공유용 구절 텍스트를 복사했어요.")
                    }
                },
            )
        }

        // 자동 스크롤 활성 시 하단 탭 바 자리에 뜨는 슬림 컨트롤 도크 (고정 폭 5단계 속도 조절)
        AnimatedVisibility(
            visible = successContent != null && isAutoScrolling && successContent.selectedVerses.isEmpty(),
            enter = slideInVertically(
                animationSpec = tween(
                    durationMillis = 220,
                    delayMillis = 60,
                    easing = FastOutSlowInEasing,
                ),
            ) { it } + fadeIn(
                animationSpec = tween(durationMillis = 180, delayMillis = 60),
            ),
            exit = slideOutVertically(
                animationSpec = tween(
                    durationMillis = 180,
                    easing = FastOutSlowInEasing,
                ),
            ) { it } + fadeOut(
                animationSpec = tween(durationMillis = 150),
            ),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            AutoScrollBottomDock(
                speedIndex = autoScrollSpeedIndex,
                isPaused = isAutoScrollPaused,
                onDecreaseSpeed = {
                    if (autoScrollSpeedIndex > 0) autoScrollSpeedIndex--
                },
                onIncreaseSpeed = {
                    if (autoScrollSpeedIndex < AUTO_SCROLL_SPEEDS.lastIndex) autoScrollSpeedIndex++
                },
                onTogglePause = { isAutoScrollPaused = !isAutoScrollPaused },
                onClose = { updateAutoScroll(active = false, paused = false) },
            )
        }

        // 절제된 토스트/스낵바 (슬라이드 + 스케일 + 페이드 + 실행 취소 액션)
        val toastData = successContent?.snackbarMessage?.let { msg ->
            val icon = when {
                msg.contains("북마크") -> Res.drawable.ic_bookmark
                msg.contains("하이라이트") -> Res.drawable.ic_ink_highlighter
                msg.contains("복사") -> Res.drawable.ic_content_copy
                else -> null
            }
            HandadeulToastData(
                message = msg,
                iconRes = icon,
                actionLabel = successContent.snackbarActionLabel,
                onAction = if (successContent.snackbarActionLabel != null) onUndoSnackbar else null,
            )
        }
        HandadeulToastHost(
            toast = toastData,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = HandadeulSpacing.md,
                    end = HandadeulSpacing.md,
                    bottom = if (successContent?.selectedVerses?.isNotEmpty() == true) {
                        HandadeulSizes.bottomBarHeight + HandadeulSpacing.xxl + HandadeulSpacing.xl + navBarBottom
                    } else {
                        HandadeulSizes.bottomBarHeight + navBarBottom + HandadeulSpacing.md
                    },
                ),
        )
    }
}

@Composable
private fun BibleReaderTopBar(
    title: String,
    primaryTranslationName: String?,
    secondaryTranslationName: String?,
    showIntroAction: Boolean,
    isUtilityBarExpanded: Boolean,
    onTitleClick: () -> Unit,
    onOpenIntro: () -> Unit,
    onOpenTranslations: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val bottomPadding by animateDpAsState(
        targetValue = if (isUtilityBarExpanded) HandadeulSpacing.xs else HandadeulSpacing.md,
        animationSpec = tween(durationMillis = 200),
        label = "bibleHeaderBottomPad",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(extendedColors.backgroundTinted)
            .statusBarsPadding()
            .height(IntrinsicSize.Min)
            .padding(
                start = HandadeulSpacing.md,
                end = if (showIntroAction) HandadeulSpacing.xs else HandadeulSpacing.md,
                top = HandadeulSpacing.sm,
                bottom = bottomPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
    ) {
        // 좌측: 책·장 선택 필 (접힌 상태에서도 1dp 보더로 균형 유지)
        Surface(
            onClick = onTitleClick,
            shape = RoundedCornerShape(HandadeulRadii.md),
            color = colorScheme.primaryContainer,
            contentColor = colorScheme.onPrimaryContainer,
            border = BorderStroke(
                HandadeulBorders.defaultWidth,
                extendedColors.selectedButtonBorder.copy(alpha = 0.4f),
            ),
            tonalElevation = HandadeulElevation.flat,
            shadowElevation = HandadeulElevation.flat,
            modifier = Modifier
                .weight(1.05f)
                .fillMaxHeight()
                .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = HandadeulSpacing.md,
                        vertical = HandadeulSpacing.xs,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    painter = painterResource(Res.drawable.ic_keyboard_arrow_down),
                    contentDescription = "성경 장 선택",
                    modifier = Modifier.size(HandadeulSizes.iconInline),
                    tint = colorScheme.onPrimaryContainer,
                )
            }
        }

        // 우측: 1차 / 2차 역본 선택 필
        Surface(
            onClick = onOpenTranslations,
            shape = RoundedCornerShape(HandadeulRadii.md),
            color = colorScheme.surface,
            contentColor = colorScheme.onSurface,
            border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
            tonalElevation = HandadeulElevation.flat,
            shadowElevation = HandadeulElevation.flat,
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = HandadeulSpacing.sm,
                        vertical = HandadeulSpacing.xs,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = primaryTranslationName ?: "역본 선택",
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!secondaryTranslationName.isNullOrBlank()) {
                        Text(
                            text = secondaryTranslationName,
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    painter = painterResource(Res.drawable.ic_keyboard_arrow_down),
                    contentDescription = "역본 및 병렬 언어 선택",
                    modifier = Modifier.size(HandadeulSizes.iconInline),
                    tint = colorScheme.onSurfaceVariant,
                )
            }
        }

        if (showIntroAction) {
            IconButton(
                onClick = onOpenIntro,
                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_lightbulb),
                    contentDescription = "성경 이해하기",
                    modifier = Modifier.size(HandadeulSizes.iconDefault),
                    tint = colorScheme.onBackground,
                )
            }
        }
    }
}

/**
 * 성경 유틸리티 툴바 (Image 2): [<] [>]  [ ⇊  A-  A+          🔍 ]
 * 자동 스크롤 활성 시 우측 필이 속도 / 일시정지 / 종료 컨트롤로 전환
 */
@Composable
private fun BibleUtilityBar(
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onStartAutoScroll: () -> Unit,
    onDecreaseFont: () -> Unit,
    onIncreaseFont: () -> Unit,
    onSearchClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(extendedColors.backgroundTinted)
            .padding(
                horizontal = HandadeulSpacing.md,
                vertical = HandadeulSpacing.xs,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
    ) {
        UtilityCircleButton(
            iconRes = Res.drawable.ic_chevron_backward,
            contentDescription = "이전 장",
            enabled = canGoPrevious,
            onClick = onPreviousChapter,
        )
        UtilityCircleButton(
            iconRes = Res.drawable.ic_chevron_forward,
            contentDescription = "다음 장",
            enabled = canGoNext,
            onClick = onNextChapter,
        )

        Surface(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = HandadeulSizes.utilityBarPillHeight),
            shape = HandadeulRadii.Pill,
            color = colorScheme.surface,
            border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
            tonalElevation = HandadeulElevation.flat,
            shadowElevation = HandadeulElevation.flat,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HandadeulSpacing.xxs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onStartAutoScroll,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_keyboard_double_arrow_down),
                        contentDescription = "자동 스크롤 시작",
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                        tint = colorScheme.onSurface,
                    )
                }
                IconButton(
                    onClick = onDecreaseFont,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_text_decrease),
                        contentDescription = "글자 작게",
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                        tint = colorScheme.onSurface,
                    )
                }
                IconButton(
                    onClick = onIncreaseFont,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_text_increase),
                        contentDescription = "글자 크게",
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                        tint = colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_search),
                        contentDescription = "성경 검색으로 찾기",
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                        tint = colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/**
 * 자동 스크롤 하단 컨트롤 도크 (엄지 영역 배치, 하단 4탭 바 대체)
 * - 고정 폭(68dp) + tabular figures("tnum") + 5단계 도트 인디케이터로 속도 변경 시 가로 흔들림 0%
 */
@Composable
private fun AutoScrollBottomDock(
    speedIndex: Int,
    isPaused: Boolean,
    onDecreaseSpeed: () -> Unit,
    onIncreaseSpeed: () -> Unit,
    onTogglePause: () -> Unit,
    onClose: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val speed = AUTO_SCROLL_SPEEDS[speedIndex]
    val canDecrease = speedIndex > 0
    val canIncrease = speedIndex < AUTO_SCROLL_SPEEDS.lastIndex

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colorScheme.surface,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.floatingDock,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            HorizontalDivider(
                thickness = HandadeulBorders.defaultWidth,
                color = extendedColors.divider,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = HandadeulSpacing.sm,
                        vertical = HandadeulSpacing.xs,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // 좌측: 고정 폭 5단계 속도 컨트롤 (− [1.0x / ●●○○○] +)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    IconButton(
                        onClick = onDecreaseSpeed,
                        enabled = canDecrease,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_remove),
                            contentDescription = "속도 느리게",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = if (canDecrease) colorScheme.onSurface else extendedColors.textInactive,
                        )
                    }

                    Column(
                        modifier = Modifier.width(HandadeulSizes.autoScrollSpeedDisplayWidth),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    ) {
                        Text(
                            text = formatSpeedLabel(speed),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = colorScheme.primary,
                            maxLines = 1,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                            AUTO_SCROLL_SPEEDS.indices.forEach { idx ->
                                val dotColor by animateColorAsState(
                                    targetValue = if (idx <= speedIndex) {
                                        colorScheme.primary
                                    } else {
                                        extendedColors.progressTrack
                                    },
                                    animationSpec = tween(durationMillis = 150),
                                    label = "speedStepDot",
                                )
                                Box(
                                    modifier = Modifier
                                        .size(HandadeulSizes.speedStepDotSize)
                                        .clip(CircleShape)
                                        .background(dotColor),
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onIncreaseSpeed,
                        enabled = canIncrease,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_add),
                            contentDescription = "속도 빠르게",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = if (canIncrease) colorScheme.onSurface else extendedColors.textInactive,
                        )
                    }
                }

                // 우측: 일시정지/재개 + 종료
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isPaused) Res.drawable.ic_play_arrow else Res.drawable.ic_pause,
                            ),
                            contentDescription = if (isPaused) "자동 스크롤 재개" else "자동 스크롤 일시정지",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_close),
                            contentDescription = "자동 스크롤 종료",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UtilityCircleButton(
    iconRes: DrawableResource,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = colorScheme.surface,
        border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
        modifier = Modifier.size(HandadeulSizes.utilityBarPillHeight),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                modifier = Modifier.size(HandadeulSizes.iconInline),
                tint = if (enabled) colorScheme.onSurface else HandadeulTheme.colors.textInactive,
            )
        }
    }
}

@Composable
private fun BookIntroBanner(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HandadeulRadii.lg),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = HandadeulSpacing.md,
                    vertical = HandadeulSpacing.md,
                ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_lightbulb),
                contentDescription = null,
                modifier = Modifier.size(HandadeulSizes.iconDefault),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = HandadeulSpacing.sm),
            )
        }
    }
}

/**
 * 구절 선택 하단 고정 액션 패널 (Image 1): 6색 하이라이트 팔레트 + 지우기 + 5종 액션 바
 */
@Composable
private fun VerseSelectionBottomPanel(
    selectedCount: Int,
    activeHighlightKey: String?,
    isAnyBookmarked: Boolean,
    onClearSelection: () -> Unit,
    onApplyHighlightColor: (String?) -> Unit,
    onCopy: () -> Unit,
    onOpenDictionary: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenMemo: () -> Unit,
    onShare: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colorScheme.surface,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.floatingDock,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            HorizontalDivider(
                thickness = HandadeulBorders.defaultWidth,
                color = extendedColors.divider,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = HandadeulSpacing.md,
                        vertical = HandadeulSpacing.xs,
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${selectedCount}절 선택됨",
                    style = MaterialTheme.typography.labelLarge,
                    color = extendedColors.textMuted,
                )
                Surface(
                    onClick = onClearSelection,
                    shape = HandadeulRadii.Chip,
                    color = extendedColors.surfaceSubtle,
                    contentColor = colorScheme.onSurfaceVariant,
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                ) {
                    Text(
                        text = "선택 해제",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(
                            horizontal = HandadeulSpacing.sm,
                            vertical = HandadeulSpacing.xs,
                        ),
                    )
                }
            }

            // 6색 하이라이트 팔레트 + 지우기
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HandadeulSpacing.sm),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(HandadeulSizes.minTouchTarget)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "하이라이트 지우기",
                            onClick = { onApplyHighlightColor(null) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_block),
                        contentDescription = "하이라이트 지우기",
                        modifier = Modifier.size(HandadeulSizes.highlightSwatchSize),
                        tint = extendedColors.recordingAccent,
                    )
                }

                VerseHighlightColor.entries.forEach { colorEnum ->
                    val tokens = extendedColors.highlightPalette[colorEnum] ?: return@forEach
                    val isActive = activeHighlightKey == colorEnum.key
                    val swatchScale by animateFloatAsState(
                        targetValue = if (isActive) 1.12f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "highlightSwatchScale",
                    )
                    Box(
                        modifier = Modifier
                            .size(HandadeulSizes.minTouchTarget)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "${colorEnum.key} 하이라이트",
                                onClick = { onApplyHighlightColor(colorEnum.key) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(HandadeulSizes.highlightSwatchSize)
                                .graphicsLayer {
                                    scaleX = swatchScale
                                    scaleY = swatchScale
                                }
                                .clip(CircleShape)
                                .background(tokens.swatch)
                                .then(
                                    if (isActive) {
                                        Modifier.border(
                                            width = HandadeulBorders.selectedWidth,
                                            color = colorScheme.primary,
                                            shape = CircleShape,
                                        )
                                    } else {
                                        Modifier.border(
                                            width = HandadeulBorders.defaultWidth,
                                            color = colorScheme.outlineVariant,
                                            shape = CircleShape,
                                        )
                                    },
                                ),
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = HandadeulBorders.defaultWidth,
                color = extendedColors.divider,
            )

            // 5종 액션 바 (복사 / 사전 / 북마크 / 메모 / 공유)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = HandadeulSpacing.xs),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SelectionActionButton(
                    iconRes = Res.drawable.ic_content_copy,
                    label = "복사",
                    onClick = onCopy,
                    modifier = Modifier.weight(1f),
                )
                SelectionActionButton(
                    iconRes = Res.drawable.ic_import_contacts,
                    label = "사전",
                    onClick = onOpenDictionary,
                    modifier = Modifier.weight(1f),
                )
                SelectionActionButton(
                    iconRes = Res.drawable.ic_bookmark,
                    label = "북마크",
                    emphasize = isAnyBookmarked,
                    onClick = onToggleBookmark,
                    modifier = Modifier.weight(1f),
                )
                SelectionActionButton(
                    iconRes = Res.drawable.ic_edit,
                    label = "메모",
                    onClick = onOpenMemo,
                    modifier = Modifier.weight(1f),
                )
                SelectionActionButton(
                    iconRes = Res.drawable.ic_share,
                    label = "공유",
                    onClick = onShare,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SelectionActionButton(
    iconRes: DrawableResource,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasize: Boolean = false,
) {
    val tint = if (emphasize) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val iconScale by animateFloatAsState(
        targetValue = if (emphasize) 1.1f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "selectionActionIconScale",
    )

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
            .clip(RoundedCornerShape(HandadeulRadii.md))
            .clickable(onClick = onClick)
            .padding(vertical = HandadeulSpacing.xs)
            .semantics { role = Role.Button },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            modifier = Modifier
                .size(HandadeulSizes.iconDefault)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
            tint = tint,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun formatSpeedLabel(speed: Float): String = when (speed) {
    0.5f -> "0.5x"
    1.0f -> "1.0x"
    1.5f -> "1.5x"
    2.0f -> "2.0x"
    2.5f -> "2.5x"
    else -> "${speed}x"
}

private fun previewBibleContent(bookId: Int = 1, chapter: Int = 1): BibleContentState {
    val gen = BibleBookInfo(1, "OT", 50, "ko", "창세기", "창", "ㅊ")
    val exod = BibleBookInfo(2, "OT", 40, "ko", "출애굽기", "출", "ㅊ")
    val ko = TranslationInfo("ko_krv", "ko", "개역개정", "개역", true, 1)
    val mn = TranslationInfo("mn_mbs", "mn", "Ариун Библи", "MBS", true, 1)
    return BibleContentState(
        currentBook = if (bookId == 2) exod else gen,
        chapter = chapter,
        primaryTranslation = ko,
        secondaryTranslation = mn,
        availableTranslations = listOf(ko, mn),
        availableBooks = listOf(gen, exod),
        availableChapters = listOf(1, 25),
        allLanguageBooks = listOf(gen, exod),
        bookIntroduction = if (bookId == 1) {
            BookIntroduction(
                bookId = 1,
                languageCode = "ko",
                title = "창세기 이해하기",
                sections = listOf(BookIntroSection("시작의 책", listOf("천지 창조와 구원 역사의 서막."))),
            )
        } else null,
        verses = if (bookId == 2) {
            listOf(
                BibleVerseUiModel(
                    verseNumber = 10,
                    primaryText = "그들은 조각목으로 궤를 짜되 길이는 두 규빗 반, 너비는 한 규빗 반, 높이는 한 규빗 반이 되게 하고",
                    secondaryText = "Тэд хуайс модоор хоёр тохой хагас урт, нэг тохой хагас өргөн, нэг тохой хагас өндөртэй авдар хийг.",
                    primaryScriptType = HandadeulScriptType.HANGUL,
                    secondaryScriptType = HandadeulScriptType.LATIN_CYRILLIC,
                    isBookmarked = false,
                    highlightColorKey = null,
                    memoCount = 0,
                    hasVisualMedia = true,
                    relatedSermonCount = 0,
                ),
            )
        } else {
            listOf(
                BibleVerseUiModel(
                    verseNumber = 1,
                    primaryText = "태초에 하나님이 천지를 창조하시니라",
                    secondaryText = "Эхэнд Бурхан тэнгэр ба газрыг бүтээжээ.",
                    primaryScriptType = HandadeulScriptType.HANGUL,
                    secondaryScriptType = HandadeulScriptType.LATIN_CYRILLIC,
                    isBookmarked = true,
                    highlightColorKey = VerseHighlightColor.YELLOW.key,
                    memoCount = 1,
                    memoGroupPosition = VerseGroupPosition.Start,
                    hasVisualMedia = false,
                    relatedSermonCount = 1,
                ),
                BibleVerseUiModel(
                    verseNumber = 2,
                    primaryText = "땅이 혼돈하고 공허하며 흑암이 깊음 위에 있고 하나님의 영은 수면 위에 운행하시니라",
                    secondaryText = "Газар нь хэлбэржээгүй, хоосон төдийгүй оёоргүй гүний гадаргууд харанхуй бүрхэж байлаа.",
                    primaryScriptType = HandadeulScriptType.HANGUL,
                    secondaryScriptType = HandadeulScriptType.LATIN_CYRILLIC,
                    isBookmarked = false,
                    highlightColorKey = VerseHighlightColor.MINT.key,
                    memoCount = 1,
                    memoGroupPosition = VerseGroupPosition.End,
                    hasVisualMedia = false,
                    relatedSermonCount = 0,
                ),
            )
        },
        memos = emptyList(),
    )
}

@Preview
@Composable
private fun BibleScreenLightPreview() {
    HandadeulTheme(darkTheme = false) {
        BibleScreen(
            uiState = BibleUiState.Success(previewBibleContent()),
            baseScriptureScale = 1.0f,
            onOpenPassage = { _, _, _ -> },
            onPreviousChapter = {},
            onNextChapter = {},
            onToggleVerseSelection = {},
            onClearSelection = {},
            onToggleBookmarkSelected = {},
            onApplyHighlightColor = {},
            onSaveMemoForSelected = {},
            onBuildCopyTextForSelected = { null },
            onIncreaseFontScale = {},
            onDecreaseFontScale = {},
            onOpenSearchPage = {},
            onOpenSearchInQueryMode = {},
            onOpenTranslationsPage = {},
            onOpenBookIntroPage = {},
            onOpenSheet = { _, _ -> },
            onDismissSheet = {},
            onClearSnackbar = {},
            onShowMessage = {},
            onRetry = {},
        )
    }
}

@Preview
@Composable
private fun BibleScreenDarkSelectionPreview() {
    HandadeulTheme(darkTheme = true) {
        BibleScreen(
            uiState = BibleUiState.Success(
                previewBibleContent().copy(
                    selectedVerses = setOf(1, 2),
                ),
            ),
            baseScriptureScale = 1.15f,
            onOpenPassage = { _, _, _ -> },
            onPreviousChapter = {},
            onNextChapter = {},
            onToggleVerseSelection = {},
            onClearSelection = {},
            onToggleBookmarkSelected = {},
            onApplyHighlightColor = {},
            onSaveMemoForSelected = {},
            onBuildCopyTextForSelected = { null },
            onIncreaseFontScale = {},
            onDecreaseFontScale = {},
            onOpenSearchPage = {},
            onOpenSearchInQueryMode = {},
            onOpenTranslationsPage = {},
            onOpenBookIntroPage = {},
            onOpenSheet = { _, _ -> },
            onDismissSheet = {},
            onClearSnackbar = {},
            onShowMessage = {},
            onRetry = {},
        )
    }
}

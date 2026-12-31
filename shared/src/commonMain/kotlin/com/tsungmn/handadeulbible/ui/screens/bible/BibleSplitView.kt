package com.tsungmn.handadeulbible.ui.screens.bible

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.BibleWindowTab
import com.tsungmn.handadeulbible.domain.model.ChapterSermonLink
import com.tsungmn.handadeulbible.domain.model.TranslationInfo
import com.tsungmn.handadeulbible.ui.components.VerseBlock
import com.tsungmn.handadeulbible.ui.components.VerseSelectionMode
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulMotion
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulScriptType
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_add
import handadeul_bible.shared.generated.resources.ic_chevron_backward
import handadeul_bible.shared.generated.resources.ic_chevron_forward
import handadeul_bible.shared.generated.resources.ic_close
import handadeul_bible.shared.generated.resources.ic_content_copy
import handadeul_bible.shared.generated.resources.ic_delete_forever
import handadeul_bible.shared.generated.resources.ic_edit
import handadeul_bible.shared.generated.resources.ic_keyboard_arrow_down
import handadeul_bible.shared.generated.resources.ic_search
import handadeul_bible.shared.generated.resources.ic_splitscreen
import handadeul_bible.shared.generated.resources.ic_swap_horiz
import handadeul_bible.shared.generated.resources.ic_swap_vert
import handadeul_bible.shared.generated.resources.ic_text_decrease
import handadeul_bible.shared.generated.resources.ic_text_increase
import org.jetbrains.compose.resources.painterResource
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 탭 칩 + 인라인 `×` 닫기 버튼 + 앵커형 컨텍스트 DropdownMenu
 * - 비활성 탭 탭: 해당 창으로 전환
 * - 활성 탭 재탭 / 모든 탭 롱프레스: 모달 바텀시트 대신 해당 탭 바로 아래에 DropdownMenu 표시
 * - 인라인 `×`: 해당 탭을 실제로 닫기 (총 탭이 2개 이상일 때만 표시)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BibleTabChipWithMenu(
    label: String,
    isActive: Boolean,
    isPaneFocused: Boolean,
    isSplitMode: Boolean,
    canMoveToOtherPane: Boolean,
    canClose: Boolean,
    compact: Boolean,
    onSelect: () -> Unit,
    onEnterSplit: () -> Unit,
    onMoveToOtherPane: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onClose: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    val chipShape = RoundedCornerShape(if (compact) HandadeulRadii.sm else HandadeulRadii.md)
    val chipHeight = if (compact) HandadeulSizes.splitPaneTabChipHeight else HandadeulSizes.bibleTabChipHeight

    Box {
        Surface(
            shape = chipShape,
            color = if (isActive) colorScheme.surface else colorScheme.surface.copy(alpha = 0.55f),
            border = BorderStroke(
                width = if (!compact && isActive && isPaneFocused) {
                    HandadeulBorders.selectedWidth
                } else {
                    HandadeulBorders.defaultWidth
                },
                color = when {
                    compact && isActive && isPaneFocused -> colorScheme.primary.copy(alpha = 0.45f)
                    compact && isActive -> colorScheme.outlineVariant
                    isActive && isPaneFocused -> colorScheme.primary
                    isActive -> colorScheme.primary.copy(alpha = 0.6f)
                    else -> colorScheme.outlineVariant.copy(alpha = 0.55f)
                },
            ),
            tonalElevation = HandadeulElevation.flat,
            shadowElevation = HandadeulElevation.flat,
        ) {
            Row(
                modifier = Modifier
                    .height(chipHeight)
                    .widthIn(max = HandadeulSizes.tabChipMaxWidth)
                    .clip(chipShape),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 좌측 라벨 영역: 탭 전환 / 재탭·롱프레스 메뉴 (왼쪽 모서리에 맞춘 클리핑 리플)
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxHeight()
                        .combinedClickable(
                            onClick = {
                                if (isActive) menuExpanded = true else onSelect()
                            },
                            onLongClick = { menuExpanded = true },
                        )
                        .padding(horizontal = HandadeulSpacing.sm),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isActive) colorScheme.primary else colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isActive && canClose) {
                    Box(
                        modifier = Modifier
                            .width(HandadeulBorders.defaultWidth)
                            .height(HandadeulSizes.tabCloseDividerHeight)
                            .background(extendedColors.divider),
                    )
                    // 우측 닫기 영역: 탭 전체 높이 × 히트 영역 (오른쪽 모서리에 맞춘 클리핑 리플)
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clickable(onClick = onClose)
                            .padding(horizontal = HandadeulSpacing.sm),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_close),
                            contentDescription = "$label 탭 닫기",
                            modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                            tint = extendedColors.textMuted,
                        )
                    }
                }
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            modifier = Modifier
                .background(colorScheme.surface)
                .widthIn(min = HandadeulSizes.tabMenuMinWidth),
        ) {
            if (!isSplitMode) {
                DropdownMenuItem(
                    text = { Text("화면 분할해서 보기") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_splitscreen),
                            contentDescription = null,
                            modifier = Modifier.size(HandadeulSizes.iconInline),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onEnterSplit()
                    },
                )
            } else {
                DropdownMenuItem(
                    text = {
                        Text(if (canMoveToOtherPane) "반대편 창으로 이동" else "창 위치 바꾸기")
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_swap_horiz),
                            contentDescription = null,
                            modifier = Modifier.size(HandadeulSizes.iconInline),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onMoveToOtherPane()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text("탭 이름 지정") },
                leadingIcon = {
                    Icon(
                        painter = painterResource(Res.drawable.ic_edit),
                        contentDescription = null,
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                    )
                },
                onClick = {
                    menuExpanded = false
                    onRename()
                },
            )
            DropdownMenuItem(
                text = { Text("탭 복제") },
                leadingIcon = {
                    Icon(
                        painter = painterResource(Res.drawable.ic_content_copy),
                        contentDescription = null,
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                    )
                },
                onClick = {
                    menuExpanded = false
                    onDuplicate()
                },
            )
            if (canClose) {
                HorizontalDivider(
                    thickness = HandadeulBorders.defaultWidth,
                    color = extendedColors.divider,
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "탭 닫기",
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
                        menuExpanded = false
                        onClose()
                    },
                )
            }
        }
    }
}

/**
 * GoodNotes 스타일 상단 멀티 성경 창 탭 스트립 (단일 창 모드)
 */
@Composable
fun BibleWindowTabStrip(
    windows: List<BibleWindowTab>,
    activeWindowId: String,
    labels: Map<String, String>,
    onSelectWindow: (String) -> Unit,
    onAddWindow: () -> Unit,
    onEnterSplitMode: (String) -> Unit,
    onRequestRenameWindow: (String) -> Unit,
    onDuplicateWindow: (String) -> Unit,
    onCloseWindow: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(extendedColors.backgroundTinted)
            .statusBarsPadding()
            .horizontalSafeDrawingPadding()
            .padding(
                start = HandadeulSpacing.md,
                end = HandadeulSpacing.xs,
                top = HandadeulSpacing.xs,
            )
            .defaultMinSize(minHeight = HandadeulSizes.bibleTabStripHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
    ) {
        CompositionLocalProvider(
            LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(
                    items = windows,
                    key = { it.id },
                    contentType = { "window_tab" },
                ) { window ->
                    val isActive = window.id == activeWindowId
                    val tabLabel = labels[window.id] ?: "창"
                    BibleTabChipWithMenu(
                        label = tabLabel,
                        isActive = isActive,
                        isPaneFocused = true,
                        isSplitMode = false,
                        canMoveToOtherPane = false,
                        canClose = windows.size > 1,
                        compact = false,
                        onSelect = { onSelectWindow(window.id) },
                        onEnterSplit = { onEnterSplitMode(window.id) },
                        onMoveToOtherPane = {},
                        onRename = { onRequestRenameWindow(window.id) },
                        onDuplicate = { onDuplicateWindow(window.id) },
                        onClose = { onCloseWindow(window.id) },
                    )
                }

                item(key = "add_bible_window_tab", contentType = "add_window_tab") {
                    Surface(
                        onClick = onAddWindow,
                        shape = RoundedCornerShape(HandadeulRadii.md),
                        color = colorScheme.surface.copy(alpha = 0.55f),
                        border = BorderStroke(
                            HandadeulBorders.defaultWidth,
                            colorScheme.outlineVariant.copy(alpha = 0.6f),
                        ),
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                        modifier = Modifier.size(HandadeulSizes.bibleTabChipHeight),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_add),
                                contentDescription = "새 성경 창 추가",
                                modifier = Modifier.size(HandadeulSizes.iconInline),
                                tint = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        IconButton(
            onClick = { onEnterSplitMode(activeWindowId) },
            modifier = Modifier.size(HandadeulSizes.minTouchTarget),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_splitscreen),
                contentDescription = "화면 분할해서 보기",
                modifier = Modifier.size(HandadeulSizes.iconInline),
                tint = colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * A+B 하이브리드 반응형 화면 분할 레이아웃 (GoodNotes 스타일 독립 탭 그룹)
 * - 각 탭은 분할 중 PRIMARY 또는 SECONDARY 한쪽 그룹에만 소속 (중복/유령 탭 없음)
 * - 세로 스마트폰 (maxWidth < 600dp): 상/하 분할 + 드래그 핸들
 * - 가로 / 폴더블 / 태블릿 (maxWidth >= 600dp): 좌/우 50:50 분할 + 드래그 핸들
 */
@Composable
fun BibleSplitScreenLayout(
    windows: List<BibleWindowTab>,
    windowTabLabels: Map<String, String>,
    windowPaneGroups: Map<String, SplitPaneTarget>,
    primaryPane: BiblePaneContent,
    secondaryPane: BiblePaneContent,
    activePane: SplitPaneTarget,
    selectedVerses: Set<Int> = emptySet(),
    selectionPane: SplitPaneTarget = SplitPaneTarget.PRIMARY,
    fontScaleMultiplier: Float,
    onFocusPane: (SplitPaneTarget) -> Unit,
    onToggleVerseSelectionForPane: (SplitPaneTarget, Int) -> Unit = { _, _ -> },
    onClearSelection: () -> Unit = {},
    onSelectWindowForPane: (SplitPaneTarget, String) -> Unit,
    onAddWindowForPane: (SplitPaneTarget) -> Unit,
    onMoveWindowToOtherPane: (String) -> Unit,
    onSwapSplitPanes: () -> Unit = {},
    splitSwapCount: Int = 0,
    onRequestRenameWindow: (String) -> Unit,
    onDuplicateWindow: (String) -> Unit,
    onCloseWindow: (String) -> Unit,
    onOpenSearchForPane: (SplitPaneTarget) -> Unit,
    onOpenTranslationsForPane: (SplitPaneTarget) -> Unit,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onDecreaseFont: () -> Unit,
    onIncreaseFont: () -> Unit,
    onOpenMemoForVerse: (SplitPaneTarget, Int) -> Unit,
    onOpenRelatedSermons: (List<ChapterSermonLink>) -> Unit = {},
    onExitSplit: (keepPane: SplitPaneTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    var splitRatio by rememberSaveable { mutableFloatStateOf(0.5f) }
    var showDividerActions by remember { mutableStateOf(false) }

    // 레이아웃 변화 없는 GPU 전용 창 맞교환 애니메이션 (280ms)
    val swapAnim = remember { Animatable(1f) }
    LaunchedEffect(splitSwapCount) {
        if (splitSwapCount > 0) {
            swapAnim.snapTo(0f)
            swapAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = HandadeulMotion.DurationSheet,
                    easing = HandadeulMotion.EaseOutStrong,
                ),
            )
        }
    }
    val density = LocalDensity.current
    val maxSlidePx = with(density) { HandadeulSizes.splitSwapSlideOffset.toPx() }
    val swapRemaining = 1f - swapAnim.value
    val swapAlpha = 0.7f + 0.3f * swapAnim.value
    val swapScale = 0.985f + 0.015f * swapAnim.value

    val primaryWindows = remember(windows, windowPaneGroups) {
        windows.filter { (windowPaneGroups[it.id] ?: SplitPaneTarget.PRIMARY) == SplitPaneTarget.PRIMARY }
    }
    val secondaryWindows = remember(windows, windowPaneGroups) {
        windows.filter { windowPaneGroups[it.id] == SplitPaneTarget.SECONDARY }
    }

    val focusedContent = if (activePane == SplitPaneTarget.SECONDARY) secondaryPane else primaryPane

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .horizontalSafeDrawingPadding()
            .navigationBarsPadding(),
    ) {
        // 공용 컴팩트 상단 바
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(extendedColors.backgroundTinted)
                .statusBarsPadding()
                .defaultMinSize(minHeight = HandadeulSizes.splitPaneHeaderHeight)
                .padding(horizontal = HandadeulSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onPreviousChapter,
                    enabled = focusedContent.chapter > 1,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_chevron_backward),
                        contentDescription = "활성 창 이전 장",
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                        tint = if (focusedContent.chapter > 1) colorScheme.onSurface else colorScheme.outline,
                    )
                }
                IconButton(
                    onClick = onNextChapter,
                    enabled = focusedContent.chapter < focusedContent.currentBook.chapterCount,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_chevron_forward),
                        contentDescription = "활성 창 다음 장",
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                        tint = if (focusedContent.chapter < focusedContent.currentBook.chapterCount) {
                            colorScheme.onSurface
                        } else {
                            colorScheme.outline
                        },
                    )
                }
                IconButton(
                    onClick = onDecreaseFont,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_text_decrease),
                        contentDescription = "공용 글자 작게",
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                        tint = colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onIncreaseFont,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_text_increase),
                        contentDescription = "공용 글자 크게",
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                        tint = colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = { onOpenSearchForPane(activePane) },
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_search),
                        contentDescription = "활성 창 검색",
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                        tint = colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                onClick = { onExitSplit(activePane) },
                shape = HandadeulRadii.Pill,
                color = colorScheme.surface,
                border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outline),
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
                modifier = Modifier.padding(end = HandadeulSpacing.xs),
            ) {
                Text(
                    text = "분할 해제",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.padding(
                        horizontal = HandadeulSpacing.sm,
                        vertical = HandadeulSpacing.xs,
                    ),
                )
            }
        }

        HorizontalDivider(
            thickness = HandadeulBorders.defaultWidth,
            color = extendedColors.divider,
        )

        // 반응형 분할 본문: 600dp 미만 세로 상/하, 600dp 이상 좌/우
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val isSideBySide = maxWidth >= HandadeulSizes.splitWideLayoutBreakpoint
            val clampedRatio = splitRatio.coerceIn(0.30f, 0.70f)
            val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val totalHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            val primarySwapModifier = Modifier
                .clipToBounds()
                .graphicsLayer {
                    translationX = if (isSideBySide) maxSlidePx * swapRemaining else 0f
                    translationY = if (!isSideBySide) maxSlidePx * swapRemaining else 0f
                    alpha = swapAlpha
                    scaleX = swapScale
                    scaleY = swapScale
                }
            val secondarySwapModifier = Modifier
                .clipToBounds()
                .graphicsLayer {
                    translationX = if (isSideBySide) -maxSlidePx * swapRemaining else 0f
                    translationY = if (!isSideBySide) -maxSlidePx * swapRemaining else 0f
                    alpha = swapAlpha
                    scaleX = swapScale
                    scaleY = swapScale
                }

            if (isSideBySide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    BibleSplitPane(
                        pane = primaryPane,
                        paneTarget = SplitPaneTarget.PRIMARY,
                        paneWindows = primaryWindows,
                        totalWindowCount = windows.size,
                        windowTabLabels = windowTabLabels,
                        isFocused = activePane == SplitPaneTarget.PRIMARY,
                        selectedVerses = selectedVerses,
                        selectionPane = selectionPane,
                        isCompactDock = isSideBySide,
                        fontScaleMultiplier = fontScaleMultiplier,
                        onFocus = {
                            showDividerActions = false
                            onFocusPane(SplitPaneTarget.PRIMARY)
                        },
                        onToggleVerseSelection = { v ->
                            showDividerActions = false
                            onToggleVerseSelectionForPane(SplitPaneTarget.PRIMARY, v)
                        },
                        onClearOtherSelection = onClearSelection,
                        onSelectWindow = { id ->
                            showDividerActions = false
                            onSelectWindowForPane(SplitPaneTarget.PRIMARY, id)
                        },
                        onAddWindow = {
                            showDividerActions = false
                            onAddWindowForPane(SplitPaneTarget.PRIMARY)
                        },
                        onMoveWindowToOtherPane = onMoveWindowToOtherPane,
                        onRequestRenameWindow = onRequestRenameWindow,
                        onDuplicateWindow = onDuplicateWindow,
                        onCloseWindow = onCloseWindow,
                        onOpenSearch = { onOpenSearchForPane(SplitPaneTarget.PRIMARY) },
                        onOpenTranslations = { onOpenTranslationsForPane(SplitPaneTarget.PRIMARY) },
                        onOpenMemoForVerse = { v -> onOpenMemoForVerse(SplitPaneTarget.PRIMARY, v) },
                        onOpenRelatedSermons = onOpenRelatedSermons,
                        modifier = Modifier
                            .weight(clampedRatio)
                            .fillMaxHeight()
                            .then(primarySwapModifier),
                    )
                    SplitDragDivider(
                        isVertical = true,
                        onDragStart = { showDividerActions = false },
                        onDragDeltaPx = { dx ->
                            splitRatio = (splitRatio + dx / totalWidthPx).coerceIn(0.30f, 0.70f)
                        },
                        onClick = { showDividerActions = !showDividerActions },
                    )
                    BibleSplitPane(
                        pane = secondaryPane,
                        paneTarget = SplitPaneTarget.SECONDARY,
                        paneWindows = secondaryWindows,
                        totalWindowCount = windows.size,
                        windowTabLabels = windowTabLabels,
                        isFocused = activePane == SplitPaneTarget.SECONDARY,
                        selectedVerses = selectedVerses,
                        selectionPane = selectionPane,
                        isCompactDock = isSideBySide,
                        fontScaleMultiplier = fontScaleMultiplier,
                        onFocus = {
                            showDividerActions = false
                            onFocusPane(SplitPaneTarget.SECONDARY)
                        },
                        onToggleVerseSelection = { v ->
                            showDividerActions = false
                            onToggleVerseSelectionForPane(SplitPaneTarget.SECONDARY, v)
                        },
                        onClearOtherSelection = onClearSelection,
                        onSelectWindow = { id ->
                            showDividerActions = false
                            onSelectWindowForPane(SplitPaneTarget.SECONDARY, id)
                        },
                        onAddWindow = {
                            showDividerActions = false
                            onAddWindowForPane(SplitPaneTarget.SECONDARY)
                        },
                        onMoveWindowToOtherPane = onMoveWindowToOtherPane,
                        onRequestRenameWindow = onRequestRenameWindow,
                        onDuplicateWindow = onDuplicateWindow,
                        onCloseWindow = onCloseWindow,
                        onOpenSearch = { onOpenSearchForPane(SplitPaneTarget.SECONDARY) },
                        onOpenTranslations = { onOpenTranslationsForPane(SplitPaneTarget.SECONDARY) },
                        onOpenMemoForVerse = { v -> onOpenMemoForVerse(SplitPaneTarget.SECONDARY, v) },
                        onOpenRelatedSermons = onOpenRelatedSermons,
                        modifier = Modifier
                            .weight(1f - clampedRatio)
                            .fillMaxHeight()
                            .then(secondarySwapModifier),
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    BibleSplitPane(
                        pane = primaryPane,
                        paneTarget = SplitPaneTarget.PRIMARY,
                        paneWindows = primaryWindows,
                        totalWindowCount = windows.size,
                        windowTabLabels = windowTabLabels,
                        isFocused = activePane == SplitPaneTarget.PRIMARY,
                        selectedVerses = selectedVerses,
                        selectionPane = selectionPane,
                        isCompactDock = isSideBySide,
                        fontScaleMultiplier = fontScaleMultiplier,
                        onFocus = {
                            showDividerActions = false
                            onFocusPane(SplitPaneTarget.PRIMARY)
                        },
                        onToggleVerseSelection = { v ->
                            showDividerActions = false
                            onToggleVerseSelectionForPane(SplitPaneTarget.PRIMARY, v)
                        },
                        onClearOtherSelection = onClearSelection,
                        onSelectWindow = { id ->
                            showDividerActions = false
                            onSelectWindowForPane(SplitPaneTarget.PRIMARY, id)
                        },
                        onAddWindow = {
                            showDividerActions = false
                            onAddWindowForPane(SplitPaneTarget.PRIMARY)
                        },
                        onMoveWindowToOtherPane = onMoveWindowToOtherPane,
                        onRequestRenameWindow = onRequestRenameWindow,
                        onDuplicateWindow = onDuplicateWindow,
                        onCloseWindow = onCloseWindow,
                        onOpenSearch = { onOpenSearchForPane(SplitPaneTarget.PRIMARY) },
                        onOpenTranslations = { onOpenTranslationsForPane(SplitPaneTarget.PRIMARY) },
                        onOpenMemoForVerse = { v -> onOpenMemoForVerse(SplitPaneTarget.PRIMARY, v) },
                        onOpenRelatedSermons = onOpenRelatedSermons,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(clampedRatio)
                            .then(primarySwapModifier),
                    )
                    SplitDragDivider(
                        isVertical = false,
                        onDragStart = { showDividerActions = false },
                        onDragDeltaPx = { dy ->
                            splitRatio = (splitRatio + dy / totalHeightPx).coerceIn(0.30f, 0.70f)
                        },
                        onClick = { showDividerActions = !showDividerActions },
                    )
                    BibleSplitPane(
                        pane = secondaryPane,
                        paneTarget = SplitPaneTarget.SECONDARY,
                        paneWindows = secondaryWindows,
                        totalWindowCount = windows.size,
                        windowTabLabels = windowTabLabels,
                        isFocused = activePane == SplitPaneTarget.SECONDARY,
                        selectedVerses = selectedVerses,
                        selectionPane = selectionPane,
                        isCompactDock = isSideBySide,
                        fontScaleMultiplier = fontScaleMultiplier,
                        onFocus = {
                            showDividerActions = false
                            onFocusPane(SplitPaneTarget.SECONDARY)
                        },
                        onToggleVerseSelection = { v ->
                            showDividerActions = false
                            onToggleVerseSelectionForPane(SplitPaneTarget.SECONDARY, v)
                        },
                        onClearOtherSelection = onClearSelection,
                        onSelectWindow = { id ->
                            showDividerActions = false
                            onSelectWindowForPane(SplitPaneTarget.SECONDARY, id)
                        },
                        onAddWindow = {
                            showDividerActions = false
                            onAddWindowForPane(SplitPaneTarget.SECONDARY)
                        },
                        onMoveWindowToOtherPane = onMoveWindowToOtherPane,
                        onRequestRenameWindow = onRequestRenameWindow,
                        onDuplicateWindow = onDuplicateWindow,
                        onCloseWindow = onCloseWindow,
                        onOpenSearch = { onOpenSearchForPane(SplitPaneTarget.SECONDARY) },
                        onOpenTranslations = { onOpenTranslationsForPane(SplitPaneTarget.SECONDARY) },
                        onOpenMemoForVerse = { v -> onOpenMemoForVerse(SplitPaneTarget.SECONDARY, v) },
                        onOpenRelatedSermons = onOpenRelatedSermons,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f - clampedRatio)
                            .then(secondarySwapModifier),
                    )
                }
            }

            // 바깥 영역 탭 시 중앙 플로팅 액션 필 닫기 (투명 터치 캐처)
            if (showDividerActions) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { showDividerActions = false },
                        ),
                )
            }

            // 갤럭시 One UI 스타일 중앙 디바이더 플로팅 필 (스왑 · 1:1 리셋 · 분할 해제)
            val dividerOffsetX = if (isSideBySide) ((clampedRatio - 0.5f) * totalWidthPx).roundToInt() else 0
            val dividerOffsetY = if (!isSideBySide) ((clampedRatio - 0.5f) * totalHeightPx).roundToInt() else 0
            val isOffCenter = abs(clampedRatio - 0.5f) > 0.04f

            androidx.compose.animation.AnimatedVisibility(
                visible = showDividerActions,
                enter = scaleIn(
                    initialScale = 0.92f,
                    animationSpec = tween(
                        durationMillis = HandadeulMotion.DurationInstant,
                        easing = HandadeulMotion.EaseOutStrong,
                    ),
                ) + fadeIn(
                    animationSpec = tween(
                        durationMillis = HandadeulMotion.DurationInstant,
                        easing = HandadeulMotion.EaseOutStrong,
                    ),
                ),
                exit = scaleOut(
                    targetScale = 0.92f,
                    animationSpec = tween(
                        durationMillis = HandadeulMotion.DurationInstant,
                        easing = HandadeulMotion.EaseOutStrong,
                    ),
                ) + fadeOut(
                    animationSpec = tween(
                        durationMillis = HandadeulMotion.DurationInstant,
                        easing = HandadeulMotion.EaseOutStrong,
                    ),
                ),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset { IntOffset(dividerOffsetX, dividerOffsetY) },
            ) {
                Surface(
                    shape = HandadeulRadii.Pill,
                    color = colorScheme.surface,
                    border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.floatingDock,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = HandadeulSpacing.xs, vertical = HandadeulSpacing.xxs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                    ) {
                        IconButton(
                            onClick = {
                                showDividerActions = false
                                onSwapSplitPanes()
                            },
                            modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (isSideBySide) Res.drawable.ic_swap_horiz else Res.drawable.ic_swap_vert,
                                ),
                                contentDescription = "창 위치 바꾸기",
                                modifier = Modifier.size(HandadeulSizes.iconDefault),
                                tint = colorScheme.primary,
                            )
                        }
                        if (isOffCenter) {
                            Surface(
                                onClick = {
                                    showDividerActions = false
                                    splitRatio = 0.5f
                                },
                                shape = HandadeulRadii.Pill,
                                color = colorScheme.primaryContainer,
                                tonalElevation = HandadeulElevation.flat,
                                shadowElevation = HandadeulElevation.flat,
                            ) {
                                Text(
                                    text = "1:1",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(
                                        horizontal = HandadeulSpacing.sm,
                                        vertical = HandadeulSpacing.xs,
                                    ),
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                showDividerActions = false
                                onExitSplit(activePane)
                            },
                            modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_close),
                                contentDescription = "분할 해제",
                                modifier = Modifier.size(HandadeulSizes.iconDefault),
                                tint = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitDragDivider(
    isVertical: Boolean,
    onDragStart: () -> Unit,
    onDragDeltaPx: (Float) -> Unit,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val sizeModifier = if (isVertical) {
        Modifier
            .width(HandadeulSizes.splitDividerTouchSize)
            .fillMaxHeight()
    } else {
        Modifier
            .fillMaxWidth()
            .height(HandadeulSizes.splitDividerTouchSize)
    }

    Box(
        modifier = sizeModifier
            .background(extendedColors.surfaceSubtle)
            .pointerInput(isVertical) {
                detectDragGestures(
                    onDragStart = { onDragStart() },
                ) { change, dragAmount ->
                    change.consume()
                    onDragDeltaPx(if (isVertical) dragAmount.x else dragAmount.y)
                }
            }
            .pointerInput(Unit) {
                // onDoubleTap 대기 타임아웃(~350ms) 없이 탭 즉시 반응하도록 단일 onTap만 등록
                detectTapGestures(onTap = { onClick() })
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = (if (isVertical) {
                Modifier
                    .width(HandadeulSizes.splitDividerGripThickness)
                    .height(HandadeulSizes.splitDividerGripLength)
            } else {
                Modifier
                    .width(HandadeulSizes.splitDividerGripLength)
                    .height(HandadeulSizes.splitDividerGripThickness)
            })
                .clip(HandadeulRadii.Pill)
                .background(colorScheme.outline),
        )
    }
}

@Composable
private fun BibleSplitPane(
    pane: BiblePaneContent,
    paneTarget: SplitPaneTarget,
    paneWindows: List<BibleWindowTab>,
    totalWindowCount: Int,
    windowTabLabels: Map<String, String>,
    isFocused: Boolean,
    selectedVerses: Set<Int>,
    selectionPane: SplitPaneTarget,
    isCompactDock: Boolean = false,
    fontScaleMultiplier: Float,
    onFocus: () -> Unit,
    onToggleVerseSelection: (Int) -> Unit,
    onClearOtherSelection: () -> Unit,
    onSelectWindow: (String) -> Unit,
    onAddWindow: () -> Unit,
    onMoveWindowToOtherPane: (String) -> Unit,
    onRequestRenameWindow: (String) -> Unit,
    onDuplicateWindow: (String) -> Unit,
    onCloseWindow: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenTranslations: () -> Unit,
    onOpenMemoForVerse: (Int) -> Unit,
    onOpenRelatedSermons: (List<ChapterSermonLink>) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    Surface(
        modifier = modifier,
        color = colorScheme.background,
        border = BorderStroke(
            HandadeulBorders.defaultWidth,
            if (isFocused) colorScheme.primary.copy(alpha = 0.35f) else extendedColors.divider,
        ),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 상단 2dp 포커스 액센트 바 (탭 칩 윤곽선과 이중 강조 충돌 방지)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HandadeulSizes.splitFocusAccentThickness)
                    .background(if (isFocused) colorScheme.primary else Color.Transparent),
            )
            // Row 1: 이 창 전용 독립 탭 그룹 (중복 탭 없음, 활성 탭 내부 `×`로 탭 닫기)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = HandadeulSizes.splitPaneTabStripHeight)
                    .background(
                        if (isFocused) colorScheme.primaryContainer.copy(alpha = 0.35f)
                        else extendedColors.surfaceSubtle,
                    )
                    .padding(
                        horizontal = HandadeulSpacing.xs,
                        vertical = HandadeulSpacing.xxs,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            ) {
                CompositionLocalProvider(
                    LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(
                            items = paneWindows,
                            key = { it.id },
                            contentType = { "split_window_tab" },
                        ) { window ->
                            val isHere = window.id == pane.windowId
                            val label = windowTabLabels[window.id] ?: "창"
                            BibleTabChipWithMenu(
                                label = label,
                                isActive = isHere,
                                isPaneFocused = isFocused,
                                isSplitMode = true,
                                canMoveToOtherPane = paneWindows.size > 1,
                                canClose = totalWindowCount > 1,
                                compact = true,
                                onSelect = { onSelectWindow(window.id) },
                                onEnterSplit = {},
                                onMoveToOtherPane = { onMoveWindowToOtherPane(window.id) },
                                onRename = { onRequestRenameWindow(window.id) },
                                onDuplicate = { onDuplicateWindow(window.id) },
                                onClose = { onCloseWindow(window.id) },
                            )
                        }

                        item(key = "${pane.windowId}_add_tab", contentType = "add_window_tab") {
                            Surface(
                                onClick = {
                                    onFocus()
                                    onAddWindow()
                                },
                                shape = RoundedCornerShape(HandadeulRadii.sm),
                                color = colorScheme.surface.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    HandadeulBorders.defaultWidth,
                                    colorScheme.outlineVariant.copy(alpha = 0.55f),
                                ),
                                tonalElevation = HandadeulElevation.flat,
                                shadowElevation = HandadeulElevation.flat,
                                modifier = Modifier.size(HandadeulSizes.splitPaneTabChipHeight),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_add),
                                        contentDescription = "이 창에 새 탭 추가",
                                        modifier = Modifier.size(HandadeulSizes.iconInline),
                                        tint = colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Row 2: 컴팩트 1줄 페인 헤더 (M3 기본 48dp 터치 여백 제거해 세로 낭비 최소화)
            CompositionLocalProvider(
                LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = HandadeulSizes.splitPaneCompactHeaderHeight)
                        .background(
                            if (isFocused) colorScheme.primaryContainer.copy(alpha = 0.2f)
                            else extendedColors.surfaceSubtle,
                        )
                        .padding(
                            start = HandadeulSpacing.xs,
                            end = HandadeulSpacing.xs,
                            top = HandadeulSpacing.xxs,
                            bottom = HandadeulSpacing.xs,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    Surface(
                        onClick = {
                            onFocus()
                            onOpenSearch()
                        },
                        shape = RoundedCornerShape(HandadeulRadii.sm),
                        color = if (isFocused) colorScheme.primaryContainer else colorScheme.surface,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight),
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = HandadeulSpacing.sm,
                                vertical = HandadeulSpacing.xs,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                        ) {
                            Text(
                                text = "${pane.currentBook.fullName} ${pane.chapter}장",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isFocused) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                painter = painterResource(Res.drawable.ic_keyboard_arrow_down),
                                contentDescription = null,
                                modifier = Modifier.size(HandadeulSizes.iconInline),
                                tint = if (isFocused) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            onFocus()
                            onOpenTranslations()
                        },
                        shape = RoundedCornerShape(HandadeulRadii.sm),
                        color = colorScheme.surface,
                        border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight),
                    ) {
                        Box(
                            modifier = Modifier.padding(
                                horizontal = HandadeulSpacing.sm,
                                vertical = HandadeulSpacing.xs,
                            ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = buildString {
                                    append(pane.primaryTranslation.abbreviation)
                                    pane.secondaryTranslation?.let { append(" · ${it.abbreviation}") }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            val paneSelectionActive = selectedVerses.isNotEmpty() && selectionPane == paneTarget
            val anySelectionActive = selectedVerses.isNotEmpty()
            val availableVerseNumbers = remember(pane.verses) {
                pane.verses.map { it.verseNumber }.toSet()
            }
            val sermonsByAnchor = remember(pane.chapterSermons, pane.chapter, availableVerseNumbers) {
                groupChapterSermonsByAnchor(
                    sermons = pane.chapterSermons,
                    viewingChapter = pane.chapter,
                    availableVerseNumbers = availableVerseNumbers,
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(onPress = { onFocus() })
                    },
                contentPadding = PaddingValues(
                    start = HandadeulSpacing.xs,
                    end = HandadeulSpacing.xs,
                    top = HandadeulSpacing.xs,
                    bottom = when {
                        anySelectionActive && isCompactDock -> HandadeulSizes.bottomBarHeight + HandadeulSpacing.md
                        anySelectionActive -> HandadeulSizes.bottomBarHeight + HandadeulSpacing.xxl + HandadeulSpacing.lg
                        else -> HandadeulSpacing.xs
                    },
                ),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
            ) {
                val chapterWideSermons = sermonsByAnchor[null]
                if (!chapterWideSermons.isNullOrEmpty()) {
                    item(key = "${pane.windowId}_chapter_wide_sermons", contentType = "sermon_header") {
                        BibleSermonRangeHeader(
                            sermons = chapterWideSermons,
                            viewingChapter = pane.chapter,
                            onClick = {
                                onFocus()
                                onOpenRelatedSermons(chapterWideSermons)
                            },
                            modifier = Modifier.padding(
                                horizontal = HandadeulSpacing.sm,
                                vertical = HandadeulSpacing.xxs,
                            ),
                        )
                    }
                }

                items(
                    items = pane.verses,
                    key = { "${pane.windowId}_${it.verseNumber}" },
                    contentType = { "verse" },
                ) { verse ->
                    val mode = when {
                        !paneSelectionActive -> VerseSelectionMode.None
                        verse.verseNumber in selectedVerses -> VerseSelectionMode.Selected
                        else -> VerseSelectionMode.Unselected
                    }
                    val anchorSermons = sermonsByAnchor[verse.verseNumber]
                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs)) {
                        if (!anchorSermons.isNullOrEmpty()) {
                            BibleSermonRangeHeader(
                                sermons = anchorSermons,
                                viewingChapter = pane.chapter,
                                onClick = {
                                    onFocus()
                                    onOpenRelatedSermons(anchorSermons)
                                },
                                modifier = Modifier.padding(
                                    start = HandadeulSpacing.sm,
                                    end = HandadeulSpacing.sm,
                                    top = HandadeulSpacing.xs,
                                ),
                            )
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
                            fontScaleMultiplier = fontScaleMultiplier,
                            onClick = {
                                if (paneSelectionActive) {
                                    onToggleVerseSelection(verse.verseNumber)
                                } else {
                                    if (anySelectionActive) onClearOtherSelection()
                                    onFocus()
                                }
                            },
                            onLongClick = { onToggleVerseSelection(verse.verseNumber) },
                            onMemoClick = {
                                onFocus()
                                onOpenMemoForVerse(verse.verseNumber)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun BibleSplitPortraitLightPreview() {
    val windows = sampleSplitWindows()
    val labels = mapOf("win_1" to "창 1", "win_2" to "출 25", "win_3" to "잠 16")
    val groups = mapOf(
        "win_1" to SplitPaneTarget.PRIMARY,
        "win_3" to SplitPaneTarget.PRIMARY,
        "win_2" to SplitPaneTarget.SECONDARY,
    )
    HandadeulTheme(darkTheme = false) {
        BibleSplitScreenLayout(
            windows = windows,
            windowTabLabels = labels,
            windowPaneGroups = groups,
            primaryPane = sampleSplitPane("win_1"),
            secondaryPane = sampleSplitPane("win_2"),
            activePane = SplitPaneTarget.PRIMARY,
            fontScaleMultiplier = 1f,
            onFocusPane = {},
            onSelectWindowForPane = { _, _ -> },
            onAddWindowForPane = {},
            onMoveWindowToOtherPane = {},
            onRequestRenameWindow = {},
            onDuplicateWindow = {},
            onCloseWindow = {},
            onOpenSearchForPane = {},
            onOpenTranslationsForPane = {},
            onPreviousChapter = {},
            onNextChapter = {},
            onDecreaseFont = {},
            onIncreaseFont = {},
            onOpenMemoForVerse = { _, _ -> },
            onExitSplit = {},
        )
    }
}

@Preview(widthDp = 800, heightDp = 420)
@Composable
private fun BibleSplitWideDarkPreview() {
    val windows = sampleSplitWindows()
    val labels = mapOf("win_1" to "창 1", "win_2" to "출 25", "win_3" to "잠 16")
    val groups = mapOf(
        "win_1" to SplitPaneTarget.PRIMARY,
        "win_3" to SplitPaneTarget.PRIMARY,
        "win_2" to SplitPaneTarget.SECONDARY,
    )
    HandadeulTheme(darkTheme = true) {
        BibleSplitScreenLayout(
            windows = windows,
            windowTabLabels = labels,
            windowPaneGroups = groups,
            primaryPane = sampleSplitPane("win_1"),
            secondaryPane = sampleSplitPane("win_2"),
            activePane = SplitPaneTarget.SECONDARY,
            fontScaleMultiplier = 1f,
            onFocusPane = {},
            onSelectWindowForPane = { _, _ -> },
            onAddWindowForPane = {},
            onMoveWindowToOtherPane = {},
            onRequestRenameWindow = {},
            onDuplicateWindow = {},
            onCloseWindow = {},
            onOpenSearchForPane = {},
            onOpenTranslationsForPane = {},
            onPreviousChapter = {},
            onNextChapter = {},
            onDecreaseFont = {},
            onIncreaseFont = {},
            onOpenMemoForVerse = { _, _ -> },
            onExitSplit = {},
        )
    }
}

private fun sampleSplitWindows() = listOf(
    BibleWindowTab("win_1", null, 1, 1, "ko_krv", "mn_mbs", 0, true, 1L),
    BibleWindowTab("win_2", null, 2, 25, "ko_krv", "mn_mbs", 1, false, 2L),
    BibleWindowTab("win_3", null, 20, 16, "ko_krv", null, 2, false, 3L),
)

private fun sampleSplitPane(windowId: String) = BiblePaneContent(
    windowId = windowId,
    currentBook = BibleBookInfo(1, "OT", 50, "ko", "창세기", "창", "ㅈ"),
    chapter = 1,
    primaryTranslation = TranslationInfo("ko_krv", "ko", "개역개정", "개역", true, 1),
    secondaryTranslation = TranslationInfo("mn_mbs", "mn", "Ариун Библи (MBS)", "MBS", true, 1),
    availableChapters = listOf(1),
    verses = listOf(
        BibleVerseUiModel(
            verseNumber = 1,
            primaryText = "태초에 하나님이 천지를 창조하시니라",
            secondaryText = "Эхэнд Бурхан тэнгэр ба газрыг бүтээжээ.",
            primaryScriptType = HandadeulScriptType.HANGUL,
            secondaryScriptType = HandadeulScriptType.LATIN_CYRILLIC,
            isBookmarked = true,
            memoCount = 0,
            hasVisualMedia = false,
            relatedSermonCount = 0,
        ),
    ),
    memos = emptyList(),
)

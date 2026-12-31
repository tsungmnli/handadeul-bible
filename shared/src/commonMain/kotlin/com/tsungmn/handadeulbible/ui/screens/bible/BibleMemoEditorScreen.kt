package com.tsungmn.handadeulbible.ui.screens.bible

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.domain.model.DrawingDocument
import com.tsungmn.handadeulbible.domain.model.DrawingDocumentCodec
import com.tsungmn.handadeulbible.domain.model.DrawingPoint
import com.tsungmn.handadeulbible.domain.model.DrawingStroke
import com.tsungmn.handadeulbible.domain.model.DrawingToolType
import com.tsungmn.handadeulbible.domain.model.VerseMemoItem
import com.tsungmn.handadeulbible.ui.components.AdaptiveContentContainer
import com.tsungmn.handadeulbible.ui.components.HandadeulBottomSheet
import com.tsungmn.handadeulbible.ui.components.HandadeulSheetActionRow
import com.tsungmn.handadeulbible.ui.components.bottomSystemOrImePadding
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulScriptType
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import com.tsungmn.handadeulbible.ui.theme.VerseHighlightColor
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_arrow_back
import handadeul_bible.shared.generated.resources.ic_delete_forever
import handadeul_bible.shared.generated.resources.ic_draw
import handadeul_bible.shared.generated.resources.ic_edit
import handadeul_bible.shared.generated.resources.ic_ink_eraser
import handadeul_bible.shared.generated.resources.ic_ink_highlighter
import handadeul_bible.shared.generated.resources.ic_keyboard
import handadeul_bible.shared.generated.resources.ic_keyboard_arrow_down
import handadeul_bible.shared.generated.resources.ic_keyboard_arrow_up
import handadeul_bible.shared.generated.resources.ic_redo
import handadeul_bible.shared.generated.resources.ic_undo
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import kotlin.math.hypot

private enum class MemoEditorMode {
    KEYBOARD,
    DRAW,
}

private enum class ActiveDrawTool {
    PEN,
    HIGHLIGHTER,
    ERASER,
}

private val DRAWING_COLOR_KEYS = listOf("ink", "primary", "yellow", "coral", "mint", "sky")
private const val PEN_WIDTH_RATIO = 0.007f
private const val HIGHLIGHTER_WIDTH_RATIO = 0.032f
private const val HIGHLIGHTER_ALPHA = 0.35f
private const val ERASER_HIT_RADIUS = 0.045f
private const val MAX_UNDO_HISTORY = 40

/**
 * 전용 전체 페이지 리치 메모 에디터 (Phase 2.5b)
 * - 선택 구절 접기/펼치기 카드 (Noto Serif)
 * - 이전 연결/그룹 메모 히스토리 타임라인 (단일 절 메모 작성 시 기존 그룹 메모 함께 열람 + 1탭 편집)
 * - 분리된 텍스트 블록 + 정규화 좌표(0f..1f) 벡터 드로잉 캔버스 (펜·형광펜·지우개·Undo/Redo)
 * - 뒤로가기 및 완료 시 자동 저장
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleMemoEditorScreen(
    session: MemoEditorSession,
    scriptureScale: Float = 1.0f,
    onSaveAndClose: (text: String, drawingJson: String?) -> Unit,
    onDeleteMemo: (memoId: String) -> Unit,
    onEditRelatedMemo: (VerseMemoItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    var memoText by remember(session.editingMemoId, session.verseStart, session.verseEnd) {
        mutableStateOf(session.initialText)
    }
    val textUndoStack = remember(session.editingMemoId, session.verseStart, session.verseEnd) {
        mutableStateListOf<String>()
    }
    val textRedoStack = remember(session.editingMemoId, session.verseStart, session.verseEnd) {
        mutableStateListOf<String>()
    }

    val initialDoc = remember(session.editingMemoId, session.initialDrawingJson) {
        DrawingDocumentCodec.decode(session.initialDrawingJson)
    }
    var strokes by remember(session.editingMemoId, session.verseStart, session.verseEnd) {
        mutableStateOf(initialDoc.strokes)
    }
    val drawUndoStack = remember(session.editingMemoId, session.verseStart, session.verseEnd) {
        mutableStateListOf<List<DrawingStroke>>()
    }
    val drawRedoStack = remember(session.editingMemoId, session.verseStart, session.verseEnd) {
        mutableStateListOf<List<DrawingStroke>>()
    }

    var editorMode by remember { mutableStateOf(MemoEditorMode.KEYBOARD) }
    var activeTool by remember { mutableStateOf(ActiveDrawTool.PEN) }
    var activeColorKey by remember { mutableStateOf("ink") }
    var isVerseCardExpanded by remember { mutableStateOf(false) }
    var isRelatedExpanded by remember { mutableStateOf(true) }
    var isCanvasVisible by remember(session.editingMemoId, session.initialDrawingJson) {
        mutableStateOf(initialDoc.strokes.isNotEmpty())
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    fun encodeCurrentDrawing(): String? = DrawingDocumentCodec.encode(
        DrawingDocument(strokes = strokes),
    )

    fun saveAndExit() {
        onSaveAndClose(memoText, encodeCurrentDrawing())
    }

    fun pushUndo(stack: MutableList<String>, value: String) {
        if (stack.size >= MAX_UNDO_HISTORY) stack.removeAt(0)
        stack.add(value)
    }

    fun pushDrawUndo(snapshot: List<DrawingStroke>) {
        if (drawUndoStack.size >= MAX_UNDO_HISTORY) drawUndoStack.removeAt(0)
        drawUndoStack.add(snapshot)
    }

    PlatformBackHandler(enabled = true) {
        if (showDeleteConfirm) {
            showDeleteConfirm = false
        } else {
            saveAndExit()
        }
    }

    val rangeText = if (session.verseStart == session.verseEnd) {
        "${session.verseStart}"
    } else {
        "${session.verseStart}~${session.verseEnd}"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .bottomSystemOrImePadding(),
    ) {
        // 상단 헤더 (뒤로가기 자동 저장 + 구절 제목 + 삭제/완료)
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
                onClick = ::saveAndExit,
                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_arrow_back),
                    contentDescription = "저장 후 돌아가기",
                    modifier = Modifier.size(HandadeulSizes.iconDefault),
                    tint = colorScheme.onSurface,
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${session.bookName} ${session.chapter}:$rangeText",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (session.editingMemoId != null) "메모 수정 · 자동 저장" else "새 메모 · 자동 저장",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                    color = extendedColors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (session.editingMemoId != null) {
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_delete_forever),
                        contentDescription = "메모 삭제",
                        modifier = Modifier.size(HandadeulSizes.iconDefault),
                        tint = colorScheme.error,
                    )
                }
            }

            Surface(
                onClick = ::saveAndExit,
                shape = HandadeulRadii.Pill,
                color = colorScheme.primary,
                contentColor = colorScheme.onPrimary,
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
                modifier = Modifier
                    .padding(end = HandadeulSpacing.xs)
                    .defaultMinSize(minHeight = HandadeulSizes.homeCompactPillHeight),
            ) {
                Box(
                    modifier = Modifier.padding(
                        horizontal = HandadeulSpacing.md,
                        vertical = HandadeulSpacing.xs,
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "완료",
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onPrimary,
                        maxLines = 1,
                    )
                }
            }
        }

        HorizontalDivider(
            thickness = HandadeulBorders.defaultWidth,
            color = extendedColors.divider,
        )

        // 본문 스크롤 영역 (넓은 화면에서는 readableMaxWidth / 드로잉 활성 시 좌우 2단)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .horizontalSafeDrawingPadding(),
        ) {
            val isWide = maxWidth >= HandadeulSizes.adaptiveWideBreakpoint
            val showDrawingBlock = isCanvasVisible || editorMode == MemoEditorMode.DRAW
            val isSideBySide = isWide && showDrawingBlock

            AdaptiveContentContainer(
                maxWidth = if (isSideBySide) HandadeulSizes.dashboardMaxWidth else HandadeulSizes.readableMaxWidth,
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = HandadeulSpacing.screenHorizontal,
                            vertical = HandadeulSpacing.md,
                        ),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                ) {
            // 1. 선택 구절 접기/펼치기 카드 (Noto Serif)
            if (session.selectedVerses.isNotEmpty()) {
                Surface(
                    onClick = { isVerseCardExpanded = !isVerseCardExpanded },
                    modifier = Modifier.fillMaxWidth(),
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
                            Text(
                                text = "선택 구절 ($rangeText)",
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.primary,
                            )
                            Icon(
                                painter = painterResource(
                                    if (isVerseCardExpanded) {
                                        Res.drawable.ic_keyboard_arrow_up
                                    } else {
                                        Res.drawable.ic_keyboard_arrow_down
                                    },
                                ),
                                contentDescription = if (isVerseCardExpanded) "접기" else "펼치기",
                                modifier = Modifier.size(HandadeulSizes.iconInline),
                                tint = extendedColors.textMuted,
                            )
                        }
                        val combinedPrimary = session.selectedVerses.joinToString(" ") {
                            "${it.verseNumber} ${it.primaryText}"
                        }
                        Text(
                            text = combinedPrimary,
                            style = HandadeulTheme.scriptureTypography.scriptureBody.copy(
                                fontSize = HandadeulTheme.scriptureTypography.scriptureBody.fontSize * scriptureScale,
                                lineHeight = HandadeulTheme.scriptureTypography.scriptureBody.lineHeight * scriptureScale,
                            ),
                            color = colorScheme.onSurface,
                            maxLines = if (isVerseCardExpanded) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val secondaryVerses = session.selectedVerses.mapNotNull { it.secondaryText }
                        if (isVerseCardExpanded && secondaryVerses.isNotEmpty()) {
                            Text(
                                text = secondaryVerses.joinToString(" "),
                                style = HandadeulTheme.scriptureTypography.scriptureSecondary.copy(
                                    fontSize = HandadeulTheme.scriptureTypography.scriptureSecondary.fontSize * scriptureScale,
                                    lineHeight = HandadeulTheme.scriptureTypography.scriptureSecondary.lineHeight * scriptureScale,
                                ),
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 2. 이전 연결 메모 (그룹 메모 포함)
            if (session.relatedMemos.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(HandadeulRadii.sm))
                            .clickable { isRelatedExpanded = !isRelatedExpanded }
                            .padding(vertical = HandadeulSpacing.xxs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "이전 연결 메모 (${session.relatedMemos.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Icon(
                            painter = painterResource(
                                if (isRelatedExpanded) {
                                    Res.drawable.ic_keyboard_arrow_up
                                } else {
                                    Res.drawable.ic_keyboard_arrow_down
                                },
                            ),
                            contentDescription = if (isRelatedExpanded) "이전 메모 접기" else "이전 메모 펼치기",
                            modifier = Modifier.size(HandadeulSizes.iconInline),
                            tint = extendedColors.textMuted,
                        )
                    }

                    AnimatedVisibility(
                        visible = isRelatedExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                            session.relatedMemos.forEach { related ->
                                val relatedRange = if (related.verseStart == related.verseEnd) {
                                    "${related.verseStart}절"
                                } else {
                                    "${related.verseStart}~${related.verseEnd}절"
                                }
                                val relatedStrokes = remember(related.drawingStrokesJson) {
                                    DrawingDocumentCodec.decode(related.drawingStrokesJson).strokes
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(HandadeulRadii.md),
                                    color = extendedColors.surfaceSubtle,
                                    border = BorderStroke(
                                        HandadeulBorders.defaultWidth,
                                        colorScheme.outlineVariant,
                                    ),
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
                                                contentColor = colorScheme.onPrimaryContainer,
                                                tonalElevation = HandadeulElevation.flat,
                                                shadowElevation = HandadeulElevation.flat,
                                            ) {
                                                Text(
                                                    text = relatedRange,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(
                                                        horizontal = HandadeulSpacing.sm,
                                                        vertical = HandadeulSpacing.xxs,
                                                    ),
                                                )
                                            }
                                            Surface(
                                                onClick = { onEditRelatedMemo(related) },
                                                shape = HandadeulRadii.Chip,
                                                color = colorScheme.surface,
                                                border = BorderStroke(
                                                    HandadeulBorders.defaultWidth,
                                                    colorScheme.outline,
                                                ),
                                                tonalElevation = HandadeulElevation.flat,
                                                shadowElevation = HandadeulElevation.flat,
                                            ) {
                                                Text(
                                                    text = "편집",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colorScheme.primary,
                                                    modifier = Modifier.padding(
                                                        horizontal = HandadeulSpacing.sm,
                                                        vertical = HandadeulSpacing.xs,
                                                    ),
                                                )
                                            }
                                        }
                                        if (related.content.isNotBlank()) {
                                            Text(
                                                text = related.content,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = colorScheme.onSurface,
                                            )
                                        }
                                        if (relatedStrokes.isNotEmpty()) {
                                            MemoDrawingPreview(
                                                strokes = relatedStrokes,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(HandadeulSizes.drawingThumbnailHeight),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3 & 4. 텍스트 메모 + 벡터 드로잉 캔버스 (넓은 화면에서 드로잉 활성 시 좌/우 2단 배치)
            val textEditorSection: @Composable (Modifier) -> Unit = { sectionModifier ->
                Column(
                    modifier = sectionModifier,
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    Text(
                        text = "텍스트 메모",
                        style = MaterialTheme.typography.labelSmall,
                        color = extendedColors.textMuted,
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = HandadeulSizes.memoTextMinHeight),
                        shape = RoundedCornerShape(HandadeulRadii.lg),
                        color = colorScheme.surface,
                        border = BorderStroke(
                            width = if (editorMode == MemoEditorMode.KEYBOARD) {
                                HandadeulBorders.selectedWidth
                            } else {
                                HandadeulBorders.defaultWidth
                            },
                            color = if (editorMode == MemoEditorMode.KEYBOARD) {
                                colorScheme.primary.copy(alpha = 0.5f)
                            } else {
                                colorScheme.outlineVariant
                            },
                        ),
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(HandadeulSpacing.md),
                        ) {
                            if (memoText.isEmpty()) {
                                Text(
                                    text = "말씀 묵상이나 설교 핵심을 자유롭게 적어보세요.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = extendedColors.textMuted,
                                )
                            }
                            BasicTextField(
                                value = memoText,
                                onValueChange = { updated ->
                                    if (updated != memoText) {
                                        pushUndo(textUndoStack, memoText)
                                        textRedoStack.clear()
                                        memoText = updated
                                    }
                                },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = HandadeulSizes.memoTextMinHeight),
                            )
                        }
                    }
                }
            }

            val drawingCanvasSection: @Composable (Modifier) -> Unit = { sectionModifier ->
                Column(
                    modifier = sectionModifier,
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "손글씨 · 스케치",
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.textMuted,
                        )
                        if (strokes.isNotEmpty()) {
                            Text(
                                text = "전체 지우기",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.error,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(HandadeulRadii.sm))
                                    .clickable {
                                        pushDrawUndo(strokes)
                                        drawRedoStack.clear()
                                        strokes = emptyList()
                                    }
                                    .padding(
                                        horizontal = HandadeulSpacing.xs,
                                        vertical = HandadeulSpacing.xxs,
                                    ),
                            )
                        }
                    }

                    MemoDrawingCanvas(
                        strokes = strokes,
                        isDrawingEnabled = editorMode == MemoEditorMode.DRAW,
                        activeTool = activeTool,
                        activeColorKey = activeColorKey,
                        onStrokeCompleted = { newStroke ->
                            pushDrawUndo(strokes)
                            drawRedoStack.clear()
                            strokes = strokes + newStroke
                        },
                        onStrokesErased = { nextStrokes ->
                            pushDrawUndo(strokes)
                            drawRedoStack.clear()
                            strokes = nextStrokes
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(HandadeulSizes.drawingCanvasHeight),
                    )
                }
            }

            if (isSideBySide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                    verticalAlignment = Alignment.Top,
                ) {
                    textEditorSection(Modifier.weight(1f))
                    drawingCanvasSection(Modifier.weight(1f))
                }
            } else {
                textEditorSection(Modifier.fillMaxWidth())

                if (showDrawingBlock) {
                    drawingCanvasSection(Modifier.fillMaxWidth())
                } else {
                    Surface(
                        onClick = {
                            isCanvasVisible = true
                            editorMode = MemoEditorMode.DRAW
                            activeTool = ActiveDrawTool.PEN
                        },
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
                                    horizontal = HandadeulSpacing.md,
                                    vertical = HandadeulSpacing.sm,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_draw),
                                contentDescription = null,
                                modifier = Modifier.size(HandadeulSizes.iconInline),
                                tint = colorScheme.primary,
                            )
                            Text(
                                text = "손글씨·스케치 영역 열기",
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
                }
            }
        }

        // 하단 그리기 색상 팔레트 (그리기 모드 + 펜/형광펜 선택 시 노출)
        AnimatedVisibility(
            visible = editorMode == MemoEditorMode.DRAW && activeTool != ActiveDrawTool.ERASER,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colorScheme.surface)
                    .padding(
                        horizontal = HandadeulSpacing.md,
                        vertical = HandadeulSpacing.xs,
                    ),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DRAWING_COLOR_KEYS.forEach { key ->
                    val swatchColor = resolveDrawingColor(key)
                    val selected = activeColorKey == key
                    Box(
                        modifier = Modifier
                            .size(HandadeulSizes.minTouchTarget)
                            .clip(CircleShape)
                            .clickable { activeColorKey = key },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(HandadeulSizes.drawingSwatchSize)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (selected) {
                                        HandadeulBorders.selectedWidth
                                    } else {
                                        HandadeulBorders.defaultWidth
                                    },
                                    color = if (selected) colorScheme.primary else colorScheme.outlineVariant,
                                    shape = CircleShape,
                                ),
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = HandadeulBorders.defaultWidth,
            color = extendedColors.divider,
        )

        // 하단 노트 툴바: [키보드/그리기 전환] [Undo] [Redo] [펜] [형광펜] [지우개]
        val canUndo = if (editorMode == MemoEditorMode.DRAW) {
            drawUndoStack.isNotEmpty()
        } else {
            textUndoStack.isNotEmpty()
        }
        val canRedo = if (editorMode == MemoEditorMode.DRAW) {
            drawRedoStack.isNotEmpty()
        } else {
            textRedoStack.isNotEmpty()
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(HandadeulSizes.memoToolbarHeight)
                .background(colorScheme.surface)
                .horizontalSafeDrawingPadding()
                .padding(horizontal = HandadeulSpacing.xs),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MemoToolbarIcon(
                iconRes = if (editorMode == MemoEditorMode.DRAW) Res.drawable.ic_keyboard else Res.drawable.ic_draw,
                contentDescription = if (editorMode == MemoEditorMode.DRAW) "키보드 모드로 전환" else "그리기 모드로 전환",
                selected = editorMode == MemoEditorMode.DRAW,
                onClick = {
                    if (editorMode == MemoEditorMode.DRAW) {
                        editorMode = MemoEditorMode.KEYBOARD
                    } else {
                        isCanvasVisible = true
                        editorMode = MemoEditorMode.DRAW
                    }
                },
            )
            MemoToolbarIcon(
                iconRes = Res.drawable.ic_undo,
                contentDescription = "실행 취소",
                enabled = canUndo,
                onClick = {
                    if (editorMode == MemoEditorMode.DRAW) {
                        if (drawUndoStack.isNotEmpty()) {
                            drawRedoStack.add(strokes)
                            strokes = drawUndoStack.removeAt(drawUndoStack.lastIndex)
                        }
                    } else {
                        if (textUndoStack.isNotEmpty()) {
                            textRedoStack.add(memoText)
                            memoText = textUndoStack.removeAt(textUndoStack.lastIndex)
                        }
                    }
                },
            )
            MemoToolbarIcon(
                iconRes = Res.drawable.ic_redo,
                contentDescription = "다시 실행",
                enabled = canRedo,
                onClick = {
                    if (editorMode == MemoEditorMode.DRAW) {
                        if (drawRedoStack.isNotEmpty()) {
                            drawUndoStack.add(strokes)
                            strokes = drawRedoStack.removeAt(drawRedoStack.lastIndex)
                        }
                    } else {
                        if (textRedoStack.isNotEmpty()) {
                            textUndoStack.add(memoText)
                            memoText = textRedoStack.removeAt(textRedoStack.lastIndex)
                        }
                    }
                },
            )
            MemoToolbarIcon(
                iconRes = Res.drawable.ic_edit,
                contentDescription = "일반 펜",
                selected = editorMode == MemoEditorMode.DRAW && activeTool == ActiveDrawTool.PEN,
                onClick = {
                    isCanvasVisible = true
                    editorMode = MemoEditorMode.DRAW
                    activeTool = ActiveDrawTool.PEN
                },
            )
            MemoToolbarIcon(
                iconRes = Res.drawable.ic_ink_highlighter,
                contentDescription = "형광펜",
                selected = editorMode == MemoEditorMode.DRAW && activeTool == ActiveDrawTool.HIGHLIGHTER,
                onClick = {
                    isCanvasVisible = true
                    editorMode = MemoEditorMode.DRAW
                    activeTool = ActiveDrawTool.HIGHLIGHTER
                },
            )
            MemoToolbarIcon(
                iconRes = Res.drawable.ic_ink_eraser,
                contentDescription = "지우개",
                selected = editorMode == MemoEditorMode.DRAW && activeTool == ActiveDrawTool.ERASER,
                onClick = {
                    isCanvasVisible = true
                    editorMode = MemoEditorMode.DRAW
                    activeTool = ActiveDrawTool.ERASER
                },
            )
        }
    }

    if (showDeleteConfirm && session.editingMemoId != null) {
        HandadeulBottomSheet(
            onDismissRequest = { showDeleteConfirm = false },
            isFormSheet = true,
            iconRes = Res.drawable.ic_delete_forever,
            iconTint = colorScheme.error,
            title = "이 메모를 삭제할까요?",
        ) {
            Text(
                text = "삭제한 텍스트와 손글씨는 복구할 수 없어요.",
                style = MaterialTheme.typography.bodyLarge,
                color = colorScheme.onSurfaceVariant,
            )
            HandadeulSheetActionRow(
                cancelText = "취소",
                confirmText = "삭제",
                isDestructive = true,
                onCancel = { showDeleteConfirm = false },
                onConfirm = {
                    showDeleteConfirm = false
                    onDeleteMemo(session.editingMemoId)
                },
            )
        }
    }
}

@Composable
private fun MemoToolbarIcon(
    iconRes: DrawableResource,
    contentDescription: String,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val tint = when {
        !enabled -> colorScheme.outline
        selected -> colorScheme.primary
        else -> colorScheme.onSurfaceVariant
    }
    val containerColor = if (selected) colorScheme.primaryContainer else Color.Transparent

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = containerColor,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                modifier = Modifier.size(HandadeulSizes.iconDefault),
                tint = tint,
            )
        }
    }
}

@Composable
private fun MemoDrawingCanvas(
    strokes: List<DrawingStroke>,
    isDrawingEnabled: Boolean,
    activeTool: ActiveDrawTool,
    activeColorKey: String,
    onStrokeCompleted: (DrawingStroke) -> Unit,
    onStrokesErased: (List<DrawingStroke>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val activeColor = resolveDrawingColor(activeColorKey)
    val inkColor = colorScheme.onSurface
    val primaryColor = colorScheme.primary
    val highlightPalette = HandadeulTheme.colors.highlightPalette

    var livePoints by remember { mutableStateOf<List<DrawingPoint>>(emptyList()) }
    var eraserDirty by remember { mutableStateOf(false) }
    var workingStrokes by remember { mutableStateOf(strokes) }

    // 외부 상태(Undo/Redo/초기화)와 동기화
    val displayedStrokes = if (eraserDirty) workingStrokes else strokes

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(HandadeulRadii.lg),
        color = colorScheme.surface,
        border = BorderStroke(
            width = if (isDrawingEnabled) HandadeulBorders.selectedWidth else HandadeulBorders.defaultWidth,
            color = if (isDrawingEnabled) colorScheme.primary.copy(alpha = 0.6f) else colorScheme.outlineVariant,
        ),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .then(
                    if (isDrawingEnabled) {
                        Modifier.pointerInput(activeTool, activeColorKey, strokes) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val pt = DrawingPoint(
                                        x = (offset.x / w).coerceIn(0f, 1f),
                                        y = (offset.y / h).coerceIn(0f, 1f),
                                    )
                                    if (activeTool == ActiveDrawTool.ERASER) {
                                        workingStrokes = strokes
                                        val next = eraseNearPoint(workingStrokes, pt)
                                        if (next.size != workingStrokes.size) {
                                            workingStrokes = next
                                            eraserDirty = true
                                        }
                                    } else {
                                        livePoints = listOf(pt)
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val pt = DrawingPoint(
                                        x = (change.position.x / w).coerceIn(0f, 1f),
                                        y = (change.position.y / h).coerceIn(0f, 1f),
                                    )
                                    if (activeTool == ActiveDrawTool.ERASER) {
                                        val base = if (eraserDirty) workingStrokes else strokes
                                        val next = eraseNearPoint(base, pt)
                                        if (next.size != base.size) {
                                            workingStrokes = next
                                            eraserDirty = true
                                        }
                                    } else {
                                        livePoints = livePoints + pt
                                    }
                                },
                                onDragEnd = {
                                    if (activeTool == ActiveDrawTool.ERASER) {
                                        if (eraserDirty) {
                                            onStrokesErased(workingStrokes)
                                            eraserDirty = false
                                        }
                                    } else if (livePoints.isNotEmpty()) {
                                        val toolType = if (activeTool == ActiveDrawTool.HIGHLIGHTER) {
                                            DrawingToolType.HIGHLIGHTER
                                        } else {
                                            DrawingToolType.PEN
                                        }
                                        val widthRatio = if (toolType == DrawingToolType.HIGHLIGHTER) {
                                            HIGHLIGHTER_WIDTH_RATIO
                                        } else {
                                            PEN_WIDTH_RATIO
                                        }
                                        onStrokeCompleted(
                                            DrawingStroke(
                                                tool = toolType,
                                                colorKey = activeColorKey,
                                                widthRatio = widthRatio,
                                                points = livePoints,
                                            ),
                                        )
                                        livePoints = emptyList()
                                    }
                                },
                                onDragCancel = {
                                    livePoints = emptyList()
                                    eraserDirty = false
                                },
                            )
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            if (displayedStrokes.isEmpty() && livePoints.isEmpty()) {
                Text(
                    text = if (isDrawingEnabled) "여기에 손가락이나 펜으로 그려보세요." else "그리기 모드를 켜면 스케치할 수 있어요.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HandadeulTheme.colors.textMuted,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                displayedStrokes.forEach { stroke ->
                    drawNormalizedStroke(
                        stroke = stroke,
                        color = resolveStrokeColorStatic(
                            key = stroke.colorKey,
                            inkColor = inkColor,
                            primaryColor = primaryColor,
                            palette = highlightPalette,
                        ),
                    )
                }
                if (livePoints.isNotEmpty()) {
                    val toolType = if (activeTool == ActiveDrawTool.HIGHLIGHTER) {
                        DrawingToolType.HIGHLIGHTER
                    } else {
                        DrawingToolType.PEN
                    }
                    val widthRatio = if (toolType == DrawingToolType.HIGHLIGHTER) {
                        HIGHLIGHTER_WIDTH_RATIO
                    } else {
                        PEN_WIDTH_RATIO
                    }
                    drawNormalizedStroke(
                        stroke = DrawingStroke(
                            tool = toolType,
                            colorKey = activeColorKey,
                            widthRatio = widthRatio,
                            points = livePoints,
                        ),
                        color = activeColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun MemoDrawingPreview(
    strokes: List<DrawingStroke>,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val inkColor = colorScheme.onSurface
    val primaryColor = colorScheme.primary
    val highlightPalette = HandadeulTheme.colors.highlightPalette

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(HandadeulRadii.sm),
        color = colorScheme.surface,
        border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
        ) {
            strokes.forEach { stroke ->
                drawNormalizedStroke(
                    stroke = stroke,
                    color = resolveStrokeColorStatic(
                        key = stroke.colorKey,
                        inkColor = inkColor,
                        primaryColor = primaryColor,
                        palette = highlightPalette,
                    ),
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNormalizedStroke(
    stroke: DrawingStroke,
    color: Color,
) {
    if (stroke.points.isEmpty()) return
    val baseDim = size.width.coerceAtLeast(1f)
    val strokeWidth = (stroke.widthRatio * baseDim).coerceAtLeast(2f)
    val effectiveColor = if (stroke.tool == DrawingToolType.HIGHLIGHTER) {
        color.copy(alpha = HIGHLIGHTER_ALPHA)
    } else {
        color
    }

    if (stroke.points.size == 1) {
        val p = stroke.points.first()
        drawCircle(
            color = effectiveColor,
            radius = strokeWidth / 2f,
            center = Offset(p.x * size.width, p.y * size.height),
        )
        return
    }

    val path = Path().apply {
        val first = stroke.points.first()
        moveTo(first.x * size.width, first.y * size.height)
        for (i in 1 until stroke.points.size) {
            val pt = stroke.points[i]
            lineTo(pt.x * size.width, pt.y * size.height)
        }
    }
    drawPath(
        path = path,
        color = effectiveColor,
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}

private fun eraseNearPoint(
    strokes: List<DrawingStroke>,
    target: DrawingPoint,
): List<DrawingStroke> = strokes.filterNot { stroke ->
    stroke.points.any { pt ->
        hypot((pt.x - target.x).toDouble(), (pt.y - target.y).toDouble()) <= ERASER_HIT_RADIUS
    }
}

@Composable
private fun resolveDrawingColor(key: String): Color = resolveStrokeColorStatic(
    key = key,
    inkColor = MaterialTheme.colorScheme.onSurface,
    primaryColor = MaterialTheme.colorScheme.primary,
    palette = HandadeulTheme.colors.highlightPalette,
)

private fun resolveStrokeColorStatic(
    key: String,
    inkColor: Color,
    primaryColor: Color,
    palette: Map<VerseHighlightColor, com.tsungmn.handadeulbible.ui.theme.VerseHighlightColors>,
): Color = when (key) {
    "ink" -> inkColor
    "primary" -> primaryColor
    else -> {
        val enumKey = VerseHighlightColor.fromKey(key)
        palette[enumKey]?.swatch ?: inkColor
    }
}

@Preview
@Composable
private fun BibleMemoEditorLightPreview() {
    HandadeulTheme(darkTheme = false) {
        BibleMemoEditorScreen(
            session = sampleMemoSession(),
            onSaveAndClose = { _, _ -> },
            onDeleteMemo = {},
            onEditRelatedMemo = {},
        )
    }
}

@Preview
@Composable
private fun BibleMemoEditorDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        BibleMemoEditorScreen(
            session = sampleMemoSession(),
            onSaveAndClose = { _, _ -> },
            onDeleteMemo = {},
            onEditRelatedMemo = {},
        )
    }
}

private fun sampleMemoSession() = MemoEditorSession(
    editingMemoId = null,
    bookId = 1,
    bookName = "창세기",
    chapter = 1,
    verseStart = 2,
    verseEnd = 2,
    selectedVerses = listOf(
        BibleVerseUiModel(
            verseNumber = 2,
            primaryText = "땅이 혼돈하고 공허하며 흑암이 깊음 위에 있고 하나님의 영은 수면 위에 운행하시니라",
            secondaryText = "Газар нь хэлбэржээгүй, хоосон төдийгүй оёоргүй гүний гадаргууд харанхуй бүрхэж байлаа.",
            primaryScriptType = HandadeulScriptType.HANGUL,
            secondaryScriptType = HandadeulScriptType.LATIN_CYRILLIC,
            isBookmarked = false,
            memoCount = 1,
            hasVisualMedia = false,
            relatedSermonCount = 0,
        ),
    ),
    initialText = "하나님의 영이 혼돈 속에서도 운행하신다는 말씀이 위로가 됩니다.",
    initialDrawingJson = null,
    relatedMemos = listOf(
        VerseMemoItem(
            id = "prev_group",
            bookId = 1,
            chapter = 1,
            verseStart = 1,
            verseEnd = 3,
            content = "주일예배: 창조의 질서는 말씀에서 시작된다.",
            drawingStrokesJson = null,
            updatedAt = 100L,
        ),
    ),
)

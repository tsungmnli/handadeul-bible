package com.tsungmn.handadeulbible.ui.screens.bible

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.tsungmn.handadeulbible.core.i18n.QuickJumpResult
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.DailyVerse
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulBottomSheet
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.components.HandadeulUnderlineTabRow
import com.tsungmn.handadeulbible.ui.components.UnderlineTabButton
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme

private const val TAB_BOOK = 0
private const val TAB_CHAPTER = 1
private const val TAB_VERSE = 2
private const val GRID_COLUMNS = 5

/**
 * 단일 통합 성경 이동 바텀시트 (Phase 2.4)
 * - 기존 권→장→절 4단계 화면 푸시를 대체
 * - 한 줄 퀵점프("창 1:1", "Эхлэл 1:1", "Gen 1:1", "创 1:1") + 본문 검색 + 3탭(권|장|절)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleQuickJumpSheet(
    currentBook: BibleBookInfo,
    currentChapter: Int,
    books: List<BibleBookInfo>,
    query: String,
    quickJumpMatch: QuickJumpResult?,
    searchResults: List<DailyVerse>,
    verseNumbersPreview: List<Int>,
    onQueryChange: (String) -> Unit,
    onRequestVerseNumbers: (BibleBookInfo, Int) -> Unit,
    onSelectPassage: (bookId: Int, chapter: Int, verse: Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(TAB_BOOK) }
    var draftBook by remember(currentBook) { mutableStateOf(currentBook) }
    var draftChapter by remember(currentChapter) { mutableIntStateOf(currentChapter) }
    var selectedSortGroup by remember { mutableStateOf<String?>(null) }

    val sortGroups = remember(books) { books.map { it.sortGroup }.distinct() }
    val filteredBooks = remember(books, selectedSortGroup) {
        if (selectedSortGroup == null) books else books.filter { it.sortGroup == selectedSortGroup }
    }

    HandadeulBottomSheet(
        onDismissRequest = onDismiss,
        isFormSheet = true,
        title = "성경 이동 및 검색",
    ) {
        HandadeulTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = "창 1:1 · Gen 1:1 · 본문 검색",
        )

        if (quickJumpMatch != null) {
            val matchLabel = buildString {
                append("${quickJumpMatch.book.fullName} ${quickJumpMatch.chapter}장")
                if (quickJumpMatch.verse != null) append(" ${quickJumpMatch.verse}절")
                append(" 바로 이동 →")
            }
            Surface(
                onClick = {
                    onSelectPassage(
                        quickJumpMatch.book.bookId,
                        quickJumpMatch.chapter,
                        quickJumpMatch.verse,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HandadeulRadii.lg),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
            ) {
                Text(
                    text = matchLabel,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(HandadeulSpacing.md),
                )
            }
        }

        if (query.isNotBlank()) {
            if (searchResults.isEmpty() && quickJumpMatch == null) {
                HandadeulEmptyState(
                    title = "일치하는 구절이 없어요",
                    description = "다른 키워드나 책 약칭(예: 창 1:1, 출 25)을 입력해보세요.",
                )
            } else if (searchResults.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = HandadeulSizes.bottomBarHeight * 4),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                ) {
                    items(searchResults) { item ->
                        Surface(
                            onClick = { onSelectPassage(item.bookId, item.chapter, item.verse) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(HandadeulRadii.md),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                HandadeulBorders.defaultWidth,
                                MaterialTheme.colorScheme.outlineVariant,
                            ),
                            tonalElevation = HandadeulElevation.flat,
                            shadowElevation = HandadeulElevation.flat,
                        ) {
                            Column(
                                modifier = Modifier.padding(HandadeulSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                            ) {
                                Text(
                                    text = item.formattedReference,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = item.text,
                                    style = HandadeulTheme.scriptureTypography.scriptureSecondary,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            HandadeulUnderlineTabRow {
                UnderlineTabButton(
                    text = "권",
                    selected = activeTab == TAB_BOOK,
                    onClick = { activeTab = TAB_BOOK },
                    modifier = Modifier.weight(1f),
                )
                UnderlineTabButton(
                    text = "장 (${draftBook.shortName})",
                    selected = activeTab == TAB_CHAPTER,
                    onClick = { activeTab = TAB_CHAPTER },
                    modifier = Modifier.weight(1f),
                )
                UnderlineTabButton(
                    text = "절 (${draftChapter}장)",
                    selected = activeTab == TAB_VERSE,
                    onClick = {
                        onRequestVerseNumbers(draftBook, draftChapter)
                        activeTab = TAB_VERSE
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            when (activeTab) {
                TAB_BOOK -> {
                    if (sortGroups.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                        ) {
                            ClipChip(
                                text = "전체",
                                selected = selectedSortGroup == null,
                                onClick = { selectedSortGroup = null },
                            )
                            sortGroups.forEach { group ->
                                ClipChip(
                                    text = group,
                                    selected = selectedSortGroup == group,
                                    onClick = { selectedSortGroup = group },
                                )
                            }
                        }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = HandadeulSizes.bottomBarHeight * 3),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    ) {
                        items(filteredBooks, key = { it.bookId }) { book ->
                            val isSelected = book.bookId == draftBook.bookId
                            Surface(
                                onClick = {
                                    draftBook = book
                                    draftChapter = 1
                                    activeTab = TAB_CHAPTER
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(HandadeulRadii.md),
                                color = if (isSelected) {
                                    HandadeulTheme.colors.selectedSurface
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = if (isSelected) {
                                    BorderStroke(
                                        HandadeulBorders.selectedWidth,
                                        MaterialTheme.colorScheme.primary,
                                    )
                                } else {
                                    BorderStroke(
                                        HandadeulBorders.defaultWidth,
                                        MaterialTheme.colorScheme.outlineVariant,
                                    )
                                },
                                tonalElevation = HandadeulElevation.flat,
                                shadowElevation = HandadeulElevation.flat,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
                                        .padding(horizontal = HandadeulSpacing.md),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = book.fullName,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${book.chapterCount}장",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = HandadeulTheme.colors.textMuted,
                                    )
                                }
                            }
                        }
                    }
                }

                TAB_CHAPTER -> {
                    NumberSelectionGrid(
                        numbers = (1..draftBook.chapterCount).toList(),
                        selectedNumber = draftChapter,
                        onNumberClick = { ch ->
                            draftChapter = ch
                            onSelectPassage(draftBook.bookId, ch, null)
                        },
                    )
                }

                TAB_VERSE -> {
                    if (verseNumbersPreview.isEmpty()) {
                        HandadeulEmptyState(
                            title = "선택한 장의 절 목록이 비어 있어요",
                            description = "샘플 데이터는 창세기 1장, 출애굽기 25장, 잠언 16장, 전도서 1장을 포함합니다.",
                        )
                    } else {
                        NumberSelectionGrid(
                            numbers = verseNumbersPreview,
                            selectedNumber = null,
                            onNumberClick = { verse ->
                                onSelectPassage(draftBook.bookId, draftChapter, verse)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberSelectionGrid(
    numbers: List<Int>,
    selectedNumber: Int?,
    onNumberClick: (Int) -> Unit,
) {
    val rows = remember(numbers) { numbers.chunked(GRID_COLUMNS) }
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = HandadeulSizes.bottomBarHeight * 3),
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
    ) {
        items(rows) { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            ) {
                rowItems.forEach { num ->
                    val isSelected = num == selectedNumber
                    Surface(
                        onClick = { onNumberClick(num) },
                        shape = RoundedCornerShape(HandadeulRadii.md),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = if (!isSelected) {
                            BorderStroke(
                                HandadeulBorders.defaultWidth,
                                MaterialTheme.colorScheme.outlineVariant,
                            )
                        } else {
                            null
                        },
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = HandadeulSizes.chapterGridCellSize),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = num.toString(),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
                repeat(GRID_COLUMNS - rowItems.size) {
                    Box(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

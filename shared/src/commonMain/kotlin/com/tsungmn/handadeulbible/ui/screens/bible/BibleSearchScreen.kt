package com.tsungmn.handadeulbible.ui.screens.bible

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.core.database.CanonicalBibleCatalog
import com.tsungmn.handadeulbible.core.i18n.KoreanChoseongMatcher
import com.tsungmn.handadeulbible.core.i18n.QuickJumpResult
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.DailyVerse
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulButton
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.HandadeulUnderlineTabRow
import com.tsungmn.handadeulbible.ui.components.UnderlineTabButton
import com.tsungmn.handadeulbible.ui.components.bottomSystemOrImePadding
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_arrow_back
import handadeul_bible.shared.generated.resources.ic_book_2
import handadeul_bible.shared.generated.resources.ic_chevron_backward
import handadeul_bible.shared.generated.resources.ic_chevron_forward
import handadeul_bible.shared.generated.resources.ic_chevron_right
import handadeul_bible.shared.generated.resources.ic_search
import handadeul_bible.shared.generated.resources.ic_sort
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private const val SEARCH_TAB_BOOK = 0
private const val SEARCH_TAB_CHAPTER = 1
private const val SEARCH_TAB_VERSE = 2
private const val BOOK_GRID_COLUMNS = 3
private const val BOOK_GRID_COLUMNS_WIDE = 5
private const val NUMBER_GRID_COLUMNS = 5
private const val NUMBER_GRID_COLUMNS_WIDE = 8

private enum class BibleBookBrowseMode {
    Canonical,
    AlphabeticalSearch,
}

enum class BibleSearchPurpose {
    READ,
    PICK_PASSAGE_RANGE,
}

private data class VersePoint(
    val chapter: Int,
    val verse: Int,
) : Comparable<VersePoint> {
    override fun compareTo(other: VersePoint): Int {
        val chCmp = chapter.compareTo(other.chapter)
        return if (chCmp != 0) chCmp else verse.compareTo(other.verse)
    }
}

private enum class TestamentFilter(val code: String?, val label: String) {
    ALL(null, "전체"),
    OT("OT", "구약"),
    NT("NT", "신약"),
}

/**
 * 성경 검색 / 권·장·절 선택 전용 전체 페이지 (한다들성경.fig `성경 - 검색` 충실 재현 + 비판적 UX 보완)
 * - 모달 대신 전체 페이지로 제공하여 66권 3열 탐색·초성 검색·장/절 이동을 시원하게 처리
 * - Kritik/보완:
 *   1) 장/절 탭 상단에 "N장 바로 읽기 →" 버튼을 두어 장 단위 읽기 시 불필요한 탭 1회 단축
 *   2) 한국어 초성(ㅊㅅㄱ, ㄷㅅ 등) + 다국어 퀵점프(창 1:1, Gen 1:1, Эхлэл 1:2) + 본문 검색 통합
 */
@Composable
fun BibleSearchScreen(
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
    onNavigateBack: () -> Unit,
    initialSearchMode: Boolean = false,
    purpose: BibleSearchPurpose = BibleSearchPurpose.READ,
    onSelectPassageRange: ((bookId: Int, chapterStart: Int, verseStart: Int?, chapterEnd: Int?, verseEnd: Int?) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isPickerMode = purpose == BibleSearchPurpose.PICK_PASSAGE_RANGE
    var activeTab by remember { mutableIntStateOf(SEARCH_TAB_BOOK) }
    var browseMode by remember(initialSearchMode) {
        mutableStateOf(
            if (initialSearchMode) BibleBookBrowseMode.AlphabeticalSearch else BibleBookBrowseMode.Canonical,
        )
    }
    var canonicalTestament by remember {
        mutableStateOf(if (currentBook.testament == "NT") TestamentFilter.NT else TestamentFilter.OT)
    }
    var searchTestament by remember { mutableStateOf(TestamentFilter.ALL) }
    var draftBook by remember(currentBook) { mutableStateOf(currentBook) }
    var draftChapter by remember(currentChapter) { mutableIntStateOf(currentChapter) }
    var rangeStart by remember(draftBook) { mutableStateOf<VersePoint?>(null) }
    var rangeEnd by remember(draftBook) { mutableStateOf<VersePoint?>(null) }

    fun emitPassage(
        bookId: Int,
        chapterStart: Int,
        verseStart: Int?,
        chapterEnd: Int? = chapterStart,
        verseEnd: Int? = verseStart,
    ) {
        if (onSelectPassageRange != null) {
            onSelectPassageRange(bookId, chapterStart, verseStart, chapterEnd, verseEnd)
        } else {
            onSelectPassage(bookId, chapterStart, verseStart)
        }
    }

    val topBarTitle = when {
        isPickerMode && activeTab == SEARCH_TAB_BOOK -> "본문 구절 연결"
        isPickerMode && activeTab == SEARCH_TAB_CHAPTER -> "${draftBook.fullName} · 장 선택"
        activeTab == SEARCH_TAB_CHAPTER -> draftBook.fullName
        activeTab == SEARCH_TAB_VERSE -> "${draftBook.fullName} ${draftChapter}장"
        else -> null
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .horizontalSafeDrawingPadding()
            .bottomSystemOrImePadding(),
    ) {
        val isWide = maxWidth >= HandadeulSizes.landscapeSearchBreakpoint
        val bookColumns = if (isWide) BOOK_GRID_COLUMNS_WIDE else BOOK_GRID_COLUMNS
        val numberColumns = if (isWide) NUMBER_GRID_COLUMNS_WIDE else NUMBER_GRID_COLUMNS

        Column(modifier = Modifier.fillMaxSize()) {
            if (isWide) {
                LandscapeSearchTopBar(
                    title = topBarTitle,
                    activeTab = activeTab,
                    isSearchMode = browseMode == BibleBookBrowseMode.AlphabeticalSearch,
                    showQuickAction = !isPickerMode || activeTab == SEARCH_TAB_BOOK,
                    quickActionLabel = when (activeTab) {
                        SEARCH_TAB_BOOK -> if (browseMode == BibleBookBrowseMode.Canonical) "검색" else "성경순"
                        SEARCH_TAB_CHAPTER -> "${draftBook.shortName} ${draftChapter}장 읽기"
                        else -> "처음부터 읽기"
                    },
                    onNavigateBack = onNavigateBack,
                    onSelectTab = { tab ->
                        if (tab == SEARCH_TAB_VERSE) onRequestVerseNumbers(draftBook, draftChapter)
                        activeTab = tab
                    },
                    onQuickAction = {
                        when (activeTab) {
                            SEARCH_TAB_BOOK -> {
                                if (browseMode == BibleBookBrowseMode.Canonical) {
                                    browseMode = BibleBookBrowseMode.AlphabeticalSearch
                                } else {
                                    onQueryChange("")
                                    browseMode = BibleBookBrowseMode.Canonical
                                }
                            }
                            SEARCH_TAB_CHAPTER -> onSelectPassage(draftBook.bookId, draftChapter, null)
                            else -> onSelectPassage(draftBook.bookId, draftChapter, null)
                        }
                    },
                )
            } else {
                HandadeulTopBar(
                    title = topBarTitle,
                    onNavigateBack = onNavigateBack,
                    actions = {
                        if (isPickerMode && activeTab == SEARCH_TAB_VERSE) {
                            IconButton(
                                onClick = {
                                    val prev = (draftChapter - 1).coerceAtLeast(1)
                                    draftChapter = prev
                                    onRequestVerseNumbers(draftBook, prev)
                                },
                                enabled = draftChapter > 1,
                                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_chevron_backward),
                                    contentDescription = "이전 장",
                                    modifier = Modifier.size(HandadeulSizes.iconDefault),
                                    tint = if (draftChapter > 1) {
                                        MaterialTheme.colorScheme.onBackground
                                    } else {
                                        HandadeulTheme.colors.textInactive
                                    },
                                )
                            }
                            IconButton(
                                onClick = {
                                    val next = (draftChapter + 1).coerceAtMost(draftBook.chapterCount)
                                    draftChapter = next
                                    onRequestVerseNumbers(draftBook, next)
                                },
                                enabled = draftChapter < draftBook.chapterCount,
                                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_chevron_forward),
                                    contentDescription = "다음 장",
                                    modifier = Modifier.size(HandadeulSizes.iconDefault),
                                    tint = if (draftChapter < draftBook.chapterCount) {
                                        MaterialTheme.colorScheme.onBackground
                                    } else {
                                        HandadeulTheme.colors.textInactive
                                    },
                                )
                            }
                        }
                    },
                )

                HandadeulUnderlineTabRow(
                    modifier = Modifier.padding(horizontal = HandadeulSpacing.screenHorizontal),
                ) {
                    UnderlineTabButton(
                        text = "성경",
                        selected = activeTab == SEARCH_TAB_BOOK,
                        onClick = { activeTab = SEARCH_TAB_BOOK },
                        modifier = Modifier.weight(1f),
                    )
                    UnderlineTabButton(
                        text = "장",
                        selected = activeTab == SEARCH_TAB_CHAPTER,
                        onClick = { activeTab = SEARCH_TAB_CHAPTER },
                        modifier = Modifier.weight(1f),
                    )
                    UnderlineTabButton(
                        text = "절",
                        selected = activeTab == SEARCH_TAB_VERSE,
                        onClick = {
                            onRequestVerseNumbers(draftBook, draftChapter)
                            activeTab = SEARCH_TAB_VERSE
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when (activeTab) {
                    SEARCH_TAB_BOOK -> {
                        if (browseMode == BibleBookBrowseMode.Canonical) {
                            if (isWide) {
                                LandscapeCanonicalBookContent(
                                    books = books,
                                    selectedBookId = draftBook.bookId,
                                    selectedTestament = canonicalTestament,
                                    columns = bookColumns,
                                    onSelectTestament = { canonicalTestament = it },
                                    onBookClick = { book ->
                                        draftBook = book
                                        draftChapter = 1
                                        rangeStart = null
                                        rangeEnd = null
                                        onRequestVerseNumbers(book, 1)
                                        activeTab = SEARCH_TAB_CHAPTER
                                    },
                                )
                            } else {
                                CanonicalBookTabContent(
                                    books = books,
                                    selectedBookId = draftBook.bookId,
                                    selectedTestament = canonicalTestament,
                                    onSelectTestament = { canonicalTestament = it },
                                    onSwitchToSearch = { browseMode = BibleBookBrowseMode.AlphabeticalSearch },
                                    onBookClick = { book ->
                                        draftBook = book
                                        draftChapter = 1
                                        rangeStart = null
                                        rangeEnd = null
                                        onRequestVerseNumbers(book, 1)
                                        activeTab = SEARCH_TAB_CHAPTER
                                    },
                                )
                            }
                        } else {
                            AlphabeticalSearchTabContent(
                                books = books,
                                selectedBookId = draftBook.bookId,
                                testamentFilter = searchTestament,
                                query = query,
                                quickJumpMatch = quickJumpMatch,
                                searchResults = searchResults,
                                isWide = isWide,
                                purpose = purpose,
                                onSelectTestament = { searchTestament = it },
                                onQueryChange = onQueryChange,
                                onSwitchToCanonical = {
                                    onQueryChange("")
                                    browseMode = BibleBookBrowseMode.Canonical
                                },
                                onBookClick = { book ->
                                    draftBook = book
                                    draftChapter = 1
                                    rangeStart = null
                                    rangeEnd = null
                                    onRequestVerseNumbers(book, 1)
                                    activeTab = SEARCH_TAB_CHAPTER
                                },
                                onSelectPassageRange = { b, cs, vs, ce, ve ->
                                    emitPassage(b, cs, vs, ce, ve)
                                },
                            )
                        }
                    }

                    SEARCH_TAB_CHAPTER -> {
                        ChapterGridTabContent(
                            book = draftBook,
                            selectedChapter = draftChapter,
                            columns = numberColumns,
                            showBanner = !isWide && !isPickerMode,
                            rangeStartChapter = if (isPickerMode) rangeStart?.chapter else null,
                            rangeEndChapter = if (isPickerMode) rangeEnd?.chapter else null,
                            onOpenChapterDirectly = { emitPassage(draftBook.bookId, draftChapter, null, draftChapter, null) },
                            onChapterClick = { ch ->
                                draftChapter = ch
                                onRequestVerseNumbers(draftBook, ch)
                                activeTab = SEARCH_TAB_VERSE
                            },
                        )
                    }

                    SEARCH_TAB_VERSE -> {
                        VerseGridTabContent(
                            book = draftBook,
                            chapter = draftChapter,
                            verseNumbers = verseNumbersPreview,
                            columns = numberColumns,
                            showBanner = !isWide && !isPickerMode,
                            purpose = purpose,
                            rangeStart = rangeStart,
                            rangeEnd = rangeEnd,
                            onOpenChapterFromStart = { emitPassage(draftBook.bookId, draftChapter, null, draftChapter, null) },
                            onVerseClick = { verse ->
                                if (!isPickerMode) {
                                    emitPassage(draftBook.bookId, draftChapter, verse, draftChapter, verse)
                                } else {
                                    val tapped = VersePoint(draftChapter, verse)
                                    val curStart = rangeStart
                                    val curEnd = rangeEnd
                                    when {
                                        curStart == null -> {
                                            rangeStart = tapped
                                            rangeEnd = null
                                        }
                                        curEnd == null -> {
                                            if (tapped == curStart) {
                                                rangeStart = null
                                            } else if (tapped < curStart) {
                                                rangeEnd = curStart
                                                rangeStart = tapped
                                            } else {
                                                rangeEnd = tapped
                                            }
                                        }
                                        else -> {
                                            rangeStart = tapped
                                            rangeEnd = null
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }

            if (isPickerMode && (activeTab == SEARCH_TAB_VERSE || (activeTab == SEARCH_TAB_CHAPTER && rangeStart != null))) {
                val curStart = rangeStart
                val curEnd = rangeEnd
                val selectedLabel = when {
                    curStart == null -> "${draftBook.fullName} ${draftChapter}장 전체"
                    curEnd == null -> "${draftBook.fullName} ${curStart.chapter}:${curStart.verse}"
                    curStart.chapter == curEnd.chapter ->
                        "${draftBook.fullName} ${curStart.chapter}:${curStart.verse}~${curEnd.verse}"
                    else ->
                        "${draftBook.fullName} ${curStart.chapter}:${curStart.verse}~${curEnd.chapter}:${curEnd.verse}"
                }
                val confirmText = if (curStart == null) {
                    "${draftBook.shortName} ${draftChapter}장 전체 연결"
                } else {
                    "$selectedLabel 연결하기"
                }
                PassageRangeConfirmBar(
                    selectedLabel = selectedLabel,
                    confirmText = confirmText,
                    canReset = curStart != null,
                    onReset = {
                        rangeStart = null
                        rangeEnd = null
                    },
                    onConfirm = {
                        val s = rangeStart
                        val e = rangeEnd
                        if (s == null) {
                            emitPassage(draftBook.bookId, draftChapter, null, draftChapter, null)
                        } else {
                            emitPassage(
                                draftBook.bookId,
                                s.chapter,
                                s.verse,
                                (e ?: s).chapter,
                                (e ?: s).verse,
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun LandscapeSearchTopBar(
    title: String?,
    activeTab: Int,
    isSearchMode: Boolean,
    showQuickAction: Boolean = true,
    quickActionLabel: String,
    onNavigateBack: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onQuickAction: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colorScheme.background)
            .statusBarsPadding()
            .defaultMinSize(minHeight = HandadeulSizes.compactTopBarHeight)
            .padding(horizontal = HandadeulSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
    ) {
        IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.size(HandadeulSizes.minTouchTarget),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_arrow_back),
                contentDescription = "뒤로 가기",
                modifier = Modifier.size(HandadeulSizes.iconDefault),
                tint = colorScheme.onBackground,
            )
        }
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HandadeulUnderlineTabRow(modifier = Modifier.weight(1f)) {
            UnderlineTabButton(
                text = "성경",
                selected = activeTab == SEARCH_TAB_BOOK,
                onClick = { onSelectTab(SEARCH_TAB_BOOK) },
                modifier = Modifier.weight(1f),
            )
            UnderlineTabButton(
                text = "장",
                selected = activeTab == SEARCH_TAB_CHAPTER,
                onClick = { onSelectTab(SEARCH_TAB_CHAPTER) },
                modifier = Modifier.weight(1f),
            )
            UnderlineTabButton(
                text = "절",
                selected = activeTab == SEARCH_TAB_VERSE,
                onClick = { onSelectTab(SEARCH_TAB_VERSE) },
                modifier = Modifier.weight(1f),
            )
        }
        if (showQuickAction) {
            Surface(
                onClick = onQuickAction,
                shape = HandadeulRadii.Pill,
                color = colorScheme.primaryContainer,
                contentColor = colorScheme.onPrimaryContainer,
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
                modifier = Modifier.defaultMinSize(minHeight = HandadeulSizes.homeCompactPillHeight),
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = HandadeulSpacing.md,
                        vertical = HandadeulSpacing.xs,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    Icon(
                        painter = painterResource(
                            when {
                                activeTab != SEARCH_TAB_BOOK -> Res.drawable.ic_book_2
                                isSearchMode -> Res.drawable.ic_sort
                                else -> Res.drawable.ic_search
                            },
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                        tint = colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = quickActionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onPrimaryContainer,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun LandscapeCanonicalBookContent(
    books: List<BibleBookInfo>,
    selectedBookId: Int,
    selectedTestament: TestamentFilter,
    columns: Int,
    onSelectTestament: (TestamentFilter) -> Unit,
    onBookClick: (BibleBookInfo) -> Unit,
) {
    val filtered = remember(books, selectedTestament) {
        books.filter { it.testament == selectedTestament.code }
    }
    val rows = remember(filtered, columns) { filtered.chunked(columns) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = HandadeulSpacing.screenHorizontal,
                vertical = HandadeulSpacing.sm,
            ),
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
    ) {
        Column(
            modifier = Modifier
                .width(HandadeulSizes.landscapeSearchRailWidth)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            listOf(TestamentFilter.OT, TestamentFilter.NT).forEach { filter ->
                val isSelected = selectedTestament == filter
                Surface(
                    onClick = { onSelectTestament(filter) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
                        .semantics {
                            this.selected = isSelected
                            this.role = Role.Tab
                        },
                    shape = RoundedCornerShape(HandadeulRadii.md),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            ),
                        )
                    }
                }
            }
        }
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentPadding = PaddingValues(bottom = HandadeulSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            items(
                items = rows,
                key = { row -> "landscape_book_row_${row.first().bookId}" },
                contentType = { "book_grid_row" },
            ) { rowBooks ->
                BookGridRow(
                    rowBooks = rowBooks,
                    selectedBookId = selectedBookId,
                    columns = columns,
                    onBookClick = onBookClick,
                )
            }
        }
    }
}

@Composable
private fun CanonicalBookTabContent(
    books: List<BibleBookInfo>,
    selectedBookId: Int,
    selectedTestament: TestamentFilter,
    onSelectTestament: (TestamentFilter) -> Unit,
    onSwitchToSearch: () -> Unit,
    onBookClick: (BibleBookInfo) -> Unit,
) {
    val filtered = remember(books, selectedTestament) {
        books.filter { it.testament == selectedTestament.code }
    }
    val rows = remember(filtered) { filtered.chunked(BOOK_GRID_COLUMNS) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = HandadeulSpacing.screenHorizontal,
            end = HandadeulSpacing.screenHorizontal,
            top = HandadeulSpacing.md,
            bottom = HandadeulSpacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
    ) {
        item(key = "canonical_mode_toggle", contentType = "mode_toggle") {
            SearchModeToggleBar(
                isSearchMode = false,
                onClick = onSwitchToSearch,
            )
        }
        item(key = "canonical_testament_toggle", contentType = "testament_toggle") {
            TestamentSegmentToggle(
                selected = selectedTestament,
                onSelect = onSelectTestament,
            )
        }
        items(
            items = rows,
            key = { row -> "canonical_book_row_${row.first().bookId}" },
            contentType = { "book_grid_row" },
        ) { rowBooks ->
            BookGridRow(
                rowBooks = rowBooks,
                selectedBookId = selectedBookId,
                onBookClick = onBookClick,
            )
        }
    }
}

@Composable
private fun AlphabeticalSearchTabContent(
    books: List<BibleBookInfo>,
    selectedBookId: Int,
    testamentFilter: TestamentFilter,
    query: String,
    quickJumpMatch: QuickJumpResult?,
    searchResults: List<DailyVerse>,
    isWide: Boolean,
    purpose: BibleSearchPurpose,
    onSelectTestament: (TestamentFilter) -> Unit,
    onQueryChange: (String) -> Unit,
    onSwitchToCanonical: () -> Unit,
    onBookClick: (BibleBookInfo) -> Unit,
    onSelectPassageRange: (bookId: Int, chapterStart: Int, verseStart: Int?, chapterEnd: Int?, verseEnd: Int?) -> Unit,
) {
    val isPickerMode = purpose == BibleSearchPurpose.PICK_PASSAGE_RANGE
    val groupedBookRows = remember(books, testamentFilter, query) {
        books
            .filter { book ->
                val testamentOk = testamentFilter.code == null || book.testament == testamentFilter.code
                testamentOk && KoreanChoseongMatcher.matchesBook(book, query)
            }
            .sortedWith(compareBy({ it.sortGroup }, { it.fullName }))
            .groupBy { it.sortGroup }
            .map { (groupKey, groupBooks) -> groupKey to groupBooks.chunked(BOOK_GRID_COLUMNS) }
    }

    if (isWide) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = HandadeulSpacing.screenHorizontal,
                    vertical = HandadeulSpacing.sm,
                ),
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                HandadeulTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = "성경 초성·책 이름·창 1:1 검색",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    TestamentFilter.entries.forEach { filter ->
                        ClipChip(
                            text = filter.label,
                            selected = testamentFilter == filter,
                            onClick = { onSelectTestament(filter) },
                        )
                    }
                }
                if (quickJumpMatch != null) {
                    val label = formatQuickJumpBannerLabel(quickJumpMatch, isPickerMode)
                    BibleSearchTopActionBanner(
                        text = label,
                        leadingIcon = Res.drawable.ic_book_2,
                        onClick = {
                            onSelectPassageRange(
                                quickJumpMatch.book.bookId,
                                quickJumpMatch.chapter,
                                quickJumpMatch.verse,
                                quickJumpMatch.chapterEnd ?: quickJumpMatch.chapter,
                                quickJumpMatch.verseEnd ?: quickJumpMatch.verse,
                            )
                        },
                    )
                }
            }
            LazyColumn(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(bottom = HandadeulSpacing.md),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            ) {
                if (groupedBookRows.isEmpty() && searchResults.isEmpty() && quickJumpMatch == null) {
                    item(key = "wide_search_empty", contentType = "empty_state") {
                        HandadeulEmptyState(
                            title = "일치하는 성경이나 구절이 없어요",
                            description = "초성(예: ㅊㅅㄱ), 책 이름, 또는 창 1:1 형식으로 입력해보세요.",
                        )
                    }
                } else {
                    groupedBookRows.forEach { (groupKey, chunkedRows) ->
                        item(key = "header_$groupKey", contentType = "group_header") {
                            Text(
                                text = groupKey,
                                style = MaterialTheme.typography.labelLarge,
                                color = HandadeulTheme.colors.textMuted,
                                modifier = Modifier.padding(top = HandadeulSpacing.xs),
                            )
                        }
                        items(
                            items = chunkedRows,
                            key = { row -> "wide_group_${groupKey}_${row.first().bookId}" },
                            contentType = { "book_grid_row" },
                        ) { rowBooks ->
                            BookGridRow(
                                rowBooks = rowBooks,
                                selectedBookId = selectedBookId,
                                columns = BOOK_GRID_COLUMNS,
                                onBookClick = onBookClick,
                            )
                        }
                    }
                }
                if (query.trim().length >= 2 && searchResults.isNotEmpty()) {
                    item(key = "wide_search_results_header", contentType = "section_header") {
                        Text(
                            text = "본문 검색 결과 (${searchResults.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = HandadeulTheme.colors.textMuted,
                            modifier = Modifier.padding(top = HandadeulSpacing.sm),
                        )
                    }
                    items(
                        items = searchResults,
                        key = { v -> "wide_result_${v.bookId}_${v.chapter}_${v.verse}" },
                        contentType = { "search_result_verse" },
                    ) { verse ->
                        Surface(
                            onClick = {
                                onSelectPassageRange(
                                    verse.bookId,
                                    verse.chapter,
                                    verse.verse,
                                    verse.chapter,
                                    verse.verse,
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(HandadeulRadii.md),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = HandadeulElevation.flat,
                            shadowElevation = HandadeulElevation.flat,
                        ) {
                            Column(
                                modifier = Modifier.padding(HandadeulSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                            ) {
                                Text(
                                    text = verse.formattedReference,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = verse.text,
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
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = HandadeulSpacing.screenHorizontal,
            end = HandadeulSpacing.screenHorizontal,
            top = HandadeulSpacing.md,
            bottom = HandadeulSpacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
    ) {
        item(key = "alpha_mode_toggle", contentType = "mode_toggle") {
            SearchModeToggleBar(
                isSearchMode = true,
                onClick = onSwitchToCanonical,
            )
        }
        item(key = "alpha_search_field", contentType = "search_field") {
            HandadeulTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = "성경 초성·책 이름·창 1:1 검색",
            )
        }
        if (quickJumpMatch != null) {
            item(key = "alpha_quick_jump", contentType = "quick_jump") {
                val label = formatQuickJumpBannerLabel(quickJumpMatch, isPickerMode)
                BibleSearchTopActionBanner(
                    text = label,
                    leadingIcon = Res.drawable.ic_book_2,
                    onClick = {
                        onSelectPassageRange(
                            quickJumpMatch.book.bookId,
                            quickJumpMatch.chapter,
                            quickJumpMatch.verse,
                            quickJumpMatch.chapterEnd ?: quickJumpMatch.chapter,
                            quickJumpMatch.verseEnd ?: quickJumpMatch.verse,
                        )
                    },
                )
            }
        }
        item(key = "alpha_testament_chips", contentType = "testament_chips") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            ) {
                TestamentFilter.entries.forEach { filter ->
                    ClipChip(
                        text = filter.label,
                        selected = testamentFilter == filter,
                        onClick = { onSelectTestament(filter) },
                    )
                }
            }
        }

        if (groupedBookRows.isEmpty() && searchResults.isEmpty() && quickJumpMatch == null) {
            item(key = "alpha_search_empty", contentType = "empty_state") {
                HandadeulEmptyState(
                    title = "일치하는 성경이나 구절이 없어요",
                    description = "초성(예: ㅊㅅㄱ), 책 이름, 또는 창 1:1 형식으로 입력해보세요.",
                )
            }
        } else {
            groupedBookRows.forEach { (groupKey, chunkedRows) ->
                item(key = "header_$groupKey", contentType = "group_header") {
                    Text(
                        text = groupKey,
                        style = MaterialTheme.typography.labelLarge,
                        color = HandadeulTheme.colors.textMuted,
                        modifier = Modifier.padding(top = HandadeulSpacing.xs),
                    )
                }
                items(
                    items = chunkedRows,
                    key = { row -> "alpha_group_${groupKey}_${row.first().bookId}" },
                    contentType = { "book_grid_row" },
                ) { rowBooks ->
                    BookGridRow(
                        rowBooks = rowBooks,
                        selectedBookId = selectedBookId,
                        onBookClick = onBookClick,
                    )
                }
            }
        }

        if (query.trim().length >= 2 && searchResults.isNotEmpty()) {
            item(key = "alpha_search_results_header", contentType = "section_header") {
                Text(
                    text = "본문 검색 결과 (${searchResults.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = HandadeulTheme.colors.textMuted,
                    modifier = Modifier.padding(top = HandadeulSpacing.md),
                )
            }
            items(
                items = searchResults,
                key = { v -> "alpha_result_${v.bookId}_${v.chapter}_${v.verse}" },
                contentType = { "search_result_verse" },
            ) { verse ->
                Surface(
                    onClick = {
                        onSelectPassageRange(
                            verse.bookId,
                            verse.chapter,
                            verse.verse,
                            verse.chapter,
                            verse.verse,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(HandadeulRadii.md),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                ) {
                    Column(
                        modifier = Modifier.padding(HandadeulSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    ) {
                        Text(
                            text = verse.formattedReference,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = verse.text,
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
}

/**
 * 성경 검색 탭(성경·장·절) 상단 풀폭 액션 배너 공통 규격
 * - 모든 탭에서 동일한 48dp 최소 높이, 패딩, 아이콘 배치로 탭 전환 시 레이아웃 점프 방지
 */
@Composable
private fun BibleSearchTopActionBanner(
    text: String,
    leadingIcon: DrawableResource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = HandadeulSizes.bibleModeSwitchHeight),
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HandadeulSpacing.md, vertical = HandadeulSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
        ) {
            Icon(
                painter = painterResource(leadingIcon),
                contentDescription = null,
                modifier = Modifier.size(HandadeulSizes.iconDefault),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(Res.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(HandadeulSizes.iconDefault),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun SearchModeToggleBar(
    isSearchMode: Boolean,
    onClick: () -> Unit,
) {
    BibleSearchTopActionBanner(
        text = if (isSearchMode) "성경순으로 찾기" else "검색으로 찾기",
        leadingIcon = if (isSearchMode) Res.drawable.ic_sort else Res.drawable.ic_search,
        onClick = onClick,
    )
}

@Composable
private fun TestamentSegmentToggle(
    selected: TestamentFilter,
    onSelect: (TestamentFilter) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
    ) {
        listOf(TestamentFilter.OT, TestamentFilter.NT).forEach { filter ->
            val isSelected = selected == filter
            Surface(
                onClick = { onSelect(filter) },
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
                    .semantics {
                        this.selected = isSelected
                        this.role = Role.Tab
                    },
                shape = RoundedCornerShape(HandadeulRadii.md),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun BookGridRow(
    rowBooks: List<BibleBookInfo>,
    selectedBookId: Int,
    onBookClick: (BibleBookInfo) -> Unit,
    columns: Int = BOOK_GRID_COLUMNS,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
    ) {
        rowBooks.forEach { book ->
            val isSelected = book.bookId == selectedBookId
            Surface(
                onClick = { onBookClick(book) },
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = HandadeulSizes.bibleBookGridCellMinHeight)
                    .semantics { this.selected = isSelected },
                shape = RoundedCornerShape(HandadeulRadii.md),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                border = if (!isSelected && isDark) {
                    BorderStroke(HandadeulBorders.defaultWidth, HandadeulTheme.colors.divider)
                } else null,
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
            ) {
                Box(
                    modifier = Modifier.padding(
                        horizontal = HandadeulSpacing.xs,
                        vertical = HandadeulSpacing.sm,
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = book.fullName,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        repeat((columns - rowBooks.size).coerceAtLeast(0)) {
            Box(modifier = Modifier.weight(1f))
        }
    }
}

/**
 * 무테두리 5열 장 선택 그리드 (Image 3 Frame 3 충실 재현)
 */
@Composable
private fun ChapterGridTabContent(
    book: BibleBookInfo,
    selectedChapter: Int,
    columns: Int = NUMBER_GRID_COLUMNS,
    showBanner: Boolean = true,
    rangeStartChapter: Int? = null,
    rangeEndChapter: Int? = null,
    onOpenChapterDirectly: () -> Unit,
    onChapterClick: (Int) -> Unit,
) {
    val chapters = remember(book) { (1..book.chapterCount).toList() }
    val rows = remember(chapters, columns) { chapters.chunked(columns) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = HandadeulSpacing.screenHorizontal,
            end = HandadeulSpacing.screenHorizontal,
            top = HandadeulSpacing.md,
            bottom = HandadeulSpacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
    ) {
        if (showBanner) {
            item(key = "chapter_quick_open", contentType = "quick_open_banner") {
                QuickOpenChapterLink(
                    label = "${book.fullName} ${selectedChapter}장 바로 읽기",
                    onClick = onOpenChapterDirectly,
                )
            }
        }
        items(
            items = rows,
            key = { row -> "chapter_row_${book.bookId}_${row.first()}" },
            contentType = { "number_grid_row" },
        ) { rowNums ->
            BorderlessNumberGridRow(
                numbers = rowNums,
                columns = columns,
                isEndpoint = { ch ->
                    ch == selectedChapter || ch == rangeStartChapter || ch == rangeEndChapter
                },
                isInRange = { ch ->
                    rangeStartChapter != null && rangeEndChapter != null &&
                        ch in (rangeStartChapter + 1) until rangeEndChapter
                },
                onNumberClick = onChapterClick,
            )
        }
    }
}

@Composable
private fun PassageRangeConfirmBar(
    selectedLabel: String,
    confirmText: String,
    canReset: Boolean,
    onReset: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = HandadeulSpacing.screenHorizontal,
                        vertical = HandadeulSpacing.md,
                    ),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = selectedLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (canReset) {
                        Surface(
                            onClick = onReset,
                            shape = HandadeulRadii.Chip,
                            color = extendedColors.surfaceSubtle,
                            tonalElevation = HandadeulElevation.flat,
                            shadowElevation = HandadeulElevation.flat,
                        ) {
                            Text(
                                text = "초기화",
                                style = MaterialTheme.typography.labelLarge,
                                color = extendedColors.textMuted,
                                modifier = Modifier.padding(
                                    horizontal = HandadeulSpacing.sm,
                                    vertical = HandadeulSpacing.xxs,
                                ),
                            )
                        }
                    }
                }
                HandadeulButton(
                    text = confirmText,
                    onClick = onConfirm,
                    variant = HandadeulButtonVariant.Confirm,
                    compactShape = true,
                )
            }
        }
    }
}

private fun formatQuickJumpBannerLabel(
    match: QuickJumpResult,
    isPickerMode: Boolean,
): String = buildString {
    append("${match.book.fullName} ${match.chapter}")
    if (match.verse != null) {
        append(":${match.verse}")
        val endCh = match.chapterEnd ?: match.chapter
        if (endCh != match.chapter && match.verseEnd != null) {
            append("~$endCh:${match.verseEnd}")
        } else if (match.verseEnd != null && match.verseEnd != match.verse) {
            append("~${match.verseEnd}")
        }
    } else {
        append("장")
    }
    append(if (isPickerMode) " 연결" else " 바로 이동")
}

/**
 * 무테두리 절 선택 그리드 (Image 3 Frame 4 충실 재현 + 장 경계 넘나드는 범위 2탭 선택 모드)
 */
@Composable
private fun VerseGridTabContent(
    book: BibleBookInfo,
    chapter: Int,
    verseNumbers: List<Int>,
    columns: Int = NUMBER_GRID_COLUMNS,
    showBanner: Boolean = true,
    purpose: BibleSearchPurpose = BibleSearchPurpose.READ,
    rangeStart: VersePoint? = null,
    rangeEnd: VersePoint? = null,
    onOpenChapterFromStart: () -> Unit,
    onVerseClick: (Int) -> Unit,
) {
    val isPickerMode = purpose == BibleSearchPurpose.PICK_PASSAGE_RANGE
    val rows = remember(verseNumbers, columns) { verseNumbers.chunked(columns) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = HandadeulSpacing.screenHorizontal,
            end = HandadeulSpacing.screenHorizontal,
            top = HandadeulSpacing.md,
            bottom = HandadeulSpacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
    ) {
        if (isPickerMode) {
            item(key = "verse_picker_guide", contentType = "picker_guide") {
                val guide = when {
                    rangeStart == null -> "시작 절과 끝 절을 눌러 범위를 선택하세요"
                    rangeEnd == null -> "끝 절을 누르세요 (다른 장 이동 가능)"
                    else -> "범위 선택 완료 · 다른 절을 누르면 새로 선택"
                }
                Text(
                    text = guide,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HandadeulTheme.colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = HandadeulSpacing.xs),
                )
            }
        } else if (showBanner) {
            item(key = "verse_quick_open", contentType = "quick_open_banner") {
                QuickOpenChapterLink(
                    label = "${book.fullName} ${chapter}장 처음부터 바로 읽기",
                    onClick = onOpenChapterFromStart,
                )
            }
        }
        if (verseNumbers.isEmpty()) {
            item(key = "verse_empty_state", contentType = "empty_state") {
                HandadeulEmptyState(
                    title = "아직 등록되지 않은 장이에요",
                    description = "샘플 본문은 창세기 1장, 출애굽기 25장, 잠언 16장, 전도서 1장에서 확인할 수 있어요.",
                )
            }
        } else {
            items(
                items = rows,
                key = { row -> "verse_row_${book.bookId}_${chapter}_${row.first()}" },
                contentType = { "number_grid_row" },
            ) { rowNums ->
                BorderlessNumberGridRow(
                    numbers = rowNums,
                    columns = columns,
                    isEndpoint = { verse ->
                        if (!isPickerMode) false else {
                            val pt = VersePoint(chapter, verse)
                            pt == rangeStart || pt == rangeEnd
                        }
                    },
                    isInRange = { verse ->
                        if (!isPickerMode || rangeStart == null || rangeEnd == null) false else {
                            val pt = VersePoint(chapter, verse)
                            pt > rangeStart && pt < rangeEnd
                        }
                    },
                    onNumberClick = onVerseClick,
                )
            }
        }
    }
}

@Composable
private fun QuickOpenChapterLink(
    label: String,
    onClick: () -> Unit,
) {
    BibleSearchTopActionBanner(
        text = label,
        leadingIcon = Res.drawable.ic_book_2,
        onClick = onClick,
    )
}

@Composable
private fun BorderlessNumberGridRow(
    numbers: List<Int>,
    isEndpoint: (Int) -> Boolean,
    isInRange: (Int) -> Boolean = { false },
    columns: Int = NUMBER_GRID_COLUMNS,
    onNumberClick: (Int) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
    ) {
        numbers.forEach { num ->
            val endpoint = isEndpoint(num)
            val inRange = !endpoint && isInRange(num)
            val containerColor = when {
                endpoint -> colorScheme.primary
                inRange -> colorScheme.primaryContainer
                else -> colorScheme.background
            }
            val contentColor = when {
                endpoint -> colorScheme.onPrimary
                inRange -> colorScheme.onPrimaryContainer
                else -> colorScheme.onBackground
            }
            Surface(
                onClick = { onNumberClick(num) },
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = HandadeulSizes.chapterGridCellSize),
                shape = RoundedCornerShape(HandadeulRadii.md),
                color = containerColor,
                contentColor = contentColor,
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = num.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (endpoint) FontWeight.Bold else FontWeight.Medium,
                        ),
                    )
                }
            }
        }
        repeat((columns - numbers.size).coerceAtLeast(0)) {
            Box(modifier = Modifier.weight(1f))
        }
    }
}

private fun previewAllKoreanBooks(): List<BibleBookInfo> =
    CanonicalBibleCatalog.books.map { b ->
        BibleBookInfo(b.id, b.testament, b.chapters, "ko", b.koFull, b.koShort, b.koSort)
    }

@Preview
@Composable
private fun BibleSearchScreenLightPreview() {
    val books = previewAllKoreanBooks()
    HandadeulTheme(darkTheme = false) {
        BibleSearchScreen(
            currentBook = books.first { it.bookId == 21 },
            currentChapter = 1,
            books = books,
            query = "",
            quickJumpMatch = null,
            searchResults = emptyList(),
            verseNumbersPreview = (1..18).toList(),
            onQueryChange = {},
            onRequestVerseNumbers = { _, _ -> },
            onSelectPassage = { _, _, _ -> },
            onNavigateBack = {},
        )
    }
}

@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun BibleSearchScreenLandscapeDarkPreview() {
    val books = previewAllKoreanBooks()
    HandadeulTheme(darkTheme = true) {
        BibleSearchScreen(
            currentBook = books.first(),
            currentChapter = 1,
            books = books,
            query = "",
            quickJumpMatch = null,
            searchResults = emptyList(),
            verseNumbersPreview = (1..31).toList(),
            onQueryChange = {},
            onRequestVerseNumbers = { _, _ -> },
            onSelectPassage = { _, _, _ -> },
            onNavigateBack = {},
        )
    }
}

@Preview
@Composable
private fun BibleSearchScreenDarkPreview() {
    val books = previewAllKoreanBooks()
    HandadeulTheme(darkTheme = true) {
        BibleSearchScreen(
            currentBook = books.first(),
            currentChapter = 1,
            books = books,
            query = "",
            quickJumpMatch = null,
            searchResults = emptyList(),
            verseNumbersPreview = (1..5).toList(),
            onQueryChange = {},
            onRequestVerseNumbers = { _, _ -> },
            onSelectPassage = { _, _, _ -> },
            onNavigateBack = {},
        )
    }
}

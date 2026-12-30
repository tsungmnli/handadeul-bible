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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.HandadeulUnderlineTabRow
import com.tsungmn.handadeulbible.ui.components.UnderlineTabButton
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
    modifier: Modifier = Modifier,
) {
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

    val topBarTitle = when (activeTab) {
        SEARCH_TAB_CHAPTER -> draftBook.fullName
        SEARCH_TAB_VERSE -> "${draftBook.fullName} ${draftChapter}장"
        else -> null
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .horizontalSafeDrawingPadding()
            .navigationBarsPadding()
            .imePadding(),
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
                            onSelectTestament = { searchTestament = it },
                            onQueryChange = onQueryChange,
                            onSwitchToCanonical = {
                                onQueryChange("")
                                browseMode = BibleBookBrowseMode.Canonical
                            },
                            onBookClick = { book ->
                                draftBook = book
                                draftChapter = 1
                                onRequestVerseNumbers(book, 1)
                                activeTab = SEARCH_TAB_CHAPTER
                            },
                            onSelectPassage = onSelectPassage,
                        )
                    }
                }

                SEARCH_TAB_CHAPTER -> {
                    ChapterGridTabContent(
                        book = draftBook,
                        selectedChapter = draftChapter,
                        columns = numberColumns,
                        showBanner = !isWide,
                        onOpenChapterDirectly = { onSelectPassage(draftBook.bookId, draftChapter, null) },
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
                        showBanner = !isWide,
                        onOpenChapterFromStart = { onSelectPassage(draftBook.bookId, draftChapter, null) },
                        onVerseClick = { verse -> onSelectPassage(draftBook.bookId, draftChapter, verse) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LandscapeSearchTopBar(
    title: String?,
    activeTab: Int,
    isSearchMode: Boolean,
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
            items(rows) { rowBooks ->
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
        item {
            SearchModeToggleBar(
                isSearchMode = false,
                onClick = onSwitchToSearch,
            )
        }
        item {
            TestamentSegmentToggle(
                selected = selectedTestament,
                onSelect = onSelectTestament,
            )
        }
        items(rows) { rowBooks ->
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
    onSelectTestament: (TestamentFilter) -> Unit,
    onQueryChange: (String) -> Unit,
    onSwitchToCanonical: () -> Unit,
    onBookClick: (BibleBookInfo) -> Unit,
    onSelectPassage: (bookId: Int, chapter: Int, verse: Int?) -> Unit,
) {
    val groupedBooks = remember(books, testamentFilter, query) {
        books
            .filter { book ->
                val testamentOk = testamentFilter.code == null || book.testament == testamentFilter.code
                testamentOk && KoreanChoseongMatcher.matchesBook(book, query)
            }
            .sortedWith(compareBy({ it.sortGroup }, { it.fullName }))
            .groupBy { it.sortGroup }
            .entries
            .toList()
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
                    val label = buildString {
                        append("${quickJumpMatch.book.fullName} ${quickJumpMatch.chapter}장")
                        if (quickJumpMatch.verse != null) append(" ${quickJumpMatch.verse}절")
                        append(" 바로 이동")
                    }
                    BibleSearchTopActionBanner(
                        text = label,
                        leadingIcon = Res.drawable.ic_book_2,
                        onClick = {
                            onSelectPassage(
                                quickJumpMatch.book.bookId,
                                quickJumpMatch.chapter,
                                quickJumpMatch.verse,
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
                if (groupedBooks.isEmpty() && searchResults.isEmpty() && quickJumpMatch == null) {
                    item {
                        HandadeulEmptyState(
                            title = "일치하는 성경이나 구절이 없어요",
                            description = "초성(예: ㅊㅅㄱ), 책 이름, 또는 창 1:1 형식으로 입력해보세요.",
                        )
                    }
                } else {
                    groupedBooks.forEach { (groupKey, groupBooks) ->
                        item(key = "header_$groupKey") {
                            Text(
                                text = groupKey,
                                style = MaterialTheme.typography.labelLarge,
                                color = HandadeulTheme.colors.textMuted,
                                modifier = Modifier.padding(top = HandadeulSpacing.xs),
                            )
                        }
                        items(groupBooks.chunked(BOOK_GRID_COLUMNS)) { rowBooks ->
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
                    item {
                        Text(
                            text = "본문 검색 결과 (${searchResults.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = HandadeulTheme.colors.textMuted,
                            modifier = Modifier.padding(top = HandadeulSpacing.sm),
                        )
                    }
                    items(searchResults) { verse ->
                        Surface(
                            onClick = { onSelectPassage(verse.bookId, verse.chapter, verse.verse) },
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
        item {
            SearchModeToggleBar(
                isSearchMode = true,
                onClick = onSwitchToCanonical,
            )
        }
        item {
            HandadeulTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = "성경 초성·책 이름·창 1:1 검색",
            )
        }
        if (quickJumpMatch != null) {
            item {
                val label = buildString {
                    append("${quickJumpMatch.book.fullName} ${quickJumpMatch.chapter}장")
                    if (quickJumpMatch.verse != null) append(" ${quickJumpMatch.verse}절")
                    append(" 바로 이동")
                }
                BibleSearchTopActionBanner(
                    text = label,
                    leadingIcon = Res.drawable.ic_book_2,
                    onClick = {
                        onSelectPassage(
                            quickJumpMatch.book.bookId,
                            quickJumpMatch.chapter,
                            quickJumpMatch.verse,
                        )
                    },
                )
            }
        }
        item {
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

        if (groupedBooks.isEmpty() && searchResults.isEmpty() && quickJumpMatch == null) {
            item {
                HandadeulEmptyState(
                    title = "일치하는 성경이나 구절이 없어요",
                    description = "초성(예: ㅊㅅㄱ), 책 이름, 또는 창 1:1 형식으로 입력해보세요.",
                )
            }
        } else {
            groupedBooks.forEach { (groupKey, groupBooks) ->
                item(key = "header_$groupKey") {
                    Text(
                        text = groupKey,
                        style = MaterialTheme.typography.labelLarge,
                        color = HandadeulTheme.colors.textMuted,
                        modifier = Modifier.padding(top = HandadeulSpacing.xs),
                    )
                }
                items(groupBooks.chunked(BOOK_GRID_COLUMNS)) { rowBooks ->
                    BookGridRow(
                        rowBooks = rowBooks,
                        selectedBookId = selectedBookId,
                        onBookClick = onBookClick,
                    )
                }
            }
        }

        if (query.trim().length >= 2 && searchResults.isNotEmpty()) {
            item {
                Text(
                    text = "본문 검색 결과 (${searchResults.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = HandadeulTheme.colors.textMuted,
                    modifier = Modifier.padding(top = HandadeulSpacing.md),
                )
            }
            items(searchResults) { verse ->
                Surface(
                    onClick = { onSelectPassage(verse.bookId, verse.chapter, verse.verse) },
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
            item {
                QuickOpenChapterLink(
                    label = "${book.fullName} ${selectedChapter}장 바로 읽기",
                    onClick = onOpenChapterDirectly,
                )
            }
        }
        items(rows) { rowNums ->
            BorderlessNumberGridRow(
                numbers = rowNums,
                selectedNumber = selectedChapter,
                columns = columns,
                onNumberClick = onChapterClick,
            )
        }
    }
}

/**
 * 무테두리 절 선택 그리드 (Image 3 Frame 4 충실 재현 + 장 처음부터 바로 읽기 버튼)
 */
@Composable
private fun VerseGridTabContent(
    book: BibleBookInfo,
    chapter: Int,
    verseNumbers: List<Int>,
    columns: Int = NUMBER_GRID_COLUMNS,
    showBanner: Boolean = true,
    onOpenChapterFromStart: () -> Unit,
    onVerseClick: (Int) -> Unit,
) {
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
        if (showBanner) {
            item {
                QuickOpenChapterLink(
                    label = "${book.fullName} ${chapter}장 처음부터 바로 읽기",
                    onClick = onOpenChapterFromStart,
                )
            }
        }
        if (verseNumbers.isEmpty()) {
            item {
                HandadeulEmptyState(
                    title = "아직 등록되지 않은 장이에요",
                    description = "샘플 본문은 창세기 1장, 출애굽기 25장, 잠언 16장, 전도서 1장에서 확인할 수 있어요.",
                )
            }
        } else {
            items(rows) { rowNums ->
                BorderlessNumberGridRow(
                    numbers = rowNums,
                    selectedNumber = null,
                    columns = columns,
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
    selectedNumber: Int?,
    columns: Int = NUMBER_GRID_COLUMNS,
    onNumberClick: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
    ) {
        numbers.forEach { num ->
            val isSelected = num == selectedNumber
            Surface(
                onClick = { onNumberClick(num) },
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = HandadeulSizes.chapterGridCellSize),
                shape = RoundedCornerShape(HandadeulRadii.md),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = num.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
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

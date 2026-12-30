package com.tsungmn.handadeulbible.ui.screens.bible

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tsungmn.handadeulbible.core.i18n.QuickJumpParser
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.VisualMediaAttachment
import com.tsungmn.handadeulbible.domain.repository.ContentRepository
import com.tsungmn.handadeulbible.domain.repository.UserRepository
import com.tsungmn.handadeulbible.ui.theme.HandadeulScriptType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BibleViewModel(
    private val contentRepository: ContentRepository,
    private val userRepository: UserRepository,
    initialBookId: Int = DEFAULT_BOOK_ID,
    initialChapter: Int = DEFAULT_CHAPTER,
    private val defaultPrimaryTranslationId: String = DEFAULT_PRIMARY_TRANSLATION_ID,
    private val defaultSecondaryTranslationId: String? = DEFAULT_SECONDARY_TRANSLATION_ID,
) : ViewModel() {

    private val _uiState = MutableStateFlow<BibleUiState>(BibleUiState.Loading)
    val uiState: StateFlow<BibleUiState> = _uiState.asStateFlow()

    private var currentPrimaryId: String = defaultPrimaryTranslationId
    private var currentSecondaryId: String? = defaultSecondaryTranslationId
    private var currentBookId: Int = initialBookId
    private var currentChapter: Int = initialChapter
    private var currentFontScale: Float = 1.0f
    private var logicalClock: Long = 1L
    private var pendingUndoAction: (suspend () -> Unit)? = null

    init {
        openPassage(initialBookId, initialChapter)
    }

    fun openPassage(
        bookId: Int,
        chapter: Int,
        targetVerse: Int? = null,
    ) {
        currentBookId = bookId
        currentChapter = chapter
        viewModelScope.launch {
            _uiState.value = BibleUiState.Loading
            runCatching {
                val allTranslations = contentRepository.getTranslations()
                val primary = allTranslations.firstOrNull { it.id == currentPrimaryId }
                    ?: allTranslations.firstOrNull()
                    ?: error("설치된 성경 역본이 없습니다.")
                currentPrimaryId = primary.id

                val secondary = currentSecondaryId?.let { id ->
                    allTranslations.firstOrNull { it.id == id && it.id != primary.id }
                }
                currentSecondaryId = secondary?.id

                val localizedBooks = contentRepository.getLocalizedBooks(primary.languageCode)
                val currentBook = localizedBooks.firstOrNull { it.bookId == bookId }
                    ?: localizedBooks.firstOrNull()
                    ?: error("성경 권 정보를 찾을 수 없습니다.")
                currentBookId = currentBook.bookId

                // 모든 언어의 책 이름을 모아 어떤 언어(창 1:1 / Эх 1:1 / Gen 1:1 / 创 1:1)로도 퀵점프 가능하게 구성
                val allLanguageBooks = contentRepository.getLanguages()
                    .flatMap { lang -> contentRepository.getLocalizedBooks(lang.code) }

                val availableChapters = contentRepository.getAvailableChapters(primary.id, currentBook.bookId)
                val parallelVerses = contentRepository.getParallelChapter(
                    primaryTranslationId = primary.id,
                    secondaryTranslationId = secondary?.id,
                    bookId = currentBook.bookId,
                    chapter = chapter,
                )

                val bookmarks = userRepository.getBookmarkedVerses(currentBook.bookId, chapter)
                val highlights = userRepository.getHighlightedVerses(currentBook.bookId, chapter)
                val memos = userRepository.getChapterMemos(currentBook.bookId, chapter)
                val mediaAttachments = contentRepository.getChapterMediaAttachments(currentBook.bookId, chapter)
                val relatedSermonCount = userRepository.getRelatedSermonCount(currentBook.bookId, chapter)
                val bookIntro = contentRepository.getBookIntroduction(currentBook.bookId, primary.languageCode)
                    ?: contentRepository.getBookIntroduction(currentBook.bookId, "ko")

                val primaryScript = scriptTypeFor(primary.languageCode)
                val secondaryScript = secondary?.let { scriptTypeFor(it.languageCode) }
                    ?: HandadeulScriptType.LATIN_CYRILLIC
                val multiVerseGroups = memos
                    .filter { it.verseStart < it.verseEnd }
                    .map { it.verseStart..it.verseEnd }

                val verses = parallelVerses.map { pv ->
                    val groupPos = resolveGroupPosition(pv.verse, multiVerseGroups)
                    BibleVerseUiModel(
                        verseNumber = pv.verse,
                        primaryText = pv.primaryText,
                        secondaryText = pv.secondaryText,
                        primaryScriptType = primaryScript,
                        secondaryScriptType = secondaryScript,
                        isBookmarked = pv.verse in bookmarks,
                        highlightColorKey = highlights[pv.verse],
                        memoCount = memos.count { pv.verse in it.verseStart..it.verseEnd },
                        memoGroupPosition = groupPos,
                        hasVisualMedia = mediaAttachments.any { pv.verse in it.verseStart..it.verseEnd },
                        relatedSermonCount = if (pv.verse == 1) relatedSermonCount else 0,
                    )
                }

                BibleContentState(
                    currentBook = currentBook,
                    chapter = chapter,
                    highlightedVerseNumber = targetVerse,
                    primaryTranslation = primary,
                    secondaryTranslation = secondary,
                    availableTranslations = allTranslations,
                    availableBooks = localizedBooks,
                    availableChapters = availableChapters,
                    allLanguageBooks = allLanguageBooks,
                    verses = verses,
                    memos = memos,
                    selectedVerses = emptySet(),
                    selectionModeState = VerseSelectionModeState.Idle,
                    lockedGroupRange = null,
                    userFontScale = currentFontScale,
                    relatedSermonCount = relatedSermonCount,
                    chapterMediaAttachments = mediaAttachments,
                    bookIntroduction = bookIntro,
                    introLanguageCode = bookIntro?.languageCode ?: primary.languageCode,
                    quickJumpVersesPreview = parallelVerses.map { it.verse },
                )
            }.onSuccess { content ->
                _uiState.value = BibleUiState.Success(content)
            }.onFailure { error ->
                _uiState.value = BibleUiState.Error(
                    message = error.message?.takeIf { it.isNotBlank() }
                        ?: "성경 본문을 불러오지 못했어요.",
                )
            }
        }
    }

    fun retry() {
        openPassage(currentBookId, currentChapter)
    }

    fun goToPreviousChapter() {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        val prev = state.availableChapters.lastOrNull { it < state.chapter }
            ?: (state.chapter - 1).takeIf { it >= 1 }
            ?: return
        openPassage(state.currentBook.bookId, prev)
    }

    fun goToNextChapter() {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        val next = state.availableChapters.firstOrNull { it > state.chapter }
            ?: (state.chapter + 1).takeIf { it <= state.currentBook.chapterCount }
            ?: return
        openPassage(state.currentBook.bookId, next)
    }

    fun toggleVerseSelection(verseNumber: Int) {
        updateContent { content ->
            val memoGroups = content.memos
                .filter { it.verseStart < it.verseEnd }
                .map { it.verseStart..it.verseEnd }
            val next = VerseSelectionReducer.toggle(
                current = VerseSelectionSnapshot(
                    selectedVerses = content.selectedVerses,
                    mode = content.selectionModeState,
                    lockedGroupRange = content.lockedGroupRange,
                ),
                tappedVerse = verseNumber,
                memoGroups = memoGroups,
            )
            content.copy(
                selectedVerses = next.selectedVerses,
                selectionModeState = next.mode,
                lockedGroupRange = next.lockedGroupRange,
            )
        }
    }

    fun clearSelection() {
        val reset = VerseSelectionReducer.reset()
        updateContent {
            it.copy(
                selectedVerses = reset.selectedVerses,
                selectionModeState = reset.mode,
                lockedGroupRange = reset.lockedGroupRange,
            )
        }
    }

    fun increaseFontScale() {
        currentFontScale = (currentFontScale + FONT_SCALE_STEP).coerceAtMost(MAX_FONT_SCALE)
        updateContent { it.copy(userFontScale = currentFontScale) }
    }

    fun decreaseFontScale() {
        currentFontScale = (currentFontScale - FONT_SCALE_STEP).coerceAtLeast(MIN_FONT_SCALE)
        updateContent { it.copy(userFontScale = currentFontScale) }
    }

    fun selectPrimaryTranslation(translationId: String) {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        if (translationId == currentPrimaryId) return
        if (translationId == currentSecondaryId) {
            val prevPrimary = currentPrimaryId
            currentPrimaryId = translationId
            currentSecondaryId = prevPrimary
        } else {
            currentPrimaryId = translationId
        }
        openPassage(state.currentBook.bookId, state.chapter, state.highlightedVerseNumber)
    }

    fun selectSecondaryTranslation(translationId: String?) {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        when {
            translationId == null || translationId == currentSecondaryId -> currentSecondaryId = null
            translationId == currentPrimaryId -> return
            else -> currentSecondaryId = translationId
        }
        openPassage(state.currentBook.bookId, state.chapter, state.highlightedVerseNumber)
    }

    fun swapTranslations() {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        val sec = currentSecondaryId ?: return
        currentSecondaryId = currentPrimaryId
        currentPrimaryId = sec
        openPassage(state.currentBook.bookId, state.chapter, state.highlightedVerseNumber)
    }

    fun onTranslationClicked(translationId: String) {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        when (translationId) {
            state.primaryTranslation.id -> {
                // 1차 역본은 최소 1개 유지: 2차 역본이 있으면 2차 역본을 1차로 승격
                val sec = state.secondaryTranslation ?: return
                currentPrimaryId = sec.id
                currentSecondaryId = null
            }
            state.secondaryTranslation?.id -> {
                // 2차 역본 해제
                currentSecondaryId = null
            }
            else -> {
                // 미선택 역본 탭 → 2차 병렬 역본으로 지정
                currentSecondaryId = translationId
            }
        }
        openPassage(state.currentBook.bookId, state.chapter, state.highlightedVerseNumber)
    }

    fun toggleBookmarkSelected() {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        val targets = state.selectedVerses
        if (targets.isEmpty()) return

        val shouldEnable = targets.any { v ->
            state.verses.firstOrNull { it.verseNumber == v }?.isBookmarked != true
        }
        val previousStates = targets.associateWith { v ->
            state.verses.firstOrNull { it.verseNumber == v }?.isBookmarked == true
        }
        val bookId = state.currentBook.bookId
        val chapter = state.chapter
        viewModelScope.launch {
            val now = nextTimestamp()
            targets.forEach { v ->
                userRepository.toggleBookmark(
                    bookId = bookId,
                    chapter = chapter,
                    verse = v,
                    enabled = shouldEnable,
                    timestampMs = now,
                )
            }
            pendingUndoAction = {
                val undoNow = nextTimestamp()
                previousStates.forEach { (v, wasBookmarked) ->
                    userRepository.toggleBookmark(
                        bookId = bookId,
                        chapter = chapter,
                        verse = v,
                        enabled = wasBookmarked,
                        timestampMs = undoNow,
                    )
                }
                updateContent { content ->
                    content.copy(
                        verses = content.verses.map { vm ->
                            previousStates[vm.verseNumber]?.let { vm.copy(isBookmarked = it) } ?: vm
                        },
                        snackbarMessage = "북마크 변경을 되돌렸어요.",
                        snackbarActionLabel = null,
                    )
                }
            }
            updateContent { content ->
                content.copy(
                    verses = content.verses.map { vm ->
                        if (vm.verseNumber in targets) vm.copy(isBookmarked = shouldEnable) else vm
                    },
                    selectedVerses = emptySet(),
                    selectionModeState = VerseSelectionModeState.Idle,
                    lockedGroupRange = null,
                    snackbarMessage = if (shouldEnable) "북마크에 추가했어요." else "북마크를 해제했어요.",
                    snackbarActionLabel = "실행 취소",
                )
            }
        }
    }

    fun applyHighlightColor(colorKey: String?) {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        val targets = state.selectedVerses
        if (targets.isEmpty()) return

        val previousColors = targets.associateWith { v ->
            state.verses.firstOrNull { it.verseNumber == v }?.highlightColorKey
        }
        val bookId = state.currentBook.bookId
        val chapter = state.chapter
        viewModelScope.launch {
            val now = nextTimestamp()
            targets.forEach { v ->
                userRepository.setHighlight(
                    bookId = bookId,
                    chapter = chapter,
                    verse = v,
                    colorKey = colorKey,
                    timestampMs = now,
                )
            }
            pendingUndoAction = {
                val undoNow = nextTimestamp()
                previousColors.forEach { (v, prevKey) ->
                    userRepository.setHighlight(
                        bookId = bookId,
                        chapter = chapter,
                        verse = v,
                        colorKey = prevKey,
                        timestampMs = undoNow,
                    )
                }
                updateContent { content ->
                    content.copy(
                        verses = content.verses.map { vm ->
                            if (vm.verseNumber in previousColors) {
                                vm.copy(highlightColorKey = previousColors[vm.verseNumber])
                            } else vm
                        },
                        snackbarMessage = "하이라이트 변경을 되돌렸어요.",
                        snackbarActionLabel = null,
                    )
                }
            }
            updateContent { content ->
                content.copy(
                    verses = content.verses.map { vm ->
                        if (vm.verseNumber in targets) vm.copy(highlightColorKey = colorKey) else vm
                    },
                    selectedVerses = emptySet(),
                    selectionModeState = VerseSelectionModeState.Idle,
                    lockedGroupRange = null,
                    snackbarMessage = if (colorKey != null) "하이라이트 색상을 적용했어요." else "하이라이트를 지웠어요.",
                    snackbarActionLabel = "실행 취소",
                )
            }
        }
    }

    fun executeSnackbarUndo() {
        val action = pendingUndoAction ?: return
        pendingUndoAction = null
        viewModelScope.launch {
            action()
        }
    }

    fun showInfoSnackbar(message: String) {
        pendingUndoAction = null
        updateContent { it.copy(snackbarMessage = message, snackbarActionLabel = null) }
    }

    fun saveMemoForSelected(memoText: String) {
        val trimmed = memoText.trim()
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        if (trimmed.isEmpty() || state.selectedVerses.isEmpty()) return

        val start = state.selectedVerses.min()
        val end = state.selectedVerses.max()
        val id = "memo_${state.currentBook.bookId}_${state.chapter}_${start}_${nextTimestamp()}"
        viewModelScope.launch {
            userRepository.saveMemo(
                id = id,
                bookId = state.currentBook.bookId,
                chapter = state.chapter,
                verseStart = start,
                verseEnd = end,
                content = trimmed,
                timestampMs = nextTimestamp(),
            )
            openPassage(state.currentBook.bookId, state.chapter, start)
        }
    }

    fun buildCopyTextForSelected(): String? {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return null
        val selected = state.selectedVerses.sorted()
        if (selected.isEmpty()) return null

        val lines = selected.mapNotNull { num ->
            state.verses.firstOrNull { it.verseNumber == num }?.let { vm ->
                val base = "${vm.verseNumber} ${vm.primaryText}"
                if (!vm.secondaryText.isNullOrBlank()) "$base\n${vm.secondaryText}" else base
            }
        }
        val rangeText = if (selected.size == 1) "${selected.first()}" else "${selected.first()}~${selected.last()}"
        val header = "${state.currentBook.fullName} ${state.chapter}:$rangeText"
        updateContent {
            it.copy(
                selectedVerses = emptySet(),
                selectionModeState = VerseSelectionModeState.Idle,
                lockedGroupRange = null,
                snackbarMessage = "선택한 구절을 복사했어요.",
            )
        }
        return "$header\n${lines.joinToString("\n")}"
    }

    fun onQuickJumpQueryChanged(query: String) {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        val parsed = QuickJumpParser.parse(query, state.allLanguageBooks)
        updateContent { it.copy(quickJumpQuery = query, quickJumpMatch = parsed) }

        if (query.trim().length >= 2) {
            viewModelScope.launch {
                val results = contentRepository.searchVerses(state.primaryTranslation.id, query)
                updateContent { it.copy(searchResults = results) }
            }
        } else {
            updateContent { it.copy(searchResults = emptyList()) }
        }
    }

    fun loadVerseNumbersForQuickJump(book: BibleBookInfo, chapter: Int) {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        viewModelScope.launch {
            val nums = contentRepository.getVerseNumbers(
                translationId = state.primaryTranslation.id,
                bookId = book.bookId,
                chapter = chapter,
            )
            updateContent { it.copy(quickJumpVersesPreview = nums) }
        }
    }

    fun openSheet(sheet: BibleActiveSheet, media: VisualMediaAttachment? = null) {
        updateContent {
            it.copy(
                activeSheet = sheet,
                selectedMediaAttachment = media ?: it.chapterMediaAttachments.firstOrNull(),
                quickJumpQuery = if (sheet == BibleActiveSheet.QuickJump) "" else it.quickJumpQuery,
                quickJumpMatch = if (sheet == BibleActiveSheet.QuickJump) null else it.quickJumpMatch,
                searchResults = if (sheet == BibleActiveSheet.QuickJump) emptyList() else it.searchResults,
            )
        }
    }

    fun dismissSheet() {
        updateContent { it.copy(activeSheet = BibleActiveSheet.None) }
    }

    fun switchIntroLanguage(languageCode: String) {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        viewModelScope.launch {
            val intro = contentRepository.getBookIntroduction(state.currentBook.bookId, languageCode)
            if (intro != null) {
                updateContent { it.copy(bookIntroduction = intro, introLanguageCode = languageCode) }
            }
        }
    }

    fun clearSnackbar() {
        pendingUndoAction = null
        updateContent { it.copy(snackbarMessage = null, snackbarActionLabel = null) }
    }

    private fun updateContent(transform: (BibleContentState) -> BibleContentState) {
        val current = _uiState.value as? BibleUiState.Success ?: return
        _uiState.value = BibleUiState.Success(transform(current.content))
    }

    private fun resolveGroupPosition(verse: Int, groups: List<IntRange>): VerseGroupPosition {
        val group = groups.firstOrNull { verse in it } ?: return VerseGroupPosition.None
        return when (verse) {
            group.first -> VerseGroupPosition.Start
            group.last -> VerseGroupPosition.End
            else -> VerseGroupPosition.Middle
        }
    }

    private fun nextTimestamp(): Long = ++logicalClock

    private fun scriptTypeFor(languageCode: String): HandadeulScriptType = when (languageCode) {
        "mn", "en" -> HandadeulScriptType.LATIN_CYRILLIC
        "zh-Hans", "zh-Hant" -> HandadeulScriptType.CJK
        else -> HandadeulScriptType.HANGUL
    }

    companion object {
        const val DEFAULT_BOOK_ID = 1
        const val DEFAULT_CHAPTER = 1
        const val DEFAULT_PRIMARY_TRANSLATION_ID = "ko_krv"
        const val DEFAULT_SECONDARY_TRANSLATION_ID = "mn_mbs"
        private const val MIN_FONT_SCALE = 0.85f
        private const val MAX_FONT_SCALE = 1.50f
        private const val FONT_SCALE_STEP = 0.10f
    }
}

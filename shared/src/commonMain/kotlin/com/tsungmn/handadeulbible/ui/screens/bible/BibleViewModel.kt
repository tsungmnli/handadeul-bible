package com.tsungmn.handadeulbible.ui.screens.bible

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tsungmn.handadeulbible.core.i18n.QuickJumpParser
import com.tsungmn.handadeulbible.core.network.NetworkConnectionType
import com.tsungmn.handadeulbible.core.network.createPlatformPackFetcher
import com.tsungmn.handadeulbible.domain.BibleCopyFormatSettings
import com.tsungmn.handadeulbible.domain.BibleCopyFormatter
import com.tsungmn.handadeulbible.domain.CopyVerseEntry
import com.tsungmn.handadeulbible.domain.bible.BibleTranslationPackManager
import com.tsungmn.handadeulbible.domain.bible.PackInstallPhase
import com.tsungmn.handadeulbible.domain.loadCopyFormatSettings
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.BibleWindowTab
import com.tsungmn.handadeulbible.domain.model.TranslationInfo
import com.tsungmn.handadeulbible.domain.model.VerseMemoItem
import com.tsungmn.handadeulbible.domain.model.VisualMediaAttachment
import com.tsungmn.handadeulbible.domain.repository.ContentRepository
import com.tsungmn.handadeulbible.domain.repository.UserRepository
import com.tsungmn.handadeulbible.domain.share.ShareVerseLine
import com.tsungmn.handadeulbible.domain.share.VerseShareCardPayload
import com.tsungmn.handadeulbible.domain.saveCopyFormatSettings
import com.tsungmn.handadeulbible.ui.theme.HandadeulScriptType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock

enum class TranslationSlotSelection {
    NONE,
    PRIMARY,
    SECONDARY,
}

class BibleViewModel(
    private val contentRepository: ContentRepository,
    private val userRepository: UserRepository,
    initialBookId: Int = DEFAULT_BOOK_ID,
    initialChapter: Int = DEFAULT_CHAPTER,
    private val defaultPrimaryTranslationId: String = DEFAULT_PRIMARY_TRANSLATION_ID,
    private val defaultSecondaryTranslationId: String? = DEFAULT_SECONDARY_TRANSLATION_ID,
    private val packManager: BibleTranslationPackManager = BibleTranslationPackManager(
        contentRepository = contentRepository,
        fetcher = createPlatformPackFetcher(),
    ),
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
    private var copyFormatSettings: BibleCopyFormatSettings = BibleCopyFormatSettings()

    private var cachedWindows: List<BibleWindowTab> = emptyList()
    private var activeWindowId: String = DEFAULT_WINDOW_ID
    private var isSplitMode: Boolean = false
    private var splitPartnerWindowId: String? = null
    private var activeSplitPane: SplitPaneTarget = SplitPaneTarget.PRIMARY
    private var cachedSecondaryPane: BiblePaneContent? = null
    private var paneGroups: MutableMap<String, SplitPaneTarget> = mutableMapOf()
    private var splitSwapCounter: Int = 0
    private var activeMemoSession: MemoEditorSession? = null

    init {
        initializeSession()
    }

    private fun initializeSession() {
        viewModelScope.launch {
            _uiState.value = BibleUiState.Loading
            runCatching {
                copyFormatSettings = userRepository.loadCopyFormatSettings()
                val existing = userRepository.getBibleWindows()
                if (existing.isEmpty()) {
                    val defaultWindow = BibleWindowTab(
                        id = DEFAULT_WINDOW_ID,
                        label = null,
                        bookId = currentBookId,
                        chapter = currentChapter,
                        primaryTranslationId = currentPrimaryId,
                        secondaryTranslationId = currentSecondaryId,
                        sortOrder = 0,
                        isActive = true,
                        updatedAt = nextTimestamp(),
                    )
                    userRepository.saveBibleWindow(defaultWindow)
                    cachedWindows = listOf(defaultWindow)
                    activeWindowId = defaultWindow.id
                } else {
                    cachedWindows = existing
                    logicalClock = maxOf(logicalClock, existing.maxOfOrNull { it.updatedAt } ?: 1L)
                    val active = existing.firstOrNull { it.isActive } ?: existing.first()
                    activeWindowId = active.id
                    currentBookId = active.bookId
                    currentChapter = active.chapter
                    currentPrimaryId = active.primaryTranslationId
                    currentSecondaryId = active.secondaryTranslationId
                }
            }.onSuccess {
                openPassage(currentBookId, currentChapter)
            }.onFailure {
                openPassage(currentBookId, currentChapter)
            }
        }
    }

    fun openPassage(
        bookId: Int,
        chapter: Int,
        targetVerse: Int? = null,
        forActiveSplitPane: Boolean = false,
        snackbarMessage: String? = null,
        snackbarActionLabel: String? = null,
    ) {
        if (forActiveSplitPane && isSplitMode && activeSplitPane == SplitPaneTarget.SECONDARY) {
            val partnerId = splitPartnerWindowId ?: return
            updateWindowAndReloadSecondary(partnerId) { win ->
                win.copy(bookId = bookId, chapter = chapter, updatedAt = nextTimestamp())
            }
            return
        }

        currentBookId = bookId
        currentChapter = chapter
        viewModelScope.launch {
            _uiState.value = BibleUiState.Loading
            runCatching {
                val allTranslations = contentRepository.getTranslations()
                val installedTranslations = allTranslations.filter { it.isInstalled }
                val primary = installedTranslations.firstOrNull { it.id == currentPrimaryId }
                    ?: installedTranslations.firstOrNull { it.id == DEFAULT_PRIMARY_TRANSLATION_ID }
                    ?: installedTranslations.firstOrNull()
                    ?: allTranslations.firstOrNull()
                    ?: error("설치된 성경 역본이 없습니다.")
                currentPrimaryId = primary.id

                val secondary = currentSecondaryId?.let { id ->
                    installedTranslations.firstOrNull { it.id == id && it.id != primary.id }
                }
                currentSecondaryId = secondary?.id

                val localizedBooks = contentRepository.getLocalizedBooks(primary.languageCode)
                val currentBook = localizedBooks.firstOrNull { it.bookId == bookId }
                    ?: localizedBooks.firstOrNull()
                    ?: error("성경 권 정보를 찾을 수 없습니다.")
                currentBookId = currentBook.bookId

                // Persist active window changes
                syncActiveWindowState(
                    bookId = currentBook.bookId,
                    chapter = chapter,
                    primaryTranslationId = primary.id,
                    secondaryTranslationId = secondary?.id,
                )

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
                val chapterSermons = userRepository.getSermonsForChapter(currentBook.bookId, chapter)
                val relatedSermonCount = chapterSermons.map { it.id }.distinct().size
                val bookIntro = contentRepository.getBookIntroduction(currentBook.bookId, primary.languageCode)
                    ?: contentRepository.getBookIntroduction(currentBook.bookId, "ko")

                val verses = buildVerseModels(
                    parallelVerses = parallelVerses,
                    primary = primary,
                    secondary = secondary,
                    bookmarks = bookmarks,
                    highlights = highlights,
                    memos = memos,
                    mediaAttachments = mediaAttachments,
                    relatedSermonCount = relatedSermonCount,
                )

                val labels = buildWindowTabLabels(cachedWindows, localizedBooks)
                val secondaryPane = if (isSplitMode && splitPartnerWindowId != null) {
                    val partner = cachedWindows.firstOrNull { it.id == splitPartnerWindowId }
                    if (partner != null) loadPaneContent(partner, allTranslations) else null
                } else {
                    null
                }
                cachedSecondaryPane = secondaryPane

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
                    chapterSermons = chapterSermons,
                    chapterMediaAttachments = mediaAttachments,
                    bookIntroduction = bookIntro,
                    introLanguageCode = bookIntro?.languageCode ?: primary.languageCode,
                    quickJumpVersesPreview = parallelVerses.map { it.verse },
                    windows = cachedWindows,
                    activeWindowId = activeWindowId,
                    windowTabLabels = labels,
                    windowPaneGroups = if (isSplitMode && secondaryPane != null) paneGroups.toMap() else emptyMap(),
                    isSplitMode = isSplitMode && secondaryPane != null,
                    splitPartnerWindowId = splitPartnerWindowId,
                    activeSplitPane = activeSplitPane,
                    secondaryPane = secondaryPane,
                    splitSwapCount = splitSwapCounter,
                    memoEditorSession = activeMemoSession,
                    copyFormatSettings = copyFormatSettings,
                    snackbarMessage = snackbarMessage,
                    snackbarActionLabel = snackbarActionLabel,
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
        if (state.isSplitMode && state.activeSplitPane == SplitPaneTarget.SECONDARY) {
            val sec = state.secondaryPane ?: return
            val prev = sec.availableChapters.lastOrNull { it < sec.chapter }
                ?: (sec.chapter - 1).takeIf { it >= 1 }
                ?: return
            openPassage(sec.currentBook.bookId, prev, forActiveSplitPane = true)
            return
        }
        val prev = state.availableChapters.lastOrNull { it < state.chapter }
            ?: (state.chapter - 1).takeIf { it >= 1 }
            ?: return
        openPassage(state.currentBook.bookId, prev)
    }

    fun goToNextChapter() {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        if (state.isSplitMode && state.activeSplitPane == SplitPaneTarget.SECONDARY) {
            val sec = state.secondaryPane ?: return
            val next = sec.availableChapters.firstOrNull { it > sec.chapter }
                ?: (sec.chapter + 1).takeIf { it <= sec.currentBook.chapterCount }
                ?: return
            openPassage(sec.currentBook.bookId, next, forActiveSplitPane = true)
            return
        }
        val next = state.availableChapters.firstOrNull { it > state.chapter }
            ?: (state.chapter + 1).takeIf { it <= state.currentBook.chapterCount }
            ?: return
        openPassage(state.currentBook.bookId, next)
    }

    fun toggleVerseSelection(verseNumber: Int, pane: SplitPaneTarget = SplitPaneTarget.PRIMARY) {
        activeSplitPane = pane
        updateContent { content ->
            val useSecondary = content.isSplitMode && pane == SplitPaneTarget.SECONDARY && content.secondaryPane != null
            val targetMemos = if (useSecondary) content.secondaryPane.memos else content.memos
            val memoGroups = targetMemos
                .filter { it.verseStart < it.verseEnd }
                .map { it.verseStart..it.verseEnd }
            val startingFresh = content.selectionPane != pane && content.selectedVerses.isNotEmpty()
            val baseSnapshot = if (startingFresh) {
                VerseSelectionReducer.reset()
            } else {
                VerseSelectionSnapshot(
                    selectedVerses = content.selectedVerses,
                    mode = content.selectionModeState,
                    lockedGroupRange = content.lockedGroupRange,
                )
            }
            val next = VerseSelectionReducer.toggle(
                current = baseSnapshot,
                tappedVerse = verseNumber,
                memoGroups = memoGroups,
            )
            content.copy(
                selectedVerses = next.selectedVerses,
                selectionPane = pane,
                activeSplitPane = pane,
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

    fun selectPrimaryTranslation(translationId: String, forActiveSplitPane: Boolean = false) {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        if (forActiveSplitPane && state.isSplitMode && state.activeSplitPane == SplitPaneTarget.SECONDARY) {
            val partnerId = splitPartnerWindowId ?: return
            updateWindowAndReloadSecondary(partnerId) { win ->
                if (translationId == win.primaryTranslationId) win
                else if (translationId == win.secondaryTranslationId) {
                    win.copy(
                        primaryTranslationId = translationId,
                        secondaryTranslationId = win.primaryTranslationId,
                        updatedAt = nextTimestamp(),
                    )
                } else {
                    win.copy(primaryTranslationId = translationId, updatedAt = nextTimestamp())
                }
            }
            return
        }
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

    fun selectSecondaryTranslation(translationId: String?, forActiveSplitPane: Boolean = false) {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        if (forActiveSplitPane && state.isSplitMode && state.activeSplitPane == SplitPaneTarget.SECONDARY) {
            val partnerId = splitPartnerWindowId ?: return
            updateWindowAndReloadSecondary(partnerId) { win ->
                val nextSec = when {
                    translationId == null || translationId == win.secondaryTranslationId -> null
                    translationId == win.primaryTranslationId -> win.secondaryTranslationId
                    else -> translationId
                }
                win.copy(secondaryTranslationId = nextSec, updatedAt = nextTimestamp())
            }
            return
        }
        when {
            translationId == null || translationId == currentSecondaryId -> currentSecondaryId = null
            translationId == currentPrimaryId -> return
            else -> currentSecondaryId = translationId
        }
        openPassage(state.currentBook.bookId, state.chapter, state.highlightedVerseNumber)
    }

    fun swapTranslations(forActiveSplitPane: Boolean = false) {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        if (forActiveSplitPane && state.isSplitMode && state.activeSplitPane == SplitPaneTarget.SECONDARY) {
            val partnerId = splitPartnerWindowId ?: return
            updateWindowAndReloadSecondary(partnerId) { win ->
                val sec = win.secondaryTranslationId ?: return@updateWindowAndReloadSecondary win
                win.copy(
                    primaryTranslationId = sec,
                    secondaryTranslationId = win.primaryTranslationId,
                    updatedAt = nextTimestamp(),
                )
            }
            return
        }
        val sec = currentSecondaryId ?: return
        currentSecondaryId = currentPrimaryId
        currentPrimaryId = sec
        openPassage(state.currentBook.bookId, state.chapter, state.highlightedVerseNumber)
    }

    fun toggleBookmarkSelected() {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        val targets = state.selectedVerses
        if (targets.isEmpty()) return

        val useSecondary = state.isSplitMode &&
            state.selectionPane == SplitPaneTarget.SECONDARY &&
            state.secondaryPane != null
        val targetBookId = if (useSecondary) state.secondaryPane.currentBook.bookId else state.currentBook.bookId
        val targetChapter = if (useSecondary) state.secondaryPane.chapter else state.chapter
        val targetVerses = if (useSecondary) state.secondaryPane.verses else state.verses

        val shouldEnable = targets.any { v ->
            targetVerses.firstOrNull { it.verseNumber == v }?.isBookmarked != true
        }
        val previousStates = targets.associateWith { v ->
            targetVerses.firstOrNull { it.verseNumber == v }?.isBookmarked == true
        }
        viewModelScope.launch {
            val now = nextTimestamp()
            targets.forEach { v ->
                userRepository.toggleBookmark(targetBookId, targetChapter, v, enabled = shouldEnable, timestampMs = now)
            }
            pendingUndoAction = {
                val undoNow = nextTimestamp()
                previousStates.forEach { (v, wasBookmarked) ->
                    userRepository.toggleBookmark(targetBookId, targetChapter, v, enabled = wasBookmarked, timestampMs = undoNow)
                }
                updateContent { content ->
                    val synced = applyBookmarkMapToContent(content, targetBookId, targetChapter, previousStates)
                    synced.copy(
                        snackbarMessage = "북마크 변경을 되돌렸어요.",
                        snackbarActionLabel = null,
                    )
                }
            }
            updateContent { content ->
                val newStates = targets.associateWith { shouldEnable }
                val synced = applyBookmarkMapToContent(content, targetBookId, targetChapter, newStates)
                synced.copy(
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

        val useSecondary = state.isSplitMode &&
            state.selectionPane == SplitPaneTarget.SECONDARY &&
            state.secondaryPane != null
        val targetBookId = if (useSecondary) state.secondaryPane.currentBook.bookId else state.currentBook.bookId
        val targetChapter = if (useSecondary) state.secondaryPane.chapter else state.chapter
        val targetVerses = if (useSecondary) state.secondaryPane.verses else state.verses

        val previousColors = targets.associateWith { v ->
            targetVerses.firstOrNull { it.verseNumber == v }?.highlightColorKey
        }
        viewModelScope.launch {
            val now = nextTimestamp()
            targets.forEach { v ->
                userRepository.setHighlight(targetBookId, targetChapter, v, colorKey = colorKey, timestampMs = now)
            }
            pendingUndoAction = {
                val undoNow = nextTimestamp()
                previousColors.forEach { (v, prevKey) ->
                    userRepository.setHighlight(targetBookId, targetChapter, v, colorKey = prevKey, timestampMs = undoNow)
                }
                updateContent { content ->
                    val synced = applyHighlightMapToContent(content, targetBookId, targetChapter, previousColors)
                    synced.copy(
                        snackbarMessage = "하이라이트 변경을 되돌렸어요.",
                        snackbarActionLabel = null,
                    )
                }
            }
            updateContent { content ->
                val newColors = targets.associateWith { colorKey }
                val synced = applyHighlightMapToContent(content, targetBookId, targetChapter, newColors)
                synced.copy(
                    selectedVerses = emptySet(),
                    selectionModeState = VerseSelectionModeState.Idle,
                    lockedGroupRange = null,
                    snackbarMessage = if (colorKey != null) "하이라이트 색상을 적용했어요." else "하이라이트를 지웠어요.",
                    snackbarActionLabel = "실행 취소",
                )
            }
        }
    }

    private fun applyBookmarkMapToContent(
        content: BibleContentState,
        bookId: Int,
        chapter: Int,
        stateMap: Map<Int, Boolean>,
    ): BibleContentState {
        val updatedPrimary = if (content.currentBook.bookId == bookId && content.chapter == chapter) {
            content.verses.map { vm -> stateMap[vm.verseNumber]?.let { vm.copy(isBookmarked = it) } ?: vm }
        } else content.verses
        val updatedSecondary = content.secondaryPane?.let { sec ->
            if (sec.currentBook.bookId == bookId && sec.chapter == chapter) {
                sec.copy(verses = sec.verses.map { vm -> stateMap[vm.verseNumber]?.let { vm.copy(isBookmarked = it) } ?: vm })
            } else sec
        }
        cachedSecondaryPane = updatedSecondary
        return content.copy(verses = updatedPrimary, secondaryPane = updatedSecondary)
    }

    private fun applyHighlightMapToContent(
        content: BibleContentState,
        bookId: Int,
        chapter: Int,
        colorMap: Map<Int, String?>,
    ): BibleContentState {
        val updatedPrimary = if (content.currentBook.bookId == bookId && content.chapter == chapter) {
            content.verses.map { vm ->
                if (vm.verseNumber in colorMap) vm.copy(highlightColorKey = colorMap[vm.verseNumber]) else vm
            }
        } else content.verses
        val updatedSecondary = content.secondaryPane?.let { sec ->
            if (sec.currentBook.bookId == bookId && sec.chapter == chapter) {
                sec.copy(
                    verses = sec.verses.map { vm ->
                        if (vm.verseNumber in colorMap) vm.copy(highlightColorKey = colorMap[vm.verseNumber]) else vm
                    },
                )
            } else sec
        }
        cachedSecondaryPane = updatedSecondary
        return content.copy(verses = updatedPrimary, secondaryPane = updatedSecondary)
    }

    fun executeSnackbarUndo() {
        val action = pendingUndoAction ?: return
        pendingUndoAction = null
        viewModelScope.launch { action() }
    }

    fun showInfoSnackbar(message: String) {
        pendingUndoAction = null
        updateContent { it.copy(snackbarMessage = message, snackbarActionLabel = null) }
    }

    // --- Rich Memo Editor Session (Phase 2.5b) ---

    fun openMemoEditorForSelected() {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        if (state.selectedVerses.isEmpty()) return
        val useSecondary = state.isSplitMode &&
            state.selectionPane == SplitPaneTarget.SECONDARY &&
            state.secondaryPane != null
        val targetBook = if (useSecondary) state.secondaryPane.currentBook else state.currentBook
        val targetChapter = if (useSecondary) state.secondaryPane.chapter else state.chapter
        val targetVerses = if (useSecondary) state.secondaryPane.verses else state.verses

        val start = state.selectedVerses.min()
        val end = state.selectedVerses.max()
        val selectedModels = targetVerses.filter { it.verseNumber in start..end }
        viewModelScope.launch {
            val overlapping = userRepository.getOverlappingMemos(
                bookId = targetBook.bookId,
                chapter = targetChapter,
                verseStart = start,
                verseEnd = end,
            )
            val session = MemoEditorSession(
                editingMemoId = null,
                bookId = targetBook.bookId,
                bookName = targetBook.fullName,
                chapter = targetChapter,
                verseStart = start,
                verseEnd = end,
                selectedVerses = selectedModels,
                initialText = "",
                initialDrawingJson = null,
                relatedMemos = overlapping,
            )
            activeMemoSession = session
            updateContent { it.copy(memoEditorSession = session) }
        }
    }

    fun openMemoEditorForVerseBadge(verseNumber: Int, forPane: SplitPaneTarget = SplitPaneTarget.PRIMARY) {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        val book = if (forPane == SplitPaneTarget.SECONDARY) state.secondaryPane?.currentBook else state.currentBook
        val chapter = if (forPane == SplitPaneTarget.SECONDARY) state.secondaryPane?.chapter else state.chapter
        val versesList = if (forPane == SplitPaneTarget.SECONDARY) state.secondaryPane?.verses else state.verses
        if (book == null || chapter == null || versesList == null) return

        viewModelScope.launch {
            val overlapping = userRepository.getOverlappingMemos(
                bookId = book.bookId,
                chapter = chapter,
                verseStart = verseNumber,
                verseEnd = verseNumber,
            )
            val singleExact = overlapping.singleOrNull()?.takeIf {
                it.verseStart == verseNumber && it.verseEnd == verseNumber
            }
            val session = if (singleExact != null) {
                MemoEditorSession(
                    editingMemoId = singleExact.id,
                    bookId = book.bookId,
                    bookName = book.fullName,
                    chapter = chapter,
                    verseStart = verseNumber,
                    verseEnd = verseNumber,
                    selectedVerses = versesList.filter { it.verseNumber == verseNumber },
                    initialText = singleExact.content,
                    initialDrawingJson = singleExact.drawingStrokesJson,
                    relatedMemos = emptyList(),
                )
            } else {
                MemoEditorSession(
                    editingMemoId = null,
                    bookId = book.bookId,
                    bookName = book.fullName,
                    chapter = chapter,
                    verseStart = verseNumber,
                    verseEnd = verseNumber,
                    selectedVerses = versesList.filter { it.verseNumber == verseNumber },
                    initialText = "",
                    initialDrawingJson = null,
                    relatedMemos = overlapping,
                )
            }
            activeMemoSession = session
            updateContent { it.copy(memoEditorSession = session) }
        }
    }

    fun switchMemoEditorTarget(memo: VerseMemoItem) {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        val currentSession = activeMemoSession ?: return
        viewModelScope.launch {
            val overlapping = userRepository.getOverlappingMemos(
                bookId = memo.bookId,
                chapter = memo.chapter,
                verseStart = memo.verseStart,
                verseEnd = memo.verseEnd,
            ).filterNot { it.id == memo.id }
            val verseModels = when {
                state.currentBook.bookId == memo.bookId && state.chapter == memo.chapter ->
                    state.verses.filter { it.verseNumber in memo.verseStart..memo.verseEnd }
                state.secondaryPane?.currentBook?.bookId == memo.bookId &&
                    state.secondaryPane.chapter == memo.chapter ->
                    state.secondaryPane.verses.filter { it.verseNumber in memo.verseStart..memo.verseEnd }
                else -> currentSession.selectedVerses
            }
            val nextSession = currentSession.copy(
                editingMemoId = memo.id,
                verseStart = memo.verseStart,
                verseEnd = memo.verseEnd,
                selectedVerses = verseModels,
                initialText = memo.content,
                initialDrawingJson = memo.drawingStrokesJson,
                relatedMemos = overlapping,
            )
            activeMemoSession = nextSession
            updateContent { it.copy(memoEditorSession = nextSession) }
        }
    }

    fun saveRichMemo(text: String, drawingJson: String?) {
        val session = activeMemoSession ?: return
        val trimmed = text.trim()
        val hasDrawing = !drawingJson.isNullOrBlank()
        activeMemoSession = null

        if (trimmed.isEmpty() && !hasDrawing) {
            updateContent {
                it.copy(
                    memoEditorSession = null,
                    selectedVerses = emptySet(),
                    selectionModeState = VerseSelectionModeState.Idle,
                    lockedGroupRange = null,
                )
            }
            return
        }

        val memoId = session.editingMemoId
            ?: "memo_${session.bookId}_${session.chapter}_${session.verseStart}_${nextTimestamp()}"
        viewModelScope.launch {
            userRepository.saveMemo(
                id = memoId,
                bookId = session.bookId,
                chapter = session.chapter,
                verseStart = session.verseStart,
                verseEnd = session.verseEnd,
                content = trimmed,
                drawingStrokesJson = drawingJson,
                timestampMs = nextTimestamp(),
            )
            refreshMemosAfterMutation(session.bookId, session.chapter, "메모를 저장했어요.")
        }
    }

    fun deleteMemoById(memoId: String) {
        val session = activeMemoSession
        activeMemoSession = null
        viewModelScope.launch {
            userRepository.deleteMemo(memoId)
            if (session != null) {
                refreshMemosAfterMutation(session.bookId, session.chapter, "메모를 삭제했어요.")
            } else {
                updateContent { it.copy(memoEditorSession = null, snackbarMessage = "메모를 삭제했어요.") }
            }
        }
    }

    fun closeMemoEditorWithoutSave() {
        activeMemoSession = null
        updateContent { it.copy(memoEditorSession = null) }
    }

    private suspend fun refreshMemosAfterMutation(bookId: Int, chapter: Int, snackbar: String) {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        val updatedPrimaryMemos = if (state.currentBook.bookId == bookId && state.chapter == chapter) {
            userRepository.getChapterMemos(bookId, chapter)
        } else {
            state.memos
        }
        val primaryGroups = updatedPrimaryMemos.filter { it.verseStart < it.verseEnd }.map { it.verseStart..it.verseEnd }
        val updatedPrimaryVerses = if (state.currentBook.bookId == bookId && state.chapter == chapter) {
            state.verses.map { vm ->
                vm.copy(
                    memoCount = updatedPrimaryMemos.count { vm.verseNumber in it.verseStart..it.verseEnd },
                    memoGroupPosition = resolveGroupPosition(vm.verseNumber, primaryGroups),
                )
            }
        } else {
            state.verses
        }

        val updatedSecondaryPane = state.secondaryPane?.let { sec ->
            if (sec.currentBook.bookId == bookId && sec.chapter == chapter) {
                val secMemos = userRepository.getChapterMemos(bookId, chapter)
                val secGroups = secMemos.filter { it.verseStart < it.verseEnd }.map { it.verseStart..it.verseEnd }
                sec.copy(
                    memos = secMemos,
                    verses = sec.verses.map { vm ->
                        vm.copy(
                            memoCount = secMemos.count { vm.verseNumber in it.verseStart..it.verseEnd },
                            memoGroupPosition = resolveGroupPosition(vm.verseNumber, secGroups),
                        )
                    },
                )
            } else {
                sec
            }
        }
        cachedSecondaryPane = updatedSecondaryPane

        updateContent {
            it.copy(
                memos = updatedPrimaryMemos,
                verses = updatedPrimaryVerses,
                secondaryPane = updatedSecondaryPane,
                memoEditorSession = null,
                selectedVerses = emptySet(),
                selectionModeState = VerseSelectionModeState.Idle,
                lockedGroupRange = null,
                snackbarMessage = snackbar,
                snackbarActionLabel = null,
            )
        }
    }

    // --- Multi-Tab Windows & A+B Hybrid Split Screen (Phase 2.5c) ---

    fun switchWindow(windowId: String) {
        if (windowId == activeWindowId) return
        val target = cachedWindows.firstOrNull { it.id == windowId } ?: return
        activeWindowId = target.id
        currentBookId = target.bookId
        currentChapter = target.chapter
        currentPrimaryId = target.primaryTranslationId
        currentSecondaryId = target.secondaryTranslationId
        if (isSplitMode && splitPartnerWindowId == windowId) {
            isSplitMode = false
            splitPartnerWindowId = null
            cachedSecondaryPane = null
            activeSplitPane = SplitPaneTarget.PRIMARY
        }
        viewModelScope.launch {
            val now = nextTimestamp()
            userRepository.setActiveBibleWindow(target.id, now)
            cachedWindows = cachedWindows.map {
                if (it.id == target.id) it.copy(isActive = true, updatedAt = now) else it.copy(isActive = false)
            }
            openPassage(target.bookId, target.chapter)
        }
    }

    fun createNewWindow(duplicateFromWindowId: String? = null) {
        if (cachedWindows.size >= MAX_WINDOWS) {
            showInfoSnackbar("최대 ${MAX_WINDOWS}개의 성경 창을 열 수 있어요.")
            return
        }
        val state = (_uiState.value as? BibleUiState.Success)?.content
        val sourceId = duplicateFromWindowId ?: activeWindowId
        val source = cachedWindows.firstOrNull { it.id == sourceId }
        val targetPane = if (isSplitMode) {
            paneGroups[sourceId] ?: activeSplitPane
        } else {
            SplitPaneTarget.PRIMARY
        }
        val nextSort = (cachedWindows.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val now = nextTimestamp()
        val newWindow = BibleWindowTab(
            id = "win_$now",
            label = null,
            bookId = source?.bookId ?: currentBookId,
            chapter = source?.chapter ?: currentChapter,
            primaryTranslationId = source?.primaryTranslationId ?: currentPrimaryId,
            secondaryTranslationId = source?.secondaryTranslationId ?: currentSecondaryId,
            sortOrder = nextSort,
            isActive = !isSplitMode || targetPane == SplitPaneTarget.PRIMARY,
            updatedAt = now,
        )
        viewModelScope.launch {
            userRepository.saveBibleWindow(newWindow)
            if (isSplitMode && targetPane == SplitPaneTarget.SECONDARY && state != null) {
                paneGroups[newWindow.id] = SplitPaneTarget.SECONDARY
                cachedWindows = cachedWindows + newWindow
                splitPartnerWindowId = newWindow.id
                activeSplitPane = SplitPaneTarget.SECONDARY
                val paneContent = loadPaneContent(newWindow, state.availableTranslations)
                cachedSecondaryPane = paneContent
                updateContent {
                    it.copy(
                        windows = cachedWindows,
                        windowTabLabels = buildWindowTabLabels(cachedWindows, it.availableBooks),
                        windowPaneGroups = paneGroups.toMap(),
                        splitPartnerWindowId = newWindow.id,
                        activeSplitPane = SplitPaneTarget.SECONDARY,
                        secondaryPane = paneContent,
                    )
                }
            } else {
                if (isSplitMode) {
                    paneGroups[newWindow.id] = SplitPaneTarget.PRIMARY
                }
                userRepository.setActiveBibleWindow(newWindow.id, now)
                cachedWindows = cachedWindows.map { it.copy(isActive = false) } + newWindow
                activeWindowId = newWindow.id
                currentBookId = newWindow.bookId
                currentChapter = newWindow.chapter
                currentPrimaryId = newWindow.primaryTranslationId
                currentSecondaryId = newWindow.secondaryTranslationId
                activeSplitPane = SplitPaneTarget.PRIMARY
                openPassage(newWindow.bookId, newWindow.chapter)
            }
        }
    }

    fun renameWindow(windowId: String, newLabel: String?) {
        val cleaned = newLabel?.trim()?.takeIf { it.isNotEmpty() }
        val target = cachedWindows.firstOrNull { it.id == windowId } ?: return
        val updated = target.copy(label = cleaned, updatedAt = nextTimestamp())
        viewModelScope.launch {
            userRepository.saveBibleWindow(updated)
            cachedWindows = cachedWindows.map { if (it.id == windowId) updated else it }
            updateContent { state ->
                state.copy(
                    windows = cachedWindows,
                    windowTabLabels = buildWindowTabLabels(cachedWindows, state.availableBooks),
                    activeSheet = BibleActiveSheet.None,
                    menuTargetWindowId = null,
                )
            }
        }
    }

    fun selectWindowForPane(pane: SplitPaneTarget, windowId: String) {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        activeSplitPane = pane
        if (!isSplitMode) {
            switchWindow(windowId)
            return
        }

        if (pane == SplitPaneTarget.PRIMARY) {
            if (windowId == activeWindowId) {
                updateContent { it.copy(activeSplitPane = SplitPaneTarget.PRIMARY) }
                return
            }
            val target = cachedWindows.firstOrNull { it.id == windowId } ?: return
            activeWindowId = target.id
            currentBookId = target.bookId
            currentChapter = target.chapter
            currentPrimaryId = target.primaryTranslationId
            currentSecondaryId = target.secondaryTranslationId
            viewModelScope.launch {
                val now = nextTimestamp()
                userRepository.setActiveBibleWindow(target.id, now)
                cachedWindows = cachedWindows.map {
                    if (it.id == target.id) it.copy(isActive = true, updatedAt = now) else it.copy(isActive = false)
                }
                openPassage(target.bookId, target.chapter)
            }
        } else {
            if (windowId == splitPartnerWindowId) {
                updateContent { it.copy(activeSplitPane = SplitPaneTarget.SECONDARY) }
                return
            }
            val target = cachedWindows.firstOrNull { it.id == windowId } ?: return
            splitPartnerWindowId = target.id
            viewModelScope.launch {
                val paneContent = loadPaneContent(target, state.availableTranslations)
                cachedSecondaryPane = paneContent
                updateContent {
                    it.copy(
                        splitPartnerWindowId = target.id,
                        activeSplitPane = SplitPaneTarget.SECONDARY,
                        secondaryPane = paneContent,
                    )
                }
            }
        }
    }

    fun createNewWindowForPane(pane: SplitPaneTarget) {
        if (cachedWindows.size >= MAX_WINDOWS) {
            showInfoSnackbar("최대 ${MAX_WINDOWS}개의 성경 창을 열 수 있어요.")
            return
        }
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        val sourceId = if (isSplitMode && pane == SplitPaneTarget.SECONDARY) {
            splitPartnerWindowId ?: activeWindowId
        } else {
            activeWindowId
        }
        val source = cachedWindows.firstOrNull { it.id == sourceId }
        val nextSort = (cachedWindows.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val now = nextTimestamp()
        val newWindow = BibleWindowTab(
            id = "win_$now",
            label = null,
            bookId = source?.bookId ?: currentBookId,
            chapter = source?.chapter ?: currentChapter,
            primaryTranslationId = source?.primaryTranslationId ?: currentPrimaryId,
            secondaryTranslationId = source?.secondaryTranslationId ?: currentSecondaryId,
            sortOrder = nextSort,
            isActive = !isSplitMode || pane == SplitPaneTarget.PRIMARY,
            updatedAt = now,
        )
        viewModelScope.launch {
            userRepository.saveBibleWindow(newWindow)
            if (isSplitMode) {
                paneGroups[newWindow.id] = pane
            }
            if (isSplitMode && pane == SplitPaneTarget.SECONDARY) {
                cachedWindows = cachedWindows + newWindow
                splitPartnerWindowId = newWindow.id
                activeSplitPane = SplitPaneTarget.SECONDARY
                val paneContent = loadPaneContent(newWindow, state.availableTranslations)
                cachedSecondaryPane = paneContent
                updateContent {
                    it.copy(
                        windows = cachedWindows,
                        windowTabLabels = buildWindowTabLabels(cachedWindows, it.availableBooks),
                        windowPaneGroups = paneGroups.toMap(),
                        splitPartnerWindowId = newWindow.id,
                        activeSplitPane = SplitPaneTarget.SECONDARY,
                        secondaryPane = paneContent,
                    )
                }
            } else {
                userRepository.setActiveBibleWindow(newWindow.id, now)
                cachedWindows = cachedWindows.map { it.copy(isActive = false) } + newWindow
                activeWindowId = newWindow.id
                currentBookId = newWindow.bookId
                currentChapter = newWindow.chapter
                currentPrimaryId = newWindow.primaryTranslationId
                currentSecondaryId = newWindow.secondaryTranslationId
                activeSplitPane = SplitPaneTarget.PRIMARY
                openPassage(newWindow.bookId, newWindow.chapter)
            }
        }
    }

    fun moveWindowToOtherPane(windowId: String) {
        if (!isSplitMode) return
        val sourcePane = paneGroups[windowId] ?: SplitPaneTarget.PRIMARY
        val targetPane = if (sourcePane == SplitPaneTarget.PRIMARY) {
            SplitPaneTarget.SECONDARY
        } else {
            SplitPaneTarget.PRIMARY
        }
        val sourceSiblings = cachedWindows.filter {
            (paneGroups[it.id] ?: SplitPaneTarget.PRIMARY) == sourcePane && it.id != windowId
        }
        if (sourceSiblings.isEmpty()) {
            swapSplitPanes()
            return
        }

        paneGroups[windowId] = targetPane
        if (sourcePane == SplitPaneTarget.PRIMARY) {
            if (windowId == activeWindowId) {
                val nextPrimary = sourceSiblings.last()
                activeWindowId = nextPrimary.id
                currentBookId = nextPrimary.bookId
                currentChapter = nextPrimary.chapter
                currentPrimaryId = nextPrimary.primaryTranslationId
                currentSecondaryId = nextPrimary.secondaryTranslationId
            }
            splitPartnerWindowId = windowId
            activeSplitPane = SplitPaneTarget.SECONDARY
        } else {
            if (windowId == splitPartnerWindowId) {
                splitPartnerWindowId = sourceSiblings.last().id
            }
            val moved = cachedWindows.firstOrNull { it.id == windowId } ?: return
            activeWindowId = moved.id
            currentBookId = moved.bookId
            currentChapter = moved.chapter
            currentPrimaryId = moved.primaryTranslationId
            currentSecondaryId = moved.secondaryTranslationId
            activeSplitPane = SplitPaneTarget.PRIMARY
        }

        viewModelScope.launch {
            val now = nextTimestamp()
            userRepository.setActiveBibleWindow(activeWindowId, now)
            cachedWindows = cachedWindows.map {
                if (it.id == activeWindowId) it.copy(isActive = true, updatedAt = now) else it.copy(isActive = false)
            }
            openPassage(currentBookId, currentChapter)
        }
    }

    fun swapSplitPanes() {
        val partnerId = splitPartnerWindowId ?: return
        val oldActiveId = activeWindowId
        val newPrimary = cachedWindows.firstOrNull { it.id == partnerId } ?: return
        splitSwapCounter += 1
        paneGroups = paneGroups.mapValues { (_, p) ->
            if (p == SplitPaneTarget.PRIMARY) SplitPaneTarget.SECONDARY else SplitPaneTarget.PRIMARY
        }.toMutableMap()
        activeWindowId = newPrimary.id
        splitPartnerWindowId = oldActiveId
        currentBookId = newPrimary.bookId
        currentChapter = newPrimary.chapter
        currentPrimaryId = newPrimary.primaryTranslationId
        currentSecondaryId = newPrimary.secondaryTranslationId
        viewModelScope.launch {
            val now = nextTimestamp()
            userRepository.setActiveBibleWindow(newPrimary.id, now)
            cachedWindows = cachedWindows.map {
                if (it.id == newPrimary.id) it.copy(isActive = true, updatedAt = now) else it.copy(isActive = false)
            }
            openPassage(newPrimary.bookId, newPrimary.chapter)
        }
    }

    fun closeWindow(windowId: String) {
        if (cachedWindows.size <= 1) {
            showInfoSnackbar("마지막 성경 창은 닫을 수 없어요.")
            return
        }
        val state = (_uiState.value as? BibleUiState.Success)?.content
        val closedWindow = cachedWindows.firstOrNull { it.id == windowId } ?: return
        val closedLabel = state?.windowTabLabels?.get(windowId) ?: "탭"
        val prevWindowsSnapshot = cachedWindows.toList()
        val prevWasSplitMode = isSplitMode
        val prevActiveId = activeWindowId
        val prevPartnerId = splitPartnerWindowId
        val prevPaneGroups = paneGroups.toMap()
        val prevActiveSplitPane = activeSplitPane

        val remaining = cachedWindows.filterNot { it.id == windowId }
        paneGroups.remove(windowId)

        var nextActiveId = activeWindowId
        if (isSplitMode) {
            val primaryTabs = remaining.filter { (paneGroups[it.id] ?: SplitPaneTarget.PRIMARY) == SplitPaneTarget.PRIMARY }
            val secondaryTabs = remaining.filter { paneGroups[it.id] == SplitPaneTarget.SECONDARY }

            when {
                primaryTabs.isNotEmpty() && secondaryTabs.isNotEmpty() -> {
                    if (windowId == activeWindowId) {
                        nextActiveId = primaryTabs.last().id
                    }
                    if (windowId == splitPartnerWindowId) {
                        splitPartnerWindowId = secondaryTabs.last().id
                    }
                }
                secondaryTabs.isEmpty() -> {
                    nextActiveId = if (windowId == activeWindowId) primaryTabs.last().id else activeWindowId
                    isSplitMode = false
                    splitPartnerWindowId = null
                    cachedSecondaryPane = null
                    paneGroups.clear()
                    activeSplitPane = SplitPaneTarget.PRIMARY
                }
                else -> {
                    nextActiveId = splitPartnerWindowId?.takeIf { id -> secondaryTabs.any { it.id == id } }
                        ?: secondaryTabs.last().id
                    isSplitMode = false
                    splitPartnerWindowId = null
                    cachedSecondaryPane = null
                    paneGroups.clear()
                    activeSplitPane = SplitPaneTarget.PRIMARY
                }
            }
        } else if (windowId == activeWindowId) {
            nextActiveId = remaining.last().id
        }

        val nextActive = remaining.firstOrNull { it.id == nextActiveId } ?: remaining.last()

        pendingUndoAction = {
            val undoNow = nextTimestamp()
            userRepository.saveBibleWindow(closedWindow.copy(updatedAt = undoNow))
            userRepository.setActiveBibleWindow(prevActiveId, undoNow)
            cachedWindows = prevWindowsSnapshot.sortedBy { it.sortOrder }.map {
                if (it.id == prevActiveId) it.copy(isActive = true, updatedAt = undoNow) else it.copy(isActive = false)
            }
            isSplitMode = prevWasSplitMode
            activeWindowId = prevActiveId
            splitPartnerWindowId = prevPartnerId
            paneGroups = prevPaneGroups.toMutableMap()
            activeSplitPane = prevActiveSplitPane
            val restoredActive = cachedWindows.firstOrNull { it.id == prevActiveId } ?: closedWindow
            currentBookId = restoredActive.bookId
            currentChapter = restoredActive.chapter
            currentPrimaryId = restoredActive.primaryTranslationId
            currentSecondaryId = restoredActive.secondaryTranslationId
            openPassage(
                bookId = restoredActive.bookId,
                chapter = restoredActive.chapter,
                snackbarMessage = "닫은 탭을 복구했어요.",
                snackbarActionLabel = null,
            )
        }

        viewModelScope.launch {
            userRepository.deleteBibleWindow(windowId)
            val now = nextTimestamp()
            userRepository.setActiveBibleWindow(nextActive.id, now)
            cachedWindows = remaining.map {
                if (it.id == nextActive.id) it.copy(isActive = true, updatedAt = now) else it.copy(isActive = false)
            }
            activeWindowId = nextActive.id
            currentBookId = nextActive.bookId
            currentChapter = nextActive.chapter
            currentPrimaryId = nextActive.primaryTranslationId
            currentSecondaryId = nextActive.secondaryTranslationId
            openPassage(
                bookId = nextActive.bookId,
                chapter = nextActive.chapter,
                snackbarMessage = "$closedLabel 탭을 닫았어요.",
                snackbarActionLabel = "실행 취소",
            )
        }
    }

    fun openWindowTabMenu(windowId: String) {
        updateContent {
            it.copy(
                menuTargetWindowId = windowId,
                activeSheet = BibleActiveSheet.WindowTabMenu,
            )
        }
    }

    fun openRenameWindowSheet(windowId: String) {
        updateContent {
            it.copy(
                menuTargetWindowId = windowId,
                activeSheet = BibleActiveSheet.RenameWindowTab,
            )
        }
    }

    fun enterSplitMode(anchorWindowId: String? = null) {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        val anchorId = anchorWindowId ?: activeWindowId
        viewModelScope.launch {
            val partner: BibleWindowTab = if (cachedWindows.size < 2) {
                val anchor = cachedWindows.firstOrNull { it.id == anchorId } ?: return@launch
                val now = nextTimestamp()
                val cloned = BibleWindowTab(
                    id = "win_$now",
                    label = null,
                    bookId = anchor.bookId,
                    chapter = anchor.chapter,
                    primaryTranslationId = anchor.primaryTranslationId,
                    secondaryTranslationId = anchor.secondaryTranslationId,
                    sortOrder = (cachedWindows.maxOfOrNull { it.sortOrder } ?: 0) + 1,
                    isActive = false,
                    updatedAt = now,
                )
                userRepository.saveBibleWindow(cloned)
                cachedWindows = cachedWindows + cloned
                cloned
            } else {
                cachedWindows
                    .filterNot { it.id == anchorId }
                    .maxByOrNull { it.updatedAt }
                    ?: return@launch
            }

            if (anchorId != activeWindowId) {
                val anchor = cachedWindows.firstOrNull { it.id == anchorId } ?: return@launch
                activeWindowId = anchor.id
                currentBookId = anchor.bookId
                currentChapter = anchor.chapter
                currentPrimaryId = anchor.primaryTranslationId
                currentSecondaryId = anchor.secondaryTranslationId
                userRepository.setActiveBibleWindow(anchor.id, nextTimestamp())
            }

            isSplitMode = true
            splitPartnerWindowId = partner.id
            paneGroups = cachedWindows.associate { win ->
                win.id to if (win.id == partner.id) SplitPaneTarget.SECONDARY else SplitPaneTarget.PRIMARY
            }.toMutableMap()
            activeSplitPane = SplitPaneTarget.PRIMARY
            val paneContent = loadPaneContent(partner, state.availableTranslations)
            cachedSecondaryPane = paneContent
            updateContent {
                it.copy(
                    windows = cachedWindows,
                    windowTabLabels = buildWindowTabLabels(cachedWindows, it.availableBooks),
                    windowPaneGroups = paneGroups.toMap(),
                    isSplitMode = true,
                    splitPartnerWindowId = partner.id,
                    activeSplitPane = SplitPaneTarget.PRIMARY,
                    secondaryPane = paneContent,
                    selectedVerses = emptySet(),
                    selectionModeState = VerseSelectionModeState.Idle,
                    lockedGroupRange = null,
                    activeSheet = BibleActiveSheet.None,
                    menuTargetWindowId = null,
                )
            }
        }
    }

    fun exitSplitMode(keepPane: SplitPaneTarget = SplitPaneTarget.PRIMARY) {
        val partnerId = splitPartnerWindowId
        isSplitMode = false
        splitPartnerWindowId = null
        cachedSecondaryPane = null
        paneGroups.clear()
        activeSplitPane = SplitPaneTarget.PRIMARY

        if (keepPane == SplitPaneTarget.SECONDARY && partnerId != null) {
            val partner = cachedWindows.firstOrNull { it.id == partnerId }
            if (partner != null) {
                switchWindow(partner.id)
                return
            }
        }
        updateContent {
            it.copy(
                windowPaneGroups = emptyMap(),
                isSplitMode = false,
                splitPartnerWindowId = null,
                activeSplitPane = SplitPaneTarget.PRIMARY,
                secondaryPane = null,
            )
        }
    }

    fun focusSplitPane(target: SplitPaneTarget) {
        activeSplitPane = target
        updateContent { it.copy(activeSplitPane = target) }
    }

    private fun updateWindowAndReloadSecondary(
        windowId: String,
        transform: (BibleWindowTab) -> BibleWindowTab,
    ) {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return
        val existing = cachedWindows.firstOrNull { it.id == windowId } ?: return
        val updated = transform(existing)
        viewModelScope.launch {
            userRepository.saveBibleWindow(updated)
            cachedWindows = cachedWindows.map { if (it.id == windowId) updated else it }
            val paneContent = loadPaneContent(updated, state.availableTranslations)
            cachedSecondaryPane = paneContent
            updateContent {
                it.copy(
                    windows = cachedWindows,
                    windowTabLabels = buildWindowTabLabels(cachedWindows, it.availableBooks),
                    secondaryPane = paneContent,
                )
            }
        }
    }

    private suspend fun syncActiveWindowState(
        bookId: Int,
        chapter: Int,
        primaryTranslationId: String,
        secondaryTranslationId: String?,
    ) {
        val now = nextTimestamp()
        val existing = cachedWindows.firstOrNull { it.id == activeWindowId }
        val updated = if (existing != null) {
            existing.copy(
                bookId = bookId,
                chapter = chapter,
                primaryTranslationId = primaryTranslationId,
                secondaryTranslationId = secondaryTranslationId,
                isActive = true,
                updatedAt = now,
            )
        } else {
            BibleWindowTab(
                id = activeWindowId,
                label = null,
                bookId = bookId,
                chapter = chapter,
                primaryTranslationId = primaryTranslationId,
                secondaryTranslationId = secondaryTranslationId,
                sortOrder = 0,
                isActive = true,
                updatedAt = now,
            )
        }
        userRepository.saveBibleWindow(updated)
        cachedWindows = if (existing != null) {
            cachedWindows.map { if (it.id == activeWindowId) updated else it }
        } else {
            listOf(updated)
        }
    }

    private suspend fun loadPaneContent(
        window: BibleWindowTab,
        allTranslations: List<TranslationInfo>,
    ): BiblePaneContent {
        val installedTranslations = allTranslations.filter { it.isInstalled }
        val primary = installedTranslations.firstOrNull { it.id == window.primaryTranslationId }
            ?: installedTranslations.firstOrNull { it.id == DEFAULT_PRIMARY_TRANSLATION_ID }
            ?: installedTranslations.firstOrNull()
            ?: allTranslations.first()
        val secondary = window.secondaryTranslationId?.let { id ->
            installedTranslations.firstOrNull { it.id == id && it.id != primary.id }
        }
        val localizedBooks = contentRepository.getLocalizedBooks(primary.languageCode)
        val book = localizedBooks.firstOrNull { it.bookId == window.bookId } ?: localizedBooks.first()
        val chapters = contentRepository.getAvailableChapters(primary.id, book.bookId)
        val parallelVerses = contentRepository.getParallelChapter(
            primaryTranslationId = primary.id,
            secondaryTranslationId = secondary?.id,
            bookId = book.bookId,
            chapter = window.chapter,
        )
        val bookmarks = userRepository.getBookmarkedVerses(book.bookId, window.chapter)
        val highlights = userRepository.getHighlightedVerses(book.bookId, window.chapter)
        val memos = userRepository.getChapterMemos(book.bookId, window.chapter)
        val media = contentRepository.getChapterMediaAttachments(book.bookId, window.chapter)
        val paneSermons = userRepository.getSermonsForChapter(book.bookId, window.chapter)
        val sermonCount = paneSermons.map { it.id }.distinct().size

        return BiblePaneContent(
            windowId = window.id,
            currentBook = book,
            chapter = window.chapter,
            primaryTranslation = primary,
            secondaryTranslation = secondary,
            availableChapters = chapters,
            verses = buildVerseModels(
                parallelVerses = parallelVerses,
                primary = primary,
                secondary = secondary,
                bookmarks = bookmarks,
                highlights = highlights,
                memos = memos,
                mediaAttachments = media,
                relatedSermonCount = sermonCount,
            ),
            memos = memos,
            chapterSermons = paneSermons,
        )
    }

    private fun buildVerseModels(
        parallelVerses: List<com.tsungmn.handadeulbible.domain.model.ParallelVerse>,
        primary: TranslationInfo,
        secondary: TranslationInfo?,
        bookmarks: Set<Int>,
        highlights: Map<Int, String>,
        memos: List<VerseMemoItem>,
        mediaAttachments: List<VisualMediaAttachment>,
        relatedSermonCount: Int,
    ): List<BibleVerseUiModel> {
        val primaryScript = scriptTypeFor(primary.languageCode)
        val secondaryScript = secondary?.let { scriptTypeFor(it.languageCode) }
            ?: HandadeulScriptType.LATIN_CYRILLIC
        val multiVerseGroups = memos
            .filter { it.verseStart < it.verseEnd }
            .map { it.verseStart..it.verseEnd }

        return parallelVerses.map { pv ->
            BibleVerseUiModel(
                verseNumber = pv.verse,
                primaryText = pv.primaryText,
                secondaryText = pv.secondaryText,
                primaryScriptType = primaryScript,
                secondaryScriptType = secondaryScript,
                isBookmarked = pv.verse in bookmarks,
                highlightColorKey = highlights[pv.verse],
                memoCount = memos.count { pv.verse in it.verseStart..it.verseEnd },
                memoGroupPosition = resolveGroupPosition(pv.verse, multiVerseGroups),
                hasVisualMedia = mediaAttachments.any { pv.verse in it.verseStart..it.verseEnd },
                relatedSermonCount = 0,
            )
        }
    }

    private fun buildWindowTabLabels(
        windows: List<BibleWindowTab>,
        books: List<BibleBookInfo>,
    ): Map<String, String> = windows.associate { win ->
        val label = win.label?.takeIf { it.isNotBlank() } ?: run {
            val shortName = books.firstOrNull { it.bookId == win.bookId }?.shortName ?: "창"
            "$shortName ${win.chapter}"
        }
        win.id to label
    }

    // --- Copy Format Settings (Phase 2.5) ---

    fun updateCopyFormatSettings(settings: BibleCopyFormatSettings) {
        copyFormatSettings = settings
        updateContent { it.copy(copyFormatSettings = settings) }
        viewModelScope.launch {
            userRepository.saveCopyFormatSettings(settings, nextTimestamp())
        }
    }

    fun buildCopyTextForSelected(): String? {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return null
        val selected = state.selectedVerses.sorted()
        if (selected.isEmpty()) return null

        val useSecondary = state.isSplitMode &&
            state.selectionPane == SplitPaneTarget.SECONDARY &&
            state.secondaryPane != null
        val targetBook = if (useSecondary) state.secondaryPane.currentBook else state.currentBook
        val targetChapter = if (useSecondary) state.secondaryPane.chapter else state.chapter
        val targetVerses = if (useSecondary) state.secondaryPane.verses else state.verses

        val entries = selected.mapNotNull { num ->
            targetVerses.firstOrNull { it.verseNumber == num }?.let { vm ->
                CopyVerseEntry(
                    verseNumber = vm.verseNumber,
                    primaryText = vm.primaryText,
                    secondaryText = vm.secondaryText,
                )
            }
        }
        val formatted = BibleCopyFormatter.format(
            bookFullName = targetBook.fullName,
            bookShortName = targetBook.shortName,
            chapter = targetChapter,
            entries = entries,
            settings = copyFormatSettings,
        )
        updateContent {
            it.copy(
                selectedVerses = emptySet(),
                selectionModeState = VerseSelectionModeState.Idle,
                lockedGroupRange = null,
                snackbarMessage = "선택한 구절을 복사했어요.",
            )
        }
        return formatted
    }

    fun buildShareCardPayloadForSelected(): VerseShareCardPayload? {
        val state = (_uiState.value as? BibleUiState.Success)?.content ?: return null
        val selected = state.selectedVerses.sorted()
        if (selected.isEmpty()) return null

        val useSecondary = state.isSplitMode &&
            state.selectionPane == SplitPaneTarget.SECONDARY &&
            state.secondaryPane != null
        val targetBook = if (useSecondary) state.secondaryPane.currentBook else state.currentBook
        val targetChapter = if (useSecondary) state.secondaryPane.chapter else state.chapter
        val targetVerses = if (useSecondary) state.secondaryPane.verses else state.verses

        val lines = selected.mapNotNull { num ->
            targetVerses.firstOrNull { it.verseNumber == num }?.let { vm ->
                ShareVerseLine(
                    verseNumber = vm.verseNumber,
                    primaryText = vm.primaryText,
                    secondaryText = vm.secondaryText,
                )
            }
        }
        if (lines.isEmpty()) return null

        val secondaryLang = state.secondaryTranslation?.languageCode
        val secondaryBookName = if (secondaryLang != null && secondaryLang != targetBook.languageCode) {
            state.allLanguageBooks.firstOrNull {
                it.languageCode == secondaryLang && it.bookId == targetBook.bookId
            }?.fullName
        } else {
            null
        }

        updateContent {
            it.copy(
                selectedVerses = emptySet(),
                selectionModeState = VerseSelectionModeState.Idle,
                lockedGroupRange = null,
            )
        }

        return VerseShareCardPayload(
            bookId = targetBook.bookId,
            bookName = targetBook.fullName,
            chapter = targetChapter,
            verses = lines,
            primaryTranslationName = state.primaryTranslation.name,
            secondaryTranslationName = state.secondaryTranslation?.name,
            secondaryBookName = secondaryBookName,
            primaryLanguageCode = state.primaryTranslation.languageCode,
            secondaryLanguageCode = state.secondaryTranslation?.languageCode,
        )
    }

    // --- Quick Jump / Search / Sheets / Book Intro ---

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
        updateContent {
            it.copy(
                activeSheet = BibleActiveSheet.None,
                menuTargetWindowId = null,
            )
        }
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

    fun currentNetworkType(): NetworkConnectionType = packManager.currentNetworkType()

    fun clearPackStatus() {
        updateContent { it.copy(packStatusMessage = null, packStatusIsError = false) }
    }

    fun downloadTranslationPack(
        translationId: String,
        autoSelectSlot: TranslationSlotSelection = TranslationSlotSelection.NONE,
        forActiveSplitPane: Boolean = false,
        onCompleted: () -> Unit = {},
    ) {
        val current = (_uiState.value as? BibleUiState.Success)?.content ?: return
        if (current.downloadingTranslationId != null) return
        val targetName = current.availableTranslations.firstOrNull { it.id == translationId }?.name ?: translationId

        updateContent {
            it.copy(
                downloadingTranslationId = translationId,
                downloadPhaseLabel = "다운로드 중...",
                packStatusMessage = null,
                packStatusIsError = false,
            )
        }

        viewModelScope.launch {
            val result = packManager.downloadAndInstall(
                translationId = translationId,
                nowEpochMs = Clock.System.now().toEpochMilliseconds(),
                onPhaseChanged = { phase ->
                    val label = when (phase) {
                        PackInstallPhase.Downloading -> "다운로드 중..."
                        PackInstallPhase.Parsing -> "성경 본문 정리 중..."
                        PackInstallPhase.Saving -> "오프라인 DB에 저장 중..."
                    }
                    updateContent { it.copy(downloadPhaseLabel = label) }
                },
            )
            result.onSuccess {
                val refreshedTranslations = contentRepository.getTranslations()
                updateContent {
                    it.copy(
                        availableTranslations = refreshedTranslations,
                        downloadingTranslationId = null,
                        downloadPhaseLabel = null,
                        packStatusIsError = false,
                        packStatusMessage = "$targetName 역본을 설치했어요. 이제 오프라인에서도 읽을 수 있어요.",
                    )
                }
                when (autoSelectSlot) {
                    TranslationSlotSelection.PRIMARY -> selectPrimaryTranslation(translationId, forActiveSplitPane)
                    TranslationSlotSelection.SECONDARY -> selectSecondaryTranslation(translationId, forActiveSplitPane)
                    TranslationSlotSelection.NONE -> Unit
                }
                onCompleted()
            }.onFailure { err ->
                updateContent {
                    it.copy(
                        downloadingTranslationId = null,
                        downloadPhaseLabel = null,
                        packStatusIsError = true,
                        packStatusMessage = err.message?.takeIf { msg -> msg.isNotBlank() }
                            ?: "역본을 다운로드하지 못했어요. Wi-Fi 연결 상태를 확인하고 다시 시도해 주세요.",
                    )
                }
            }
        }
    }

    fun uninstallTranslationPack(
        translationId: String,
        onCompleted: () -> Unit = {},
    ) {
        val current = (_uiState.value as? BibleUiState.Success)?.content ?: return
        val target = current.availableTranslations.firstOrNull { it.id == translationId } ?: return
        if (target.isBundled) return
        val installedCount = current.availableTranslations.count { it.isInstalled }
        if (installedCount <= 1) return

        viewModelScope.launch {
            packManager.uninstall(translationId)
                .onSuccess {
                    val refreshed = contentRepository.getTranslations()
                    val fallbackPrimaryId = refreshed.firstOrNull { it.isInstalled && it.id == DEFAULT_PRIMARY_TRANSLATION_ID }?.id
                        ?: refreshed.firstOrNull { it.isInstalled }?.id
                        ?: currentPrimaryId

                    if (currentPrimaryId == translationId) {
                        currentPrimaryId = fallbackPrimaryId
                    }
                    if (currentSecondaryId == translationId || currentSecondaryId == currentPrimaryId) {
                        currentSecondaryId = null
                    }

                    // Sanitize any split/other window references to the removed pack
                    cachedWindows = cachedWindows.map { win ->
                        val nextPrimary = if (win.primaryTranslationId == translationId) fallbackPrimaryId else win.primaryTranslationId
                        val nextSecondary = if (win.secondaryTranslationId == translationId || win.secondaryTranslationId == nextPrimary) {
                            null
                        } else {
                            win.secondaryTranslationId
                        }
                        if (nextPrimary != win.primaryTranslationId || nextSecondary != win.secondaryTranslationId) {
                            val updated = win.copy(
                                primaryTranslationId = nextPrimary,
                                secondaryTranslationId = nextSecondary,
                                updatedAt = nextTimestamp(),
                            )
                            userRepository.saveBibleWindow(updated)
                            updated
                        } else {
                            win
                        }
                    }

                    updateContent {
                        it.copy(
                            availableTranslations = refreshed,
                            packStatusIsError = false,
                            packStatusMessage = "${target.name} 역본을 삭제했어요. 메모와 북마크는 그대로 유지됩니다.",
                        )
                    }
                    openPassage(currentBookId, currentChapter)
                    onCompleted()
                }
                .onFailure { err ->
                    updateContent {
                        it.copy(
                            packStatusIsError = true,
                            packStatusMessage = err.message?.takeIf { msg -> msg.isNotBlank() }
                                ?: "역본을 삭제하지 못했어요.",
                        )
                    }
                }
        }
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
        "ja", "zh-Hans", "zh-Hant" -> HandadeulScriptType.CJK
        else -> HandadeulScriptType.HANGUL
    }

    companion object {
        const val DEFAULT_WINDOW_ID = "win_default"
        const val DEFAULT_BOOK_ID = 1
        const val DEFAULT_CHAPTER = 1
        const val DEFAULT_PRIMARY_TRANSLATION_ID = "ko_krv_old"
        val DEFAULT_SECONDARY_TRANSLATION_ID: String? = null
        const val MAX_WINDOWS = 6
        private const val MIN_FONT_SCALE = 0.85f
        private const val MAX_FONT_SCALE = 1.50f
        private const val FONT_SCALE_STEP = 0.10f
    }
}

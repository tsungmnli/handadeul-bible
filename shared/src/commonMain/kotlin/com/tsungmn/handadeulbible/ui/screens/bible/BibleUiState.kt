package com.tsungmn.handadeulbible.ui.screens.bible

import androidx.compose.runtime.Immutable
import com.tsungmn.handadeulbible.core.i18n.QuickJumpResult
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.BookIntroduction
import com.tsungmn.handadeulbible.domain.model.DailyVerse
import com.tsungmn.handadeulbible.domain.model.TranslationInfo
import com.tsungmn.handadeulbible.domain.model.VerseMemoItem
import com.tsungmn.handadeulbible.domain.model.VisualMediaAttachment
import com.tsungmn.handadeulbible.ui.theme.HandadeulScriptType

enum class VerseGroupPosition {
    None,
    Start,
    Middle,
    End,
}

@Immutable
data class BibleVerseUiModel(
    val verseNumber: Int,
    val primaryText: String,
    val secondaryText: String?,
    val primaryScriptType: HandadeulScriptType,
    val secondaryScriptType: HandadeulScriptType,
    val isBookmarked: Boolean,
    val highlightColorKey: String? = null,
    val memoCount: Int,
    val memoGroupPosition: VerseGroupPosition = VerseGroupPosition.None,
    val hasVisualMedia: Boolean,
    val relatedSermonCount: Int,
) {
    val isHighlighted: Boolean
        get() = highlightColorKey != null
}

enum class BibleActiveSheet {
    None,
    QuickJump,
    TranslationPicker,
    BookIntro,
    VisualMedia,
    MemoEditor,
}

@Immutable
data class BibleContentState(
    val currentBook: BibleBookInfo,
    val chapter: Int,
    val highlightedVerseNumber: Int? = null,
    val primaryTranslation: TranslationInfo,
    val secondaryTranslation: TranslationInfo?,
    val availableTranslations: List<TranslationInfo>,
    val availableBooks: List<BibleBookInfo>,
    val availableChapters: List<Int>,
    val allLanguageBooks: List<BibleBookInfo>,
    val verses: List<BibleVerseUiModel>,
    val memos: List<VerseMemoItem>,
    val selectedVerses: Set<Int> = emptySet(),
    val selectionModeState: VerseSelectionModeState = VerseSelectionModeState.Idle,
    val lockedGroupRange: IntRange? = null,
    val userFontScale: Float = 1.0f,
    val relatedSermonCount: Int = 0,
    val chapterMediaAttachments: List<VisualMediaAttachment> = emptyList(),
    val bookIntroduction: BookIntroduction? = null,
    val introLanguageCode: String = "ko",
    val quickJumpQuery: String = "",
    val quickJumpMatch: QuickJumpResult? = null,
    val quickJumpVersesPreview: List<Int> = emptyList(),
    val searchResults: List<DailyVerse> = emptyList(),
    val activeSheet: BibleActiveSheet = BibleActiveSheet.None,
    val selectedMediaAttachment: VisualMediaAttachment? = null,
    val snackbarMessage: String? = null,
    val snackbarActionLabel: String? = null,
)

@Immutable
sealed interface BibleUiState {
    data object Loading : BibleUiState

    data class Error(val message: String) : BibleUiState

    data class Success(val content: BibleContentState) : BibleUiState
}

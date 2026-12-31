package com.tsungmn.handadeulbible.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tsungmn.handadeulbible.domain.model.DailyVerse
import com.tsungmn.handadeulbible.domain.model.HomeDashboardData
import com.tsungmn.handadeulbible.domain.repository.ContentRepository
import com.tsungmn.handadeulbible.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    private val contentRepository: ContentRepository,
    private val userRepository: UserRepository,
    private val primaryTranslationId: String = DEFAULT_PRIMARY_TRANSLATION_ID,
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh(translationId: String = primaryTranslationId) {
        viewModelScope.launch {
            _uiState.value = HomeUiState.Loading
            runCatching {
                val requestedVerse = contentRepository.getVerse(
                    translationId = translationId,
                    bookId = DAILY_VERSE_BOOK_ID,
                    chapter = DAILY_VERSE_CHAPTER,
                    verse = DAILY_VERSE_NUMBER,
                )
                val dailyVerse = requestedVerse ?: run {
                    val fallbackTranslationId = contentRepository.getTranslations()
                        .firstOrNull { it.isInstalled && it.id != translationId }
                        ?.id
                    fallbackTranslationId?.let { id ->
                        contentRepository.getVerse(
                            translationId = id,
                            bookId = DAILY_VERSE_BOOK_ID,
                            chapter = DAILY_VERSE_CHAPTER,
                            verse = DAILY_VERSE_NUMBER,
                        )
                    }
                } ?: fallbackDailyVerse(translationId)

                val readingPlan = userRepository.getActiveReadingPlanSummary()
                val recentSermon = userRepository.getLatestSermonSummary()
                val counts = userRepository.getHomeShortcutCounts()

                HomeDashboardData(
                    dailyVerse = dailyVerse,
                    readingPlan = readingPlan,
                    recentSermon = recentSermon,
                    shortcutCounts = counts,
                )
            }.onSuccess { dashboard ->
                _uiState.value = HomeUiState.Success(dashboard)
            }.onFailure { error ->
                _uiState.value = HomeUiState.Error(
                    message = error.message?.takeIf { it.isNotBlank() }
                        ?: "홈 데이터를 불러오는 중 문제가 발생했어요.",
                )
            }
        }
    }

    private fun fallbackDailyVerse(translationId: String): DailyVerse = DailyVerse(
        translationId = translationId,
        languageCode = "ko",
        bookId = DAILY_VERSE_BOOK_ID,
        bookName = "잠언",
        shortBookName = "잠",
        chapter = DAILY_VERSE_CHAPTER,
        verse = DAILY_VERSE_NUMBER,
        text = "사람이 마음으로 자기의 길을 계획할지라도 그 걸음을 인도하는 자는 여호와시니라",
    )

    companion object {
        const val DEFAULT_PRIMARY_TRANSLATION_ID = "ko_krv_old"
        private const val DAILY_VERSE_BOOK_ID = 20
        private const val DAILY_VERSE_CHAPTER = 16
        private const val DAILY_VERSE_NUMBER = 9
    }
}

package com.tsungmn.handadeulbible.ui.screens.appendix

import androidx.compose.runtime.Immutable
import com.tsungmn.handadeulbible.domain.model.AppendixEntry
import com.tsungmn.handadeulbible.domain.model.LanguageInfo

@Immutable
data class AppendixContent(
    val languages: List<LanguageInfo>,
    val selectedLanguageCode: String,
    val entries: List<AppendixEntry>,
    val selectedSlug: String,
    val localFontScale: Float = 1.0f,
)

@Immutable
sealed interface AppendixUiState {
    data object Loading : AppendixUiState
    data class Error(val message: String) : AppendixUiState
    data class Success(val content: AppendixContent) : AppendixUiState
}

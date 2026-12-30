package com.tsungmn.handadeulbible.ui.screens.appendix

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tsungmn.handadeulbible.domain.repository.ContentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppendixViewModel(
    private val contentRepository: ContentRepository,
    initialLanguageCode: String = "ko",
) : ViewModel() {

    private val _uiState = MutableStateFlow<AppendixUiState>(AppendixUiState.Loading)
    val uiState: StateFlow<AppendixUiState> = _uiState.asStateFlow()

    private var preferredLanguageCode: String = initialLanguageCode
    private var preferredSlug: String? = null
    private var localFontScale: Float = 1.0f

    init {
        load(preferredLanguageCode)
    }

    fun selectLanguage(languageCode: String) {
        if (preferredLanguageCode == languageCode && _uiState.value is AppendixUiState.Success) return
        preferredLanguageCode = languageCode
        load(languageCode)
    }

    fun selectEntry(slug: String) {
        preferredSlug = slug
        val current = (_uiState.value as? AppendixUiState.Success)?.content ?: return
        _uiState.value = AppendixUiState.Success(current.copy(selectedSlug = slug))
    }

    fun increaseFontScale() {
        localFontScale = (localFontScale + 0.1f).coerceIn(0.85f, 1.45f)
        val current = (_uiState.value as? AppendixUiState.Success)?.content ?: return
        _uiState.value = AppendixUiState.Success(current.copy(localFontScale = localFontScale))
    }

    fun decreaseFontScale() {
        localFontScale = (localFontScale - 0.1f).coerceIn(0.85f, 1.45f)
        val current = (_uiState.value as? AppendixUiState.Success)?.content ?: return
        _uiState.value = AppendixUiState.Success(current.copy(localFontScale = localFontScale))
    }

    fun retry() {
        load(preferredLanguageCode)
    }

    private fun load(languageCode: String) {
        viewModelScope.launch {
            _uiState.value = AppendixUiState.Loading
            runCatching {
                val languages = contentRepository.getLanguages()
                val resolvedLang = if (languages.any { it.code == languageCode }) {
                    languageCode
                } else {
                    languages.firstOrNull()?.code ?: "ko"
                }
                val primaryEntries = contentRepository.getAppendixEntries(resolvedLang)
                val entries = primaryEntries.ifEmpty {
                    contentRepository.getAppendixEntries("ko")
                }
                val selectedSlug = entries.firstOrNull { it.slug == preferredSlug }?.slug
                    ?: entries.firstOrNull()?.slug.orEmpty()
                preferredLanguageCode = resolvedLang
                preferredSlug = selectedSlug
                AppendixContent(
                    languages = languages,
                    selectedLanguageCode = resolvedLang,
                    entries = entries,
                    selectedSlug = selectedSlug,
                    localFontScale = localFontScale,
                )
            }.onSuccess { content ->
                _uiState.value = AppendixUiState.Success(content)
            }.onFailure { err ->
                _uiState.value = AppendixUiState.Error(
                    err.message?.takeIf { it.isNotBlank() } ?: "부록 예전을 불러오지 못했어요.",
                )
            }
        }
    }
}

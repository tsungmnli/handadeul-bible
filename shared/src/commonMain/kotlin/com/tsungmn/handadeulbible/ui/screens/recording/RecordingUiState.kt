package com.tsungmn.handadeulbible.ui.screens.recording

import androidx.compose.runtime.Immutable
import com.tsungmn.handadeulbible.core.audio.OfflineSttModelInfo
import com.tsungmn.handadeulbible.domain.model.ParallelVerse
import com.tsungmn.handadeulbible.domain.model.SermonDetailData
import com.tsungmn.handadeulbible.domain.model.SermonPassageRef
import com.tsungmn.handadeulbible.domain.model.SermonRecordingItem
import com.tsungmn.handadeulbible.domain.model.SermonTimestampItem
import com.tsungmn.handadeulbible.domain.model.WorshipType
import com.tsungmn.handadeulbible.domain.sermon.LiveTranscriptParagraph
import com.tsungmn.handadeulbible.domain.sermon.SuggestedSermonPassage

@Immutable
data class RecordingListContent(
    val sermons: List<SermonRecordingItem> = emptyList(),
    val filteredSermons: List<SermonRecordingItem> = emptyList(),
    val selectedWorshipType: WorshipType? = null,
    val searchQuery: String = "",
    val recentSpeakers: List<String> = emptyList(),
    val availableWorshipTypes: List<WorshipType> = WorshipType.DEFAULTS,
    val snackbarMessage: String? = null,
)

@Immutable
sealed interface RecordingListUiState {
    data object Loading : RecordingListUiState
    data class Error(val message: String) : RecordingListUiState
    data class Success(val content: RecordingListContent) : RecordingListUiState
}

@Immutable
data class ActiveRecordingDraft(
    val recordingId: String = "",
    val startedAtEpochMs: Long = 0L,
    val timestamps: List<SermonTimestampItem> = emptyList(),
    val quickNoteInput: String = "",
    val permissionDenied: Boolean = false,
    val isLiveSttEnabled: Boolean = true,
    val transcriptParagraphs: List<LiveTranscriptParagraph> = emptyList(),
    val activePartialOffsetMs: Long? = null,
)

@Immutable
data class InlineScripturePreview(
    val passage: SermonPassageRef,
    val bookName: String,
    val verses: List<ParallelVerse>,
)

@Immutable
sealed interface SermonDetailUiState {
    data object Loading : SermonDetailUiState
    data class Error(val message: String) : SermonDetailUiState
    data class Success(
        val detail: SermonDetailData,
        val recentSpeakers: List<String> = emptyList(),
        val availableWorshipTypes: List<WorshipType> = WorshipType.DEFAULTS,
        val inlinePreview: InlineScripturePreview? = null,
        val suggestedPassages: List<SuggestedSermonPassage> = emptyList(),
        val offlineModelInfo: OfflineSttModelInfo? = null,
        val snackbarMessage: String? = null,
    ) : SermonDetailUiState
}

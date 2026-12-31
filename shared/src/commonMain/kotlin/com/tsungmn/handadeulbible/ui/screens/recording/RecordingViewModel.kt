package com.tsungmn.handadeulbible.ui.screens.recording

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tsungmn.handadeulbible.core.audio.LiveSpeechSnapshot
import com.tsungmn.handadeulbible.core.audio.LiveSpeechStatus
import com.tsungmn.handadeulbible.core.audio.PlaybackSnapshot
import com.tsungmn.handadeulbible.core.audio.RecorderState
import com.tsungmn.handadeulbible.core.audio.RecordingSessionSnapshot
import com.tsungmn.handadeulbible.core.audio.SermonAudioPlayer
import com.tsungmn.handadeulbible.core.audio.SermonAudioRecorder
import com.tsungmn.handadeulbible.core.audio.SermonLiveSpeechEngine
import com.tsungmn.handadeulbible.core.audio.SermonOfflineTranscriber
import com.tsungmn.handadeulbible.core.audio.createPlatformOfflineTranscriber
import com.tsungmn.handadeulbible.core.audio.createPlatformSermonAudioPlayer
import com.tsungmn.handadeulbible.core.audio.createPlatformSermonAudioRecorder
import com.tsungmn.handadeulbible.core.audio.createPlatformSermonSpeechEngine
import com.tsungmn.handadeulbible.domain.loadCustomWorshipTypes
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.SermonDetailData
import com.tsungmn.handadeulbible.domain.model.SermonPassageRef
import com.tsungmn.handadeulbible.domain.model.SermonRecordingItem
import com.tsungmn.handadeulbible.domain.model.SermonTimestampItem
import com.tsungmn.handadeulbible.domain.model.WorshipType
import com.tsungmn.handadeulbible.domain.model.formatDurationMs
import com.tsungmn.handadeulbible.domain.repository.ContentRepository
import com.tsungmn.handadeulbible.domain.repository.UserRepository
import com.tsungmn.handadeulbible.domain.saveCustomWorshipTypes
import com.tsungmn.handadeulbible.domain.sermon.LiveTranscriptAggregator
import com.tsungmn.handadeulbible.domain.sermon.SermonIntelligenceEngine
import com.tsungmn.handadeulbible.domain.sermon.SuggestedSermonPassage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock

class RecordingViewModel(
    private val contentRepository: ContentRepository,
    private val userRepository: UserRepository,
    private val recorder: SermonAudioRecorder = createPlatformSermonAudioRecorder(),
    private val player: SermonAudioPlayer = createPlatformSermonAudioPlayer(),
    private val speechEngine: SermonLiveSpeechEngine = createPlatformSermonSpeechEngine(),
    private val offlineTranscriber: SermonOfflineTranscriber = createPlatformOfflineTranscriber(),
) : ViewModel() {

    private val _listUiState = MutableStateFlow<RecordingListUiState>(RecordingListUiState.Loading)
    val listUiState: StateFlow<RecordingListUiState> = _listUiState.asStateFlow()

    private val _activeDraft = MutableStateFlow(ActiveRecordingDraft())
    val activeDraft: StateFlow<ActiveRecordingDraft> = _activeDraft.asStateFlow()

    private val _detailUiState = MutableStateFlow<SermonDetailUiState>(SermonDetailUiState.Loading)
    val detailUiState: StateFlow<SermonDetailUiState> = _detailUiState.asStateFlow()

    val recorderState: StateFlow<RecordingSessionSnapshot> = recorder.state
    val playbackState: StateFlow<PlaybackSnapshot> = player.state
    val speechState: StateFlow<LiveSpeechSnapshot> = speechEngine.state

    private var cachedBooks: List<BibleBookInfo> = emptyList()
    private var cachedAllLanguageBooks: List<BibleBookInfo> = emptyList()
    private var openSermonId: String? = null
    private var idSeq: Long = 1L
    private var detailDictationBaseTranscript: String? = null
    private var detailDictationSyncJob: Job? = null
    private var activeRecordingSttJob: Job? = null
    private var forceNextParagraphBreak: Boolean = false
    private var lastProcessedPhraseSeq: Long = 0L

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _listUiState.value = RecordingListUiState.Loading
            runCatching {
                if (cachedBooks.isEmpty()) {
                    cachedBooks = contentRepository.getLocalizedBooks("ko")
                }
                val rawSermons = userRepository.getAllSermons()
                val enriched = rawSermons.map { item ->
                    item.copy(
                        passages = item.passages.map { enrichPassageLabel(it) },
                    )
                }
                val speakers = userRepository.getRecentSpeakers()
                val customTypes = userRepository.loadCustomWorshipTypes()
                val mergedTypes = mergeWorshipTypes(customTypes)
                val prev = (_listUiState.value as? RecordingListUiState.Success)?.content
                val worship = prev?.selectedWorshipType
                val query = prev?.searchQuery.orEmpty()
                RecordingListContent(
                    sermons = enriched,
                    filteredSermons = filterSermons(enriched, worship, query),
                    selectedWorshipType = worship,
                    searchQuery = query,
                    recentSpeakers = speakers,
                    availableWorshipTypes = mergedTypes,
                )
            }.onSuccess { content ->
                _listUiState.value = RecordingListUiState.Success(content)
            }.onFailure { err ->
                _listUiState.value = RecordingListUiState.Error(
                    err.message?.takeIf { it.isNotBlank() } ?: "녹음 목록을 불러오지 못했어요.",
                )
            }
        }
    }

    fun selectWorshipFilter(type: WorshipType?) {
        val current = (_listUiState.value as? RecordingListUiState.Success)?.content ?: return
        _listUiState.value = RecordingListUiState.Success(
            current.copy(
                selectedWorshipType = type,
                filteredSermons = filterSermons(current.sermons, type, current.searchQuery),
            ),
        )
    }

    fun onSearchQueryChanged(query: String) {
        val current = (_listUiState.value as? RecordingListUiState.Success)?.content ?: return
        _listUiState.value = RecordingListUiState.Success(
            current.copy(
                searchQuery = query,
                filteredSermons = filterSermons(current.sermons, current.selectedWorshipType, query),
            ),
        )
    }

    fun clearListSnackbar() {
        val current = (_listUiState.value as? RecordingListUiState.Success)?.content ?: return
        _listUiState.value = RecordingListUiState.Success(current.copy(snackbarMessage = null))
    }

    fun addCustomWorshipType(rawLabel: String): WorshipType? {
        val cleaned = rawLabel.trim()
        if (cleaned.isEmpty()) return null
        val listContent = (_listUiState.value as? RecordingListUiState.Success)?.content
        val detailSuccess = _detailUiState.value as? SermonDetailUiState.Success
        val currentPool = listContent?.availableWorshipTypes
            ?: detailSuccess?.availableWorshipTypes
            ?: WorshipType.DEFAULTS
        currentPool.firstOrNull { it.code == cleaned || it.label == cleaned }?.let { return it }

        val created = WorshipType.custom(cleaned)
        if (listContent != null) {
            _listUiState.value = RecordingListUiState.Success(
                listContent.copy(
                    availableWorshipTypes = (listContent.availableWorshipTypes + created).distinctBy { it.code },
                ),
            )
        }
        if (detailSuccess != null) {
            _detailUiState.value = detailSuccess.copy(
                availableWorshipTypes = (detailSuccess.availableWorshipTypes + created).distinctBy { it.code },
            )
        }
        viewModelScope.launch {
            val existing = userRepository.loadCustomWorshipTypes()
            userRepository.saveCustomWorshipTypes(
                types = (existing + created).distinctBy { it.code },
                updatedAtEpochMs = nowEpochMs(),
            )
        }
        return created
    }

    fun removeCustomWorshipType(type: WorshipType) {
        if (type.isDefault) return
        val listContent = (_listUiState.value as? RecordingListUiState.Success)?.content
        if (listContent != null) {
            val updatedTypes = listContent.availableWorshipTypes.filterNot { it.code == type.code }
            val nextSelected = listContent.selectedWorshipType?.takeUnless { it.code == type.code }
            _listUiState.value = RecordingListUiState.Success(
                listContent.copy(
                    availableWorshipTypes = updatedTypes,
                    selectedWorshipType = nextSelected,
                    filteredSermons = filterSermons(listContent.sermons, nextSelected, listContent.searchQuery),
                    snackbarMessage = "\"${type.label}\" 예배 종류를 삭제했어요.",
                ),
            )
        }
        val detailSuccess = _detailUiState.value as? SermonDetailUiState.Success
        if (detailSuccess != null) {
            _detailUiState.value = detailSuccess.copy(
                availableWorshipTypes = detailSuccess.availableWorshipTypes.filterNot { it.code == type.code },
            )
        }
        viewModelScope.launch {
            val existing = userRepository.loadCustomWorshipTypes()
            val updated = existing.filterNot { it.code == type.code || it.label == type.label }
            userRepository.saveCustomWorshipTypes(
                types = updated,
                updatedAtEpochMs = nowEpochMs(),
            )
        }
    }

    // --- Live Zero-Friction Recording (Phase 4.2) ---

    fun hasMicrophonePermission(): Boolean = recorder.hasMicrophonePermission()

    fun isRecordingInProgress(): Boolean {
        val st = recorder.state.value.state
        return st == RecorderState.RECORDING || st == RecorderState.PAUSED
    }

    fun startNewRecording(languageCode: String = "ko"): Boolean {
        if (isRecordingInProgress()) {
            ensureLiveSttRunning(languageCode)
            return true
        }
        stopDetailDictationIfActive()
        player.stop()
        val now = nowEpochMs()
        val recordingId = "sermon_${now}_${++idSeq}"
        lastProcessedPhraseSeq = speechEngine.state.value.lastCommittedPhraseSeq
        forceNextParagraphBreak = false
        val started = recorder.start(recordingId)
        val sttStarted = if (started) {
            // 단일 마이크 AudioRecord PCM 버스가 열린 뒤 파이프 STT를 짧게 지연 시작
            speechEngine.start(languageCode = languageCode, startDelayMs = 150L)
        } else {
            false
        }
        _activeDraft.value = if (started) {
            ActiveRecordingDraft(
                recordingId = recordingId,
                startedAtEpochMs = now,
                timestamps = emptyList(),
                quickNoteInput = "",
                permissionDenied = false,
                isLiveSttEnabled = sttStarted,
                transcriptParagraphs = emptyList(),
                activePartialOffsetMs = null,
            )
        } else {
            ActiveRecordingDraft(
                recordingId = recordingId,
                startedAtEpochMs = now,
                permissionDenied = !recorder.hasMicrophonePermission(),
                isLiveSttEnabled = false,
                transcriptParagraphs = emptyList(),
                activePartialOffsetMs = null,
            )
        }
        if (started) {
            startActiveRecordingSttCollector()
        }
        return started
    }

    fun ensureLiveSttRunning(languageCode: String = "ko") {
        if (recorder.state.value.state != RecorderState.RECORDING) return
        if (!_activeDraft.value.isLiveSttEnabled) return
        if (activeRecordingSttJob?.isActive != true) {
            startActiveRecordingSttCollector()
        }
        val status = speechEngine.state.value.status
        if (status == LiveSpeechStatus.ERROR || status == LiveSpeechStatus.IDLE) {
            speechEngine.start(languageCode = languageCode, startDelayMs = 150L)
        }
    }

    private fun startActiveRecordingSttCollector() {
        activeRecordingSttJob?.cancel()
        activeRecordingSttJob = viewModelScope.launch {
            speechEngine.state.collect { snap ->
                val draft = _activeDraft.value
                if (draft.recordingId.isEmpty()) return@collect

                if (snap.partialText.isNotBlank() && draft.activePartialOffsetMs == null) {
                    _activeDraft.value = _activeDraft.value.copy(
                        activePartialOffsetMs = recorder.state.value.elapsedMs,
                    )
                }

                if (snap.lastCommittedPhraseSeq > lastProcessedPhraseSeq &&
                    snap.lastCommittedPhrase.isNotBlank()
                ) {
                    lastProcessedPhraseSeq = snap.lastCommittedPhraseSeq
                    val latestDraft = _activeDraft.value
                    val offsetMs = latestDraft.activePartialOffsetMs ?: recorder.state.value.elapsedMs
                    val updated = LiveTranscriptAggregator.appendPhrase(
                        paragraphs = latestDraft.transcriptParagraphs,
                        phrase = snap.lastCommittedPhrase,
                        offsetMs = offsetMs,
                        forceNewParagraph = forceNextParagraphBreak,
                        nextId = { "p_${++idSeq}" },
                    )
                    forceNextParagraphBreak = false
                    _activeDraft.value = latestDraft.copy(
                        transcriptParagraphs = updated,
                        activePartialOffsetMs = null,
                    )
                }
            }
        }
    }

    private fun flushPendingPartialIntoDraft(forceBreakAfter: Boolean) {
        val pending = speechEngine.state.value.partialText.trim()
        val draft = _activeDraft.value
        if (pending.isNotEmpty()) {
            val offsetMs = draft.activePartialOffsetMs ?: recorder.state.value.elapsedMs
            val updated = LiveTranscriptAggregator.appendPhrase(
                paragraphs = draft.transcriptParagraphs,
                phrase = pending,
                offsetMs = offsetMs,
                forceNewParagraph = forceNextParagraphBreak,
                nextId = { "p_${++idSeq}" },
            )
            _activeDraft.value = draft.copy(
                transcriptParagraphs = updated,
                activePartialOffsetMs = null,
            )
        } else if (draft.activePartialOffsetMs != null) {
            _activeDraft.value = draft.copy(activePartialOffsetMs = null)
        }
        if (forceBreakAfter) {
            forceNextParagraphBreak = true
        }
    }

    fun onMicrophonePermissionDenied() {
        _activeDraft.value = _activeDraft.value.copy(permissionDenied = true)
    }

    fun togglePauseResumeRecording() {
        when (recorder.state.value.state) {
            RecorderState.RECORDING -> {
                flushPendingPartialIntoDraft(forceBreakAfter = true)
                recorder.pause()
                if (speechEngine.state.value.status == LiveSpeechStatus.LISTENING) {
                    speechEngine.pause()
                }
            }
            RecorderState.PAUSED -> {
                recorder.resume()
                if (_activeDraft.value.isLiveSttEnabled) {
                    when (speechEngine.state.value.status) {
                        LiveSpeechStatus.PAUSED -> speechEngine.resume()
                        LiveSpeechStatus.IDLE, LiveSpeechStatus.ERROR -> {
                            speechEngine.start(
                                languageCode = speechEngine.state.value.languageCode,
                                startDelayMs = 150L,
                            )
                        }
                        else -> Unit
                    }
                    if (activeRecordingSttJob?.isActive != true) {
                        startActiveRecordingSttCollector()
                    }
                }
            }
            else -> Unit
        }
    }

    fun toggleLiveSttDuringRecording(languageCode: String = "ko") {
        val draft = _activeDraft.value
        val recorderStateValue = recorder.state.value.state
        val sttStatus = speechEngine.state.value.status
        val isSttOn = sttStatus == LiveSpeechStatus.LISTENING || sttStatus == LiveSpeechStatus.PAUSED

        if (recorderStateValue == RecorderState.PAUSED) {
            val nextEnabled = !draft.isLiveSttEnabled
            if (!nextEnabled && isSttOn) {
                flushPendingPartialIntoDraft(forceBreakAfter = true)
                speechEngine.stop()
            }
            _activeDraft.value = _activeDraft.value.copy(isLiveSttEnabled = nextEnabled)
            return
        }

        if (isSttOn) {
            flushPendingPartialIntoDraft(forceBreakAfter = true)
            speechEngine.stop()
            _activeDraft.value = _activeDraft.value.copy(isLiveSttEnabled = false)
        } else {
            forceNextParagraphBreak = true
            val started = speechEngine.start(languageCode = languageCode, startDelayMs = 150L)
            _activeDraft.value = _activeDraft.value.copy(isLiveSttEnabled = started)
            if (started) {
                startActiveRecordingSttCollector()
            }
        }
    }

    fun onQuickNoteChanged(text: String) {
        _activeDraft.value = _activeDraft.value.copy(quickNoteInput = text)
    }

    fun addLiveTimestamp(explicitNote: String? = null) {
        val draft = _activeDraft.value
        val offsetMs = recorder.state.value.elapsedMs
        val noteText = (explicitNote ?: draft.quickNoteInput).trim()
            .takeIf { it.isNotEmpty() }
        val item = SermonTimestampItem(
            id = "ts_${draft.recordingId}_${++idSeq}",
            sermonId = draft.recordingId,
            offsetMs = offsetMs,
            label = formatDurationMs(offsetMs),
            note = noteText ?: "중요 시점",
            isBookmarked = true,
            createdAt = nowEpochMs(),
        )
        _activeDraft.value = draft.copy(
            timestamps = draft.timestamps + item,
            quickNoteInput = "",
        )
    }

    fun removeLiveTimestamp(timestampId: String) {
        val draft = _activeDraft.value
        _activeDraft.value = draft.copy(
            timestamps = draft.timestamps.filterNot { it.id == timestampId },
        )
    }

    fun cancelRecording() {
        activeRecordingSttJob?.cancel()
        activeRecordingSttJob = null
        forceNextParagraphBreak = false
        speechEngine.cancel()
        recorder.cancel()
        _activeDraft.value = ActiveRecordingDraft()
    }

    fun finishAndSaveRecording(
        title: String,
        speaker: String,
        worshipType: WorshipType,
        onSaved: (String) -> Unit,
    ) {
        activeRecordingSttJob?.cancel()
        activeRecordingSttJob = null
        val draft = _activeDraft.value
        val remainingPartial = speechEngine.state.value.partialText.trim()
        val partialOffset = draft.activePartialOffsetMs
        if (speechEngine.state.value.status != LiveSpeechStatus.IDLE) {
            speechEngine.stop()
        }
        val stopped = recorder.stop()
        val capturedTranscript = LiveTranscriptAggregator.formatTimestampedTranscript(
            paragraphs = draft.transcriptParagraphs,
            trailingPartial = remainingPartial,
            trailingOffsetMs = partialOffset ?: stopped.elapsedMs,
        ).takeIf { it.isNotBlank() }
        forceNextParagraphBreak = false
        val now = nowEpochMs()
        val finalTitle = title.trim().ifEmpty { "${worshipType.label} 말씀" }
        val sermonId = draft.recordingId.ifEmpty { "sermon_${now}_${++idSeq}" }
        val sermon = SermonRecordingItem(
            id = sermonId,
            title = finalTitle,
            speaker = speaker.trim().takeIf { it.isNotEmpty() },
            worshipType = worshipType,
            sourceLang = "ko",
            audioPath = stopped.outputPath.orEmpty(),
            durationMs = stopped.elapsedMs,
            recordedAt = if (draft.startedAtEpochMs > 0L) draft.startedAtEpochMs else now,
            transcriptText = capturedTranscript,
            updatedAt = now,
        )
        val timestampsToSave = draft.timestamps.map { it.copy(sermonId = sermonId) }
        _activeDraft.value = ActiveRecordingDraft()

        viewModelScope.launch {
            userRepository.saveSermon(sermon)
            timestampsToSave.forEach { ts ->
                userRepository.saveSermonTimestamp(ts)
            }
            refresh()
            onSaved(sermonId)
        }
    }

    // --- Sermon Detail & Playback (Phase 4.3) ---

    fun openSermonDetail(sermonId: String) {
        openSermonId = sermonId
        viewModelScope.launch {
            _detailUiState.value = SermonDetailUiState.Loading
            runCatching {
                if (cachedBooks.isEmpty()) {
                    cachedBooks = contentRepository.getLocalizedBooks("ko")
                }
                ensureAllLanguageBooksLoaded()
                val detail = userRepository.getSermonDetail(sermonId)
                    ?: error("설교 기록을 찾을 수 없습니다.")
                val speakers = userRepository.getRecentSpeakers()
                val customTypes = userRepository.loadCustomWorshipTypes()
                val mergedTypes = mergeWorshipTypes(customTypes)
                val enriched = detail.copy(
                    passages = detail.passages.map { enrichPassageLabel(it) },
                )
                val suggestions = computeSuggestedPassages(
                    transcript = enriched.sermon.transcriptText.orEmpty(),
                    existingPassages = enriched.passages,
                )
                SermonDetailUiState.Success(
                    detail = enriched,
                    recentSpeakers = speakers,
                    availableWorshipTypes = mergedTypes,
                    suggestedPassages = suggestions,
                    offlineModelInfo = offlineTranscriber.inspectLocalModel(),
                )
            }.onSuccess { success ->
                _detailUiState.value = success
            }.onFailure { err ->
                _detailUiState.value = SermonDetailUiState.Error(
                    err.message?.takeIf { it.isNotBlank() } ?: "설교 상세 정보를 불러오지 못했어요.",
                )
            }
        }
    }

    fun togglePlayPauseDetail() {
        val detail = (_detailUiState.value as? SermonDetailUiState.Success)?.detail ?: return
        val path = detail.sermon.audioPath
        val snap = player.state.value
        if (snap.audioPath == path) {
            if (snap.isPlaying) player.pause() else player.resume()
        } else {
            player.play(path, 0L)
        }
    }

    fun seekDetailTo(positionMs: Long) {
        val detail = (_detailUiState.value as? SermonDetailUiState.Success)?.detail ?: return
        val path = detail.sermon.audioPath
        val snap = player.state.value
        if (snap.audioPath == path) {
            player.seekTo(positionMs)
            if (!snap.isPlaying) player.resume()
        } else {
            player.play(path, positionMs)
        }
    }

    fun skipDetailBy(deltaMs: Long) {
        val snap = player.state.value
        val target = (snap.positionMs + deltaMs).coerceAtLeast(0L)
        seekDetailTo(target)
    }

    fun cyclePlaybackSpeed() {
        val speeds = PLAYBACK_SPEEDS
        val currentIdx = speeds.indexOfFirst { it == player.state.value.speed }.takeIf { it >= 0 } ?: 1
        val next = speeds[(currentIdx + 1) % speeds.size]
        player.setSpeed(next)
    }

    fun stopAudioPlayback() {
        player.stop()
    }

    fun addTimestampAtCurrentPosition(note: String) {
        val state = _detailUiState.value as? SermonDetailUiState.Success ?: return
        val sermonId = state.detail.sermon.id
        val snap = player.state.value
        val offset = if (snap.audioPath == state.detail.sermon.audioPath) snap.positionMs else 0L
        val cleanNote = note.trim().ifEmpty { "중요 시점" }
        val ts = SermonTimestampItem(
            id = "ts_${sermonId}_${nowEpochMs()}_${++idSeq}",
            sermonId = sermonId,
            offsetMs = offset,
            label = formatDurationMs(offset),
            note = cleanNote,
            isBookmarked = true,
            createdAt = nowEpochMs(),
        )
        viewModelScope.launch {
            userRepository.saveSermonTimestamp(ts)
            reloadOpenDetailKeepingPreview("타임스탬프를 추가했어요.")
        }
    }

    fun deleteTimestamp(timestampId: String) {
        viewModelScope.launch {
            userRepository.deleteSermonTimestamp(timestampId)
            reloadOpenDetailKeepingPreview("타임스탬프를 삭제했어요.")
        }
    }

    fun attachPassageToSermon(
        sermonId: String,
        bookId: Int,
        chapterStart: Int,
        verseStart: Int?,
        chapterEnd: Int? = chapterStart,
        verseEnd: Int? = verseStart,
        onDone: () -> Unit = {},
    ) {
        val rawEndChapter = chapterEnd ?: chapterStart
        val isReversed = chapterStart > rawEndChapter ||
            (chapterStart == rawEndChapter && verseStart != null && verseEnd != null && verseStart > verseEnd)
        val normalizedStartChapter = if (isReversed) rawEndChapter else chapterStart
        val normalizedEndChapter = if (isReversed) chapterStart else rawEndChapter
        val normalizedStartVerse = if (isReversed) verseEnd else verseStart
        val normalizedEndVerse = if (isReversed) verseStart else (verseEnd ?: verseStart)
        val storedEndChapter = normalizedEndChapter.takeIf { it != normalizedStartChapter }

        val passage = SermonPassageRef(
            id = "sp_${sermonId}_${bookId}_${normalizedStartChapter}_${normalizedStartVerse ?: 0}_${normalizedEndChapter}_${normalizedEndVerse ?: 0}_${++idSeq}",
            sermonId = sermonId,
            bookId = bookId,
            chapter = normalizedStartChapter,
            verseStart = normalizedStartVerse,
            verseEnd = normalizedEndVerse,
            chapterEnd = storedEndChapter,
        )
        viewModelScope.launch {
            userRepository.addSermonPassage(passage)
            refresh()
            if (openSermonId == sermonId) {
                reloadOpenDetailKeepingPreview("본문 구절을 연결했어요.")
            }
            onDone()
        }
    }

    fun removePassage(passageId: String) {
        viewModelScope.launch {
            userRepository.deleteSermonPassage(passageId)
            refresh()
            reloadOpenDetailKeepingPreview("본문 연결을 해제했어요.")
        }
    }

    fun openInlineScripturePreview(passage: SermonPassageRef) {
        viewModelScope.launch {
            if (cachedBooks.isEmpty()) {
                cachedBooks = contentRepository.getLocalizedBooks("ko")
            }
            val bookName = cachedBooks.firstOrNull { it.bookId == passage.bookId }?.fullName ?: "성경"
            val endChapter = (passage.chapterEnd ?: passage.chapter).coerceAtLeast(passage.chapter)
            val installedTranslations = contentRepository.getTranslations().filter { it.isInstalled }
            val previewPrimaryId = installedTranslations.firstOrNull { it.languageCode == "ko" }?.id
                ?: installedTranslations.firstOrNull()?.id
                ?: "ko_krv_old"
            val previewSecondaryId = installedTranslations.firstOrNull {
                it.id != previewPrimaryId && it.languageCode != "ko"
            }?.id
            val collected = buildList {
                for (ch in passage.chapter..endChapter) {
                    val chapterVerses = contentRepository.getParallelChapter(
                        primaryTranslationId = previewPrimaryId,
                        secondaryTranslationId = previewSecondaryId,
                        bookId = passage.bookId,
                        chapter = ch,
                    )
                    val filtered = chapterVerses.filter { pv ->
                        val afterStart = if (ch == passage.chapter && passage.verseStart != null) {
                            pv.verse >= passage.verseStart
                        } else {
                            true
                        }
                        val beforeEnd = if (ch == endChapter && passage.verseEnd != null) {
                            pv.verse <= passage.verseEnd
                        } else {
                            true
                        }
                        afterStart && beforeEnd
                    }
                    addAll(if (filtered.isNotEmpty() || endChapter != passage.chapter) filtered else chapterVerses)
                }
            }
            val current = _detailUiState.value as? SermonDetailUiState.Success ?: return@launch
            _detailUiState.value = current.copy(
                inlinePreview = InlineScripturePreview(
                    passage = enrichPassageLabel(passage),
                    bookName = bookName,
                    verses = collected,
                ),
            )
        }
    }

    fun dismissInlineScripturePreview() {
        val current = _detailUiState.value as? SermonDetailUiState.Success ?: return
        _detailUiState.value = current.copy(inlinePreview = null)
    }

    fun updateSermonMetadata(title: String, speaker: String, worshipType: WorshipType) {
        val current = _detailUiState.value as? SermonDetailUiState.Success ?: return
        val updated = current.detail.sermon.copy(
            title = title.trim().ifEmpty { current.detail.sermon.title },
            speaker = speaker.trim().takeIf { it.isNotEmpty() },
            worshipType = worshipType,
            updatedAt = nowEpochMs(),
        )
        _detailUiState.value = current.copy(
            detail = current.detail.copy(sermon = updated),
            snackbarMessage = "설교 정보를 저장했어요.",
        )
        viewModelScope.launch {
            userRepository.saveSermon(updated)
            refresh()
        }
    }

    fun updateSermonNotes(applicationNote: String, prayerRequest: String) {
        val current = _detailUiState.value as? SermonDetailUiState.Success ?: return
        val updated = current.detail.sermon.copy(
            applicationNote = applicationNote,
            prayerRequest = prayerRequest,
            updatedAt = nowEpochMs(),
        )
        _detailUiState.value = current.copy(detail = current.detail.copy(sermon = updated))
        viewModelScope.launch {
            userRepository.saveSermon(updated)
        }
    }

    fun deleteOpenSermon(onDeleted: () -> Unit) {
        val current = _detailUiState.value as? SermonDetailUiState.Success ?: return
        val sermon = current.detail.sermon
        detailDictationSyncJob?.cancel()
        detailDictationSyncJob = null
        detailDictationBaseTranscript = null
        speechEngine.cancel()
        if (player.state.value.audioPath == sermon.audioPath) {
            player.stop()
        }
        viewModelScope.launch {
            userRepository.deleteSermon(sermon.id)
            openSermonId = null
            refresh()
            onDeleted()
        }
    }

    // --- Phase 5.3: ₩0 On-Device STT · Summary · Passage Extraction · Translation ---

    fun toggleDetailDictation(languageCode: String = "ko") {
        val current = _detailUiState.value as? SermonDetailUiState.Success ?: return
        val status = speechEngine.state.value.status
        if (status == LiveSpeechStatus.LISTENING || status == LiveSpeechStatus.PAUSED) {
            detailDictationSyncJob?.cancel()
            detailDictationSyncJob = null
            val base = detailDictationBaseTranscript
                ?: current.detail.sermon.transcriptText.orEmpty().trim()
            val captured = speechEngine.stop().trim()
            detailDictationBaseTranscript = null
            if (captured.isNotEmpty()) {
                val combined = listOf(base, captured)
                    .filter { it.isNotEmpty() }
                    .joinToString("\n")
                updateSermonTranscript(combined)
                val after = _detailUiState.value as? SermonDetailUiState.Success ?: return
                _detailUiState.value = after.copy(snackbarMessage = "받아쓴 내용을 전사 원문에 추가했어요.")
            }
        } else {
            detailDictationSyncJob?.cancel()
            val base = current.detail.sermon.transcriptText.orEmpty().trim()
            detailDictationBaseTranscript = base
            val started = speechEngine.start(languageCode)
            if (!started) {
                detailDictationBaseTranscript = null
                return
            }
            var lastCommitted = ""
            detailDictationSyncJob = viewModelScope.launch {
                speechEngine.state.collect { snap ->
                    val committed = snap.committedText.trim()
                    if (committed.isNotEmpty() && committed != lastCommitted) {
                        lastCommitted = committed
                        val baseSnapshot = detailDictationBaseTranscript.orEmpty()
                        val combined = listOf(baseSnapshot, committed)
                            .filter { it.isNotEmpty() }
                            .joinToString("\n")
                        updateSermonTranscript(combined)
                    }
                }
            }
        }
    }

    fun updateSermonTranscript(transcript: String) {
        val current = _detailUiState.value as? SermonDetailUiState.Success ?: return
        val updated = current.detail.sermon.copy(
            transcriptText = transcript,
            updatedAt = nowEpochMs(),
        )
        val suggestions = computeSuggestedPassages(transcript, current.detail.passages)
        _detailUiState.value = current.copy(
            detail = current.detail.copy(sermon = updated),
            suggestedPassages = suggestions,
        )
        viewModelScope.launch {
            userRepository.saveSermon(updated)
        }
    }

    fun acceptSuggestedPassage(suggestion: SuggestedSermonPassage, onDone: () -> Unit = {}) {
        val current = _detailUiState.value as? SermonDetailUiState.Success ?: return
        attachPassageToSermon(
            sermonId = current.detail.sermon.id,
            bookId = suggestion.bookId,
            chapterStart = suggestion.chapterStart,
            verseStart = suggestion.verseStart,
            chapterEnd = suggestion.chapterEnd,
            verseEnd = suggestion.verseEnd,
            onDone = onDone,
        )
    }

    fun showDetailSnackbar(message: String) {
        val current = _detailUiState.value as? SermonDetailUiState.Success ?: return
        _detailUiState.value = current.copy(snackbarMessage = message)
    }

    fun clearDetailSnackbar() {
        val current = _detailUiState.value as? SermonDetailUiState.Success ?: return
        _detailUiState.value = current.copy(snackbarMessage = null)
    }

    fun stopDetailDictationIfActive() {
        if (detailDictationSyncJob == null) return
        val current = _detailUiState.value as? SermonDetailUiState.Success
        detailDictationSyncJob?.cancel()
        detailDictationSyncJob = null
        val base = detailDictationBaseTranscript
            ?: current?.detail?.sermon?.transcriptText.orEmpty().trim()
        val captured = speechEngine.stop().trim()
        detailDictationBaseTranscript = null
        if (current != null && captured.isNotEmpty()) {
            val combined = listOf(base, captured)
                .filter { it.isNotEmpty() }
                .joinToString("\n")
            updateSermonTranscript(combined)
        }
    }

    override fun onCleared() {
        activeRecordingSttJob?.cancel()
        activeRecordingSttJob = null
        detailDictationSyncJob?.cancel()
        detailDictationSyncJob = null
        detailDictationBaseTranscript = null
        speechEngine.cancel()
        player.stop()
        super.onCleared()
    }

    private suspend fun reloadOpenDetailKeepingPreview(snackbar: String? = null) {
        val sermonId = openSermonId ?: return
        val prev = _detailUiState.value as? SermonDetailUiState.Success
        val detail = userRepository.getSermonDetail(sermonId) ?: return
        ensureAllLanguageBooksLoaded()
        val enriched = detail.copy(
            passages = detail.passages.map { enrichPassageLabel(it) },
        )
        val customTypes = userRepository.loadCustomWorshipTypes()
        val mergedTypes = mergeWorshipTypes(customTypes)
        val suggestions = computeSuggestedPassages(enriched.sermon.transcriptText.orEmpty(), enriched.passages)
        _detailUiState.value = SermonDetailUiState.Success(
            detail = enriched,
            recentSpeakers = userRepository.getRecentSpeakers(),
            availableWorshipTypes = mergedTypes,
            inlinePreview = prev?.inlinePreview,
            suggestedPassages = suggestions,
            offlineModelInfo = prev?.offlineModelInfo ?: offlineTranscriber.inspectLocalModel(),
            snackbarMessage = snackbar,
        )
    }

    private suspend fun ensureAllLanguageBooksLoaded() {
        if (cachedAllLanguageBooks.isNotEmpty()) return
        cachedAllLanguageBooks = contentRepository.getLanguages()
            .flatMap { lang -> contentRepository.getLocalizedBooks(lang.code) }
    }

    private fun computeSuggestedPassages(
        transcript: String,
        existingPassages: List<SermonPassageRef>,
    ): List<SuggestedSermonPassage> {
        val bookPool = cachedAllLanguageBooks.ifEmpty { cachedBooks }
        if (transcript.isBlank() || bookPool.isEmpty()) return emptyList()
        val existingKeys = existingPassages.map { p ->
            "${p.bookId}:${p.chapter}:${p.verseStart ?: 0}:${p.chapterEnd ?: p.chapter}:${p.verseEnd ?: 0}"
        }.toSet()
        return SermonIntelligenceEngine.extractSuggestedPassages(transcript, bookPool)
            .filterNot { s ->
                "${s.bookId}:${s.chapterStart}:${s.verseStart ?: 0}:${s.chapterEnd ?: s.chapterStart}:${s.verseEnd ?: 0}" in existingKeys
            }
    }

    private fun mergeWorshipTypes(
        customTypes: List<WorshipType>,
    ): List<WorshipType> = (WorshipType.DEFAULTS + customTypes).distinctBy { it.code }

    private fun enrichPassageLabel(passage: SermonPassageRef): SermonPassageRef {
        val bookName = cachedBooks.firstOrNull { it.bookId == passage.bookId }?.fullName ?: "성경"
        val endChapter = passage.chapterEnd?.takeIf { it != passage.chapter }
        val label = when {
            endChapter != null && passage.verseStart != null && passage.verseEnd != null ->
                "$bookName ${passage.chapter}:${passage.verseStart}~$endChapter:${passage.verseEnd}"
            endChapter != null ->
                "$bookName ${passage.chapter}~${endChapter}장"
            passage.verseStart == null -> "$bookName ${passage.chapter}장"
            passage.verseEnd == null || passage.verseEnd == passage.verseStart ->
                "$bookName ${passage.chapter}:${passage.verseStart}"
            else -> "$bookName ${passage.chapter}:${passage.verseStart}~${passage.verseEnd}"
        }
        return passage.copy(displayLabel = label)
    }

    private fun filterSermons(
        all: List<SermonRecordingItem>,
        worshipType: WorshipType?,
        query: String,
    ): List<SermonRecordingItem> {
        val q = query.trim().lowercase()
        return all.filter { item ->
            val typeOk = worshipType == null || item.worshipType == worshipType
            val queryOk = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.speaker?.lowercase()?.contains(q) == true ||
                item.passages.any { it.displayLabel.lowercase().contains(q) } ||
                item.applicationNote?.lowercase()?.contains(q) == true ||
                item.prayerRequest?.lowercase()?.contains(q) == true
            typeOk && queryOk
        }
    }

    private fun nowEpochMs(): Long = Clock.System.now().toEpochMilliseconds()

    companion object {
        val PLAYBACK_SPEEDS = listOf(0.8f, 1.0f, 1.25f, 1.5f, 2.0f)
    }
}

package com.tsungmn.handadeulbible.ui.screens.hymn

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tsungmn.handadeulbible.domain.UserPreferenceKeys
import com.tsungmn.handadeulbible.domain.hymn.HymnPackCodec
import com.tsungmn.handadeulbible.domain.model.HymnItem
import com.tsungmn.handadeulbible.domain.model.HymnPlaylist
import com.tsungmn.handadeulbible.domain.model.HymnSheetDarkStyle
import com.tsungmn.handadeulbible.domain.model.HymnSleepTimerOption
import com.tsungmn.handadeulbible.domain.model.HymnSortOption
import com.tsungmn.handadeulbible.domain.model.HymnUserItemType
import com.tsungmn.handadeulbible.domain.model.HymnUserRecord
import com.tsungmn.handadeulbible.domain.repository.ContentRepository
import com.tsungmn.handadeulbible.domain.repository.UserRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlin.time.Clock

@Immutable
data class HymnUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val allHymns: List<HymnItem> = emptyList(),
    val currentHymnId: String? = null,
    val favoriteIds: Set<String> = emptySet(),
    val favoriteAddedAt: Map<String, Long> = emptyMap(),
    val recentHymnIds: List<String> = emptyList(),
    val personalItems: List<HymnUserRecord> = emptyList(),
    val playlists: List<HymnPlaylist> = emptyList(),
    val activeQueueIds: List<String> = emptyList(),
    val notesByHymnId: Map<String, String> = emptyMap(),
    val searchQuery: String = "",
    val selectedHundredRange: Int? = null,
    val favoritesSort: HymnSortOption = HymnSortOption.NUMBER,
    val isPlaying: Boolean = false,
    val hasActivePlaybackSession: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = HymnViewModel.DEFAULT_HYMN_DURATION_MS,
    val isShuffleEnabled: Boolean = false,
    val isRepeatEnabled: Boolean = false,
    val isWithLyricsMode: Boolean = true,
    val sleepTimer: HymnSleepTimerOption = HymnSleepTimerOption.OFF,
    val sleepRemainingSeconds: Int = 0,
    val darkSheetStyle: HymnSheetDarkStyle = HymnSheetDarkStyle.DARK_INVERTED,
    val lyricsFontScale: Float = 1.0f,
) {
    val currentHymn: HymnItem?
        get() = allHymns.firstOrNull { it.id == currentHymnId } ?: allHymns.firstOrNull()

    val favoriteHymns: List<HymnItem>
        get() = allHymns
            .filter { it.id in favoriteIds }
            .let { list ->
                when (favoritesSort) {
                    HymnSortOption.TITLE -> list.sortedBy { it.title }
                    HymnSortOption.NUMBER -> list.sortedBy { it.number }
                    HymnSortOption.RECENT_ADDED -> list.sortedByDescending { favoriteAddedAt[it.id] ?: 0L }
                }
            }

    val recentHymns: List<HymnItem>
        get() = recentHymnIds.mapNotNull { id -> allHymns.firstOrNull { it.id == id } }

    fun hymnsInPlaylist(playlistId: String): List<HymnItem> {
        val pl = playlists.firstOrNull { it.id == playlistId } ?: return emptyList()
        return pl.hymnIds.mapNotNull { id -> allHymns.firstOrNull { it.id == id } }
    }

    val activePlaybackQueue: List<HymnItem>
        get() = if (activeQueueIds.isEmpty()) {
            allHymns
        } else {
            val mapped = activeQueueIds.mapNotNull { id -> allHymns.firstOrNull { it.id == id } }
            mapped.ifEmpty { allHymns }
        }

    val filteredHymns: List<HymnItem>
        get() = HymnSearchMatcher.filter(
            hymns = allHymns,
            query = searchQuery,
            hundredRange = selectedHundredRange,
        )

    val filteredFavorites: List<HymnItem>
        get() = HymnSearchMatcher.filter(
            hymns = favoriteHymns,
            query = searchQuery,
            hundredRange = null,
        )

    val sleepRemainingLabel: String?
        get() = if (sleepRemainingSeconds > 0) {
            val m = sleepRemainingSeconds / 60
            val s = sleepRemainingSeconds % 60
            "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
        } else {
            null
        }
}

object HymnSearchMatcher {
    private val CHOSEONG = charArrayOf(
        'ㄱ', 'ㄲ', 'ㄴ', 'ㄷ', 'ㄸ', 'ㄹ', 'ㅁ', 'ㅂ', 'ㅃ',
        'ㅅ', 'ㅆ', 'ㅇ', 'ㅈ', 'ㅉ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ',
    )

    fun filter(
        hymns: List<HymnItem>,
        query: String,
        hundredRange: Int?,
    ): List<HymnItem> {
        val trimmed = query.trim()
        val numberQuery = trimmed.removeSuffix("장").toIntOrNull()
        val lower = trimmed.lowercase()
        val isChoseong = trimmed.isNotEmpty() && trimmed.all { it in CHOSEONG }

        return hymns.filter { hymn ->
            val rangeMatch = when (hundredRange) {
                null -> true
                0 -> hymn.number in 1..99
                else -> hymn.number in hundredRange..(hundredRange + 99)
            }
            if (!rangeMatch) return@filter false
            if (trimmed.isEmpty()) return@filter true
            if (numberQuery != null && hymn.number.toString().startsWith(numberQuery.toString())) {
                return@filter true
            }
            if (hymn.title.lowercase().contains(lower)) return@filter true
            if (hymn.lyrics.lowercase().contains(lower)) return@filter true
            if (hymn.referenceVerse?.lowercase()?.contains(lower) == true) return@filter true
            if (isChoseong) {
                val titleChoseong = extractChoseong(hymn.title)
                if (titleChoseong.contains(trimmed)) return@filter true
            }
            false
        }
    }

    private fun extractChoseong(text: String): String = buildString {
        text.forEach { ch ->
            if (ch in '가'..'힣') {
                val idx = (ch.code - 0xAC00) / 588
                if (idx in CHOSEONG.indices) append(CHOSEONG[idx])
            } else if (!ch.isWhitespace()) {
                append(ch)
            }
        }
    }
}

class HymnViewModel(
    private val contentRepository: ContentRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HymnUiState())
    val uiState: StateFlow<HymnUiState> = _uiState.asStateFlow()

    private var playbackTickerJob: Job? = null

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val hymns = contentRepository.getHymns("ko")
                val userItems = userRepository.getHymnUserItems()
                val savedDarkStyle = userRepository.getPreference(UserPreferenceKeys.HYMN_DARK_SHEET_STYLE)
                    ?.let { raw -> HymnSheetDarkStyle.entries.firstOrNull { it.name == raw } }
                    ?: HymnSheetDarkStyle.DARK_INVERTED

                val favMap = linkedMapOf<String, Long>()
                val recentList = mutableListOf<String>()
                val personal = mutableListOf<HymnUserRecord>()
                val loadedPlaylists = mutableListOf<HymnPlaylist>()
                val notes = linkedMapOf<String, String>()

                userItems.sortedByDescending { it.updatedAt }.forEach { rec ->
                    when (rec.itemType) {
                        HymnUserItemType.FAVORITE.storageKey -> {
                            rec.hymnId?.let { favMap.putIfAbsent(it, rec.updatedAt) }
                        }
                        HymnUserItemType.RECENT.storageKey -> {
                            rec.hymnId?.let { if (it !in recentList) recentList.add(it) }
                        }
                        HymnUserItemType.PERSONAL.storageKey -> personal.add(rec)
                        HymnUserItemType.PLAYLIST.storageKey -> {
                            val name = rec.externalTitle?.trim().orEmpty()
                            if (name.isNotEmpty()) {
                                val ids = rec.personalNote.orEmpty()
                                    .split(",")
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                loadedPlaylists.add(
                                    HymnPlaylist(
                                        id = rec.id,
                                        name = name,
                                        hymnIds = ids,
                                        updatedAt = rec.updatedAt,
                                    ),
                                )
                            }
                        }
                        HymnUserItemType.NOTE.storageKey -> {
                            val hId = rec.hymnId
                            val note = rec.personalNote
                            if (hId != null && !note.isNullOrBlank()) {
                                notes.putIfAbsent(hId, note)
                            }
                        }
                    }
                }

                // 첫 실행 시 대표 곡이 비어 있지 않도록 115장 우선 선택
                val defaultHymnId = recentList.firstOrNull()
                    ?: hymns.firstOrNull { it.number == 115 }?.id
                    ?: hymns.firstOrNull()?.id

                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        allHymns = hymns,
                        currentHymnId = state.currentHymnId ?: defaultHymnId,
                        favoriteIds = favMap.keys,
                        favoriteAddedAt = favMap,
                        recentHymnIds = recentList.take(20),
                        personalItems = personal,
                        playlists = loadedPlaylists,
                        notesByHymnId = notes,
                        darkSheetStyle = savedDarkStyle,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "찬송가 목록을 불러오지 못했어요.",
                    )
                }
            }
        }
    }

    fun selectHymn(hymnId: String, autoPlay: Boolean = false) {
        val exists = _uiState.value.allHymns.any { it.id == hymnId }
        if (!exists) return
        _uiState.update { state ->
            val updatedRecent = (listOf(hymnId) + state.recentHymnIds.filterNot { it == hymnId }).take(20)
            state.copy(
                currentHymnId = hymnId,
                activeQueueIds = emptyList(),
                recentHymnIds = updatedRecent,
                positionMs = 0L,
                isPlaying = if (autoPlay) true else state.isPlaying,
                hasActivePlaybackSession = if (autoPlay) true else state.hasActivePlaybackSession,
            )
        }
        persistRecent(hymnId)
        if (autoPlay) startTicker()
    }

    fun selectHymnFromQueue(
        queueIds: List<String>,
        hymnId: String,
        autoPlay: Boolean = true,
    ) {
        val allHymns = _uiState.value.allHymns
        val exists = allHymns.any { it.id == hymnId }
        if (!exists) return
        val validQueue = queueIds.filter { id -> allHymns.any { it.id == id } }
        _uiState.update { state ->
            val updatedRecent = (listOf(hymnId) + state.recentHymnIds.filterNot { it == hymnId }).take(20)
            state.copy(
                currentHymnId = hymnId,
                activeQueueIds = validQueue,
                recentHymnIds = updatedRecent,
                positionMs = 0L,
                isPlaying = if (autoPlay) true else state.isPlaying,
                hasActivePlaybackSession = if (autoPlay) true else state.hasActivePlaybackSession,
            )
        }
        persistRecent(hymnId)
        if (autoPlay) startTicker()
    }

    fun nextHymn(autoPlay: Boolean = _uiState.value.isPlaying) {
        val state = _uiState.value
        val list = state.activePlaybackQueue
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.id == state.currentHymnId }.coerceAtLeast(0)
        val nextItem = if (state.isShuffleEnabled && list.size > 1) {
            val candidates = list.filterNot { it.id == state.currentHymnId }
            candidates[Random.nextInt(candidates.size)]
        } else {
            list[(currentIdx + 1) % list.size]
        }
        if (state.activeQueueIds.isNotEmpty()) {
            selectHymnFromQueue(state.activeQueueIds, nextItem.id, autoPlay = autoPlay)
        } else {
            selectHymn(nextItem.id, autoPlay = autoPlay)
        }
    }

    fun previousHymn(autoPlay: Boolean = _uiState.value.isPlaying) {
        val state = _uiState.value
        val list = state.activePlaybackQueue
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.id == state.currentHymnId }.coerceAtLeast(0)
        val prevIdx = if (currentIdx - 1 < 0) list.lastIndex else currentIdx - 1
        val prevItem = list[prevIdx]
        if (state.activeQueueIds.isNotEmpty()) {
            selectHymnFromQueue(state.activeQueueIds, prevItem.id, autoPlay = autoPlay)
        } else {
            selectHymn(prevItem.id, autoPlay = autoPlay)
        }
    }

    fun togglePlayPause() {
        val state = _uiState.value
        if (state.currentHymn == null) return
        val nextPlaying = !state.isPlaying
        _uiState.update {
            it.copy(
                isPlaying = nextPlaying,
                hasActivePlaybackSession = true,
            )
        }
        if (nextPlaying) {
            state.currentHymnId?.let { persistRecent(it) }
            startTicker()
        } else {
            playbackTickerJob?.cancel()
        }
    }

    fun playList(hymns: List<HymnItem>, shuffle: Boolean = false) {
        if (hymns.isEmpty()) return
        val queueIds = hymns.map { it.id }
        val first = if (shuffle) hymns[Random.nextInt(hymns.size)] else hymns.first()
        _uiState.update { it.copy(isShuffleEnabled = shuffle) }
        selectHymnFromQueue(queueIds = queueIds, hymnId = first.id, autoPlay = true)
    }

    fun seekTo(positionMs: Long) {
        _uiState.update { state ->
            state.copy(positionMs = positionMs.coerceIn(0L, state.durationMs))
        }
    }

    fun stopPlayback() {
        playbackTickerJob?.cancel()
        _uiState.update {
            it.copy(
                isPlaying = false,
                hasActivePlaybackSession = false,
                positionMs = 0L,
                sleepTimer = HymnSleepTimerOption.OFF,
                sleepRemainingSeconds = 0,
            )
        }
    }

    fun toggleShuffle() {
        _uiState.update { it.copy(isShuffleEnabled = !it.isShuffleEnabled) }
    }

    fun toggleRepeat() {
        _uiState.update { it.copy(isRepeatEnabled = !it.isRepeatEnabled) }
    }

    fun toggleLyricMode() {
        _uiState.update { it.copy(isWithLyricsMode = !it.isWithLyricsMode) }
    }

    fun cycleSleepTimer() {
        val options = HymnSleepTimerOption.entries
        val currentIdx = options.indexOf(_uiState.value.sleepTimer)
        val next = options[(currentIdx + 1) % options.size]
        setSleepTimer(next)
    }

    fun setSleepTimer(option: HymnSleepTimerOption) {
        _uiState.update {
            it.copy(
                sleepTimer = option,
                sleepRemainingSeconds = option.minutes * 60,
            )
        }
    }

    fun toggleFavorite(hymnId: String) {
        val now = nowMs()
        val wasFavorite = hymnId in _uiState.value.favoriteIds
        _uiState.update { state ->
            val nextFavs = state.favoriteIds.toMutableSet()
            val nextTimes = state.favoriteAddedAt.toMutableMap()
            if (wasFavorite) {
                nextFavs.remove(hymnId)
                nextTimes.remove(hymnId)
            } else {
                nextFavs.add(hymnId)
                nextTimes[hymnId] = now
            }
            state.copy(favoriteIds = nextFavs, favoriteAddedAt = nextTimes)
        }
        viewModelScope.launch {
            if (wasFavorite) {
                userRepository.deleteHymnUserItemByTypeAndHymnId(
                    HymnUserItemType.FAVORITE.storageKey,
                    hymnId,
                )
            } else {
                userRepository.upsertHymnUserItem(
                    HymnUserRecord(
                        id = "fav_$hymnId",
                        itemType = HymnUserItemType.FAVORITE.storageKey,
                        hymnId = hymnId,
                        updatedAt = now,
                    ),
                )
            }
        }
    }

    fun removeRecent(hymnId: String) {
        _uiState.update { state ->
            state.copy(recentHymnIds = state.recentHymnIds.filterNot { it == hymnId })
        }
        viewModelScope.launch {
            userRepository.deleteHymnUserItemByTypeAndHymnId(
                HymnUserItemType.RECENT.storageKey,
                hymnId,
            )
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectHundredRange(range: Int?) {
        _uiState.update { state ->
            state.copy(selectedHundredRange = if (state.selectedHundredRange == range) null else range)
        }
    }

    fun setFavoritesSort(sort: HymnSortOption) {
        _uiState.update { it.copy(favoritesSort = sort) }
    }

    fun toggleDarkSheetStyle() {
        val next = if (_uiState.value.darkSheetStyle == HymnSheetDarkStyle.DARK_INVERTED) {
            HymnSheetDarkStyle.WARM_PAPER
        } else {
            HymnSheetDarkStyle.DARK_INVERTED
        }
        _uiState.update { it.copy(darkSheetStyle = next) }
        viewModelScope.launch {
            userRepository.setPreference(UserPreferenceKeys.HYMN_DARK_SHEET_STYLE, next.name, nowMs())
        }
    }

    fun adjustLyricsFontScale(delta: Float) {
        _uiState.update { state ->
            val stepped = ((state.lyricsFontScale + delta) * 20f).roundToInt() / 20f
            state.copy(lyricsFontScale = stepped.coerceIn(0.85f, 1.55f))
        }
    }

    fun savePersonalHymn(title: String, externalUrl: String, personalNote: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val record = HymnUserRecord(
            id = "personal_${nowMs()}_${Random.nextInt(1000, 9999)}",
            itemType = HymnUserItemType.PERSONAL.storageKey,
            externalTitle = cleanTitle,
            externalUrl = externalUrl.trim().takeIf { it.isNotEmpty() },
            personalNote = personalNote.trim().takeIf { it.isNotEmpty() },
            updatedAt = nowMs(),
        )
        _uiState.update { state ->
            state.copy(personalItems = listOf(record) + state.personalItems)
        }
        viewModelScope.launch { userRepository.upsertHymnUserItem(record) }
    }

    fun deletePersonalHymn(id: String) {
        _uiState.update { state ->
            state.copy(personalItems = state.personalItems.filterNot { it.id == id })
        }
        viewModelScope.launch { userRepository.deleteHymnUserItem(id) }
    }

    fun createPlaylist(name: String, initialHymnId: String? = null): String? {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return null
        val now = nowMs()
        val id = "playlist_${now}_${Random.nextInt(1000, 9999)}"
        val initialIds = if (initialHymnId != null) listOf(initialHymnId) else emptyList()
        val playlist = HymnPlaylist(
            id = id,
            name = cleanName,
            hymnIds = initialIds,
            updatedAt = now,
        )
        _uiState.update { state ->
            state.copy(playlists = listOf(playlist) + state.playlists)
        }
        persistPlaylist(playlist)
        return id
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return
        val existing = _uiState.value.playlists.firstOrNull { it.id == playlistId } ?: return
        val updated = existing.copy(name = cleanName, updatedAt = nowMs())
        _uiState.update { state ->
            state.copy(playlists = state.playlists.map { if (it.id == playlistId) updated else it })
        }
        persistPlaylist(updated)
    }

    fun deletePlaylist(playlistId: String) {
        _uiState.update { state ->
            state.copy(playlists = state.playlists.filterNot { it.id == playlistId })
        }
        viewModelScope.launch { userRepository.deleteHymnUserItem(playlistId) }
    }

    fun toggleHymnInPlaylist(playlistId: String, hymnId: String): Boolean {
        val existing = _uiState.value.playlists.firstOrNull { it.id == playlistId } ?: return false
        val willAdd = hymnId !in existing.hymnIds
        val nextIds = if (willAdd) {
            existing.hymnIds + hymnId
        } else {
            existing.hymnIds.filterNot { it == hymnId }
        }
        val updated = existing.copy(hymnIds = nextIds, updatedAt = nowMs())
        _uiState.update { state ->
            state.copy(playlists = state.playlists.map { if (it.id == playlistId) updated else it })
        }
        persistPlaylist(updated)
        return willAdd
    }

    fun removeHymnFromPlaylist(playlistId: String, hymnId: String) {
        val existing = _uiState.value.playlists.firstOrNull { it.id == playlistId } ?: return
        val updated = existing.copy(
            hymnIds = existing.hymnIds.filterNot { it == hymnId },
            updatedAt = nowMs(),
        )
        _uiState.update { state ->
            state.copy(playlists = state.playlists.map { if (it.id == playlistId) updated else it })
        }
        persistPlaylist(updated)
    }

    private fun persistPlaylist(playlist: HymnPlaylist) {
        viewModelScope.launch {
            userRepository.upsertHymnUserItem(
                HymnUserRecord(
                    id = playlist.id,
                    itemType = HymnUserItemType.PLAYLIST.storageKey,
                    externalTitle = playlist.name,
                    personalNote = playlist.hymnIds.joinToString(","),
                    updatedAt = playlist.updatedAt,
                ),
            )
        }
    }

    fun saveHymnNote(hymnId: String, note: String) {
        val trimmed = note.trim()
        _uiState.update { state ->
            val nextNotes = state.notesByHymnId.toMutableMap()
            if (trimmed.isEmpty()) nextNotes.remove(hymnId) else nextNotes[hymnId] = trimmed
            state.copy(notesByHymnId = nextNotes)
        }
        viewModelScope.launch {
            if (trimmed.isEmpty()) {
                userRepository.deleteHymnUserItemByTypeAndHymnId(HymnUserItemType.NOTE.storageKey, hymnId)
            } else {
                userRepository.upsertHymnUserItem(
                    HymnUserRecord(
                        id = "note_$hymnId",
                        itemType = HymnUserItemType.NOTE.storageKey,
                        hymnId = hymnId,
                        personalNote = trimmed,
                        updatedAt = nowMs(),
                    ),
                )
            }
        }
    }

    suspend fun importLocalHymnPackJson(rawJson: String): Result<Int> {
        return HymnPackCodec.decode(rawJson).mapCatching { payload ->
            val items = payload.hymns.map { it.toHymnItem() }
            contentRepository.importHymnPack(items)
            val refreshed = contentRepository.getHymns("ko")
            _uiState.update { state ->
                state.copy(
                    allHymns = refreshed,
                    currentHymnId = state.currentHymnId ?: refreshed.firstOrNull()?.id,
                )
            }
            items.size
        }
    }

    private fun persistRecent(hymnId: String) {
        val now = nowMs()
        viewModelScope.launch {
            userRepository.upsertHymnUserItem(
                HymnUserRecord(
                    id = "recent_$hymnId",
                    itemType = HymnUserItemType.RECENT.storageKey,
                    hymnId = hymnId,
                    updatedAt = now,
                ),
            )
        }
    }

    private fun startTicker() {
        playbackTickerJob?.cancel()
        playbackTickerJob = viewModelScope.launch {
            while (_uiState.value.isPlaying) {
                delay(1_000L)
                val state = _uiState.value
                if (!state.isPlaying) break
                val nextSleep = if (state.sleepRemainingSeconds > 0) {
                    state.sleepRemainingSeconds - 1
                } else {
                    0
                }
                if (state.sleepTimer != HymnSleepTimerOption.OFF && nextSleep == 0) {
                    _uiState.update {
                        it.copy(
                            isPlaying = false,
                            sleepTimer = HymnSleepTimerOption.OFF,
                            sleepRemainingSeconds = 0,
                        )
                    }
                    break
                }
                val nextPos = state.positionMs + 1_000L
                if (nextPos >= state.durationMs) {
                    if (state.isRepeatEnabled) {
                        _uiState.update { it.copy(positionMs = 0L, sleepRemainingSeconds = nextSleep) }
                    } else {
                        _uiState.update { it.copy(sleepRemainingSeconds = nextSleep) }
                        nextHymn(autoPlay = true)
                    }
                } else {
                    _uiState.update { it.copy(positionMs = nextPos, sleepRemainingSeconds = nextSleep) }
                }
            }
        }
    }

    override fun onCleared() {
        playbackTickerJob?.cancel()
        super.onCleared()
    }

    private fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()

    companion object {
        const val DEFAULT_HYMN_DURATION_MS = 180_000L
    }
}

fun formatHymnTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "${min.toString().padStart(2, '0')}:${sec.toString().padStart(2, '0')}"
}

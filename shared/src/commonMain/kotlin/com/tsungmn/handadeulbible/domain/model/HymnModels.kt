package com.tsungmn.handadeulbible.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class HymnItem(
    val id: String,
    val number: Int,
    val languageCode: String,
    val title: String,
    val referenceVerse: String? = null,
    val lyrics: String = "",
    val isPublicDomain: Boolean = true,
    val melodyUrl: String? = null,
    val vocalUrl: String? = null,
) {
    val hasPlayableAudio: Boolean
        get() = !melodyUrl.isNullOrBlank() || !vocalUrl.isNullOrBlank()

    val hasBothAudioModes: Boolean
        get() = !melodyUrl.isNullOrBlank() && !vocalUrl.isNullOrBlank()

    val formattedNumber: String
        get() = "${number}장"
}

enum class HymnUserItemType(val storageKey: String) {
    FAVORITE("FAVORITE"),
    RECENT("RECENT"),
    PERSONAL("PERSONAL"),
    NOTE("NOTE"),
    PLAYLIST("PLAYLIST"),
}

@Immutable
data class HymnPlaylist(
    val id: String,
    val name: String,
    val hymnIds: List<String>,
    val updatedAt: Long = 0L,
)

@Immutable
data class HymnUserRecord(
    val id: String,
    val itemType: String,
    val hymnId: String? = null,
    val externalTitle: String? = null,
    val externalUrl: String? = null,
    val personalNote: String? = null,
    val updatedAt: Long = 0L,
)

enum class HymnSortOption(val label: String) {
    TITLE("제목"),
    NUMBER("번호"),
    RECENT_ADDED("최근 추가됨"),
}

enum class HymnSheetDarkStyle(val label: String) {
    DARK_INVERTED("다크 악보"),
    WARM_PAPER("종이 악보"),
}

enum class HymnSleepTimerOption(val label: String, val minutes: Int) {
    OFF("끄기", 0),
    MIN_15("15분", 15),
    MIN_30("30분", 30),
    MIN_60("60분", 60),
}

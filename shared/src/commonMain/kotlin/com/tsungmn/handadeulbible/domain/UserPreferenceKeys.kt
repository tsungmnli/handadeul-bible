package com.tsungmn.handadeulbible.domain

import com.tsungmn.handadeulbible.domain.model.WorshipType
import com.tsungmn.handadeulbible.domain.repository.UserRepository

object UserPreferenceKeys {
    const val THEME_MODE = "theme_mode"
    const val WORSHIP_MODE = "worship_mode"
    const val BASE_SCRIPTURE_SCALE = "base_scripture_scale"
    const val UI_LANGUAGE_CODE = "ui_language_code"
    const val COPY_USE_SHORT_BOOK_NAME = "copy_use_short_book_name"
    const val COPY_INCLUDE_VERSE_NUMBERS = "copy_include_verse_numbers"
    const val COPY_INCLUDE_SECONDARY_TRANSLATION = "copy_include_secondary_translation"
    const val COPY_REFERENCE_POSITION = "copy_reference_position"
    const val CUSTOM_WORSHIP_TYPES = "custom_worship_types"
    const val HYMN_DARK_SHEET_STYLE = "hymn_dark_sheet_style"
    const val CLOUD_SYNC_PROVIDER = "cloud_sync_provider"
    const val CLOUD_SYNC_EMAIL = "cloud_sync_email"
    const val CLOUD_SYNC_DISPLAY_NAME = "cloud_sync_display_name"
    const val CLOUD_SYNC_SIGNED_IN_AT = "cloud_sync_signed_in_at"
    const val CLOUD_SYNC_AUTO_ENABLED = "cloud_sync_auto_enabled"
    const val CLOUD_SYNC_LAST_AT = "cloud_sync_last_at"
}

suspend fun UserRepository.loadCustomWorshipTypes(): List<WorshipType> {
    val raw = getPreference(UserPreferenceKeys.CUSTOM_WORSHIP_TYPES).orEmpty()
    if (raw.isBlank()) return emptyList()
    val defaultCodes = WorshipType.DEFAULTS.map { it.code }.toSet()
    val defaultLabels = WorshipType.DEFAULTS.map { it.label }.toSet()
    return raw.split('\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() && it !in defaultCodes && it !in defaultLabels }
        .distinct()
        .map { WorshipType.custom(it) }
}

suspend fun UserRepository.saveCustomWorshipTypes(
    types: List<WorshipType>,
    updatedAtEpochMs: Long,
) {
    val defaultCodes = WorshipType.DEFAULTS.map { it.code }.toSet()
    val defaultLabels = WorshipType.DEFAULTS.map { it.label }.toSet()
    val encoded = types
        .filter { !it.isDefault }
        .map { it.label.trim() }
        .filter { it.isNotEmpty() && it !in defaultCodes && it !in defaultLabels }
        .distinct()
        .joinToString("\n")
    setPreference(UserPreferenceKeys.CUSTOM_WORSHIP_TYPES, encoded, updatedAtEpochMs)
}

suspend fun UserRepository.loadCopyFormatSettings(): BibleCopyFormatSettings {
    val useShort = getPreference(UserPreferenceKeys.COPY_USE_SHORT_BOOK_NAME)?.toBooleanStrictOrNull() ?: false
    val includeNumbers = getPreference(UserPreferenceKeys.COPY_INCLUDE_VERSE_NUMBERS)?.toBooleanStrictOrNull() ?: true
    val includeSecondary =
        getPreference(UserPreferenceKeys.COPY_INCLUDE_SECONDARY_TRANSLATION)?.toBooleanStrictOrNull() ?: true
    val positionRaw = getPreference(UserPreferenceKeys.COPY_REFERENCE_POSITION)
    val position = CopyReferencePosition.entries.firstOrNull { it.name == positionRaw }
        ?: CopyReferencePosition.TOP
    return BibleCopyFormatSettings(
        useShortBookName = useShort,
        includeVerseNumbers = includeNumbers,
        includeSecondaryTranslation = includeSecondary,
        referencePosition = position,
    )
}

suspend fun UserRepository.saveCopyFormatSettings(
    settings: BibleCopyFormatSettings,
    updatedAtEpochMs: Long,
) {
    setPreference(UserPreferenceKeys.COPY_USE_SHORT_BOOK_NAME, settings.useShortBookName.toString(), updatedAtEpochMs)
    setPreference(
        UserPreferenceKeys.COPY_INCLUDE_VERSE_NUMBERS,
        settings.includeVerseNumbers.toString(),
        updatedAtEpochMs,
    )
    setPreference(
        UserPreferenceKeys.COPY_INCLUDE_SECONDARY_TRANSLATION,
        settings.includeSecondaryTranslation.toString(),
        updatedAtEpochMs,
    )
    setPreference(
        UserPreferenceKeys.COPY_REFERENCE_POSITION,
        settings.referencePosition.name,
        updatedAtEpochMs,
    )
}

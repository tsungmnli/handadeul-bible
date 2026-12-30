package com.tsungmn.handadeulbible.domain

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

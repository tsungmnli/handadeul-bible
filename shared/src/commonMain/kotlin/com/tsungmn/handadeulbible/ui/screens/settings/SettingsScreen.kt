package com.tsungmn.handadeulbible.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.domain.BibleCopyFormatSettings
import com.tsungmn.handadeulbible.domain.BibleCopyFormatter
import com.tsungmn.handadeulbible.domain.CopyReferencePosition
import com.tsungmn.handadeulbible.domain.CopyVerseEntry
import com.tsungmn.handadeulbible.domain.model.LanguageInfo
import com.tsungmn.handadeulbible.domain.model.TranslationInfo
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.LongCheckboxItem
import com.tsungmn.handadeulbible.ui.components.ReadingPlanCard
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.navigation.HandadeulThemeMode
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme

/**
 * 한다들성경 환경설정 화면 (Phase 2.5)
 * - 예배 모드 · 화면 테마 · 기본 말씀 글자 크기
 * - 커스텀 성경 구절 복사 포맷 + 실시간 미리보기
 * - UI 표시 언어 및 오프라인 역본 언어팩 목록
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    currentThemeMode: HandadeulThemeMode,
    isWorshipMode: Boolean,
    baseScriptureScale: Float,
    uiLanguageCode: String,
    copyFormatSettings: BibleCopyFormatSettings,
    availableLanguages: List<LanguageInfo>,
    availableTranslations: List<TranslationInfo>,
    onSelectThemeMode: (HandadeulThemeMode) -> Unit,
    onToggleWorshipMode: () -> Unit,
    onSelectBaseScriptureScale: (Float) -> Unit,
    onSelectUiLanguage: (String) -> Unit,
    onUpdateCopyFormat: (BibleCopyFormatSettings) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    val fontScaleOptions = remember {
        listOf(
            "작게" to 0.9f,
            "보통" to 1.0f,
            "크게" to 1.15f,
            "아주 크게" to 1.3f,
        )
    }

    val previewText = remember(copyFormatSettings) {
        BibleCopyFormatter.format(
            bookFullName = "창세기",
            bookShortName = "창",
            chapter = 1,
            entries = listOf(
                CopyVerseEntry(
                    verseNumber = 1,
                    primaryText = "태초에 하나님이 천지를 창조하시니라",
                    secondaryText = "Эхэнд Бурхан тэнгэр ба газрыг бүтээжээ.",
                ),
                CopyVerseEntry(
                    verseNumber = 2,
                    primaryText = "땅이 혼돈하고 공허하며 흑암이 깊음 위에 있고 하나님의 영은 수면 위에 운행하시니라",
                    secondaryText = null,
                ),
            ),
            settings = copyFormatSettings,
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .navigationBarsPadding(),
    ) {
        HandadeulTopBar(
            title = "환경설정",
            onNavigateBack = onNavigateBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .horizontalSafeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = HandadeulSpacing.screenHorizontal,
                    end = HandadeulSpacing.screenHorizontal,
                    top = HandadeulSpacing.md,
                    bottom = HandadeulSpacing.xl,
                ),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg),
        ) {
            // 1. 예배 및 화면 표시
            SettingsSection(title = "예배 및 화면 표시") {
                ReadingPlanCard(
                    title = "예배 모드",
                    subtitle = "다크 톤 전환 및 성경 본문 글자 1단계 확대",
                    selected = isWorshipMode,
                    onClick = onToggleWorshipMode,
                )

                Text(
                    text = "화면 테마",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = HandadeulSpacing.xs),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    ClipChip(
                        text = "시스템",
                        selected = currentThemeMode == HandadeulThemeMode.SYSTEM,
                        onClick = { onSelectThemeMode(HandadeulThemeMode.SYSTEM) },
                    )
                    ClipChip(
                        text = "라이트",
                        selected = currentThemeMode == HandadeulThemeMode.LIGHT,
                        onClick = { onSelectThemeMode(HandadeulThemeMode.LIGHT) },
                    )
                    ClipChip(
                        text = "다크",
                        selected = currentThemeMode == HandadeulThemeMode.DARK,
                        onClick = { onSelectThemeMode(HandadeulThemeMode.DARK) },
                    )
                }

                Text(
                    text = "기본 말씀 글자 크기",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = HandadeulSpacing.xs),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    fontScaleOptions.forEach { (label, scale) ->
                        ClipChip(
                            text = label,
                            selected = baseScriptureScale == scale,
                            onClick = { onSelectBaseScriptureScale(scale) },
                        )
                    }
                }
            }

            HorizontalDivider(thickness = HandadeulBorders.defaultWidth, color = extendedColors.divider)

            // 2. 구절 복사 포맷
            SettingsSection(title = "구절 복사 포맷") {
                Text(
                    text = "책 이름 표기",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    ClipChip(
                        text = "전체 (창세기)",
                        selected = !copyFormatSettings.useShortBookName,
                        onClick = {
                            onUpdateCopyFormat(copyFormatSettings.copy(useShortBookName = false))
                        },
                    )
                    ClipChip(
                        text = "약어 (창)",
                        selected = copyFormatSettings.useShortBookName,
                        onClick = {
                            onUpdateCopyFormat(copyFormatSettings.copy(useShortBookName = true))
                        },
                    )
                }

                Text(
                    text = "장·절 출처 위치",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = HandadeulSpacing.xs),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    ClipChip(
                        text = "상단",
                        selected = copyFormatSettings.referencePosition == CopyReferencePosition.TOP,
                        onClick = {
                            onUpdateCopyFormat(
                                copyFormatSettings.copy(referencePosition = CopyReferencePosition.TOP),
                            )
                        },
                    )
                    ClipChip(
                        text = "하단",
                        selected = copyFormatSettings.referencePosition == CopyReferencePosition.BOTTOM,
                        onClick = {
                            onUpdateCopyFormat(
                                copyFormatSettings.copy(referencePosition = CopyReferencePosition.BOTTOM),
                            )
                        },
                    )
                    ClipChip(
                        text = "생략",
                        selected = copyFormatSettings.referencePosition == CopyReferencePosition.NONE,
                        onClick = {
                            onUpdateCopyFormat(
                                copyFormatSettings.copy(referencePosition = CopyReferencePosition.NONE),
                            )
                        },
                    )
                }

                LongCheckboxItem(
                    text = "절 번호 포함",
                    checked = copyFormatSettings.includeVerseNumbers,
                    onCheckedChange = { checked ->
                        onUpdateCopyFormat(copyFormatSettings.copy(includeVerseNumbers = checked))
                    },
                )
                LongCheckboxItem(
                    text = "2차 병렬 역본 함께 복사",
                    checked = copyFormatSettings.includeSecondaryTranslation,
                    onCheckedChange = { checked ->
                        onUpdateCopyFormat(copyFormatSettings.copy(includeSecondaryTranslation = checked))
                    },
                )

                // 실시간 복사 미리보기
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(HandadeulRadii.md),
                    color = colorScheme.surface,
                    border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                ) {
                    Column(
                        modifier = Modifier.padding(HandadeulSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    ) {
                        Text(
                            text = "복사 미리보기",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.primary,
                        )
                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurface,
                        )
                    }
                }
            }

            HorizontalDivider(thickness = HandadeulBorders.defaultWidth, color = extendedColors.divider)

            // 3. 언어 및 오프라인 역본 언어팩
            SettingsSection(title = "언어 및 오프라인 역본") {
                Text(
                    text = "앱 표시 언어",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    availableLanguages.forEach { lang ->
                        ClipChip(
                            text = lang.nativeName,
                            selected = uiLanguageCode == lang.code,
                            onClick = { onSelectUiLanguage(lang.code) },
                        )
                    }
                }

                Text(
                    text = "설치된 역본 언어팩",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = HandadeulSpacing.xs),
                )
                Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                    availableLanguages.forEach { lang ->
                        val items = availableTranslations.filter { it.languageCode == lang.code }
                        if (items.isNotEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(HandadeulRadii.md),
                                color = colorScheme.surface,
                                border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                                tonalElevation = HandadeulElevation.flat,
                                shadowElevation = HandadeulElevation.flat,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(HandadeulSpacing.md),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                                    ) {
                                        Text(
                                            text = lang.nativeName,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = colorScheme.onSurface,
                                        )
                                        Text(
                                            text = items.joinToString(" · ") { it.name },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = extendedColors.textMuted,
                                        )
                                    }
                                    Surface(
                                        shape = HandadeulRadii.Chip,
                                        color = colorScheme.primaryContainer,
                                        tonalElevation = HandadeulElevation.flat,
                                        shadowElevation = HandadeulElevation.flat,
                                        modifier = Modifier.padding(start = HandadeulSpacing.sm),
                                    ) {
                                        Text(
                                            text = "${items.size}종",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(
                                                horizontal = HandadeulSpacing.sm,
                                                vertical = HandadeulSpacing.xxs,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        content()
    }
}

@Preview
@Composable
private fun SettingsScreenLightPreview() {
    HandadeulTheme(darkTheme = false) {
        SettingsScreen(
            currentThemeMode = HandadeulThemeMode.SYSTEM,
            isWorshipMode = false,
            baseScriptureScale = 1.0f,
            uiLanguageCode = "ko",
            copyFormatSettings = BibleCopyFormatSettings(),
            availableLanguages = sampleLanguages(),
            availableTranslations = sampleTranslations(),
            onSelectThemeMode = {},
            onToggleWorshipMode = {},
            onSelectBaseScriptureScale = {},
            onSelectUiLanguage = {},
            onUpdateCopyFormat = {},
            onNavigateBack = {},
        )
    }
}

@Preview
@Composable
private fun SettingsScreenDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        SettingsScreen(
            currentThemeMode = HandadeulThemeMode.DARK,
            isWorshipMode = true,
            baseScriptureScale = 1.15f,
            uiLanguageCode = "ko",
            copyFormatSettings = BibleCopyFormatSettings(
                useShortBookName = true,
                referencePosition = CopyReferencePosition.BOTTOM,
            ),
            availableLanguages = sampleLanguages(),
            availableTranslations = sampleTranslations(),
            onSelectThemeMode = {},
            onToggleWorshipMode = {},
            onSelectBaseScriptureScale = {},
            onSelectUiLanguage = {},
            onUpdateCopyFormat = {},
            onNavigateBack = {},
        )
    }
}

private fun sampleLanguages() = listOf(
    LanguageInfo("ko", "한국어", "HANGUL", "CHOSEONG", false, "noto_serif_kr"),
    LanguageInfo("mn", "Монгол хэл", "CYRILLIC", "ALPHABET", false, "noto_serif"),
    LanguageInfo("en", "English", "LATIN", "ALPHABET", false, "noto_serif"),
    LanguageInfo("zh-Hans", "简体中文", "HAN", "PINYIN", false, "noto_serif_sc"),
)

private fun sampleTranslations() = listOf(
    TranslationInfo("ko_krv", "ko", "개역개정", "개역", true, 1),
    TranslationInfo("ko_rnksv", "ko", "새번역", "새번", true, 1),
    TranslationInfo("mn_mbs", "mn", "Ариун Библи (MBS)", "MBS", true, 1),
    TranslationInfo("en_web", "en", "World English Bible", "WEB", true, 1),
    TranslationInfo("zh_cuv_s", "zh-Hans", "和合本 (简体)", "CUV", true, 1),
)

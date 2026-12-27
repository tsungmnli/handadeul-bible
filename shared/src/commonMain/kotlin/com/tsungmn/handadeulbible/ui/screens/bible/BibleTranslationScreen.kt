package com.tsungmn.handadeulbible.ui.screens.bible

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.domain.model.TranslationInfo
import com.tsungmn.handadeulbible.ui.components.BibleTranslationOptionButton
import com.tsungmn.handadeulbible.ui.components.BibleTranslationOrder
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulButton
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_close
import org.jetbrains.compose.resources.painterResource

private enum class TranslationSlot {
    Primary,
    Secondary,
}

private val PREFERRED_LANGUAGE_ORDER = listOf("ko", "mn", "en", "zh-Hans", "zh-Hant")

/**
 * 성경 역본 / 병렬 언어 선택 전용 전체 페이지 (한다들성경.fig `성경 - 언어 선택` + 다중 역본 UX 개선)
 * - 같은 언어 내 복수 역본(예: 개역개정 + 새번역)을 언어 섹션별로 그룹핑해 제공
 * - 상단 `1차 기본` / `2차 병렬` 슬롯 요약 카드에서 변경할 슬롯 선택, 1탭 순서 바꾸기, 2차 해제 지원
 * - 언어 필터 칩으로 N개 언어 확장 시에도 빠르게 이동 가능
 * - 하단 고정 CTA 컨테이너에 `navigationBarsPadding()` 적용하여 시스템 내비게이션 바 가림 방지
 */
@Composable
fun BibleTranslationScreen(
    translations: List<TranslationInfo>,
    primaryId: String,
    secondaryId: String?,
    onSelectPrimary: (String) -> Unit,
    onSelectSecondary: (String?) -> Unit,
    onSwapTranslations: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeSlot by remember { mutableStateOf(TranslationSlot.Secondary) }
    var selectedLanguageFilter by remember { mutableStateOf<String?>(null) }

    val orderedLanguageCodes = remember(translations) {
        val present = translations.map { it.languageCode }.distinct()
        val preferred = PREFERRED_LANGUAGE_ORDER.filter { it in present }
        val extras = present.filterNot { it in PREFERRED_LANGUAGE_ORDER }.sorted()
        preferred + extras
    }

    val groupedTranslations = remember(translations, orderedLanguageCodes, selectedLanguageFilter) {
        val codesToShow = if (selectedLanguageFilter == null) {
            orderedLanguageCodes
        } else {
            orderedLanguageCodes.filter { it == selectedLanguageFilter }
        }
        codesToShow.mapNotNull { code ->
            val group = translations.filter { it.languageCode == code }
            if (group.isEmpty()) null else code to group
        }
    }

    val primaryTranslation = remember(translations, primaryId) {
        translations.firstOrNull { it.id == primaryId }
    }
    val secondaryTranslation = remember(translations, secondaryId) {
        secondaryId?.let { id -> translations.firstOrNull { it.id == id } }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        HandadeulTopBar(
            title = "성경 역본 선택",
            onNavigateBack = onNavigateBack,
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                horizontal = HandadeulSpacing.screenHorizontal,
                vertical = HandadeulSpacing.md,
            ),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
        ) {
            item(key = "subtitle") {
                Text(
                    text = "읽고 싶은 역본을 최대 2개까지 선택할 수 있어요. 같은 언어의 다른 역본도 병렬로 비교할 수 있어요.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = HandadeulTheme.colors.textMuted,
                )
            }

            item(key = "active_slots_card") {
                ActiveTranslationSlotsCard(
                    primaryTranslation = primaryTranslation,
                    secondaryTranslation = secondaryTranslation,
                    activeSlot = activeSlot,
                    onSelectSlot = { activeSlot = it },
                    onSwapTranslations = onSwapTranslations,
                    onClearSecondary = { onSelectSecondary(null) },
                )
            }

            if (orderedLanguageCodes.size > 1) {
                item(key = "language_filter_chips") {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    ) {
                        item(key = "filter_all") {
                            ClipChip(
                                text = "전체",
                                selected = selectedLanguageFilter == null,
                                onClick = { selectedLanguageFilter = null },
                            )
                        }
                        items(orderedLanguageCodes, key = { "filter_$it" }) { code ->
                            ClipChip(
                                text = languageChipLabel(code),
                                selected = selectedLanguageFilter == code,
                                onClick = { selectedLanguageFilter = code },
                            )
                        }
                    }
                }
            }

            items(groupedTranslations, key = { "section_${it.first}" }) { (langCode, groupItems) ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = HandadeulSpacing.xs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = languageSectionHeader(langCode),
                            style = MaterialTheme.typography.labelLarge,
                            color = HandadeulTheme.colors.textMuted,
                        )
                        Text(
                            text = "${groupItems.size}개 역본",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HandadeulTheme.colors.textMuted,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                        groupItems.forEach { tr ->
                            val order = when (tr.id) {
                                primaryId -> BibleTranslationOrder.Primary
                                secondaryId -> BibleTranslationOrder.Secondary
                                else -> BibleTranslationOrder.None
                            }
                            BibleTranslationOptionButton(
                                name = tr.name,
                                languageLabel = "${tr.abbreviation} · ${if (tr.isBundled) "기본 포함" else "오프라인 팩"}",
                                order = order,
                                onClick = {
                                    when (activeSlot) {
                                        TranslationSlot.Primary -> onSelectPrimary(tr.id)
                                        TranslationSlot.Secondary -> when (tr.id) {
                                            primaryId -> activeSlot = TranslationSlot.Primary
                                            secondaryId -> onSelectSecondary(null)
                                            else -> onSelectSecondary(tr.id)
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = HandadeulBorders.defaultWidth,
            color = HandadeulTheme.colors.divider,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding()
                .padding(
                    horizontal = HandadeulSpacing.screenHorizontal,
                    vertical = HandadeulSpacing.md,
                ),
        ) {
            HandadeulButton(
                text = "완료",
                onClick = onNavigateBack,
                variant = HandadeulButtonVariant.Confirm,
            )
        }
    }
}

@Composable
private fun ActiveTranslationSlotsCard(
    primaryTranslation: TranslationInfo?,
    secondaryTranslation: TranslationInfo?,
    activeSlot: TranslationSlot,
    onSelectSlot: (TranslationSlot) -> Unit,
    onSwapTranslations: () -> Unit,
    onClearSecondary: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HandadeulRadii.lg),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            HandadeulBorders.defaultWidth,
            MaterialTheme.colorScheme.outlineVariant,
        ),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HandadeulSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "현재 선택된 역본",
                    style = MaterialTheme.typography.labelLarge,
                    color = HandadeulTheme.colors.textMuted,
                )
                if (secondaryTranslation != null) {
                    Surface(
                        onClick = onSwapTranslations,
                        shape = HandadeulRadii.Chip,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                        modifier = Modifier.defaultMinSize(minHeight = HandadeulSizes.homeCompactPillHeight),
                    ) {
                        Box(
                            modifier = Modifier.padding(
                                horizontal = HandadeulSpacing.md,
                                vertical = HandadeulSpacing.xs,
                            ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "순서 바꾸기",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                TranslationSlotTile(
                    slotNumber = "1",
                    slotLabel = "1차 기본",
                    translationName = primaryTranslation?.name ?: "미선택",
                    languageText = primaryTranslation?.let { languageChipLabel(it.languageCode) } ?: "",
                    isActiveTarget = activeSlot == TranslationSlot.Primary,
                    onClick = { onSelectSlot(TranslationSlot.Primary) },
                    onClear = null,
                    modifier = Modifier.weight(1f),
                )
                TranslationSlotTile(
                    slotNumber = "2",
                    slotLabel = "2차 병렬",
                    translationName = secondaryTranslation?.name ?: "선택 안 함",
                    languageText = secondaryTranslation?.let { languageChipLabel(it.languageCode) } ?: "추가 가능",
                    isActiveTarget = activeSlot == TranslationSlot.Secondary,
                    onClick = { onSelectSlot(TranslationSlot.Secondary) },
                    onClear = if (secondaryTranslation != null) onClearSecondary else null,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = when (activeSlot) {
                    TranslationSlot.Primary -> "아래 목록에서 1차(기본) 역본을 선택하세요."
                    TranslationSlot.Secondary -> "아래 목록에서 2차(병렬) 역본을 선택하세요. 선택한 2차 역본을 다시 탭하면 해제돼요."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun TranslationSlotTile(
    slotNumber: String,
    slotLabel: String,
    translationName: String,
    languageText: String,
    isActiveTarget: Boolean,
    onClick: () -> Unit,
    onClear: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    Surface(
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = HandadeulSizes.readingPlanCardMinHeight)
            .semantics { this.selected = isActiveTarget },
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = if (isActiveTarget) extendedColors.selectedSurface else extendedColors.surfaceSubtle,
        border = if (isActiveTarget) {
            BorderStroke(HandadeulBorders.selectedWidth, colorScheme.primary)
        } else {
            BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant)
        },
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HandadeulSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(HandadeulSizes.selectionBadgeSize)
                            .clip(CircleShape)
                            .background(
                                if (isActiveTarget) colorScheme.primary else colorScheme.surfaceVariant,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = slotNumber,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isActiveTarget) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = slotLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActiveTarget) colorScheme.primary else extendedColors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (onClear != null) {
                    Surface(
                        onClick = onClear,
                        shape = CircleShape,
                        color = colorScheme.surface,
                        contentColor = extendedColors.textMuted,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                    ) {
                        Box(
                            modifier = Modifier.padding(HandadeulSpacing.xxs),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_close),
                                contentDescription = "2차 역본 해제",
                                modifier = Modifier.size(HandadeulSizes.iconInline),
                                tint = extendedColors.textMuted,
                            )
                        }
                    }
                }
            }

            Text(
                text = translationName,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = languageText,
                style = MaterialTheme.typography.bodyMedium,
                color = extendedColors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun languageChipLabel(code: String): String = when (code) {
    "ko" -> "한국어"
    "mn" -> "Монгол хэл"
    "en" -> "English"
    "zh-Hans" -> "简体中文"
    "zh-Hant" -> "繁體中文"
    else -> code.uppercase()
}

private fun languageSectionHeader(code: String): String = when (code) {
    "ko" -> "한국어"
    "mn" -> "몽골어 · Монгол хэл"
    "en" -> "영어 · English"
    "zh-Hans" -> "중국어 간체 · 简体中文"
    "zh-Hant" -> "중국어 번체 · 繁體中文"
    else -> code.uppercase()
}

private fun previewTranslations(): List<TranslationInfo> = listOf(
    TranslationInfo("ko_krv", "ko", "개역개정", "개역", true, 1),
    TranslationInfo("ko_krv_old", "ko", "개역한글", "한글", true, 1),
    TranslationInfo("ko_rnksv", "ko", "새번역", "새번", true, 1),
    TranslationInfo("mn_mbs", "mn", "Ариун Библи (MBS)", "MBS", true, 1),
    TranslationInfo("mn_2004", "mn", "Ариун Библи (2004)", "2004", true, 1),
    TranslationInfo("en_web", "en", "World English Bible", "WEB", true, 1),
    TranslationInfo("en_kjv", "en", "King James Version", "KJV", true, 1),
    TranslationInfo("en_asv", "en", "American Standard Version", "ASV", false, 1),
    TranslationInfo("zh_cuv_s", "zh-Hans", "和合本 (简体)", "CUV", true, 1),
    TranslationInfo("zh_cuv_p", "zh-Hans", "和合本 (拼音)", "CUV-P", false, 1),
)

@Preview
@Composable
private fun BibleTranslationScreenLightPreview() {
    HandadeulTheme(darkTheme = false) {
        BibleTranslationScreen(
            translations = previewTranslations(),
            primaryId = "ko_krv",
            secondaryId = "ko_rnksv",
            onSelectPrimary = {},
            onSelectSecondary = {},
            onSwapTranslations = {},
            onNavigateBack = {},
        )
    }
}

@Preview
@Composable
private fun BibleTranslationScreenDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        BibleTranslationScreen(
            translations = previewTranslations(),
            primaryId = "ko_krv",
            secondaryId = "mn_mbs",
            onSelectPrimary = {},
            onSelectSecondary = {},
            onSwapTranslations = {},
            onNavigateBack = {},
        )
    }
}

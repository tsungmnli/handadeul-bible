package com.tsungmn.handadeulbible.ui.screens.bible

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.domain.model.TranslationInfo
import com.tsungmn.handadeulbible.ui.components.AdaptiveContentContainer
import com.tsungmn.handadeulbible.ui.components.BibleTranslationOptionButton
import com.tsungmn.handadeulbible.ui.components.BibleTranslationOrder
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulButton
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_close
import handadeul_bible.shared.generated.resources.ic_help
import handadeul_bible.shared.generated.resources.ic_swap_horiz
import org.jetbrains.compose.resources.painterResource

private enum class TranslationSlot {
    Primary,
    Secondary,
}

private val PREFERRED_LANGUAGE_ORDER = listOf("ko", "en", "ja", "zh-Hant", "zh-Hans", "mn")

private val PREFERRED_TRANSLATION_ORDER = mapOf(
    "ko_krv" to 0,
    "ko_rnksv" to 1,
    "ko_krv_old" to 2,
    "en_web" to 0,
    "en_kjv" to 1,
    "en_asv" to 2,
    "ja_kougo" to 0,
    "zh_cuv_s" to 0,
    "zh_cuv_p" to 1,
    "zh_cuv_t" to 0,
    "mn_mbs" to 0,
    "mn_2004" to 1,
)

/**
 * 성경 역본 / 병렬 언어 선택 전용 전체 페이지
 * - 상단 `?` 버튼으로 도움말을 필요할 때만 펼쳐 화면의 시각적 소음을 제거
 * - 중첩 박스 없는 단일 계층 `1 | ⇄ | 2` 슬롯 스트립 + 기준선 정렬
 * - 풀블리드 언어 필터 칩 + 기본 역본 1줄 목록(오프라인 팩만 보조 라벨 표기)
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
    var showHelp by remember { mutableStateOf(false) }

    PlatformBackHandler(enabled = showHelp) {
        showHelp = false
    }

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
            val group = translations
                .filter { it.languageCode == code }
                .sortedWith(
                    compareBy<TranslationInfo>(
                        { PREFERRED_TRANSLATION_ORDER[it.id] ?: Int.MAX_VALUE },
                        { if (it.isBundled) 0 else 1 },
                        { it.name },
                    ),
                )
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
            actions = {
                IconButton(
                    onClick = { showHelp = !showHelp },
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_help),
                        contentDescription = "역본 선택 도움말",
                        modifier = Modifier.size(HandadeulSizes.iconDefault),
                        tint = if (showHelp) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        },
                    )
                }
            },
        )

        AdaptiveContentContainer(
            maxWidth = HandadeulSizes.readableMaxWidth,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .horizontalSafeDrawingPadding(),
        ) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            AnimatedVisibility(visible = showHelp) {
            TranslationHelpBanner(
                onDismiss = { showHelp = false },
                modifier = Modifier.padding(
                    start = HandadeulSpacing.screenHorizontal,
                    end = HandadeulSpacing.screenHorizontal,
                    bottom = HandadeulSpacing.sm,
                ),
            )
        }

        // 단일 계층 1 | ⇄ | 2 슬롯 스트립
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(
                    horizontal = HandadeulSpacing.screenHorizontal,
                    vertical = HandadeulSpacing.sm,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            TranslationSlotTile(
                slotNumber = "1",
                slotLabel = primaryTranslation?.let { languageSectionHeader(it.languageCode) } ?: "1차",
                translationName = primaryTranslation?.name ?: "미선택",
                isPlaceholder = primaryTranslation == null,
                isActiveTarget = activeSlot == TranslationSlot.Primary,
                onClick = { activeSlot = TranslationSlot.Primary },
                onClear = null,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )

            IconButton(
                onClick = onSwapTranslations,
                enabled = secondaryTranslation != null,
                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_swap_horiz),
                    contentDescription = "1차·2차 역본 순서 바꾸기",
                    modifier = Modifier.size(HandadeulSizes.iconDefault),
                    tint = if (secondaryTranslation != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        HandadeulTheme.colors.textInactive
                    },
                )
            }

            TranslationSlotTile(
                slotNumber = "2",
                slotLabel = secondaryTranslation?.let { languageSectionHeader(it.languageCode) } ?: "2차",
                translationName = secondaryTranslation?.name ?: "선택 안 함",
                isPlaceholder = secondaryTranslation == null,
                isActiveTarget = activeSlot == TranslationSlot.Secondary,
                onClick = { activeSlot = TranslationSlot.Secondary },
                onClear = if (secondaryTranslation != null) {
                    { onSelectSecondary(null) }
                } else null,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        // 풀블리드 언어 필터 칩
        if (orderedLanguageCodes.size > 1) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(
                    horizontal = HandadeulSpacing.screenHorizontal,
                    vertical = HandadeulSpacing.xs,
                ),
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            ) {
                item(key = "filter_all", contentType = "language_filter_chip") {
                    ClipChip(
                        text = "전체",
                        selected = selectedLanguageFilter == null,
                        onClick = { selectedLanguageFilter = null },
                    )
                }
                items(
                    items = orderedLanguageCodes,
                    key = { "filter_$it" },
                    contentType = { "language_filter_chip" },
                ) { code ->
                    ClipChip(
                        text = languageChipLabel(code),
                        selected = selectedLanguageFilter == code,
                        onClick = { selectedLanguageFilter = code },
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = HandadeulSpacing.screenHorizontal,
                end = HandadeulSpacing.screenHorizontal,
                top = HandadeulSpacing.sm,
                bottom = HandadeulSpacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
        ) {
            items(
                items = groupedTranslations,
                key = { "section_${it.first}" },
                contentType = { "translation_group" },
            ) { (langCode, groupItems) ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                ) {
                    Text(
                        text = languageSectionHeader(langCode),
                        style = MaterialTheme.typography.labelLarge,
                        color = HandadeulTheme.colors.textMuted,
                        modifier = Modifier.padding(top = HandadeulSpacing.xs),
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                        groupItems.forEach { tr ->
                            val order = when (tr.id) {
                                primaryId -> BibleTranslationOrder.Primary
                                secondaryId -> BibleTranslationOrder.Secondary
                                else -> BibleTranslationOrder.None
                            }
                            BibleTranslationOptionButton(
                                name = tr.name,
                                languageLabel = if (tr.isBundled) null else "오프라인 팩",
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

        }
        }

        HorizontalDivider(
            thickness = HandadeulBorders.defaultWidth,
            color = HandadeulTheme.colors.divider,
        )
        AdaptiveContentContainer(
            maxWidth = HandadeulSizes.readableMaxWidth,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .horizontalSafeDrawingPadding()
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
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
}

@Composable
private fun TranslationHelpBanner(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = HandadeulSpacing.md,
                    end = HandadeulSpacing.xs,
                    top = HandadeulSpacing.sm,
                    bottom = HandadeulSpacing.sm,
                ),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = HandadeulSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            ) {
                HelpBulletItem(text = "최대 2개 역본을 선택해 위·아래 병렬로 읽을 수 있어요.")
                HelpBulletItem(text = "같은 언어의 다른 역본(예: 개역개정 + 새번역)도 비교할 수 있어요.")
                HelpBulletItem(text = "상단 1·2 슬롯을 탭해 변경할 위치를 고르고, 가운데 버튼으로 순서를 바꿀 수 있어요.")
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_close),
                    contentDescription = "도움말 닫기",
                    modifier = Modifier.size(HandadeulSizes.iconInline),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun HelpBulletItem(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TranslationSlotTile(
    slotNumber: String,
    slotLabel: String,
    translationName: String,
    isPlaceholder: Boolean,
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
            .semantics { this.selected = isActiveTarget },
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = if (isActiveTarget) extendedColors.selectedSurface else colorScheme.surface,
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
                .padding(
                    horizontal = HandadeulSpacing.md,
                    vertical = HandadeulSpacing.sm,
                ),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = HandadeulSizes.iconDefault),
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
                    Box(
                        modifier = Modifier
                            .size(HandadeulSizes.iconDefault)
                            .clip(CircleShape)
                            .background(extendedColors.surfaceSubtle)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "2차 역본 해제",
                                onClick = onClear,
                            ),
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

            Text(
                text = translationName,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = if (isPlaceholder) extendedColors.textMuted else colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun languageChipLabel(code: String): String = when (code) {
    "ko" -> "한국어"
    "en" -> "English"
    "ja" -> "日本語"
    "zh-Hant" -> "繁體中文"
    "zh-Hans" -> "简体中文"
    "mn" -> "Монгол хэл"
    else -> code.uppercase()
}

private fun languageSectionHeader(code: String): String = when (code) {
    "ko" -> "한국어"
    "en" -> "영어"
    "ja" -> "일본어"
    "zh-Hant" -> "중국어 (번체)"
    "zh-Hans" -> "중국어 (간체)"
    "mn" -> "몽골어"
    else -> code.uppercase()
}

private fun previewTranslations(): List<TranslationInfo> = listOf(
    TranslationInfo("ko_krv", "ko", "개역개정", "개역", true, 1),
    TranslationInfo("ko_rnksv", "ko", "새번역", "새번", true, 1),
    TranslationInfo("ko_krv_old", "ko", "개역한글", "한글", true, 1),
    TranslationInfo("en_web", "en", "World English Bible", "WEB", true, 1),
    TranslationInfo("en_kjv", "en", "King James Version", "KJV", true, 1),
    TranslationInfo("en_asv", "en", "American Standard Version", "ASV", false, 1),
    TranslationInfo("ja_kougo", "ja", "口語訳", "口語", true, 1),
    TranslationInfo("zh_cuv_t", "zh-Hant", "和合本 (繁體)", "和繁", true, 1),
    TranslationInfo("zh_cuv_s", "zh-Hans", "和合本 (简体)", "CUV", true, 1),
    TranslationInfo("zh_cuv_p", "zh-Hans", "和合本 (拼音)", "CUV-P", false, 1),
    TranslationInfo("mn_mbs", "mn", "Ариун Библи (MBS)", "MBS", true, 1),
    TranslationInfo("mn_2004", "mn", "Ариун Библи (2004)", "2004", true, 1),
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

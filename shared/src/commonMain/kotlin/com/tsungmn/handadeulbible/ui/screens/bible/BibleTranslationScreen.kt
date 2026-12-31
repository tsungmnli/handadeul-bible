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
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.tsungmn.handadeulbible.core.network.NetworkConnectionType
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.domain.model.TranslationInfo
import com.tsungmn.handadeulbible.ui.components.AdaptiveContentContainer
import com.tsungmn.handadeulbible.ui.components.BibleTranslationOptionButton
import com.tsungmn.handadeulbible.ui.components.BibleTranslationOrder
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulBottomSheet
import com.tsungmn.handadeulbible.ui.components.HandadeulButton
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulSheetActionRow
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
import handadeul_bible.shared.generated.resources.ic_delete_forever
import handadeul_bible.shared.generated.resources.ic_download
import handadeul_bible.shared.generated.resources.ic_help
import handadeul_bible.shared.generated.resources.ic_swap_horiz
import org.jetbrains.compose.resources.painterResource
import kotlin.math.roundToInt

private enum class TranslationSlot {
    Primary,
    Secondary,
}

private val PREFERRED_LANGUAGE_ORDER = listOf("ko", "en", "ja", "zh-Hant", "zh-Hans", "mn")

private val PREFERRED_TRANSLATION_ORDER = mapOf(
    "ko_krv_old" to 0,
    "ko_krv" to 1,
    "ko_rnksv" to 2,
    "en_web" to 0,
    "en_kjv" to 1,
    "en_asv" to 2,
    "ja_kougo" to 0,
    "zh_cuv_t" to 0,
    "zh_cuv_s" to 0,
    "zh_cuv_p" to 1,
    "mn_mbs" to 0,
    "mn_2004" to 1,
)

/**
 * 성경 역본 / 병렬 언어 선택 전용 전체 페이지
 * - 기본 설치 역본(개역한글)과 사용자가 다운로드한 오프라인 역본을 즉시 선택
 * - 미설치 퍼블릭 도메인 역본은 Wi-Fi/모바일 데이터 안내 바텀시트 확인 후 온디맨드 다운로드
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    downloadingTranslationId: String? = null,
    downloadPhaseLabel: String? = null,
    packStatusMessage: String? = null,
    packStatusIsError: Boolean = false,
    currentNetworkType: () -> NetworkConnectionType = { NetworkConnectionType.WIFI },
    onDownloadTranslation: (translationId: String, forPrimarySlot: Boolean) -> Unit = { _, _ -> },
    onDeleteTranslation: (translationId: String) -> Unit = {},
    onClearPackStatus: () -> Unit = {},
) {
    var activeSlot by remember { mutableStateOf(TranslationSlot.Secondary) }
    var selectedLanguageFilter by remember { mutableStateOf<String?>(null) }
    var showHelp by remember { mutableStateOf(false) }
    var pendingDownload by remember { mutableStateOf<Pair<TranslationInfo, Boolean>?>(null) }
    var pendingDelete by remember { mutableStateOf<TranslationInfo?>(null) }

    PlatformBackHandler(enabled = showHelp || pendingDownload != null || pendingDelete != null) {
        when {
            pendingDownload != null -> pendingDownload = null
            pendingDelete != null -> pendingDelete = null
            showHelp -> showHelp = false
        }
    }

    val visibleTranslations = remember(translations) {
        translations.filter { it.isInstalled || it.isDownloadable }
    }
    val hasUpcomingLicensedPacks = remember(translations) {
        translations.any { !it.isInstalled && !it.isDownloadable }
    }
    val installedCount = remember(visibleTranslations) {
        visibleTranslations.count { it.isInstalled }
    }

    val orderedLanguageCodes = remember(visibleTranslations) {
        val present = visibleTranslations.map { it.languageCode }.distinct()
        val preferred = PREFERRED_LANGUAGE_ORDER.filter { it in present }
        val extras = present.filterNot { it in PREFERRED_LANGUAGE_ORDER }.sorted()
        preferred + extras
    }

    val groupedTranslations = remember(visibleTranslations, orderedLanguageCodes, selectedLanguageFilter) {
        val codesToShow = if (selectedLanguageFilter == null) {
            orderedLanguageCodes
        } else {
            orderedLanguageCodes.filter { it == selectedLanguageFilter }
        }
        codesToShow.mapNotNull { code ->
            val group = visibleTranslations
                .filter { it.languageCode == code }
                .sortedWith(
                    compareBy<TranslationInfo>(
                        { if (it.isInstalled) 0 else 1 },
                        { PREFERRED_TRANSLATION_ORDER[it.id] ?: Int.MAX_VALUE },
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
        AnimatedVisibility(visible = !packStatusMessage.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = HandadeulSpacing.screenHorizontal,
                        end = HandadeulSpacing.screenHorizontal,
                        bottom = HandadeulSpacing.xs,
                    ),
                shape = RoundedCornerShape(HandadeulRadii.md),
                color = if (packStatusIsError) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = HandadeulSpacing.md,
                            end = HandadeulSpacing.xs,
                            top = HandadeulSpacing.xs,
                            bottom = HandadeulSpacing.xs,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    Text(
                        text = packStatusMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (packStatusIsError) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onClearPackStatus,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_close),
                            contentDescription = "알림 닫기",
                            modifier = Modifier.size(HandadeulSizes.iconInline),
                            tint = if (packStatusIsError) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                        )
                    }
                }
            }
        }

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
                            val isThisDownloading = tr.id == downloadingTranslationId
                            val order = when (tr.id) {
                                primaryId -> BibleTranslationOrder.Primary
                                secondaryId -> BibleTranslationOrder.Secondary
                                else -> BibleTranslationOrder.None
                            }
                            val statusLabel = when {
                                isThisDownloading -> downloadPhaseLabel ?: "다운로드 중..."
                                tr.isBundled -> null
                                tr.isInstalled -> "다운로드됨 · 오프라인 사용 가능"
                                tr.isDownloadable -> "다운로드 필요 · 약 ${formatEstimatedSizeMb(tr.estimatedSizeMb)}MB"
                                else -> null
                            }
                            val canDelete = tr.isInstalled && !tr.isBundled && installedCount > 1 && downloadingTranslationId == null
                            BibleTranslationOptionButton(
                                name = tr.name,
                                languageLabel = statusLabel,
                                order = if (tr.isInstalled) order else BibleTranslationOrder.None,
                                isDownloadAction = !tr.isInstalled && tr.isDownloadable,
                                isDownloading = isThisDownloading,
                                onDeleteClick = if (canDelete) {
                                    { pendingDelete = tr }
                                } else null,
                                onClick = {
                                    if (!tr.isInstalled) {
                                        if (tr.isDownloadable && downloadingTranslationId == null) {
                                            pendingDownload = tr to (activeSlot == TranslationSlot.Primary)
                                        }
                                    } else {
                                        when (activeSlot) {
                                            TranslationSlot.Primary -> onSelectPrimary(tr.id)
                                            TranslationSlot.Secondary -> when (tr.id) {
                                                primaryId -> activeSlot = TranslationSlot.Primary
                                                secondaryId -> onSelectSecondary(null)
                                                else -> onSelectSecondary(tr.id)
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }

            if (hasUpcomingLicensedPacks) {
                item(key = "upcoming_licensed_notice", contentType = "upcoming_notice") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = HandadeulSpacing.sm),
                        shape = RoundedCornerShape(HandadeulRadii.md),
                        color = HandadeulTheme.colors.surfaceSubtle,
                        border = BorderStroke(
                            HandadeulBorders.defaultWidth,
                            MaterialTheme.colorScheme.outlineVariant,
                        ),
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                    ) {
                        Text(
                            text = "개역개정 · 새번역 · 몽골어(MBS) 등 저작권 역본은 라이선스 승인 후 추가 다운로드로 제공될 예정이에요.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HandadeulTheme.colors.textMuted,
                            modifier = Modifier.padding(HandadeulSpacing.md),
                        )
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

    pendingDownload?.let { (target, forPrimarySlot) ->
        val networkType = remember(target.id) { currentNetworkType() }
        val networkMessage = when (networkType) {
            NetworkConnectionType.WIFI -> "Wi-Fi에 연결되어 있어요. 안심하고 다운로드할 수 있어요."
            NetworkConnectionType.CELLULAR -> "모바일 데이터(LTE/5G)에 연결되어 있어요. Wi-Fi 환경에서 다운로드를 권장합니다."
            NetworkConnectionType.OFFLINE -> "인터넷에 연결되어 있지 않아요. Wi-Fi 연결 후 다시 시도해 주세요."
            NetworkConnectionType.UNKNOWN -> "Wi-Fi 환경에서 다운로드를 권장합니다."
        }
        val isWarning = networkType == NetworkConnectionType.CELLULAR || networkType == NetworkConnectionType.OFFLINE
        HandadeulBottomSheet(
            onDismissRequest = { pendingDownload = null },
            isFormSheet = true,
            iconRes = Res.drawable.ic_download,
            iconTint = MaterialTheme.colorScheme.primary,
            title = "역본 다운로드",
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                Text(
                    text = "${languageSectionHeader(target.languageCode)} · ${target.name}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "약 ${formatEstimatedSizeMb(target.estimatedSizeMb)}MB · 한 번 다운로드하면 인터넷 없이 오프라인에서 계속 읽을 수 있어요.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HandadeulTheme.colors.textMuted,
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(HandadeulRadii.md),
                    color = if (isWarning) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                ) {
                    Text(
                        text = networkMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isWarning) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(HandadeulSpacing.md),
                    )
                }
                HandadeulSheetActionRow(
                    cancelText = "취소",
                    confirmText = "다운로드",
                    onCancel = { pendingDownload = null },
                    confirmEnabled = networkType != NetworkConnectionType.OFFLINE && downloadingTranslationId == null,
                    onConfirm = {
                        pendingDownload = null
                        onDownloadTranslation(target.id, forPrimarySlot)
                    },
                )
            }
        }
    }

    pendingDelete?.let { target ->
        HandadeulBottomSheet(
            onDismissRequest = { pendingDelete = null },
            isFormSheet = true,
            iconRes = Res.drawable.ic_delete_forever,
            iconTint = MaterialTheme.colorScheme.error,
            title = "역본 삭제",
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                Text(
                    text = "${target.name} 역본을 기기에서 삭제할까요?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "저장 공간만 확보되며, 작성한 메모·북마크·하이라이트는 그대로 유지됩니다. 언제든 다시 다운로드할 수 있어요.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HandadeulTheme.colors.textMuted,
                )
                HandadeulSheetActionRow(
                    cancelText = "취소",
                    confirmText = "삭제",
                    isDestructive = true,
                    onCancel = { pendingDelete = null },
                    onConfirm = {
                        pendingDelete = null
                        onDeleteTranslation(target.id)
                    },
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
                HelpBulletItem(text = "기본 역본 외에 필요한 역본은 Wi-Fi로 한 번만 받아 오프라인에서 계속 읽을 수 있어요.")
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

private fun formatEstimatedSizeMb(sizeMb: Float?): String {
    if (sizeMb == null) return "4.0"
    val tenths = (sizeMb * 10f).roundToInt()
    return "${tenths / 10}.${tenths % 10}"
}

private fun previewTranslations(): List<TranslationInfo> = listOf(
    TranslationInfo("ko_krv_old", "ko", "개역한글", "한글", isBundled = true, packVersion = 1),
    TranslationInfo("ko_krv", "ko", "개역개정", "개역", isBundled = false, packVersion = 1),
    TranslationInfo("en_web", "en", "World English Bible", "WEB", isBundled = false, packVersion = 1, downloadedAt = 1L, isDownloadable = true, estimatedSizeMb = 4.4f),
    TranslationInfo("en_kjv", "en", "King James Version", "KJV", isBundled = false, packVersion = 1, isDownloadable = true, estimatedSizeMb = 4.8f),
    TranslationInfo("ja_kougo", "ja", "口語訳", "口語", isBundled = false, packVersion = 1, isDownloadable = true, estimatedSizeMb = 5.2f),
    TranslationInfo("zh_cuv_t", "zh-Hant", "和合本 (繁體)", "和繁", isBundled = false, packVersion = 1, isDownloadable = true, estimatedSizeMb = 3.6f),
    TranslationInfo("zh_cuv_s", "zh-Hans", "和合本 (简体)", "CUV", isBundled = false, packVersion = 1, isDownloadable = true, estimatedSizeMb = 3.4f),
    TranslationInfo("mn_mbs", "mn", "Ариун Библи (MBS)", "MBS", isBundled = false, packVersion = 1),
)

@Preview
@Composable
private fun BibleTranslationScreenLightPreview() {
    HandadeulTheme(darkTheme = false) {
        BibleTranslationScreen(
            translations = previewTranslations(),
            primaryId = "ko_krv_old",
            secondaryId = "en_web",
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
            primaryId = "ko_krv_old",
            secondaryId = null,
            onSelectPrimary = {},
            onSelectSecondary = {},
            onSwapTranslations = {},
            onNavigateBack = {},
            downloadingTranslationId = "en_kjv",
            downloadPhaseLabel = "다운로드 중...",
        )
    }
}

package com.tsungmn.handadeulbible.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.core.network.NetworkConnectionType
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.domain.BibleCopyFormatSettings
import com.tsungmn.handadeulbible.domain.BibleCopyFormatter
import com.tsungmn.handadeulbible.domain.CopyReferencePosition
import com.tsungmn.handadeulbible.domain.CopyVerseEntry
import com.tsungmn.handadeulbible.domain.model.LanguageInfo
import com.tsungmn.handadeulbible.domain.model.TranslationInfo
import com.tsungmn.handadeulbible.domain.sync.CloudSyncProvider
import com.tsungmn.handadeulbible.domain.sync.CloudSyncUiState
import com.tsungmn.handadeulbible.ui.components.AdaptiveContentContainer
import com.tsungmn.handadeulbible.ui.components.BibleTranslationOptionButton
import com.tsungmn.handadeulbible.ui.components.BibleTranslationOrder
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulBottomSheet
import com.tsungmn.handadeulbible.ui.components.HandadeulButton
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulSheetActionRow
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.components.LongCheckboxItem
import com.tsungmn.handadeulbible.ui.components.ReadingPlanCard
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.navigation.HandadeulThemeMode
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulMotion
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_close
import handadeul_bible.shared.generated.resources.ic_delete_forever
import handadeul_bible.shared.generated.resources.ic_download
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.size
import org.jetbrains.compose.resources.painterResource
import kotlin.math.roundToInt

/**
 * 한다들성경 환경설정 화면 (Phase 2.5)
 * - 예배 모드 · 화면 테마 · 기본 말씀 글자 크기
 * - 커스텀 성경 구절 복사 포맷 + 실시간 미리보기
 * - UI 표시 언어 및 오프라인 역본 언어팩 목록
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
    savedBackupFiles: List<String> = emptyList(),
    backupStatusMessage: String? = null,
    backupStatusIsError: Boolean = false,
    onExportJsonBackup: () -> Unit = {},
    onRestoreFromBackupFile: (String) -> Unit = {},
    onRestoreFromRawJson: (String) -> Unit = {},
    onExportMarkdownNotes: () -> Unit = {},
    cloudSyncState: CloudSyncUiState = CloudSyncUiState(),
    onSignInCloudSync: (CloudSyncProvider, String) -> Unit = { _, _ -> },
    onSignOutCloudSync: () -> Unit = {},
    onTriggerCloudSync: () -> Unit = {},
    onToggleAutoCloudSync: (Boolean) -> Unit = {},
    downloadingTranslationId: String? = null,
    downloadPhaseLabel: String? = null,
    packStatusMessage: String? = null,
    packStatusIsError: Boolean = false,
    currentNetworkType: () -> NetworkConnectionType = { NetworkConnectionType.WIFI },
    onDownloadTranslation: (String) -> Unit = {},
    onDeleteTranslation: (String) -> Unit = {},
    onClearPackStatus: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    var isRestoreExpanded by remember { mutableStateOf(false) }
    var rawJsonDraft by remember { mutableStateOf("") }
    var pendingRestoreFile by remember { mutableStateOf<String?>(null) }
    var pendingRestoreRawJson by remember { mutableStateOf<String?>(null) }
    var pendingDownloadPack by remember { mutableStateOf<TranslationInfo?>(null) }
    var pendingDeletePack by remember { mutableStateOf<TranslationInfo?>(null) }
    var isCloudConnectExpanded by remember { mutableStateOf(false) }
    var selectedProvider by remember { mutableStateOf(CloudSyncProvider.GOOGLE) }
    var syncEmailDraft by remember { mutableStateOf("") }

    PlatformBackHandler(enabled = true) {
        when {
            pendingDownloadPack != null -> pendingDownloadPack = null
            pendingDeletePack != null -> pendingDeletePack = null
            pendingRestoreFile != null || pendingRestoreRawJson != null -> {
                pendingRestoreFile = null
                pendingRestoreRawJson = null
            }
            else -> onNavigateBack()
        }
    }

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

        AdaptiveContentContainer(
            maxWidth = HandadeulSizes.readableMaxWidth,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .horizontalSafeDrawingPadding(),
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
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
                CompositionLocalProvider(
                    LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                ) {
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
                }

                Text(
                    text = "기본 말씀 글자 크기",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = HandadeulSpacing.xs),
                )
                CompositionLocalProvider(
                    LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(
                            items = fontScaleOptions,
                            key = { it.first },
                            contentType = { "font_scale_chip" },
                        ) { (label, scale) ->
                            ClipChip(
                                text = label,
                                selected = baseScriptureScale == scale,
                                onClick = { onSelectBaseScriptureScale(scale) },
                            )
                        }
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
                CompositionLocalProvider(
                    LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                ) {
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
                }

                Text(
                    text = "장·절 출처 위치",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = HandadeulSpacing.xs),
                )
                CompositionLocalProvider(
                    LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                ) {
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
                CompositionLocalProvider(
                    LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(
                            items = availableLanguages,
                            key = { it.code },
                            contentType = { "language_chip" },
                        ) { lang ->
                            ClipChip(
                                text = lang.nativeName,
                                selected = uiLanguageCode == lang.code,
                                onClick = { onSelectUiLanguage(lang.code) },
                            )
                        }
                    }
                }

                Text(
                    text = "오프라인 역본 관리",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = HandadeulSpacing.xs),
                )
                AnimatedVisibility(visible = !packStatusMessage.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(HandadeulRadii.md),
                        color = if (packStatusIsError) colorScheme.errorContainer else colorScheme.primaryContainer,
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
                                    colorScheme.onErrorContainer
                                } else {
                                    colorScheme.onPrimaryContainer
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
                                        colorScheme.onErrorContainer
                                    } else {
                                        colorScheme.onPrimaryContainer
                                    },
                                )
                            }
                        }
                    }
                }
                val visiblePacks = remember(availableTranslations) {
                    availableTranslations.filter { it.isInstalled || it.isDownloadable }
                }
                val installedCount = remember(visiblePacks) {
                    visiblePacks.count { it.isInstalled }
                }
                val hasUpcomingLicensed = remember(availableTranslations) {
                    availableTranslations.any { !it.isInstalled && !it.isDownloadable }
                }
                Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                    availableLanguages.forEach { lang ->
                        val items = visiblePacks
                            .filter { it.languageCode == lang.code }
                            .sortedWith(compareBy({ if (it.isInstalled) 0 else 1 }, { it.name }))
                        if (items.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                                Text(
                                    text = lang.nativeName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extendedColors.textMuted,
                                )
                                items.forEach { tr ->
                                    val isThisDownloading = tr.id == downloadingTranslationId
                                    val statusLabel = when {
                                        isThisDownloading -> downloadPhaseLabel ?: "다운로드 중..."
                                        tr.isBundled -> "기본 설치 · 오프라인 사용 가능"
                                        tr.isInstalled -> "다운로드됨 · 오프라인 사용 가능"
                                        else -> "다운로드 필요 · 약 ${formatPackSizeMb(tr.estimatedSizeMb)}MB"
                                    }
                                    val canDelete = tr.isInstalled && !tr.isBundled && installedCount > 1 && downloadingTranslationId == null
                                    BibleTranslationOptionButton(
                                        name = tr.name,
                                        languageLabel = statusLabel,
                                        order = BibleTranslationOrder.None,
                                        isDownloadAction = !tr.isInstalled && tr.isDownloadable,
                                        isDownloading = isThisDownloading,
                                        onDeleteClick = if (canDelete) {
                                            { pendingDeletePack = tr }
                                        } else null,
                                        onClick = {
                                            if (!tr.isInstalled && tr.isDownloadable && downloadingTranslationId == null) {
                                                pendingDownloadPack = tr
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (hasUpcomingLicensed) {
                        Text(
                            text = "개역개정 · 새번역 · 몽골어(MBS) 등 저작권 역본은 라이선스 승인 후 추가 다운로드로 제공될 예정이에요.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extendedColors.textMuted,
                            modifier = Modifier.padding(top = HandadeulSpacing.xxs),
                        )
                    }
                }
            }

            HorizontalDivider(thickness = HandadeulBorders.defaultWidth, color = extendedColors.divider)

            // 4. 선택적 클라우드 동기화 (Phase 6.3)
            SettingsSection(title = "클라우드 동기화 (선택)") {
                if (!cloudSyncState.statusMessage.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(HandadeulRadii.md),
                        color = if (cloudSyncState.isError) colorScheme.errorContainer else colorScheme.primaryContainer,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                    ) {
                        Text(
                            text = cloudSyncState.statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (cloudSyncState.isError) {
                                colorScheme.onErrorContainer
                            } else {
                                colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(HandadeulSpacing.md),
                        )
                    }
                }

                val connectedAccount = cloudSyncState.account
                if (connectedAccount == null) {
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
                                text = "오프라인 우선 모드 사용 중",
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                            )
                            Text(
                                text = "로그인하지 않아도 성경·통독·설교·찬양의 모든 기능을 오프라인으로 동일하게 사용할 수 있어요.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extendedColors.textMuted,
                            )
                        }
                    }

                    HandadeulButton(
                        text = if (isCloudConnectExpanded) "계정 연결 닫기" else "동기화 계정 연결 (선택)",
                        onClick = { isCloudConnectExpanded = !isCloudConnectExpanded },
                        variant = HandadeulButtonVariant.Default,
                        compactShape = true,
                    )

                    AnimatedVisibility(
                        visible = isCloudConnectExpanded,
                        enter = expandVertically(
                            animationSpec = tween(
                                durationMillis = HandadeulMotion.DurationStandard,
                                easing = HandadeulMotion.EaseOutStrong,
                            ),
                        ) + fadeIn(
                            animationSpec = tween(
                                durationMillis = HandadeulMotion.DurationFast,
                                easing = HandadeulMotion.EaseOutStrong,
                            ),
                        ),
                        exit = shrinkVertically(
                            animationSpec = tween(
                                durationMillis = HandadeulMotion.DurationFast,
                                easing = HandadeulMotion.EaseOutStrong,
                            ),
                        ) + fadeOut(
                            animationSpec = tween(
                                durationMillis = HandadeulMotion.DurationFast,
                                easing = HandadeulMotion.EaseOutStrong,
                            ),
                        ),
                    ) {
                        val submitSignIn = {
                            val cleanEmail = syncEmailDraft.trim()
                            if (cleanEmail.contains("@") && cleanEmail.contains(".")) {
                                onSignInCloudSync(selectedProvider, cleanEmail)
                                syncEmailDraft = ""
                                isCloudConnectExpanded = false
                            }
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                        ) {
                            CompositionLocalProvider(
                                LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CloudSyncProvider.entries.forEach { provider ->
                                        val isSelected = selectedProvider == provider
                                        Surface(
                                            onClick = { selectedProvider = provider },
                                            shape = HandadeulRadii.Chip,
                                            color = if (isSelected) colorScheme.primaryContainer else colorScheme.surface,
                                            border = BorderStroke(
                                                width = HandadeulBorders.defaultWidth,
                                                color = if (isSelected) colorScheme.primary else colorScheme.outlineVariant,
                                            ),
                                            tonalElevation = HandadeulElevation.flat,
                                            shadowElevation = HandadeulElevation.flat,
                                        ) {
                                            Text(
                                                text = provider.label,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                ),
                                                color = if (isSelected) colorScheme.primary else colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(
                                                    horizontal = HandadeulSpacing.md,
                                                    vertical = HandadeulSpacing.xs,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                            ) {
                                HandadeulTextField(
                                    value = syncEmailDraft,
                                    onValueChange = { syncEmailDraft = it },
                                    placeholder = "이메일 주소 (예: name@example.com)",
                                    compact = true,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { submitSignIn() }),
                                    modifier = Modifier.weight(1f),
                                )
                                HandadeulButton(
                                    text = "연결",
                                    onClick = submitSignIn,
                                    enabled = syncEmailDraft.contains("@") && syncEmailDraft.contains("."),
                                    variant = HandadeulButtonVariant.Confirm,
                                    compactShape = true,
                                    fillWidth = false,
                                )
                            }
                            Text(
                                text = "현재는 원격 서버 비용 0원 로컬 금고 어댑터로 안전하게 병합 동작을 제공하며, 추후 Supabase/Firebase/Drive에 그대로 연결됩니다.",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                                color = extendedColors.textMuted,
                            )
                        }
                    }
                } else {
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
                            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                        ) {
                            Text(
                                text = "${connectedAccount.provider.label} 계정 연결됨",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.primary,
                            )
                            Text(
                                text = connectedAccount.email,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (cloudSyncState.lastSyncedAtEpochMs != null) {
                                    "최근 동기화 병합 완료"
                                } else {
                                    "아직 동기화하지 않았어요."
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                                color = extendedColors.textMuted,
                            )
                        }
                    }

                    HandadeulButton(
                        text = if (cloudSyncState.isSyncing) "동기화 병합 중..." else "지금 동기화 · 병합",
                        onClick = onTriggerCloudSync,
                        isLoading = cloudSyncState.isSyncing,
                        variant = HandadeulButtonVariant.Confirm,
                        compactShape = true,
                    )
                    ReadingPlanCard(
                        title = "자동 동기화",
                        subtitle = "기록 변경 시 백그라운드 병합 준비",
                        selected = cloudSyncState.autoSyncEnabled,
                        onClick = { onToggleAutoCloudSync(!cloudSyncState.autoSyncEnabled) },
                    )
                    HandadeulButton(
                        text = "계정 연결 해제",
                        onClick = onSignOutCloudSync,
                        variant = HandadeulButtonVariant.Cancel,
                        compactShape = true,
                    )
                }
            }

            HorizontalDivider(thickness = HandadeulBorders.defaultWidth, color = extendedColors.divider)

            // 5. 데이터 백업 · 내보내기 (Phase 3.4)
            SettingsSection(title = "데이터 백업 · 내보내기") {
                if (!backupStatusMessage.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(HandadeulRadii.md),
                        color = if (backupStatusIsError) colorScheme.errorContainer else colorScheme.primaryContainer,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                    ) {
                        Text(
                            text = backupStatusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (backupStatusIsError) {
                                colorScheme.onErrorContainer
                            } else {
                                colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(HandadeulSpacing.md),
                        )
                    }
                }

                HandadeulButton(
                    text = "JSON 전체 백업 저장",
                    onClick = onExportJsonBackup,
                    variant = HandadeulButtonVariant.Confirm,
                    compactShape = true,
                )
                HandadeulButton(
                    text = "메모 · 설교 Markdown 내보내기",
                    onClick = onExportMarkdownNotes,
                    variant = HandadeulButtonVariant.Default,
                    compactShape = true,
                )
                HandadeulButton(
                    text = if (isRestoreExpanded) "복원 패널 접기" else "백업에서 복원",
                    onClick = { isRestoreExpanded = !isRestoreExpanded },
                    variant = HandadeulButtonVariant.Cancel,
                    compactShape = true,
                )

                AnimatedVisibility(
                    visible = isRestoreExpanded,
                    enter = expandVertically(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationStandard,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    ) + fadeIn(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationFast,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    ),
                    exit = shrinkVertically(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationFast,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    ) + fadeOut(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationFast,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    ),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                    ) {
                        if (savedBackupFiles.isNotEmpty()) {
                            Text(
                                text = "저장된 로컬 백업 (${savedBackupFiles.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.onSurfaceVariant,
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(HandadeulRadii.md),
                                color = colorScheme.surface,
                                border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                                tonalElevation = HandadeulElevation.flat,
                                shadowElevation = HandadeulElevation.flat,
                            ) {
                                Column {
                                    savedBackupFiles.forEachIndexed { idx, fileName ->
                                        if (idx > 0) {
                                            HorizontalDivider(
                                                thickness = HandadeulBorders.defaultWidth,
                                                color = extendedColors.divider,
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
                                                .clickable { pendingRestoreFile = fileName }
                                                .padding(horizontal = HandadeulSpacing.md, vertical = HandadeulSpacing.xs),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = fileName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = "복원",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colorScheme.primary,
                                                modifier = Modifier.padding(start = HandadeulSpacing.sm),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = "JSON 텍스트 직접 붙여넣기",
                            style = MaterialTheme.typography.labelLarge,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = HandadeulSizes.sermonNoteMinHeight),
                            shape = RoundedCornerShape(HandadeulRadii.md),
                            color = extendedColors.surfaceSubtle,
                            tonalElevation = HandadeulElevation.flat,
                            shadowElevation = HandadeulElevation.flat,
                        ) {
                            Box(modifier = Modifier.padding(HandadeulSpacing.md)) {
                                if (rawJsonDraft.isEmpty()) {
                                    Text(
                                        text = "백업한 JSON 내용을 여기에 붙여넣으세요.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = extendedColors.textMuted,
                                    )
                                }
                                BasicTextField(
                                    value = rawJsonDraft,
                                    onValueChange = { rawJsonDraft = it },
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = colorScheme.onSurface,
                                    ),
                                    cursorBrush = SolidColor(colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = HandadeulSizes.sermonNoteMinHeight),
                                )
                            }
                        }
                        val canPasteRestore = rawJsonDraft.trim().isNotEmpty()
                        HandadeulButton(
                            text = "붙여넣은 JSON으로 복원",
                            onClick = { pendingRestoreRawJson = rawJsonDraft },
                            variant = if (canPasteRestore) HandadeulButtonVariant.Confirm else HandadeulButtonVariant.Disabled,
                            enabled = canPasteRestore,
                            compactShape = true,
                        )
                    }
                }
            }
        }
        }
    }

    if (pendingRestoreFile != null || pendingRestoreRawJson != null) {
        HandadeulBottomSheet(
            onDismissRequest = {
                pendingRestoreFile = null
                pendingRestoreRawJson = null
            },
            isFormSheet = true,
            iconRes = Res.drawable.ic_delete_forever,
            iconTint = colorScheme.error,
            title = "현재 기록을 이 백업으로 덮어쓸까요?",
        ) {
            Text(
                text = "복원을 진행하면 현재 저장된 북마크, 메모, 통독 기록, 설교 메타가 백업 시점으로 교체됩니다.",
                style = MaterialTheme.typography.bodyLarge,
                color = colorScheme.onSurfaceVariant,
            )
            HandadeulSheetActionRow(
                cancelText = "취소",
                confirmText = "덮어쓰기 복원",
                isDestructive = true,
                onCancel = {
                    pendingRestoreFile = null
                    pendingRestoreRawJson = null
                },
                onConfirm = {
                    val file = pendingRestoreFile
                    val raw = pendingRestoreRawJson
                    pendingRestoreFile = null
                    pendingRestoreRawJson = null
                    if (file != null) {
                        onRestoreFromBackupFile(file)
                    } else if (raw != null) {
                        onRestoreFromRawJson(raw)
                        rawJsonDraft = ""
                    }
                },
            )
        }
    }

    pendingDownloadPack?.let { target ->
        val networkType = remember(target.id) { currentNetworkType() }
        val networkMessage = when (networkType) {
            NetworkConnectionType.WIFI -> "Wi-Fi에 연결되어 있어요. 안심하고 다운로드할 수 있어요."
            NetworkConnectionType.CELLULAR -> "모바일 데이터(LTE/5G)에 연결되어 있어요. Wi-Fi 환경에서 다운로드를 권장합니다."
            NetworkConnectionType.OFFLINE -> "인터넷에 연결되어 있지 않아요. Wi-Fi 연결 후 다시 시도해 주세요."
            NetworkConnectionType.UNKNOWN -> "Wi-Fi 환경에서 다운로드를 권장합니다."
        }
        val isWarning = networkType == NetworkConnectionType.CELLULAR || networkType == NetworkConnectionType.OFFLINE
        HandadeulBottomSheet(
            onDismissRequest = { pendingDownloadPack = null },
            isFormSheet = true,
            iconRes = Res.drawable.ic_download,
            iconTint = colorScheme.primary,
            title = "역본 다운로드",
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                Text(
                    text = target.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                )
                Text(
                    text = "약 ${formatPackSizeMb(target.estimatedSizeMb)}MB · 한 번 다운로드하면 인터넷 없이 오프라인에서 계속 읽을 수 있어요.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textMuted,
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(HandadeulRadii.md),
                    color = if (isWarning) colorScheme.errorContainer else colorScheme.primaryContainer,
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                ) {
                    Text(
                        text = networkMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isWarning) colorScheme.onErrorContainer else colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(HandadeulSpacing.md),
                    )
                }
                HandadeulSheetActionRow(
                    cancelText = "취소",
                    confirmText = "다운로드",
                    onCancel = { pendingDownloadPack = null },
                    confirmEnabled = networkType != NetworkConnectionType.OFFLINE && downloadingTranslationId == null,
                    onConfirm = {
                        pendingDownloadPack = null
                        onDownloadTranslation(target.id)
                    },
                )
            }
        }
    }

    pendingDeletePack?.let { target ->
        HandadeulBottomSheet(
            onDismissRequest = { pendingDeletePack = null },
            isFormSheet = true,
            iconRes = Res.drawable.ic_delete_forever,
            iconTint = colorScheme.error,
            title = "역본 삭제",
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                Text(
                    text = "${target.name} 역본을 기기에서 삭제할까요?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                )
                Text(
                    text = "저장 공간만 확보되며, 작성한 메모·북마크·하이라이트는 그대로 유지됩니다. 언제든 다시 다운로드할 수 있어요.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textMuted,
                )
                HandadeulSheetActionRow(
                    cancelText = "취소",
                    confirmText = "삭제",
                    isDestructive = true,
                    onCancel = { pendingDeletePack = null },
                    onConfirm = {
                        pendingDeletePack = null
                        onDeleteTranslation(target.id)
                    },
                )
            }
        }
    }
}

private fun formatPackSizeMb(sizeMb: Float?): String {
    if (sizeMb == null) return "4.0"
    val tenths = (sizeMb * 10f).roundToInt()
    return "${tenths / 10}.${tenths % 10}"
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
    LanguageInfo("en", "English", "LATIN", "ALPHABET", false, "noto_serif"),
    LanguageInfo("ja", "日本語", "CJK", "KANA", false, "noto_serif_jp"),
    LanguageInfo("zh-Hant", "繁體中文", "HAN", "PINYIN", false, "noto_serif_tc"),
    LanguageInfo("zh-Hans", "简体中文", "HAN", "PINYIN", false, "noto_serif_sc"),
    LanguageInfo("mn", "Монгол хэл", "CYRILLIC", "ALPHABET", false, "noto_serif"),
)

private fun sampleTranslations() = listOf(
    TranslationInfo("ko_krv_old", "ko", "개역한글", "한글", isBundled = true, packVersion = 1),
    TranslationInfo("ko_krv", "ko", "개역개정", "개역", isBundled = false, packVersion = 1),
    TranslationInfo("en_web", "en", "World English Bible", "WEB", isBundled = false, packVersion = 1, downloadedAt = 1L, isDownloadable = true, estimatedSizeMb = 4.4f),
    TranslationInfo("en_kjv", "en", "King James Version", "KJV", isBundled = false, packVersion = 1, isDownloadable = true, estimatedSizeMb = 4.8f),
    TranslationInfo("ja_kougo", "ja", "口語訳", "口語", isBundled = false, packVersion = 1, isDownloadable = true, estimatedSizeMb = 5.2f),
    TranslationInfo("zh_cuv_t", "zh-Hant", "和合本 (繁體)", "和繁", isBundled = false, packVersion = 1, isDownloadable = true, estimatedSizeMb = 3.6f),
    TranslationInfo("zh_cuv_s", "zh-Hans", "和合本 (简体)", "CUV", isBundled = false, packVersion = 1, isDownloadable = true, estimatedSizeMb = 3.4f),
    TranslationInfo("mn_mbs", "mn", "Ариун Библи (MBS)", "MBS", isBundled = false, packVersion = 1),
)

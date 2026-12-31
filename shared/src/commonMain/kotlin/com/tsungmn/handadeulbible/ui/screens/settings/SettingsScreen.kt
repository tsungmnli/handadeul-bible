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
import handadeul_bible.shared.generated.resources.ic_delete_forever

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
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    var isRestoreExpanded by remember { mutableStateOf(false) }
    var rawJsonDraft by remember { mutableStateOf("") }
    var pendingRestoreFile by remember { mutableStateOf<String?>(null) }
    var pendingRestoreRawJson by remember { mutableStateOf<String?>(null) }
    var isCloudConnectExpanded by remember { mutableStateOf(false) }
    var selectedProvider by remember { mutableStateOf(CloudSyncProvider.GOOGLE) }
    var syncEmailDraft by remember { mutableStateOf("") }

    PlatformBackHandler(enabled = true) {
        when {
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
    TranslationInfo("ko_krv", "ko", "개역개정", "개역", true, 1),
    TranslationInfo("ko_rnksv", "ko", "새번역", "새번", true, 1),
    TranslationInfo("en_web", "en", "World English Bible", "WEB", true, 1),
    TranslationInfo("ja_kougo", "ja", "口語訳", "口語", true, 1),
    TranslationInfo("zh_cuv_t", "zh-Hant", "和合本 (繁體)", "和繁", true, 1),
    TranslationInfo("zh_cuv_s", "zh-Hans", "和合本 (简体)", "CUV", true, 1),
    TranslationInfo("mn_mbs", "mn", "Ариун Библи (MBS)", "MBS", true, 1),
)

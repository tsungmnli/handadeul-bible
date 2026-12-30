package com.tsungmn.handadeulbible.ui.screens.appendix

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.domain.model.AppendixEntry
import com.tsungmn.handadeulbible.domain.model.LanguageInfo
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulErrorState
import com.tsungmn.handadeulbible.ui.components.HandadeulSkeletonCard
import com.tsungmn.handadeulbible.ui.components.HandadeulToastData
import com.tsungmn.handadeulbible.ui.components.HandadeulToastHost
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulScriptType
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import com.tsungmn.handadeulbible.ui.theme.rememberHandadeulScriptureFontFamily
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_book_2
import handadeul_bible.shared.generated.resources.ic_content_copy
import handadeul_bible.shared.generated.resources.ic_text_decrease
import handadeul_bible.shared.generated.resources.ic_text_increase
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource

/**
 * 다국어 부록 화면 (Phase 3.3)
 * - 사도신경 · 주기도문 · 십계명 · 교독문 (ko / en / ja / zh-Hans / zh-Hant / mn)
 * - Noto Serif 본문 리더 + 글자 크기 조절 + 원탭 복사
 */
@Composable
fun AppendixScreen(
    uiState: AppendixUiState,
    baseScriptureScale: Float = 1.0f,
    onSelectLanguage: (String) -> Unit,
    onSelectEntry: (String) -> Unit,
    onDecreaseFontScale: () -> Unit,
    onIncreaseFontScale: () -> Unit,
    onRetry: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val clipboardManager = LocalClipboardManager.current
    var toastMessage by remember { mutableStateOf<String?>(null) }

    PlatformBackHandler(enabled = true, onBack = onNavigateBack)

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2000L)
            toastMessage = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HandadeulTopBar(
                title = "부록",
                tintedBackground = true,
                onNavigateBack = onNavigateBack,
                actions = {
                    IconButton(
                        onClick = onDecreaseFontScale,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_text_decrease),
                            contentDescription = "글자 작게",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = colorScheme.onSurface,
                        )
                    }
                    IconButton(
                        onClick = onIncreaseFontScale,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_text_increase),
                            contentDescription = "글자 크게",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = colorScheme.onSurface,
                        )
                    }
                },
            )

            when (uiState) {
                is AppendixUiState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalSafeDrawingPadding()
                            .padding(HandadeulSpacing.screenHorizontal),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                    ) {
                        HandadeulSkeletonCard()
                        HandadeulSkeletonCard()
                    }
                }

                is AppendixUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalSafeDrawingPadding()
                            .padding(HandadeulSpacing.screenHorizontal),
                    ) {
                        HandadeulErrorState(
                            title = "부록을 불러오지 못했어요",
                            description = uiState.message,
                            onRetry = onRetry,
                        )
                    }
                }

                is AppendixUiState.Success -> {
                    val content = uiState.content
                    val selectedEntry = content.entries.firstOrNull { it.slug == content.selectedSlug }
                        ?: content.entries.firstOrNull()

                    if (selectedEntry == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalSafeDrawingPadding()
                                .padding(HandadeulSpacing.screenHorizontal),
                        ) {
                            HandadeulEmptyState(
                                iconRes = Res.drawable.ic_book_2,
                                title = "표시할 예전이 없습니다",
                                description = "다른 언어를 선택해 보세요.",
                            )
                        }
                    } else {
                        val scriptType = when (selectedEntry.languageCode) {
                            "ko" -> HandadeulScriptType.HANGUL
                            "ja", "zh-Hans", "zh-Hant" -> HandadeulScriptType.CJK
                            else -> HandadeulScriptType.LATIN_CYRILLIC
                        }
                        val scriptureFontFamily = rememberHandadeulScriptureFontFamily(scriptType)
                        val effectiveScale = (baseScriptureScale * content.localFontScale).coerceIn(0.8f, 1.8f)

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalSafeDrawingPadding()
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = HandadeulSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                        ) {
                            // 1. 언어 선택 가로 행
                            CompositionLocalProvider(
                                LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                            ) {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = HandadeulSpacing.screenHorizontal),
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    items(content.languages, key = { it.code }) { lang ->
                                        ClipChip(
                                            text = lang.nativeName,
                                            selected = lang.code == content.selectedLanguageCode,
                                            onClick = { onSelectLanguage(lang.code) },
                                        )
                                    }
                                }
                            }

                            // 2. 예전 선택 가로 행
                            CompositionLocalProvider(
                                LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                            ) {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = HandadeulSpacing.screenHorizontal),
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    items(content.entries, key = { "${it.languageCode}_${it.slug}" }) { entry ->
                                        ClipChip(
                                            text = entry.title,
                                            selected = entry.slug == selectedEntry.slug,
                                            onClick = { onSelectEntry(entry.slug) },
                                        )
                                    }
                                }
                            }

                            // 3. Noto Serif 본문 카드
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = HandadeulSpacing.screenHorizontal),
                                shape = RoundedCornerShape(HandadeulRadii.lg),
                                color = colorScheme.surface,
                                border = BorderStroke(
                                    HandadeulBorders.defaultWidth,
                                    colorScheme.outlineVariant,
                                ),
                                tonalElevation = HandadeulElevation.flat,
                                shadowElevation = HandadeulElevation.flat,
                            ) {
                                Column(
                                    modifier = Modifier.padding(HandadeulSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = selectedEntry.title,
                                            style = HandadeulTheme.scriptureTypography.scriptureTitle.copy(
                                                fontFamily = scriptureFontFamily,
                                                fontWeight = FontWeight.Normal,
                                            ),
                                            color = colorScheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                        CompositionLocalProvider(
                                            LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                                        ) {
                                            Surface(
                                                onClick = {
                                                    clipboardManager.setText(
                                                        AnnotatedString("${selectedEntry.title}\n\n${selectedEntry.body}"),
                                                    )
                                                    toastMessage = "복사했어요."
                                                },
                                                shape = HandadeulRadii.Chip,
                                                color = extendedColors.surfaceSubtle,
                                                tonalElevation = HandadeulElevation.flat,
                                                shadowElevation = HandadeulElevation.flat,
                                                modifier = Modifier
                                                    .padding(start = HandadeulSpacing.sm)
                                                    .defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(
                                                        horizontal = HandadeulSpacing.sm,
                                                        vertical = HandadeulSpacing.xxs,
                                                    ),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                                                ) {
                                                    Icon(
                                                        painter = painterResource(Res.drawable.ic_content_copy),
                                                        contentDescription = "복사",
                                                        modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                                                        tint = colorScheme.primary,
                                                    )
                                                    Text(
                                                        text = "복사",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colorScheme.primary,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(
                                        thickness = HandadeulBorders.defaultWidth,
                                        color = extendedColors.divider,
                                    )

                                    val bodyStyle = HandadeulTheme.scriptureTypography.scriptureBody.copy(
                                        fontFamily = scriptureFontFamily,
                                        fontSize = HandadeulTheme.scriptureTypography.scriptureBody.fontSize * effectiveScale,
                                        lineHeight = HandadeulTheme.scriptureTypography.scriptureBody.lineHeight * effectiveScale,
                                    )

                                    when (selectedEntry.category) {
                                        "RESPONSIVE" -> {
                                            val lines = selectedEntry.body.split('\n').filter { it.isNotBlank() }
                                            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                                                lines.forEach { rawLine ->
                                                    val sepIdx = rawLine.indexOfFirst { it == ':' || it == '：' }
                                                    val speaker = if (sepIdx > 0) rawLine.substring(0, sepIdx).trim() else null
                                                    val textPart = if (sepIdx > 0) rawLine.substring(sepIdx + 1).trim() else rawLine
                                                    val isCongregation = speaker != null && (
                                                        speaker.contains("회중") ||
                                                            speaker.contains("Чуулган") ||
                                                            speaker.contains("Congregation") ||
                                                            speaker.contains("会衆") ||
                                                            speaker == "应" ||
                                                            speaker == "應"
                                                        )
                                                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs)) {
                                                        if (speaker != null) {
                                                            Text(
                                                                text = speaker,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isCongregation) colorScheme.primary else extendedColors.textMuted,
                                                            )
                                                        }
                                                        Text(
                                                            text = textPart,
                                                            style = bodyStyle,
                                                            color = if (isCongregation) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        "LAW" -> {
                                            val lines = selectedEntry.body.split('\n').filter { it.isNotBlank() }
                                            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                                                lines.forEach { line ->
                                                    Text(
                                                        text = line,
                                                        style = bodyStyle,
                                                        color = colorScheme.onSurface,
                                                    )
                                                }
                                            }
                                        }

                                        else -> {
                                            Text(
                                                text = selectedEntry.body,
                                                style = bodyStyle,
                                                color = colorScheme.onSurface,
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

        HandadeulToastHost(
            toast = toastMessage?.let { HandadeulToastData(message = it, iconRes = Res.drawable.ic_content_copy) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(HandadeulSpacing.md),
        )
    }
}

@Preview
@Composable
private fun AppendixLightPreview() {
    HandadeulTheme(darkTheme = false) {
        AppendixScreen(
            uiState = AppendixUiState.Success(sampleAppendixContent("ko")),
            onSelectLanguage = {},
            onSelectEntry = {},
            onDecreaseFontScale = {},
            onIncreaseFontScale = {},
            onRetry = {},
            onNavigateBack = {},
        )
    }
}

@Preview
@Composable
private fun AppendixDarkMongolianPreview() {
    HandadeulTheme(darkTheme = true) {
        AppendixScreen(
            uiState = AppendixUiState.Success(sampleAppendixContent("mn")),
            onSelectLanguage = {},
            onSelectEntry = {},
            onDecreaseFontScale = {},
            onIncreaseFontScale = {},
            onRetry = {},
            onNavigateBack = {},
        )
    }
}

private fun sampleAppendixContent(lang: String) = AppendixContent(
    languages = listOf(
        LanguageInfo("ko", "한국어", "HANGUL", "CHOSEONG", false, "noto_serif_kr"),
        LanguageInfo("en", "English", "LATIN", "ALPHABET", false, "noto_serif"),
        LanguageInfo("ja", "日本語", "CJK", "KANA", false, "noto_serif_jp"),
        LanguageInfo("zh-Hant", "繁體中文", "HAN", "PINYIN", false, "noto_serif_tc"),
        LanguageInfo("zh-Hans", "简体中文", "HAN", "PINYIN", false, "noto_serif_sc"),
        LanguageInfo("mn", "Монгол хэл", "CYRILLIC", "ALPHABET", false, "noto_serif"),
    ),
    selectedLanguageCode = lang,
    entries = if (lang == "mn") {
        listOf(
            AppendixEntry(
                slug = "responsive_reading",
                languageCode = "mn",
                category = "RESPONSIVE",
                title = "Хариулан унших үг",
                body = "Удирдагч: ЭЗЭН бол миний хоньчин. Надад дутагдах зүйл үгүй.\nЧуулган: Тэр намайг ногоон бэлчээрт хэвтүүлж, нам гүм усны дэргэд хөтөлдөг.",
                sortOrder = 4,
            ),
        )
    } else {
        listOf(
            AppendixEntry(
                slug = "apostles_creed",
                languageCode = "ko",
                category = "CREED",
                title = "사도신경",
                body = "전능하사 천지를 만드신 하나님 아버지를 내가 믿사오며 그 외아들 우리 주 예수 그리스도를 믿사오니...",
                sortOrder = 1,
            ),
            AppendixEntry(
                slug = "responsive_reading",
                languageCode = "ko",
                category = "RESPONSIVE",
                title = "교독문",
                body = "인도자: 여호와는 나의 목자시니 내게 부족함이 없으리로다\n회중: 그가 나를 푸른 풀밭에 누이시며 쉴 만한 물 가로 인도하시는도다",
                sortOrder = 4,
            ),
        )
    },
    selectedSlug = if (lang == "mn") "responsive_reading" else "apostles_creed",
)

package com.tsungmn.handadeulbible.ui.components.share

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.core.platform.VerseCardActionResult
import com.tsungmn.handadeulbible.core.platform.createPlatformVerseCardShareHandler
import com.tsungmn.handadeulbible.domain.share.ShareVerseLine
import com.tsungmn.handadeulbible.domain.share.VerseShareCardFontStyle
import com.tsungmn.handadeulbible.domain.share.VerseShareCardFormatter
import com.tsungmn.handadeulbible.domain.share.VerseShareCardLayout
import com.tsungmn.handadeulbible.domain.share.VerseShareCardPayload
import com.tsungmn.handadeulbible.domain.share.VerseShareCardRatio
import com.tsungmn.handadeulbible.domain.share.VerseShareCardTextSize
import com.tsungmn.handadeulbible.domain.share.VerseShareCardTheme
import com.tsungmn.handadeulbible.ui.components.HandadeulButton
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulToastData
import com.tsungmn.handadeulbible.ui.components.HandadeulToastHost
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.bottomSystemOrImePadding
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulScriptType
import com.tsungmn.handadeulbible.ui.theme.HandadeulShareCardPaletteColors
import com.tsungmn.handadeulbible.ui.theme.HandadeulShareCardPalettes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import com.tsungmn.handadeulbible.ui.theme.ShareCardAtmosphere
import com.tsungmn.handadeulbible.ui.theme.handadeulShareCardTypography
import com.tsungmn.handadeulbible.ui.theme.rememberHandadeulScriptureFontFamily
import com.tsungmn.handadeulbible.ui.theme.rememberHandadeulUiFontFamily
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_content_copy
import handadeul_bible.shared.generated.resources.ic_share
import handadeul_bible.shared.generated.resources.ic_text_decrease
import handadeul_bible.shared.generated.resources.ic_text_increase
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource

private enum class ShareEditorTab(val label: String) {
    BACKGROUND("배경"),
    LAYOUT("구성"),
    TEXT("글자"),
    DISPLAY("표시"),
}

private data class AtmosphereParticle(
    val xFrac: Float,
    val yFrac: Float,
    val alpha: Float,
    val sizeScale: Float = 1f,
    val sparkle: Boolean = false,
)

private val MorningSunlightParticles = listOf(
    AtmosphereParticle(0.84f, 0.08f, 0.24f, 1.3f),
    AtmosphereParticle(0.91f, 0.16f, 0.18f, 0.9f),
    AtmosphereParticle(0.75f, 0.12f, 0.16f, 0.8f),
    AtmosphereParticle(0.11f, 0.10f, 0.18f, 0.9f),
    AtmosphereParticle(0.08f, 0.24f, 0.14f, 0.75f),
    AtmosphereParticle(0.89f, 0.76f, 0.18f, 0.9f),
    AtmosphereParticle(0.12f, 0.84f, 0.20f, 1.0f),
    AtmosphereParticle(0.82f, 0.90f, 0.22f, 1.1f),
    AtmosphereParticle(0.22f, 0.93f, 0.14f, 0.8f),
)

private val DawnMistStars = listOf(
    AtmosphereParticle(0.13f, 0.07f, 0.24f, 1.0f),
    AtmosphereParticle(0.25f, 0.05f, 0.16f, 0.8f),
    AtmosphereParticle(0.78f, 0.06f, 0.22f, 0.95f),
    AtmosphereParticle(0.88f, 0.12f, 0.26f, 1.1f),
    AtmosphereParticle(0.09f, 0.19f, 0.16f, 0.8f),
    AtmosphereParticle(0.91f, 0.22f, 0.15f, 0.75f),
    AtmosphereParticle(0.84f, 0.91f, 0.18f, 0.85f),
)

private val ForestDewBokeh = listOf(
    AtmosphereParticle(0.10f, 0.09f, 0.22f, 1.15f),
    AtmosphereParticle(0.20f, 0.06f, 0.16f, 0.85f),
    AtmosphereParticle(0.86f, 0.09f, 0.20f, 1.0f),
    AtmosphereParticle(0.07f, 0.22f, 0.15f, 0.9f),
    AtmosphereParticle(0.92f, 0.20f, 0.17f, 0.95f),
    AtmosphereParticle(0.09f, 0.80f, 0.19f, 1.05f),
    AtmosphereParticle(0.90f, 0.78f, 0.20f, 1.1f),
    AtmosphereParticle(0.17f, 0.91f, 0.18f, 0.9f),
    AtmosphereParticle(0.82f, 0.92f, 0.16f, 0.85f),
)

private val SunsetGlowParticles = listOf(
    AtmosphereParticle(0.12f, 0.08f, 0.22f, 1.0f),
    AtmosphereParticle(0.85f, 0.09f, 0.26f, 1.15f),
    AtmosphereParticle(0.73f, 0.06f, 0.16f, 0.8f),
    AtmosphereParticle(0.09f, 0.20f, 0.18f, 0.85f),
    AtmosphereParticle(0.91f, 0.23f, 0.18f, 0.9f),
    AtmosphereParticle(0.11f, 0.86f, 0.24f, 1.1f),
    AtmosphereParticle(0.88f, 0.83f, 0.26f, 1.2f),
    AtmosphereParticle(0.26f, 0.93f, 0.16f, 0.85f),
)

private val NightSkyStars = listOf(
    AtmosphereParticle(0.11f, 0.08f, 0.32f, 1.1f, sparkle = true),
    AtmosphereParticle(0.24f, 0.05f, 0.20f, 0.85f),
    AtmosphereParticle(0.76f, 0.07f, 0.28f, 1.0f),
    AtmosphereParticle(0.89f, 0.11f, 0.34f, 1.2f, sparkle = true),
    AtmosphereParticle(0.08f, 0.21f, 0.22f, 0.85f),
    AtmosphereParticle(0.92f, 0.24f, 0.24f, 0.9f),
    AtmosphereParticle(0.17f, 0.14f, 0.16f, 0.8f),
    AtmosphereParticle(0.83f, 0.16f, 0.20f, 0.85f),
    AtmosphereParticle(0.09f, 0.78f, 0.22f, 0.9f),
    AtmosphereParticle(0.91f, 0.74f, 0.24f, 0.95f),
    AtmosphereParticle(0.14f, 0.90f, 0.28f, 1.1f, sparkle = true),
    AtmosphereParticle(0.85f, 0.88f, 0.22f, 0.9f),
    AtmosphereParticle(0.28f, 0.94f, 0.16f, 0.8f),
    AtmosphereParticle(0.71f, 0.93f, 0.18f, 0.8f),
)

/**
 * Phase 5.4 v5: 5종 WCAG 검증 대기 팔레트 · 동심 아치 안전 기하학 · 위첨자 다구절 조판 스튜디오
 * - 풀블리드 불투명 PNG 캡처 (최소 1080px 보장) + 카카오톡 직접 공유 지원
 * - rememberTextMeasurer() 이진 탐색으로 모든 구절·다국어 병기가 어떤 비율(1:1/4:5/9:16)에서도 잘림 없이 출력
 * - 캔버스 내부 LocalDensity(fontScale = 1f) 격리로 시스템 글꼴 확대 시에도 출력 PNG 비율 완벽 보존
 */
@Composable
fun VerseShareCardScreen(
    payload: VerseShareCardPayload,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val clipboardManager = LocalClipboardManager.current
    val shareHandler = remember { createPlatformVerseCardShareHandler() }
    val isKakaoTalkAvailable = remember(shareHandler) { shareHandler.isKakaoTalkAvailable() }
    val coroutineScope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()

    var selectedTab by remember { mutableStateOf(ShareEditorTab.BACKGROUND) }
    var selectedTheme by remember { mutableStateOf(VerseShareCardTheme.MORNING) }
    var selectedLayout by remember { mutableStateOf(VerseShareCardLayout.POSTCARD) }
    var selectedRatio by remember { mutableStateOf(VerseShareCardRatio.SQUARE) }
    var selectedFontStyle by remember { mutableStateOf(VerseShareCardFontStyle.SERIF) }
    var selectedTextSize by remember { mutableStateOf(VerseShareCardTextSize.STANDARD) }
    var includeSecondary by remember(payload) { mutableStateOf(payload.hasSecondaryText) }
    var includeTranslationName by remember { mutableStateOf(false) }
    var showWatermark by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2_200L)
            toastMessage = null
        }
    }

    val onSaveClick: () -> Unit = {
        if (!isExporting) {
            isExporting = true
            coroutineScope.launch {
                val result = runCatching {
                    val bitmap = graphicsLayer.toImageBitmap()
                    val fileName = VerseShareCardFormatter.buildSafeFileName(payload)
                    shareHandler.savePngToGallery(bitmap, fileName)
                }.getOrElse { err ->
                    VerseCardActionResult(
                        success = false,
                        message = err.message ?: "이미지를 저장하지 못했어요.",
                    )
                }
                toastMessage = result.message
                isExporting = false
            }
        }
    }

    val onShareSystemClick: () -> Unit = {
        if (!isExporting) {
            isExporting = true
            coroutineScope.launch {
                val result = runCatching {
                    val bitmap = graphicsLayer.toImageBitmap()
                    val fileName = VerseShareCardFormatter.buildSafeFileName(payload)
                    val title = VerseShareCardFormatter.formatReference(payload, includeSecondary)
                    shareHandler.sharePng(bitmap, fileName, title)
                }.getOrElse { err ->
                    VerseCardActionResult(
                        success = false,
                        message = err.message ?: "이미지를 공유하지 못했어요.",
                    )
                }
                if (!result.success) {
                    toastMessage = result.message
                }
                isExporting = false
            }
        }
    }

    val onShareKakaoClick: () -> Unit = {
        if (!isExporting) {
            isExporting = true
            coroutineScope.launch {
                val result = runCatching {
                    val bitmap = graphicsLayer.toImageBitmap()
                    val fileName = VerseShareCardFormatter.buildSafeFileName(payload)
                    val title = VerseShareCardFormatter.formatReference(payload, includeSecondary)
                    shareHandler.sharePngToKakaoTalk(bitmap, fileName, title)
                }.getOrElse { err ->
                    VerseCardActionResult(
                        success = false,
                        message = err.message ?: "카카오톡으로 공유하지 못했어요.",
                    )
                }
                if (!result.success) {
                    toastMessage = result.message
                }
                isExporting = false
            }
        }
    }

    PlatformBackHandler(enabled = true) { onNavigateBack() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .bottomSystemOrImePadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HandadeulTopBar(
                title = "말씀 카드 공유",
                onNavigateBack = onNavigateBack,
                actions = {
                    IconButton(
                        onClick = {
                            val text = VerseShareCardFormatter.buildPlainShareText(
                                payload = payload,
                                includeSecondary = includeSecondary,
                                includeTranslationName = includeTranslationName,
                            )
                            clipboardManager.setText(AnnotatedString(text))
                            toastMessage = "말씀 텍스트를 복사했어요."
                        },
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_content_copy),
                            contentDescription = "말씀 텍스트 복사",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = colorScheme.onBackground,
                        )
                    }
                },
            )

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .horizontalSafeDrawingPadding(),
            ) {
                val isWide = maxWidth >= HandadeulSizes.splitWideLayoutBreakpoint
                val previewStage: @Composable (Modifier) -> Unit = { stageModifier ->
                    ShareCardPreviewStage(
                        payload = payload,
                        selectedTheme = selectedTheme,
                        selectedLayout = selectedLayout,
                        selectedRatio = selectedRatio,
                        selectedFontStyle = selectedFontStyle,
                        selectedTextSize = selectedTextSize,
                        includeSecondary = includeSecondary,
                        includeTranslationName = includeTranslationName,
                        showWatermark = showWatermark,
                        graphicsLayer = graphicsLayer,
                        modifier = stageModifier,
                    )
                }

                val controlsPanel: @Composable (Modifier) -> Unit = { panelModifier ->
                    Column(
                        modifier = panelModifier,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        ShareEditorDock(
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it },
                            selectedTheme = selectedTheme,
                            onSelectTheme = { selectedTheme = it },
                            selectedLayout = selectedLayout,
                            onSelectLayout = { selectedLayout = it },
                            selectedRatio = selectedRatio,
                            onSelectRatio = { selectedRatio = it },
                            selectedFontStyle = selectedFontStyle,
                            onSelectFontStyle = { selectedFontStyle = it },
                            selectedTextSize = selectedTextSize,
                            onSelectTextSize = { selectedTextSize = it },
                            hasSecondaryText = payload.hasSecondaryText,
                            includeSecondary = includeSecondary,
                            onToggleSecondary = { includeSecondary = !includeSecondary },
                            includeTranslationName = includeTranslationName,
                            onToggleTranslationName = { includeTranslationName = !includeTranslationName },
                            showWatermark = showWatermark,
                            onToggleWatermark = { showWatermark = !showWatermark },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = HandadeulSpacing.screenHorizontal,
                                    vertical = HandadeulSpacing.xs,
                                ),
                        )

                        ShareCardActionBar(
                            isKakaoTalkAvailable = isKakaoTalkAvailable,
                            isExporting = isExporting,
                            onSaveClick = onSaveClick,
                            onShareKakaoClick = onShareKakaoClick,
                            onShareSystemClick = onShareSystemClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colorScheme.background)
                                .padding(
                                    horizontal = HandadeulSpacing.screenHorizontal,
                                    vertical = HandadeulSpacing.sm,
                                ),
                        )
                    }
                }

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        previewStage(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(
                                    start = HandadeulSpacing.screenHorizontal,
                                    end = HandadeulSpacing.sm,
                                    top = HandadeulSpacing.sm,
                                    bottom = HandadeulSpacing.sm,
                                ),
                        )
                        controlsPanel(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        previewStage(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .heightIn(min = HandadeulSizes.shareCardPreviewMinHeight)
                                .padding(
                                    horizontal = HandadeulSpacing.screenHorizontal,
                                    vertical = HandadeulSpacing.sm,
                                ),
                        )
                        controlsPanel(Modifier.fillMaxWidth())
                    }
                }
            }
        }

        HandadeulToastHost(
            toast = toastMessage?.let { HandadeulToastData(message = it) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = HandadeulSizes.buttonHeight + HandadeulSpacing.xl),
        )
    }
}

@Composable
private fun ShareCardPreviewStage(
    payload: VerseShareCardPayload,
    selectedTheme: VerseShareCardTheme,
    selectedLayout: VerseShareCardLayout,
    selectedRatio: VerseShareCardRatio,
    selectedFontStyle: VerseShareCardFontStyle,
    selectedTextSize: VerseShareCardTextSize,
    includeSecondary: Boolean,
    includeTranslationName: Boolean,
    showWatermark: Boolean,
    graphicsLayer: GraphicsLayer,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val previewShape = RoundedCornerShape(HandadeulRadii.md)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        // 외부 Box에만 라운딩·테두리 적용 -> PNG 캡처본은 직각·불투명 풀블리드로 출력됨
        Box(
            modifier = Modifier
                .widthIn(max = HandadeulSizes.shareCardPreviewMaxWidth)
                .aspectRatio(
                    ratio = selectedRatio.aspectRatio,
                    matchHeightConstraintsFirst = selectedRatio != VerseShareCardRatio.SQUARE,
                )
                .clip(previewShape)
                .border(
                    width = HandadeulBorders.defaultWidth,
                    color = colorScheme.outlineVariant,
                    shape = previewShape,
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        graphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(graphicsLayer)
                    },
            ) {
                EditorialVerseCardContent(
                    payload = payload,
                    cardTheme = selectedTheme,
                    layout = selectedLayout,
                    ratio = selectedRatio,
                    includeSecondary = includeSecondary,
                    includeTranslationName = includeTranslationName,
                    showWatermark = showWatermark,
                    fontStyle = selectedFontStyle,
                    textSize = selectedTextSize,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun ShareEditorDock(
    selectedTab: ShareEditorTab,
    onSelectTab: (ShareEditorTab) -> Unit,
    selectedTheme: VerseShareCardTheme,
    onSelectTheme: (VerseShareCardTheme) -> Unit,
    selectedLayout: VerseShareCardLayout,
    onSelectLayout: (VerseShareCardLayout) -> Unit,
    selectedRatio: VerseShareCardRatio,
    onSelectRatio: (VerseShareCardRatio) -> Unit,
    selectedFontStyle: VerseShareCardFontStyle,
    onSelectFontStyle: (VerseShareCardFontStyle) -> Unit,
    selectedTextSize: VerseShareCardTextSize,
    onSelectTextSize: (VerseShareCardTextSize) -> Unit,
    hasSecondaryText: Boolean,
    includeSecondary: Boolean,
    onToggleSecondary: () -> Unit,
    includeTranslationName: Boolean,
    onToggleTranslationName: () -> Unit,
    showWatermark: Boolean,
    onToggleWatermark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(HandadeulRadii.lg),
        color = colorScheme.surface,
        border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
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
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
        ) {
            ShareEditorTabBar(
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
            )

            // 고정 높이 트레이: 탭 전환 시 위쪽 프리뷰 카드 위치·크기가 흔들리지 않음
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                },
                label = "shareEditorTray",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HandadeulSizes.shareCardTrayHeight),
            ) { tab ->
                when (tab) {
                    ShareEditorTab.BACKGROUND -> {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VerseShareCardTheme.entries.forEach { theme ->
                                SharePaletteSwatchItem(
                                    theme = theme,
                                    selected = selectedTheme == theme,
                                    onClick = { onSelectTheme(theme) },
                                )
                            }
                        }
                    }

                    ShareEditorTab.LAYOUT -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(
                                HandadeulSpacing.xs,
                                Alignment.CenterVertically,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                            ) {
                                Text(
                                    text = "배치",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = extendedColors.textMuted,
                                    maxLines = 1,
                                    modifier = Modifier.width(HandadeulSizes.shareCardRowLabelWidth),
                                )
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                ) {
                                    VerseShareCardLayout.entries.forEach { layout ->
                                        ShareLayoutOptionCard(
                                            layout = layout,
                                            selected = selectedLayout == layout,
                                            onClick = { onSelectLayout(layout) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                            ) {
                                Text(
                                    text = "비율",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = extendedColors.textMuted,
                                    maxLines = 1,
                                    modifier = Modifier.width(HandadeulSizes.shareCardRowLabelWidth),
                                )
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                ) {
                                    VerseShareCardRatio.entries.forEach { ratio ->
                                        ShareRatioOptionCard(
                                            ratio = ratio,
                                            selected = selectedRatio == ratio,
                                            onClick = { onSelectRatio(ratio) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ShareEditorTab.TEXT -> {
                        val uiFont = rememberHandadeulUiFontFamily()
                        val serifFont = rememberHandadeulScriptureFontFamily(HandadeulScriptType.HANGUL)
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(
                                HandadeulSpacing.xs,
                                Alignment.CenterVertically,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                            ) {
                                Text(
                                    text = "서체",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = extendedColors.textMuted,
                                    maxLines = 1,
                                    modifier = Modifier.width(HandadeulSizes.shareCardRowLabelWidth),
                                )
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                ) {
                                    VerseShareCardFontStyle.entries.forEach { style ->
                                        ShareFontOptionCard(
                                            fontStyle = style,
                                            sampleFontFamily = if (style == VerseShareCardFontStyle.SERIF) {
                                                serifFont
                                            } else {
                                                uiFont
                                            },
                                            selected = selectedFontStyle == style,
                                            onClick = { onSelectFontStyle(style) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                            ) {
                                Text(
                                    text = "크기",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = extendedColors.textMuted,
                                    maxLines = 1,
                                    modifier = Modifier.width(HandadeulSizes.shareCardRowLabelWidth),
                                )
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                ) {
                                    VerseShareCardTextSize.entries.forEach { sizeOption ->
                                        ShareTextSizeOptionCard(
                                            textSize = sizeOption,
                                            selected = selectedTextSize == sizeOption,
                                            onClick = { onSelectTextSize(sizeOption) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ShareEditorTab.DISPLAY -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            if (hasSecondaryText) {
                                ShareOptionToggleRow(
                                    label = "다국어 병기",
                                    checked = includeSecondary,
                                    onToggle = onToggleSecondary,
                                )
                            }
                            ShareOptionToggleRow(
                                label = "역본명 표시",
                                checked = includeTranslationName,
                                onToggle = onToggleTranslationName,
                            )
                            ShareOptionToggleRow(
                                label = "워터마크 (한다들성경)",
                                checked = showWatermark,
                                onToggle = onToggleWatermark,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareEditorTabBar(
    selectedTab: ShareEditorTab,
    onSelectTab: (ShareEditorTab) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val tabs = ShareEditorTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val trackShape = RoundedCornerShape(HandadeulRadii.md)
    val thumbShape = RoundedCornerShape(HandadeulRadii.sm)

    CompositionLocalProvider(
        LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(HandadeulSizes.shareCardTabBarHeight)
                .clip(trackShape)
                .background(colorScheme.background)
                .border(
                    width = HandadeulBorders.defaultWidth,
                    color = colorScheme.outlineVariant,
                    shape = trackShape,
                )
                .padding(HandadeulSizes.shareCardTabInset),
        ) {
            val segmentWidth = maxWidth / tabs.size
            val thumbOffset by animateDpAsState(
                targetValue = segmentWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "shareTabThumbOffset",
            )

            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .clip(thumbShape)
                    .background(extendedColors.selectedButtonSurface)
                    .border(
                        width = HandadeulBorders.defaultWidth,
                        color = extendedColors.selectedButtonBorder.copy(alpha = 0.45f),
                        shape = thumbShape,
                    ),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) colorScheme.onSurface else extendedColors.textMuted,
                        animationSpec = tween(durationMillis = 140),
                        label = "shareTabTextColor",
                    )
                    Surface(
                        onClick = { onSelectTab(tab) },
                        shape = thumbShape,
                        color = Color.Transparent,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics { selected = isSelected },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = textColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SharePaletteSwatchItem(
    theme: VerseShareCardTheme,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = paletteFor(theme)
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val ringColor by animateColorAsState(
        targetValue = if (selected) colorScheme.primary else palette.swatchBorder,
        animationSpec = tween(durationMillis = 160),
        label = "sharePaletteRing",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) colorScheme.onSurface else extendedColors.textMuted,
        animationSpec = tween(durationMillis = 160),
        label = "sharePaletteLabel",
    )
    val ringWidth = if (selected) HandadeulBorders.selectedWidth else HandadeulBorders.defaultWidth
    val dotRadius = HandadeulSizes.shareCardSwatchDotRadius

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
        modifier = Modifier
            .clip(RoundedCornerShape(HandadeulRadii.md))
            .semantics {
                contentDescription = theme.label
                this.selected = selected
            }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = HandadeulSpacing.xxs, vertical = HandadeulSpacing.xs),
    ) {
        Box(
            modifier = Modifier.size(HandadeulSizes.shareCardSwatchTouchSize),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(HandadeulSizes.shareCardSwatchSize)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(palette.canvasTop, palette.canvasMid, palette.canvasBottom),
                        ),
                    )
                    .border(width = ringWidth, color = ringColor, shape = CircleShape),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = dotRadius.toPx()
                    drawCircle(
                        color = palette.accentInk.copy(alpha = 0.42f),
                        radius = r,
                        center = Offset(size.width * 0.72f, size.height * 0.28f),
                    )
                    drawCircle(
                        color = palette.accentInk.copy(alpha = 0.28f),
                        radius = r * 0.75f,
                        center = Offset(size.width * 0.28f, size.height * 0.70f),
                    )
                    drawCircle(
                        color = palette.ambientGlow.copy(alpha = 0.50f),
                        radius = r * 0.65f,
                        center = Offset(size.width * 0.34f, size.height * 0.24f),
                    )
                }
            }
        }
        Text(
            text = theme.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            ),
            color = labelColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun ShareLayoutOptionCard(
    layout: VerseShareCardLayout,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val bgColor = if (selected) colorScheme.primaryContainer else extendedColors.surfaceSubtle
    val borderColor = if (selected) colorScheme.primary else colorScheme.outlineVariant
    val borderWidth = if (selected) HandadeulBorders.selectedWidth else HandadeulBorders.defaultWidth
    val contentColor = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurface

    CompositionLocalProvider(
        LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(HandadeulRadii.md),
            color = bgColor,
            border = BorderStroke(borderWidth, borderColor),
            tonalElevation = HandadeulElevation.flat,
            shadowElevation = HandadeulElevation.flat,
            modifier = modifier
                .height(HandadeulSizes.shareCardOptionCardHeight)
                .semantics { this.selected = selected },
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(
                    HandadeulSpacing.xxs,
                    Alignment.CenterVertically,
                ),
            ) {
                LayoutWireframeIcon(layout = layout, color = contentColor)
                Text(
                    text = layout.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = contentColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun LayoutWireframeIcon(
    layout: VerseShareCardLayout,
    color: Color,
) {
    val baseShape = RoundedCornerShape(HandadeulRadii.xs)
    val archShape = RoundedCornerShape(
        topStart = HandadeulSizes.shareCardWireframeArchRadius,
        topEnd = HandadeulSizes.shareCardWireframeArchRadius,
        bottomStart = HandadeulRadii.xs,
        bottomEnd = HandadeulRadii.xs,
    )
    val outerShape = if (layout == VerseShareCardLayout.ARCH) archShape else baseShape

    Box(
        modifier = Modifier
            .size(
                width = HandadeulSizes.shareCardWireframeWidth,
                height = HandadeulSizes.shareCardWireframeHeight,
            )
            .border(
                width = HandadeulSizes.shareCardFrameHairline,
                color = color.copy(alpha = 0.85f),
                shape = outerShape,
            )
            .padding(HandadeulSpacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        when (layout) {
            VerseShareCardLayout.POSTCARD -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(color.copy(alpha = 0.14f), baseShape)
                        .padding(horizontal = HandadeulSpacing.xxs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(
                        HandadeulSizes.shareCardWireframeLineGap,
                        Alignment.CenterVertically,
                    ),
                ) {
                    Box(
                        modifier = Modifier
                            .width(HandadeulSizes.shareCardWireframeLineLong)
                            .height(HandadeulSizes.shareCardWireframeLineThickness)
                            .background(color, CircleShape),
                    )
                    Box(
                        modifier = Modifier
                            .width(HandadeulSizes.shareCardWireframeLineShort)
                            .height(HandadeulSizes.shareCardWireframeLineThickness)
                            .background(color.copy(alpha = 0.65f), CircleShape),
                    )
                }
            }

            VerseShareCardLayout.ARCH -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = HandadeulSpacing.xxs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(
                        HandadeulSizes.shareCardWireframeLineGap,
                        Alignment.CenterVertically,
                    ),
                ) {
                    Box(
                        modifier = Modifier
                            .width(HandadeulSizes.shareCardWireframeLineShort)
                            .height(HandadeulSizes.shareCardWireframeLineThickness)
                            .background(color, CircleShape),
                    )
                    Box(
                        modifier = Modifier
                            .width(HandadeulSizes.shareCardWireframeLineLong)
                            .height(HandadeulSizes.shareCardWireframeLineThickness)
                            .background(color.copy(alpha = 0.65f), CircleShape),
                    )
                }
            }

            VerseShareCardLayout.FRAMED -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = HandadeulSizes.shareCardFrameHairline,
                            color = color.copy(alpha = 0.55f),
                            shape = baseShape,
                        )
                        .padding(horizontal = HandadeulSpacing.xxs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(
                        HandadeulSizes.shareCardWireframeLineGap,
                        Alignment.CenterVertically,
                    ),
                ) {
                    Box(
                        modifier = Modifier
                            .width(HandadeulSizes.shareCardWireframeLineLong)
                            .height(HandadeulSizes.shareCardWireframeLineThickness)
                            .background(color, CircleShape),
                    )
                    Box(
                        modifier = Modifier
                            .width(HandadeulSizes.shareCardWireframeLineShort)
                            .height(HandadeulSizes.shareCardWireframeLineThickness)
                            .background(color.copy(alpha = 0.65f), CircleShape),
                    )
                }
            }

            VerseShareCardLayout.BOOK -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = HandadeulSpacing.xxs, vertical = HandadeulSpacing.xxs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                ) {
                    Box(
                        modifier = Modifier
                            .width(HandadeulSizes.shareCardBookSpineWidth)
                            .fillMaxHeight()
                            .background(color, CircleShape),
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(
                            HandadeulSizes.shareCardWireframeLineGap,
                            Alignment.CenterVertically,
                        ),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(HandadeulSizes.shareCardWireframeLineLong)
                                .height(HandadeulSizes.shareCardWireframeLineThickness)
                                .background(color, CircleShape),
                        )
                        Box(
                            modifier = Modifier
                                .width(HandadeulSizes.shareCardWireframeLineShort)
                                .height(HandadeulSizes.shareCardWireframeLineThickness)
                                .background(color.copy(alpha = 0.65f), CircleShape),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareRatioOptionCard(
    ratio: VerseShareCardRatio,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val bgColor = if (selected) colorScheme.primaryContainer else extendedColors.surfaceSubtle
    val borderColor = if (selected) colorScheme.primary else colorScheme.outlineVariant
    val borderWidth = if (selected) HandadeulBorders.selectedWidth else HandadeulBorders.defaultWidth
    val contentColor = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurface
    val subColor = if (selected) colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else extendedColors.textMuted
    val concisePurpose = when (ratio) {
        VerseShareCardRatio.SQUARE -> "카톡"
        VerseShareCardRatio.PORTRAIT -> "세로"
        VerseShareCardRatio.STORY -> "스토리"
    }

    CompositionLocalProvider(
        LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(HandadeulRadii.md),
            color = bgColor,
            border = BorderStroke(borderWidth, borderColor),
            tonalElevation = HandadeulElevation.flat,
            shadowElevation = HandadeulElevation.flat,
            modifier = modifier
                .height(HandadeulSizes.shareCardOptionCardHeight)
                .semantics {
                    contentDescription = "${ratio.label} ${ratio.purposeLabel}"
                    this.selected = selected
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = HandadeulSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(
                    HandadeulSpacing.xs,
                    Alignment.CenterHorizontally,
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RatioFrameIcon(ratio = ratio, color = contentColor)
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text(
                        text = ratio.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = contentColor,
                        maxLines = 1,
                    )
                    Text(
                        text = concisePurpose,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Normal,
                        ),
                        color = subColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun RatioFrameIcon(
    ratio: VerseShareCardRatio,
    color: Color,
) {
    val width = when (ratio) {
        VerseShareCardRatio.SQUARE -> HandadeulSizes.shareCardRatioSquareSize
        VerseShareCardRatio.PORTRAIT -> HandadeulSizes.shareCardRatioPortraitWidth
        VerseShareCardRatio.STORY -> HandadeulSizes.shareCardRatioStoryWidth
    }
    val height = when (ratio) {
        VerseShareCardRatio.SQUARE -> HandadeulSizes.shareCardRatioSquareSize
        VerseShareCardRatio.PORTRAIT -> HandadeulSizes.shareCardRatioPortraitHeight
        VerseShareCardRatio.STORY -> HandadeulSizes.shareCardRatioStoryHeight
    }
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .border(
                width = HandadeulBorders.selectionCircleWidth,
                color = color,
                shape = RoundedCornerShape(HandadeulRadii.xs),
            ),
    )
}

@Composable
private fun ShareFontOptionCard(
    fontStyle: VerseShareCardFontStyle,
    sampleFontFamily: FontFamily,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val bgColor = if (selected) colorScheme.primaryContainer else extendedColors.surfaceSubtle
    val borderColor = if (selected) colorScheme.primary else colorScheme.outlineVariant
    val borderWidth = if (selected) HandadeulBorders.selectedWidth else HandadeulBorders.defaultWidth
    val contentColor = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurface

    CompositionLocalProvider(
        LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(HandadeulRadii.md),
            color = bgColor,
            border = BorderStroke(borderWidth, borderColor),
            tonalElevation = HandadeulElevation.flat,
            shadowElevation = HandadeulElevation.flat,
            modifier = modifier
                .height(HandadeulSizes.shareCardOptionCardHeight)
                .semantics { this.selected = selected },
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(
                    HandadeulSpacing.sm,
                    Alignment.CenterHorizontally,
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "가",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = sampleFontFamily,
                        fontWeight = if (fontStyle == VerseShareCardFontStyle.SANS) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Normal
                        },
                    ),
                    color = contentColor,
                    maxLines = 1,
                )
                Text(
                    text = fontStyle.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = contentColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ShareTextSizeOptionCard(
    textSize: VerseShareCardTextSize,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val bgColor = if (selected) colorScheme.primaryContainer else extendedColors.surfaceSubtle
    val borderColor = if (selected) colorScheme.primary else colorScheme.outlineVariant
    val borderWidth = if (selected) HandadeulBorders.selectedWidth else HandadeulBorders.defaultWidth
    val contentColor = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurface

    CompositionLocalProvider(
        LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(HandadeulRadii.md),
            color = bgColor,
            border = BorderStroke(borderWidth, borderColor),
            tonalElevation = HandadeulElevation.flat,
            shadowElevation = HandadeulElevation.flat,
            modifier = modifier
                .height(HandadeulSizes.shareCardOptionCardHeight)
                .semantics { this.selected = selected },
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(
                    HandadeulSpacing.xxs,
                    Alignment.CenterHorizontally,
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (textSize) {
                    VerseShareCardTextSize.COMPACT -> Icon(
                        painter = painterResource(Res.drawable.ic_text_decrease),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                    )
                    VerseShareCardTextSize.STANDARD -> Unit
                    VerseShareCardTextSize.LARGE -> Icon(
                        painter = painterResource(Res.drawable.ic_text_increase),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                    )
                }
                Text(
                    text = textSize.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = contentColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ShareOptionToggleRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(HandadeulSizes.shareCardToggleRowHeight)
            .clip(RoundedCornerShape(HandadeulRadii.sm))
            .clickable(role = Role.Switch, onClick = onToggle)
            .padding(horizontal = HandadeulSpacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (checked) FontWeight.Medium else FontWeight.Normal,
            ),
            color = colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(HandadeulSpacing.sm))
        ShareMiniSwitch(checked = checked)
    }
}

@Composable
private fun ShareMiniSwitch(
    checked: Boolean,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) colorScheme.primary else extendedColors.surfaceSubtle,
        animationSpec = tween(durationMillis = 150),
        label = "shareSwitchTrack",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) colorScheme.primary else colorScheme.outlineVariant,
        animationSpec = tween(durationMillis = 150),
        label = "shareSwitchBorder",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) colorScheme.onPrimary else extendedColors.textMuted,
        animationSpec = tween(durationMillis = 150),
        label = "shareSwitchThumb",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) {
            HandadeulSizes.shareCardSwitchWidth -
                HandadeulSizes.shareCardSwitchThumbSize -
                HandadeulSizes.shareCardSwitchThumbPadding
        } else {
            HandadeulSizes.shareCardSwitchThumbPadding
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "shareSwitchThumbOffset",
    )

    Box(
        modifier = Modifier
            .size(
                width = HandadeulSizes.shareCardSwitchWidth,
                height = HandadeulSizes.shareCardSwitchHeight,
            )
            .clip(CircleShape)
            .background(trackColor)
            .border(
                width = HandadeulBorders.defaultWidth,
                color = borderColor,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(HandadeulSizes.shareCardSwitchThumbSize)
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}

@Composable
private fun ShareCardActionBar(
    isKakaoTalkAvailable: Boolean,
    isExporting: Boolean,
    onSaveClick: () -> Unit,
    onShareKakaoClick: () -> Unit,
    onShareSystemClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isKakaoTalkAvailable) {
            HandadeulButton(
                text = "저장",
                onClick = onSaveClick,
                enabled = !isExporting,
                variant = HandadeulButtonVariant.Default,
                compactShape = true,
                modifier = Modifier.weight(0.75f),
            )
            HandadeulButton(
                text = "카카오톡 공유",
                onClick = onShareKakaoClick,
                enabled = !isExporting,
                variant = HandadeulButtonVariant.Confirm,
                compactShape = true,
                modifier = Modifier.weight(1.25f),
            )
            Surface(
                onClick = onShareSystemClick,
                enabled = !isExporting,
                shape = RoundedCornerShape(HandadeulRadii.md),
                color = colorScheme.surface,
                border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outline),
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
                modifier = Modifier.size(HandadeulSizes.shareCardSecondaryShareButtonSize),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_share),
                        contentDescription = "다른 앱으로 공유",
                        tint = colorScheme.onSurface,
                        modifier = Modifier.size(HandadeulSizes.iconDefault),
                    )
                }
            }
        } else {
            HandadeulButton(
                text = "갤러리 저장",
                onClick = onSaveClick,
                enabled = !isExporting,
                variant = HandadeulButtonVariant.Default,
                compactShape = true,
                modifier = Modifier.weight(1f),
            )
            HandadeulButton(
                text = "이미지 공유",
                onClick = onShareSystemClick,
                enabled = !isExporting,
                variant = HandadeulButtonVariant.Confirm,
                compactShape = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private fun paletteFor(theme: VerseShareCardTheme): HandadeulShareCardPaletteColors = when (theme) {
    VerseShareCardTheme.MORNING -> HandadeulShareCardPalettes.Morning
    VerseShareCardTheme.DAWN -> HandadeulShareCardPalettes.Dawn
    VerseShareCardTheme.SAGE -> HandadeulShareCardPalettes.Sage
    VerseShareCardTheme.SUNSET -> HandadeulShareCardPalettes.Sunset
    VerseShareCardTheme.NIGHT -> HandadeulShareCardPalettes.Night
}

private fun scriptTypeForLanguage(languageCode: String?): HandadeulScriptType = when (languageCode) {
    "mn", "en" -> HandadeulScriptType.LATIN_CYRILLIC
    "ja", "zh-Hans", "zh-Hant" -> HandadeulScriptType.CJK
    else -> HandadeulScriptType.HANGUL
}

@Composable
private fun AtmosphericCardBackground(
    palette: HandadeulShareCardPaletteColors,
    widthScale: Float,
    modifier: Modifier = Modifier,
) {
    val starRadius = HandadeulSizes.shareCardStarRadius * widthScale
    val bokehRadius = HandadeulSizes.shareCardBokehRadius * widthScale
    val sparkleArm = HandadeulSizes.shareCardSparkleArmLength * widthScale
    val sparkleStroke = HandadeulSizes.shareCardSparkleStroke * widthScale

    Canvas(modifier = modifier.fillMaxSize()) {
        // 3-Stop 자연 그라데이션 (단색 평면감 제거)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(palette.canvasTop, palette.canvasMid, palette.canvasBottom),
                start = Offset(0f, 0f),
                end = Offset(size.width * 0.22f, size.height),
            ),
        )

        // 테마별 비선형 방향성 광원 / 안개 (아치·프레임 선과 충돌 없음)
        val (primaryCenter, primaryRadius, secondaryCenter, secondaryRadius) = when (palette.atmosphere) {
            ShareCardAtmosphere.MORNING_SUNLIGHT -> listOf(
                Offset(size.width * 0.82f, size.height * 0.14f) to size.maxDimension * 0.68f,
                Offset(size.width * 0.18f, size.height * 0.88f) to size.maxDimension * 0.52f,
            ).let { QuadGlow(it[0].first, it[0].second, it[1].first, it[1].second) }

            ShareCardAtmosphere.DAWN_MIST -> QuadGlow(
                Offset(size.width * 0.22f, size.height * 0.16f),
                size.maxDimension * 0.64f,
                Offset(size.width * 0.78f, size.height * 0.86f),
                size.maxDimension * 0.62f,
            )

            ShareCardAtmosphere.PEACEFUL_FOREST -> QuadGlow(
                Offset(size.width * 0.18f, size.height * 0.14f),
                size.maxDimension * 0.62f,
                Offset(size.width * 0.84f, size.height * 0.88f),
                size.maxDimension * 0.58f,
            )

            ShareCardAtmosphere.SUNSET_GLOW -> QuadGlow(
                Offset(size.width * 0.50f, size.height * 0.12f),
                size.maxDimension * 0.58f,
                Offset(size.width * 0.50f, size.height * 0.92f),
                size.maxDimension * 0.66f,
            )

            ShareCardAtmosphere.QUIET_NIGHT -> QuadGlow(
                Offset(size.width * 0.50f, size.height * 0.26f),
                size.maxDimension * 0.72f,
                Offset(size.width * 0.50f, size.height * 0.92f),
                size.maxDimension * 0.55f,
            )
        }

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(palette.ambientGlow, Color.Transparent),
                center = primaryCenter,
                radius = primaryRadius,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(palette.secondaryGlow, Color.Transparent),
                center = secondaryCenter,
                radius = secondaryRadius,
            ),
        )

        // 외곽·스팬드럴 전용 저투명도 미세 입자
        val baseRadiusPx = starRadius.toPx()
        val bokehRadiusPx = bokehRadius.toPx()
        val armPx = sparkleArm.toPx()
        val strokePx = sparkleStroke.toPx()

        when (palette.atmosphere) {
            ShareCardAtmosphere.MORNING_SUNLIGHT -> {
                MorningSunlightParticles.forEach { p ->
                    drawCircle(
                        color = palette.accentInk.copy(alpha = p.alpha),
                        radius = baseRadiusPx * p.sizeScale,
                        center = Offset(size.width * p.xFrac, size.height * p.yFrac),
                    )
                }
            }

            ShareCardAtmosphere.DAWN_MIST -> {
                DawnMistStars.forEach { p ->
                    drawCircle(
                        color = palette.accentInk.copy(alpha = p.alpha),
                        radius = baseRadiusPx * p.sizeScale,
                        center = Offset(size.width * p.xFrac, size.height * p.yFrac),
                    )
                }
            }

            ShareCardAtmosphere.PEACEFUL_FOREST -> {
                ForestDewBokeh.forEach { p ->
                    val center = Offset(size.width * p.xFrac, size.height * p.yFrac)
                    drawCircle(
                        color = palette.accentInk.copy(alpha = p.alpha * 0.45f),
                        radius = bokehRadiusPx * p.sizeScale,
                        center = center,
                    )
                    drawCircle(
                        color = palette.accentInk.copy(alpha = p.alpha),
                        radius = baseRadiusPx * 0.7f,
                        center = center,
                    )
                }
            }

            ShareCardAtmosphere.SUNSET_GLOW -> {
                SunsetGlowParticles.forEach { p ->
                    drawCircle(
                        color = palette.accentInk.copy(alpha = p.alpha),
                        radius = baseRadiusPx * p.sizeScale,
                        center = Offset(size.width * p.xFrac, size.height * p.yFrac),
                    )
                }
            }

            ShareCardAtmosphere.QUIET_NIGHT -> {
                NightSkyStars.forEach { p ->
                    val center = Offset(size.width * p.xFrac, size.height * p.yFrac)
                    drawCircle(
                        color = palette.accentInk.copy(alpha = p.alpha),
                        radius = baseRadiusPx * p.sizeScale,
                        center = center,
                    )
                    if (p.sparkle) {
                        val sparkleColor = palette.accentInk.copy(alpha = p.alpha * 0.9f)
                        drawLine(
                            color = sparkleColor,
                            start = Offset(center.x - armPx, center.y),
                            end = Offset(center.x + armPx, center.y),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = sparkleColor,
                            start = Offset(center.x, center.y - armPx),
                            end = Offset(center.x, center.y + armPx),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }
    }
}

private data class QuadGlow(
    val primaryCenter: Offset,
    val primaryRadius: Float,
    val secondaryCenter: Offset,
    val secondaryRadius: Float,
)

@Composable
private fun EditorialDividerOrnament(
    accentColor: Color,
    hairlineColor: Color,
    widthScale: Float,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs * widthScale),
    ) {
        Box(
            modifier = Modifier
                .width(HandadeulSizes.shareCardDividerLineWidth * widthScale)
                .height(HandadeulSizes.shareCardFrameHairline)
                .background(hairlineColor),
        )
        Box(
            modifier = Modifier
                .size(HandadeulSizes.shareCardDividerDiamondSize * widthScale)
                .graphicsLayer { rotationZ = 45f }
                .background(accentColor.copy(alpha = 0.72f)),
        )
        Box(
            modifier = Modifier
                .width(HandadeulSizes.shareCardDividerLineWidth * widthScale)
                .height(HandadeulSizes.shareCardFrameHairline)
                .background(hairlineColor),
        )
    }
}

/**
 * 다구절 절 번호를 Pretendard 위첨자(BaselineShift 0.58f) + Non-Breaking Space로 조판한 절별 리스트 생성
 */
private fun buildVerseAnnotatedLines(
    verses: List<ShareVerseLine>,
    isPrimary: Boolean,
    showVerseNumbers: Boolean,
    uiFontFamily: FontFamily,
    numberColor: Color,
    bodyFontSize: TextUnit,
): List<AnnotatedString> {
    val ratio = if (isPrimary) 0.54f else 0.56f
    val weight = if (isPrimary) FontWeight.SemiBold else FontWeight.Medium
    return verses.mapNotNull { line ->
        val content = if (isPrimary) line.primaryText.trim() else line.secondaryText?.trim().orEmpty()
        if (content.isEmpty()) {
            null
        } else {
            buildAnnotatedString {
                if (showVerseNumbers) {
                    withStyle(
                        SpanStyle(
                            fontFamily = uiFontFamily,
                            color = numberColor,
                            fontSize = bodyFontSize * ratio,
                            fontWeight = weight,
                            baselineShift = BaselineShift(0.58f),
                        ),
                    ) {
                        append("${line.verseNumber}\u00A0")
                    }
                }
                append(content)
            }
        }
    }
}

@Composable
private fun VerseLinesBlock(
    lines: List<AnnotatedString>,
    style: TextStyle,
    color: Color,
    textAlign: TextAlign,
    verseGap: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(verseGap),
    ) {
        lines.forEach { line ->
            Text(
                text = line,
                style = style,
                color = color,
                textAlign = textAlign,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * 실제 PNG로 캡처되는 감성 엽서 말씀 카드 본체 (Phase 5.4 v5)
 * - 캔버스 내부 LocalDensity(fontScale = 1f) 격리로 시니어 시스템 글꼴 확대 시에도 출력 PNG 비율 보존
 * - 동심 아치 안전 기하학 공식(computeArchGeometry)을 아치 렌더링과 TextMeasurer 자동 맞춤에 동일 주입
 * - 위첨자 Pretendard 절 번호 + 절 간 호흡 여백 + 단일 절 LineBreak.Heading 균형 줄바꿈
 */
@Composable
fun EditorialVerseCardContent(
    payload: VerseShareCardPayload,
    cardTheme: VerseShareCardTheme,
    layout: VerseShareCardLayout,
    ratio: VerseShareCardRatio,
    includeSecondary: Boolean,
    includeTranslationName: Boolean,
    showWatermark: Boolean,
    fontStyle: VerseShareCardFontStyle = VerseShareCardFontStyle.SERIF,
    textSize: VerseShareCardTextSize = VerseShareCardTextSize.STANDARD,
    modifier: Modifier = Modifier,
) {
    val palette = paletteFor(cardTheme)
    val uiFontFamily = rememberHandadeulUiFontFamily()
    val primaryScriptFont = rememberHandadeulScriptureFontFamily(scriptTypeForLanguage(payload.primaryLanguageCode))
    val secondaryScriptFont = rememberHandadeulScriptureFontFamily(
        scriptTypeForLanguage(payload.secondaryLanguageCode ?: payload.primaryLanguageCode),
    )
    val isSans = fontStyle == VerseShareCardFontStyle.SANS
    val cardType = remember(uiFontFamily, primaryScriptFont, secondaryScriptFont, isSans) {
        handadeulShareCardTypography(
            uiFontFamily = uiFontFamily,
            primaryScriptureFont = primaryScriptFont,
            secondaryScriptureFont = secondaryScriptFont,
            isSans = isSans,
        )
    }

    val currentDensity = LocalDensity.current
    val fixedCardDensity = remember(currentDensity.density) {
        Density(density = currentDensity.density, fontScale = 1f)
    }

    val isMultiVerse = payload.verses.size > 1
    val hasSecondary = includeSecondary && payload.hasSecondaryText
    val referenceText = remember(payload, includeSecondary) {
        VerseShareCardFormatter.formatReference(payload, includeSecondary)
    }
    val subtitleText = remember(payload, includeSecondary, includeTranslationName) {
        if (includeTranslationName) {
            VerseShareCardFormatter.formatTranslationSubtitle(payload, includeSecondary)
        } else {
            ""
        }
    }
    val textAlignment = when {
        layout == VerseShareCardLayout.BOOK -> TextAlign.Start
        isMultiVerse -> TextAlign.Start
        else -> TextAlign.Center
    }
    val primaryLineBreak = if (!isMultiVerse && layout != VerseShareCardLayout.BOOK) {
        LineBreak.Heading
    } else {
        LineBreak.Paragraph
    }

    CompositionLocalProvider(LocalDensity provides fixedCardDensity) {
        val textMeasurer = rememberTextMeasurer()
        val density = LocalDensity.current

        BoxWithConstraints(modifier = modifier) {
            val widthScale = (maxWidth.value / HandadeulSizes.shareCardCanonicalWidth.value)
                .coerceIn(0.54f, 1.35f)
            val cardWidthPx = with(density) { maxWidth.toPx().toInt() }.coerceAtLeast(1)
            val cardHeightPx = with(density) { maxHeight.toPx().toInt() }.coerceAtLeast(1)

            val outerInset = HandadeulSizes.shareCardOuterMatInset * widthScale
            val innerPadH = when (layout) {
                VerseShareCardLayout.POSTCARD -> HandadeulSizes.shareCardInnerSheetPadding * widthScale
                VerseShareCardLayout.ARCH -> HandadeulSizes.shareCardArchInnerPadding * widthScale
                VerseShareCardLayout.FRAMED -> HandadeulSizes.shareCardFramedInnerPadding * widthScale
                VerseShareCardLayout.BOOK -> HandadeulSizes.shareCardMarginLarge * widthScale
            }
            val innerPadV = when (layout) {
                VerseShareCardLayout.FRAMED -> HandadeulSizes.shareCardFramedInnerPadding * widthScale
                else -> HandadeulSizes.shareCardInnerSheetPadding * widthScale
            }
            val archInnerHairlineInset = HandadeulSizes.shareCardArchInnerHairlineInset * widthScale
            val archClearance = HandadeulSizes.shareCardArchClearance * widthScale
            val crownDiamondSize = HandadeulSizes.shareCardDividerDiamondSize * widthScale
            val archGeometry = VerseShareCardFormatter.computeArchGeometry(
                archWidthDp = (maxWidth.value - outerInset.value * 2f).coerceAtLeast(1f),
                archHeightDp = (maxHeight.value - outerInset.value * 2f).coerceAtLeast(1f),
                innerPadHDp = innerPadH.value,
                clearanceDp = archClearance.value,
                innerHairlineInsetDp = archInnerHairlineInset.value,
                crownDiamondSizeDp = crownDiamondSize.value,
            )
            val archRadius = HandadeulSizes.shareCardUnitDp * archGeometry.archRadiusDp
            val archInnerRadius = HandadeulSizes.shareCardUnitDp * archGeometry.innerRadiusDp
            val archSafeTop = HandadeulSizes.shareCardUnitDp * archGeometry.safeTopPaddingDp
            val archCrownDiamondTop = HandadeulSizes.shareCardUnitDp * archGeometry.crownDiamondTopDp

            val bookSpinePad = (HandadeulSizes.shareCardBookSpineWidth + HandadeulSpacing.md) * widthScale
            val sectionGap = HandadeulSpacing.md * widthScale
            val smallGap = HandadeulSpacing.sm * widthScale
            val tinyGap = HandadeulSpacing.xxs * widthScale
            val verseGap = HandadeulSizes.shareCardVerseGap * widthScale
            val safetyGap = HandadeulSizes.shareCardMinSafetyGap * widthScale

            val citationStyle = cardType.citation.copy(
                fontSize = cardType.citation.fontSize * widthScale,
                lineHeight = cardType.citation.lineHeight * widthScale,
            )
            val subtitleStyle = cardType.translationSub.copy(
                fontSize = cardType.translationSub.fontSize * widthScale,
                lineHeight = cardType.translationSub.lineHeight * widthScale,
            )
            val watermarkStyle = cardType.watermark.copy(
                fontSize = cardType.watermark.fontSize * widthScale,
                lineHeight = cardType.watermark.lineHeight * widthScale,
            )
            val quoteStyle = cardType.quoteMark.copy(
                fontSize = cardType.quoteMark.fontSize * widthScale,
                lineHeight = cardType.quoteMark.lineHeight * widthScale,
            )

            val horizontalChromeDp: Dp = when (layout) {
                VerseShareCardLayout.POSTCARD,
                VerseShareCardLayout.ARCH,
                VerseShareCardLayout.FRAMED,
                -> (outerInset + innerPadH) * 2
                VerseShareCardLayout.BOOK -> (innerPadH * 2) + bookSpinePad
            }
            val textAreaWidthPx = (cardWidthPx - with(density) { horizontalChromeDp.toPx().toInt() }).coerceAtLeast(1)

            val desiredScale = VerseShareCardFormatter.computeTargetTypographyScale(
                ratio = ratio,
                textSize = textSize,
                cardWidthDp = maxWidth.value,
                canonicalWidthDp = HandadeulSizes.shareCardCanonicalWidth.value,
            )
            val minScale = (widthScale * 0.42f).coerceAtLeast(0.28f)

            val fitScale = remember(
                payload,
                hasSecondary,
                layout,
                ratio,
                textSize,
                cardType,
                fixedCardDensity,
                textAreaWidthPx,
                cardHeightPx,
                showWatermark,
                includeTranslationName,
                referenceText,
                subtitleText,
                archGeometry,
            ) {
                val widthConstraints = Constraints(maxWidth = textAreaWidthPx)
                val smallGapPx = with(density) { smallGap.toPx().toInt() }
                val watermarkMeasure = if (showWatermark) {
                    textMeasurer.measure(
                        text = AnnotatedString("한다들성경"),
                        style = watermarkStyle,
                        constraints = widthConstraints,
                    ).size
                } else {
                    null
                }
                val citationWidthPx = if (layout == VerseShareCardLayout.BOOK && watermarkMeasure != null) {
                    (textAreaWidthPx - watermarkMeasure.width - smallGapPx).coerceAtLeast(1)
                } else {
                    textAreaWidthPx
                }
                val citationConstraints = Constraints(maxWidth = citationWidthPx)
                val citationHeightPx = textMeasurer.measure(
                    text = AnnotatedString(referenceText),
                    style = citationStyle,
                    constraints = citationConstraints,
                ).size.height
                val subtitleHeightPx = if (subtitleText.isNotBlank()) {
                    textMeasurer.measure(
                        text = AnnotatedString(subtitleText),
                        style = subtitleStyle,
                        constraints = citationConstraints,
                    ).size.height + with(density) { tinyGap.toPx().toInt() }
                } else {
                    0
                }
                val watermarkHeightPx = if (watermarkMeasure != null) {
                    watermarkMeasure.height + smallGapPx
                } else {
                    0
                }
                val quoteChromePx = if (layout == VerseShareCardLayout.POSTCARD) {
                    textMeasurer.measure(
                        text = AnnotatedString("“"),
                        style = quoteStyle,
                        constraints = widthConstraints,
                    ).size.height + smallGapPx
                } else {
                    0
                }
                val dividerChromePx = with(density) {
                    (crownDiamondSize + sectionGap + smallGap).toPx().toInt()
                }
                val topBottomChromePx = when (layout) {
                    VerseShareCardLayout.POSTCARD -> with(density) { ((outerInset + innerPadV) * 2 + safetyGap).toPx().toInt() } +
                        quoteChromePx + dividerChromePx + citationHeightPx + subtitleHeightPx + watermarkHeightPx
                    VerseShareCardLayout.ARCH -> with(density) { ((outerInset * 2) + archSafeTop + innerPadV + safetyGap).toPx().toInt() } +
                        dividerChromePx + citationHeightPx + subtitleHeightPx + watermarkHeightPx
                    VerseShareCardLayout.FRAMED -> with(density) { ((outerInset + innerPadV) * 2 + safetyGap).toPx().toInt() } +
                        dividerChromePx + citationHeightPx + subtitleHeightPx + watermarkHeightPx
                    VerseShareCardLayout.BOOK -> with(density) { ((innerPadV * 2) + sectionGap + smallGap + safetyGap).toPx().toInt() } +
                        maxOf(citationHeightPx + subtitleHeightPx, watermarkHeightPx)
                }
                val availableTextHeightPx = (cardHeightPx - topBottomChromePx).coerceAtLeast(1)
                val secondaryGapPx = if (hasSecondary) with(density) { sectionGap.toPx().toInt() } else 0
                val verseGapPx = with(density) { verseGap.toPx().toInt() }

                fun measureBlockHeight(lines: List<AnnotatedString>, style: TextStyle): Int {
                    if (lines.isEmpty()) return 0
                    var total = 0
                    lines.forEachIndexed { idx, line ->
                        if (idx > 0) total += verseGapPx
                        total += textMeasurer.measure(
                            text = line,
                            style = style,
                            constraints = widthConstraints,
                        ).size.height
                    }
                    return total
                }

                fun fitsAt(scale: Float): Boolean {
                    val pStyle = cardType.primaryVerse.copy(
                        fontSize = cardType.primaryVerse.fontSize * scale,
                        lineHeight = cardType.primaryVerse.lineHeight * scale,
                        lineBreak = primaryLineBreak,
                    )
                    val pLines = buildVerseAnnotatedLines(
                        verses = payload.verses,
                        isPrimary = true,
                        showVerseNumbers = isMultiVerse,
                        uiFontFamily = uiFontFamily,
                        numberColor = palette.accentInk,
                        bodyFontSize = pStyle.fontSize,
                    )
                    val pHeight = measureBlockHeight(pLines, pStyle)

                    val sHeight = if (hasSecondary) {
                        val sStyle = cardType.secondaryVerse.copy(
                            fontSize = cardType.secondaryVerse.fontSize * scale,
                            lineHeight = cardType.secondaryVerse.lineHeight * scale,
                        )
                        val sLines = buildVerseAnnotatedLines(
                            verses = payload.verses,
                            isPrimary = false,
                            showVerseNumbers = isMultiVerse,
                            uiFontFamily = uiFontFamily,
                            numberColor = palette.mutedInk,
                            bodyFontSize = sStyle.fontSize,
                        )
                        measureBlockHeight(sLines, sStyle)
                    } else {
                        0
                    }
                    return pHeight + secondaryGapPx + sHeight <= availableTextHeightPx
                }

                if (fitsAt(desiredScale)) {
                    desiredScale
                } else {
                    var low = minScale
                    var high = desiredScale
                    var best = minScale
                    repeat(10) {
                        val mid = (low + high) / 2f
                        if (fitsAt(mid)) {
                            best = mid
                            low = mid
                        } else {
                            high = mid
                        }
                    }
                    best
                }
            }

            val primaryStyle = cardType.primaryVerse.copy(
                fontSize = cardType.primaryVerse.fontSize * fitScale,
                lineHeight = cardType.primaryVerse.lineHeight * fitScale,
                lineBreak = primaryLineBreak,
            )
            val secondaryStyle = cardType.secondaryVerse.copy(
                fontSize = cardType.secondaryVerse.fontSize * fitScale,
                lineHeight = cardType.secondaryVerse.lineHeight * fitScale,
            )
            val primaryLines = remember(payload, isMultiVerse, uiFontFamily, palette, primaryStyle.fontSize) {
                buildVerseAnnotatedLines(
                    verses = payload.verses,
                    isPrimary = true,
                    showVerseNumbers = isMultiVerse,
                    uiFontFamily = uiFontFamily,
                    numberColor = palette.accentInk,
                    bodyFontSize = primaryStyle.fontSize,
                )
            }
            val secondaryLines = remember(payload, hasSecondary, isMultiVerse, uiFontFamily, palette, secondaryStyle.fontSize) {
                if (!hasSecondary) {
                    emptyList()
                } else {
                    buildVerseAnnotatedLines(
                        verses = payload.verses,
                        isPrimary = false,
                        showVerseNumbers = isMultiVerse,
                        uiFontFamily = uiFontFamily,
                        numberColor = palette.mutedInk,
                        bodyFontSize = secondaryStyle.fontSize,
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                AtmosphericCardBackground(
                    palette = palette,
                    widthScale = widthScale,
                )

                when (layout) {
                    VerseShareCardLayout.POSTCARD -> {
                        PostcardVerseLayout(
                            palette = palette,
                            widthScale = widthScale,
                            outerInset = outerInset,
                            innerPadH = innerPadH,
                            innerPadV = innerPadV,
                            sectionGap = sectionGap,
                            smallGap = smallGap,
                            tinyGap = tinyGap,
                            verseGap = verseGap,
                            primaryLines = primaryLines,
                            secondaryLines = secondaryLines,
                            primaryStyle = primaryStyle,
                            secondaryStyle = secondaryStyle,
                            quoteStyle = quoteStyle,
                            citationStyle = citationStyle,
                            subtitleStyle = subtitleStyle,
                            watermarkStyle = watermarkStyle,
                            textAlignment = textAlignment,
                            referenceText = referenceText,
                            subtitleText = subtitleText,
                            showWatermark = showWatermark,
                        )
                    }

                    VerseShareCardLayout.ARCH -> {
                        ArchVerseLayout(
                            palette = palette,
                            widthScale = widthScale,
                            outerInset = outerInset,
                            archRadius = archRadius,
                            archInnerRadius = archInnerRadius,
                            archInnerHairlineInset = archInnerHairlineInset,
                            archSafeTop = archSafeTop,
                            crownDiamondTop = archCrownDiamondTop,
                            crownDiamondSize = crownDiamondSize,
                            innerPadH = innerPadH,
                            innerPadV = innerPadV,
                            sectionGap = sectionGap,
                            smallGap = smallGap,
                            tinyGap = tinyGap,
                            verseGap = verseGap,
                            primaryLines = primaryLines,
                            secondaryLines = secondaryLines,
                            primaryStyle = primaryStyle,
                            secondaryStyle = secondaryStyle,
                            citationStyle = citationStyle,
                            subtitleStyle = subtitleStyle,
                            watermarkStyle = watermarkStyle,
                            textAlignment = textAlignment,
                            referenceText = referenceText,
                            subtitleText = subtitleText,
                            showWatermark = showWatermark,
                        )
                    }

                    VerseShareCardLayout.FRAMED -> {
                        FramedVerseLayout(
                            palette = palette,
                            widthScale = widthScale,
                            outerInset = outerInset,
                            innerPadH = innerPadH,
                            innerPadV = innerPadV,
                            sectionGap = sectionGap,
                            smallGap = smallGap,
                            tinyGap = tinyGap,
                            verseGap = verseGap,
                            primaryLines = primaryLines,
                            secondaryLines = secondaryLines,
                            primaryStyle = primaryStyle,
                            secondaryStyle = secondaryStyle,
                            citationStyle = citationStyle,
                            subtitleStyle = subtitleStyle,
                            watermarkStyle = watermarkStyle,
                            textAlignment = textAlignment,
                            referenceText = referenceText,
                            subtitleText = subtitleText,
                            showWatermark = showWatermark,
                        )
                    }

                    VerseShareCardLayout.BOOK -> {
                        BookVerseLayout(
                            palette = palette,
                            widthScale = widthScale,
                            innerPadH = innerPadH,
                            innerPadV = innerPadV,
                            sectionGap = sectionGap,
                            smallGap = smallGap,
                            tinyGap = tinyGap,
                            verseGap = verseGap,
                            primaryLines = primaryLines,
                            secondaryLines = secondaryLines,
                            primaryStyle = primaryStyle,
                            secondaryStyle = secondaryStyle,
                            citationStyle = citationStyle,
                            subtitleStyle = subtitleStyle,
                            watermarkStyle = watermarkStyle,
                            referenceText = referenceText,
                            subtitleText = subtitleText,
                            showWatermark = showWatermark,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PostcardVerseLayout(
    palette: HandadeulShareCardPaletteColors,
    widthScale: Float,
    outerInset: Dp,
    innerPadH: Dp,
    innerPadV: Dp,
    sectionGap: Dp,
    smallGap: Dp,
    tinyGap: Dp,
    verseGap: Dp,
    primaryLines: List<AnnotatedString>,
    secondaryLines: List<AnnotatedString>,
    primaryStyle: TextStyle,
    secondaryStyle: TextStyle,
    quoteStyle: TextStyle,
    citationStyle: TextStyle,
    subtitleStyle: TextStyle,
    watermarkStyle: TextStyle,
    textAlignment: TextAlign,
    referenceText: String,
    subtitleText: String,
    showWatermark: Boolean,
) {
    val sheetShape = RoundedCornerShape(HandadeulRadii.sm)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(outerInset)
            .clip(sheetShape)
            .background(palette.innerSheet)
            .border(
                width = HandadeulSizes.shareCardFrameHairline,
                color = palette.hairline,
                shape = sheetShape,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = innerPadH, vertical = innerPadV),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "“",
                style = quoteStyle,
                color = palette.accentInk.copy(alpha = 0.44f),
            )
            Spacer(modifier = Modifier.height(smallGap))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    VerseLinesBlock(
                        lines = primaryLines,
                        style = primaryStyle,
                        color = palette.primaryInk,
                        textAlign = textAlignment,
                        verseGap = verseGap,
                    )
                    if (secondaryLines.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(sectionGap))
                        VerseLinesBlock(
                            lines = secondaryLines,
                            style = secondaryStyle,
                            color = palette.secondaryInk,
                            textAlign = textAlignment,
                            verseGap = verseGap,
                        )
                    }

                    Spacer(modifier = Modifier.height(sectionGap))
                    EditorialDividerOrnament(
                        accentColor = palette.accentInk,
                        hairlineColor = palette.hairline,
                        widthScale = widthScale,
                    )
                    Spacer(modifier = Modifier.height(smallGap))

                    Text(
                        text = referenceText,
                        style = citationStyle,
                        color = palette.mutedInk,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitleText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(tinyGap))
                        Text(
                            text = subtitleText,
                            style = subtitleStyle,
                            color = palette.mutedInk.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (showWatermark) {
                Spacer(modifier = Modifier.height(smallGap))
                Text(
                    text = "한다들성경",
                    style = watermarkStyle,
                    color = palette.watermarkInk,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ArchVerseLayout(
    palette: HandadeulShareCardPaletteColors,
    widthScale: Float,
    outerInset: Dp,
    archRadius: Dp,
    archInnerRadius: Dp,
    archInnerHairlineInset: Dp,
    archSafeTop: Dp,
    crownDiamondTop: Dp,
    crownDiamondSize: Dp,
    innerPadH: Dp,
    innerPadV: Dp,
    sectionGap: Dp,
    smallGap: Dp,
    tinyGap: Dp,
    verseGap: Dp,
    primaryLines: List<AnnotatedString>,
    secondaryLines: List<AnnotatedString>,
    primaryStyle: TextStyle,
    secondaryStyle: TextStyle,
    citationStyle: TextStyle,
    subtitleStyle: TextStyle,
    watermarkStyle: TextStyle,
    textAlignment: TextAlign,
    referenceText: String,
    subtitleText: String,
    showWatermark: Boolean,
) {
    val archShape = RoundedCornerShape(
        topStart = archRadius,
        topEnd = archRadius,
        bottomEnd = HandadeulRadii.sm,
        bottomStart = HandadeulRadii.sm,
    )
    val innerArchShape = RoundedCornerShape(
        topStart = archInnerRadius,
        topEnd = archInnerRadius,
        bottomEnd = HandadeulRadii.xs,
        bottomStart = HandadeulRadii.xs,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(outerInset)
            .clip(archShape)
            .background(palette.innerSheet)
            .border(
                width = HandadeulSizes.shareCardFrameHairline,
                color = palette.hairline,
                shape = archShape,
            ),
    ) {
        // 동심 내부 아치 헤어라인 (computeArchGeometry에 inset 이미 반영됨)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(archInnerHairlineInset)
                .border(
                    width = HandadeulSizes.shareCardFrameHairline,
                    color = palette.hairline.copy(alpha = 0.45f),
                    shape = innerArchShape,
                ),
        )

        // 아치 꼭대기 크라운 다이아몬드 (본문 컬럼과 분리 배치)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = crownDiamondTop)
                .size(crownDiamondSize)
                .graphicsLayer { rotationZ = 45f }
                .background(palette.accentInk.copy(alpha = 0.65f)),
        )

        // 본문 & 출처 & 내부 하단 고정 워터마크 슬롯 (항상 4면 대칭 외곽 매트 유지)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadH,
                    end = innerPadH,
                    top = archSafeTop,
                    bottom = innerPadV,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    VerseLinesBlock(
                        lines = primaryLines,
                        style = primaryStyle,
                        color = palette.primaryInk,
                        textAlign = textAlignment,
                        verseGap = verseGap,
                    )
                    if (secondaryLines.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(sectionGap))
                        VerseLinesBlock(
                            lines = secondaryLines,
                            style = secondaryStyle,
                            color = palette.secondaryInk,
                            textAlign = textAlignment,
                            verseGap = verseGap,
                        )
                    }

                    Spacer(modifier = Modifier.height(sectionGap))
                    EditorialDividerOrnament(
                        accentColor = palette.accentInk,
                        hairlineColor = palette.hairline,
                        widthScale = widthScale,
                    )
                    Spacer(modifier = Modifier.height(smallGap))

                    Text(
                        text = referenceText,
                        style = citationStyle,
                        color = palette.mutedInk,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitleText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(tinyGap))
                        Text(
                            text = subtitleText,
                            style = subtitleStyle,
                            color = palette.mutedInk.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (showWatermark) {
                Spacer(modifier = Modifier.height(smallGap))
                Text(
                    text = "한다들성경",
                    style = watermarkStyle,
                    color = palette.watermarkInk,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun FramedVerseLayout(
    palette: HandadeulShareCardPaletteColors,
    widthScale: Float,
    outerInset: Dp,
    innerPadH: Dp,
    innerPadV: Dp,
    sectionGap: Dp,
    smallGap: Dp,
    tinyGap: Dp,
    verseGap: Dp,
    primaryLines: List<AnnotatedString>,
    secondaryLines: List<AnnotatedString>,
    primaryStyle: TextStyle,
    secondaryStyle: TextStyle,
    citationStyle: TextStyle,
    subtitleStyle: TextStyle,
    watermarkStyle: TextStyle,
    textAlignment: TextAlign,
    referenceText: String,
    subtitleText: String,
    showWatermark: Boolean,
) {
    val bracketLen = HandadeulSizes.shareCardCornerBracketLength * widthScale
    val bracketInset = HandadeulSizes.shareCardCornerBracketInset * widthScale
    val strokeWidth = HandadeulSizes.shareCardFrameHairline

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(outerInset)
            .border(
                width = strokeWidth,
                color = palette.hairline,
                shape = RoundedCornerShape(HandadeulRadii.xs),
            )
            .drawBehind {
                val len = bracketLen.toPx()
                val inset = bracketInset.toPx()
                val strokePx = strokeWidth.toPx() * 1.6f
                val color = palette.accentInk.copy(alpha = 0.58f)
                // 좌상단 브래킷
                drawLine(color, Offset(inset, inset), Offset(inset + len, inset), strokePx)
                drawLine(color, Offset(inset, inset), Offset(inset, inset + len), strokePx)
                // 우상단 브래킷
                drawLine(color, Offset(size.width - inset, inset), Offset(size.width - inset - len, inset), strokePx)
                drawLine(color, Offset(size.width - inset, inset), Offset(size.width - inset, inset + len), strokePx)
                // 좌하단 브래킷
                drawLine(color, Offset(inset, size.height - inset), Offset(inset + len, size.height - inset), strokePx)
                drawLine(color, Offset(inset, size.height - inset), Offset(inset, size.height - inset - len), strokePx)
                // 우하단 브래킷
                drawLine(color, Offset(size.width - inset, size.height - inset), Offset(size.width - inset - len, size.height - inset), strokePx)
                drawLine(color, Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - len), strokePx)
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = innerPadH, vertical = innerPadV),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    VerseLinesBlock(
                        lines = primaryLines,
                        style = primaryStyle,
                        color = palette.primaryInk,
                        textAlign = textAlignment,
                        verseGap = verseGap,
                    )
                    if (secondaryLines.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(sectionGap))
                        VerseLinesBlock(
                            lines = secondaryLines,
                            style = secondaryStyle,
                            color = palette.secondaryInk,
                            textAlign = textAlignment,
                            verseGap = verseGap,
                        )
                    }

                    Spacer(modifier = Modifier.height(sectionGap))
                    EditorialDividerOrnament(
                        accentColor = palette.accentInk,
                        hairlineColor = palette.hairline,
                        widthScale = widthScale,
                    )
                    Spacer(modifier = Modifier.height(smallGap))

                    Text(
                        text = referenceText,
                        style = citationStyle,
                        color = palette.mutedInk,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitleText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(tinyGap))
                        Text(
                            text = subtitleText,
                            style = subtitleStyle,
                            color = palette.mutedInk.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (showWatermark) {
                Spacer(modifier = Modifier.height(smallGap))
                Text(
                    text = "한다들성경",
                    style = watermarkStyle,
                    color = palette.watermarkInk,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun BookVerseLayout(
    palette: HandadeulShareCardPaletteColors,
    widthScale: Float,
    innerPadH: Dp,
    innerPadV: Dp,
    sectionGap: Dp,
    smallGap: Dp,
    tinyGap: Dp,
    verseGap: Dp,
    primaryLines: List<AnnotatedString>,
    secondaryLines: List<AnnotatedString>,
    primaryStyle: TextStyle,
    secondaryStyle: TextStyle,
    citationStyle: TextStyle,
    subtitleStyle: TextStyle,
    watermarkStyle: TextStyle,
    referenceText: String,
    subtitleText: String,
    showWatermark: Boolean,
) {
    val spineWidth = HandadeulSizes.shareCardBookSpineWidth * widthScale
    val spineGap = HandadeulSpacing.md * widthScale

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = innerPadH, vertical = innerPadV),
        horizontalAlignment = Alignment.Start,
    ) {
        Spacer(modifier = Modifier.weight(0.75f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val strokePx = spineWidth.toPx()
                    val centerX = strokePx / 2f
                    drawLine(
                        color = palette.accentInk.copy(alpha = 0.60f),
                        start = Offset(centerX, 0f),
                        end = Offset(centerX, size.height),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round,
                    )
                }
                .padding(start = spineWidth + spineGap),
            horizontalAlignment = Alignment.Start,
        ) {
            VerseLinesBlock(
                lines = primaryLines,
                style = primaryStyle,
                color = palette.primaryInk,
                textAlign = TextAlign.Start,
                verseGap = verseGap,
            )
            if (secondaryLines.isNotEmpty()) {
                Spacer(modifier = Modifier.height(sectionGap))
                VerseLinesBlock(
                    lines = secondaryLines,
                    style = secondaryStyle,
                    color = palette.secondaryInk,
                    textAlign = TextAlign.Start,
                    verseGap = verseGap,
                )
            }
        }

        Spacer(modifier = Modifier.height(sectionGap))
        Box(
            modifier = Modifier
                .width(HandadeulSizes.shareCardRuleWidth * widthScale)
                .height(HandadeulSizes.shareCardFrameHairline)
                .background(palette.accentInk.copy(alpha = 0.55f)),
        )
        Spacer(modifier = Modifier.height(smallGap))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(tinyGap),
            ) {
                Text(
                    text = referenceText,
                    style = citationStyle,
                    color = palette.mutedInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitleText.isNotBlank()) {
                    Text(
                        text = subtitleText,
                        style = subtitleStyle,
                        color = palette.mutedInk.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (showWatermark) {
                Text(
                    text = "한다들성경",
                    style = watermarkStyle,
                    color = palette.watermarkInk,
                    maxLines = 1,
                    modifier = Modifier.padding(start = smallGap),
                )
            }
        }

        Spacer(modifier = Modifier.weight(0.65f))
    }
}

@Preview
@Composable
private fun VerseShareCardLightPreview() {
    HandadeulTheme(darkTheme = false) {
        VerseShareCardScreen(
            payload = VerseShareCardPayload(
                bookId = 1,
                bookName = "창세기",
                chapter = 1,
                verses = listOf(
                    ShareVerseLine(
                        verseNumber = 1,
                        primaryText = "태초에 하나님이 천지를 창조하시니라",
                        secondaryText = "起初，神創造天地。",
                    ),
                    ShareVerseLine(
                        verseNumber = 2,
                        primaryText = "땅이 혼돈하고 공허하며 흑암이 깊음 위에 있고 하나님의 영은 수면 위에 운행하시니라",
                        secondaryText = "地是空虛混沌，淵面黑暗；神的靈運行在水面上。",
                    ),
                ),
                primaryTranslationName = "개역개정",
                secondaryTranslationName = "和合本 (繁體)",
                secondaryBookName = "創世記",
                primaryLanguageCode = "ko",
                secondaryLanguageCode = "zh-Hant",
            ),
            onNavigateBack = {},
        )
    }
}

@Preview
@Composable
private fun VerseShareCardDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        VerseShareCardScreen(
            payload = VerseShareCardPayload(
                bookId = 20,
                bookName = "잠언",
                chapter = 16,
                verses = listOf(
                    ShareVerseLine(
                        verseNumber = 9,
                        primaryText = "사람이 마음으로 자기의 길을 계획할지라도 그 걸음을 인도하는 자는 여호와시니라",
                        secondaryText = "Хүн зүрхэндээ өөрийн замыг төлөвлөдөг ч түүний алхмуудыг ЭЗЭН удирддаг.",
                    ),
                ),
                primaryTranslationName = "개역개정",
                secondaryTranslationName = "Ариун Библи (MBS)",
                secondaryBookName = "Сургаалт үгс",
                primaryLanguageCode = "ko",
                secondaryLanguageCode = "mn",
            ),
            onNavigateBack = {},
        )
    }
}

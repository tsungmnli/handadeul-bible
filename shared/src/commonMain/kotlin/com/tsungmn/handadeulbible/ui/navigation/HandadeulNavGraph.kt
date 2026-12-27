package com.tsungmn.handadeulbible.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.FiveStepProgressBar
import com.tsungmn.handadeulbible.ui.components.GlobalMiniPlayer
import com.tsungmn.handadeulbible.ui.components.HandadeulBottomBar
import com.tsungmn.handadeulbible.ui.components.HandadeulButton
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulTab
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.ReadingPlanCard
import com.tsungmn.handadeulbible.ui.components.RecordingStatus
import com.tsungmn.handadeulbible.ui.components.SermonRecordingToolbar
import com.tsungmn.handadeulbible.ui.components.VerseBlock
import com.tsungmn.handadeulbible.ui.components.WorshipModeToggle
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_import_contacts
import handadeul_bible.shared.generated.resources.ic_mic
import handadeul_bible.shared.generated.resources.ic_music_note
import handadeul_bible.shared.generated.resources.ic_tune
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.painterResource

/**
 * Navigation Compose 타입 안전 라우트 정의
 */
@Serializable
sealed interface HandadeulRoute {
    @Serializable
    data object Home : HandadeulRoute

    @Serializable
    data object Bible : HandadeulRoute

    @Serializable
    data object Recording : HandadeulRoute

    @Serializable
    data object Hymn : HandadeulRoute

    @Serializable
    data object Appendix : HandadeulRoute

    @Serializable
    data object Settings : HandadeulRoute
}

fun HandadeulTab.toRoute(): HandadeulRoute = when (this) {
    HandadeulTab.HOME -> HandadeulRoute.Home
    HandadeulTab.BIBLE -> HandadeulRoute.Bible
    HandadeulTab.RECORDING -> HandadeulRoute.Recording
    HandadeulTab.HYMN -> HandadeulRoute.Hymn
}

fun HandadeulRoute.toTabOrNull(): HandadeulTab? = when (this) {
    HandadeulRoute.Home -> HandadeulTab.HOME
    HandadeulRoute.Bible -> HandadeulTab.BIBLE
    HandadeulRoute.Recording -> HandadeulTab.RECORDING
    HandadeulRoute.Hymn -> HandadeulTab.HYMN
    HandadeulRoute.Appendix, HandadeulRoute.Settings -> null
}

/**
 * 한다들성경 4탭 앱 셸 (Phase 1.4)
 * - GlobalAppState(테마·예배 모드·녹음 진행 상태·전역 미니 플레이어)를 최상위에서 호이스팅
 * - 시스템 인셋은 HandadeulTopBar / HandadeulBottomBar에서 개별 처리하므로 Scaffold 인셋은 0으로 설정
 */
@Composable
fun HandadeulAppShell(
    initialState: GlobalAppState = GlobalAppState(),
) {
    var appState by remember { mutableStateOf(initialState) }
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = appState.resolveDarkTheme(systemDark)
    val scriptureScale = appState.resolveScriptureScale()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val selectedTab: HandadeulTab? = when {
        currentDestination == null -> HandadeulTab.HOME
        currentDestination.hasRoute<HandadeulRoute.Home>() -> HandadeulTab.HOME
        currentDestination.hasRoute<HandadeulRoute.Bible>() -> HandadeulTab.BIBLE
        currentDestination.hasRoute<HandadeulRoute.Recording>() -> HandadeulTab.RECORDING
        currentDestination.hasRoute<HandadeulRoute.Hymn>() -> HandadeulTab.HYMN
        else -> null
    }

    fun navigateToTab(tab: HandadeulTab) {
        navController.navigate(tab.toRoute()) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    HandadeulTheme(darkTheme = effectiveDark) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (selectedTab != null) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        GlobalMiniPlayer(
                            visible = appState.miniPlayer.isVisible,
                            title = appState.miniPlayer.title,
                            subtitle = appState.miniPlayer.subtitle,
                            isPlaying = appState.miniPlayer.isPlaying,
                            supportsLyricMode = appState.miniPlayer.supportsLyricMode,
                            isWithLyrics = appState.miniPlayer.isWithLyrics,
                            onToggleLyricMode = {
                                appState = appState.copy(
                                    miniPlayer = appState.miniPlayer.copy(
                                        isWithLyrics = !appState.miniPlayer.isWithLyrics,
                                    ),
                                )
                            },
                            onTogglePlayPause = {
                                appState = appState.copy(
                                    miniPlayer = appState.miniPlayer.copy(
                                        isPlaying = !appState.miniPlayer.isPlaying,
                                    ),
                                )
                            },
                            onClose = {
                                appState = appState.copy(
                                    miniPlayer = appState.miniPlayer.copy(isVisible = false, isPlaying = false),
                                )
                            },
                            onOpenPlayer = { navigateToTab(HandadeulTab.HYMN) },
                        )
                        HandadeulBottomBar(
                            selectedTab = selectedTab,
                            onTabSelected = ::navigateToTab,
                            isRecordingActive = appState.isRecordingActive,
                        )
                    }
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = HandadeulRoute.Home,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                composable<HandadeulRoute.Home> {
                    HomeShellScreen(
                        isWorshipMode = appState.isWorshipMode,
                        scriptureScale = scriptureScale,
                        onToggleWorshipMode = {
                            appState = appState.copy(isWorshipMode = !appState.isWorshipMode)
                        },
                        onOpenSettings = { navController.navigate(HandadeulRoute.Settings) },
                        onOpenBible = { navigateToTab(HandadeulTab.BIBLE) },
                        onOpenRecording = { navigateToTab(HandadeulTab.RECORDING) },
                        onOpenAppendix = { navController.navigate(HandadeulRoute.Appendix) },
                    )
                }

                composable<HandadeulRoute.Bible> {
                    BibleShellScreen(
                        isWorshipMode = appState.isWorshipMode,
                        scriptureScale = scriptureScale,
                        onToggleWorshipMode = {
                            appState = appState.copy(isWorshipMode = !appState.isWorshipMode)
                        },
                    )
                }

                composable<HandadeulRoute.Recording> {
                    RecordingShellScreen(
                        isRecordingActive = appState.isRecordingActive,
                        onToggleRecording = {
                            appState = appState.copy(isRecordingActive = !appState.isRecordingActive)
                        },
                    )
                }

                composable<HandadeulRoute.Hymn> {
                    HymnShellScreen(
                        isMiniPlayerVisible = appState.miniPlayer.isVisible,
                        onStartSampleHymn = {
                            appState = appState.copy(
                                miniPlayer = MiniPlayerState(
                                    isVisible = true,
                                    title = "115장 기쁘다 구주 오셨네",
                                    subtitle = "새찬송가 · 샘플 미니 플레이어",
                                    isPlaying = true,
                                    supportsLyricMode = true,
                                    isWithLyrics = true,
                                ),
                            )
                        },
                    )
                }

                composable<HandadeulRoute.Appendix> {
                    AppendixShellScreen(
                        scriptureScale = scriptureScale,
                        onNavigateBack = { navController.popBackStack() },
                    )
                }

                composable<HandadeulRoute.Settings> {
                    SettingsShellScreen(
                        currentThemeMode = appState.themeMode,
                        isWorshipMode = appState.isWorshipMode,
                        onSelectThemeMode = { mode ->
                            appState = appState.copy(themeMode = mode)
                        },
                        onToggleWorshipMode = {
                            appState = appState.copy(isWorshipMode = !appState.isWorshipMode)
                        },
                        onNavigateBack = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeShellScreen(
    isWorshipMode: Boolean,
    scriptureScale: Float,
    onToggleWorshipMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBible: () -> Unit,
    onOpenRecording: () -> Unit,
    onOpenAppendix: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        HandadeulTopBar(
            title = "한다들",
            tintedBackground = true,
            actions = {
                WorshipModeToggle(
                    isWorshipMode = isWorshipMode,
                    onToggle = onToggleWorshipMode,
                )
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_tune),
                        contentDescription = "환경설정",
                        modifier = Modifier.size(HandadeulSizes.iconChrome),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(HandadeulSpacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
        ) {
            // 오늘의 말씀 카드 (Noto Serif)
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
                    modifier = Modifier.padding(HandadeulSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                ) {
                    Text(
                        text = "오늘의 말씀",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "사람이 마음으로 자기의 길을 계획할지라도 그 걸음을 인도하는 자는 여호와시니라",
                        style = HandadeulTheme.scriptureTypography.scriptureBody.copy(
                            fontSize = HandadeulTheme.scriptureTypography.scriptureBody.fontSize * scriptureScale,
                            lineHeight = HandadeulTheme.scriptureTypography.scriptureBody.lineHeight * scriptureScale,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "잠언 16장 9절",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        ClipChip(
                            text = "말씀 보기",
                            selected = true,
                            onClick = onOpenBible,
                        )
                    }
                }
            }

            // 통독 목표 배너 (#DEDAFE / primaryContainer)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HandadeulRadii.lg),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
            ) {
                Column(
                    modifier = Modifier.padding(HandadeulSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                ) {
                    Text(
                        text = "계획 세우고 함께 성경 통독해요!",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "설정한 통독 목표가 아직 없어요",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    FiveStepProgressBar(currentStep = 1, totalSteps = 3)
                }
            }

            // 1탭 설교 녹음 진입
            HandadeulButton(
                text = "설교 말씀 녹음하기",
                onClick = onOpenRecording,
                variant = HandadeulButtonVariant.Default,
                leadingIcon = Res.drawable.ic_mic,
            )

            // 부록 퀵버튼 (4탭 재구성에 따라 홈에서 바로 진입)
            HandadeulButton(
                text = "예배 부록 (사도신경·주기도문·십계명·교독문)",
                onClick = onOpenAppendix,
                variant = HandadeulButtonVariant.Default,
                leadingIcon = Res.drawable.ic_import_contacts,
            )
        }
    }
}

@Composable
private fun BibleShellScreen(
    isWorshipMode: Boolean,
    scriptureScale: Float,
    onToggleWorshipMode: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        HandadeulTopBar(
            title = "창세기 1장",
            actions = {
                WorshipModeToggle(
                    isWorshipMode = isWorshipMode,
                    onToggle = onToggleWorshipMode,
                )
            },
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HandadeulSpacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
        ) {
            VerseBlock(
                verseNumber = 1,
                primaryText = "태초에 하나님이 천지를 창조하시니라",
                secondaryText = "Эхэнд Бурхан тэнгэр ба газрыг бүтээжээ.",
                isBookmarked = true,
                relatedSermonCount = 2,
                fontScaleMultiplier = scriptureScale,
            )
            VerseBlock(
                verseNumber = 2,
                primaryText = "땅이 혼돈하고 공허하며 흑암이 깊음 위에 있고 하나님의 영은 수면 위에 운행하시니라",
                secondaryText = "Газар нь хэлбэржээгүй, хоосон төдийгүй оёоргүй гүний гадаргууд харанхуй бүрхэж байлаа.",
                isHighlighted = true,
                fontScaleMultiplier = scriptureScale,
            )
            VerseBlock(
                verseNumber = 10,
                primaryText = "그들은 조각목으로 궤를 짜되 길이는 두 규빗 반, 너비는 한 규빗 반, 높이는 한 규빗 반이 되게 하고",
                hasVisualMedia = true,
                fontScaleMultiplier = scriptureScale,
                onVisualMediaClick = {},
            )
            Spacer(modifier = Modifier.height(HandadeulSpacing.lg))
        }
    }
}

@Composable
private fun RecordingShellScreen(
    isRecordingActive: Boolean,
    onToggleRecording: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        HandadeulTopBar(title = "녹음")
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = HandadeulSpacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
        ) {
            if (isRecordingActive) {
                SermonRecordingToolbar(
                    status = RecordingStatus.Recording,
                    elapsedTimeText = "00:42",
                    onTogglePauseResume = onToggleRecording,
                    onStopClick = onToggleRecording,
                    onBookmarkTimestamp = {},
                )
            } else {
                HandadeulEmptyState(
                    iconRes = Res.drawable.ic_mic,
                    title = "녹음 파일이 없습니다",
                    description = "예배 중 1탭으로 바로 녹음을 시작하고, 본문과 기도제목을 나중에 정리해보세요.",
                    actionText = "녹음 상태 미리보기",
                    onActionClick = onToggleRecording,
                )
            }
        }
    }
}

@Composable
private fun HymnShellScreen(
    isMiniPlayerVisible: Boolean,
    onStartSampleHymn: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        HandadeulTopBar(
            title = "찬양",
            tintedBackground = true,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = HandadeulSpacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
        ) {
            HandadeulEmptyState(
                iconRes = Res.drawable.ic_music_note,
                title = "저작권 안전한 찬양 플레이어",
                description = "퍼블릭 도메인 찬송가와 개인 외부 링크(YouTube/Spotify)가 Phase 6에서 연결됩니다.",
                actionText = if (isMiniPlayerVisible) "미니 플레이어 재생 중" else "미니 플레이어 미리보기",
                onActionClick = onStartSampleHymn,
            )
        }
    }
}

@Composable
private fun AppendixShellScreen(
    scriptureScale: Float,
    onNavigateBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        HandadeulTopBar(
            title = "부록",
            tintedBackground = true,
            onNavigateBack = onNavigateBack,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(HandadeulSpacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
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
                    modifier = Modifier.padding(HandadeulSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                ) {
                    Text(
                        text = "사도신경",
                        style = HandadeulTheme.scriptureTypography.scriptureTitle.copy(
                            fontWeight = FontWeight.Normal,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "전능하사 천지를 만드신 하나님 아버지를 내가 믿사오며 그 외아들 우리 주 예수 그리스도를 믿사오니...",
                        style = HandadeulTheme.scriptureTypography.scriptureBody.copy(
                            fontSize = HandadeulTheme.scriptureTypography.scriptureBody.fontSize * scriptureScale,
                            lineHeight = HandadeulTheme.scriptureTypography.scriptureBody.lineHeight * scriptureScale,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsShellScreen(
    currentThemeMode: HandadeulThemeMode,
    isWorshipMode: Boolean,
    onSelectThemeMode: (HandadeulThemeMode) -> Unit,
    onToggleWorshipMode: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        HandadeulTopBar(
            title = "환경설정",
            onNavigateBack = onNavigateBack,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(HandadeulSpacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
        ) {
            ReadingPlanCard(
                title = "예배 모드",
                subtitle = "다크 톤 전환 및 성경 본문 글자 1단계 확대",
                selected = isWorshipMode,
                onClick = onToggleWorshipMode,
            )
            Text(
                text = "화면 테마",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = HandadeulSpacing.md),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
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
    }
}

@Preview
@Composable
private fun HandadeulAppShellLightPreview() {
    HandadeulAppShell(initialState = GlobalAppState(themeMode = HandadeulThemeMode.LIGHT))
}

@Preview
@Composable
private fun HandadeulAppShellDarkWorshipPreview() {
    HandadeulAppShell(
        initialState = GlobalAppState(
            isWorshipMode = true,
            isRecordingActive = true,
            miniPlayer = MiniPlayerState(
                isVisible = true,
                title = "115장 기쁘다 구주 오셨네",
                subtitle = "새찬송가",
                isPlaying = true,
                supportsLyricMode = true,
            ),
        ),
    )
}

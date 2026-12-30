package com.tsungmn.handadeulbible.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.tsungmn.handadeulbible.core.di.HandadeulContainer
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.GlobalMiniPlayer
import com.tsungmn.handadeulbible.ui.components.HandadeulBottomBar
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulTab
import com.tsungmn.handadeulbible.ui.components.HandadeulToastData
import com.tsungmn.handadeulbible.ui.components.HandadeulToastHost
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.ReadingPlanCard
import com.tsungmn.handadeulbible.ui.components.RecordingStatus
import com.tsungmn.handadeulbible.ui.components.SermonRecordingToolbar
import com.tsungmn.handadeulbible.ui.screens.bible.BibleActiveSheet
import com.tsungmn.handadeulbible.ui.screens.bible.BibleBookIntroScreen
import com.tsungmn.handadeulbible.ui.screens.bible.BibleScreen
import com.tsungmn.handadeulbible.ui.screens.bible.BibleSearchScreen
import com.tsungmn.handadeulbible.ui.screens.bible.BibleTranslationScreen
import com.tsungmn.handadeulbible.ui.screens.bible.BibleUiState
import com.tsungmn.handadeulbible.ui.screens.bible.BibleViewModel
import com.tsungmn.handadeulbible.ui.screens.home.HomeScreen
import com.tsungmn.handadeulbible.ui.screens.home.HomeViewModel
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_mic
import handadeul_bible.shared.generated.resources.ic_music_note
import kotlinx.serialization.Serializable

/**
 * Navigation Compose 타입 안전 라우트 정의
 */
@Serializable
sealed interface HandadeulRoute {
    @Serializable
    data object MainTabs : HandadeulRoute

    @Serializable
    data object Home : HandadeulRoute

    @Serializable
    data object Bible : HandadeulRoute

    @Serializable
    data object BibleSearch : HandadeulRoute

    @Serializable
    data object BibleTranslations : HandadeulRoute

    @Serializable
    data object BibleBookIntro : HandadeulRoute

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
    HandadeulRoute.MainTabs,
    HandadeulRoute.Appendix,
    HandadeulRoute.Settings,
    HandadeulRoute.BibleSearch,
    HandadeulRoute.BibleTranslations,
    HandadeulRoute.BibleBookIntro,
    -> null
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

    val repositories = remember { HandadeulContainer.provideRepositories() }
    val homeViewModel = remember(repositories) {
        HomeViewModel(
            contentRepository = repositories.content,
            userRepository = repositories.user,
        )
    }
    val bibleViewModel = remember(repositories) {
        BibleViewModel(
            contentRepository = repositories.content,
            userRepository = repositories.user,
        )
    }

    val navController = rememberNavController()
    var selectedTab by rememberSaveable { mutableStateOf(HandadeulTab.HOME) }
    val tabBackStack = remember { mutableStateListOf<HandadeulTab>() }
    var openSearchInQueryMode by remember { mutableStateOf(false) }
    var isBibleAutoScrolling by remember { mutableStateOf(false) }
    var stopAutoScrollSignal by remember { mutableIntStateOf(0) }
    var exitBackArmed by remember { mutableStateOf(false) }
    val tabStateHolder = rememberSaveableStateHolder()

    LaunchedEffect(exitBackArmed) {
        if (exitBackArmed) {
            kotlinx.coroutines.delay(2000L)
            exitBackArmed = false
        }
    }

    fun navigateToTab(tab: HandadeulTab) {
        if (tab == selectedTab) return
        if (tab == HandadeulTab.HOME) {
            tabBackStack.clear()
        } else if (tabBackStack.lastOrNull() != selectedTab) {
            tabBackStack.add(selectedTab)
        }
        selectedTab = tab
        exitBackArmed = false
    }

    HandadeulTheme(darkTheme = effectiveDark) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            NavHost(
                navController = navController,
                startDestination = HandadeulRoute.MainTabs,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { fadeIn(animationSpec = tween(durationMillis = 220)) },
                exitTransition = { fadeOut(animationSpec = tween(durationMillis = 220)) },
                popEnterTransition = { fadeIn(animationSpec = tween(durationMillis = 220)) },
                popExitTransition = { fadeOut(animationSpec = tween(durationMillis = 220)) },
            ) {
                composable<HandadeulRoute.MainTabs> {
                    val bibleUiState by bibleViewModel.uiState.collectAsState()
                    val bibleSuccess = (bibleUiState as? BibleUiState.Success)?.content
                    val isBibleVerseSelecting = selectedTab == HandadeulTab.BIBLE &&
                        (bibleSuccess?.selectedVerses?.isNotEmpty() == true)

                    // depth-0 통합 뒤로가기 계층:
                    // 1) 열린 시트 닫기 → 2) 구절 선택 해제 → 3) 자동 스크롤 중지 → 4) 탭 히스토리 복귀(홈) → 5) 더블 백 종료
                    PlatformBackHandler(enabled = !exitBackArmed) {
                        when {
                            selectedTab == HandadeulTab.BIBLE &&
                                bibleSuccess != null &&
                                bibleSuccess.activeSheet != BibleActiveSheet.None -> {
                                bibleViewModel.dismissSheet()
                            }

                            selectedTab == HandadeulTab.BIBLE &&
                                bibleSuccess != null &&
                                bibleSuccess.selectedVerses.isNotEmpty() -> {
                                bibleViewModel.clearSelection()
                            }

                            selectedTab == HandadeulTab.BIBLE && isBibleAutoScrolling -> {
                                stopAutoScrollSignal++
                            }

                            selectedTab != HandadeulTab.HOME -> {
                                selectedTab = if (tabBackStack.isNotEmpty()) {
                                    tabBackStack.removeAt(tabBackStack.lastIndex)
                                } else {
                                    HandadeulTab.HOME
                                }
                            }

                            else -> {
                                exitBackArmed = true
                            }
                        }
                    }

                    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        Crossfade(
                            targetState = selectedTab,
                            animationSpec = tween(durationMillis = 220),
                            label = "MainTabCrossfade",
                            modifier = Modifier.fillMaxSize(),
                        ) { tab ->
                            tabStateHolder.SaveableStateProvider(key = tab) {
                                when (tab) {
                                    HandadeulTab.HOME -> {
                                        val homeUiState by homeViewModel.uiState.collectAsState()
                                        HomeScreen(
                                            uiState = homeUiState,
                                            scriptureScale = scriptureScale,
                                            onOpenSettings = { navController.navigate(HandadeulRoute.Settings) },
                                            onOpenDailyVerse = { dailyVerse ->
                                                bibleViewModel.openPassage(
                                                    bookId = dailyVerse.bookId,
                                                    chapter = dailyVerse.chapter,
                                                    targetVerse = dailyVerse.verse,
                                                )
                                                navigateToTab(HandadeulTab.BIBLE)
                                            },
                                            onOpenReadingPlan = { navigateToTab(HandadeulTab.BIBLE) },
                                            onStartRecording = {
                                                appState = appState.copy(isRecordingActive = true)
                                                navigateToTab(HandadeulTab.RECORDING)
                                            },
                                            onOpenRecentSermon = { navigateToTab(HandadeulTab.RECORDING) },
                                            onOpenSearchHistory = {
                                                openSearchInQueryMode = true
                                                bibleViewModel.onQuickJumpQueryChanged("")
                                                navController.navigate(HandadeulRoute.BibleSearch)
                                            },
                                            onOpenMemos = { navigateToTab(HandadeulTab.BIBLE) },
                                            onOpenBookmarks = { navigateToTab(HandadeulTab.BIBLE) },
                                            onOpenAppendix = { navController.navigate(HandadeulRoute.Appendix) },
                                            onRetry = { homeViewModel.refresh() },
                                        )
                                    }

                                    HandadeulTab.BIBLE -> {
                                        BibleScreen(
                                            uiState = bibleUiState,
                                            baseScriptureScale = scriptureScale,
                                            onOpenPassage = bibleViewModel::openPassage,
                                            onPreviousChapter = bibleViewModel::goToPreviousChapter,
                                            onNextChapter = bibleViewModel::goToNextChapter,
                                            onToggleVerseSelection = bibleViewModel::toggleVerseSelection,
                                            onClearSelection = bibleViewModel::clearSelection,
                                            onToggleBookmarkSelected = bibleViewModel::toggleBookmarkSelected,
                                            onApplyHighlightColor = bibleViewModel::applyHighlightColor,
                                            onSaveMemoForSelected = bibleViewModel::saveMemoForSelected,
                                            onBuildCopyTextForSelected = bibleViewModel::buildCopyTextForSelected,
                                            onIncreaseFontScale = bibleViewModel::increaseFontScale,
                                            onDecreaseFontScale = bibleViewModel::decreaseFontScale,
                                            onOpenSearchPage = {
                                                openSearchInQueryMode = false
                                                bibleViewModel.onQuickJumpQueryChanged("")
                                                navController.navigate(HandadeulRoute.BibleSearch)
                                            },
                                            onOpenSearchInQueryMode = {
                                                openSearchInQueryMode = true
                                                bibleViewModel.onQuickJumpQueryChanged("")
                                                navController.navigate(HandadeulRoute.BibleSearch)
                                            },
                                            onOpenTranslationsPage = {
                                                navController.navigate(HandadeulRoute.BibleTranslations)
                                            },
                                            onOpenBookIntroPage = {
                                                navController.navigate(HandadeulRoute.BibleBookIntro)
                                            },
                                            onOpenSheet = bibleViewModel::openSheet,
                                            onDismissSheet = bibleViewModel::dismissSheet,
                                            onClearSnackbar = bibleViewModel::clearSnackbar,
                                            onUndoSnackbar = bibleViewModel::executeSnackbarUndo,
                                            onShowMessage = bibleViewModel::showInfoSnackbar,
                                            onAutoScrollActiveChanged = { isBibleAutoScrolling = it },
                                            stopAutoScrollSignal = stopAutoScrollSignal,
                                            onRetry = bibleViewModel::retry,
                                        )
                                    }

                                    HandadeulTab.RECORDING -> {
                                        RecordingShellScreen(
                                            isRecordingActive = appState.isRecordingActive,
                                            onToggleRecording = {
                                                appState = appState.copy(isRecordingActive = !appState.isRecordingActive)
                                            },
                                        )
                                    }

                                    HandadeulTab.HYMN -> {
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
                                }
                            }
                        }

                        // 구절 선택/자동 스크롤 중에는 하단 4탭 바가 레이아웃 리사이즈 없이 오버레이로 자연스럽게 퇴장
                        val hideBottomBar = isBibleVerseSelecting ||
                            (selectedTab == HandadeulTab.BIBLE && isBibleAutoScrolling)
                        AnimatedVisibility(
                            visible = !hideBottomBar,
                            enter = slideInVertically(
                                animationSpec = tween(
                                    durationMillis = 220,
                                    delayMillis = 60,
                                    easing = FastOutSlowInEasing,
                                ),
                            ) { it } + fadeIn(
                                animationSpec = tween(durationMillis = 180, delayMillis = 60),
                            ),
                            exit = slideOutVertically(
                                animationSpec = tween(
                                    durationMillis = 180,
                                    easing = FastOutSlowInEasing,
                                ),
                            ) { it } + fadeOut(
                                animationSpec = tween(durationMillis = 150),
                            ),
                            modifier = Modifier.align(Alignment.BottomCenter),
                        ) {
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
                                            miniPlayer = appState.miniPlayer.copy(
                                                isVisible = false,
                                                isPlaying = false,
                                            ),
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

                        // 앱 종료 확인 토스트 (홈에서 1회 뒤로가기)
                        HandadeulToastHost(
                            toast = if (exitBackArmed) {
                                HandadeulToastData(message = "한 번 더 누르면 앱이 종료됩니다.")
                            } else null,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(
                                    start = HandadeulSpacing.md,
                                    end = HandadeulSpacing.md,
                                    bottom = HandadeulSizes.bottomBarHeight + navBarBottom + HandadeulSpacing.md,
                                ),
                        )
                    }
                }

                composable<HandadeulRoute.BibleSearch> {
                    PlatformBackHandler(enabled = true) { navController.popBackStack() }
                    val bibleUiState by bibleViewModel.uiState.collectAsState()
                    val success = (bibleUiState as? BibleUiState.Success)?.content
                    if (success != null) {
                        BibleSearchScreen(
                            currentBook = success.currentBook,
                            currentChapter = success.chapter,
                            books = success.availableBooks,
                            query = success.quickJumpQuery,
                            quickJumpMatch = success.quickJumpMatch,
                            searchResults = success.searchResults,
                            verseNumbersPreview = success.quickJumpVersesPreview,
                            onQueryChange = bibleViewModel::onQuickJumpQueryChanged,
                            onRequestVerseNumbers = bibleViewModel::loadVerseNumbersForQuickJump,
                            onSelectPassage = { bookId, chapter, verse ->
                                bibleViewModel.openPassage(bookId, chapter, verse)
                                navController.popBackStack()
                                navigateToTab(HandadeulTab.BIBLE)
                            },
                            onNavigateBack = { navController.popBackStack() },
                            initialSearchMode = openSearchInQueryMode,
                        )
                    } else {
                        HandadeulTopBar(
                            title = "성경 검색",
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }
                }

                composable<HandadeulRoute.BibleTranslations> {
                    PlatformBackHandler(enabled = true) { navController.popBackStack() }
                    val bibleUiState by bibleViewModel.uiState.collectAsState()
                    val success = (bibleUiState as? BibleUiState.Success)?.content
                    if (success != null) {
                        BibleTranslationScreen(
                            translations = success.availableTranslations,
                            primaryId = success.primaryTranslation.id,
                            secondaryId = success.secondaryTranslation?.id,
                            onSelectPrimary = bibleViewModel::selectPrimaryTranslation,
                            onSelectSecondary = bibleViewModel::selectSecondaryTranslation,
                            onSwapTranslations = bibleViewModel::swapTranslations,
                            onNavigateBack = { navController.popBackStack() },
                        )
                    } else {
                        HandadeulTopBar(
                            title = "성경 역본 선택",
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }
                }

                composable<HandadeulRoute.BibleBookIntro> {
                    PlatformBackHandler(enabled = true) { navController.popBackStack() }
                    val bibleUiState by bibleViewModel.uiState.collectAsState()
                    val success = (bibleUiState as? BibleUiState.Success)?.content
                    if (success != null) {
                        BibleBookIntroScreen(
                            bookName = success.currentBook.fullName,
                            introduction = success.bookIntroduction,
                            selectedLanguageCode = success.introLanguageCode,
                            onSwitchLanguage = bibleViewModel::switchIntroLanguage,
                            onNavigateBack = { navController.popBackStack() },
                        )
                    } else {
                        HandadeulTopBar(
                            title = "성경 이해하기",
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }
                }

                composable<HandadeulRoute.Appendix> {
                    PlatformBackHandler(enabled = true) { navController.popBackStack() }
                    AppendixShellScreen(
                        scriptureScale = scriptureScale,
                        onNavigateBack = { navController.popBackStack() },
                    )
                }

                composable<HandadeulRoute.Settings> {
                    PlatformBackHandler(enabled = true) { navController.popBackStack() }
                    SettingsShellScreen(
                        currentThemeMode = appState.themeMode,
                        isWorshipMode = appState.isWorshipMode,
                        baseScriptureScale = appState.baseScriptureScale,
                        onSelectThemeMode = { mode ->
                            appState = appState.copy(themeMode = mode)
                        },
                        onToggleWorshipMode = {
                            appState = appState.copy(isWorshipMode = !appState.isWorshipMode)
                        },
                        onSelectBaseScriptureScale = { scale ->
                            appState = appState.copy(baseScriptureScale = scale)
                        },
                        onNavigateBack = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordingShellScreen(
    isRecordingActive: Boolean,
    onToggleRecording: () -> Unit,
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        HandadeulTopBar(title = "녹음")
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = HandadeulSpacing.screenHorizontal,
                    end = HandadeulSpacing.screenHorizontal,
                    bottom = HandadeulSizes.bottomBarHeight + navBarBottom,
                ),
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
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        HandadeulTopBar(
            title = "찬양",
            tintedBackground = true,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = HandadeulSpacing.screenHorizontal,
                    end = HandadeulSpacing.screenHorizontal,
                    bottom = HandadeulSizes.bottomBarHeight + navBarBottom,
                ),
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
    ) {
        HandadeulTopBar(
            title = "부록",
            tintedBackground = true,
            onNavigateBack = onNavigateBack,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = HandadeulSpacing.screenHorizontal,
                    end = HandadeulSpacing.screenHorizontal,
                    top = HandadeulSpacing.screenHorizontal,
                    bottom = HandadeulSpacing.xl,
                ),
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
    baseScriptureScale: Float,
    onSelectThemeMode: (HandadeulThemeMode) -> Unit,
    onToggleWorshipMode: () -> Unit,
    onSelectBaseScriptureScale: (Float) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val fontScaleOptions = listOf(
        "작게" to 0.9f,
        "보통" to 1.0f,
        "크게" to 1.15f,
        "아주 크게" to 1.3f,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
    ) {
        HandadeulTopBar(
            title = "환경설정",
            onNavigateBack = onNavigateBack,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = HandadeulSpacing.screenHorizontal,
                    end = HandadeulSpacing.screenHorizontal,
                    top = HandadeulSpacing.screenHorizontal,
                    bottom = HandadeulSpacing.xl,
                ),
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
            Text(
                text = "기본 말씀 글자 크기",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = HandadeulSpacing.md),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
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

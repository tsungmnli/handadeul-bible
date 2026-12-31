package com.tsungmn.handadeulbible.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.tsungmn.handadeulbible.core.audio.RecorderState
import com.tsungmn.handadeulbible.core.audio.rememberMicrophonePermissionRequester
import com.tsungmn.handadeulbible.core.di.HandadeulContainer
import com.tsungmn.handadeulbible.core.network.LocalVaultCloudSyncService
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.core.platform.PlatformKeepScreenOn
import com.tsungmn.handadeulbible.core.platform.PlatformSystemBarsAppearance
import com.tsungmn.handadeulbible.core.platform.createPlatformBackupFileHandler
import com.tsungmn.handadeulbible.domain.BibleCopyFormatSettings
import com.tsungmn.handadeulbible.domain.UserPreferenceKeys
import com.tsungmn.handadeulbible.domain.backup.HandadeulBackupCodec
import com.tsungmn.handadeulbible.domain.backup.HandadeulMarkdownExporter
import com.tsungmn.handadeulbible.domain.loadCopyFormatSettings
import com.tsungmn.handadeulbible.domain.share.ShareVerseLine
import com.tsungmn.handadeulbible.domain.share.VerseShareCardPayload
import com.tsungmn.handadeulbible.domain.sync.CloudSyncAccount
import com.tsungmn.handadeulbible.domain.sync.CloudSyncProvider
import com.tsungmn.handadeulbible.domain.sync.CloudSyncUiState
import com.tsungmn.handadeulbible.ui.components.share.VerseShareCardScreen
import com.tsungmn.handadeulbible.domain.model.LanguageInfo
import com.tsungmn.handadeulbible.domain.model.TranslationInfo
import com.tsungmn.handadeulbible.domain.model.WorshipType
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.GlobalMiniPlayer
import com.tsungmn.handadeulbible.ui.components.HandadeulBottomBar
import com.tsungmn.handadeulbible.ui.components.HandadeulNavigationRail
import com.tsungmn.handadeulbible.ui.components.LocalBottomChromeInset
import com.tsungmn.handadeulbible.ui.components.LocalMiniPlayerInset
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulTab
import com.tsungmn.handadeulbible.ui.components.HandadeulToastData
import com.tsungmn.handadeulbible.ui.components.HandadeulToastHost
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.screens.appendix.AppendixScreen
import com.tsungmn.handadeulbible.ui.screens.appendix.AppendixViewModel
import com.tsungmn.handadeulbible.ui.screens.bible.BibleActiveSheet
import com.tsungmn.handadeulbible.ui.screens.bible.BibleBookIntroScreen
import com.tsungmn.handadeulbible.ui.screens.bible.BibleMemoEditorScreen
import com.tsungmn.handadeulbible.ui.screens.bible.BibleScreen
import com.tsungmn.handadeulbible.ui.screens.bible.BibleSearchPurpose
import com.tsungmn.handadeulbible.ui.screens.bible.BibleSearchScreen
import com.tsungmn.handadeulbible.ui.screens.bible.BibleTranslationScreen
import com.tsungmn.handadeulbible.ui.screens.bible.BibleUiState
import com.tsungmn.handadeulbible.ui.screens.bible.BibleViewModel
import com.tsungmn.handadeulbible.ui.screens.bible.SplitPaneTarget
import com.tsungmn.handadeulbible.ui.screens.bible.TranslationSlotSelection
import com.tsungmn.handadeulbible.ui.screens.home.HomeScreen
import com.tsungmn.handadeulbible.ui.screens.home.HomeViewModel
import com.tsungmn.handadeulbible.ui.screens.hymn.HymnFavoritesScreen
import com.tsungmn.handadeulbible.ui.screens.hymn.HymnLyricsScreen
import com.tsungmn.handadeulbible.ui.screens.hymn.HymnMainScreen
import com.tsungmn.handadeulbible.ui.screens.hymn.HymnPlaylistDetailScreen
import com.tsungmn.handadeulbible.ui.screens.hymn.HymnSearchScreen
import com.tsungmn.handadeulbible.ui.screens.hymn.HymnSheetViewerScreen
import com.tsungmn.handadeulbible.ui.screens.hymn.HymnViewModel
import com.tsungmn.handadeulbible.ui.screens.readingplan.ReadingPlanScreen
import com.tsungmn.handadeulbible.ui.screens.readingplan.ReadingPlanUiState
import com.tsungmn.handadeulbible.ui.screens.readingplan.ReadingPlanViewModel
import com.tsungmn.handadeulbible.ui.screens.readingplan.ReadingPlanWizardScreen
import com.tsungmn.handadeulbible.ui.screens.recording.ActiveRecordingScreen
import com.tsungmn.handadeulbible.ui.screens.recording.RecordingListUiState
import com.tsungmn.handadeulbible.ui.screens.recording.RecordingTabScreen
import com.tsungmn.handadeulbible.ui.screens.recording.RecordingViewModel
import com.tsungmn.handadeulbible.ui.screens.recording.SermonDetailScreen
import com.tsungmn.handadeulbible.ui.screens.settings.SettingsScreen
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulMotion
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_music_note
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlin.time.Clock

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
    data object BibleMemoEditor : HandadeulRoute

    @Serializable
    data object Recording : HandadeulRoute

    @Serializable
    data object ActiveRecording : HandadeulRoute

    @Serializable
    data class SermonDetail(val sermonId: String) : HandadeulRoute

    @Serializable
    data class BiblePassagePicker(val sermonId: String) : HandadeulRoute

    @Serializable
    data object Hymn : HandadeulRoute

    @Serializable
    data object HymnSearch : HandadeulRoute

    @Serializable
    data object HymnFavorites : HandadeulRoute

    @Serializable
    data object HymnSheetViewer : HandadeulRoute

    @Serializable
    data object HymnLyrics : HandadeulRoute

    @Serializable
    data class HymnPlaylistDetail(val playlistId: String) : HandadeulRoute

    @Serializable
    data object Appendix : HandadeulRoute

    @Serializable
    data object ReadingPlan : HandadeulRoute

    @Serializable
    data object ReadingPlanWizard : HandadeulRoute

    @Serializable
    data object Settings : HandadeulRoute

    @Serializable
    data object VerseShareCard : HandadeulRoute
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
    HandadeulRoute.BibleMemoEditor,
    HandadeulRoute.ActiveRecording,
    is HandadeulRoute.SermonDetail,
    is HandadeulRoute.BiblePassagePicker,
    HandadeulRoute.ReadingPlan,
    HandadeulRoute.ReadingPlanWizard,
    HandadeulRoute.VerseShareCard,
    HandadeulRoute.HymnSearch,
    HandadeulRoute.HymnFavorites,
    HandadeulRoute.HymnSheetViewer,
    HandadeulRoute.HymnLyrics,
    is HandadeulRoute.HymnPlaylistDetail,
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
    val homeViewModel = viewModel(key = "home") {
        HomeViewModel(
            contentRepository = repositories.content,
            userRepository = repositories.user,
        )
    }
    val bibleViewModel = viewModel(key = "bible") {
        BibleViewModel(
            contentRepository = repositories.content,
            userRepository = repositories.user,
        )
    }
    val recordingViewModel = viewModel(key = "recording") {
        RecordingViewModel(
            contentRepository = repositories.content,
            userRepository = repositories.user,
        )
    }
    val readingPlanViewModel = viewModel(key = "readingPlan") {
        ReadingPlanViewModel(
            contentRepository = repositories.content,
            userRepository = repositories.user,
        )
    }
    val appendixViewModel = viewModel(key = "appendix") {
        AppendixViewModel(
            contentRepository = repositories.content,
            initialLanguageCode = appState.uiLanguageCode,
        )
    }
    val hymnViewModel = viewModel(key = "hymn") {
        HymnViewModel(
            contentRepository = repositories.content,
            userRepository = repositories.user,
        )
    }
    val hymnUiState by hymnViewModel.uiState.collectAsStateWithLifecycle()
    val backupHandler = remember { createPlatformBackupFileHandler() }
    val cloudSyncService = remember(backupHandler) { LocalVaultCloudSyncService(backupHandler) }
    var cloudSyncState by remember { mutableStateOf(CloudSyncUiState()) }
    var savedBackupFiles by remember { mutableStateOf(backupHandler.listBackupFiles()) }
    var backupStatusMessage by remember { mutableStateOf<String?>(null) }
    var backupStatusIsError by remember { mutableStateOf(false) }

    val readingPlanUiState by readingPlanViewModel.uiState.collectAsStateWithLifecycle()
    val recorderSnapshot by recordingViewModel.recorderState.collectAsStateWithLifecycle()
    val playbackSnapshot by recordingViewModel.playbackState.collectAsStateWithLifecycle()
    val speechSnapshot by recordingViewModel.speechState.collectAsStateWithLifecycle()
    val recordingListState by recordingViewModel.listUiState.collectAsStateWithLifecycle()
    val activeDraft by recordingViewModel.activeDraft.collectAsStateWithLifecycle()
    val sermonDetailState by recordingViewModel.detailUiState.collectAsStateWithLifecycle()
    val isLiveRecording = recorderSnapshot.state == RecorderState.RECORDING ||
        recorderSnapshot.state == RecorderState.PAUSED

    val navController = rememberNavController()

    val requestMicPermission = rememberMicrophonePermissionRequester { granted ->
        if (granted) {
            recordingViewModel.startNewRecording(appState.uiLanguageCode)
        } else {
            recordingViewModel.onMicrophonePermissionDenied()
        }
        navController.navigate(HandadeulRoute.ActiveRecording)
    }

    fun startZeroFrictionRecording() {
        if (recordingViewModel.isRecordingInProgress() || recordingViewModel.hasMicrophonePermission()) {
            recordingViewModel.startNewRecording(appState.uiLanguageCode)
            navController.navigate(HandadeulRoute.ActiveRecording)
        } else {
            requestMicPermission()
        }
    }
    var selectedTab by rememberSaveable { mutableStateOf(HandadeulTab.HOME) }
    val tabBackStack = remember { mutableStateListOf<HandadeulTab>() }
    var openSearchInQueryMode by remember { mutableStateOf(false) }
    var isBibleAutoScrolling by remember { mutableStateOf(false) }
    var stopAutoScrollSignal by remember { mutableIntStateOf(0) }
    var exitBackArmed by remember { mutableStateOf(false) }
    val tabStateHolder = rememberSaveableStateHolder()
    val coroutineScope = rememberCoroutineScope()
    var prefClock by remember { mutableIntStateOf(1) }
    var availableLanguages by remember { mutableStateOf<List<LanguageInfo>>(emptyList()) }
    var availableTranslations by remember { mutableStateOf<List<TranslationInfo>>(emptyList()) }
    var copyFormatSettings by remember { mutableStateOf(BibleCopyFormatSettings()) }
    var activeSharePayload by remember { mutableStateOf<VerseShareCardPayload?>(null) }
    var isHymnMainPlayerVisible by remember { mutableStateOf(true) }
    var hymnScrollToTopTrigger by remember { mutableStateOf(0) }

    fun persistPreference(key: String, value: String) {
        prefClock += 1
        val ts = prefClock.toLong()
        coroutineScope.launch {
            repositories.user.setPreference(key, value, ts)
        }
    }

    LaunchedEffect(repositories) {
        runCatching {
            val savedTheme = repositories.user.getPreference(UserPreferenceKeys.THEME_MODE)
                ?.let { raw -> HandadeulThemeMode.entries.firstOrNull { it.name == raw } }
            val savedWorship = repositories.user.getPreference(UserPreferenceKeys.WORSHIP_MODE)
                ?.toBooleanStrictOrNull()
            val savedScale = repositories.user.getPreference(UserPreferenceKeys.BASE_SCRIPTURE_SCALE)
                ?.toFloatOrNull()
            val savedUiLang = repositories.user.getPreference(UserPreferenceKeys.UI_LANGUAGE_CODE)
            val savedSyncProvider = repositories.user.getPreference(UserPreferenceKeys.CLOUD_SYNC_PROVIDER)
                ?.let { raw -> CloudSyncProvider.entries.firstOrNull { it.name == raw } }
            val savedSyncEmail = repositories.user.getPreference(UserPreferenceKeys.CLOUD_SYNC_EMAIL)
            val savedSyncDisplayName = repositories.user.getPreference(UserPreferenceKeys.CLOUD_SYNC_DISPLAY_NAME)
            val savedSyncSignedInAt = repositories.user.getPreference(UserPreferenceKeys.CLOUD_SYNC_SIGNED_IN_AT)
                ?.toLongOrNull() ?: 0L
            val savedAutoSync = repositories.user.getPreference(UserPreferenceKeys.CLOUD_SYNC_AUTO_ENABLED)
                ?.toBooleanStrictOrNull() ?: false
            val savedLastSyncAt = repositories.user.getPreference(UserPreferenceKeys.CLOUD_SYNC_LAST_AT)
                ?.toLongOrNull()
            cloudSyncState = CloudSyncUiState(
                account = if (savedSyncProvider != null && !savedSyncEmail.isNullOrBlank()) {
                    CloudSyncAccount(
                        provider = savedSyncProvider,
                        email = savedSyncEmail,
                        displayName = savedSyncDisplayName?.ifBlank { savedSyncEmail.substringBefore("@") }
                            ?: savedSyncEmail.substringBefore("@"),
                        signedInAtEpochMs = savedSyncSignedInAt,
                    )
                } else {
                    null
                },
                autoSyncEnabled = savedAutoSync,
                lastSyncedAtEpochMs = savedLastSyncAt,
            )
            copyFormatSettings = repositories.user.loadCopyFormatSettings()
            availableLanguages = repositories.content.getLanguages()
            availableTranslations = repositories.content.getTranslations()
            appState = appState.copy(
                themeMode = savedTheme ?: appState.themeMode,
                isWorshipMode = savedWorship ?: appState.isWorshipMode,
                baseScriptureScale = savedScale ?: appState.baseScriptureScale,
                uiLanguageCode = savedUiLang ?: appState.uiLanguageCode,
            )
        }
    }

    LaunchedEffect(selectedTab, isLiveRecording) {
        if (isLiveRecording) {
            recordingViewModel.ensureLiveSttRunning(appState.uiLanguageCode)
        }
    }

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

    fun openHymnPlayerAtTop() {
        hymnScrollToTopTrigger += 1
        navigateToTab(HandadeulTab.HYMN)
        navController.popBackStack(HandadeulRoute.MainTabs, inclusive = false)
    }

    PlatformKeepScreenOn(enabled = appState.isWorshipMode)
    PlatformSystemBarsAppearance(darkTheme = effectiveDark)

    HandadeulTheme(darkTheme = effectiveDark) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            NavHost(
                navController = navController,
                startDestination = HandadeulRoute.MainTabs,
                modifier = Modifier.fillMaxSize(),
                enterTransition = {
                    fadeIn(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationStandard,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    )
                },
                exitTransition = {
                    fadeOut(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationFast,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    )
                },
                popEnterTransition = {
                    fadeIn(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationStandard,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    )
                },
                popExitTransition = {
                    fadeOut(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationFast,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    )
                },
            ) {
                composable<HandadeulRoute.MainTabs> {
                    val bibleUiState by bibleViewModel.uiState.collectAsStateWithLifecycle()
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

                            selectedTab == HandadeulTab.BIBLE &&
                                bibleSuccess != null &&
                                bibleSuccess.isSplitMode -> {
                                bibleViewModel.exitSplitMode()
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
                    val hideBottomBar = isBibleVerseSelecting ||
                        (selectedTab == HandadeulTab.BIBLE && isBibleAutoScrolling) ||
                        (selectedTab == HandadeulTab.BIBLE && bibleSuccess?.isSplitMode == true)
                    // 넓은 화면의 좌측 내비게이션 레일은 구절 선택 중에도 숨기지 않아 탭 이동 맥락을 유지합니다.
                    val hideNavigationRail =
                        (selectedTab == HandadeulTab.BIBLE && isBibleAutoScrolling) ||
                            (selectedTab == HandadeulTab.BIBLE && bibleSuccess?.isSplitMode == true)
                    val isSermonPlayingSession = playbackSnapshot.audioPath != null &&
                        (playbackSnapshot.isPlaying || playbackSnapshot.positionMs > 0L)
                    val currentHymn = hymnUiState.currentHymn
                    val effectiveMiniPlayer = when {
                        isSermonPlayingSession -> {
                            val activeSermon = (sermonDetailState as? com.tsungmn.handadeulbible.ui.screens.recording.SermonDetailUiState.Success)
                                ?.detail?.sermon
                            MiniPlayerState(
                                isVisible = true,
                                title = activeSermon?.title ?: "설교 녹음 재생",
                                subtitle = if (playbackSnapshot.isPlaying) "설교 녹음 · 재생 중" else "설교 녹음 · 일시정지",
                                isPlaying = playbackSnapshot.isPlaying,
                                supportsLyricMode = false,
                            )
                        }
                        hymnUiState.hasActivePlaybackSession &&
                            currentHymn != null &&
                            !(selectedTab == HandadeulTab.HYMN && isHymnMainPlayerVisible) -> {
                            val sleepLabel = hymnUiState.sleepRemainingLabel
                            val statusLabel = when {
                                sleepLabel != null -> "찬양 · 취침 $sleepLabel"
                                hymnUiState.isPlaying -> "찬양 · 재생 중"
                                else -> "찬양 · 일시정지"
                            }
                            MiniPlayerState(
                                isVisible = true,
                                title = "${currentHymn.formattedNumber} ${currentHymn.title}",
                                subtitle = statusLabel,
                                isPlaying = hymnUiState.isPlaying,
                                supportsLyricMode = true,
                                isWithLyrics = hymnUiState.isWithLyricsMode,
                            )
                        }
                        else -> appState.miniPlayer
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        val isWideLayout = maxWidth >= HandadeulSizes.adaptiveWideBreakpoint
                        val bottomChromeInset = if (isWideLayout) {
                            HandadeulElevation.flat
                        } else {
                            HandadeulSizes.bottomBarHeight
                        }
                        val miniPlayerInset by animateDpAsState(
                            targetValue = if (effectiveMiniPlayer.isVisible && !hideBottomBar) {
                                HandadeulSizes.miniPlayerHeight
                            } else {
                                HandadeulElevation.flat
                            },
                            animationSpec = tween(
                                durationMillis = HandadeulMotion.DurationStandard,
                                easing = HandadeulMotion.EaseOutStrong,
                            ),
                            label = "GlobalMiniPlayerInset",
                        )

                        val renderMiniPlayer: @Composable (Boolean, Boolean) -> Unit = { visible, applyNavBarPadding ->
                            GlobalMiniPlayer(
                                visible = visible,
                                title = effectiveMiniPlayer.title,
                                subtitle = effectiveMiniPlayer.subtitle,
                                isPlaying = effectiveMiniPlayer.isPlaying,
                                supportsLyricMode = effectiveMiniPlayer.supportsLyricMode,
                                isWithLyrics = effectiveMiniPlayer.isWithLyrics,
                                applyNavigationBarPadding = applyNavBarPadding,
                                onToggleLyricMode = {
                                    if (hymnUiState.hasActivePlaybackSession) {
                                        hymnViewModel.toggleLyricMode()
                                    } else {
                                        appState = appState.copy(
                                            miniPlayer = appState.miniPlayer.copy(
                                                isWithLyrics = !appState.miniPlayer.isWithLyrics,
                                            ),
                                        )
                                    }
                                },
                                onTogglePlayPause = {
                                    when {
                                        isSermonPlayingSession -> recordingViewModel.togglePlayPauseDetail()
                                        hymnUiState.hasActivePlaybackSession -> hymnViewModel.togglePlayPause()
                                        else -> appState = appState.copy(
                                            miniPlayer = appState.miniPlayer.copy(
                                                isPlaying = !appState.miniPlayer.isPlaying,
                                            ),
                                        )
                                    }
                                },
                                onClose = {
                                    when {
                                        isSermonPlayingSession -> recordingViewModel.stopAudioPlayback()
                                        hymnUiState.hasActivePlaybackSession -> hymnViewModel.stopPlayback()
                                        else -> appState = appState.copy(
                                            miniPlayer = appState.miniPlayer.copy(
                                                isVisible = false,
                                                isPlaying = false,
                                            ),
                                        )
                                    }
                                },
                                onOpenPlayer = {
                                    if (isSermonPlayingSession) {
                                        val activeId = (sermonDetailState as? com.tsungmn.handadeulbible.ui.screens.recording.SermonDetailUiState.Success)
                                            ?.detail?.sermon?.id
                                        if (activeId != null) {
                                            navController.navigate(HandadeulRoute.SermonDetail(activeId))
                                        } else {
                                            navigateToTab(HandadeulTab.RECORDING)
                                        }
                                    } else {
                                        hymnScrollToTopTrigger += 1
                                        navigateToTab(HandadeulTab.HYMN)
                                    }
                                },
                            )
                        }

                        val renderMainTabContent: @Composable () -> Unit = {
                            Crossfade(
                                targetState = selectedTab,
                                animationSpec = tween(
                                    durationMillis = HandadeulMotion.DurationStandard,
                                    easing = HandadeulMotion.EaseOutStrong,
                                ),
                                label = "MainTabCrossfade",
                                modifier = Modifier.fillMaxSize(),
                            ) { tab ->
                                tabStateHolder.SaveableStateProvider(key = tab) {
                                    when (tab) {
                                        HandadeulTab.HOME -> {
                                            val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()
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
                                            onShareDailyVerse = { dailyVerse ->
                                                coroutineScope.launch {
                                                    val bibleContent = (bibleViewModel.uiState.value as? BibleUiState.Success)?.content
                                                    val primaryName = availableTranslations
                                                        .firstOrNull { it.id == dailyVerse.translationId }?.name
                                                        ?: bibleContent?.primaryTranslation?.name
                                                        ?: "개역개정"
                                                    val secondaryTr = bibleContent?.secondaryTranslation
                                                    val secondaryVerse = if (secondaryTr != null && secondaryTr.id != dailyVerse.translationId) {
                                                        repositories.content.getVerse(
                                                            translationId = secondaryTr.id,
                                                            bookId = dailyVerse.bookId,
                                                            chapter = dailyVerse.chapter,
                                                            verse = dailyVerse.verse,
                                                        )
                                                    } else {
                                                        null
                                                    }
                                                    activeSharePayload = VerseShareCardPayload(
                                                        bookId = dailyVerse.bookId,
                                                        bookName = dailyVerse.bookName,
                                                        chapter = dailyVerse.chapter,
                                                        verses = listOf(
                                                            ShareVerseLine(
                                                                verseNumber = dailyVerse.verse,
                                                                primaryText = dailyVerse.text,
                                                                secondaryText = secondaryVerse?.text,
                                                            ),
                                                        ),
                                                        primaryTranslationName = primaryName,
                                                        secondaryTranslationName = secondaryTr?.takeIf { secondaryVerse != null }?.name,
                                                        secondaryBookName = secondaryVerse?.bookName?.takeIf { it != dailyVerse.bookName },
                                                        primaryLanguageCode = dailyVerse.languageCode,
                                                        secondaryLanguageCode = secondaryTr?.takeIf { secondaryVerse != null }?.languageCode,
                                                    )
                                                    navController.navigate(HandadeulRoute.VerseShareCard)
                                                }
                                            },
                                            onOpenReadingPlan = {
                                                readingPlanViewModel.refresh()
                                                navController.navigate(HandadeulRoute.ReadingPlan)
                                            },
                                            onStartRecording = ::startZeroFrictionRecording,
                                            onOpenRecentSermon = { sermonId ->
                                                recordingViewModel.openSermonDetail(sermonId)
                                                navController.navigate(HandadeulRoute.SermonDetail(sermonId))
                                            },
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
                                            onOpenPassage = { bookId, chapter, targetVerse ->
                                                bibleViewModel.openPassage(bookId, chapter, targetVerse)
                                            },
                                            onPreviousChapter = bibleViewModel::goToPreviousChapter,
                                            onNextChapter = bibleViewModel::goToNextChapter,
                                            onToggleVerseSelection = { verse ->
                                                bibleViewModel.toggleVerseSelection(verse, SplitPaneTarget.PRIMARY)
                                            },
                                            onToggleVerseSelectionForPane = { pane, verse ->
                                                bibleViewModel.toggleVerseSelection(verse, pane)
                                            },
                                            onClearSelection = bibleViewModel::clearSelection,
                                            onToggleBookmarkSelected = bibleViewModel::toggleBookmarkSelected,
                                            onApplyHighlightColor = bibleViewModel::applyHighlightColor,
                                            onOpenMemoEditorSelected = {
                                                bibleViewModel.openMemoEditorForSelected()
                                                navController.navigate(HandadeulRoute.BibleMemoEditor)
                                            },
                                            onOpenMemoEditorForVerse = { verseNumber, pane ->
                                                bibleViewModel.openMemoEditorForVerseBadge(verseNumber, pane)
                                                navController.navigate(HandadeulRoute.BibleMemoEditor)
                                            },
                                            onBuildCopyTextForSelected = bibleViewModel::buildCopyTextForSelected,
                                            onOpenShareCardSelected = {
                                                val payload = bibleViewModel.buildShareCardPayloadForSelected()
                                                if (payload != null) {
                                                    activeSharePayload = payload
                                                    navController.navigate(HandadeulRoute.VerseShareCard)
                                                }
                                            },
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
                                            onOpenSermonDetail = { sermonId ->
                                                recordingViewModel.openSermonDetail(sermonId)
                                                navController.navigate(HandadeulRoute.SermonDetail(sermonId))
                                            },
                                            onOpenSheet = bibleViewModel::openSheet,
                                            onDismissSheet = bibleViewModel::dismissSheet,
                                            onClearSnackbar = bibleViewModel::clearSnackbar,
                                            onUndoSnackbar = bibleViewModel::executeSnackbarUndo,
                                            onShowMessage = bibleViewModel::showInfoSnackbar,
                                            onSelectWindow = bibleViewModel::switchWindow,
                                            onOpenWindowMenu = bibleViewModel::openWindowTabMenu,
                                            onAddWindow = { bibleViewModel.createNewWindow() },
                                            onDuplicateWindow = { sourceId -> bibleViewModel.createNewWindow(sourceId) },
                                            onOpenRenameWindow = bibleViewModel::openRenameWindowSheet,
                                            onRenameWindow = bibleViewModel::renameWindow,
                                            onCloseWindow = bibleViewModel::closeWindow,
                                            onEnterSplitMode = bibleViewModel::enterSplitMode,
                                            onExitSplitMode = bibleViewModel::exitSplitMode,
                                            onFocusSplitPane = bibleViewModel::focusSplitPane,
                                            onSelectWindowForPane = bibleViewModel::selectWindowForPane,
                                            onAddWindowForPane = bibleViewModel::createNewWindowForPane,
                                            onMoveWindowToOtherPane = bibleViewModel::moveWindowToOtherPane,
                                            onSwapSplitPanes = bibleViewModel::swapSplitPanes,
                                            onAutoScrollActiveChanged = { isBibleAutoScrolling = it },
                                            stopAutoScrollSignal = stopAutoScrollSignal,
                                            readingPlanStatus = remember(
                                                readingPlanUiState,
                                                bibleSuccess?.currentBook?.bookId,
                                                bibleSuccess?.chapter,
                                            ) {
                                                val s = bibleSuccess
                                                if (s != null) {
                                                    readingPlanViewModel.statusForBibleChapter(s.currentBook.bookId, s.chapter)
                                                } else {
                                                    null
                                                }
                                            },
                                            onToggleReadingPlanChapter = { bookId, chapter ->
                                                readingPlanViewModel.toggleChapterCompleted(bookId, chapter) {
                                                    homeViewModel.refresh()
                                                }
                                            },
                                            onOpenReadingPlan = {
                                                readingPlanViewModel.refresh()
                                                navController.navigate(HandadeulRoute.ReadingPlan)
                                            },
                                            onRetry = bibleViewModel::retry,
                                        )
                                    }

                                    HandadeulTab.RECORDING -> {
                                        RecordingTabScreen(
                                            uiState = recordingListState,
                                            recorderSnapshot = recorderSnapshot,
                                            onSelectWorshipType = recordingViewModel::selectWorshipFilter,
                                            onSearchQueryChange = recordingViewModel::onSearchQueryChanged,
                                            onAddCustomWorshipType = recordingViewModel::addCustomWorshipType,
                                            onRemoveCustomWorshipType = recordingViewModel::removeCustomWorshipType,
                                            onStartRecording = ::startZeroFrictionRecording,
                                            onOpenActiveRecording = {
                                                navController.navigate(HandadeulRoute.ActiveRecording)
                                            },
                                            onOpenSermonDetail = { sermonId ->
                                                recordingViewModel.openSermonDetail(sermonId)
                                                navController.navigate(HandadeulRoute.SermonDetail(sermonId))
                                            },
                                            onClearSnackbar = recordingViewModel::clearListSnackbar,
                                            onRetry = recordingViewModel::refresh,
                                        )
                                    }

                                    HandadeulTab.HYMN -> {
                                        val isSermonPlayingSession = playbackSnapshot.audioPath != null &&
                                            (playbackSnapshot.isPlaying || playbackSnapshot.positionMs > 0L)
                                        val showMiniPlayer = isSermonPlayingSession ||
                                            (hymnUiState.hasActivePlaybackSession && !isHymnMainPlayerVisible) ||
                                            appState.miniPlayer.isVisible
                                        HymnMainScreen(
                                            uiState = hymnUiState,
                                            isDarkTheme = effectiveDark,
                                            isMiniPlayerVisible = showMiniPlayer,
                                            scrollToTopTrigger = hymnScrollToTopTrigger,
                                            onMainPlayerVisibilityChanged = { isHymnMainPlayerVisible = it },
                                            onOpenSearch = { navController.navigate(HandadeulRoute.HymnSearch) },
                                            onOpenFavorites = { navController.navigate(HandadeulRoute.HymnFavorites) },
                                            onOpenPlaylist = { playlistId ->
                                                navController.navigate(HandadeulRoute.HymnPlaylistDetail(playlistId))
                                            },
                                            onOpenSheetViewer = { navController.navigate(HandadeulRoute.HymnSheetViewer) },
                                            onOpenLyrics = { navController.navigate(HandadeulRoute.HymnLyrics) },
                                            onSelectHymn = { id, autoPlay ->
                                                hymnViewModel.selectHymn(id, autoPlay = autoPlay)
                                            },
                                            onPrevious = { hymnViewModel.previousHymn() },
                                            onNext = { hymnViewModel.nextHymn() },
                                            onTogglePlayPause = hymnViewModel::togglePlayPause,
                                            onSeekTo = hymnViewModel::seekTo,
                                            onToggleShuffle = hymnViewModel::toggleShuffle,
                                            onToggleLyricMode = hymnViewModel::toggleLyricMode,
                                            onSetSleepTimer = hymnViewModel::setSleepTimer,
                                            onToggleFavorite = hymnViewModel::toggleFavorite,
                                            onCreatePlaylist = hymnViewModel::createPlaylist,
                                            onToggleHymnInPlaylist = hymnViewModel::toggleHymnInPlaylist,
                                            onToggleDarkSheetStyle = hymnViewModel::toggleDarkSheetStyle,
                                            onSavePersonalHymn = hymnViewModel::savePersonalHymn,
                                            onDeletePersonalHymn = hymnViewModel::deletePersonalHymn,
                                            onRetry = hymnViewModel::load,
                                        )
                                    }
                                }
                            }
                        }
                        }

                        CompositionLocalProvider(
                            LocalMiniPlayerInset provides miniPlayerInset,
                            LocalBottomChromeInset provides bottomChromeInset,
                        ) {
                            if (isWideLayout) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    AnimatedVisibility(
                                        visible = !hideNavigationRail,
                                        enter = expandHorizontally(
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
                                        exit = shrinkHorizontally(
                                            animationSpec = tween(
                                                durationMillis = HandadeulMotion.DurationFast,
                                                easing = HandadeulMotion.EaseOutStrong,
                                            ),
                                        ) + fadeOut(
                                            animationSpec = tween(
                                                durationMillis = HandadeulMotion.DurationInstant,
                                                easing = HandadeulMotion.EaseOutStrong,
                                            ),
                                        ),
                                    ) {
                                        HandadeulNavigationRail(
                                            selectedTab = selectedTab,
                                            onTabSelected = ::navigateToTab,
                                            isRecordingActive = isLiveRecording || appState.isRecordingActive,
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .let { paneModifier ->
                                                if (!hideNavigationRail) {
                                                    paneModifier.consumeWindowInsets(
                                                        WindowInsets.safeDrawing.only(WindowInsetsSides.Start),
                                                    )
                                                } else {
                                                    paneModifier
                                                }
                                            },
                                    ) {
                                        renderMainTabContent()

                                        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                                            renderMiniPlayer(effectiveMiniPlayer.isVisible && !hideBottomBar, true)
                                        }

                                        HandadeulToastHost(
                                            toast = if (exitBackArmed) {
                                                HandadeulToastData(message = "한 번 더 누르면 앱이 종료됩니다.")
                                            } else null,
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(
                                                    start = HandadeulSpacing.md,
                                                    end = HandadeulSpacing.md,
                                                    bottom = LocalBottomChromeInset.current +
                                                        LocalMiniPlayerInset.current +
                                                        navBarBottom +
                                                        HandadeulSpacing.md,
                                                ),
                                        )
                                    }
                                }
                            } else {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    renderMainTabContent()

                                    // 구절 선택/자동 스크롤/화면 분할 중에는 하단 4탭 바가 레이아웃 리사이즈 없이 오버레이로 자연스럽게 퇴장
                                    AnimatedVisibility(
                                        visible = !hideBottomBar,
                                        enter = slideInVertically(
                                            animationSpec = tween(
                                                durationMillis = HandadeulMotion.DurationStandard,
                                                delayMillis = 60,
                                                easing = HandadeulMotion.EaseOutStrong,
                                            ),
                                        ) { it } + fadeIn(
                                            animationSpec = tween(
                                                durationMillis = HandadeulMotion.DurationFast,
                                                delayMillis = 60,
                                                easing = HandadeulMotion.EaseOutStrong,
                                            ),
                                        ),
                                        exit = slideOutVertically(
                                            animationSpec = tween(
                                                durationMillis = HandadeulMotion.DurationFast,
                                                easing = HandadeulMotion.EaseOutStrong,
                                            ),
                                        ) { it } + fadeOut(
                                            animationSpec = tween(
                                                durationMillis = HandadeulMotion.DurationInstant,
                                                easing = HandadeulMotion.EaseOutStrong,
                                            ),
                                        ),
                                        modifier = Modifier.align(Alignment.BottomCenter),
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            renderMiniPlayer(effectiveMiniPlayer.isVisible, false)

                                            HandadeulBottomBar(
                                                selectedTab = selectedTab,
                                                onTabSelected = ::navigateToTab,
                                                isRecordingActive = isLiveRecording || appState.isRecordingActive,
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
                                                bottom = LocalBottomChromeInset.current +
                                                    LocalMiniPlayerInset.current +
                                                    navBarBottom +
                                                    HandadeulSpacing.md,
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }

                composable<HandadeulRoute.BibleSearch> {
                    PlatformBackHandler(enabled = true) { navController.popBackStack() }
                    val bibleUiState by bibleViewModel.uiState.collectAsStateWithLifecycle()
                    val success = (bibleUiState as? BibleUiState.Success)?.content
                    if (success != null) {
                        val activeSecondary = success.secondaryPane
                        val useSecondary = success.isSplitMode &&
                            success.activeSplitPane == SplitPaneTarget.SECONDARY &&
                            activeSecondary != null
                        val targetBook = if (useSecondary) activeSecondary.currentBook else success.currentBook
                        val targetChapter = if (useSecondary) activeSecondary.chapter else success.chapter
                        BibleSearchScreen(
                            currentBook = targetBook,
                            currentChapter = targetChapter,
                            books = success.availableBooks,
                            query = success.quickJumpQuery,
                            quickJumpMatch = success.quickJumpMatch,
                            searchResults = success.searchResults,
                            verseNumbersPreview = success.quickJumpVersesPreview,
                            onQueryChange = bibleViewModel::onQuickJumpQueryChanged,
                            onRequestVerseNumbers = bibleViewModel::loadVerseNumbersForQuickJump,
                            onSelectPassage = { bookId, chapter, verse ->
                                bibleViewModel.openPassage(
                                    bookId = bookId,
                                    chapter = chapter,
                                    targetVerse = verse,
                                    forActiveSplitPane = true,
                                )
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
                    val bibleUiState by bibleViewModel.uiState.collectAsStateWithLifecycle()
                    val success = (bibleUiState as? BibleUiState.Success)?.content
                    if (success != null) {
                        val activeSecondary = success.secondaryPane
                        val useSecondary = success.isSplitMode &&
                            success.activeSplitPane == SplitPaneTarget.SECONDARY &&
                            activeSecondary != null
                        val targetPrimaryId = if (useSecondary) {
                            activeSecondary.primaryTranslation.id
                        } else {
                            success.primaryTranslation.id
                        }
                        val targetSecondaryId = if (useSecondary) {
                            activeSecondary.secondaryTranslation?.id
                        } else {
                            success.secondaryTranslation?.id
                        }
                        BibleTranslationScreen(
                            translations = success.availableTranslations,
                            primaryId = targetPrimaryId,
                            secondaryId = targetSecondaryId,
                            onSelectPrimary = { id ->
                                bibleViewModel.selectPrimaryTranslation(id, forActiveSplitPane = true)
                            },
                            onSelectSecondary = { id ->
                                bibleViewModel.selectSecondaryTranslation(id, forActiveSplitPane = true)
                            },
                            onSwapTranslations = {
                                bibleViewModel.swapTranslations(forActiveSplitPane = true)
                            },
                            downloadingTranslationId = success.downloadingTranslationId,
                            downloadPhaseLabel = success.downloadPhaseLabel,
                            packStatusMessage = success.packStatusMessage,
                            packStatusIsError = success.packStatusIsError,
                            currentNetworkType = bibleViewModel::currentNetworkType,
                            onDownloadTranslation = { id, forPrimary ->
                                bibleViewModel.downloadTranslationPack(
                                    translationId = id,
                                    autoSelectSlot = if (forPrimary) {
                                        TranslationSlotSelection.PRIMARY
                                    } else {
                                        TranslationSlotSelection.SECONDARY
                                    },
                                    forActiveSplitPane = true,
                                    onCompleted = {
                                        coroutineScope.launch {
                                            availableTranslations = repositories.content.getTranslations()
                                        }
                                    },
                                )
                            },
                            onDeleteTranslation = { id ->
                                bibleViewModel.uninstallTranslationPack(
                                    translationId = id,
                                    onCompleted = {
                                        coroutineScope.launch {
                                            availableTranslations = repositories.content.getTranslations()
                                        }
                                    },
                                )
                            },
                            onClearPackStatus = bibleViewModel::clearPackStatus,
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
                    val bibleUiState by bibleViewModel.uiState.collectAsStateWithLifecycle()
                    val success = (bibleUiState as? BibleUiState.Success)?.content
                    if (success != null) {
                        BibleBookIntroScreen(
                            bookName = success.currentBook.fullName,
                            introduction = success.bookIntroduction,
                            selectedLanguageCode = success.introLanguageCode,
                            onSwitchLanguage = bibleViewModel::switchIntroLanguage,
                            onNavigateBack = { navController.popBackStack() },
                            availableLanguages = availableLanguages,
                        )
                    } else {
                        HandadeulTopBar(
                            title = "성경 이해하기",
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }
                }

                composable<HandadeulRoute.BibleMemoEditor> {
                    val bibleUiState by bibleViewModel.uiState.collectAsStateWithLifecycle()
                    val session = (bibleUiState as? BibleUiState.Success)?.content?.memoEditorSession
                    if (session != null) {
                        BibleMemoEditorScreen(
                            session = session,
                            scriptureScale = scriptureScale,
                            onSaveAndClose = { text, drawingJson ->
                                bibleViewModel.saveRichMemo(text, drawingJson)
                                navController.popBackStack()
                            },
                            onDeleteMemo = { memoId ->
                                bibleViewModel.deleteMemoById(memoId)
                                navController.popBackStack()
                            },
                            onEditRelatedMemo = { related ->
                                bibleViewModel.switchMemoEditorTarget(related)
                            },
                        )
                    } else {
                        LaunchedEffect(Unit) {
                            navController.popBackStack()
                        }
                    }
                }

                composable<HandadeulRoute.ActiveRecording> {
                    LaunchedEffect(Unit) {
                        recordingViewModel.ensureLiveSttRunning(appState.uiLanguageCode)
                    }
                    val listSuccess = (recordingListState as? RecordingListUiState.Success)?.content
                    val speakers = listSuccess?.recentSpeakers.orEmpty()
                    val worshipTypes = listSuccess?.availableWorshipTypes ?: WorshipType.DEFAULTS
                    ActiveRecordingScreen(
                        recorderSnapshot = recorderSnapshot,
                        draft = activeDraft,
                        recentSpeakers = speakers,
                        availableWorshipTypes = worshipTypes,
                        onAddCustomWorshipType = recordingViewModel::addCustomWorshipType,
                        onRemoveCustomWorshipType = recordingViewModel::removeCustomWorshipType,
                        speechSnapshot = speechSnapshot,
                        onToggleLiveStt = {
                            recordingViewModel.toggleLiveSttDuringRecording(appState.uiLanguageCode)
                        },
                        onMinimize = { navController.popBackStack() },
                        onRequestPermissionAgain = requestMicPermission,
                        onTogglePauseResume = recordingViewModel::togglePauseResumeRecording,
                        onQuickNoteChange = recordingViewModel::onQuickNoteChanged,
                        onAddTimestamp = recordingViewModel::addLiveTimestamp,
                        onRemoveTimestamp = recordingViewModel::removeLiveTimestamp,
                        onConfirmCancel = {
                            recordingViewModel.cancelRecording()
                            navController.popBackStack()
                        },
                        onFinishAndSave = { title, speaker, type ->
                            recordingViewModel.finishAndSaveRecording(title, speaker, type) { savedId ->
                                homeViewModel.refresh()
                                recordingViewModel.openSermonDetail(savedId)
                                navController.navigate(HandadeulRoute.SermonDetail(savedId)) {
                                    popUpTo<HandadeulRoute.ActiveRecording> { inclusive = true }
                                }
                            }
                        },
                    )
                }

                composable<HandadeulRoute.SermonDetail> { entry ->
                    val route = entry.toRoute<HandadeulRoute.SermonDetail>()
                    SermonDetailScreen(
                        uiState = sermonDetailState,
                        playbackSnapshot = playbackSnapshot,
                        scriptureScale = scriptureScale,
                        onNavigateBack = { navController.popBackStack() },
                        onTogglePlayPause = recordingViewModel::togglePlayPauseDetail,
                        onSeekTo = recordingViewModel::seekDetailTo,
                        onSkipBy = recordingViewModel::skipDetailBy,
                        onCycleSpeed = recordingViewModel::cyclePlaybackSpeed,
                        onAddTimestamp = recordingViewModel::addTimestampAtCurrentPosition,
                        onDeleteTimestamp = recordingViewModel::deleteTimestamp,
                        onOpenPassagePicker = { id ->
                            bibleViewModel.onQuickJumpQueryChanged("")
                            navController.navigate(HandadeulRoute.BiblePassagePicker(id))
                        },
                        onPreviewPassage = recordingViewModel::openInlineScripturePreview,
                        onDismissPassagePreview = recordingViewModel::dismissInlineScripturePreview,
                        onRemovePassage = { passageId ->
                            recordingViewModel.removePassage(passageId)
                            bibleViewModel.retry()
                        },
                        onOpenPassageInBible = { bookId, chapter, verse ->
                            bibleViewModel.openPassage(bookId, chapter, verse)
                            navController.popBackStack()
                            navigateToTab(HandadeulTab.BIBLE)
                        },
                        onUpdateMetadata = recordingViewModel::updateSermonMetadata,
                        onAddCustomWorshipType = recordingViewModel::addCustomWorshipType,
                        onRemoveCustomWorshipType = recordingViewModel::removeCustomWorshipType,
                        onUpdateNotes = recordingViewModel::updateSermonNotes,
                        onDeleteSermon = {
                            recordingViewModel.deleteOpenSermon {
                                homeViewModel.refresh()
                                bibleViewModel.retry()
                                navController.popBackStack()
                            }
                        },
                        onShareSmallGroupNote = { title, content ->
                            backupHandler.shareTextContent(
                                title = title,
                                content = content,
                                mimeType = "text/plain",
                            )
                        },
                        speechSnapshot = speechSnapshot,
                        onToggleDictation = recordingViewModel::toggleDetailDictation,
                        onUpdateTranscript = recordingViewModel::updateSermonTranscript,
                        onAcceptSuggestedPassage = { suggestion ->
                            recordingViewModel.acceptSuggestedPassage(suggestion) {
                                bibleViewModel.retry()
                            }
                        },
                        onStopDetailDictationIfActive = recordingViewModel::stopDetailDictationIfActive,
                        onShowDetailSnackbar = recordingViewModel::showDetailSnackbar,
                        onClearSnackbar = recordingViewModel::clearDetailSnackbar,
                        onRetry = { recordingViewModel.openSermonDetail(route.sermonId) },
                    )
                }

                composable<HandadeulRoute.BiblePassagePicker> { entry ->
                    val route = entry.toRoute<HandadeulRoute.BiblePassagePicker>()
                    PlatformBackHandler(enabled = true) { navController.popBackStack() }
                    val bibleUiState by bibleViewModel.uiState.collectAsStateWithLifecycle()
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
                                recordingViewModel.attachPassageToSermon(
                                    sermonId = route.sermonId,
                                    bookId = bookId,
                                    chapterStart = chapter,
                                    verseStart = verse,
                                    chapterEnd = chapter,
                                    verseEnd = verse,
                                ) {
                                    bibleViewModel.retry()
                                    navController.popBackStack()
                                }
                            },
                            onSelectPassageRange = { bookId, chapterStart, verseStart, chapterEnd, verseEnd ->
                                recordingViewModel.attachPassageToSermon(
                                    sermonId = route.sermonId,
                                    bookId = bookId,
                                    chapterStart = chapterStart,
                                    verseStart = verseStart,
                                    chapterEnd = chapterEnd,
                                    verseEnd = verseEnd,
                                ) {
                                    bibleViewModel.retry()
                                    navController.popBackStack()
                                }
                            },
                            onNavigateBack = { navController.popBackStack() },
                            initialSearchMode = false,
                            purpose = BibleSearchPurpose.PICK_PASSAGE_RANGE,
                        )
                    } else {
                        HandadeulTopBar(
                            title = "본문 구절 연결",
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }
                }

                composable<HandadeulRoute.ReadingPlan> {
                    ReadingPlanScreen(
                        uiState = readingPlanUiState,
                        onNavigateBack = { navController.popBackStack() },
                        onStartPreset = { preset ->
                            readingPlanViewModel.startPresetPlan(preset) {
                                homeViewModel.refresh()
                            }
                        },
                        onOpenWizard = { navController.navigate(HandadeulRoute.ReadingPlanWizard) },
                        onToggleChapterCompleted = { bookId, chapter ->
                            readingPlanViewModel.toggleChapterCompleted(bookId, chapter) {
                                homeViewModel.refresh()
                            }
                        },
                        onOpenChapterInBible = { bookId, chapter ->
                            bibleViewModel.openPassage(bookId, chapter, null)
                            navController.popBackStack()
                            navigateToTab(HandadeulTab.BIBLE)
                        },
                        onUpdateAlarm = { enabled, time ->
                            readingPlanViewModel.updateAlarm(enabled, time)
                        },
                        onSwitchPlan = { planId ->
                            readingPlanViewModel.switchActivePlan(planId) {
                                homeViewModel.refresh()
                            }
                        },
                        onDeleteActivePlan = {
                            readingPlanViewModel.deleteActivePlan {
                                homeViewModel.refresh()
                            }
                        },
                        onClearSnackbar = readingPlanViewModel::clearSnackbar,
                        onRetry = { readingPlanViewModel.refresh() },
                    )
                }

                composable<HandadeulRoute.ReadingPlanWizard> {
                    val bibleUiState by bibleViewModel.uiState.collectAsStateWithLifecycle()
                    val books = (readingPlanUiState as? ReadingPlanUiState.Success)
                        ?.content?.availableBooks
                        ?: (bibleUiState as? BibleUiState.Success)
                            ?.content?.availableBooks.orEmpty()
                    ReadingPlanWizardScreen(
                        availableBooks = books,
                        onNavigateBack = { navController.popBackStack() },
                        onCreatePlan = { title, bookIds, durationDays, dailyChapters, alarmEnabled, alarmTime, startDateIso ->
                            readingPlanViewModel.createCustomPlan(
                                title = title,
                                bookIds = bookIds,
                                durationDays = durationDays,
                                dailyChapters = dailyChapters,
                                alarmEnabled = alarmEnabled,
                                alarmTime = alarmTime,
                                startDateIso = startDateIso,
                            ) {
                                homeViewModel.refresh()
                                navController.popBackStack()
                            }
                        },
                    )
                }

                composable<HandadeulRoute.Appendix> {
                    val appendixUiState by appendixViewModel.uiState.collectAsStateWithLifecycle()
                    AppendixScreen(
                        uiState = appendixUiState,
                        baseScriptureScale = scriptureScale,
                        onSelectLanguage = appendixViewModel::selectLanguage,
                        onSelectEntry = appendixViewModel::selectEntry,
                        onDecreaseFontScale = appendixViewModel::decreaseFontScale,
                        onIncreaseFontScale = appendixViewModel::increaseFontScale,
                        onRetry = appendixViewModel::retry,
                        onNavigateBack = { navController.popBackStack() },
                    )
                }

                composable<HandadeulRoute.Settings> {
                    LaunchedEffect(Unit) {
                        savedBackupFiles = backupHandler.listBackupFiles()
                    }
                    fun applyRestoredJson(rawJson: String) {
                        coroutineScope.launch {
                            HandadeulBackupCodec.decodeJson(rawJson)
                                .onSuccess { snapshot ->
                                    runCatching {
                                        repositories.user.restoreUserBackupSnapshot(snapshot)
                                        val savedTheme = repositories.user.getPreference(UserPreferenceKeys.THEME_MODE)
                                        val savedWorship = repositories.user.getPreference(UserPreferenceKeys.WORSHIP_MODE)
                                        val savedScale = repositories.user.getPreference(UserPreferenceKeys.BASE_SCRIPTURE_SCALE)
                                        val savedLang = repositories.user.getPreference(UserPreferenceKeys.UI_LANGUAGE_CODE)
                                        appState = appState.copy(
                                            themeMode = savedTheme?.let { name ->
                                                HandadeulThemeMode.entries.firstOrNull { it.name == name }
                                            } ?: appState.themeMode,
                                            isWorshipMode = savedWorship?.toBooleanStrictOrNull() ?: appState.isWorshipMode,
                                            baseScriptureScale = savedScale?.toFloatOrNull() ?: appState.baseScriptureScale,
                                            uiLanguageCode = savedLang?.takeIf { it.isNotBlank() } ?: appState.uiLanguageCode,
                                        )
                                        copyFormatSettings = repositories.user.loadCopyFormatSettings()
                                        bibleViewModel.updateCopyFormatSettings(copyFormatSettings)
                                        homeViewModel.refresh()
                                        bibleViewModel.retry()
                                        recordingViewModel.refresh()
                                        readingPlanViewModel.refresh()
                                    }.onSuccess {
                                        backupStatusIsError = false
                                        backupStatusMessage = "백업 데이터를 복원했어요."
                                    }.onFailure { err ->
                                        backupStatusIsError = true
                                        backupStatusMessage = err.message ?: "복원 중 오류가 발생했어요."
                                    }
                                }
                                .onFailure { err ->
                                    backupStatusIsError = true
                                    backupStatusMessage = err.message ?: "올바른 백업 JSON 형식이 아닙니다."
                                }
                        }
                    }

                    val bibleUiStateForSettings by bibleViewModel.uiState.collectAsStateWithLifecycle()
                    val bibleContentForSettings = (bibleUiStateForSettings as? BibleUiState.Success)?.content
                    SettingsScreen(
                        currentThemeMode = appState.themeMode,
                        isWorshipMode = appState.isWorshipMode,
                        baseScriptureScale = appState.baseScriptureScale,
                        uiLanguageCode = appState.uiLanguageCode,
                        copyFormatSettings = copyFormatSettings,
                        availableLanguages = availableLanguages,
                        availableTranslations = bibleContentForSettings?.availableTranslations ?: availableTranslations,
                        downloadingTranslationId = bibleContentForSettings?.downloadingTranslationId,
                        downloadPhaseLabel = bibleContentForSettings?.downloadPhaseLabel,
                        packStatusMessage = bibleContentForSettings?.packStatusMessage,
                        packStatusIsError = bibleContentForSettings?.packStatusIsError ?: false,
                        currentNetworkType = bibleViewModel::currentNetworkType,
                        onDownloadTranslation = { id ->
                            bibleViewModel.downloadTranslationPack(
                                translationId = id,
                                autoSelectSlot = TranslationSlotSelection.NONE,
                                onCompleted = {
                                    coroutineScope.launch {
                                        availableTranslations = repositories.content.getTranslations()
                                    }
                                },
                            )
                        },
                        onDeleteTranslation = { id ->
                            bibleViewModel.uninstallTranslationPack(
                                translationId = id,
                                onCompleted = {
                                    coroutineScope.launch {
                                        availableTranslations = repositories.content.getTranslations()
                                    }
                                },
                            )
                        },
                        onClearPackStatus = bibleViewModel::clearPackStatus,
                        onSelectThemeMode = { mode ->
                            appState = appState.copy(themeMode = mode)
                            persistPreference(UserPreferenceKeys.THEME_MODE, mode.name)
                        },
                        onToggleWorshipMode = {
                            val next = !appState.isWorshipMode
                            appState = appState.copy(isWorshipMode = next)
                            persistPreference(UserPreferenceKeys.WORSHIP_MODE, next.toString())
                        },
                        onSelectBaseScriptureScale = { scale ->
                            appState = appState.copy(baseScriptureScale = scale)
                            persistPreference(UserPreferenceKeys.BASE_SCRIPTURE_SCALE, scale.toString())
                        },
                        onSelectUiLanguage = { code ->
                            appState = appState.copy(uiLanguageCode = code)
                            persistPreference(UserPreferenceKeys.UI_LANGUAGE_CODE, code)
                        },
                        onUpdateCopyFormat = { updated ->
                            copyFormatSettings = updated
                            bibleViewModel.updateCopyFormatSettings(updated)
                        },
                        savedBackupFiles = savedBackupFiles,
                        backupStatusMessage = backupStatusMessage,
                        backupStatusIsError = backupStatusIsError,
                        onExportJsonBackup = {
                            coroutineScope.launch {
                                val now = Clock.System.now().toEpochMilliseconds()
                                val snapshot = repositories.user.exportUserBackupSnapshot(now)
                                val jsonText = HandadeulBackupCodec.encodeJson(snapshot)
                                val result = backupHandler.saveTextFile(
                                    fileName = "handadeul_backup_$now.json",
                                    content = jsonText,
                                    mimeType = "application/json",
                                )
                                savedBackupFiles = backupHandler.listBackupFiles()
                                backupStatusIsError = !result.success
                                backupStatusMessage = result.message
                                if (result.success) {
                                    backupHandler.shareTextContent(
                                        title = "한다들성경 JSON 백업",
                                        content = jsonText,
                                        mimeType = "application/json",
                                    )
                                }
                            }
                        },
                        onRestoreFromBackupFile = { fileName ->
                            backupHandler.readBackupFile(fileName)
                                .onSuccess { content -> applyRestoredJson(content) }
                                .onFailure { err ->
                                    backupStatusIsError = true
                                    backupStatusMessage = err.message ?: "백업 파일을 읽지 못했어요."
                                }
                        },
                        onRestoreFromRawJson = ::applyRestoredJson,
                        onExportMarkdownNotes = {
                            coroutineScope.launch {
                                val now = Clock.System.now().toEpochMilliseconds()
                                val snapshot = repositories.user.exportUserBackupSnapshot(now)
                                val books = repositories.content.getLocalizedBooks("ko")
                                val bookMap = books.associate { it.bookId to it.fullName }
                                val md = HandadeulMarkdownExporter.export(snapshot, bookMap)
                                val result = backupHandler.saveTextFile(
                                    fileName = "handadeul_notes_$now.md",
                                    content = md,
                                    mimeType = "text/markdown",
                                )
                                backupStatusIsError = !result.success
                                backupStatusMessage = if (result.success) {
                                    "Markdown 내보내기 파일을 저장했어요: ${result.fileName}"
                                } else {
                                    result.message
                                }
                                if (result.success) {
                                    backupHandler.shareTextContent(
                                        title = "한다들성경 메모 · 설교 내보내기",
                                        content = md,
                                        mimeType = "text/markdown",
                                    )
                                }
                            }
                        },
                        cloudSyncState = cloudSyncState,
                        onSignInCloudSync = { provider, email ->
                            val cleanEmail = email.trim()
                            val now = Clock.System.now().toEpochMilliseconds()
                            val displayName = cleanEmail.substringBefore("@").ifBlank { provider.label }
                            val account = CloudSyncAccount(
                                provider = provider,
                                email = cleanEmail,
                                displayName = displayName,
                                signedInAtEpochMs = now,
                            )
                            persistPreference(UserPreferenceKeys.CLOUD_SYNC_PROVIDER, provider.name)
                            persistPreference(UserPreferenceKeys.CLOUD_SYNC_EMAIL, cleanEmail)
                            persistPreference(UserPreferenceKeys.CLOUD_SYNC_DISPLAY_NAME, displayName)
                            persistPreference(UserPreferenceKeys.CLOUD_SYNC_SIGNED_IN_AT, now.toString())
                            cloudSyncState = cloudSyncState.copy(
                                account = account,
                                statusMessage = "${provider.label} 계정을 연결했어요. 이제 언제든 동기화·병합할 수 있어요.",
                                isError = false,
                            )
                        },
                        onSignOutCloudSync = {
                            persistPreference(UserPreferenceKeys.CLOUD_SYNC_PROVIDER, "")
                            persistPreference(UserPreferenceKeys.CLOUD_SYNC_EMAIL, "")
                            persistPreference(UserPreferenceKeys.CLOUD_SYNC_DISPLAY_NAME, "")
                            persistPreference(UserPreferenceKeys.CLOUD_SYNC_SIGNED_IN_AT, "")
                            persistPreference(UserPreferenceKeys.CLOUD_SYNC_AUTO_ENABLED, "false")
                            cloudSyncState = CloudSyncUiState(
                                statusMessage = "계정 연결을 해제했어요. 로컬 기록은 그대로 유지됩니다.",
                                isError = false,
                            )
                        },
                        onToggleAutoCloudSync = { enabled ->
                            persistPreference(UserPreferenceKeys.CLOUD_SYNC_AUTO_ENABLED, enabled.toString())
                            cloudSyncState = cloudSyncState.copy(
                                autoSyncEnabled = enabled,
                                statusMessage = if (enabled) "자동 동기화 준비를 켰어요." else "자동 동기화 준비를 껐어요.",
                                isError = false,
                            )
                        },
                        onTriggerCloudSync = {
                            val account = cloudSyncState.account ?: return@SettingsScreen
                            if (cloudSyncState.isSyncing) return@SettingsScreen
                            cloudSyncState = cloudSyncState.copy(isSyncing = true, statusMessage = null, isError = false)
                            coroutineScope.launch {
                                val now = Clock.System.now().toEpochMilliseconds()
                                val localSnapshot = repositories.user.exportUserBackupSnapshot(now)
                                cloudSyncService.syncSnapshot(account, localSnapshot, now)
                                    .onSuccess { result ->
                                        repositories.user.restoreUserBackupSnapshot(result.mergedSnapshot)
                                        persistPreference(UserPreferenceKeys.CLOUD_SYNC_LAST_AT, now.toString())
                                        homeViewModel.refresh()
                                        bibleViewModel.retry()
                                        recordingViewModel.refresh()
                                        readingPlanViewModel.refresh()
                                        hymnViewModel.load()
                                        val s = result.stats
                                        cloudSyncState = cloudSyncState.copy(
                                            isSyncing = false,
                                            lastSyncedAtEpochMs = now,
                                            isError = false,
                                            statusMessage = "병합 완료 · 북마크 ${s.bookmarksMerged} · 메모 ${s.memosMerged} · 설교 ${s.sermonsMerged} · 통독 ${s.readingChaptersMerged}장 (충돌 ${s.conflictsResolved}건 자동 해결)",
                                        )
                                    }
                                    .onFailure { err ->
                                        cloudSyncState = cloudSyncState.copy(
                                            isSyncing = false,
                                            isError = true,
                                            statusMessage = err.message ?: "동기화 병합 중 오류가 발생했어요.",
                                        )
                                    }
                            }
                        },
                        onNavigateBack = { navController.popBackStack() },
                    )
                }

                composable<HandadeulRoute.VerseShareCard> {
                    val payload = activeSharePayload
                    if (payload != null) {
                        VerseShareCardScreen(
                            payload = payload,
                            onNavigateBack = { navController.popBackStack() },
                        )
                    } else {
                        HandadeulTopBar(
                            title = "말씀 카드 공유",
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }
                }

                composable<HandadeulRoute.HymnSearch> {
                    HymnSearchScreen(
                        uiState = hymnUiState,
                        isDarkTheme = effectiveDark,
                        onQueryChange = hymnViewModel::setSearchQuery,
                        onSelectHundredRange = hymnViewModel::selectHundredRange,
                        onSelectHymn = { id ->
                            hymnViewModel.selectHymn(id, autoPlay = false)
                            openHymnPlayerAtTop()
                        },
                        onToggleFavorite = hymnViewModel::toggleFavorite,
                        onRemoveRecent = hymnViewModel::removeRecent,
                        onNavigateBack = { navController.popBackStack() },
                    )
                }

                composable<HandadeulRoute.HymnFavorites> {
                    val activeHymn = hymnUiState.currentHymn
                    val sleepLabel = hymnUiState.sleepRemainingLabel
                    val statusLabel = when {
                        sleepLabel != null && hymnUiState.isPlaying -> "찬양 · 재생 중 · 취침 $sleepLabel"
                        hymnUiState.isPlaying -> "찬양 · 재생 중"
                        else -> "찬양 · 일시정지"
                    }
                    HymnFavoritesScreen(
                        uiState = hymnUiState,
                        isDarkTheme = effectiveDark,
                        onQueryChange = hymnViewModel::setSearchQuery,
                        onSelectSort = hymnViewModel::setFavoritesSort,
                        onToggleRepeat = hymnViewModel::toggleRepeat,
                        onToggleShuffle = hymnViewModel::toggleShuffle,
                        onPlayAll = { list, shuffle ->
                            hymnViewModel.playList(list, shuffle = shuffle)
                        },
                        onTogglePlayPause = hymnViewModel::togglePlayPause,
                        onSelectHymn = { id, autoPlay ->
                            hymnViewModel.selectHymnFromQueue(
                                queueIds = hymnUiState.filteredFavorites.map { it.id },
                                hymnId = id,
                                autoPlay = autoPlay,
                            )
                            openHymnPlayerAtTop()
                        },
                        onOpenSheetViewer = { id ->
                            hymnViewModel.selectHymn(id, autoPlay = false)
                            navController.navigate(HandadeulRoute.HymnSheetViewer)
                        },
                        onOpenLyrics = { id ->
                            hymnViewModel.selectHymn(id, autoPlay = false)
                            navController.navigate(HandadeulRoute.HymnLyrics)
                        },
                        onToggleFavorite = hymnViewModel::toggleFavorite,
                        onCreatePlaylist = { name -> hymnViewModel.createPlaylist(name) },
                        onOpenPlaylist = { playlistId ->
                            navController.navigate(HandadeulRoute.HymnPlaylistDetail(playlistId))
                        },
                        onDeletePlaylist = hymnViewModel::deletePlaylist,
                        onNavigateBack = { navController.popBackStack() },
                        miniPlayerContent = {
                            GlobalMiniPlayer(
                                visible = hymnUiState.hasActivePlaybackSession && activeHymn != null,
                                title = activeHymn?.let { "${it.formattedNumber} ${it.title}" }.orEmpty(),
                                subtitle = statusLabel,
                                isPlaying = hymnUiState.isPlaying,
                                supportsLyricMode = true,
                                isWithLyrics = hymnUiState.isWithLyricsMode,
                                onToggleLyricMode = hymnViewModel::toggleLyricMode,
                                onTogglePlayPause = hymnViewModel::togglePlayPause,
                                onClose = hymnViewModel::stopPlayback,
                                onOpenPlayer = { openHymnPlayerAtTop() },
                            )
                        },
                    )
                }

                composable<HandadeulRoute.HymnPlaylistDetail> { backStackEntry ->
                    val route = backStackEntry.toRoute<HandadeulRoute.HymnPlaylistDetail>()
                    val activeHymn = hymnUiState.currentHymn
                    val sleepLabel = hymnUiState.sleepRemainingLabel
                    val statusLabel = when {
                        sleepLabel != null && hymnUiState.isPlaying -> "찬양 · 재생 중 · 취침 $sleepLabel"
                        hymnUiState.isPlaying -> "찬양 · 재생 중"
                        else -> "찬양 · 일시정지"
                    }
                    HymnPlaylistDetailScreen(
                        playlistId = route.playlistId,
                        uiState = hymnUiState,
                        isDarkTheme = effectiveDark,
                        onToggleRepeat = hymnViewModel::toggleRepeat,
                        onToggleShuffle = hymnViewModel::toggleShuffle,
                        onPlayAll = { list, shuffle ->
                            hymnViewModel.playList(list, shuffle = shuffle)
                        },
                        onTogglePlayPause = hymnViewModel::togglePlayPause,
                        onSelectHymn = { id, autoPlay ->
                            val queueIds = hymnUiState.hymnsInPlaylist(route.playlistId).map { it.id }
                            hymnViewModel.selectHymnFromQueue(
                                queueIds = queueIds,
                                hymnId = id,
                                autoPlay = autoPlay,
                            )
                            openHymnPlayerAtTop()
                        },
                        onOpenSheetViewer = { id ->
                            hymnViewModel.selectHymn(id, autoPlay = false)
                            navController.navigate(HandadeulRoute.HymnSheetViewer)
                        },
                        onOpenLyrics = { id ->
                            hymnViewModel.selectHymn(id, autoPlay = false)
                            navController.navigate(HandadeulRoute.HymnLyrics)
                        },
                        onToggleHymnInPlaylist = hymnViewModel::toggleHymnInPlaylist,
                        onRemoveHymn = hymnViewModel::removeHymnFromPlaylist,
                        onRenamePlaylist = hymnViewModel::renamePlaylist,
                        onDeletePlaylist = hymnViewModel::deletePlaylist,
                        onNavigateBack = { navController.popBackStack() },
                        miniPlayerContent = {
                            GlobalMiniPlayer(
                                visible = hymnUiState.hasActivePlaybackSession && activeHymn != null,
                                title = activeHymn?.let { "${it.formattedNumber} ${it.title}" }.orEmpty(),
                                subtitle = statusLabel,
                                isPlaying = hymnUiState.isPlaying,
                                supportsLyricMode = true,
                                isWithLyrics = hymnUiState.isWithLyricsMode,
                                onToggleLyricMode = hymnViewModel::toggleLyricMode,
                                onTogglePlayPause = hymnViewModel::togglePlayPause,
                                onClose = hymnViewModel::stopPlayback,
                                onOpenPlayer = { openHymnPlayerAtTop() },
                            )
                        },
                    )
                }

                composable<HandadeulRoute.HymnSheetViewer> {
                    HymnSheetViewerScreen(
                        uiState = hymnUiState,
                        isDarkTheme = effectiveDark,
                        onToggleDarkSheetStyle = hymnViewModel::toggleDarkSheetStyle,
                        onPrevious = { hymnViewModel.previousHymn() },
                        onNext = { hymnViewModel.nextHymn() },
                        onTogglePlayPause = hymnViewModel::togglePlayPause,
                        onOpenLyrics = { navController.navigate(HandadeulRoute.HymnLyrics) },
                        onNavigateBack = { navController.popBackStack() },
                    )
                }

                composable<HandadeulRoute.HymnLyrics> {
                    HymnLyricsScreen(
                        uiState = hymnUiState,
                        onAdjustFontScale = hymnViewModel::adjustLyricsFontScale,
                        onSaveNote = hymnViewModel::saveHymnNote,
                        onPrevious = { hymnViewModel.previousHymn() },
                        onNext = { hymnViewModel.nextHymn() },
                        onTogglePlayPause = hymnViewModel::togglePlayPause,
                        onOpenSheetViewer = { navController.navigate(HandadeulRoute.HymnSheetViewer) },
                        onNavigateBack = { navController.popBackStack() },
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

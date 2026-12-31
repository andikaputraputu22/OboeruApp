package com.acs.oboeruapp

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.designsystem.theme.PlatformSystemBarEffect
import com.acs.oboeruapp.core.designsystem.theme.ThemeMode
import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.features.auth.domain.model.AuthState
import com.acs.oboeruapp.features.deck.DeckManagerViewModel
import com.acs.oboeruapp.features.deck.domain.model.AddBlockScope
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.ui.components.AddBlockBottomSheet
import com.acs.oboeruapp.features.home.ui.HomeScreen
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.domain.repository.JlptCurriculumRepository
import com.acs.oboeruapp.features.jlpt.grammar.flashcard.ui.GrammarFlashcardScreen
import com.acs.oboeruapp.features.jlpt.grammar.quiz.ui.GrammarQuizScreen
import com.acs.oboeruapp.features.jlpt.grammar.ui.GrammarUnitDetailScreen
import com.acs.oboeruapp.features.jlpt.kanji.flashcard.ui.KanjiFlashcardScreen
import com.acs.oboeruapp.features.jlpt.kanji.quiz.ui.KanjiQuizScreen
import com.acs.oboeruapp.features.jlpt.kanji.ui.KanjiUnitDetailScreen
import com.acs.oboeruapp.features.jlpt.matome.ui.MatomeSessionScreen
import com.acs.oboeruapp.features.jlpt.mocktest.ui.N5MockTestScreen
import com.acs.oboeruapp.features.jlpt.reading.ui.ReadingPassageScreen
import com.acs.oboeruapp.features.jlpt.reading.ui.ReadingUnitsScreen
import com.acs.oboeruapp.features.jlpt.units.ui.JlptModuleUnitsScreen
import com.acs.oboeruapp.features.jlpt.vocab.flashcard.ui.VocabFlashcardScreen
import com.acs.oboeruapp.features.jlpt.vocab.quiz.ui.VocabQuizScreen
import com.acs.oboeruapp.features.jlpt.vocab.ui.VocabUnitDetailScreen
import com.acs.oboeruapp.features.kana.chart.ui.KanaChartScreen
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import com.acs.oboeruapp.features.kana.flashcard.ui.KanaFlashcardScreen
import com.acs.oboeruapp.features.kana.quiz.ui.KanaQuizScreen
import com.acs.oboeruapp.features.myjapanese.ui.MyJapaneseScreen
import com.acs.oboeruapp.features.myjapanese.ui.MyJapaneseTab
import com.acs.oboeruapp.features.onboarding.ui.LandingScreen
import com.acs.oboeruapp.features.onboarding.ui.OnboardingScreen
import com.acs.oboeruapp.features.profile.ui.ProfileScreen
import com.acs.oboeruapp.features.review.ui.ReviewSessionScreen
import com.acs.oboeruapp.navigation.Screen
import com.acs.oboeruapp.navigation.components.AppBottomNavigationBar
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
@Preview
fun App(
    onAppReady: () -> Unit = {},
) {
    val appViewModel: AppViewModel = koinViewModel()
    val appUiState by appViewModel.uiState.collectAsStateWithLifecycle()
    val systemInDark = isSystemInDarkTheme()
    val isDarkTheme = when (appUiState.themeMode) {
        ThemeMode.SYSTEM -> systemInDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    if (appUiState.isThemeLoaded) {
        PlatformSystemBarEffect(
            themeMode = appUiState.themeMode,
            isDarkTheme = isDarkTheme,
        )
    }

    OboeruTheme(darkTheme = isDarkTheme) {
        CompositionLocalProvider(LocalAppLanguage provides appUiState.appLanguage) {
            val startDestination = appUiState.initialDestination
            val isReady = startDestination != null &&
                appUiState.isThemeLoaded &&
                appUiState.isLanguageLoaded

            LaunchedEffect(isReady) {
                if (isReady) {
                    onAppReady()
                }
            }

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                if (startDestination != null && appUiState.isThemeLoaded && appUiState.isLanguageLoaded) {
                    OboeruNavContent(
                        startDestination = startDestination,
                        authState = appUiState.authState,
                        appLanguage = appUiState.appLanguage,
                        onSelectLanguage = appViewModel::setLanguage,
                        onCompleteOnboarding = appViewModel::completeOnboarding,
                    )
                }
            }
        }
    }
}

@Composable
private fun OboeruNavContent(
    startDestination: Screen,
    authState: AuthState,
    appLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onCompleteOnboarding: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination
    var addBlockSheetScope by remember { mutableStateOf<AddBlockScope?>(null) }
    var pendingMyJapaneseTab by remember { mutableStateOf<MyJapaneseTab?>(null) }
    val jlptCurriculumRepository: JlptCurriculumRepository = koinInject()
    val navScope = rememberCoroutineScope()
    var pendingBlockNavJob by remember { mutableStateOf<Job?>(null) }

    val topLevelRoutes = remember {
        setOf(
            Screen.Home::class,
            Screen.MyJapanese::class
        )
    }

    val showBottomNav = currentRoute?.hierarchy?.any { destination ->
        topLevelRoutes.any { destination.hasRoute(it) }
    } == true

    LaunchedEffect(authState) {
        if (authState is AuthState.Unauthenticated) {
            pendingBlockNavJob?.cancel()
            addBlockSheetScope = null
            pendingMyJapaneseTab = null
            val destination = navController.currentDestination ?: return@LaunchedEffect
            val isOnAuthRoute = destination.hierarchy.any {
                it.hasRoute(Screen.Onboarding::class) || it.hasRoute(Screen.Landing::class)
            }
            if (!isOnAuthRoute) {
                navController.navigate(Screen.Landing) {
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }

    Scaffold(
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomNav,
                enter = slideInVertically(
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                    initialOffsetY = { it / 2 },
                ) + fadeIn(animationSpec = tween(durationMillis = 180)),
                exit = slideOutVertically(
                    animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                    targetOffsetY = { it / 2 },
                ) + fadeOut(animationSpec = tween(durationMillis = 140)),
            ) {
                AppBottomNavigationBar(
                    navController = navController,
                    onAddClick = {
                        addBlockSheetScope = AddBlockScope.ALL
                    }
                )
            }
        }
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)) },
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 150)) },
            popEnterTransition = { fadeIn(animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)) },
            popExitTransition = { fadeOut(animationSpec = tween(durationMillis = 150)) },
            modifier = Modifier.padding(
                start = innerPadding.calculateStartPadding(layoutDirection),
                top = 0.dp,
                end = innerPadding.calculateEndPadding(layoutDirection),
                bottom = 0.dp,
            )
        ) {
            composable<Screen.Onboarding>(
                exitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) {
                OnboardingScreen(
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    currentLanguage = appLanguage,
                    onSelectLanguage = onSelectLanguage,
                    onFinishOnboarding = {
                        onCompleteOnboarding()
                        navController.navigate(Screen.Landing) {
                            popUpTo(Screen.Onboarding) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable<Screen.Landing>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(220))
                }
            ) {
                val navigateToHome = {
                    navController.navigate(Screen.Home) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }

                LandingScreen(
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    currentLanguage = appLanguage,
                    onSelectLanguage = onSelectLanguage,
                    onLoginSuccess = navigateToHome,
                )
            }

            composable<Screen.Home>(
                exitTransition = {
                    val isPushingDetail = targetState.destination.hasRoute(Screen.Profile::class) ||
                        targetState.destination.hasRoute(Screen.KanaChart::class) ||
                        targetState.destination.hasRoute(Screen.KanaFlashcard::class) ||
                        targetState.destination.hasRoute(Screen.KanaQuiz::class) ||
                        targetState.destination.hasRoute(Screen.ReviewSession::class) ||
                        targetState.destination.hasRoute(Screen.JlptModuleUnits::class) ||
                        targetState.destination.hasRoute(Screen.VocabFlashcard::class) ||
                        targetState.destination.hasRoute(Screen.VocabQuiz::class) ||
                        targetState.destination.hasRoute(Screen.KanjiFlashcard::class) ||
                        targetState.destination.hasRoute(Screen.KanjiQuiz::class) ||
                        targetState.destination.hasRoute(Screen.GrammarFlashcard::class) ||
                        targetState.destination.hasRoute(Screen.GrammarQuiz::class) ||
                        targetState.destination.hasRoute(Screen.ReadingUnits::class)
                    if (isPushingDetail) {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                            targetOffset = { it / 3 }
                        ) + fadeOut(animationSpec = tween(220))
                    } else null
                },
                popEnterTransition = {
                    val isPoppingDetail = initialState.destination.hasRoute(Screen.Profile::class) ||
                        initialState.destination.hasRoute(Screen.KanaChart::class) ||
                        initialState.destination.hasRoute(Screen.KanaFlashcard::class) ||
                        initialState.destination.hasRoute(Screen.KanaQuiz::class) ||
                        initialState.destination.hasRoute(Screen.ReviewSession::class) ||
                        initialState.destination.hasRoute(Screen.JlptModuleUnits::class) ||
                        initialState.destination.hasRoute(Screen.VocabFlashcard::class) ||
                        initialState.destination.hasRoute(Screen.VocabQuiz::class) ||
                        initialState.destination.hasRoute(Screen.KanjiFlashcard::class) ||
                        initialState.destination.hasRoute(Screen.KanjiQuiz::class) ||
                        initialState.destination.hasRoute(Screen.GrammarFlashcard::class) ||
                        initialState.destination.hasRoute(Screen.GrammarQuiz::class) ||
                        initialState.destination.hasRoute(Screen.ReadingUnits::class)
                    if (isPoppingDetail) {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                            initialOffset = { it / 3 }
                        ) + fadeIn(animationSpec = tween(220))
                    } else null
                }
            ) {
                HomeScreen(
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onProfileClick = {
                        navController.navigate(Screen.Profile)
                    },
                    onOpenStatistics = {
                        pendingMyJapaneseTab = MyJapaneseTab.STATISTICS
                        navController.navigate(Screen.MyJapanese) {
                            popUpTo(Screen.Home) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onAddBlockClick = {
                        addBlockSheetScope = AddBlockScope.ALL
                    },
                    onBlockClick = { block ->
                        if (block.activityType == DeckActivityType.REVIEW || block.topic == DeckTopic.ALL_REVIEW) {
                            navController.navigate(
                                Screen.ReviewSession(blockId = block.id)
                            ) {
                                launchSingleTop = true
                            }
                            return@HomeScreen
                        }

                        if (block.topic.isJlptN5) {
                            if (block.topic == DeckTopic.N5_READING) {
                                navController.navigate(
                                    Screen.ReadingUnits(level = JlptLevel.N5.code)
                                ) {
                                    launchSingleTop = true
                                }
                                return@HomeScreen
                            }
                            val moduleType = when (block.topic) {
                                DeckTopic.N5_VOCAB -> JlptModuleType.VOCABULARY
                                DeckTopic.N5_KANJI -> JlptModuleType.KANJI
                                DeckTopic.N5_GRAMMAR -> JlptModuleType.GRAMMAR
                                else -> JlptModuleType.VOCABULARY
                            }
                            if (block.activityType == DeckActivityType.UNITS || block.activityType == DeckActivityType.CHART) {
                                navController.navigate(
                                    Screen.JlptModuleUnits(
                                        level = JlptLevel.N5.code,
                                        moduleType = moduleType.name,
                                        lockToModule = true,
                                    )
                                ) {
                                    launchSingleTop = true
                                }
                            } else {
                                if (pendingBlockNavJob?.isActive == true) return@HomeScreen
                                pendingBlockNavJob = navScope.launch {
                                    val targetUnitId = jlptCurriculumRepository.resolveNextPracticeUnitId(
                                        level = JlptLevel.N5,
                                        moduleType = moduleType,
                                    )
                                    if (navController.currentDestination?.hasRoute(Screen.Home::class) != true) {
                                        return@launch
                                    }
                                    val destination: Screen = if (targetUnitId == null) {
                                        Screen.JlptModuleUnits(
                                            level = JlptLevel.N5.code,
                                            moduleType = moduleType.name,
                                            lockToModule = true,
                                        )
                                    } else {
                                        when (moduleType to block.activityType) {
                                            JlptModuleType.VOCABULARY to DeckActivityType.FLASHCARD ->
                                                Screen.VocabFlashcard(unitId = targetUnitId)
                                            JlptModuleType.VOCABULARY to DeckActivityType.QUIZ ->
                                                Screen.VocabQuiz(unitId = targetUnitId)
                                            JlptModuleType.KANJI to DeckActivityType.FLASHCARD ->
                                                Screen.KanjiFlashcard(unitId = targetUnitId)
                                            JlptModuleType.KANJI to DeckActivityType.QUIZ ->
                                                Screen.KanjiQuiz(unitId = targetUnitId)
                                            JlptModuleType.GRAMMAR to DeckActivityType.FLASHCARD ->
                                                Screen.GrammarFlashcard(unitId = targetUnitId)
                                            JlptModuleType.GRAMMAR to DeckActivityType.QUIZ ->
                                                Screen.GrammarQuiz(unitId = targetUnitId)
                                            else -> Screen.JlptModuleUnits(
                                                level = JlptLevel.N5.code,
                                                moduleType = moduleType.name,
                                                lockToModule = true,
                                            )
                                        }
                                    }
                                    navController.navigate(destination) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                            return@HomeScreen
                        }

                        val script = when (block.topic) {
                            DeckTopic.KATAKANA -> KanaScript.KATAKANA
                            else -> KanaScript.HIRAGANA
                        }
                        when (block.activityType) {
                            DeckActivityType.CHART,
                            DeckActivityType.UNITS -> {
                                navController.navigate(Screen.KanaChart(script = script.name)) {
                                    launchSingleTop = true
                                }
                            }

                            DeckActivityType.FLASHCARD -> {
                                navController.navigate(
                                    Screen.KanaFlashcard(
                                        script = script.name,
                                        blockId = block.id,
                                    )
                                ) {
                                    launchSingleTop = true
                                }
                            }

                            DeckActivityType.QUIZ -> {
                                navController.navigate(
                                    Screen.KanaQuiz(
                                        script = script.name,
                                        blockId = block.id,
                                    )
                                ) {
                                    launchSingleTop = true
                                }
                            }

                            DeckActivityType.REVIEW -> {
                                navController.navigate(
                                    Screen.ReviewSession(blockId = block.id)
                                ) {
                                    launchSingleTop = true
                                }
                            }
                        }
                    },
                )
            }

            composable<Screen.MyJapanese>(
                exitTransition = {
                    val isPushingDetail = targetState.destination.hasRoute(Screen.KanaChart::class) ||
                        targetState.destination.hasRoute(Screen.KanaFlashcard::class) ||
                        targetState.destination.hasRoute(Screen.KanaQuiz::class) ||
                        targetState.destination.hasRoute(Screen.ReviewSession::class) ||
                        targetState.destination.hasRoute(Screen.JlptModuleUnits::class) ||
                        targetState.destination.hasRoute(Screen.ReadingUnits::class) ||
                        targetState.destination.hasRoute(Screen.N5MockTest::class)
                    if (isPushingDetail) {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                            targetOffset = { it / 3 }
                        ) + fadeOut(animationSpec = tween(220))
                    } else null
                },
                popEnterTransition = {
                    val isPoppingDetail = initialState.destination.hasRoute(Screen.KanaChart::class) ||
                        initialState.destination.hasRoute(Screen.KanaFlashcard::class) ||
                        initialState.destination.hasRoute(Screen.KanaQuiz::class) ||
                        initialState.destination.hasRoute(Screen.ReviewSession::class) ||
                        initialState.destination.hasRoute(Screen.JlptModuleUnits::class) ||
                        initialState.destination.hasRoute(Screen.ReadingUnits::class) ||
                        initialState.destination.hasRoute(Screen.N5MockTest::class)
                    if (isPoppingDetail) {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                            initialOffset = { it / 3 }
                        ) + fadeIn(animationSpec = tween(220))
                    } else null
                }
            ) {
                MyJapaneseScreen(
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    requestedTab = pendingMyJapaneseTab,
                    onRequestedTabConsumed = { pendingMyJapaneseTab = null },
                    onOpenChart = { script ->
                        navController.navigate(Screen.KanaChart(script = script.name)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenFlashcard = { script, blockId ->
                        navController.navigate(
                            Screen.KanaFlashcard(script = script.name, blockId = blockId)
                        ) {
                            launchSingleTop = true
                        }
                    },
                    onOpenQuiz = { script, blockId ->
                        navController.navigate(
                            Screen.KanaQuiz(script = script.name, blockId = blockId)
                        ) {
                            launchSingleTop = true
                        }
                    },
                    onOpenReview = { blockId ->
                        navController.navigate(
                            Screen.ReviewSession(blockId = blockId)
                        ) {
                            launchSingleTop = true
                        }
                    },
                    onOpenPinBlocks = { scope ->
                        addBlockSheetScope = scope
                    },
                    onOpenJlptModule = { level, moduleType ->
                        when (moduleType) {
                            JlptModuleType.READING -> {
                                navController.navigate(
                                    Screen.ReadingUnits(level = level.code)
                                ) {
                                    launchSingleTop = true
                                }
                            }

                            else -> {
                                navController.navigate(
                                    Screen.JlptModuleUnits(
                                        level = level.code,
                                        moduleType = moduleType.name,
                                    )
                                ) {
                                    launchSingleTop = true
                                }
                            }
                        }
                    },
                    onOpenN5MockTest = {
                        navController.navigate(Screen.N5MockTest) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable<Screen.Profile>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) {
                ProfileScreen(
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            composable<Screen.KanaChart>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.KanaChart>()
                KanaChartScreen(
                    initialScript = KanaScript.fromString(route.script),
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                )
            }

            composable<Screen.KanaFlashcard>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.KanaFlashcard>()
                KanaFlashcardScreen(
                    script = KanaScript.fromString(route.script),
                    blockId = route.blockId,
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                )
            }

            composable<Screen.KanaQuiz>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.KanaQuiz>()
                KanaQuizScreen(
                    script = KanaScript.fromString(route.script),
                    blockId = route.blockId,
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                )
            }

            composable<Screen.ReviewSession>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.ReviewSession>()
                ReviewSessionScreen(
                    blockId = route.blockId,
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                )
            }

            composable<Screen.JlptModuleUnits>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                exitTransition = {
                    val isPushingUnit = targetState.destination.hasRoute(Screen.VocabUnitDetail::class) ||
                        targetState.destination.hasRoute(Screen.KanjiUnitDetail::class) ||
                        targetState.destination.hasRoute(Screen.GrammarUnitDetail::class) ||
                        targetState.destination.hasRoute(Screen.MatomeCheckpoint::class)
                    if (isPushingUnit) {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                            targetOffset = { it / 3 }
                        ) + fadeOut(animationSpec = tween(220))
                    } else null
                },
                popEnterTransition = {
                    val isPoppingUnit = initialState.destination.hasRoute(Screen.VocabUnitDetail::class) ||
                        initialState.destination.hasRoute(Screen.KanjiUnitDetail::class) ||
                        initialState.destination.hasRoute(Screen.GrammarUnitDetail::class) ||
                        initialState.destination.hasRoute(Screen.MatomeCheckpoint::class)
                    if (isPoppingUnit) {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                            initialOffset = { it / 3 }
                        ) + fadeIn(animationSpec = tween(220))
                    } else null
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.JlptModuleUnits>()
                JlptModuleUnitsScreen(
                    level = JlptLevel.fromString(route.level),
                    initialModule = JlptModuleType.fromString(route.moduleType),
                    lockToModule = route.lockToModule,
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                    onUnitClick = { unitWithProgress ->
                        if (unitWithProgress.isUnlocked) {
                            when (unitWithProgress.unit.moduleType) {
                                JlptModuleType.VOCABULARY -> {
                                    navController.navigate(
                                        Screen.VocabUnitDetail(unitId = unitWithProgress.unit.id)
                                    ) {
                                        launchSingleTop = true
                                    }
                                }

                                JlptModuleType.KANJI -> {
                                    navController.navigate(
                                        Screen.KanjiUnitDetail(unitId = unitWithProgress.unit.id)
                                    ) {
                                        launchSingleTop = true
                                    }
                                }

                                JlptModuleType.GRAMMAR -> {
                                    navController.navigate(
                                        Screen.GrammarUnitDetail(unitId = unitWithProgress.unit.id)
                                    ) {
                                        launchSingleTop = true
                                    }
                                }

                                else -> Unit
                            }
                        }
                    },
                    onCheckpointClick = { checkpoint ->
                        if (checkpoint.isUnlocked) {
                            navController.navigate(
                                Screen.MatomeCheckpoint(checkpointId = checkpoint.spec.id)
                            ) {
                                launchSingleTop = true
                            }
                        }
                    },
                )
            }

            composable<Screen.VocabUnitDetail>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                exitTransition = {
                    val isPushingPractice = targetState.destination.hasRoute(Screen.VocabFlashcard::class) ||
                        targetState.destination.hasRoute(Screen.VocabQuiz::class)
                    if (isPushingPractice) {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                            targetOffset = { it / 3 }
                        ) + fadeOut(animationSpec = tween(220))
                    } else null
                },
                popEnterTransition = {
                    val isPoppingPractice = initialState.destination.hasRoute(Screen.VocabFlashcard::class) ||
                        initialState.destination.hasRoute(Screen.VocabQuiz::class)
                    if (isPoppingPractice) {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                            initialOffset = { it / 3 }
                        ) + fadeIn(animationSpec = tween(220))
                    } else null
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.VocabUnitDetail>()
                VocabUnitDetailScreen(
                    unitId = route.unitId,
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                    onStartFlashcards = {
                        navController.navigate(Screen.VocabFlashcard(unitId = route.unitId)) {
                            launchSingleTop = true
                        }
                    },
                    onStartQuiz = {
                        navController.navigate(Screen.VocabQuiz(unitId = route.unitId)) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable<Screen.VocabFlashcard>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.VocabFlashcard>()
                VocabFlashcardScreen(
                    unitId = route.unitId,
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                )
            }

            composable<Screen.VocabQuiz>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.VocabQuiz>()
                VocabQuizScreen(
                    unitId = route.unitId,
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                )
            }

            composable<Screen.KanjiUnitDetail>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                exitTransition = {
                    val isPushingPractice = targetState.destination.hasRoute(Screen.KanjiFlashcard::class) ||
                        targetState.destination.hasRoute(Screen.KanjiQuiz::class)
                    if (isPushingPractice) {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                            targetOffset = { it / 3 }
                        ) + fadeOut(animationSpec = tween(220))
                    } else null
                },
                popEnterTransition = {
                    val isPoppingPractice = initialState.destination.hasRoute(Screen.KanjiFlashcard::class) ||
                        initialState.destination.hasRoute(Screen.KanjiQuiz::class)
                    if (isPoppingPractice) {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                            initialOffset = { it / 3 }
                        ) + fadeIn(animationSpec = tween(220))
                    } else null
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.KanjiUnitDetail>()
                KanjiUnitDetailScreen(
                    unitId = route.unitId,
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                    onStartFlashcards = {
                        navController.navigate(Screen.KanjiFlashcard(unitId = route.unitId)) {
                            launchSingleTop = true
                        }
                    },
                    onStartQuiz = {
                        navController.navigate(Screen.KanjiQuiz(unitId = route.unitId)) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable<Screen.KanjiFlashcard>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.KanjiFlashcard>()
                KanjiFlashcardScreen(
                    unitId = route.unitId,
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                )
            }

            composable<Screen.KanjiQuiz>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.KanjiQuiz>()
                KanjiQuizScreen(
                    unitId = route.unitId,
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                )
            }

            composable<Screen.GrammarUnitDetail>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                exitTransition = {
                    val isPushingPractice = targetState.destination.hasRoute(Screen.GrammarFlashcard::class) ||
                        targetState.destination.hasRoute(Screen.GrammarQuiz::class)
                    if (isPushingPractice) {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                            targetOffset = { it / 3 }
                        ) + fadeOut(animationSpec = tween(220))
                    } else null
                },
                popEnterTransition = {
                    val isPoppingPractice = initialState.destination.hasRoute(Screen.GrammarFlashcard::class) ||
                        initialState.destination.hasRoute(Screen.GrammarQuiz::class)
                    if (isPoppingPractice) {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                            initialOffset = { it / 3 }
                        ) + fadeIn(animationSpec = tween(220))
                    } else null
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.GrammarUnitDetail>()
                GrammarUnitDetailScreen(
                    unitId = route.unitId,
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                    onStartFlashcards = {
                        navController.navigate(Screen.GrammarFlashcard(unitId = route.unitId)) {
                            launchSingleTop = true
                        }
                    },
                    onStartQuiz = {
                        navController.navigate(Screen.GrammarQuiz(unitId = route.unitId)) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable<Screen.GrammarFlashcard>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.GrammarFlashcard>()
                GrammarFlashcardScreen(
                    unitId = route.unitId,
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                )
            }

            composable<Screen.GrammarQuiz>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.GrammarQuiz>()
                GrammarQuizScreen(
                    unitId = route.unitId,
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                )
            }

            composable<Screen.ReadingUnits>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                exitTransition = {
                    val isPushingPassage = targetState.destination.hasRoute(Screen.ReadingPassage::class)
                    if (isPushingPassage) {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                            targetOffset = { it / 3 }
                        ) + fadeOut(animationSpec = tween(220))
                    } else null
                },
                popEnterTransition = {
                    val isPoppingPassage = initialState.destination.hasRoute(Screen.ReadingPassage::class)
                    if (isPoppingPassage) {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                            initialOffset = { it / 3 }
                        ) + fadeIn(animationSpec = tween(220))
                    } else null
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.ReadingUnits>()
                ReadingUnitsScreen(
                    level = JlptLevel.fromString(route.level),
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                    onPassageClick = { passageId ->
                        navController.navigate(
                            Screen.ReadingPassage(passageId = passageId)
                        ) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable<Screen.ReadingPassage>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.ReadingPassage>()
                ReadingPassageScreen(
                    passageId = route.passageId,
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                    onOpenNextPassage = { nextPassageId ->
                        navController.navigate(
                            Screen.ReadingPassage(passageId = nextPassageId)
                        ) {
                            popUpTo<Screen.ReadingPassage> {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable<Screen.MatomeCheckpoint>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.MatomeCheckpoint>()
                MatomeSessionScreen(
                    checkpointId = route.checkpointId,
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                )
            }

            composable<Screen.N5MockTest>(
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(220))
                }
            ) { backStackEntry ->
                N5MockTestScreen(
                    topBarPadding = innerPadding.calculateTopPadding(),
                    bottomBarPadding = innerPadding.calculateBottomPadding(),
                    onBackClick = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.popBackStack()
                        }
                    },
                )
            }
        }
    }

    val activeAddBlockScope = addBlockSheetScope
    if (activeAddBlockScope != null && authState is AuthState.Authenticated) {
        val deckManagerViewModel: DeckManagerViewModel = koinViewModel()
        val activeBlockKeys by deckManagerViewModel.activeBlockKeys.collectAsStateWithLifecycle()

        AddBlockBottomSheet(
            activeBlockKeys = activeBlockKeys,
            scope = activeAddBlockScope,
            onDismiss = { addBlockSheetScope = null },
            onAddBlock = { topic, activityType, dailyTarget ->
                deckManagerViewModel.addBlock(
                    topic = topic,
                    activityType = activityType,
                    dailyTarget = dailyTarget,
                )
            },
            onAddStarterPack = { pack ->
                deckManagerViewModel.addStarterPack(pack = pack)
            },
        )
    }
}

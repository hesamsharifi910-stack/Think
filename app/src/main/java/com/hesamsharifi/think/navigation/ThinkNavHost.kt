package com.hesamsharifi.think.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hesamsharifi.think.BuildConfig
import com.hesamsharifi.think.core.common.AppContainer
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.ThemeMode
import com.hesamsharifi.think.feature.games.ballandcups.BallAndCupsScreen
import com.hesamsharifi.think.feature.games.colororword.ColorOrWordScreen
import com.hesamsharifi.think.feature.games.colorsequence.ColorSequenceScreen
import com.hesamsharifi.think.feature.games.cube.CubeScreen
import com.hesamsharifi.think.feature.games.finddifferent.FindDifferentScreen
import com.hesamsharifi.think.feature.games.follow.FollowScreen
import com.hesamsharifi.think.feature.games.hiddenpath.HiddenPathScreen
import com.hesamsharifi.think.feature.games.middlearrow.MiddleArrowScreen
import com.hesamsharifi.think.feature.games.nextnumber.NextNumberScreen
import com.hesamsharifi.think.feature.games.numbermemory.NumberMemoryScreen
import com.hesamsharifi.think.feature.games.numbersee.NumberSeeScreen
import com.hesamsharifi.think.feature.games.pairs.PairsScreen
import com.hesamsharifi.think.feature.games.quickmath.QuickMathScreen
import com.hesamsharifi.think.feature.games.scrambledword.ScrambledWordScreen
import com.hesamsharifi.think.feature.games.whatchanged.WhatsChangedScreen
import com.hesamsharifi.think.feature.games.whereobjects.WhereObjectsScreen
import com.hesamsharifi.think.feature.games.wordmemory.WordMemoryScreen
import com.hesamsharifi.think.feature.guide.GuideDetailScreen
import com.hesamsharifi.think.feature.guide.GuideListScreen
import com.hesamsharifi.think.feature.home.HomeScreen
import com.hesamsharifi.think.feature.settings.SettingsScreen
import com.hesamsharifi.think.feature.splash.AnimatedSplashScreen
import kotlinx.coroutines.launch

object ThinkRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val GUIDE = "guide"
    const val GUIDE_DETAIL = "guide/{gameId}"
    const val SETTINGS = "settings"
    const val GAME = "game/{gameId}"

    fun guideDetail(gameId: GameId) = "guide/${gameId.id}"
    fun game(gameId: GameId) = "game/${gameId.id}"
}

@Composable
fun ThinkNavHost(
    container: AppContainer,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val settings by container.settingsFlow.collectAsStateWithLifecycle()
    val records by container.preferencesRepository.allRecordsFlow.collectAsStateWithLifecycle(initialValue = emptyMap())

    val goHome: () -> Unit = {
        if (!navController.popBackStack(ThinkRoutes.HOME, inclusive = false)) {
            navController.navigate(ThinkRoutes.HOME) {
                popUpTo(ThinkRoutes.HOME) { inclusive = true }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = ThinkRoutes.SPLASH,
        modifier = modifier.fillMaxSize(),
        enterTransition = {
            fadeIn(tween(260)) +
                scaleIn(spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium), initialScale = 0.92f) +
                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(280))
        },
        exitTransition = {
            fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.96f)
        },
        popEnterTransition = {
            fadeIn(tween(220)) + scaleIn(tween(240), initialScale = 0.95f)
        },
        popExitTransition = {
            fadeOut(tween(200)) +
                scaleOut(tween(200), targetScale = 0.92f) +
                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(240))
        }
    ) {
        // Full-bleed edge-to-edge branded animated splash screen (~1.1s)
        composable(
            route = ThinkRoutes.SPLASH,
            enterTransition = { fadeIn(tween(100)) },
            exitTransition = { fadeOut(tween(220)) + scaleOut(tween(220), targetScale = 1.06f) }
        ) {
            AnimatedSplashScreen(
                onFinished = {
                    navController.navigate(ThinkRoutes.HOME) {
                        popUpTo(ThinkRoutes.SPLASH) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = ThinkRoutes.HOME,
            enterTransition = {
                fadeIn(tween(280)) + scaleIn(spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.94f)
            }
        ) {
            HomeScreen(
                settings = settings,
                records = records,
                onCycleTheme = {
                    val next = when (settings.themeMode) {
                        ThemeMode.SYSTEM -> ThemeMode.LIGHT
                        ThemeMode.LIGHT -> ThemeMode.DARK
                        ThemeMode.DARK -> ThemeMode.SYSTEM
                    }
                    scope.launch { container.preferencesRepository.setThemeMode(next) }
                },
                onOpenGuide = { navController.navigate(ThinkRoutes.GUIDE) },
                onOpenSettings = { navController.navigate(ThinkRoutes.SETTINGS) },
                onOpenGame = { gameId -> navController.navigate(ThinkRoutes.game(gameId)) },
                modifier = Modifier.safeDrawingPadding()
            )
        }

        composable(ThinkRoutes.GUIDE) {
            GuideListScreen(
                onBack = { navController.popBackStack() },
                onOpenGuideGame = { gameId -> navController.navigate(ThinkRoutes.guideDetail(gameId)) },
                modifier = Modifier.safeDrawingPadding()
            )
        }

        composable(
            route = ThinkRoutes.GUIDE_DETAIL,
            arguments = listOf(navArgument("gameId") { type = NavType.StringType })
        ) { entry ->
            val gameId = GameId.fromId(entry.arguments?.getString("gameId")) ?: GameId.CUBE
            GuideDetailScreen(
                gameId = gameId,
                onBack = { navController.popBackStack() },
                modifier = Modifier.safeDrawingPadding()
            )
        }

        composable(ThinkRoutes.SETTINGS) {
            SettingsScreen(
                settings = settings,
                versionName = BuildConfig.VERSION_NAME,
                onSelectTheme = { mode -> scope.launch { container.preferencesRepository.setThemeMode(mode) } },
                onToggleSound = { enabled -> scope.launch { container.preferencesRepository.setSoundEnabled(enabled) } },
                onToggleVibration = { enabled -> scope.launch { container.preferencesRepository.setVibrationEnabled(enabled) } },
                onBack = { navController.popBackStack() },
                modifier = Modifier.safeDrawingPadding()
            )
        }

        composable(
            route = ThinkRoutes.GAME,
            arguments = listOf(navArgument("gameId") { type = NavType.StringType })
        ) { entry ->
            val gameId = GameId.fromId(entry.arguments?.getString("gameId"))
            if (gameId == null) {
                goHome()
                return@composable
            }
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {
                when (gameId) {
                    GameId.CUBE -> CubeScreen(container, settings, records, goHome)
                    GameId.NUMBER_SEE -> NumberSeeScreen(container, settings, records, goHome)
                    GameId.FOLLOW -> FollowScreen(container, settings, records, goHome)
                    GameId.COLOR_SEQUENCE -> ColorSequenceScreen(container, settings, records, goHome)
                    GameId.PAIRS -> PairsScreen(container, settings, records, goHome)
                    GameId.COLOR_OR_WORD -> ColorOrWordScreen(container, settings, records, goHome)
                    GameId.NUMBER_MEMORY -> NumberMemoryScreen(container, settings, records, goHome)
                    GameId.WHATS_CHANGED -> WhatsChangedScreen(container, settings, records, goHome)
                    GameId.WHERE_ARE_OBJECTS -> WhereObjectsScreen(container, settings, records, goHome)
                    GameId.HIDDEN_PATH -> HiddenPathScreen(container, settings, records, goHome)
                    GameId.BALL_AND_CUPS -> BallAndCupsScreen(container, settings, records, goHome)
                    GameId.MIDDLE_ARROW -> MiddleArrowScreen(container, settings, records, goHome)
                    GameId.FIND_DIFFERENT -> FindDifferentScreen(container, settings, records, goHome)
                    GameId.QUICK_MATH -> QuickMathScreen(container, settings, records, goHome)
                    GameId.NEXT_NUMBER -> NextNumberScreen(container, settings, records, goHome)
                    GameId.WORD_MEMORY -> WordMemoryScreen(container, settings, records, goHome)
                    GameId.SCRAMBLED_WORD -> ScrambledWordScreen(container, settings, records, goHome)
                }
            }
        }
    }
}

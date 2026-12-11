package com.ledgerline.journal.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ledgerline.journal.di.AppContainer
import com.ledgerline.journal.di.JournalViewModelFactory
import com.ledgerline.journal.ui.components.LedgerBottomBar
import com.ledgerline.journal.ui.components.NewTradeFab
import com.ledgerline.journal.ui.navigation.Routes
import com.ledgerline.journal.ui.navigation.navigateBottom
import com.ledgerline.journal.ui.theme.Motion
import com.ledgerline.journal.ui.screens.analytics.AnalyticsScreen
import com.ledgerline.journal.ui.screens.analytics.AnalyticsViewModel
import com.ledgerline.journal.ui.screens.auth.FirebaseSetupScreen
import com.ledgerline.journal.ui.screens.auth.SignInScreen
import com.ledgerline.journal.ui.screens.calendar.CalendarScreen
import com.ledgerline.journal.ui.screens.calendar.CalendarViewModel
import com.ledgerline.journal.ui.screens.home.HomeScreen
import com.ledgerline.journal.ui.screens.home.HomeViewModel
import com.ledgerline.journal.ui.screens.review.ReviewScreen
import com.ledgerline.journal.ui.screens.review.ReviewViewModel
import com.ledgerline.journal.ui.screens.settings.SettingsScreen
import com.ledgerline.journal.ui.screens.settings.SettingsViewModel
import com.ledgerline.journal.ui.screens.trade.TradeDetailScreen
import com.ledgerline.journal.ui.screens.trade.TradeDetailViewModel
import com.ledgerline.journal.ui.screens.trade.TradeEditorScreen
import com.ledgerline.journal.ui.screens.trade.TradeEditorViewModel
import com.ledgerline.journal.ui.screens.trades.TradeListScreen
import com.ledgerline.journal.ui.screens.trades.TradesViewModel

/**
 * Decides what the user sees: Firebase setup → Google sign-in → the journal.
 */
@Composable
fun AppRoot(container: AppContainer) {
    var guest by remember { mutableStateOf(false) }
    if (guest) {
        MainApp(container, guest = true, onGuestExit = { guest = false })
        return
    }
    if (!container.isReady) {
        FirebaseSetupScreen(
            firebaseConfigured = container.firebaseConfigured,
            webClientIdPresent = !container.webClientId.isNullOrBlank(),
            onGuest = { guest = true },
        )
        return
    }

    val authRepository = container.authRepository ?: return
    val profileRepository = container.profileRepository ?: return
    val webClientId = container.webClientId ?: return

    val user by remember(authRepository) { authRepository.observeUser() }
        .collectAsStateWithLifecycle(initialValue = authRepository.currentUser())
    val current = user

    if (current == null) {
        SignInScreen(webClientId = webClientId, authRepository = authRepository, onGuest = { guest = true })
        return
    }

    // Keep the Google display name / email / photo in sync with the stored profile.
    LaunchedEffect(current.uid) {
        profileRepository.syncFromUser(current)
    }

    MainApp(container = container)
}

/** Single-activity shell: bottom navigation, floating "New trade" button and the nav graph. */
@Composable
fun MainApp(container: AppContainer, guest: Boolean = false, onGuestExit: () -> Unit = {}) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBars = currentRoute in Routes.topLevel
    val restoreScope = rememberCoroutineScope()
    val restoreRepo = if (guest) container.localTrades else container.tradeRepository
    // 20dp rise used by the page transition, in pixels.
    val pageLift = with(LocalDensity.current) { 20.dp.roundToPx() }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
        bottomBar = {
            AnimatedVisibility(
                visible = showBars,
                enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 2 },
                exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 2 },
            ) {
                LedgerBottomBar(
                    currentRoute = currentRoute,
                    onSelect = { navController.navigateBottom(it) },
                )
            }
        },
        floatingActionButton = {
            if (currentRoute == Routes.HOME || currentRoute == Routes.JOURNAL) {
                NewTradeFab(onClick = { navController.navigate(Routes.NEW_TRADE) })
            }
        },
        floatingActionButtonPosition = FabPosition.End,
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding),
            enterTransition = {
                fadeIn(tween(400, easing = Motion.Standard)) +
                    slideInVertically(tween(480, easing = Motion.Emphasized)) { pageLift }
            },
            exitTransition = {
                fadeOut(tween(200, easing = Motion.Standard)) +
                    slideOutVertically(tween(260, easing = Motion.Standard)) { -pageLift / 3 }
            },
            popEnterTransition = {
                fadeIn(tween(360, easing = Motion.Standard)) +
                    slideInVertically(tween(420, easing = Motion.Emphasized)) { -pageLift / 2 }
            },
            popExitTransition = {
                fadeOut(tween(220, easing = Motion.Standard)) +
                    slideOutVertically(tween(280, easing = Motion.Standard)) { pageLift / 2 }
            },
        ) {
            composable(Routes.HOME) {
                val vm: HomeViewModel = viewModel(factory = remember(container) { JournalViewModelFactory(container, guest = guest) })
                HomeScreen(
                    viewModel = vm,
                    onOpenTrade = { id -> navController.navigate(Routes.detail(id)) },
                    onNewTrade = { navController.navigate(Routes.NEW_TRADE) },
                    onOpenJournal = { navController.navigateBottom(Routes.JOURNAL) },
                    onOpenAnalytics = { navController.navigateBottom(Routes.ANALYTICS) },
                    onOpenReview = { navController.navigate(Routes.REVIEW) },
                )
            }

            composable(Routes.REVIEW) {
                val vm: ReviewViewModel = viewModel(factory = remember(container) { JournalViewModelFactory(container, guest = guest) })
                ReviewScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Routes.JOURNAL) {
                val vm: TradesViewModel = viewModel(factory = remember(container) { JournalViewModelFactory(container, guest = guest) })
                TradeListScreen(
                    viewModel = vm,
                    onOpenTrade = { id -> navController.navigate(Routes.detail(id)) },
                    onNewTrade = { navController.navigate(Routes.NEW_TRADE) },
                )
            }

            composable(Routes.CALENDAR) {
                val vm: CalendarViewModel = viewModel(factory = remember(container) { JournalViewModelFactory(container, guest = guest) })
                CalendarScreen(
                    viewModel = vm,
                    onOpenTrade = { id -> navController.navigate(Routes.detail(id)) },
                )
            }

            composable(Routes.ANALYTICS) {
                val vm: AnalyticsViewModel = viewModel(factory = remember(container) { JournalViewModelFactory(container, guest = guest) })
                AnalyticsScreen(viewModel = vm, onOpenJournal = { navController.navigateBottom(Routes.JOURNAL) })
            }

            composable(Routes.SETTINGS) {
                val vm: SettingsViewModel = viewModel(factory = remember(container) { JournalViewModelFactory(container, guest = guest) })
                SettingsScreen(viewModel = vm, guest = guest, onSignedOut = { if (guest) onGuestExit() else navController.popBackStack(Routes.HOME, false) })
            }

            composable(Routes.NEW_TRADE) {
                val vm: TradeEditorViewModel = viewModel(
                    factory = remember(container) { JournalViewModelFactory(container, tradeId = null, guest = guest) },
                )
                TradeEditorScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.TRADE_EDIT,
                arguments = listOf(navArgument(Routes.ARG_TRADE_ID) { type = NavType.StringType }),
            ) { entry ->
                val tradeId = entry.arguments?.getString(Routes.ARG_TRADE_ID)
                val vm: TradeEditorViewModel = viewModel(
                    factory = remember(container, tradeId) { JournalViewModelFactory(container, tradeId, guest) },
                )
                TradeEditorScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.TRADE_DETAIL,
                arguments = listOf(navArgument(Routes.ARG_TRADE_ID) { type = NavType.StringType }),
            ) { entry ->
                val tradeId = entry.arguments?.getString(Routes.ARG_TRADE_ID)
                val vm: TradeDetailViewModel = viewModel(
                    factory = remember(container, tradeId) { JournalViewModelFactory(container, tradeId, guest) },
                )
                TradeDetailScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate(Routes.edit(id)) },
                    onRestore = { trade ->
                        restoreRepo?.let { repo ->
                            restoreScope.launch { repo.save(trade) }
                        }
                    },
                )
            }
        }
    }
}

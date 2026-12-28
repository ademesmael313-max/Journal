package com.ledgerline.journal.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ledgerline.journal.domain.CloseTradeOperations
import com.ledgerline.journal.reminder.ReviewReminder
import androidx.compose.ui.platform.LocalContext
import com.ledgerline.journal.di.AppContainer
import com.ledgerline.journal.di.JournalViewModelFactory
import com.ledgerline.journal.ui.components.LedgerBottomBar
import com.ledgerline.journal.ui.components.LedgerToastHost
import com.ledgerline.journal.ui.components.ToastController
import com.ledgerline.journal.ui.navigation.Routes
import com.ledgerline.journal.ui.navigation.navigateBottom
import com.ledgerline.journal.ui.screens.charts.ChartsScreen
import com.ledgerline.journal.ui.screens.analytics.AnalyticsScreen
import com.ledgerline.journal.ui.screens.analytics.AnalyticsViewModel
import com.ledgerline.journal.ui.screens.auth.FirebaseSetupScreen
import com.ledgerline.journal.ui.screens.auth.SignInScreen
import com.ledgerline.journal.ui.screens.home.HomeScreen
import com.ledgerline.journal.ui.screens.home.HomeViewModel
import com.ledgerline.journal.ui.screens.playbook.PlaybookViewModel
import com.ledgerline.journal.ui.screens.playbook.PlaybookScreen
import com.ledgerline.journal.ui.screens.sessions.SessionTrackerScreen
import com.ledgerline.journal.ui.screens.risk.RiskCalculatorScreen
import com.ledgerline.journal.ui.screens.settings.SettingsScreen
import com.ledgerline.journal.ui.screens.settings.SettingsPage
import com.ledgerline.journal.ui.screens.settings.SettingsPageScreen
import com.ledgerline.journal.ui.screens.settings.SettingsViewModel
import com.ledgerline.journal.ui.screens.trade.TradeDetailScreen
import com.ledgerline.journal.ui.screens.trade.TradeDetailViewModel
import com.ledgerline.journal.ui.screens.trade.TradeEditorScreen
import com.ledgerline.journal.ui.screens.trade.PreTradeCheckInScreen
import com.ledgerline.journal.ui.screens.trade.CheckInStep
import com.ledgerline.journal.ui.screens.trade.TradeEditorViewModel
import com.ledgerline.journal.ui.screens.trades.TradeListScreen
import com.ledgerline.journal.ui.screens.trades.TradesViewModel
import kotlinx.coroutines.launch

/**
 * Decides what the user sees: Firebase setup → Google sign-in → the journal.
 */
@Composable
fun AppRoot(container: AppContainer, openReviewRequest: Int = 0, onReviewRequestHandled: () -> Unit = {}) {
    if (!container.isReady) {
        var guestActive by rememberSaveable { mutableStateOf(true) }
        if (guestActive) MainApp(container = container, guest = true, onGuestExit = { guestActive = false }, openReviewRequest = openReviewRequest, onReviewRequestHandled = onReviewRequestHandled)
        else FirebaseSetupScreen(container.firebaseConfigured, !container.webClientId.isNullOrBlank(), onContinueGuest = { guestActive = true })
        return
    }

    val authRepository = container.authRepository ?: return
    val profileRepository = container.profileRepository ?: return
    val webClientId = container.webClientId ?: return

    val user by remember(authRepository) { authRepository.observeUser() }
        .collectAsStateWithLifecycle(initialValue = authRepository.currentUser())
    val current = user

    if (current == null) {
        val context = LocalContext.current
        LaunchedEffect(Unit) { ReviewReminder.disableIfSignedInOwner(context) }
        SignInScreen(webClientId = webClientId, authRepository = authRepository)
        return
    }

    // Keep the Google display name / email / photo in sync with the stored profile.
    val context = LocalContext.current
    LaunchedEffect(current.uid) {
        if (ReviewReminder.enabled(context) && ReviewReminder.owner(context) != "uid:${current.uid}") ReviewReminder.disable(context)
        profileRepository.syncFromUser(current)
    }

    MainApp(container = container, openReviewRequest = openReviewRequest, onReviewRequestHandled = onReviewRequestHandled)
}

/** Single-activity shell: bottom navigation and the nav graph. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun MainApp(container: AppContainer, guest: Boolean = false, onGuestExit: () -> Unit = {}, openReviewRequest: Int = 0, onReviewRequestHandled: () -> Unit = {}) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBars = currentRoute in Routes.topLevel
    val toast = remember { ToastController() }
    val scope = rememberCoroutineScope()
    // Do not bypass an editor's discard prompt or cancel a settings operation for a reminder.
    // The pending request is handled as soon as the user leaves Settings normally.
    LaunchedEffect(openReviewRequest, currentRoute) {
        val inSettings = currentRoute == Routes.SETTINGS || currentRoute in SettingsPage.entries.map { it.route }
        if (openReviewRequest > 0 && currentRoute != null && currentRoute != Routes.JOURNAL && !inSettings) navController.navigateBottom(Routes.JOURNAL)
    }
    // Kept here so a deleted trade can still be put back after the detail screen closes.
    val tradeStore = if (guest) container.localTrades else container.tradeRepository

    SharedTransitionLayout {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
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
                    onNewTrade = { navController.navigate(Routes.newTrade(fromFab = true)) { launchSingleTop = true } },
                    newTradeModifier = Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "new-trade-fab"),
                        animatedVisibilityScope = this,
                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                    ).clip(RoundedCornerShape(18.dp)),
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                if (targetState.isFabEditor() || initialState.isFabEditor() || targetState.destination.route == Routes.TRADE_DETAIL || initialState.destination.route == Routes.TRADE_DETAIL) fadeIn(tween(220))
                else if (targetState.destination.route in Routes.topLevel) fadeIn(tween(180))
                else slideInHorizontally(tween(300)) { it }
            },
            exitTransition = {
                if (targetState.isFabEditor() || initialState.isFabEditor() || targetState.destination.route == Routes.TRADE_DETAIL || initialState.destination.route == Routes.TRADE_DETAIL) fadeOut(tween(220))
                else if (targetState.destination.route in Routes.topLevel) fadeOut(tween(180))
                else scaleOut(targetScale = 0.96f, animationSpec = tween(300)) + fadeOut(tween(300), targetAlpha = 0.72f)
            },
            popEnterTransition = {
                if (initialState.isFabEditor() || targetState.isFabEditor() || initialState.destination.route == Routes.TRADE_DETAIL || targetState.destination.route == Routes.TRADE_DETAIL) fadeIn(tween(220))
                else if (initialState.destination.route in Routes.topLevel) fadeIn(tween(180))
                else scaleIn(initialScale = 0.96f, animationSpec = tween(280)) + fadeIn(tween(280), initialAlpha = 0.72f)
            },
            popExitTransition = {
                if (initialState.isFabEditor() || targetState.isFabEditor() || initialState.destination.route == Routes.TRADE_DETAIL || targetState.destination.route == Routes.TRADE_DETAIL) fadeOut(tween(220))
                else if (initialState.destination.route in Routes.topLevel) fadeOut(tween(180))
                else slideOutHorizontally(tween(280)) { it }
            },
        ) {
            composable(Routes.HOME) {
                val vm: HomeViewModel = viewModel(factory = remember(container) { JournalViewModelFactory(container, guest = guest) })
                HomeScreen(
                    viewModel = vm,
                    onOpenTrade = { id -> navController.navigate(Routes.detail(id, Routes.HOME)) },
                    tradeCardModifier = { id ->
                        Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "trade-${Routes.HOME}-$id"),
                            animatedVisibilityScope = this,
                            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                        ).clip(RoundedCornerShape(24.dp))
                    },
                    onNewTrade = { navController.navigate(Routes.newTrade()) },
                    onOpenJournal = { navController.navigateBottom(Routes.JOURNAL) },
                    onOpenAnalytics = { navController.navigateBottom(Routes.ANALYTICS) },
                    onOpenSessions = { navController.navigate(Routes.SESSIONS) },
                    onOpenRisk = { navController.navigate(Routes.RISK) },
                    onOpenCharts = { navController.navigate(Routes.CHARTS) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onClosed = { receipt ->
                        toast.show("Trade closed", "Undo") {
                            scope.launch {
                                val repository = tradeStore
                                if (repository == null) toast.show("Could not undo: journal unavailable")
                                else CloseTradeOperations(repository).undo(receipt).fold(
                                    onSuccess = { toast.show("Trade reopened") },
                                    onFailure = { toast.show(it.message ?: "Could not undo trade closure") },
                                )
                            }
                        }
                    },
                )
            }

            composable(Routes.CHARTS) {
                ChartsScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.RISK) {
                val vm: HomeViewModel = viewModel(factory = remember(container) { JournalViewModelFactory(container, guest = guest) })
                val profile by vm.profile.collectAsStateWithLifecycle()
                RiskCalculatorScreen(onBack = { navController.popBackStack() }, warningPercent = profile?.riskPercent)
            }

            composable(Routes.SESSIONS) {
                SessionTrackerScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.JOURNAL) {
                val vm: TradesViewModel = viewModel(factory = remember(container) { JournalViewModelFactory(container, guest = guest) })
                TradeListScreen(
                    viewModel = vm,
                    onOpenTrade = { id -> navController.navigate(Routes.detail(id, Routes.JOURNAL)) },
                    onOpenCalendarTrade = { id -> navController.navigate(Routes.detail(id)) },
                    openCalendarRequest = openReviewRequest,
                    onCalendarRequestHandled = onReviewRequestHandled,
                    tradeCardModifier = { id ->
                        Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "trade-${Routes.JOURNAL}-$id"),
                            animatedVisibilityScope = this,
                            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                        ).clip(RoundedCornerShape(24.dp))
                    },
                    onNewTrade = { navController.navigate(Routes.newTrade()) },
                )
            }

            composable(Routes.ANALYTICS) {
                val vm: AnalyticsViewModel = viewModel(factory = remember(container) { JournalViewModelFactory(container, guest = guest) })
                AnalyticsScreen(viewModel = vm, onOpenJournal = { navController.navigateBottom(Routes.JOURNAL) })
            }

            composable(Routes.PLAYBOOK) {
                val vm: PlaybookViewModel = viewModel(factory = remember(container, guest) { JournalViewModelFactory(container, guest = guest) })
                PlaybookScreen(viewModel = vm)
            }

            composable(Routes.SETTINGS) { entry ->
                val vm: SettingsViewModel = viewModel(viewModelStoreOwner = entry, factory = remember(container, guest) { JournalViewModelFactory(container, guest = guest) })
                SettingsScreen(viewModel = vm, guest = guest, onBack = { navController.popBackStack() },
                    onOpen = { page -> navController.navigate(page.route) },
                    onSignedOut = { if (guest) onGuestExit() else navController.popBackStack(Routes.HOME, false) })
            }
            listOf(SettingsPage.ACCOUNT, SettingsPage.RISK, SettingsPage.DATA, SettingsPage.INTEGRATIONS).forEach { page ->
                composable(page.route) { entry ->
                    val parent = remember(entry) { navController.getBackStackEntry(Routes.SETTINGS) }
                    val vm: SettingsViewModel = viewModel(viewModelStoreOwner = parent, factory = remember(container, guest) { JournalViewModelFactory(container, guest = guest) })
                    SettingsPageScreen(page = page, viewModel = vm, guest = guest, onBack = { navController.popBackStack() })
                }
            }

            composable(
                Routes.NEW_TRADE,
                arguments = listOf(navArgument(Routes.ARG_FROM_FAB) { type = NavType.BoolType; defaultValue = false }),
            ) { entry ->
                val vm: TradeEditorViewModel = viewModel(
                    factory = remember(container) { JournalViewModelFactory(container, tradeId = null, guest = guest) },
                )
                val editorModifier = if (entry.arguments?.getBoolean(Routes.ARG_FROM_FAB) == true) {
                    Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "new-trade-fab"),
                        animatedVisibilityScope = this,
                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                    )
                } else Modifier
                val checkInStep by vm.checkInStep.collectAsStateWithLifecycle()
                if (checkInStep == CheckInStep.EDITOR) {
                    TradeEditorScreen(
                        viewModel = vm,
                        modifier = editorModifier,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() },
                    )
                } else {
                    PreTradeCheckInScreen(vm, onBack = { navController.popBackStack() }, modifier = editorModifier)
                }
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
                arguments = listOf(
                    navArgument(Routes.ARG_TRADE_ID) { type = NavType.StringType },
                    navArgument(Routes.ARG_ORIGIN) { type = NavType.StringType; defaultValue = Routes.ORIGIN_NONE },
                ),
            ) { entry ->
                val tradeId = entry.arguments?.getString(Routes.ARG_TRADE_ID)
                val vm: TradeDetailViewModel = viewModel(
                    factory = remember(container, tradeId) { JournalViewModelFactory(container, tradeId, guest) },
                )
                val origin = entry.arguments?.getString(Routes.ARG_ORIGIN)
                var deleted by remember(entry) { mutableStateOf(false) }
                val detailModifier = if (!deleted && tradeId != null && origin in listOf(Routes.HOME, Routes.JOURNAL)) {
                    Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "trade-$origin-$tradeId"),
                        animatedVisibilityScope = this,
                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                    ).clip(RoundedCornerShape(24.dp))
                } else Modifier
                TradeDetailScreen(
                    viewModel = vm,
                    modifier = detailModifier,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate(Routes.edit(id)) },
                    onClosed = { receipt ->
                        toast.show("Trade closed", "Undo") {
                            scope.launch {
                                val repository = tradeStore
                                if (repository == null) toast.show("Could not undo: journal unavailable")
                                else CloseTradeOperations(repository).undo(receipt).fold(
                                    onSuccess = { toast.show("Trade reopened") },
                                    onFailure = { toast.show(it.message ?: "Could not undo trade closure") },
                                )
                            }
                        }
                    },
                    onDeleted = { trade ->
                        deleted = true
                        toast.show("Trade deleted", "Undo") {
                            scope.launch { tradeStore?.save(trade) }
                        }
                    },
                )
            }
        }
        LedgerToastHost(toast)
        }
    }
    }
}

private fun NavBackStackEntry.isFabEditor(): Boolean =
    destination.route == Routes.NEW_TRADE && arguments?.getBoolean(Routes.ARG_FROM_FAB) == true

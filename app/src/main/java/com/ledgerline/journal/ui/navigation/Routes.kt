package com.ledgerline.journal.ui.navigation

import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController

/** Route names used by the single-activity NavHost. */
object Routes {
    const val HOME = "home"
    const val JOURNAL = "journal"
    const val ANALYTICS = "analytics"
    const val SETTINGS = "settings"
    const val SETTINGS_ACCOUNT = "settings/account"
    const val SETTINGS_RISK = "settings/risk"
    const val SETTINGS_DATA = "settings/data"
    const val SETTINGS_INTEGRATIONS = "settings/integrations"
    const val PLAYBOOK = "playbook"

    const val SESSIONS = "sessions"
    const val RISK = "risk"
    const val CHARTS = "charts"
    const val NEW_TRADE = "new?fromFab={fromFab}"
    const val ARG_FROM_FAB = "fromFab"
    const val TRADE_DETAIL = "trade/{tradeId}?origin={origin}"
    const val TRADE_EDIT = "trade/{tradeId}/edit"
    const val ARG_TRADE_ID = "tradeId"
    const val ARG_ORIGIN = "origin"
    const val ORIGIN_NONE = "none"

    /** Destinations that show the bottom navigation. */
    val topLevel: List<String> = listOf(HOME, JOURNAL, ANALYTICS, PLAYBOOK)

    fun newTrade(fromFab: Boolean = false) = if (fromFab) "new?fromFab=true" else "new"
    fun detail(tradeId: String, origin: String = ORIGIN_NONE) = "trade/$tradeId?origin=$origin"
    fun edit(tradeId: String) = "trade/$tradeId/edit"
}

/**
 * Bottom-bar navigation with the usual "keep each tab's state" behaviour:
 * pops back to the start destination, saves state and restores it when returning.
 */
fun NavHostController.navigateBottom(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

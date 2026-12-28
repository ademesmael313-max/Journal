package com.ledgerline.journal.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ledgerline.journal.ui.navigation.Routes
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BottomNavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun selectingTabsMovesIndicatorAndCenterIsAnAction() {
        compose.mainClock.autoAdvance = false
        var actions = 0
        compose.setContent {
            var route by remember { mutableStateOf(Routes.HOME) }
            LedgerBottomBar(route, { route = it }, { actions++ })
        }
        compose.waitForIdle()
        compose.onNodeWithText("Today").assertIsSelected()
        val start = compose.onNodeWithTag("bottom-nav-indicator").fetchSemanticsNode().boundsInRoot
        compose.onNodeWithContentDescription("New trade").performClick()
        compose.runOnIdle { assertTrue(actions == 1) }
        compose.onNodeWithText("Today").assertIsSelected()
        compose.onNodeWithText("Insights").performClick()
        compose.mainClock.advanceTimeBy(100)
        val moving = compose.onNodeWithTag("bottom-nav-indicator").fetchSemanticsNode().boundsInRoot
        assertTrue(moving.left > start.left)
        compose.onNodeWithText("Playbook").performClick()
        compose.mainClock.advanceTimeBy(2000)
        compose.onNodeWithText("Playbook").assertIsSelected()
        val end = compose.onNodeWithTag("bottom-nav-indicator").fetchSemanticsNode().boundsInRoot
        val plus = compose.onNodeWithContentDescription("New trade").fetchSemanticsNode().boundsInRoot
        assertTrue(end.left >= plus.right)
        compose.onNodeWithText("Journal").performClick()
        compose.mainClock.advanceTimeBy(2000)
        compose.onNodeWithText("Journal").assertIsSelected()
    }
}

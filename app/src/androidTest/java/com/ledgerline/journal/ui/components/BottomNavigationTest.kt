package com.ledgerline.journal.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ledgerline.journal.ui.navigation.Routes
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BottomNavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun selectingTabsMovesIndicatorAndChangesSelection() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            var route by remember { mutableStateOf(Routes.HOME) }
            LedgerBottomBar(route, { route = it })
        }
        compose.waitForIdle()
        compose.onNodeWithText("Home").assertIsSelected()
        val start = compose.onNodeWithTag("bottom-nav-indicator").fetchSemanticsNode().boundsInRoot
        compose.onNodeWithText("Insights").performClick()
        compose.mainClock.advanceTimeBy(100)
        val moving = compose.onNodeWithTag("bottom-nav-indicator").fetchSemanticsNode().boundsInRoot
        assertTrue(moving.left > start.left)
        compose.onNodeWithText("You").performClick()
        compose.mainClock.advanceTimeBy(2000)
        compose.onNodeWithText("You").assertIsSelected()
        compose.onNodeWithText("Home").performClick()
        compose.mainClock.advanceTimeBy(2000)
        compose.onNodeWithText("Home").assertIsSelected()
    }
}

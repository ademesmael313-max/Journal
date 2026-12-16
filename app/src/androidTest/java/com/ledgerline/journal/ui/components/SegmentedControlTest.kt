package com.ledgerline.journal.ui.components

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SegmentedControlTest {
    @get:Rule val compose = createComposeRule()

    @Test fun selectionAndLeadingEdgeAnimation() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            var selected by remember { mutableStateOf("Long") }
            SegmentedControl(listOf("Long", "Short"), selected, { it }, { selected = it }, Modifier.width(300.dp))
        }
        compose.waitForIdle()
        val start = compose.onNodeWithTag("segmented-indicator").fetchSemanticsNode().boundsInRoot
        compose.onNodeWithText("Short").performClick()
        compose.mainClock.advanceTimeBy(100)
        val mid = compose.onNodeWithTag("segmented-indicator").fetchSemanticsNode().boundsInRoot
        assertTrue("The leading edge should move farther than the trailing edge", mid.right - start.right > mid.left - start.left)
        compose.mainClock.advanceTimeBy(2000)
        compose.onNodeWithText("Short").assertIsSelected()
        val settled = compose.onNodeWithTag("segmented-indicator").fetchSemanticsNode().boundsInRoot
        compose.onNodeWithText("Long").performClick()
        compose.mainClock.advanceTimeBy(100)
        val reverse = compose.onNodeWithTag("segmented-indicator").fetchSemanticsNode().boundsInRoot
        assertTrue("The leading edge should move first in reverse", settled.left - reverse.left > settled.right - reverse.right)
    }
}

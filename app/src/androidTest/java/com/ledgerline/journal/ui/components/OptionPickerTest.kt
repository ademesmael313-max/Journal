package com.ledgerline.journal.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class OptionPickerTest {
    @get:Rule val compose = createComposeRule()

    @Test fun pickerOpensFromAnchorAndSelectsAnOption() {
        compose.setContent {
            var selected by remember { mutableStateOf<String?>(null) }
            OptionPicker("Market", listOf("Trending", "Ranging"), selected, { it }, { selected = it })
        }
        compose.onNodeWithText("Not set").performClick()
        compose.onNodeWithText("Trending").assertIsDisplayed().performClick()
        compose.onNodeWithText("Trending").assertIsDisplayed()
        compose.onNodeWithText("Trending").performClick()
        compose.onNodeWithText("Not set").performClick()
        compose.onNodeWithText("Not set").assertIsDisplayed()
    }
}

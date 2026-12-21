package com.ledgerline.journal.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class LiquidSwitchTest {
    @get:Rule val compose = createComposeRule()

    @Test fun rowExposesOneToggleAndUpdatesImmediately() {
        compose.setContent {
            var checked by remember { mutableStateOf(false) }
            SwitchRow("Trade closed", checked, { checked = it }, subtitle = "Exit details")
        }
        compose.onNodeWithText("Trade closed").assertIsOff().performClick().assertIsOn()
        compose.onNodeWithText("Trade closed").performClick().assertIsOff()
    }
}

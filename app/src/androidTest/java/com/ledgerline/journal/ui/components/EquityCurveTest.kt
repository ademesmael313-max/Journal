package com.ledgerline.journal.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.ledgerline.journal.domain.EquityPoint
import com.ledgerline.journal.util.Format
import org.junit.Rule
import org.junit.Test

class EquityCurveTest {
    @get:Rule val compose = createComposeRule()

    @Test fun descriptionUpdatesWhenAmountsAreHiddenAndShown() {
        val hidden = mutableStateOf(false)
        val points = listOf(EquityPoint(0, 100.0), EquityPoint(1, 150.0))
        compose.setContent {
            EquityCurve(points, Modifier.size(100.dp).testTag("curve"), hideAmounts = hidden.value)
        }
        val shown = "Equity curve over 1 closed trades. Starts at ${Format.grouped(100.0, 0)} and ends at ${Format.grouped(150.0, 0)}."
        compose.onNodeWithTag("curve").assertContentDescriptionEquals(shown)
        compose.runOnIdle { hidden.value = true }
        compose.onNodeWithTag("curve").assertContentDescriptionEquals("Equity curve over 1 closed trades. Amounts hidden.")
        compose.runOnIdle { hidden.value = false }
        compose.onNodeWithTag("curve").assertContentDescriptionEquals(shown)
    }

    @Test fun insufficientDataDescriptionDoesNotChangeWhenHidden() {
        val hidden = mutableStateOf(false)
        val points = listOf(EquityPoint(0, 100.0))
        compose.setContent {
            EquityCurve(points, Modifier.size(100.dp).testTag("curve"), hideAmounts = hidden.value)
        }
        val emptyDescription = "Equity curve. Not enough closed trades to draw it yet."
        compose.onNodeWithTag("curve").assertContentDescriptionEquals(emptyDescription)
        compose.runOnIdle { hidden.value = true }
        compose.onNodeWithTag("curve").assertContentDescriptionEquals(emptyDescription)
    }
}

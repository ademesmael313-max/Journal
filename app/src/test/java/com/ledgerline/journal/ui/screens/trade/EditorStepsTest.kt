package com.ledgerline.journal.ui.screens.trade

import com.ledgerline.journal.data.model.Side
import com.ledgerline.journal.data.model.Trade
import org.junit.Assert.*
import org.junit.Test

class EditorStepsTest {
    private val valid = TradeForm(symbol = "EURUSD", quantity = "1", entryPrice = "100", entryTime = 1000L)

    @Test fun invalidFieldsMapToFirstStepInVisualOrder() {
        val errors = validateTradeForm(valid.copy(symbol = "", focusLevel = "15", sleepHours = "25"), null)
        assertEquals("symbol", firstInvalidEditorField(errors))
        assertEquals(EditorStep.POSITION, stepForField(firstInvalidEditorField(errors)!!))
        val process = validateTradeForm(valid.copy(focusLevel = "0", sleepHours = "25"), null)
        assertEquals("focusLevel", firstInvalidEditorField(process))
        assertEquals(EditorStep.PROCESS, stepForField(firstInvalidEditorField(process)!!))
        assertTrue(validateTradeForm(valid, null).isEmpty())
    }

    @Test fun existingRulesForClosedTradesAndStopSideArePreserved() {
        val errors = validateTradeForm(valid.copy(isClosed = true, side = Side.LONG, stopLoss = "101"), null)
        assertTrue(errors.containsKey("exitPrice")); assertTrue(errors.containsKey("exitTime")); assertTrue(errors.containsKey("stopLoss"))
        assertEquals("stopLoss", firstInvalidEditorField(errors))
    }

    @Test fun brokerExecutionValidationRemainsInForce() {
        val original = Trade(symbol = "EURUSD", quantity = 1.0, entryPrice = 100.0, entryTime = 1000L, brokerNetPnl = 10.0)
        assertTrue(validateTradeForm(valid.copy(quantity = "2"), original).containsKey("save"))
        assertFalse(validateTradeForm(valid, original).containsKey("save"))
    }

    @Test fun detectsEditsAndPendingTagWithoutFalsePositiveForUntouchedDraft() {
        assertFalse(hasEditorChanges(valid, valid))
        assertFalse(hasEditorChanges(valid, null, "draft"))
        assertTrue(hasEditorChanges(valid.copy(notes = "note"), valid))
        assertTrue(hasEditorChanges(valid, valid, "idea"))
        assertFalse(hasEditorChanges(valid, valid, "  "))
        assertFalse(hasEditorChanges(valid.copy(notes = "note").copy(notes = ""), valid))
    }
}

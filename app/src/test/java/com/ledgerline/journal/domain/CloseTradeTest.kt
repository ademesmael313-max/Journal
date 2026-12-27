package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Side
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.repo.TradeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class CloseTradeTest {
    private fun open(side: Side = Side.LONG) = Trade(
        id = "t1", side = side, entryPrice = 100.0, quantity = 2.0, stopLoss = 90.0,
        entryTime = 1000L, fees = 1.0, notes = "original",
    )

    @Test fun validatesPriceFeesTimeAndDecimalSeparators() {
        val trade = open()
        assertEquals(emptyMap<String, String>(), validateCloseTrade(trade, CloseTradeInput("101,5", 1000L, "2.25")).errors)
        assertEquals(101.5, parseCloseDecimal("101,5")!!, 0.0)
        assertEquals(101.5, parseCloseDecimal("101.5")!!, 0.0)
        listOf("", "0", "-1", "NaN", "Infinity", "1,234.5", "1.2.3").forEach {
            assertTrue(validateCloseTrade(trade, CloseTradeInput(it, 1000L, "0")).errors.containsKey("exitPrice"))
        }
        assertTrue(validateCloseTrade(trade, CloseTradeInput("1", 999L, "0")).errors.containsKey("exitTime"))
        assertTrue(validateCloseTrade(trade, CloseTradeInput("1", null, "0")).errors.containsKey("exitTime"))
        assertTrue(validateCloseTrade(trade, CloseTradeInput("1", 1000L, "-1")).errors.containsKey("fees"))
        assertEquals(0.0, validateCloseTrade(trade, CloseTradeInput("1", 1000L, "")).fees!!, 0.0)
        assertTrue(validateCloseTrade(trade.copy(brokerNetPnl = 10.0), CloseTradeInput("1", 1000L, "0")).errors.containsKey("trade"))
    }

    @Test fun previewUsesExistingMathForLongAndShortAndFees() {
        val long = open().copy(exitPrice = 110.0, exitTime = 2000L, fees = 3.0)
        val short = open(Side.SHORT).copy(exitPrice = 90.0, exitTime = 2000L, fees = 3.0)
        assertEquals(17.0, long.pnl, 0.0)
        assertEquals(17.0, short.pnl, 0.0)
        assertEquals(0.85, long.r!!, 0.0)
        assertEquals(0.85, short.r!!, 0.0)
    }

    private class FakeTrades(initial: Trade) : TradeRepository(null, { null }) {
        val state = MutableStateFlow<List<Trade>?>(listOf(initial))
        var fail = false
        var saves = 0
        override fun observeTrades(): Flow<List<Trade>?> = state
        override suspend fun save(trade: Trade): Result<String> {
            saves++
            if (fail) return Result.failure(IllegalStateException("save failed"))
            state.value = listOf(trade)
            return Result.success(trade.id)
        }
    }

    @Test fun saveFailureDoesNotChangeTradeAndUndoRestoresCloseFields() = runBlocking {
        val original = open()
        val repo = FakeTrades(original)
        val operations = CloseTradeOperations(repo)
        val input = CloseTradeInput("110", 2000L, "3")
        repo.fail = true
        assertTrue(operations.close(original, input).isFailure)
        assertEquals(original, repo.state.value!!.single())
        repo.fail = false
        val receipt = operations.close(original, input).getOrThrow()
        assertEquals(110.0, repo.state.value!!.single().exitPrice!!, 0.0)
        repo.state.value = listOf(receipt.closed.copy(notes = "edited later"))
        operations.undo(receipt).getOrThrow()
        val reopened = repo.state.value!!.single()
        assertNull(reopened.exitPrice)
        assertNull(reopened.exitTime)
        assertEquals(original.fees, reopened.fees, 0.0)
        assertEquals("edited later", reopened.notes)
    }

    @Test fun undoRejectsChangedCloseDetailsAndReportsSaveFailure() = runBlocking {
        val repo = FakeTrades(open())
        val operations = CloseTradeOperations(repo)
        val receipt = operations.close(open(), CloseTradeInput("110", 2000L, "3")).getOrThrow()
        repo.state.value = listOf(receipt.closed.copy(fees = 4.0))
        assertTrue(operations.undo(receipt).isFailure)
        repo.state.value = listOf(receipt.closed)
        repo.fail = true
        assertTrue(operations.undo(receipt).isFailure)
        assertEquals(receipt.closed, repo.state.value!!.single())
    }
}

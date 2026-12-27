package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.repo.TradeRepository
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** Accept a single comma or dot as the decimal separator, never thousands separators. */
fun parseCloseDecimal(raw: String): Double? {
    val text = raw.trim()
    if (!text.matches(Regex("-?(?:[0-9]+(?:[.,][0-9]*)?|[.,][0-9]+)"))) return null
    return text.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}

data class CloseTradeInput(val exitPrice: String, val exitTime: Long?, val fees: String)

data class CloseTradeValidation(val errors: Map<String, String>, val exitPrice: Double?, val fees: Double?)

fun validateCloseTrade(trade: Trade, input: CloseTradeInput): CloseTradeValidation {
    val price = parseCloseDecimal(input.exitPrice)
    val fees = if (input.fees.isBlank()) 0.0 else parseCloseDecimal(input.fees)
    val errors = buildMap {
        if (!trade.isOpen) put("trade", "This trade is already closed.")
        if (trade.brokerNetPnl != null) put("trade", "Broker-reported execution details cannot be changed.")
        if (price == null || price <= 0.0) put("exitPrice", "Exit price must be above zero")
        if (input.exitTime == null) put("exitTime", "Pick an exit time")
        else if (input.exitTime < trade.entryTime) put("exitTime", "Exit cannot be before entry")
        if (fees == null || fees < 0.0) put("fees", "Fees must be a non-negative number")
    }
    return CloseTradeValidation(errors, price, fees)
}

data class CloseTradeReceipt(val before: Trade, val closed: Trade)

/** Uses the existing repository for both guest and signed-in journals. */
class CloseTradeOperations(private val repository: TradeRepository) {
    suspend fun close(trade: Trade, input: CloseTradeInput): Result<CloseTradeReceipt> {
        val validation = validateCloseTrade(trade, input)
        if (validation.errors.isNotEmpty()) return Result.failure(IllegalArgumentException(validation.errors.values.first()))
        val closed = trade.copy(exitPrice = validation.exitPrice, exitTime = input.exitTime, fees = requireNotNull(validation.fees))
        return repository.save(closed).map { CloseTradeReceipt(trade, closed) }
    }

    suspend fun undo(receipt: CloseTradeReceipt): Result<Unit> = runCatching {
        val trades = withTimeoutOrNull(5_000) { repository.observeTrades().filterNotNull().first() }
            ?: error("Journal unavailable; undo was not applied.")
        val current = trades.firstOrNull { it.id == receipt.closed.id }
            ?: error("Trade no longer exists; undo was not applied.")
        check(current.exitPrice == receipt.closed.exitPrice && current.exitTime == receipt.closed.exitTime &&
            current.fees == receipt.closed.fees && current.brokerNetPnl == receipt.closed.brokerNetPnl) {
            "Trade closing details changed; undo was not applied."
        }
        repository.save(current.copy(
            exitPrice = receipt.before.exitPrice,
            exitTime = receipt.before.exitTime,
            fees = receipt.before.fees,
            brokerNetPnl = receipt.before.brokerNetPnl,
        )).getOrThrow()
        Unit
    }
}

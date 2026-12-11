package com.ledgerline.journal.ui.screens.risk

import java.math.BigDecimal
import java.math.RoundingMode

internal data class RiskResult(val budget: BigDecimal, val lots: BigDecimal, val actualRisk: BigDecimal, val reward: BigDecimal?)

/** Tick value is in the account currency, per tick, for one lot. */
internal fun calculateRisk(balance: BigDecimal, riskPercent: BigDecimal, stopTicks: BigDecimal, tickValue: BigDecimal, lotStep: BigDecimal, targetTicks: BigDecimal?): RiskResult {
    require(balance > BigDecimal.ZERO && riskPercent > BigDecimal.ZERO && riskPercent <= BigDecimal(100)) { "Enter a positive balance and risk between 0 and 100%." }
    require(stopTicks > BigDecimal.ZERO && tickValue > BigDecimal.ZERO && lotStep > BigDecimal.ZERO) { "Stop distance, tick value and lot step must be greater than zero." }
    require(targetTicks == null || targetTicks > BigDecimal.ZERO) { "Target distance must be greater than zero." }
    val budget = balance.multiply(riskPercent).divide(BigDecimal(100))
    val riskPerLot = stopTicks.multiply(tickValue)
    val steps = budget.divide(riskPerLot.multiply(lotStep), 0, RoundingMode.DOWN)
    val lots = steps.multiply(lotStep)
    return RiskResult(budget, lots, lots.multiply(riskPerLot), targetTicks?.multiply(tickValue)?.multiply(lots))
}

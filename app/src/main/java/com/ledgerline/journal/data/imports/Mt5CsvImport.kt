package com.ledgerline.journal.data.imports

import com.ledgerline.journal.data.model.*
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.*
import java.time.format.DateTimeFormatter

/** Strict, normalized MT5 closed-position CSV. P&L values are already in account currency. */
internal object Mt5CsvImport {
    private val required = listOf("position", "symbol", "type", "volume", "open_time", "open_price", "close_time", "close_price", "commission", "swap", "profit")
    private val timestamp = DateTimeFormatter.ofPattern("uuuu.MM.dd HH:mm:ss").withResolverStyle(java.time.format.ResolverStyle.STRICT)

    fun parse(csv: String, account: String, zone: ZoneId): List<Trade> {
        require(account.isNotBlank()) { "Enter a stable account identifier." }
        require(csv.length <= 5_000_000) { "File exceeds 5 MB." }
        val lines = csv.removePrefix("\uFEFF").lineSequence().filter { it.isNotBlank() }.toList()
        require(lines.isNotEmpty()) { "The file is empty." }
        val header = split(lines.first()).map { it.trim().lowercase() }
        require(header.distinct().size == header.size && required.all { it in header }) {
            "Unsupported CSV header. See the MT5 import instructions."
        }
        val ids = mutableSetOf<String>()
        val trades = lines.drop(1).mapIndexed { index, line ->
            try {
                val cells = split(line)
                require(cells.size == header.size) { "column count does not match the header" }
                fun field(name: String) = cells[header.indexOf(name)].trim()
                fun number(name: String): Double {
                    val n = field(name).toDoubleOrNull()
                    require(n != null && n.isFinite()) { "$name must be a decimal number" }
                    return n
                }
                fun instant(name: String): Long {
                    val local = LocalDateTime.parse(field(name), timestamp)
                    val offsets = zone.rules.getValidOffsets(local)
                    require(offsets.size == 1) { "$name is ambiguous or invalid in the selected time zone" }
                    return local.toInstant(offsets.single()).toEpochMilli()
                }
                val ticket = field("position")
                require(ticket.isNotBlank() && ids.add(ticket)) { "missing or duplicate position ID" }
                val symbol = field("symbol")
                require(symbol.isNotBlank()) { "missing symbol" }
                val side = when (field("type").lowercase()) { "buy" -> Side.LONG; "sell" -> Side.SHORT; else -> error("type must be buy or sell") }
                val quantity = number("volume")
                val entry = number("open_price")
                val exit = number("close_price")
                require(quantity > 0 && entry > 0 && exit > 0) { "volume and prices must be positive" }
                val opened = instant("open_time")
                val closed = instant("close_time")
                require(closed >= opened) { "close time precedes open time" }
                val commission = number("commission")
                val swap = number("swap")
                val profit = number("profit")
                val net = profit + commission + swap
                require(net.isFinite()) { "invalid total profit" }
                val digest = MessageDigest.getInstance("SHA-256").digest((account.trim() + "\u0000" + ticket).toByteArray(StandardCharsets.UTF_8)).joinToString("") { "%02x".format(it) }
                Trade(id = "mt5_$digest", symbol = symbol, assetClass = AssetClass.FOREX, side = side,
                    quantity = quantity, entryPrice = entry, exitPrice = exit, entryTime = opened, exitTime = closed,
                    session = TradeSession.fromUtcHour(Instant.ofEpochMilli(opened).atZone(ZoneOffset.UTC).hour),
                    brokerNetPnl = net, notes = "MT5 position $ticket · gross $profit, commission $commission, swap $swap")
            } catch (e: Exception) {
                throw IllegalArgumentException("CSV row ${index + 2}: ${e.message ?: "invalid data"}", e)
            }
        }
        require(trades.isNotEmpty()) { "No closed positions found." }
        return trades
    }

    private fun split(line: String): List<String> {
        val values = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (ch == '"') {
                if (quoted && i + 1 < line.length && line[i + 1] == '"') { cell.append('"'); i++ }
                else quoted = !quoted
            } else if (ch == ',' && !quoted) { values.add(cell.toString()); cell.setLength(0) }
            else cell.append(ch)
            i++
        }
        require(!quoted) { "unclosed quote or multiline field" }
        values.add(cell.toString())
        return values
    }
}

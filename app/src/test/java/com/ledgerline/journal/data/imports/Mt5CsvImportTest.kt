package com.ledgerline.journal.data.imports

import com.ledgerline.journal.data.model.Side
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class Mt5CsvImportTest {
    private val header = "position,symbol,type,volume,open_time,open_price,close_time,close_price,commission,swap,profit\n"
    private val row = "123,EURUSD,buy,0.1,2026.12.01 12:00:00,1.05,2026.12.01 14:00:00,1.06,-0.70,-0.10,100.00"
    @Test fun importsBrokerNetAndStableIdentity() {
        val trade = Mt5CsvImport.parse(header + row, "account-a", ZoneId.of("UTC")).single()
        assertEquals(99.2, trade.brokerNetPnl!!, 0.0001)
        assertEquals(Side.LONG, trade.side)
        assertEquals(trade.id, Mt5CsvImport.parse(header + row, "account-a", ZoneId.of("UTC")).single().id)
        assertNotEquals(trade.id, Mt5CsvImport.parse(header + row, "account-b", ZoneId.of("UTC")).single().id)
    }
    @Test(expected = IllegalArgumentException::class) fun rejectsUnsupportedHeader() { Mt5CsvImport.parse("Time,Symbol\n1,EURUSD", "a", ZoneId.of("UTC")) }
    @Test(expected = IllegalArgumentException::class) fun rejectsDuplicateTickets() { Mt5CsvImport.parse(header + row + "\n" + row, "a", ZoneId.of("UTC")) }
    @Test(expected = IllegalArgumentException::class) fun rejectsDstAmbiguity() {
        Mt5CsvImport.parse(header + row.replace("2026.12.01 12:00:00", "2026.10.25 03:30:00"), "a", ZoneId.of("Europe/Helsinki"))
    }
}

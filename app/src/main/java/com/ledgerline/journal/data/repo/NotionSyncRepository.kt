package com.ledgerline.journal.data.repo

import android.content.Context
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.domain.pnl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Syncs Ledgerline trades to a user-configured Notion database using the Notion REST API v1.
 * Credentials (integration token + database ID) are stored locally in SharedPreferences.
 */
class NotionSyncRepository(
    context: Context,
) {
    private val prefs = context.getSharedPreferences("ledgerline_notion", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_TOKEN = "notion_token"
        private const val KEY_DATABASE_ID = "notion_database_id"
        private const val NOTION_PAGES_URL = "https://api.notion.com/v1/pages"
        private const val NOTION_VERSION = "2022-06-28"
    }

    fun getToken(): String = prefs.getString(KEY_TOKEN, "") ?: ""
    fun getDatabaseId(): String = prefs.getString(KEY_DATABASE_ID, "") ?: ""

    fun saveConfig(token: String, databaseId: String) {
        prefs.edit()
            .putString(KEY_TOKEN, token.trim())
            .putString(KEY_DATABASE_ID, databaseId.trim())
            .apply()
    }

    suspend fun syncTrades(trades: List<Trade>): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val token = getToken()
            val databaseId = getDatabaseId()
            if (token.isBlank() || databaseId.isBlank()) {
                throw IllegalStateException("Enter your Notion Integration Token and Database ID first")
            }
            if (trades.isEmpty()) {
                throw IllegalStateException("No trades to sync")
            }

            var synced = 0
            for (trade in trades) {
                createTradePage(token, databaseId, trade)
                synced++
            }
            "Synced $synced trades to Notion"
        }
    }

    private fun createTradePage(token: String, databaseId: String, trade: Trade) {
        val properties = JSONObject()
            .put(
                "Name",
                JSONObject().put(
                    "title",
                    JSONArray().put(
                        JSONObject().put(
                            "text",
                            JSONObject().put("content", "${trade.symbol} (${trade.direction.name})"),
                        )
                    ),
                ),
            )
            .put("Market", richText(trade.market.name))
            .put("Direction", richText(trade.direction.name))
            .put("Entry", JSONObject().put("number", trade.entryPrice))
            .put("Exit", JSONObject().put("number", trade.exitPrice ?: 0.0))
            .put("Quantity", JSONObject().put("number", trade.quantity))
            .put("P&L", JSONObject().put("number", trade.pnl))
            .put("Strategy", richText(trade.strategy.ifBlank { "-" }))
            .put("Emotion", richText(trade.emotion?.name ?: "-"))
            .put("Execution", richText(trade.execution?.name ?: "-"))
            .put("Notes", richText(trade.notes.take(1900)))

        val body = JSONObject()
            .put("parent", JSONObject().put("database_id", databaseId))
            .put("properties", properties)
            .toString()

        val url = URL(NOTION_PAGES_URL)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Notion-Version", NOTION_VERSION)
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            connectTimeout = 15_000
            readTimeout = 15_000
        }
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            val code = conn.responseCode
            if (code !in 200..299) {
                val err = conn.errorStream?.let {
                    BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
                } ?: ""
                throw IllegalStateException("Notion API error ($code): $err")
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun richText(value: String): JSONObject = JSONObject().put(
        "rich_text",
        JSONArray().put(
            JSONObject().put(
                "text",
                JSONObject().put("content", value),
            )
        ),
    )
}

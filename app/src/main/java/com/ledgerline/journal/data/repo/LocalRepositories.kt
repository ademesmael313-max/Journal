package com.ledgerline.journal.data.repo

import android.content.Context
import com.ledgerline.journal.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Local guest journal. It is intentionally separate from all cloud accounts. */
class LocalTradeRepository(context: Context) : TradeRepository(null, { null }) {
    private val prefs = context.getSharedPreferences("ledgerline_guest", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(readTrades())
    private fun readTrades(): List<Trade> = runCatching {
        val array = JSONArray(prefs.getString("trades", "[]"))
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            tradeFromDocument(item.getString("id"), item.getJSONObject("data").toMap())
        }
    }.getOrElse { emptyList() }
    private fun persist(list: List<Trade>) {
        val data = JSONArray()
        list.forEach { data.put(JSONObject().put("id", it.id).put("data", JSONObject(it.toDocument()))) }
        check(prefs.edit().putString("trades", data.toString()).commit()) { "Could not save local journal" }
        state.value = list.sortedByDescending { it.entryTime }
    }
    override fun observeTrades(): Flow<List<Trade>?> = state
    override suspend fun save(trade: Trade): Result<String> = runCatching {
        val now = System.currentTimeMillis()
        val id = trade.id.ifBlank { UUID.randomUUID().toString() }
        val updated = trade.copy(id = id, createdAt = trade.createdAt.takeIf { it != 0L } ?: now, updatedAt = now)
        persist(state.value.filterNot { it.id == id } + updated)
        id
    }
    override suspend fun delete(tradeId: String): Result<Unit> = runCatching { persist(state.value.filterNot { it.id == tradeId }) }
    override suspend fun deleteAll(): Result<Int> = runCatching { val count = state.value.size; persist(emptyList()); count }
    override suspend fun insertAll(trades: List<Trade>): Result<Int> = runCatching {
        val now = System.currentTimeMillis()
        persist(state.value + trades.map { it.copy(id = UUID.randomUUID().toString(), createdAt = now, updatedAt = now) })
        trades.size
    }
}

class LocalProfileRepository(context: Context) : ProfileRepository(null, { null }) {
    private val prefs = context.getSharedPreferences("ledgerline_guest", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(runCatching { profileFromDocument(JSONObject(prefs.getString("profile", "{}" )).toMap()) }.getOrDefault(UserProfile()))
    override fun observeProfile(): Flow<UserProfile?> = state
    override suspend fun save(profile: UserProfile): Result<Unit> = runCatching {
        check(prefs.edit().putString("profile", JSONObject(profile.toDocument()).toString()).commit()) { "Could not save local settings" }
        state.value = profile
    }
}

/** Local guest daily reviews, stored next to the guest trades. */
class LocalReviewRepository(context: Context) : ReviewRepository(null, { null }) {
    private val prefs = context.getSharedPreferences("ledgerline_guest", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())

    private fun read(): List<DailyReview> = runCatching {
        val array = JSONArray(prefs.getString("reviews", "[]"))
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            reviewFromDocument(item.getString("date"), item.getJSONObject("data").toMap())
        }.sortedByDescending { it.date }
    }.getOrElse { emptyList() }

    private fun persist(list: List<DailyReview>) {
        val data = JSONArray()
        list.forEach { data.put(JSONObject().put("date", it.date).put("data", JSONObject(it.toDocument()))) }
        check(prefs.edit().putString("reviews", data.toString()).commit()) { "Could not save the local review" }
        state.value = list.sortedByDescending { it.date }
    }

    override fun observeReviews(): Flow<List<DailyReview>?> = state

    override suspend fun save(review: DailyReview): Result<Unit> = runCatching {
        val updated = review.copy(updatedAt = System.currentTimeMillis())
        persist(state.value.filterNot { it.date == updated.date } + updated)
    }
}

private fun JSONObject.toMap(): Map<String, Any?> = keys().asSequence().associateWith { key ->
    when (val value = get(key)) {
        JSONObject.NULL -> null
        is JSONArray -> (0 until value.length()).map { value.get(it) }
        else -> value
    }
}

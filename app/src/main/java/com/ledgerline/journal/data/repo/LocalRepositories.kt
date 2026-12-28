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
    override suspend fun saveHideAmounts(hidden: Boolean): Result<Unit> = save(state.value.copy(hideAmounts = hidden))
    override suspend fun savePlaybook(playbook: Map<String, String>): Result<Unit> = save(state.value.copy(playbook = playbook))
    override suspend fun saveSettings(profile: UserProfile): Result<Unit> {
        val current = state.value
        return save(profile.copy(playbook = current.playbook, dailyWentWell = current.dailyWentWell, dailyImprove = current.dailyImprove,
            uid = current.uid, email = current.email, displayName = current.displayName, photoUrl = current.photoUrl, createdAt = current.createdAt))
    }
    override suspend fun saveSettingsPage(profile: UserProfile, page: SettingsProfilePage): Result<Unit> =
        save(mergeSettingsPage(state.value, profile, page))
    override suspend fun saveDailyReview(date: String, wentWell: String, improve: String): Result<Unit> {
        if (runCatching { java.time.LocalDate.parse(date) }.isFailure) return Result.failure(IllegalArgumentException("Invalid review date"))
        return save(state.value.copy(dailyWentWell = state.value.dailyWentWell + (date to wentWell), dailyImprove = state.value.dailyImprove + (date to improve)))
    }
    override suspend fun save(profile: UserProfile): Result<Unit> = runCatching {
        check(prefs.edit().putString("profile", JSONObject(profile.toDocument()).toString()).commit()) { "Could not save local settings" }
        state.value = profile
    }
}

private fun JSONObject.toMap(): Map<String, Any?> = keys().asSequence().associateWith { key ->
    when (val value = get(key)) {
        JSONObject.NULL -> null
        is JSONArray -> (0 until value.length()).map { value.get(it) }
        is JSONObject -> value.toMap()
        else -> value
    }
}

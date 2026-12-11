package com.ledgerline.journal.data.repo

import com.ledgerline.journal.data.model.*
import org.json.JSONArray
import org.json.JSONObject

/** Versioned backup of journal data; image files are not included. */
internal object JournalBackupCodec {
    fun encode(profile: UserProfile, trades: List<Trade>): String {
        val rows = JSONArray()
        trades.forEach { rows.put(JSONObject().put("id", it.id).put("data", JSONObject(it.toDocument().filterKeys { key -> key != "screenshotUri" }))) }
        return JSONObject().put("format", "ledgerline-journal").put("version", 1)
            .put("exportedAtMillis", System.currentTimeMillis())
            .put("profile", JSONObject(profile.toDocument())).put("trades", rows).toString()
    }

    fun decode(text: String): DriveBackupData {
        val root = JSONObject(text)
        require(root.optString("format") == "ledgerline-journal" && root.optInt("version") == 1) { "Unsupported or invalid Ledgerline backup" }
        val profile = profileFromDocument(root.getJSONObject("profile").toBackupMap())
        val array = root.getJSONArray("trades")
        val ids = mutableSetOf<String>()
        val trades = (0 until array.length()).map { i ->
            val row = array.getJSONObject(i)
            val id = row.getString("id")
            require(id.isNotBlank() && ids.add(id)) { "Backup contains missing or duplicate trade IDs" }
            val data = row.getJSONObject("data")
            require(data.has("symbol") && data.has("entryTime") && data.has("entryPrice") && data.has("quantity")) { "Backup contains an incomplete trade" }
            tradeFromDocument(id, data.toBackupMap())
        }
        return DriveBackupData(profile, trades, root.optLong("exportedAtMillis"))
    }
}

private fun JSONObject.toBackupMap(): Map<String, Any?> = keys().asSequence().associateWith { key ->
    when (val value = get(key)) {
        JSONObject.NULL -> null
        is JSONArray -> (0 until value.length()).map { value.get(it) }
        is JSONObject -> value.toBackupMap()
        else -> value
    }
}

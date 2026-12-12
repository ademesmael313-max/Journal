package com.ledgerline.journal.data.model

/* ------------------------------------------------------------------ *
 *  Firestore mapping helpers
 * ------------------------------------------------------------------ */

private fun Map<String, Any?>.str(key: String, default: String = ""): String =
    (this[key] as? String) ?: default

private fun Map<String, Any?>.num(key: String, default: Double = 0.0): Double = when (val v = this[key]) {
    is Number -> v.toDouble()
    is String -> v.toDoubleOrNull() ?: default
    else -> default
}

private fun Map<String, Any?>.numOrNull(key: String): Double? = when (val v = this[key]) {
    is Number -> v.toDouble()
    is String -> v.toDoubleOrNull()
    else -> null
}

private fun Map<String, Any?>.int(key: String, default: Int = 0): Int =
    ((this[key] as? Number)?.toInt()) ?: default

private fun Map<String, Any?>.long(key: String, default: Long = 0L): Long = when (val v = this[key]) {
    is Number -> v.toLong()
    is String -> v.toLongOrNull() ?: default
    else -> default
}

private fun Map<String, Any?>.longOrNull(key: String): Long? = when (val v = this[key]) {
    is Number -> v.toLong()
    is String -> v.toLongOrNull()
    else -> null
}

private fun Map<String, Any?>.bool(key: String, default: Boolean = false): Boolean =
    (this[key] as? Boolean) ?: default

private fun Map<String, Any?>.stringMap(key: String): Map<String, String> =
    (this[key] as? Map<*, *>)?.entries?.mapNotNull { (k, v) -> if (k is String && v is String) k to v else null }?.toMap() ?: emptyMap()

private fun Map<String, Any?>.strList(key: String): List<String> =
    (this[key] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

private inline fun <reified T : Enum<T>> Map<String, Any?>.enumOrDefault(key: String, default: T): T {
    val raw = this[key] as? String ?: return default
    return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
}

private inline fun <reified T : Enum<T>> Map<String, Any?>.enumOrNull(key: String): T? {
    val raw = this[key] as? String ?: return null
    return runCatching { enumValueOf<T>(raw) }.getOrNull()
}

private inline fun <reified T : Enum<T>> Map<String, Any?>.enumList(key: String): List<T> =
    (this[key] as? List<*>)?.mapNotNull { raw ->
        (raw as? String)?.let { runCatching { enumValueOf<T>(it) }.getOrNull() }
    } ?: emptyList()

/* ------------------------------------------------------------------ *
 *  Trade
 * ------------------------------------------------------------------ */

/** Firestore payload. Nullable fields are omitted rather than written as `null`. */
fun Trade.toDocument(): Map<String, Any> = buildMap {
    put("symbol", symbol.trim().uppercase())
    put("assetClass", assetClass.name)
    put("side", side.name)
    put("timeframe", timeframe)
    put("quantity", quantity)
    put("entryPrice", entryPrice)
    put("fees", fees)
    put("entryTime", entryTime)
    put("session", session.name)
    put("strategy", strategy)
    put("checklistStrategy", checklistStrategy)
    put("checklistRules", checklistRules)
    put("checklistCompleted", checklistCompleted)
    put("setup", setup)
    put("tags", tags)
    put("mistakes", mistakes.map { it.name })
    put("followedPlan", followedPlan)
    put("rating", rating)
    put("notes", notes)
    put("wentWell", wentWell)
    put("wentWrong", wentWrong)
    put("createdAt", createdAt)
    put("updatedAt", updatedAt)
    screenshotUri?.let { put("screenshotUri", it) }
    brokerNetPnl?.let { put("brokerNetPnl", it) }
    exitPrice?.let { put("exitPrice", it) }
    stopLoss?.let { put("stopLoss", it) }
    takeProfit?.let { put("takeProfit", it) }
    exitTime?.let { put("exitTime", it) }
    emotion?.let { put("emotion", it.name) }
    emotionAfter?.let { put("emotionAfter", it.name) }
    marketCondition?.let { put("marketCondition", it.name) }
    focusLevel?.let { put("focusLevel", it) }
    sleepHours?.let { put("sleepHours", it) }
}

fun tradeFromDocument(id: String, data: Map<String, Any?>): Trade = Trade(
    id = id,
    symbol = data.str("symbol"),
    assetClass = data.enumOrDefault("assetClass", AssetClass.CRYPTO),
    side = data.enumOrDefault("side", Side.LONG),
    timeframe = data.str("timeframe"),
    quantity = data.num("quantity"),
    entryPrice = data.num("entryPrice"),
    exitPrice = data.numOrNull("exitPrice"),
    stopLoss = data.numOrNull("stopLoss"),
    takeProfit = data.numOrNull("takeProfit"),
    fees = data.num("fees"),
    entryTime = data.long("entryTime"),
    exitTime = data.longOrNull("exitTime"),
    session = data.enumOrDefault("session", TradeSession.NEW_YORK),
    strategy = data.str("strategy"),
    checklistStrategy = data.str("checklistStrategy"),
    checklistRules = data.strList("checklistRules"),
    checklistCompleted = data.strList("checklistCompleted"),
    setup = data.str("setup"),
    tags = data.strList("tags"),
    emotion = data.enumOrNull<Emotion>("emotion"),
    emotionAfter = data.enumOrNull<Emotion>("emotionAfter"),
    marketCondition = data.enumOrNull<MarketCondition>("marketCondition"),
    focusLevel = (data["focusLevel"] as? Number)?.toInt()?.takeIf { it in 1..10 },
    sleepHours = data.numOrNull("sleepHours")?.takeIf { it.isFinite() && it in 0.0..24.0 },
    wentWell = data.str("wentWell"),
    wentWrong = data.str("wentWrong"),
    mistakes = data.enumList<Mistake>("mistakes"),
    followedPlan = data.bool("followedPlan", true),
    rating = data.int("rating", 3).coerceIn(1, 5),
    notes = data.str("notes"),
    screenshotUri = data.str("screenshotUri").ifBlank { null },
    brokerNetPnl = data.numOrNull("brokerNetPnl"),
    createdAt = data.long("createdAt"),
    updatedAt = data.long("updatedAt"),
)

/* ------------------------------------------------------------------ *
 *  UserProfile
 * ------------------------------------------------------------------ */

fun UserProfile.toDocument(): Map<String, Any> = buildMap {
    put("uid", uid)
    put("displayName", displayName)
    put("email", email)
    put("startingBalance", startingBalance)
    put("riskPercent", riskPercent)
    put("dailyLossLimit", dailyLossLimit)
    put("propTrackerEnabled", propTrackerEnabled)
    put("propCurrentBalance", propCurrentBalance)
    put("propMaxLoss", propMaxLoss)
    put("propProfitTarget", propProfitTarget)
    put("currency", currency)
    put("defaultSymbol", defaultSymbol)
    put("defaultAssetClass", defaultAssetClass.name)
    put("strategies", strategies)
    put("playbook", playbook)
    put("dailyWentWell", dailyWentWell)
    put("dailyImprove", dailyImprove)
    put("setups", setups)
    put("hideAmounts", hideAmounts)
    put("createdAt", createdAt)
    put("updatedAt", updatedAt)
    photoUrl?.let { put("photoUrl", it) }
}

fun profileFromDocument(data: Map<String, Any?>): UserProfile = UserProfile(
    uid = data.str("uid"),
    displayName = data.str("displayName"),
    email = data.str("email"),
    photoUrl = data.str("photoUrl").ifEmpty { null },
    startingBalance = data.num("startingBalance", 10_000.0),
    riskPercent = data.num("riskPercent", 1.0),
    dailyLossLimit = data.num("dailyLossLimit", 0.0),
    propTrackerEnabled = data.bool("propTrackerEnabled", false),
    propCurrentBalance = data.num("propCurrentBalance", 0.0),
    propMaxLoss = data.num("propMaxLoss", 0.0),
    propProfitTarget = data.num("propProfitTarget", 0.0),
    currency = data.str("currency", "USD").ifEmpty { "USD" },
    defaultSymbol = data.str("defaultSymbol"),
    defaultAssetClass = data.enumOrDefault("defaultAssetClass", AssetClass.CRYPTO),
    strategies = data.strList("strategies").ifEmpty { UserProfile.DEFAULT_STRATEGIES },
    playbook = data.stringMap("playbook"),
    dailyWentWell = data.stringMap("dailyWentWell"),
    dailyImprove = data.stringMap("dailyImprove"),
    setups = data.strList("setups").ifEmpty { UserProfile.DEFAULT_SETUPS },
    hideAmounts = data.bool("hideAmounts", false),
    createdAt = data.long("createdAt"),
    updatedAt = data.long("updatedAt"),
)

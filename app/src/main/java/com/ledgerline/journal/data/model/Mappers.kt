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
    put("setup", setup)
    put("focusLevel", focusLevel)
    put("sleepHours", sleepHours)
    put("tags", tags)
    put("mistakes", mistakes.map { it.name })
    put("followedPlan", followedPlan)
    put("rating", rating)
    put("notes", notes)
    put("wentWell", wentWell)
    put("wentWrong", wentWrong)
    put("createdAt", createdAt)
    put("updatedAt", updatedAt)
    exitPrice?.let { put("exitPrice", it) }
    marketCondition?.let { put("marketCondition", it.name) }
    stopLoss?.let { put("stopLoss", it) }
    takeProfit?.let { put("takeProfit", it) }
    exitTime?.let { put("exitTime", it) }
    emotion?.let { put("emotion", it.name) }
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
    setup = data.str("setup"),
    marketCondition = data.enumOrNull<MarketCondition>("marketCondition"),
    tags = data.strList("tags"),
    emotion = data.enumOrNull<Emotion>("emotion"),
    focusLevel = data.int("focusLevel", 0).coerceIn(0, 10),
    sleepHours = data.num("sleepHours").coerceAtLeast(0.0),
    mistakes = data.enumList<Mistake>("mistakes"),
    followedPlan = data.bool("followedPlan", true),
    rating = data.int("rating", 3).coerceIn(1, 5),
    wentWell = data.str("wentWell"),
    wentWrong = data.str("wentWrong"),
    notes = data.str("notes"),
    createdAt = data.long("createdAt"),
    updatedAt = data.long("updatedAt"),
)

/* ------------------------------------------------------------------ *
 *  DailyReview
 * ------------------------------------------------------------------ */

fun DailyReview.toDocument(): Map<String, Any> = buildMap {
    put("date", date)
    put("mood", mood)
    put("lessons", lessons)
    put("tomorrowFocus", tomorrowFocus)
    put("updatedAt", updatedAt)
    grade?.let { put("grade", it.name) }
}

fun reviewFromDocument(id: String, data: Map<String, Any?>): DailyReview = DailyReview(
    date = data.str("date").ifBlank { id },
    grade = data.enumOrNull<DayGrade>("grade"),
    mood = data.str("mood"),
    lessons = data.str("lessons"),
    tomorrowFocus = data.str("tomorrowFocus"),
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
    put("currency", currency)
    put("defaultSymbol", defaultSymbol)
    put("defaultAssetClass", defaultAssetClass.name)
    put("strategies", strategies)
    put("setups", setups)
    put("hideAmounts", hideAmounts)
    put("monthlyPnlGoal", monthlyPnlGoal)
    put("winRateGoal", winRateGoal)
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
    currency = data.str("currency", "USD").ifEmpty { "USD" },
    defaultSymbol = data.str("defaultSymbol"),
    defaultAssetClass = data.enumOrDefault("defaultAssetClass", AssetClass.CRYPTO),
    strategies = data.strList("strategies").ifEmpty { UserProfile.DEFAULT_STRATEGIES },
    setups = data.strList("setups").ifEmpty { UserProfile.DEFAULT_SETUPS },
    hideAmounts = data.bool("hideAmounts", false),
    monthlyPnlGoal = data.num("monthlyPnlGoal").coerceAtLeast(0.0),
    winRateGoal = data.num("winRateGoal").toFloat().coerceIn(0f, 100f),
    createdAt = data.long("createdAt"),
    updatedAt = data.long("updatedAt"),
)

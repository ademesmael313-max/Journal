package com.ledgerline.journal.ui.screens.trade

import androidx.lifecycle.viewModelScope
import com.ledgerline.journal.breaks.LossBreakPreferences
import com.ledgerline.journal.domain.LossBreak
import com.ledgerline.journal.domain.calculateLossBreak
import java.time.ZoneId
import androidx.lifecycle.SavedStateHandle
import com.ledgerline.journal.data.model.AssetClass
import com.ledgerline.journal.data.model.Emotion
import com.ledgerline.journal.data.model.MarketCondition
import com.ledgerline.journal.data.model.Mistake
import com.ledgerline.journal.data.model.Side
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.TradeSession
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.data.repo.ProfileRepository
import com.ledgerline.journal.data.repo.TradeRepository
import com.ledgerline.journal.domain.RiskPlan
import com.ledgerline.journal.domain.isClosed
import com.ledgerline.journal.ui.screens.JournalViewModel
import com.ledgerline.journal.util.Format
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.ZoneOffset

/**
 * Editable form state. Numbers are kept as raw strings so typing "0." or clearing a field never
 * fights the user; they are parsed on demand for the live P&L / R preview.
 */
data class TradeForm(
    val id: String? = null,
    val symbol: String = "",
    val assetClass: AssetClass = AssetClass.CRYPTO,
    val side: Side = Side.LONG,
    val timeframe: String = "",
    val quantity: String = "",
    val entryPrice: String = "",
    val exitPrice: String = "",
    val stopLoss: String = "",
    val takeProfit: String = "",
    val fees: String = "",
    val entryTime: Long = 0L,
    val exitTime: Long? = null,
    val session: TradeSession = TradeSession.NEW_YORK,
    val strategy: String = "",
    val checklistStrategy: String = "",
    val checklistRules: List<String> = emptyList(),
    val checklistCompleted: List<String> = emptyList(),
    val setup: String = "",
    val tags: List<String> = emptyList(),
    val emotion: Emotion? = null,
    val emotionAfter: Emotion? = null,
    val marketCondition: MarketCondition? = null,
    val focusLevel: String = "",
    val sleepHours: String = "",
    val wentWell: String = "",
    val wentWrong: String = "",
    val mistakes: Set<Mistake> = emptySet(),
    val followedPlan: Boolean = true,
    val rating: Int = 3,
    val notes: String = "",
    val screenshotUri: String? = null,
    val isClosed: Boolean = false,
) {
    val qty: Double? get() = quantity.toDoubleOrNull()
    val entry: Double? get() = entryPrice.toDoubleOrNull()
    val exit: Double? get() = if (isClosed) exitPrice.toDoubleOrNull() else null
    val stop: Double? get() = stopLoss.toDoubleOrNull()
    val target: Double? get() = takeProfit.toDoubleOrNull()
    val fee: Double get() = fees.toDoubleOrNull() ?: 0.0
    val hasEntry: Boolean get() = (entry ?: 0.0) > 0.0
    val hasQuantity: Boolean get() = (qty ?: 0.0) > 0.0

    fun riskPlan(profile: UserProfile): RiskPlan = RiskPlan.of(
        side = side,
        entry = entry ?: 0.0,
        exit = exit,
        stop = stop,
        target = target,
        quantity = qty ?: 0.0,
        fees = fee,
        accountSize = profile.startingBalance,
        riskPercent = profile.riskPercent,
    )
}

enum class EditorStep(val label: String) { POSITION("Position"), PROCESS("Process"), REVIEW("Review") }

private val editorFieldOrder = listOf("symbol", "quantity", "entryPrice", "stopLoss", "takeProfit", "fees", "entryTime", "exitPrice", "exitTime", "focusLevel", "sleepHours", "save")
internal fun stepForField(field: String): EditorStep = when (field) {
    "focusLevel", "sleepHours" -> EditorStep.PROCESS
    else -> EditorStep.POSITION
}
internal fun firstInvalidEditorField(errors: Map<String, String>): String? = editorFieldOrder.firstOrNull { it in errors }
internal fun hasEditorChanges(form: TradeForm, baseline: TradeForm?, tagDraft: String = ""): Boolean =
    baseline != null && (form != baseline || tagDraft.isNotBlank())

data class EditorUiState(
    val form: TradeForm = TradeForm(),
    val profile: UserProfile = UserProfile(),
    val loading: Boolean = true,
    val saving: Boolean = false,
    val errors: Map<String, String> = emptyMap(),
    val existing: Trade? = null,
    val currency: String = "USD",
    val step: EditorStep = EditorStep.POSITION,
    val baseline: TradeForm? = null,
    val selectedModel: String? = null,
    val tagDraft: String = "",
    val focusField: String? = null,
    val focusRequest: Int = 0,
) {
    val isNew: Boolean get() = existing == null
    val hasChanges: Boolean get() = hasEditorChanges(form, baseline, tagDraft)
}

sealed interface EditorEvent {
    data object Saved : EditorEvent
    data object Deleted : EditorEvent
    data class Error(val message: String) : EditorEvent
}

enum class CheckInStep { CHECK_IN, WARNING, EDITOR }

class TradeEditorViewModel(
    tradeRepository: TradeRepository,
    profileRepository: ProfileRepository,
    private val tradeId: String?,
    private val savedState: SavedStateHandle = SavedStateHandle(),
    private val breakPreferences: LossBreakPreferences,
    private val breakOwner: String,
) : JournalViewModel(tradeRepository, profileRepository) {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val _checkInStep = MutableStateFlow(
        if (tradeId != null) CheckInStep.EDITOR else
            savedState.get<String>("checkInStep")?.let { name -> CheckInStep.entries.firstOrNull { it.name == name } } ?: CheckInStep.CHECK_IN,
    )
    val checkInStep: StateFlow<CheckInStep> = _checkInStep.asStateFlow()
    val breakChanges = breakPreferences.changes

    /** Only new-trade check-in calls this; editing and importing are unaffected. */
    fun currentLossBreak(): LossBreak? {
        if (tradeId != null) return null
        val now = Instant.now()
        val zone = ZoneId.systemDefault()
        return calculateLossBreak(trades.value.orEmpty(), breakPreferences.settings(), breakPreferences.dismissedIds(breakOwner, now.atZone(zone).toLocalDate()), now, zone)
    }

    fun setCheckInStep(step: CheckInStep) {
        savedState["checkInStep"] = step.name
        _checkInStep.value = step
    }

    private fun restoreCheckIn(form: TradeForm): TradeForm = form.copy(
        emotion = savedState.get<String>("checkInEmotion")?.let { name -> Emotion.entries.firstOrNull { it.name == name } },
        focusLevel = savedState["checkInFocus"] ?: "",
        sleepHours = savedState["checkInSleep"] ?: "",
        strategy = savedState["checkInStrategy"] ?: form.strategy,
        checklistStrategy = savedState["checkInChecklistStrategy"] ?: "",
        checklistRules = savedState.get<ArrayList<String>>("checkInRules")?.toList() ?: emptyList(),
        checklistCompleted = savedState.get<ArrayList<String>>("checkInCompleted")?.toList() ?: emptyList(),
    )

    private fun saveCheckIn(form: TradeForm) {
        if (tradeId != null) return
        savedState["checkInEmotion"] = form.emotion?.name
        savedState["checkInFocus"] = form.focusLevel
        savedState["checkInSleep"] = form.sleepHours
        savedState["checkInStrategy"] = form.strategy
        savedState["checkInChecklistStrategy"] = form.checklistStrategy
        savedState["checkInRules"] = ArrayList(form.checklistRules)
        savedState["checkInCompleted"] = ArrayList(form.checklistCompleted)
    }

    private val _events = Channel<EditorEvent>(Channel.BUFFERED)
    val events: Flow<EditorEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            val list = trades.filterNotNull().first()
            val prof = withTimeoutOrNull(900L) { profile.filterNotNull().first() } ?: effectiveProfile
            val existing = tradeId?.let { id -> list.firstOrNull { it.id == id } }
            val initial = existing?.let(::formFromTrade) ?: if (tradeId == null) restoreCheckIn(newForm(prof)) else newForm(prof)
            _uiState.update {
                it.copy(
                    form = initial,
                    baseline = initial,
                    profile = prof,
                    existing = existing,
                    loading = false,
                    currency = prof.currency,
                )
            }
        }
        viewModelScope.launch {
            profile.filterNotNull().collect { p ->
                _uiState.update { it.copy(profile = p, currency = p.currency) }
            }
        }
    }

    /* ------------------------------- form actions ------------------------------- */

    fun update(transform: (TradeForm) -> TradeForm) {
        _uiState.update { it.copy(form = transform(it.form), errors = emptyMap()) }
        saveCheckIn(_uiState.value.form)
    }

    fun setStep(step: EditorStep) { _uiState.update { it.copy(step = step, focusField = null) } }
    fun selectModel(name: String?) { _uiState.update { it.copy(selectedModel = name) } }
    fun setTagDraft(text: String) { _uiState.update { it.copy(tagDraft = text) } }
    fun addDraftTag() { val text = _uiState.value.tagDraft; addTag(text); _uiState.update { it.copy(tagDraft = "") } }

    fun setSide(side: Side) = update { it.copy(side = side) }

    fun setClosed(closed: Boolean) = update {
        it.copy(
            isClosed = closed,
            exitTime = if (closed) (it.exitTime ?: it.entryTime) else null,
        )
    }

    fun setEntryTime(millis: Long) = update { form ->
        form.copy(
            entryTime = millis,
            session = TradeSession.fromUtcHour(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).hour),
            exitTime = form.exitTime?.coerceAtLeast(millis),
        )
    }

    fun setExitTime(millis: Long) = update { it.copy(exitTime = millis) }

    fun toggleMistake(mistake: Mistake) = update {
        val next = if (mistake in it.mistakes) it.mistakes - mistake else it.mistakes + mistake
        it.copy(mistakes = next)
    }

    fun addTag(raw: String) {
        val tag = raw.trim().removePrefix("#")
        if (tag.isEmpty()) return
        update { if (it.tags.any { t -> t.equals(tag, true) }) it else it.copy(tags = it.tags + tag) }
    }

    fun removeTag(tag: String) = update { it.copy(tags = it.tags - tag) }

    /** Copies the suggested size (from the risk settings) into the quantity field. */
    fun applySuggestedQuantity() {
        val plan = _uiState.value.form.riskPlan(_uiState.value.profile)
        val suggested = plan.suggestedQuantity ?: return
        update { it.copy(quantity = Format.quantity(suggested)) }
    }

    /* --------------------------------- saving --------------------------------- */

    fun save() {
        if (_uiState.value.saving) return
        if (_uiState.value.tagDraft.isNotBlank()) addDraftTag()
        val state = _uiState.value
        val errors = validateTradeForm(state.form, state.existing)
        if (errors.isNotEmpty()) {
            val field = firstInvalidEditorField(errors)
            _uiState.update { it.copy(errors = errors, step = field?.let(::stepForField) ?: it.step, focusField = field, focusRequest = it.focusRequest + 1) }
            return
        }
        _uiState.update { it.copy(saving = true) }
        viewModelScope.launch {
            tradeRepository.save(toTrade(state.form)).fold(
                onSuccess = {
                    _uiState.update { it.copy(saving = false) }
                    _events.send(EditorEvent.Saved)
                },
                onFailure = { e ->
                    _uiState.update { it.copy(saving = false, errors = mapOf("save" to (e.message ?: "Could not save"))) }
                    _events.send(EditorEvent.Error(e.message ?: "Could not save the trade"))
                },
            )
        }
    }

    fun delete() {
        val id = _uiState.value.form.id ?: return
        viewModelScope.launch {
            tradeRepository.delete(id).fold(
                onSuccess = { _events.send(EditorEvent.Deleted) },
                onFailure = { e -> _events.send(EditorEvent.Error(e.message ?: "Could not delete the trade")) },
            )
        }
    }

    private fun toTrade(form: TradeForm): Trade {
        val now = System.currentTimeMillis()
        return Trade(
            id = form.id.orEmpty(),
            symbol = form.symbol.trim().uppercase(),
            assetClass = form.assetClass,
            side = form.side,
            timeframe = form.timeframe,
            quantity = form.qty ?: 0.0,
            entryPrice = form.entry ?: 0.0,
            exitPrice = if (form.isClosed) form.exitPrice.toDoubleOrNull() else null,
            stopLoss = form.stop,
            takeProfit = form.target,
            fees = form.fee,
            entryTime = form.entryTime,
            exitTime = if (form.isClosed) (form.exitTime ?: now) else null,
            session = form.session,
            strategy = form.strategy,
            checklistStrategy = form.checklistStrategy,
            checklistRules = form.checklistRules,
            checklistCompleted = form.checklistCompleted,
            setup = form.setup,
            tags = form.tags,
            emotion = form.emotion,
            emotionAfter = form.emotionAfter,
            marketCondition = form.marketCondition,
            focusLevel = form.focusLevel.toIntOrNull(),
            sleepHours = form.sleepHours.toDoubleOrNull(),
            wentWell = form.wentWell.trim(),
            wentWrong = form.wentWrong.trim(),
            mistakes = form.mistakes.toList(),
            followedPlan = form.followedPlan,
            rating = form.rating.coerceIn(1, 5),
            notes = form.notes.trim(),
            screenshotUri = form.screenshotUri,
            brokerNetPnl = _uiState.value.existing?.brokerNetPnl,
            createdAt = _uiState.value.existing?.createdAt ?: now,
            updatedAt = now,
        )
    }

    /* ------------------------------ form factories ------------------------------ */

    private fun newForm(profile: UserProfile): TradeForm {
        val now = System.currentTimeMillis()
        return TradeForm(
            symbol = profile.defaultSymbol,
            assetClass = profile.defaultAssetClass,
            entryTime = now,
            session = TradeSession.fromUtcHour(Instant.ofEpochMilli(now).atZone(ZoneOffset.UTC).hour),
            isClosed = false,
        )
    }

    private fun formFromTrade(t: Trade): TradeForm = TradeForm(
        id = t.id,
        symbol = t.symbol,
        assetClass = t.assetClass,
        side = t.side,
        timeframe = t.timeframe,
        quantity = qtyText(t.quantity),
        entryPrice = priceText(t.entryPrice),
        exitPrice = priceText(t.exitPrice),
        stopLoss = priceText(t.stopLoss),
        takeProfit = priceText(t.takeProfit),
        fees = qtyText(t.fees),
        entryTime = if (t.entryTime == 0L) System.currentTimeMillis() else t.entryTime,
        exitTime = t.exitTime,
        session = t.session,
        strategy = t.strategy,
        checklistStrategy = t.checklistStrategy,
        checklistRules = t.checklistRules,
        checklistCompleted = t.checklistCompleted,
        setup = t.setup,
        tags = t.tags,
        emotion = t.emotion,
        emotionAfter = t.emotionAfter,
        marketCondition = t.marketCondition,
        focusLevel = t.focusLevel?.toString().orEmpty(),
        sleepHours = t.sleepHours?.toString().orEmpty(),
        wentWell = t.wentWell,
        wentWrong = t.wentWrong,
        mistakes = t.mistakes.toSet(),
        followedPlan = t.followedPlan,
        rating = t.rating,
        notes = t.notes,
        screenshotUri = t.screenshotUri,
        isClosed = t.isClosed,
    )

    private fun priceText(value: Double?): String =
        if (value == null || value == 0.0) "" else java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

    private fun qtyText(value: Double?): String =
        if (value == null || value == 0.0) "" else java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
}

internal fun validateTradeForm(form: TradeForm, original: Trade?): Map<String, String> = buildMap {
        if (original?.brokerNetPnl != null && (form.symbol.trim().uppercase() != original.symbol.trim().uppercase() || form.side != original.side || form.qty != original.quantity || form.entry != original.entryPrice || form.exit != original.exitPrice || form.fee != original.fees || form.entryTime != original.entryTime || form.exitTime != original.exitTime)) {
            put("save", "Broker-reported trades cannot have execution details changed. You can edit journal notes and tags.")
        }
        if (form.focusLevel.isNotBlank() && form.focusLevel.toIntOrNull()?.let { it in 1..10 } != true) put("focusLevel", "Enter a whole number from 1 to 10")
        if (form.sleepHours.isNotBlank() && form.sleepHours.toDoubleOrNull()?.let { it.isFinite() && it in 0.0..24.0 } != true) put("sleepHours", "Enter hours between 0 and 24")
        if (form.symbol.isBlank()) put("symbol", "Add the instrument you traded")
        val entry = form.entry
        if (entry == null || !entry.isFinite() || entry <= 0.0) put("entryPrice", "Entry price must be above zero")
        if (!form.hasQuantity || form.qty?.isFinite() != true) put("quantity", "Quantity must be above zero")
        if (form.entryTime <= 0L) put("entryTime", "Pick an entry time")
        if (form.isClosed) {
            val exit = form.exitPrice.toDoubleOrNull()
            if (exit == null || !exit.isFinite() || exit <= 0.0) put("exitPrice", "Add an exit price, or keep the trade open")
            if (form.exitTime == null) put("exitTime", "Pick an exit time")
        }
        if (form.fees.isNotBlank() && (form.fees.toDoubleOrNull()?.let { it.isFinite() && it >= 0 } != true)) put("fees", "Fees must be a non-negative number")
        if (form.stopLoss.isNotBlank() && (form.stop?.let { it.isFinite() && it > 0 } != true)) put("stopLoss", "Stop must be above zero")
        if (form.takeProfit.isNotBlank() && (form.target?.let { it.isFinite() && it > 0 } != true)) put("takeProfit", "Target must be above zero")
        if (form.isClosed && form.exitTime != null && form.exitTime < form.entryTime) put("exitTime", "Exit cannot be before entry")
        val stop = form.stop
        if (stop != null && entry != null && entry > 0.0) {
            val wrongSide = if (form.side.isLong) stop >= entry else stop <= entry
            if (wrongSide) {
                put(
                    "stopLoss",
                    if (form.side.isLong) "A long's stop sits below entry" else "A short's stop sits above entry",
                )
            }
        }
        val target = form.target
        if (target != null && entry != null && entry > 0.0) {
            val wrongSide = if (form.side.isLong) target <= entry else target >= entry
            if (wrongSide) put("takeProfit", "Target is on the wrong side of entry")
        }
    }

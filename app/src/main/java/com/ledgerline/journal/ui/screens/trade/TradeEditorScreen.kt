package com.ledgerline.journal.ui.screens.trade

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.data.model.AssetClass
import com.ledgerline.journal.data.model.Emotion
import com.ledgerline.journal.data.model.MarketCondition
import com.ledgerline.journal.data.model.Mistake
import com.ledgerline.journal.data.model.Side
import com.ledgerline.journal.data.model.TradeSession
import com.ledgerline.journal.domain.RiskPlan
import com.ledgerline.journal.ui.components.ComputedValue
import com.ledgerline.journal.ui.components.DateTimeField
import com.ledgerline.journal.ui.components.Eyebrow
import com.ledgerline.journal.ui.components.LedgerCard
import com.ledgerline.journal.ui.components.LedgerFilterChip
import com.ledgerline.journal.ui.components.LedgerTextField
import com.ledgerline.journal.ui.components.LedgerTopBar
import com.ledgerline.journal.ui.components.LocalToast
import com.ledgerline.journal.ui.components.NumberField
import com.ledgerline.journal.ui.components.OptionPicker
import com.ledgerline.journal.ui.components.PrimaryButton
import com.ledgerline.journal.ui.components.SegmentedControl
import com.ledgerline.journal.ui.components.ShimmerBlock
import com.ledgerline.journal.ui.components.StarRating
import com.ledgerline.journal.ui.components.SwitchRow
import com.ledgerline.journal.ui.components.TagEditor
import com.ledgerline.journal.ui.theme.GlassEdgeSoft
import com.ledgerline.journal.ui.theme.Loss
import com.ledgerline.journal.ui.theme.Motion
import com.ledgerline.journal.ui.theme.Signal
import com.ledgerline.journal.ui.theme.SignalSoft
import com.ledgerline.journal.ui.theme.TextMuted
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.ui.theme.White
import com.ledgerline.journal.ui.theme.pnlColor
import com.ledgerline.journal.ui.theme.shakeOnError
import com.ledgerline.journal.ui.theme.staggerIn
import com.ledgerline.journal.util.Format

@Composable
fun TradeEditorScreen(viewModel: TradeEditorViewModel, onBack: () -> Unit, onSaved: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val toast = LocalToast.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                EditorEvent.Saved, EditorEvent.Deleted -> onSaved()
                is EditorEvent.Error -> toast?.show(event.message)
            }
        }
    }

    TradeEditorContent(
        state = state,
        onBack = onBack,
        onUpdate = viewModel::update,
        onSide = viewModel::setSide,
        onEntryTime = viewModel::setEntryTime,
        onClosed = viewModel::setClosed,
        onExitTime = viewModel::setExitTime,
        onToggleMistake = viewModel::toggleMistake,
        onAddTag = viewModel::addTag,
        onRemoveTag = viewModel::removeTag,
        onSave = viewModel::save,
    )
}

/** Stateless editor body, split out so it can be rendered in @Preview without a ViewModel. */
@Composable
fun TradeEditorContent(
    state: EditorUiState,
    onBack: () -> Unit = {},
    onUpdate: ((TradeForm) -> TradeForm) -> Unit = {},
    onSide: (Side) -> Unit = {},
    onEntryTime: (Long) -> Unit = {},
    onClosed: (Boolean) -> Unit = {},
    onExitTime: (Long) -> Unit = {},
    onToggleMistake: (Mistake) -> Unit = {},
    onAddTag: (String) -> Unit = {},
    onRemoveTag: (String) -> Unit = {},
    onSave: () -> Unit = {},
) {
    val f = state.form

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LedgerTopBar(if (state.isNew) "New trade" else "Edit trade", onBack = onBack)

        if (state.loading) {
            Column(Modifier.staggerIn(0), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(2) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        ShimmerBlock(Modifier.fillMaxWidth(0.4f).height(12.dp))
                        repeat(3) { ShimmerBlock(Modifier.fillMaxWidth().height(48.dp), corner = 14.dp) }
                    }
                }
            }
            return@Column
        }

        FormSection(step = "01", title = "The position", modifier = Modifier.staggerIn(0)) {
            LedgerTextField(
                value = f.symbol,
                onValueChange = { v -> onUpdate { it.copy(symbol = v) } },
                label = "Symbol",
                placeholder = "e.g. BTCUSD",
                isError = state.errors.containsKey("symbol"),
                supportingText = state.errors["symbol"],
            )
            OptionPicker(
                label = "Asset class",
                options = AssetClass.entries,
                selected = f.assetClass,
                display = { it.label },
                onSelect = { v -> v?.let { picked -> onUpdate { form -> form.copy(assetClass = picked) } } },
                allowClear = false,
            )
            SegmentedControl(Side.entries, f.side, { it.label }, onSide)
            LedgerTextField(
                value = f.timeframe,
                onValueChange = { v -> onUpdate { it.copy(timeframe = v) } },
                label = "Timeframe",
                placeholder = "e.g. 1H",
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField(
                    value = f.quantity,
                    onValueChange = { v -> onUpdate { it.copy(quantity = v) } },
                    label = "Quantity",
                    isError = state.errors.containsKey("quantity"),
                    supportingText = state.errors["quantity"],
                    modifier = Modifier.weight(1f),
                )
                NumberField(
                    value = f.entryPrice,
                    onValueChange = { v -> onUpdate { it.copy(entryPrice = v) } },
                    label = "Entry",
                    isError = state.errors.containsKey("entryPrice"),
                    supportingText = state.errors["entryPrice"],
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField(
                    value = f.stopLoss,
                    onValueChange = { v -> onUpdate { it.copy(stopLoss = v) } },
                    label = "Stop",
                    placeholder = "Optional",
                    isError = state.errors.containsKey("stopLoss"),
                    supportingText = state.errors["stopLoss"],
                    modifier = Modifier.weight(1f),
                )
                NumberField(
                    value = f.takeProfit,
                    onValueChange = { v -> onUpdate { it.copy(takeProfit = v) } },
                    label = "Target",
                    placeholder = "Optional",
                    isError = state.errors.containsKey("takeProfit"),
                    supportingText = state.errors["takeProfit"],
                    modifier = Modifier.weight(1f),
                )
            }
            NumberField(
                value = f.fees,
                onValueChange = { v -> onUpdate { it.copy(fees = v) } },
                label = "Fees",
                isError = state.errors.containsKey("fees"),
                supportingText = state.errors["fees"],
            )
            DateTimeField("Entry time", f.entryTime, { it?.let(onEntryTime) })
        }

        val plan = f.riskPlan(state.profile)
        RiskPreview(plan, modifier = Modifier.staggerIn(1))

        FormSection(step = "02", title = "The exit", modifier = Modifier.staggerIn(2)) {
            SwitchRow(
                title = "Trade closed",
                subtitle = "Add your exit to calculate performance",
                checked = f.isClosed,
                onChange = onClosed,
            )
            AnimatedVisibility(
                visible = f.isClosed,
                enter = fadeIn(tween(240)) + slideInVertically(tween(300, easing = Motion.Standard)) { -it / 3 },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    NumberField(
                        value = f.exitPrice,
                        onValueChange = { v -> onUpdate { it.copy(exitPrice = v) } },
                        label = "Exit price",
                        isError = state.errors.containsKey("exitPrice"),
                        supportingText = state.errors["exitPrice"],
                    )
                    DateTimeField(
                        "Exit time",
                        f.exitTime,
                        { it?.let(onExitTime) },
                        isError = state.errors.containsKey("exitTime"),
                    )
                    state.errors["exitTime"]?.let { message ->
                        Text(
                            message,
                            color = Loss,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.shakeOnError(message),
                        )
                    }
                }
            }
        }

        FormSection(step = "03", title = "The process", modifier = Modifier.staggerIn(3)) {
            LedgerTextField(
                value = f.strategy,
                onValueChange = { v -> onUpdate { it.copy(strategy = v) } },
                label = "Strategy",
            )
            LedgerTextField(
                value = f.setup,
                onValueChange = { v -> onUpdate { it.copy(setup = v) } },
                label = "Setup",
            )
            OptionPicker(
                label = "Session",
                options = TradeSession.entries,
                selected = f.session,
                display = { it.label },
                onSelect = { v -> v?.let { picked -> onUpdate { form -> form.copy(session = picked) } } },
                allowClear = false,
            )
            OptionPicker(
                label = "Emotion",
                options = Emotion.entries,
                selected = f.emotion,
                display = { "${it.emoji} ${it.label}" },
                onSelect = { v -> onUpdate { it.copy(emotion = v) } },
            )
            SwitchRow(
                title = "Followed my plan",
                checked = f.followedPlan,
                onChange = { v -> onUpdate { it.copy(followedPlan = v) } },
            )
            Text("Execution rating", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
            StarRating(f.rating, { v -> onUpdate { it.copy(rating = v) } })
            Text("Mistakes", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
            Mistake.entries.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { mistake ->
                        LedgerFilterChip(
                            selected = mistake in f.mistakes,
                            label = mistake.short,
                            onClick = { onToggleMistake(mistake) },
                        )
                    }
                }
            }
            Text("Tags", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
            TagEditor(f.tags, onAddTag, onRemoveTag)
            LedgerTextField(
                value = f.notes,
                onValueChange = { v -> onUpdate { it.copy(notes = v) } },
                label = "Notes",
                singleLine = false,
                minLines = 4,
                placeholder = "What did you learn?",
            )
        }

        FormSection(step = "04", title = "Context & review", modifier = Modifier.staggerIn(4)) {
            OptionPicker(
                label = "Market condition",
                options = MarketCondition.all,
                selected = f.marketCondition,
                display = { it.label },
                onSelect = { v -> onUpdate { it.copy(marketCondition = v) } },
            )
            OptionPicker(
                label = "Focus level",
                options = (1..10).toList(),
                selected = f.focusLevel.takeIf { it in 1..10 },
                display = { "$it / 10" },
                onSelect = { v -> onUpdate { it.copy(focusLevel = v ?: 0) } },
            )
            NumberField(
                value = f.sleepHours,
                onValueChange = { v -> onUpdate { it.copy(sleepHours = v) } },
                label = "Sleep before the session",
                placeholder = "Optional",
                suffix = "h",
            )
            LedgerTextField(
                value = f.wentWell,
                onValueChange = { v -> onUpdate { it.copy(wentWell = v) } },
                label = "What went well",
                singleLine = false,
                minLines = 3,
                placeholder = "Optional",
            )
            LedgerTextField(
                value = f.wentWrong,
                onValueChange = { v -> onUpdate { it.copy(wentWrong = v) } },
                label = "What went wrong",
                singleLine = false,
                minLines = 3,
                placeholder = "Optional",
            )
        }

        state.errors["save"]?.let { message ->
            Text(
                message,
                color = Loss,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.shakeOnError(message),
            )
        }

        PrimaryButton(
            "Save trade",
            onSave,
            modifier = Modifier.staggerIn(5),
            loading = state.saving,
        )

        Spacer(Modifier.height(96.dp))
    }
}

/** A numbered glass panel that groups related form fields. */
@Composable
private fun FormSection(
    step: String,
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    LedgerCard(modifier = modifier, corner = 22.dp, contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Signal.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(step, style = MaterialTheme.typography.labelSmall, color = SignalSoft)
            }
            Spacer(Modifier.width(9.dp))
            Eyebrow(title, color = TextSecondary)
        }
        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(11.dp),
            content = content,
        )
    }
}

/** Live readout of cash at risk, planned R and position size while typing. */
@Composable
private fun RiskPreview(plan: RiskPlan, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(22.dp)
    val hasRisk = plan.riskAmount != null && plan.riskAmount > 0.0
    val tint = if (hasRisk) SignalSoft else TextMuted

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF1A1738), Color(0xFF101320)),
                ),
            )
            .border(1.dp, Brush.linearGradient(listOf(Signal.copy(alpha = 0.35f), GlassEdgeSoft)), shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow("Live preview", color = tint)
            Spacer(Modifier.weight(1f))
            Text(
                "Net P&L  ${Format.moneySigned(plan.pnl)}",
                style = MaterialTheme.typography.labelLarge,
                color = pnlColor(plan.pnl),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Top) {
            ComputedValue(
                label = "At risk",
                value = plan.riskAmount?.let { Format.money(it, "USD", 0) } ?: "—",
                color = if (hasRisk) White else TextMuted,
                modifier = Modifier.weight(1f),
            )
            ComputedValue(
                label = "Planned R",
                value = Format.r(plan.plannedR),
                color = White,
                modifier = Modifier.weight(1f),
            )
            ComputedValue(
                label = "Realized R",
                value = Format.r(plan.realizedR),
                color = pnlColor(plan.realizedR ?: 0.0),
                modifier = Modifier.weight(1f),
            )
        }
        if (plan.suggestedQuantity != null && plan.suggestedQuantity > 0.0) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Suggested size  ${Format.quantity(plan.suggestedQuantity)}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

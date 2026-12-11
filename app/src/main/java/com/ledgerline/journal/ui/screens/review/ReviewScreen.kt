package com.ledgerline.journal.ui.screens.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.data.model.DayGrade
import com.ledgerline.journal.ui.components.ComparisonBar
import com.ledgerline.journal.ui.components.ComputedValue
import com.ledgerline.journal.ui.components.Eyebrow
import com.ledgerline.journal.ui.components.LedgerCard
import com.ledgerline.journal.ui.components.LedgerDivider
import com.ledgerline.journal.ui.components.LedgerFilterChip
import com.ledgerline.journal.ui.components.LedgerTextField
import com.ledgerline.journal.ui.components.LedgerTopBar
import com.ledgerline.journal.ui.components.LocalToast
import com.ledgerline.journal.ui.components.NumberField
import com.ledgerline.journal.ui.components.PrimaryButton
import com.ledgerline.journal.ui.components.SecondaryButton
import com.ledgerline.journal.ui.components.ScreenHeader
import com.ledgerline.journal.ui.components.ShimmerBlock
import com.ledgerline.journal.ui.theme.Profit
import com.ledgerline.journal.ui.theme.SignalSoft
import com.ledgerline.journal.ui.theme.TextMuted
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.ui.theme.White
import com.ledgerline.journal.ui.theme.pnlColor
import com.ledgerline.journal.ui.theme.staggerIn
import com.ledgerline.journal.util.Format
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ReviewScreen(viewModel: ReviewViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val toast = LocalToast.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ReviewEvent.Saved -> toast?.show("Review saved")
                ReviewEvent.GoalsSaved -> toast?.show("Goals updated")
                is ReviewEvent.Error -> toast?.show(event.message)
            }
        }
    }

    ReviewContent(
        state = state,
        onBack = onBack,
        onGrade = viewModel::setGrade,
        onLessons = viewModel::setLessons,
        onFocus = viewModel::setTomorrowFocus,
        onMood = viewModel::setMood,
        onSave = viewModel::save,
        onSaveGoals = viewModel::saveGoals,
    )
}

/** Stateless review body, split out so it can be rendered in @Preview without a ViewModel. */
@Composable
fun ReviewContent(
    state: ReviewUiState,
    onBack: () -> Unit = {},
    onGrade: (DayGrade) -> Unit = {},
    onLessons: (String) -> Unit = {},
    onFocus: (String) -> Unit = {},
    onMood: (String) -> Unit = {},
    onSave: () -> Unit = {},
    onSaveGoals: (String, String) -> Unit = { _, _ -> },
) {
    val review = state.review
    var pnlGoal by remember(state.profile.monthlyPnlGoal) {
        mutableStateOf(state.profile.monthlyPnlGoal.takeIf { it > 0.0 }?.toInt()?.toString() ?: "")
    }
    var winGoal by remember(state.profile.winRateGoal) {
        mutableStateOf(state.profile.winRateGoal.takeIf { it > 0f }?.toInt()?.toString() ?: "")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LedgerTopBar("Daily review", onBack = onBack)
        ScreenHeader(
            eyebrow = dayTitle(state.date),
            title = "Review the day",
            subtitle = "Grade the session, then set tomorrow's focus.",
            modifier = Modifier.staggerIn(0),
        )

        if (state.loading) {
            Column(Modifier.staggerIn(1), verticalArrangement = Arrangement.spacedBy(14.dp)) {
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

        LedgerCard(modifier = Modifier.staggerIn(1), corner = 22.dp, contentPadding = PaddingValues(16.dp)) {
            Eyebrow("Today's result")
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.Top) {
                ComputedValue(
                    label = "Net P&L",
                    value = if (state.hideAmounts) "••••" else Format.moneySigned(state.monthPnl, state.currency),
                    color = pnlColor(state.monthPnl),
                    modifier = Modifier.weight(1f),
                )
                ComputedValue(
                    label = "Trades",
                    value = "${state.monthTrades}",
                    color = White,
                    modifier = Modifier.weight(1f),
                )
                ComputedValue(
                    label = "Win rate",
                    value = Format.percent(state.monthWinRate * 100.0, 0),
                    color = White,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "This month so far",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
        }

        LedgerCard(modifier = Modifier.staggerIn(2), corner = 22.dp, contentPadding = PaddingValues(16.dp)) {
            Eyebrow("Grade the day")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DayGrade.all.forEach { grade ->
                    LedgerFilterChip(
                        selected = review.grade == grade,
                        label = grade.label,
                        onClick = { onGrade(grade) },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                gradeNote(review.grade),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            Spacer(Modifier.height(14.dp))
            LedgerTextField(
                value = review.mood,
                onValueChange = onMood,
                label = "Mood",
                placeholder = "Calm, tired, rushed…",
            )
            LedgerTextField(
                value = review.lessons,
                onValueChange = onLessons,
                label = "What did I learn today?",
                singleLine = false,
                minLines = 3,
                placeholder = "One lesson is enough",
            )
            LedgerTextField(
                value = review.tomorrowFocus,
                onValueChange = onFocus,
                label = "Tomorrow's focus",
                singleLine = false,
                minLines = 2,
                placeholder = "One thing to do better",
            )
        }

        PrimaryButton(
            "Save review",
            onSave,
            modifier = Modifier.staggerIn(3),
            loading = state.saving,
        )

        LedgerCard(modifier = Modifier.staggerIn(4), corner = 22.dp, contentPadding = PaddingValues(16.dp)) {
            Eyebrow("Goals for the month")
            Spacer(Modifier.height(12.dp))
            if (state.hasGoals) {
                ComparisonBar(
                    label = "Profit target",
                    valueText = if (state.hideAmounts) "••••"
                    else "${Format.moneySigned(state.monthPnl, state.currency, 0)} / ${Format.money(state.profile.monthlyPnlGoal, state.currency, 0)}",
                    fraction = state.pnlGoalProgress,
                    value = state.monthPnl,
                    caption = if (state.profile.monthlyPnlGoal > 0.0) {
                        Format.percent(state.pnlGoalProgress * 100.0, 0) + " of the target"
                    } else {
                        "No profit target yet"
                    },
                )
                Spacer(Modifier.height(16.dp))
                ComparisonBar(
                    label = "Win rate target",
                    valueText = "${Format.percent(state.monthWinRate * 100.0, 0)} / ${Format.percent(state.profile.winRateGoal.toDouble(), 0)}",
                    fraction = state.winRateGoalProgress,
                    value = state.monthWinRate.toDouble(),
                    caption = Format.percent(state.winRateGoalProgress * 100.0, 0) + " of the target",
                )
                Spacer(Modifier.height(14.dp))
                LedgerDivider()
                Spacer(Modifier.height(6.dp))
            } else {
                Text(
                    "Set a target and the rings will track the month.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(10.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField(
                    value = pnlGoal,
                    onValueChange = { pnlGoal = it },
                    label = "Profit goal",
                    placeholder = "Optional",
                    prefix = Format.symbol(state.currency).trim(),
                    modifier = Modifier.weight(1f),
                )
                NumberField(
                    value = winGoal,
                    onValueChange = { winGoal = it },
                    label = "Win rate goal",
                    placeholder = "e.g. 55",
                    suffix = "%",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            SecondaryButton(
                "Save goals",
                { onSaveGoals(pnlGoal, winGoal) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.savingGoals,
            )
        }

        Spacer(Modifier.height(96.dp))
    }
}

private fun dayTitle(date: LocalDate): String =
    date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()) + " · " +
        date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()) + " " + date.dayOfMonth

private fun gradeNote(grade: DayGrade?): String = when (grade) {
    DayGrade.A -> "Textbook day. Rules followed, size respected."
    DayGrade.B -> "Good day with a small slip."
    DayGrade.C -> "Mixed. The plan was not fully followed."
    DayGrade.D -> "Rough day. Review the mistakes before the next session."
    DayGrade.F -> "Stop and reset. Come back with a written plan."
    null -> "Pick a grade when the session is done."
}

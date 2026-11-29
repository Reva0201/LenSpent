package org.umn.lensspent

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.lensspent.data.SpendingAggregator
import org.umn.lensspent.ui.components.*
import org.umn.lensspent.ui.theme.*

@Composable
fun HomeScreen(
    username: String,
    onNavigateToCamera: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    onNavigateToAiInsights: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAddExpense: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    viewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory),
    expenseBounds: @Composable (Long) -> Modifier = { Modifier }
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    val motion = rememberAnimationsEnabled()
    val feedReveal = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(state.isLoading, motion) {
        if (!motion) feedReveal.snapTo(1f)
        else if (!state.isLoading && feedReveal.value < 1f) {
            feedReveal.animateTo(1f, motionTween(Motion.Emphasized, easing = Motion.Decelerate,
                delayMillis = Motion.Stagger * 2))
        }
    }
    val today = remember { formatTransactionDate(System.currentTimeMillis()) }
    Scaffold(
        containerColor = scheme.background,
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().background(scheme.surfaceContainerLow)
                    .navigationBarsPadding().padding(horizontal = Spacing.xl, vertical = Spacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LensAction(onNavigateToAddExpense) {
                    Icon(LensIcons.Add, null, Modifier.size(Sizes.iconSmall))
                    Text("Add manually", style = LensType.action)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    LensIconButton(LensIcons.Scan, "Scan a receipt", onNavigateToCamera,
                        Modifier.size(Sizes.fab), primary = true)
                    Text("Scan", style = LensType.label)
                }
            }
        }
    ) { inset ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inset),
            contentPadding = PaddingValues(start = Spacing.xl, end = Spacing.xl,
                top = Spacing.sm, bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            item("home-heading") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("LensSpent", Modifier.semantics { heading() }, style = LensType.section)
                        Text(today, style = LensType.axis, color = scheme.onSurfaceVariant)
                    }
                    LensIconButton(LensIcons.Settings, "Settings", onNavigateToSettings)
                }
            }
            if (state.isLoading) {
                item("home-loading") { LensLoading("Reading monthly spending") }
            } else {
                item("home-readout") {
                    LensReveal(0) {
                        MonthlyReadout(state, onNavigateToSettings)
                    }
                }
                item("home-tools") {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        LensAction(onNavigateToAnalytics, Modifier.weight(1f)) {
                            Icon(LensIcons.Trends, null, Modifier.size(Sizes.iconSmall))
                            Text("Trends", style = LensType.action)
                        }
                        LensAction(onNavigateToAiInsights, Modifier.weight(1f)) {
                            Icon(LensIcons.Insights, null, Modifier.size(Sizes.iconSmall))
                            Text("AI Insights", style = LensType.action)
                        }
                    }
                }
                item("home-recent") {
                    LensSection("Recent expenses") { LensButton("See all", onNavigateToAnalytics) }
                }
                if (state.recentTransactions.isEmpty()) {
                    item("home-empty") {
                        LensState("No expenses yet", "Scan a receipt or enter your first expense.") {
                            LensButton("Scan a receipt", onNavigateToCamera, primary = true)
                        }
                    }
                }
                itemsIndexed(state.recentTransactions, key = { _, row -> row.id }) { index, expense ->
                    val entrance = if (index < 3) Modifier.graphicsLayer {
                        val offset = index * Motion.Stagger.toFloat() / Motion.Emphasized
                        alpha = ((feedReveal.value - offset) / (1f - offset)).coerceIn(0f, 1f)
                        translationY = (1f - alpha) * Spacing.xs.toPx()
                    } else Modifier
                    LensExpenseRow(expense, { onOpenTransaction(expense.id) },
                        expenseBounds(expense.id).then(entrance))
                }
                item("home-week") {
                    LensPanel(Modifier.fillMaxWidth()) {
                        LensSection("This week")
                        HomeFigure("Week total", state.weekAmounts.sum())
                        HomeFigure("Today", state.weekAmounts.getOrElse(state.todayIndex) { 0L })
                        HomeFigure("Daily average", state.weekAmounts.sum() / SpendingAggregator.DaysInWeek)
                        if (state.weekAmounts.any { it > 0L }) {
                            LensPlot(state.weekAmounts, SpendingAggregator.dailyLabels,
                                initialSelection = state.todayIndex)
                        }
                    }
                }
                if (username.isNotBlank()) {
                    item("home-profile") {
                        Text("Tracking for " + username, color = scheme.onSurfaceVariant, style = LensType.supporting)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyReadout(state: HomeUiState, onSetBudget: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val over = state.hasBudget && state.monthTotal > state.monthlyBudget
    val reached = state.hasBudget && state.monthTotal == state.monthlyBudget
    Box(Modifier.fillMaxWidth().registrationCorners(scheme.outline)) {
        LensPanel(Modifier.fillMaxWidth().padding(Spacing.xs)) {
            Text(state.monthName, style = LensType.label, color = scheme.onSurfaceVariant)
            Text(if (state.hasBudget) "Left this month" else "Spent this month", style = LensType.row)
            MoneyReadout(if (state.hasBudget) state.budgetRemaining else state.monthTotal)
            if (state.hasBudget) {
                LensReveal(1) {
                    LensBudgetMeter(state.budgetUsedFraction, "${state.budgetUsedPercent} percent of budget used")
                }
                HomeFigure("Spent", state.monthTotal)
                HomeFigure("Monthly budget", state.monthlyBudget)
                if (over || reached) {
                    Text(if (over) "Over your budget" else "Budget reached",
                        color = scheme.error, style = LensType.label)
                }
            } else {
                LensButton("Set a budget", onSetBudget)
            }
        }
    }
}

@Composable
private fun HomeFigure(label: String, amount: Long) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(label, Modifier.weight(1f), style = LensType.supporting,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(formatIDR(amount).replace(".", ".\u200B"), Modifier.weight(1f), style = LensType.value,
            textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

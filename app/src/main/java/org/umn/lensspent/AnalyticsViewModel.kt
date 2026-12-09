package org.umn.lensspent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import org.umn.lensspent.data.DaySummary
import org.umn.lensspent.data.SpendingAggregator
import org.umn.lensspent.data.model.Category
import org.umn.lensspent.data.model.Transaction
import org.umn.lensspent.data.repository.TransactionRepository

/**
 * One category's slice of the month: how much, and what fraction of the whole that is.
 *
 * Computed once per emission rather than derived in the composable, so the ranked list cannot recompute
 * (and re-sort) on every recomposition.
 */
data class CategoryTotal(
    val category: Category,
    val amount: Long,
    val share: Float
)

/**
 * Analytics state: the selected day, the selected Monday-first week, the current year and the history
 * list, all derived from the same rows the dashboard shows.
 */
data class AnalyticsUiState(
    val isLoading: Boolean = true,
    /**
     * The clock's today. Required, not defaulted to LocalDate.now(): [AnalyticsViewModel] already
     * injects a Clock, and a default here would read the system clock a second time and could hand
     * back a state whose week starts after the day it contains.
     */
    val today: LocalDate,
    val selectedDate: LocalDate = today,
    val selectedDateTotal: Long = 0L,
    /**
     * The selected day's row count and its largest expense.
     *
     * One field rather than two, so a state that counts expenses it cannot name cannot be built.
     */
    val selectedDay: DaySummary = DaySummary(),
    val weekStart: LocalDate = SpendingAggregator.weekStart(today),
    val weekSeries: List<Float> = List(SpendingAggregator.DaysInWeek) { 0f },
    val year: Int = today.year,
    /** Which quarter is on screen: 0 = Jan-Mar, 1 = Apr-Jun, 2 = Jul-Sep, 3 = Oct-Dec. */
    val quarter: Int = (today.monthValue - 1) / 3,
    /** The three months of [quarter], in whole Rupiah scaled to Float for the chart. */
    val quarterSeries: List<Float> = List(3) { 0f },
    /** The short month names those three bars are labelled with. */
    val quarterLabels: List<String> = SpendingAggregator.quarterMonthLabels((today.monthValue - 1) / 3),
    val history: List<Transaction> = emptyList(),
    /** The month the category breakdown describes - the same month the dashboard's hero totals. */
    val monthName: String = "",
    val monthTotal: Long = 0L,
    /** Ranked largest first, so the list answers "where did it go" before it is read. */
    val categoryTotals: List<CategoryTotal> = emptyList()
) {
    /** Whether the selected day has anything to summarise. */
    val hasPurchases: Boolean get() = selectedDay.purchaseCount > 0

    val canStepForwardDay: Boolean get() = selectedDate.isBefore(today)

    /** The week containing today is the newest one there is. */
    val canStepForwardWeek: Boolean
        get() = weekStart.isBefore(SpendingAggregator.weekStart(today))

    /** The current year and quarter together are the newest there is. */
    val canStepForwardQuarter: Boolean
        get() = year < today.year || (year == today.year && quarter < (today.monthValue - 1) / 3)

    /** The first month of [quarter], for the heading. */
    val quarterRange: String
        get() {
            val first = quarter * 3 + 1
            val from = java.time.Month.of(first).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
            val to = java.time.Month.of(first + 2).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
            return "$from – $to"
        }
}

/**
 * Owns the day/week offsets so they survive configuration changes, and rebuckets the ledger every
 * time a row changes. Aggregation happens in Kotlin over the observed rows: precise, testable and
 * cheap at these volumes, and it moves into SQL when the ledger grows.
 */
class AnalyticsViewModel(
    repository: TransactionRepository,
    clock: Clock = Clock.systemDefaultZone()
) : ViewModel() {

    private val zone: ZoneId = clock.zone
    private val today: LocalDate = LocalDate.now(clock)
    private val todayWeekStart: LocalDate = SpendingAggregator.weekStart(today)

    private val dayOffset = MutableStateFlow(0)
    private val weekOffset = MutableStateFlow(0)
    private val quarterOffset = MutableStateFlow(0)
    val pendingExpenseIds = repository.observePendingExpenseIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(SubscriptionStopTimeoutMillis), emptySet())

    val uiState: StateFlow<AnalyticsUiState> = combine(
        repository.observeTransactions(),
        dayOffset,
        weekOffset,
        quarterOffset
    ) { transactions, dayOffsetValue, weekOffsetValue, quarterOffsetValue ->
        val selectedDate = today.plusDays(dayOffsetValue.toLong())
        val weekStart = todayWeekStart.plusWeeks(weekOffsetValue.toLong())
        // The quarter index counts from the current one and walks backwards in steps of three months, so
        // Q1 of this year, then Q4 of last year, and so on, without a separate year field to keep in step.
        val monthIndex = (today.monthValue - 1) + quarterOffsetValue * 3
        val selectedYear = today.year + Math.floorDiv(monthIndex, 12)
        val selectedQuarter = Math.floorMod(monthIndex, 12) / 3

        // The month's rows are selected by the same half-open window the dashboard's total uses, so
        // the breakdown and the hero card can never describe different money.
        val monthStart = today.withDayOfMonth(1)
        val monthFrom = SpendingAggregator.startOfDayMillis(monthStart, zone)
        val monthTo = SpendingAggregator.startOfDayMillis(monthStart.plusMonths(1), zone)
        val monthRows = transactions.filter { it.occurredAt >= monthFrom && it.occurredAt < monthTo }
        val monthTotal = monthRows.sumOf { it.amount }
        val categoryTotals = monthRows
            .groupBy { it.category }
            .map { (category, rows) ->
                val amount = rows.sumOf { it.amount }
                CategoryTotal(
                    category = category,
                    amount = amount,
                    share = if (monthTotal > 0L) amount.toFloat() / monthTotal else 0f
                )
            }
            .sortedByDescending { it.amount }

        AnalyticsUiState(
            isLoading = false,
            today = today,
            selectedDate = selectedDate,
            selectedDateTotal = SpendingAggregator.totalOn(transactions, selectedDate, zone),
            selectedDay = SpendingAggregator.daySummary(transactions, selectedDate, zone),
            weekStart = weekStart,
            weekSeries = SpendingAggregator.dailySeries(transactions, weekStart, zone),
            year = selectedYear,
            quarter = selectedQuarter,
            quarterSeries = SpendingAggregator.quarterMonthSeries(
                transactions, selectedYear, selectedQuarter, zone),
            quarterLabels = SpendingAggregator.quarterMonthLabels(selectedQuarter),
            history = transactions,
            monthName = today.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH),
            monthTotal = monthTotal,
            categoryTotals = categoryTotals
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SubscriptionStopTimeoutMillis),
        initialValue = AnalyticsUiState(today = today, weekStart = todayWeekStart)
    )

    /** Steps the day stepper; never past today, since the future has no spending in it. */
    fun stepDay(delta: Int) {
        dayOffset.update { (it + delta).coerceAtMost(0) }
    }

    /** Steps the week stepper; the week containing today is the newest one there is. */
    fun stepWeek(delta: Int) {
        weekOffset.update { (it + delta).coerceAtMost(0) }
    }

    /** Steps the quarter stepper; the quarter containing today is the newest there is. */
    fun stepQuarter(delta: Int) {
        quarterOffset.update { (it + delta).coerceAtMost(0) }
    }
}

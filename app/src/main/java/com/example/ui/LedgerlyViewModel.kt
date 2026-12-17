package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ExpenseEntity
import com.example.data.LedgerlyDatabase
import com.example.data.LedgerlyRepository
import com.example.model.DateUtils
import com.example.model.ExpenseCategory
import com.example.model.PaymentMethod
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
  DAILY,
  REPORTS,
  BUDGETS,
}

enum class DailyFilterMode {
  SELECTED_DAY,
  ALL_MONTH,
}

enum class ReportPeriod {
  SEVEN_DAYS,
  MONTH,
  THIRTY_DAYS,
}

data class DailyDaySummary(
  val dateKey: String,
  val shortLabel: String,
  val dayNumber: String,
  val totalCents: Long,
  val entryCount: Int,
)

data class DayExpenseGroup(
  val dateKey: String,
  val friendlyDate: String,
  val totalCents: Long,
  val expenses: List<ExpenseEntity>,
)

data class CategorySpendSlice(
  val category: ExpenseCategory,
  val spentCents: Long,
  val budgetCents: Long?,
  val percentage: Float,
  val count: Int,
)

data class LedgerlyUiState(
  val activeMonthKey: String = DateUtils.currentMonthKey(),
  val selectedDateKey: String = DateUtils.todayDateKey(),
  val dailyFilterMode: DailyFilterMode = DailyFilterMode.ALL_MONTH,
  val searchQuery: String = "",
  val reportPeriod: ReportPeriod = ReportPeriod.MONTH,
  val monthlyCapCents: Long = LedgerlyRepository.DEFAULT_MONTHLY_CAP_CENTS,
  val categoryBudgets: Map<ExpenseCategory, Long> = emptyMap(),
  val todaySpentCents: Long = 0L,
  val selectedDaySpentCents: Long = 0L,
  val monthSpentCents: Long = 0L,
  val dailyAllowanceCents: Long = 0L,
  val safePerDayRemainingCents: Long = 0L,
  val recentDayStrip: List<DailyDaySummary> = emptyList(),
  val groupedDailyExpenses: List<DayExpenseGroup> = emptyList(),
  val monthExpenseCount: Int = 0,
  // Reports aggregations
  val reportTotalCents: Long = 0L,
  val reportAvgDailyCents: Long = 0L,
  val reportPeakDay: DailyDaySummary? = null,
  val reportDailyTargetCents: Long = 0L,
  val reportDailyBars: List<DailyDaySummary> = emptyList(),
  val reportCategorySlices: List<CategorySpendSlice> = emptyList(),
  val reportBudgetComparisons: List<CategorySpendSlice> = emptyList(),
  // Budgets aggregations
  val monthCategorySpendMap: Map<ExpenseCategory, Long> = emptyMap(),
  val totalAllocatedCategoryBudgetsCents: Long = 0L,
  val isLoading: Boolean = true,
)

sealed interface UiEvent {
  data class ExpenseDeleted(val expense: ExpenseEntity) : UiEvent
}

private data class FilterSelection(
  val activeMonthKey: String,
  val selectedDateKey: String,
  val dailyFilterMode: DailyFilterMode,
  val searchQuery: String,
  val reportPeriod: ReportPeriod,
)

class LedgerlyViewModel(private val repository: LedgerlyRepository) : ViewModel() {
  private val activeMonthKey = MutableStateFlow(DateUtils.currentMonthKey())
  private val selectedDateKey = MutableStateFlow(DateUtils.todayDateKey())
  private val dailyFilterMode = MutableStateFlow(DailyFilterMode.ALL_MONTH)
  private val searchQuery = MutableStateFlow("")
  private val reportPeriod = MutableStateFlow(ReportPeriod.MONTH)

  private val _events = MutableSharedFlow<UiEvent>()
  val events: SharedFlow<UiEvent> = _events.asSharedFlow()

  private val filterSelection =
    combine(
      activeMonthKey,
      selectedDateKey,
      dailyFilterMode,
      searchQuery,
      reportPeriod,
    ) { monthKey, dateKey, filter, query, period ->
      FilterSelection(
        activeMonthKey = monthKey,
        selectedDateKey = dateKey,
        dailyFilterMode = filter,
        searchQuery = query,
        reportPeriod = period,
      )
    }

  val uiState: StateFlow<LedgerlyUiState> =
    combine(
        repository.allExpenses,
        repository.categoryBudgets,
        repository.monthlyCapCents,
        filterSelection,
      ) { allExpenses, categoryBudgets, monthlyCapCents, filters ->
        val todayKey = DateUtils.todayDateKey()
        val monthExpenses = allExpenses.filter { it.monthKey == filters.activeMonthKey }
        val monthSpentCents = monthExpenses.sumOf { it.amountCents }
        val todaySpentCents = allExpenses.filter { it.dateKey == todayKey }.sumOf { it.amountCents }
        val selectedDaySpentCents =
          allExpenses.filter { it.dateKey == filters.selectedDateKey }.sumOf { it.amountCents }

        val daysInActiveMonth = DateUtils.daysInMonth(filters.activeMonthKey).coerceAtLeast(1)
        val dailyAllowanceCents = monthlyCapCents / daysInActiveMonth
        val remainingDays = DateUtils.remainingDaysInMonth(filters.activeMonthKey, todayKey)
        val remainingBudget = (monthlyCapCents - monthSpentCents).coerceAtLeast(0L)
        val safePerDayRemainingCents =
          if (remainingDays > 0) remainingBudget / remainingDays else 0L

        val byDateAll = allExpenses.groupBy { it.dateKey }
        val recentStripKeys = DateUtils.trailingDateKeys(todayKey, 7)
        val recentDayStrip =
          recentStripKeys.map { dk ->
            val list = byDateAll[dk].orEmpty()
            DailyDaySummary(
              dateKey = dk,
              shortLabel = DateUtils.formatWeekdayShort(dk),
              dayNumber = DateUtils.formatDayNumber(dk),
              totalCents = list.sumOf { it.amountCents },
              entryCount = list.size,
            )
          }

        val cleanQuery = filters.searchQuery.trim().lowercase()
        val filteredDaily =
          when (filters.dailyFilterMode) {
            DailyFilterMode.SELECTED_DAY ->
              allExpenses.filter { it.dateKey == filters.selectedDateKey }
            DailyFilterMode.ALL_MONTH -> monthExpenses
          }.filter { exp ->
            cleanQuery.isEmpty() ||
              exp.title.lowercase().contains(cleanQuery) ||
              exp.note.lowercase().contains(cleanQuery) ||
              exp.category.label.lowercase().contains(cleanQuery)
          }

        val groupedDailyExpenses =
          filteredDaily
            .groupBy { it.dateKey }
            .entries
            .sortedByDescending { it.key }
            .map { (dateKey, list) ->
              DayExpenseGroup(
                dateKey = dateKey,
                friendlyDate = DateUtils.formatFriendlyDate(dateKey, todayKey),
                totalCents = list.sumOf { it.amountCents },
                expenses = list,
              )
            }

        // Reports calculation
        val reportKeys: List<String> =
          when (filters.reportPeriod) {
            ReportPeriod.SEVEN_DAYS -> DateUtils.trailingDateKeys(todayKey, 7)
            ReportPeriod.THIRTY_DAYS -> DateUtils.trailingDateKeys(todayKey, 30)
            ReportPeriod.MONTH -> DateUtils.allDateKeysInMonth(filters.activeMonthKey)
          }
        val reportKeySet = reportKeys.toHashSet()
        val reportExpenses = allExpenses.filter { it.dateKey in reportKeySet }
        val reportTotalCents = reportExpenses.sumOf { it.amountCents }

        val reportDailyBars =
          reportKeys.map { dk ->
            val dayItems = byDateAll[dk].orEmpty()
            DailyDaySummary(
              dateKey = dk,
              shortLabel =
                if (filters.reportPeriod == ReportPeriod.SEVEN_DAYS) {
                  DateUtils.formatWeekdayShort(dk)
                } else {
                  DateUtils.formatDayNumber(dk)
                },
              dayNumber = DateUtils.formatDayNumber(dk),
              totalCents = dayItems.sumOf { it.amountCents },
              entryCount = dayItems.size,
            )
          }

        val activeDaysDenominator =
          when (filters.reportPeriod) {
            ReportPeriod.SEVEN_DAYS -> 7
            ReportPeriod.THIRTY_DAYS -> 30
            ReportPeriod.MONTH -> DateUtils.elapsedDaysInMonth(filters.activeMonthKey, todayKey)
          }.coerceAtLeast(1)

        val reportAvgDailyCents = reportTotalCents / activeDaysDenominator
        val reportPeakDay = reportDailyBars.filter { it.totalCents > 0L }.maxByOrNull { it.totalCents }

        val reportCategorySlices =
          reportExpenses
            .groupBy { it.category }
            .entries
            .map { (cat, list) ->
              val spent = list.sumOf { it.amountCents }
              val pct =
                if (reportTotalCents > 0L) (spent.toFloat() / reportTotalCents.toFloat()) else 0f
              CategorySpendSlice(
                category = cat,
                spentCents = spent,
                budgetCents = categoryBudgets[cat],
                percentage = pct,
                count = list.size,
              )
            }
            .sortedByDescending { it.spentCents }

        val monthCategorySpendMap =
          monthExpenses
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amountCents } }

        val reportBudgetCategories =
          (categoryBudgets.keys + reportExpenses.map { it.category }).distinct()
        val reportBudgetComparisons =
          reportBudgetCategories
            .map { cat ->
              val spent =
                if (filters.reportPeriod == ReportPeriod.MONTH) {
                  monthCategorySpendMap[cat] ?: 0L
                } else {
                  reportExpenses.filter { it.category == cat }.sumOf { it.amountCents }
                }
              val limit = categoryBudgets[cat]
              val ratio =
                if (limit != null && limit > 0L) spent.toFloat() / limit.toFloat() else 0f
              CategorySpendSlice(
                category = cat,
                spentCents = spent,
                budgetCents = limit,
                percentage = ratio,
                count = reportExpenses.count { it.category == cat },
              )
            }
            .sortedWith(
              compareByDescending<CategorySpendSlice> { it.budgetCents != null }
                .thenByDescending { it.percentage }
                .thenByDescending { it.spentCents }
            )

        LedgerlyUiState(
          activeMonthKey = filters.activeMonthKey,
          selectedDateKey = filters.selectedDateKey,
          dailyFilterMode = filters.dailyFilterMode,
          searchQuery = filters.searchQuery,
          reportPeriod = filters.reportPeriod,
          monthlyCapCents = monthlyCapCents,
          categoryBudgets = categoryBudgets,
          todaySpentCents = todaySpentCents,
          selectedDaySpentCents = selectedDaySpentCents,
          monthSpentCents = monthSpentCents,
          dailyAllowanceCents = dailyAllowanceCents,
          safePerDayRemainingCents = safePerDayRemainingCents,
          recentDayStrip = recentDayStrip,
          groupedDailyExpenses = groupedDailyExpenses,
          monthExpenseCount = monthExpenses.size,
          reportTotalCents = reportTotalCents,
          reportAvgDailyCents = reportAvgDailyCents,
          reportPeakDay = reportPeakDay,
          reportDailyTargetCents = dailyAllowanceCents,
          reportDailyBars = reportDailyBars,
          reportCategorySlices = reportCategorySlices,
          reportBudgetComparisons = reportBudgetComparisons,
          monthCategorySpendMap = monthCategorySpendMap,
          totalAllocatedCategoryBudgetsCents = categoryBudgets.values.sum(),
          isLoading = false,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = LedgerlyUiState(),
      )

  fun shiftMonth(delta: Int) {
    val nextMonth = DateUtils.shiftMonth(activeMonthKey.value, delta)
    activeMonthKey.value = nextMonth
    val today = DateUtils.todayDateKey()
    selectedDateKey.value =
      if (DateUtils.monthKeyOf(today) == nextMonth) today else "$nextMonth-01"
  }

  fun selectDate(dateKey: String) {
    selectedDateKey.value = dateKey
    activeMonthKey.value = DateUtils.monthKeyOf(dateKey)
    dailyFilterMode.value = DailyFilterMode.SELECTED_DAY
  }

  fun setDailyFilterMode(mode: DailyFilterMode) {
    dailyFilterMode.value = mode
  }

  fun updateSearchQuery(query: String) {
    searchQuery.value = query
  }

  fun setReportPeriod(period: ReportPeriod) {
    reportPeriod.value = period
  }

  fun saveExpense(
    id: Long = 0L,
    title: String,
    amountCents: Long,
    category: ExpenseCategory,
    paymentMethod: PaymentMethod,
    dateKey: String,
    note: String,
    createdAtMillis: Long = System.currentTimeMillis(),
  ) {
    viewModelScope.launch {
      repository.saveExpense(
        id = id,
        title = title,
        amountCents = amountCents,
        category = category,
        paymentMethod = paymentMethod,
        dateKey = dateKey,
        note = note,
        createdAtMillis = createdAtMillis,
      )
    }
  }

  fun deleteExpense(expense: ExpenseEntity) {
    viewModelScope.launch {
      repository.deleteExpense(expense.id)
      _events.emit(UiEvent.ExpenseDeleted(expense))
    }
  }

  fun restoreExpense(expense: ExpenseEntity) {
    viewModelScope.launch { repository.restoreExpense(expense) }
  }

  fun updateMonthlyCap(amountCents: Long) {
    viewModelScope.launch { repository.setMonthlyCap(amountCents) }
  }

  fun updateCategoryBudget(category: ExpenseCategory, amountCents: Long?) {
    viewModelScope.launch { repository.setCategoryBudget(category, amountCents) }
  }

  companion object {
    val Factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY])
        val db = LedgerlyDatabase.getInstance(app)
        LedgerlyViewModel(LedgerlyRepository(db.expenseDao(), db.budgetDao()))
      }
    }
  }
}

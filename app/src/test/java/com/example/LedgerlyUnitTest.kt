package com.example

import com.example.data.BudgetDao
import com.example.data.CategoryBudgetEntity
import com.example.data.ExpenseDao
import com.example.data.ExpenseEntity
import com.example.data.LedgerlyRepository
import com.example.data.MonthlyCapEntity
import com.example.model.DateUtils
import com.example.model.ExpenseCategory
import com.example.model.PaymentMethod
import com.example.ui.LedgerlyViewModel
import com.example.ui.ReportPeriod
import com.example.ui.components.filterAmountInput
import com.example.ui.components.parseDollarsToCents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LedgerlyUnitTest {
  private val testDispatcher = StandardTestDispatcher()

  @Before
  fun setup() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun `amount input filter and parser handle decimals cleanly`() {
    assertEquals("12.34", filterAmountInput("12.3456"))
    assertEquals("99.5", filterAmountInput("$99.5a"))
    assertEquals(1234L, parseDollarsToCents("12.34"))
    assertEquals(5000L, parseDollarsToCents("50"))
    assertNull(parseDollarsToCents("0.00"))
    assertNull(parseDollarsToCents(""))
  }

  @Test
  fun `date utils calculates month bounds and shifts accurately`() {
    assertEquals("2026-02", DateUtils.monthKeyOf("2026-02-14"))
    assertEquals(28, DateUtils.daysInMonth("2026-02"))
    assertEquals(29, DateUtils.daysInMonth("2024-02"))
    assertEquals("2026-03-01", DateUtils.shiftDay("2026-02-28", 1))
    assertEquals("2026-01", DateUtils.shiftMonth("2026-02", -1))
    assertEquals("$24.50", DateUtils.formatCurrency(2450L))
  }

  @Test
  fun `viewModel aggregates daily expenses, category slices, and budget variance`() = runTest {
    val fakeExpenseDao = FakeExpenseDao()
    val fakeBudgetDao = FakeBudgetDao()
    val repo = LedgerlyRepository(fakeExpenseDao, fakeBudgetDao)
    val viewModel = LedgerlyViewModel(repo)

    val collectJob = launch { viewModel.uiState.collect {} }
    val today = DateUtils.todayDateKey()
    val yesterday = DateUtils.shiftDay(today, -1)

    viewModel.updateMonthlyCap(150_000L)
    viewModel.updateCategoryBudget(ExpenseCategory.FOOD, 30_000L)
    viewModel.saveExpense(
      title = "Lunch",
      amountCents = 1500L,
      category = ExpenseCategory.FOOD,
      paymentMethod = PaymentMethod.CARD,
      dateKey = today,
      note = "Salad",
    )
    viewModel.saveExpense(
      title = "Transit",
      amountCents = 325L,
      category = ExpenseCategory.TRANSPORT,
      paymentMethod = PaymentMethod.CARD,
      dateKey = yesterday,
      note = "",
    )
    viewModel.setReportPeriod(ReportPeriod.SEVEN_DAYS)
    advanceUntilIdle()

    val state = viewModel.uiState.first { !it.isLoading && it.reportTotalCents == 1825L }
    assertEquals(1500L, state.todaySpentCents)
    assertEquals(150_000L, state.monthlyCapCents)
    assertEquals(2, state.reportCategorySlices.size)
    assertEquals(ExpenseCategory.FOOD, state.reportCategorySlices.first().category)
    assertEquals(today, state.reportPeakDay?.dateKey)
    assertEquals(30_000L, state.categoryBudgets[ExpenseCategory.FOOD])

    collectJob.cancel()
  }

  private class FakeExpenseDao : ExpenseDao {
    private val items = MutableStateFlow<List<ExpenseEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAllExpenses(): Flow<List<ExpenseEntity>> = items

    override fun observeExpensesForMonth(monthKey: String): Flow<List<ExpenseEntity>> =
      items.map { list -> list.filter { it.monthKey == monthKey } }

    override suspend fun insertExpense(expense: ExpenseEntity): Long {
      val assignedId = if (expense.id == 0L) nextId++ else expense.id
      val saved = expense.copy(id = assignedId)
      items.value =
        (items.value.filterNot { it.id == assignedId } + saved).sortedByDescending { it.dateKey }
      return assignedId
    }

    override suspend fun updateExpense(expense: ExpenseEntity) {
      items.value =
        items.value.map { if (it.id == expense.id) expense else it }.sortedByDescending { it.dateKey }
    }

    override suspend fun deleteExpenseById(id: Long) {
      items.value = items.value.filterNot { it.id == id }
    }
  }

  private class FakeBudgetDao : BudgetDao {
    private val catBudgets = MutableStateFlow<List<CategoryBudgetEntity>>(emptyList())
    private val cap = MutableStateFlow<MonthlyCapEntity?>(null)

    override fun observeCategoryBudgets(): Flow<List<CategoryBudgetEntity>> = catBudgets

    override suspend fun upsertCategoryBudget(budget: CategoryBudgetEntity) {
      catBudgets.value = catBudgets.value.filterNot { it.categoryName == budget.categoryName } + budget
    }

    override suspend fun deleteCategoryBudget(categoryName: String) {
      catBudgets.value = catBudgets.value.filterNot { it.categoryName == categoryName }
    }

    override fun observeMonthlyCap(): Flow<MonthlyCapEntity?> = cap

    override suspend fun upsertMonthlyCap(cap: MonthlyCapEntity) {
      this.cap.value = cap
    }
  }
}

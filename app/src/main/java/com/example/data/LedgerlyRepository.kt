package com.example.data

import com.example.model.DateUtils
import com.example.model.ExpenseCategory
import com.example.model.PaymentMethod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LedgerlyRepository(
  private val expenseDao: ExpenseDao,
  private val budgetDao: BudgetDao,
) {
  val allExpenses: Flow<List<ExpenseEntity>> = expenseDao.observeAllExpenses()

  val categoryBudgets: Flow<Map<ExpenseCategory, Long>> =
    budgetDao.observeCategoryBudgets().map { rows ->
      rows.associate { ExpenseCategory.fromName(it.categoryName) to it.monthlyLimitCents }
    }

  val monthlyCapCents: Flow<Long> =
    budgetDao.observeMonthlyCap().map { it?.monthlyLimitCents ?: DEFAULT_MONTHLY_CAP_CENTS }

  suspend fun saveExpense(
    id: Long = 0L,
    title: String,
    amountCents: Long,
    category: ExpenseCategory,
    paymentMethod: PaymentMethod,
    dateKey: String,
    note: String,
    createdAtMillis: Long = System.currentTimeMillis(),
  ) {
    val cleanTitle = title.trim()
    val cleanNote = note.trim()
    require(cleanTitle.isNotEmpty()) { "Title cannot be empty" }
    require(amountCents > 0L) { "Amount must be positive" }
    val entity =
      ExpenseEntity(
        id = id,
        title = cleanTitle,
        amountCents = amountCents,
        categoryName = category.name,
        paymentMethodName = paymentMethod.name,
        dateKey = dateKey,
        monthKey = DateUtils.monthKeyOf(dateKey),
        note = cleanNote,
        createdAtMillis = createdAtMillis,
      )
    if (id == 0L) {
      expenseDao.insertExpense(entity)
    } else {
      expenseDao.updateExpense(entity)
    }
  }

  suspend fun restoreExpense(expense: ExpenseEntity) {
    expenseDao.insertExpense(expense)
  }

  suspend fun deleteExpense(id: Long) {
    expenseDao.deleteExpenseById(id)
  }

  suspend fun setMonthlyCap(amountCents: Long) {
    require(amountCents > 0L) { "Monthly cap must be positive" }
    budgetDao.upsertMonthlyCap(MonthlyCapEntity(id = 1, monthlyLimitCents = amountCents))
  }

  suspend fun setCategoryBudget(category: ExpenseCategory, amountCents: Long?) {
    if (amountCents == null || amountCents <= 0L) {
      budgetDao.deleteCategoryBudget(category.name)
    } else {
      budgetDao.upsertCategoryBudget(
        CategoryBudgetEntity(categoryName = category.name, monthlyLimitCents = amountCents)
      )
    }
  }

  companion object {
    const val DEFAULT_MONTHLY_CAP_CENTS = 200_000L // $2,000.00 default monthly pace baseline
  }
}

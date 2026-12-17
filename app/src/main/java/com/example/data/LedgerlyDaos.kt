package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
  @Query("SELECT * FROM expenses ORDER BY dateKey DESC, createdAtMillis DESC")
  fun observeAllExpenses(): Flow<List<ExpenseEntity>>

  @Query("SELECT * FROM expenses WHERE monthKey = :monthKey ORDER BY dateKey DESC, createdAtMillis DESC")
  fun observeExpensesForMonth(monthKey: String): Flow<List<ExpenseEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertExpense(expense: ExpenseEntity): Long

  @Update
  suspend fun updateExpense(expense: ExpenseEntity)

  @Query("DELETE FROM expenses WHERE id = :id")
  suspend fun deleteExpenseById(id: Long)
}

@Dao
interface BudgetDao {
  @Query("SELECT * FROM category_budgets")
  fun observeCategoryBudgets(): Flow<List<CategoryBudgetEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCategoryBudget(budget: CategoryBudgetEntity)

  @Query("DELETE FROM category_budgets WHERE categoryName = :categoryName")
  suspend fun deleteCategoryBudget(categoryName: String)

  @Query("SELECT * FROM monthly_cap WHERE id = 1")
  fun observeMonthlyCap(): Flow<MonthlyCapEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMonthlyCap(cap: MonthlyCapEntity)
}

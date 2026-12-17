package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.ExpenseCategory
import com.example.model.PaymentMethod

@Entity(tableName = "expenses")
data class ExpenseEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val amountCents: Long,
  val categoryName: String,
  val paymentMethodName: String,
  val dateKey: String,
  val monthKey: String,
  val note: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  val category: ExpenseCategory
    get() = ExpenseCategory.fromName(categoryName)

  val paymentMethod: PaymentMethod
    get() = PaymentMethod.fromName(paymentMethodName)
}

@Entity(tableName = "category_budgets")
data class CategoryBudgetEntity(
  @PrimaryKey val categoryName: String,
  val monthlyLimitCents: Long,
)

@Entity(tableName = "monthly_cap")
data class MonthlyCapEntity(
  @PrimaryKey val id: Int = 1,
  val monthlyLimitCents: Long,
)

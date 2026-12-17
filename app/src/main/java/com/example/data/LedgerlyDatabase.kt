package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [ExpenseEntity::class, CategoryBudgetEntity::class, MonthlyCapEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class LedgerlyDatabase : RoomDatabase() {
  abstract fun expenseDao(): ExpenseDao

  abstract fun budgetDao(): BudgetDao

  companion object {
    @Volatile private var instance: LedgerlyDatabase? = null

    fun getInstance(context: Context): LedgerlyDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                LedgerlyDatabase::class.java,
                "ledgerly.db",
              )
              .build()
              .also { instance = it }
        }
  }
}

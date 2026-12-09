package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        BillEntity::class,
        BudgetEntity::class,
        GoalEntity::class,
        GoalContributionEntity::class,
        DebtEntity::class,
        DebtPaymentEntity::class,
        InvestmentEntity::class,
        InvestmentLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class LedgerlyDatabase : RoomDatabase() {
    abstract fun dao(): LedgerlyDao

    companion object {
        @Volatile
        private var INSTANCE: LedgerlyDatabase? = null

        fun getInstance(context: Context): LedgerlyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LedgerlyDatabase::class.java,
                    "ledgerly_finance.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

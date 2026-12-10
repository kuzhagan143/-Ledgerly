package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    version = 3,
    exportSchema = false
)
abstract class LedgerlyDatabase : RoomDatabase() {
    abstract fun dao(): LedgerlyDao

    companion object {
        @Volatile
        private var INSTANCE: LedgerlyDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_categories_type_name` ON `categories` (`type`, `name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_transactions_date_created` ON `transactions` (`dateMillis`, `createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_transactions_category_id` ON `transactions` (`categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_transactions_account_id` ON `transactions` (`accountId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_transactions_to_account_id` ON `transactions` (`toAccountId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_bills_due_date` ON `bills` (`dueDateMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_budgets_month_key` ON `budgets` (`monthKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_budgets_category_id` ON `budgets` (`categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_goal_contributions_goal_id` ON `goal_contributions` (`goalId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_debt_payments_debt_id` ON `debt_payments` (`debtId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_investment_logs_investment_id` ON `investment_logs` (`investmentId`)")
            }
        }

        fun getInstance(context: Context): LedgerlyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LedgerlyDatabase::class.java,
                    "ledgerly_finance.db"
                ).addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

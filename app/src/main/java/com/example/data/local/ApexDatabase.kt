package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        RewardPlanEntity::class,
        UserPlanSubscriptionEntity::class,
        DepositRequestEntity::class,
        WithdrawalRequestEntity::class,
        LedgerTransactionEntity::class,
        ReferralRecordEntity::class,
        AppConfigEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ApexDatabase : RoomDatabase() {
    abstract fun apexDao(): ApexDao

    companion object {
        @Volatile
        private var INSTANCE: ApexDatabase? = null

        fun getInstance(context: Context): ApexDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): ApexDatabase {
            return Room.databaseBuilder(
                appContext,
                ApexDatabase::class.java,
                "apexvault_finance.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedInitialPlansAndConfig(getInstance(appContext).apexDao())
                        }
                    }
                })
                .build()
        }

        suspend fun seedInitialPlansAndConfig(dao: ApexDao) {
            val defaultTerms = "8% eligible purchase reward applies upon verified plan activation and qualifying cycle completion. Not a guaranteed investment return or deposit interest."
            val plans = listOf(
                RewardPlanEntity(
                    id = "plan_350",
                    title = "Starter",
                    pricePaise = 35_000L,
                    rewardRatePercent = 8.0,
                    cycleDays = 14,
                    description = "Entry purchase reward tier with verified cycle tracking.",
                    termsSummary = defaultTerms,
                    isActive = true,
                    sortOrder = 1
                ),
                RewardPlanEntity(
                    id = "plan_520",
                    title = "Bronze",
                    pricePaise = 52_000L,
                    rewardRatePercent = 8.0,
                    cycleDays = 18,
                    description = "Flexible everyday reward tier for active members.",
                    termsSummary = defaultTerms,
                    isActive = true,
                    sortOrder = 2
                ),
                RewardPlanEntity(
                    id = "plan_1000",
                    title = "Silver",
                    pricePaise = 100_000L,
                    rewardRatePercent = 8.0,
                    cycleDays = 21,
                    description = "Balanced mid-tier reward card with priority verification.",
                    termsSummary = defaultTerms,
                    isActive = true,
                    sortOrder = 3
                ),
                RewardPlanEntity(
                    id = "plan_1350",
                    title = "Gold",
                    pricePaise = 135_000L,
                    rewardRatePercent = 8.0,
                    cycleDays = 25,
                    description = "Enhanced purchase rebate tier for regular contributors.",
                    termsSummary = defaultTerms,
                    isActive = true,
                    sortOrder = 4
                ),
                RewardPlanEntity(
                    id = "plan_1600",
                    title = "Platinum",
                    pricePaise = 160_000L,
                    rewardRatePercent = 8.0,
                    cycleDays = 28,
                    description = "High-value reward tier with dedicated ledger audit trail.",
                    termsSummary = defaultTerms,
                    isActive = true,
                    sortOrder = 5
                ),
                RewardPlanEntity(
                    id = "plan_2000",
                    title = "Diamond",
                    pricePaise = 200_000L,
                    rewardRatePercent = 8.0,
                    cycleDays = 30,
                    description = "Premium member tier for qualifying partner purchases.",
                    termsSummary = defaultTerms,
                    isActive = true,
                    sortOrder = 6
                ),
                RewardPlanEntity(
                    id = "plan_2600",
                    title = "Sovereign",
                    pricePaise = 260_000L,
                    rewardRatePercent = 8.0,
                    cycleDays = 30,
                    description = "Flagship ₹2,600 tier with full 8% eligible purchase reward.",
                    termsSummary = defaultTerms,
                    isActive = true,
                    sortOrder = 7
                )
            )
            dao.insertPlansIgnore(plans)
            if (dao.getAppConfig() == null) {
                dao.upsertAppConfig(AppConfigEntity())
            }
        }
    }
}

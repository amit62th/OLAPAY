package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object UserRole {
    const val USER = "USER"
    const val OWNER_ADMIN = "OWNER_ADMIN"
}

object UserStatus {
    const val ACTIVE = "ACTIVE"
    const val SUSPENDED = "SUSPENDED"
}

object DepositStatus {
    const val PENDING_VERIFICATION = "PENDING_VERIFICATION"
    const val VERIFIED = "VERIFIED"
    const val REJECTED = "REJECTED"
}

object WithdrawalStatus {
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
}

object PlanSubscriptionStatus {
    const val ACTIVE = "ACTIVE"
    const val REWARD_CREDITED = "REWARD_CREDITED"
    const val CANCELLED = "CANCELLED"
}

object ReferralStatus {
    const val REGISTERED = "REGISTERED"
    const val QUALIFIED = "QUALIFIED"
}

object TransactionType {
    const val DEPOSIT_VERIFIED = "DEPOSIT_VERIFIED"
    const val WITHDRAWAL_REQUEST = "WITHDRAWAL_REQUEST"
    const val WITHDRAWAL_APPROVED = "WITHDRAWAL_APPROVED"
    const val WITHDRAWAL_REJECTED = "WITHDRAWAL_REJECTED"
    const val PLAN_PURCHASE = "PLAN_PURCHASE"
    const val PURCHASE_REWARD = "PURCHASE_REWARD"
    const val REFERRAL_REWARD = "REFERRAL_REWARD"
}

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["email"], unique = true),
        Index(value = ["referralCode"], unique = true)
    ]
)
data class UserEntity(
    @PrimaryKey val uid: String,
    val fullName: String,
    val email: String,
    val passwordHash: String,
    val passwordSalt: String,
    val role: String = UserRole.USER,
    val status: String = UserStatus.ACTIVE,
    val referralCode: String,
    val referredByUid: String? = null,
    val referredByCode: String? = null,
    val totalBalancePaise: Long = 0L,
    val availableBalancePaise: Long = 0L,
    val pendingBalancePaise: Long = 0L,
    val totalRewardsEarnedPaise: Long = 0L,
    val encryptedSavedUpiId: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "reward_plans")
data class RewardPlanEntity(
    @PrimaryKey val id: String,
    val title: String,
    val pricePaise: Long,
    val rewardRatePercent: Double = 8.0,
    val cycleDays: Int = 30,
    val description: String,
    val termsSummary: String,
    val isActive: Boolean = true,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "user_plan_subscriptions",
    indices = [Index(value = ["userId"])]
)
data class UserPlanSubscriptionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val planId: String,
    val planTitle: String,
    val principalPaise: Long,
    val eligibleRewardPaise: Long,
    val status: String = PlanSubscriptionStatus.ACTIVE,
    val activatedAtMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null
)

@Entity(
    tableName = "deposit_requests",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["utrHash"], unique = true)
    ]
)
data class DepositRequestEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val userEmail: String,
    val userName: String,
    val amountPaise: Long,
    val encryptedUtrRef: String,
    val utrHash: String,
    val maskedUtrRef: String,
    val status: String = DepositStatus.PENDING_VERIFICATION,
    val gatewayResponseMessage: String = "",
    val adminNote: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val reviewedAtMillis: Long? = null
)

@Entity(
    tableName = "withdrawal_requests",
    indices = [Index(value = ["userId"])]
)
data class WithdrawalRequestEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val userEmail: String,
    val userName: String,
    val amountPaise: Long,
    val encryptedUpiId: String,
    val maskedUpiId: String,
    val status: String = WithdrawalStatus.PENDING,
    val payoutRef: String = "",
    val adminNote: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val reviewedAtMillis: Long? = null
)

@Entity(
    tableName = "ledger_transactions",
    indices = [Index(value = ["userId"])]
)
data class LedgerTransactionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String,
    val title: String,
    val amountPaise: Long,
    val isCredit: Boolean,
    val referenceId: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "referral_records",
    indices = [
        Index(value = ["referrerUserId"]),
        Index(value = ["referredUserId"], unique = true)
    ]
)
data class ReferralRecordEntity(
    @PrimaryKey val id: String,
    val referrerUserId: String,
    val referredUserId: String,
    val referredUserName: String,
    val status: String = ReferralStatus.REGISTERED,
    val rewardPaise: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val qualifiedAtMillis: Long? = null
)

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey val id: String = "singleton",
    val merchantUpiId: String = "",
    val merchantName: String = "AMIT KUMAR • PAYOLA",
    val customQrImagePath: String? = null,
    val telegramHandle: String = "@Datasalingapp",
    val supportHours: String = "Mon–Sat, 9:00 AM – 8:00 PM IST",
    val supportNotice: String = "Need payment or reward assistance? Reach our official Telegram desk @Datasalingapp.",
    val gatewayVerifyUrl: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

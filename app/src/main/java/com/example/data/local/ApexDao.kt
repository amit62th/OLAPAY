package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToLong

@Dao
interface ApexDao {

    // --- User Queries ---
    @Query("SELECT * FROM users WHERE uid = :uid LIMIT 1")
    fun observeUser(uid: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE uid = :uid LIMIT 1")
    suspend fun getUserById(uid: String): UserEntity?

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE referralCode = :code LIMIT 1")
    suspend fun getUserByReferralCode(code: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users WHERE role = :role")
    fun observeRoleCount(role: String = UserRole.OWNER_ADMIN): Flow<Int>

    @Query("SELECT COUNT(*) FROM users WHERE role = :role")
    suspend fun countUsersByRole(role: String = UserRole.OWNER_ADMIN): Int

    @Query("SELECT * FROM users ORDER BY createdAtMillis DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET status = :status WHERE uid = :uid")
    suspend fun updateUserStatus(uid: String, status: String)

    // --- App Config ---
    @Query("SELECT * FROM app_config WHERE id = 'singleton' LIMIT 1")
    fun observeAppConfig(): Flow<AppConfigEntity?>

    @Query("SELECT * FROM app_config WHERE id = 'singleton' LIMIT 1")
    suspend fun getAppConfig(): AppConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppConfig(config: AppConfigEntity)

    // --- Reward Plans ---
    @Query("SELECT * FROM reward_plans WHERE isActive = 1 ORDER BY sortOrder ASC, pricePaise ASC")
    fun observeActivePlans(): Flow<List<RewardPlanEntity>>

    @Query("SELECT * FROM reward_plans ORDER BY sortOrder ASC, pricePaise ASC")
    fun observeAllPlans(): Flow<List<RewardPlanEntity>>

    @Query("SELECT * FROM reward_plans WHERE id = :planId LIMIT 1")
    suspend fun getPlanById(planId: String): RewardPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlan(plan: RewardPlanEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlansIgnore(plans: List<RewardPlanEntity>)

    // --- Plan Subscriptions ---
    @Query("SELECT * FROM user_plan_subscriptions WHERE userId = :userId ORDER BY activatedAtMillis DESC")
    fun observeUserSubscriptions(userId: String): Flow<List<UserPlanSubscriptionEntity>>

    @Query("SELECT * FROM user_plan_subscriptions ORDER BY activatedAtMillis DESC")
    fun observeAllSubscriptions(): Flow<List<UserPlanSubscriptionEntity>>

    @Query("SELECT * FROM user_plan_subscriptions WHERE id = :subId LIMIT 1")
    suspend fun getSubscriptionById(subId: String): UserPlanSubscriptionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSubscription(sub: UserPlanSubscriptionEntity)

    @Update
    suspend fun updateSubscription(sub: UserPlanSubscriptionEntity)

    // --- Deposits ---
    @Query("SELECT * FROM deposit_requests WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeUserDeposits(userId: String): Flow<List<DepositRequestEntity>>

    @Query("SELECT * FROM deposit_requests ORDER BY createdAtMillis DESC")
    fun observeAllDeposits(): Flow<List<DepositRequestEntity>>

    @Query("SELECT * FROM deposit_requests WHERE id = :depositId LIMIT 1")
    suspend fun getDepositById(depositId: String): DepositRequestEntity?

    @Query("SELECT COUNT(*) FROM deposit_requests WHERE utrHash = :utrHash")
    suspend fun countDepositsWithUtrHash(utrHash: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDeposit(deposit: DepositRequestEntity)

    @Update
    suspend fun updateDeposit(deposit: DepositRequestEntity)

    // --- Withdrawals ---
    @Query("SELECT * FROM withdrawal_requests WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeUserWithdrawals(userId: String): Flow<List<WithdrawalRequestEntity>>

    @Query("SELECT * FROM withdrawal_requests ORDER BY createdAtMillis DESC")
    fun observeAllWithdrawals(): Flow<List<WithdrawalRequestEntity>>

    @Query("SELECT * FROM withdrawal_requests WHERE id = :withdrawalId LIMIT 1")
    suspend fun getWithdrawalById(withdrawalId: String): WithdrawalRequestEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWithdrawal(withdrawal: WithdrawalRequestEntity)

    @Update
    suspend fun updateWithdrawal(withdrawal: WithdrawalRequestEntity)

    // --- Ledger ---
    @Query("SELECT * FROM ledger_transactions WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeUserLedger(userId: String): Flow<List<LedgerTransactionEntity>>

    @Query("SELECT * FROM ledger_transactions ORDER BY createdAtMillis DESC")
    fun observeAllLedger(): Flow<List<LedgerTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLedger(entry: LedgerTransactionEntity)

    // --- Referrals ---
    @Query("SELECT * FROM referral_records WHERE referrerUserId = :userId ORDER BY createdAtMillis DESC")
    fun observeUserReferrals(userId: String): Flow<List<ReferralRecordEntity>>

    @Query("SELECT * FROM referral_records WHERE referredUserId = :referredUid LIMIT 1")
    suspend fun getReferralByReferredUid(referredUid: String): ReferralRecordEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReferral(record: ReferralRecordEntity)

    @Update
    suspend fun updateReferral(record: ReferralRecordEntity)

    // --- Atomic Financial Transactions ---

    @Transaction
    suspend fun registerUserWithOptionalReferral(newUser: UserEntity, referrerUid: String?) {
        insertUser(newUser)
        if (referrerUid != null && referrerUid != newUser.uid) {
            insertReferral(
                ReferralRecordEntity(
                    id = UUID.randomUUID().toString(),
                    referrerUserId = referrerUid,
                    referredUserId = newUser.uid,
                    referredUserName = newUser.fullName,
                    status = ReferralStatus.REGISTERED,
                    rewardPaise = 0L,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    @Transaction
    suspend fun submitPendingDeposit(deposit: DepositRequestEntity) {
        val user = getUserById(deposit.userId)
            ?: throw IllegalStateException("Account not found")
        if (user.status != UserStatus.ACTIVE) {
            throw IllegalStateException("Account is suspended")
        }
        if (countDepositsWithUtrHash(deposit.utrHash) > 0) {
            throw IllegalArgumentException("This payment reference / UTR has already been submitted.")
        }
        insertDeposit(deposit)
        updateUser(
            user.copy(
                pendingBalancePaise = user.pendingBalancePaise + deposit.amountPaise
            )
        )
    }

    @Transaction
    suspend fun verifyAndCreditDeposit(depositId: String, adminNote: String, gatewayMessage: String?) {
        val deposit = getDepositById(depositId)
            ?: throw IllegalStateException("Deposit record not found")
        if (deposit.status != DepositStatus.PENDING_VERIFICATION) {
            throw IllegalStateException("Deposit has already been reviewed (${deposit.status})")
        }
        val user = getUserById(deposit.userId)
            ?: throw IllegalStateException("User account not found")
        val now = System.currentTimeMillis()
        updateDeposit(
            deposit.copy(
                status = DepositStatus.VERIFIED,
                adminNote = adminNote,
                gatewayResponseMessage = gatewayMessage ?: deposit.gatewayResponseMessage,
                reviewedAtMillis = now
            )
        )
        updateUser(
            user.copy(
                pendingBalancePaise = max(0L, user.pendingBalancePaise - deposit.amountPaise),
                availableBalancePaise = user.availableBalancePaise + deposit.amountPaise,
                totalBalancePaise = user.totalBalancePaise + deposit.amountPaise
            )
        )
        insertLedger(
            LedgerTransactionEntity(
                id = UUID.randomUUID().toString(),
                userId = user.uid,
                type = TransactionType.DEPOSIT_VERIFIED,
                title = "Verified UPI Deposit (${deposit.maskedUtrRef})",
                amountPaise = deposit.amountPaise,
                isCredit = true,
                referenceId = deposit.id,
                createdAtMillis = now
            )
        )
    }

    @Transaction
    suspend fun rejectDeposit(depositId: String, reason: String) {
        val deposit = getDepositById(depositId)
            ?: throw IllegalStateException("Deposit record not found")
        if (deposit.status != DepositStatus.PENDING_VERIFICATION) {
            throw IllegalStateException("Deposit has already been reviewed (${deposit.status})")
        }
        val user = getUserById(deposit.userId)
            ?: throw IllegalStateException("User account not found")
        val now = System.currentTimeMillis()
        updateDeposit(
            deposit.copy(
                status = DepositStatus.REJECTED,
                adminNote = reason.ifBlank { "Payment reference could not be verified." },
                reviewedAtMillis = now
            )
        )
        updateUser(
            user.copy(
                pendingBalancePaise = max(0L, user.pendingBalancePaise - deposit.amountPaise)
            )
        )
    }

    @Transaction
    suspend fun submitWithdrawalRequest(withdrawal: WithdrawalRequestEntity, encryptedUpiToSave: String) {
        val user = getUserById(withdrawal.userId)
            ?: throw IllegalStateException("Account not found")
        if (user.status != UserStatus.ACTIVE) {
            throw IllegalStateException("Account is suspended")
        }
        if (withdrawal.amountPaise <= 0L || user.availableBalancePaise < withdrawal.amountPaise) {
            throw IllegalArgumentException("Insufficient available balance for withdrawal.")
        }
        val now = System.currentTimeMillis()
        insertWithdrawal(withdrawal)
        updateUser(
            user.copy(
                availableBalancePaise = user.availableBalancePaise - withdrawal.amountPaise,
                pendingBalancePaise = user.pendingBalancePaise + withdrawal.amountPaise,
                encryptedSavedUpiId = encryptedUpiToSave
            )
        )
        insertLedger(
            LedgerTransactionEntity(
                id = UUID.randomUUID().toString(),
                userId = user.uid,
                type = TransactionType.WITHDRAWAL_REQUEST,
                title = "Withdrawal Requested (${withdrawal.maskedUpiId})",
                amountPaise = withdrawal.amountPaise,
                isCredit = false,
                referenceId = withdrawal.id,
                createdAtMillis = now
            )
        )
    }

    @Transaction
    suspend fun approveWithdrawal(withdrawalId: String, payoutRef: String, adminNote: String) {
        val w = getWithdrawalById(withdrawalId)
            ?: throw IllegalStateException("Withdrawal request not found")
        if (w.status != WithdrawalStatus.PENDING) {
            throw IllegalStateException("Withdrawal already reviewed (${w.status})")
        }
        val user = getUserById(w.userId)
            ?: throw IllegalStateException("User account not found")
        val now = System.currentTimeMillis()
        updateWithdrawal(
            w.copy(
                status = WithdrawalStatus.APPROVED,
                payoutRef = payoutRef,
                adminNote = adminNote,
                reviewedAtMillis = now
            )
        )
        updateUser(
            user.copy(
                pendingBalancePaise = max(0L, user.pendingBalancePaise - w.amountPaise),
                totalBalancePaise = max(0L, user.totalBalancePaise - w.amountPaise)
            )
        )
        insertLedger(
            LedgerTransactionEntity(
                id = UUID.randomUUID().toString(),
                userId = user.uid,
                type = TransactionType.WITHDRAWAL_APPROVED,
                title = "Withdrawal Approved (${w.maskedUpiId})",
                amountPaise = w.amountPaise,
                isCredit = false,
                referenceId = w.id,
                createdAtMillis = now
            )
        )
    }

    @Transaction
    suspend fun rejectWithdrawal(withdrawalId: String, reason: String) {
        val w = getWithdrawalById(withdrawalId)
            ?: throw IllegalStateException("Withdrawal request not found")
        if (w.status != WithdrawalStatus.PENDING) {
            throw IllegalStateException("Withdrawal already reviewed (${w.status})")
        }
        val user = getUserById(w.userId)
            ?: throw IllegalStateException("User account not found")
        val now = System.currentTimeMillis()
        updateWithdrawal(
            w.copy(
                status = WithdrawalStatus.REJECTED,
                adminNote = reason.ifBlank { "Withdrawal declined during review." },
                reviewedAtMillis = now
            )
        )
        updateUser(
            user.copy(
                pendingBalancePaise = max(0L, user.pendingBalancePaise - w.amountPaise),
                availableBalancePaise = user.availableBalancePaise + w.amountPaise
            )
        )
        insertLedger(
            LedgerTransactionEntity(
                id = UUID.randomUUID().toString(),
                userId = user.uid,
                type = TransactionType.WITHDRAWAL_REJECTED,
                title = "Withdrawal Refunded (${w.maskedUpiId})",
                amountPaise = w.amountPaise,
                isCredit = true,
                referenceId = w.id,
                createdAtMillis = now
            )
        )
    }

    @Transaction
    suspend fun activateRewardPlan(userId: String, planId: String) {
        val user = getUserById(userId)
            ?: throw IllegalStateException("Account not found")
        if (user.status != UserStatus.ACTIVE) {
            throw IllegalStateException("Account is suspended")
        }
        val plan = getPlanById(planId)
            ?: throw IllegalStateException("Reward plan not found")
        if (!plan.isActive) {
            throw IllegalStateException("This reward plan is currently inactive")
        }
        if (user.availableBalancePaise < plan.pricePaise) {
            throw IllegalArgumentException("Insufficient verified available balance. Please deposit and verify funds first.")
        }
        val eligibleRewardPaise = (plan.pricePaise * (plan.rewardRatePercent / 100.0)).roundToLong()
        val now = System.currentTimeMillis()
        val subId = UUID.randomUUID().toString()
        updateUser(
            user.copy(
                availableBalancePaise = user.availableBalancePaise - plan.pricePaise
            )
        )
        insertSubscription(
            UserPlanSubscriptionEntity(
                id = subId,
                userId = user.uid,
                planId = plan.id,
                planTitle = plan.title,
                principalPaise = plan.pricePaise,
                eligibleRewardPaise = eligibleRewardPaise,
                status = PlanSubscriptionStatus.ACTIVE,
                activatedAtMillis = now
            )
        )
        insertLedger(
            LedgerTransactionEntity(
                id = UUID.randomUUID().toString(),
                userId = user.uid,
                type = TransactionType.PLAN_PURCHASE,
                title = "Activated ${plan.title} Plan",
                amountPaise = plan.pricePaise,
                isCredit = false,
                referenceId = subId,
                createdAtMillis = now
            )
        )
    }

    @Transaction
    suspend fun creditEligiblePlanReward(subscriptionId: String) {
        val sub = getSubscriptionById(subscriptionId)
            ?: throw IllegalStateException("Subscription not found")
        if (sub.status != PlanSubscriptionStatus.ACTIVE) {
            throw IllegalStateException("Subscription already settled")
        }
        val user = getUserById(sub.userId)
            ?: throw IllegalStateException("User not found")
        val now = System.currentTimeMillis()
        updateSubscription(
            sub.copy(
                status = PlanSubscriptionStatus.REWARD_CREDITED,
                completedAtMillis = now
            )
        )
        updateUser(
            user.copy(
                availableBalancePaise = user.availableBalancePaise + sub.principalPaise + sub.eligibleRewardPaise,
                totalBalancePaise = user.totalBalancePaise + sub.eligibleRewardPaise,
                totalRewardsEarnedPaise = user.totalRewardsEarnedPaise + sub.eligibleRewardPaise
            )
        )
        insertLedger(
            LedgerTransactionEntity(
                id = UUID.randomUUID().toString(),
                userId = user.uid,
                type = TransactionType.PURCHASE_REWARD,
                title = "8% Eligible Purchase Reward (${sub.planTitle})",
                amountPaise = sub.eligibleRewardPaise,
                isCredit = true,
                referenceId = sub.id,
                createdAtMillis = now
            )
        )

        // Qualify first-time referral reward (2% of qualifying plan value) if user was referred
        val referral = getReferralByReferredUid(user.uid)
        if (referral != null && referral.status == ReferralStatus.REGISTERED) {
            val referrer = getUserById(referral.referrerUserId)
            if (referrer != null && referrer.status == UserStatus.ACTIVE) {
                val referralBonusPaise = (sub.principalPaise * 0.02).roundToLong()
                updateReferral(
                    referral.copy(
                        status = ReferralStatus.QUALIFIED,
                        rewardPaise = referralBonusPaise,
                        qualifiedAtMillis = now
                    )
                )
                updateUser(
                    referrer.copy(
                        availableBalancePaise = referrer.availableBalancePaise + referralBonusPaise,
                        totalBalancePaise = referrer.totalBalancePaise + referralBonusPaise,
                        totalRewardsEarnedPaise = referrer.totalRewardsEarnedPaise + referralBonusPaise
                    )
                )
                insertLedger(
                    LedgerTransactionEntity(
                        id = UUID.randomUUID().toString(),
                        userId = referrer.uid,
                        type = TransactionType.REFERRAL_REWARD,
                        title = "Team Referral Reward (${referral.referredUserName})",
                        amountPaise = referralBonusPaise,
                        isCredit = true,
                        referenceId = referral.id,
                        createdAtMillis = now
                    )
                )
            }
        }
    }
}

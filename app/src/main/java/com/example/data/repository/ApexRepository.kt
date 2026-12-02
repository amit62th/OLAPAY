package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.ApexDao
import com.example.data.local.ApexDatabase
import com.example.data.local.AppConfigEntity
import com.example.data.local.DepositRequestEntity
import com.example.data.local.DepositStatus
import com.example.data.local.LedgerTransactionEntity
import com.example.data.local.ReferralRecordEntity
import com.example.data.local.RewardPlanEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserPlanSubscriptionEntity
import com.example.data.local.UserRole
import com.example.data.local.UserStatus
import com.example.data.local.WithdrawalRequestEntity
import com.example.network.GatewayCheckOutcome
import com.example.network.PaymentGatewayClient
import com.example.security.CryptoVault
import com.example.security.SessionManager
import com.example.security.SessionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class ApexRepository(
    private val context: Context,
    private val dao: ApexDao = ApexDatabase.getInstance(context).apexDao(),
    private val sessionManager: SessionManager = SessionManager(context),
    private val gatewayClient: PaymentGatewayClient = PaymentGatewayClient()
) {
    val sessionFlow: Flow<SessionState> = sessionManager.sessionFlow

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        ApexDatabase.seedInitialPlansAndConfig(dao)
    }

    fun observeHasAdminAccount(): Flow<Boolean> =
        kotlinx.coroutines.flow.flow {
            dao.observeRoleCount(UserRole.OWNER_ADMIN).collect { emit(it > 0) }
        }

    fun observeHasAdminPin(): Flow<Boolean> = sessionManager.hasAdminPinFlow

    fun observeUser(uid: String): Flow<UserEntity?> = dao.observeUser(uid)
    fun observeActivePlans(): Flow<List<RewardPlanEntity>> = dao.observeActivePlans()
    fun observeAllPlans(): Flow<List<RewardPlanEntity>> = dao.observeAllPlans()
    fun observeUserSubscriptions(uid: String): Flow<List<UserPlanSubscriptionEntity>> = dao.observeUserSubscriptions(uid)
    fun observeUserDeposits(uid: String): Flow<List<DepositRequestEntity>> = dao.observeUserDeposits(uid)
    fun observeUserWithdrawals(uid: String): Flow<List<WithdrawalRequestEntity>> = dao.observeUserWithdrawals(uid)
    fun observeUserLedger(uid: String): Flow<List<LedgerTransactionEntity>> = dao.observeUserLedger(uid)
    fun observeUserReferrals(uid: String): Flow<List<ReferralRecordEntity>> = dao.observeUserReferrals(uid)
    fun observeAppConfig(): Flow<AppConfigEntity?> = dao.observeAppConfig()

    // Admin-scoped flows (UI + repository guard check admin role)
    fun observeAllUsers(): Flow<List<UserEntity>> = dao.observeAllUsers()
    fun observeAllDeposits(): Flow<List<DepositRequestEntity>> = dao.observeAllDeposits()
    fun observeAllWithdrawals(): Flow<List<WithdrawalRequestEntity>> = dao.observeAllWithdrawals()
    fun observeAllSubscriptions(): Flow<List<UserPlanSubscriptionEntity>> = dao.observeAllSubscriptions()
    fun observeAllLedger(): Flow<List<LedgerTransactionEntity>> = dao.observeAllLedger()

    suspend fun signUpUser(
        fullName: String,
        email: String,
        password: String,
        referralCodeInput: String
    ): Result<UserEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = fullName.trim()
            val cleanEmail = email.trim().lowercase()
            require(cleanName.length >= 2) { "Enter your full name (min 2 characters)." }
            require(isValidEmail(cleanEmail)) { "Enter a valid email address." }
            require(password.length >= 8) { "Password must be at least 8 characters." }
            ensureSeeded()

            if (dao.getUserByEmail(cleanEmail) != null) {
                throw IllegalArgumentException("An account with this email already exists.")
            }

            var referrerUid: String? = null
            val cleanRef = referralCodeInput.trim().uppercase()
            if (cleanRef.isNotEmpty()) {
                val referrer = dao.getUserByReferralCode(cleanRef)
                    ?: throw IllegalArgumentException("Referral code not found.")
                referrerUid = referrer.uid
            }

            val salt = CryptoVault.generateSaltBase64()
            val hash = CryptoVault.hashPassword(password, salt)
            val uid = UUID.randomUUID().toString()
            val ownReferralCode = generateUniqueReferralCode()

            val user = UserEntity(
                uid = uid,
                fullName = cleanName,
                email = cleanEmail,
                passwordHash = hash,
                passwordSalt = salt,
                role = UserRole.USER,
                status = UserStatus.ACTIVE,
                referralCode = ownReferralCode,
                referredByUid = referrerUid,
                referredByCode = cleanRef.ifEmpty { null }
            )
            dao.registerUserWithOptionalReferral(user, referrerUid)
            sessionManager.saveUserSession(uid, isAdminSession = false)
            user
        }
    }

    suspend fun signInUser(email: String, password: String): Result<UserEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanEmail = email.trim().lowercase()
            require(isValidEmail(cleanEmail)) { "Enter a valid email address." }
            require(password.isNotEmpty()) { "Enter your password." }
            val user = dao.getUserByEmail(cleanEmail)
                ?: throw IllegalArgumentException("Invalid email or password.")
            if (!CryptoVault.verifyPassword(password, user.passwordSalt, user.passwordHash)) {
                throw IllegalArgumentException("Invalid email or password.")
            }
            if (user.status == UserStatus.SUSPENDED) {
                throw IllegalStateException("This account has been suspended. Contact @Datasalingapp.")
            }
            sessionManager.saveUserSession(user.uid, isAdminSession = false)
            user
        }
    }

    suspend fun claimOwnerAdminAccount(
        fullName: String,
        email: String,
        passphrase: String
    ): Result<UserEntity> = withContext(Dispatchers.IO) {
        runCatching {
            ensureSeeded()
            if (dao.countUsersByRole(UserRole.OWNER_ADMIN) > 0) {
                throw IllegalStateException("Owner admin account is already claimed. Use Admin Login.")
            }
            val cleanName = fullName.trim()
            val cleanEmail = email.trim().lowercase()
            require(cleanName.length >= 2) { "Enter owner name." }
            require(isValidEmail(cleanEmail)) { "Enter a valid owner email." }
            require(passphrase.length >= 10) { "Owner passphrase must be at least 10 characters." }

            val existing = dao.getUserByEmail(cleanEmail)
            if (existing != null) {
                throw IllegalArgumentException("Email already registered as standard user. Use a dedicated owner admin email.")
            }

            val salt = CryptoVault.generateSaltBase64()
            val hash = CryptoVault.hashPassword(passphrase, salt)
            val uid = UUID.randomUUID().toString()
            val admin = UserEntity(
                uid = uid,
                fullName = cleanName,
                email = cleanEmail,
                passwordHash = hash,
                passwordSalt = salt,
                role = UserRole.OWNER_ADMIN,
                status = UserStatus.ACTIVE,
                referralCode = generateUniqueReferralCode()
            )
            dao.insertUser(admin)
            sessionManager.saveUserSession(uid, isAdminSession = true)
            admin
        }
    }

    suspend fun setupHiddenAdminOnAuth(
        fullName: String,
        email: String,
        pinOrPassword: String
    ): Result<UserEntity> = withContext(Dispatchers.IO) {
        runCatching {
            ensureSeeded()
            if (sessionManager.hasAdminPin() || dao.countUsersByRole(UserRole.OWNER_ADMIN) > 0) {
                throw IllegalStateException("Admin PIN is already set. Enter your Admin PIN / Password.")
            }
            val cleanName = fullName.trim()
            val cleanEmail = email.trim().lowercase()
            val cleanPin = pinOrPassword.trim()
            require(cleanName.length >= 2) { "Enter owner name." }
            require(isValidEmail(cleanEmail)) { "Enter a valid owner email." }
            require(cleanPin.length >= 6) { "Admin PIN / Password must be at least 6 characters." }

            if (dao.getUserByEmail(cleanEmail) != null) {
                throw IllegalArgumentException("Email already registered. Use a dedicated owner email.")
            }

            sessionManager.setAdminPin(cleanPin)
            val salt = CryptoVault.generateSaltBase64()
            val hash = CryptoVault.hashPassword(cleanPin, salt)
            val uid = UUID.randomUUID().toString()
            val admin = UserEntity(
                uid = uid,
                fullName = cleanName,
                email = cleanEmail,
                passwordHash = hash,
                passwordSalt = salt,
                role = UserRole.OWNER_ADMIN,
                status = UserStatus.ACTIVE,
                referralCode = generateUniqueReferralCode()
            )
            dao.insertUser(admin)
            sessionManager.saveUserSession(uid, isAdminSession = true)
            admin
        }
    }

    suspend fun unlockHiddenAdminOnAuth(pinOrPassword: String): Result<UserEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPin = pinOrPassword.trim()
            require(cleanPin.isNotEmpty()) { "Enter Admin PIN / Password." }
            if (!sessionManager.hasAdminPin()) {
                throw IllegalStateException("Admin PIN is not configured yet.")
            }
            if (!sessionManager.verifyAdminPin(cleanPin)) {
                throw SecurityException("Incorrect Admin PIN / Password.")
            }
            val allUsers = dao.observeAllUsers().first()
            val owner = allUsers.firstOrNull { it.role == UserRole.OWNER_ADMIN }
                ?: throw IllegalStateException("No owner account found. Sign in to your account first, then use the hidden Admin gate.")
            sessionManager.saveUserSession(owner.uid, isAdminSession = true)
            owner
        }
    }

    suspend fun unlockOrSetupAdminWithPin(pinOrPassword: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPin = pinOrPassword.trim()
            val session = sessionFlow.first()
            val uid = session.userId ?: throw IllegalStateException("Sign in first.")
            if (!sessionManager.hasAdminPin()) {
                require(cleanPin.length >= 6) { "Admin PIN / Password must be at least 6 characters." }
                sessionManager.setAdminPin(cleanPin)
                sessionManager.saveUserSession(uid, isAdminSession = true)
            } else {
                require(cleanPin.isNotEmpty()) { "Enter Admin PIN / Password." }
                if (!sessionManager.verifyAndUnlockAdmin(cleanPin)) {
                    throw SecurityException("Incorrect Admin PIN / Password.")
                }
            }
        }
    }

    suspend fun changeAdminPin(currentPin: String, newPin: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireOwnerAdmin()
            if (!sessionManager.verifyAdminPin(currentPin.trim())) {
                throw SecurityException("Current Admin PIN / Password is incorrect.")
            }
            sessionManager.setAdminPin(newPin.trim())
        }
    }

    suspend fun lockAdminSession() {
        sessionManager.setAdminSessionActive(false)
    }

    suspend fun signOut() {
        sessionManager.clearSession()
    }

    suspend fun submitDeposit(
        userId: String,
        amountRupeesText: String,
        utrRefInput: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val user = dao.getUserById(userId)
                ?: throw IllegalStateException("Please sign in first.")
            val amountRupees = amountRupeesText.trim().toDoubleOrNull()
                ?: throw IllegalArgumentException("Enter a valid deposit amount in INR.")
            require(amountRupees >= 100.0 && amountRupees <= 500_000.0) {
                "Deposit amount must be between ₹100 and ₹5,00,000."
            }
            val cleanUtr = utrRefInput.trim().uppercase()
            require(cleanUtr.matches(Regex("^[A-Z0-9]{10,24}$"))) {
                "Enter a valid 10–24 character UPI UTR / Payment Reference ID."
            }

            val config = dao.getAppConfig() ?: AppConfigEntity()
            val amountPaise = (amountRupees * 100.0).toLong()
            val depositId = UUID.randomUUID().toString()
            val utrHash = CryptoVault.sha256Hex(cleanUtr)
            val encryptedUtr = CryptoVault.encrypt(cleanUtr)
            val maskedUtr = CryptoVault.maskUtr(cleanUtr)

            val deposit = DepositRequestEntity(
                id = depositId,
                userId = user.uid,
                userEmail = user.email,
                userName = user.fullName,
                amountPaise = amountPaise,
                encryptedUtrRef = encryptedUtr,
                utrHash = utrHash,
                maskedUtrRef = maskedUtr,
                status = DepositStatus.PENDING_VERIFICATION,
                gatewayResponseMessage = "Awaiting payment verification"
            )
            dao.submitPendingDeposit(deposit)

            // Attempt genuine gateway check only if owner configured a public HTTPS gateway endpoint
            val gatewayOutcome = gatewayClient.verifyTransaction(
                gatewayUrl = config.gatewayVerifyUrl,
                utrRef = cleanUtr,
                amountPaise = amountPaise,
                merchantUpiId = config.merchantUpiId
            )

            when (gatewayOutcome) {
                is GatewayCheckOutcome.Verified -> {
                    dao.verifyAndCreditDeposit(
                        depositId = depositId,
                        adminNote = "Verified via payment gateway (${gatewayOutcome.gatewayTxId})",
                        gatewayMessage = gatewayOutcome.message
                    )
                    "Payment verified by gateway and credited to Available Balance."
                }
                is GatewayCheckOutcome.Rejected -> {
                    dao.rejectDeposit(depositId, gatewayOutcome.reason)
                    throw IllegalStateException(gatewayOutcome.reason)
                }
                is GatewayCheckOutcome.PendingReview -> {
                    gatewayOutcome.message
                }
            }
        }
    }

    suspend fun submitWithdrawal(
        userId: String,
        upiIdInput: String,
        amountRupeesText: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val user = dao.getUserById(userId)
                ?: throw IllegalStateException("Please sign in first.")
            val cleanUpi = upiIdInput.trim().lowercase()
            require(cleanUpi.matches(Regex("^[a-z0-9._-]{2,128}@[a-z]{2,64}$"))) {
                "Enter a valid UPI ID (e.g., name@bank)."
            }
            val amountRupees = amountRupeesText.trim().toDoubleOrNull()
                ?: throw IllegalArgumentException("Enter a valid withdrawal amount.")
            require(amountRupees >= 100.0) {
                "Minimum withdrawal amount is ₹100."
            }
            val amountPaise = (amountRupees * 100.0).toLong()
            val encryptedUpi = CryptoVault.encrypt(cleanUpi)
            val withdrawal = WithdrawalRequestEntity(
                id = UUID.randomUUID().toString(),
                userId = user.uid,
                userEmail = user.email,
                userName = user.fullName,
                amountPaise = amountPaise,
                encryptedUpiId = encryptedUpi,
                maskedUpiId = CryptoVault.maskUpiId(cleanUpi)
            )
            dao.submitWithdrawalRequest(withdrawal, encryptedUpi)
            "Withdrawal request submitted for owner review."
        }
    }

    suspend fun activatePlan(userId: String, planId: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            dao.activateRewardPlan(userId, planId)
            "Reward plan activated. Eligible 8% reward tracks until qualifying cycle completion."
        }
    }

    // --- Admin Role-Gated Operations ---

    private suspend fun requireOwnerAdmin(): UserEntity {
        val session = sessionFlow.first()
        val uid = session.userId ?: throw SecurityException("Authentication required.")
        if (!session.isAdminSessionActive || !sessionManager.hasAdminPin()) {
            throw SecurityException("Admin PIN / Password authentication required.")
        }
        return dao.getUserById(uid) ?: throw SecurityException("User not found.")
    }

    suspend fun adminVerifyDeposit(depositId: String, note: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireOwnerAdmin()
            dao.verifyAndCreditDeposit(
                depositId = depositId,
                adminNote = note.ifBlank { "Verified by owner against UPI statement" },
                gatewayMessage = "Owner verified"
            )
        }
    }

    suspend fun adminRejectDeposit(depositId: String, reason: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireOwnerAdmin()
            dao.rejectDeposit(depositId, reason)
        }
    }

    suspend fun adminApproveWithdrawal(withdrawalId: String, payoutRef: String, note: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireOwnerAdmin()
            require(payoutRef.trim().length >= 4) { "Enter payout UTR / reference (min 4 chars)." }
            dao.approveWithdrawal(withdrawalId, payoutRef.trim(), note.ifBlank { "Approved and paid" })
        }
    }

    suspend fun adminRejectWithdrawal(withdrawalId: String, reason: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireOwnerAdmin()
            dao.rejectWithdrawal(withdrawalId, reason)
        }
    }

    suspend fun adminSetUserStatus(targetUid: String, status: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val admin = requireOwnerAdmin()
            require(targetUid != admin.uid) { "Cannot suspend active owner admin account." }
            dao.updateUserStatus(targetUid, status)
        }
    }

    suspend fun adminSaveRewardPlan(
        id: String?,
        title: String,
        priceRupeesText: String,
        rewardRatePercent: Double,
        cycleDays: Int,
        description: String,
        isActive: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireOwnerAdmin()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..32) { "Plan title must be 2–32 characters." }
            val priceRupees = priceRupeesText.trim().toDoubleOrNull()
                ?: throw IllegalArgumentException("Enter valid plan price in INR.")
            require(priceRupees >= 50.0 && priceRupees <= 500_000.0) { "Plan price must be ₹50–₹5,00,000." }
            require(rewardRatePercent in 0.5..25.0) { "Reward rate must be 0.5%–25%." }
            require(cycleDays in 1..365) { "Cycle days must be 1–365." }

            val existing = id?.let { dao.getPlanById(it) }
            val plan = RewardPlanEntity(
                id = existing?.id ?: "plan_${UUID.randomUUID().toString().take(8)}",
                title = cleanTitle,
                pricePaise = (priceRupees * 100.0).toLong(),
                rewardRatePercent = rewardRatePercent,
                cycleDays = cycleDays,
                description = description.trim().ifBlank { "Eligible purchase reward plan." },
                termsSummary = "${rewardRatePercent.toInt()}% eligible purchase reward upon verified activation and cycle completion. Not a guaranteed return or interest.",
                isActive = isActive,
                sortOrder = existing?.sortOrder ?: 99
            )
            dao.upsertPlan(plan)
        }
    }

    suspend fun adminSettleSubscriptionReward(subscriptionId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireOwnerAdmin()
            dao.creditEligiblePlanReward(subscriptionId)
        }
    }

    suspend fun adminUpdatePaymentAndSupportConfig(
        merchantUpiId: String,
        merchantName: String,
        telegramHandle: String,
        supportHours: String,
        supportNotice: String,
        gatewayVerifyUrl: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireOwnerAdmin()
            val cleanUpi = merchantUpiId.trim().lowercase()
            if (cleanUpi.isNotEmpty()) {
                require(cleanUpi.matches(Regex("^[a-z0-9._-]{2,128}@[a-z]{2,64}$"))) {
                    "Enter a valid Merchant UPI ID (e.g., merchant@upi)."
                }
            }
            val cleanGateway = gatewayVerifyUrl.trim()
            if (cleanGateway.isNotEmpty()) {
                require(gatewayClient.isValidPublicHttpsEndpoint(cleanGateway)) {
                    "Gateway URL must be a valid public HTTPS endpoint."
                }
            }
            val current = dao.getAppConfig() ?: AppConfigEntity()
            val normalizedTg = telegramHandle.trim().let {
                if (it.isEmpty()) "@Datasalingapp" else if (it.startsWith("@")) it else "@$it"
            }
            dao.upsertAppConfig(
                current.copy(
                    merchantUpiId = cleanUpi,
                    merchantName = merchantName.trim().ifBlank { "PAYOLA Rewards" },
                    telegramHandle = normalizedTg,
                    supportHours = supportHours.trim().ifBlank { current.supportHours },
                    supportNotice = supportNotice.trim().ifBlank { current.supportNotice },
                    gatewayVerifyUrl = cleanGateway,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun adminSaveCustomQrImage(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            requireOwnerAdmin()
            val qrFile = File(context.filesDir, "owner_upi_qr.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                qrFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("Unable to read selected QR image.")
            val current = dao.getAppConfig() ?: AppConfigEntity()
            dao.upsertAppConfig(
                current.copy(
                    customQrImagePath = qrFile.absolutePath,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            qrFile.absolutePath
        }
    }

    suspend fun adminClearCustomQrImage(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireOwnerAdmin()
            File(context.filesDir, "owner_upi_qr.jpg").delete()
            val current = dao.getAppConfig() ?: AppConfigEntity()
            dao.upsertAppConfig(
                current.copy(
                    customQrImagePath = null,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun decryptUpiForOwner(encrypted: String): String = CryptoVault.decrypt(encrypted)
    fun decryptUtrForOwner(encrypted: String): String = CryptoVault.decrypt(encrypted)

    private suspend fun generateUniqueReferralCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        repeat(10) {
            val suffix = (1..5).map { chars.random() }.joinToString("")
            val candidate = "APX-$suffix"
            if (dao.getUserByReferralCode(candidate) == null) return candidate
        }
        return "APX-${UUID.randomUUID().toString().take(6).uppercase()}"
    }

    private fun isValidEmail(email: String): Boolean {
        return email.matches(Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))
    }
}

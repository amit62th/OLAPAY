package com.example.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppConfigEntity
import com.example.data.local.DepositRequestEntity
import com.example.data.local.DepositStatus
import com.example.data.local.LedgerTransactionEntity
import com.example.data.local.PlanSubscriptionStatus
import com.example.data.local.ReferralRecordEntity
import com.example.data.local.RewardPlanEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserPlanSubscriptionEntity
import com.example.data.local.UserRole
import com.example.data.local.WithdrawalRequestEntity
import com.example.data.local.WithdrawalStatus
import com.example.data.repository.ApexRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Loading : AuthUiState
    data object Unauthenticated : AuthUiState
    data class Authenticated(
        val user: UserEntity,
        val isAdminSessionActive: Boolean
    ) : AuthUiState
}

data class UiBannerMessage(
    val text: String,
    val isError: Boolean = false
)

data class AdminReportSummary(
    val totalUsers: Int = 0,
    val verifiedDepositsPaise: Long = 0L,
    val pendingDepositsCount: Int = 0,
    val pendingDepositsPaise: Long = 0L,
    val approvedWithdrawalsPaise: Long = 0L,
    val pendingWithdrawalsCount: Int = 0,
    val pendingWithdrawalsPaise: Long = 0L,
    val activeSubscriptionsCount: Int = 0,
    val totalRewardsCreditedPaise: Long = 0L
)

@OptIn(ExperimentalCoroutinesApi::class)
class ApexViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: ApexRepository = ApexRepository(application.applicationContext)
) : AndroidViewModel(application) {

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _bannerMessage = MutableStateFlow<UiBannerMessage?>(null)
    val bannerMessage: StateFlow<UiBannerMessage?> = _bannerMessage.asStateFlow()

    val hasAdminAccount: StateFlow<Boolean> = repository.observeHasAdminAccount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val hasAdminPin: StateFlow<Boolean> = repository.observeHasAdminPin()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val appConfig: StateFlow<AppConfigEntity> = repository.observeAppConfig()
        .map { it ?: AppConfigEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppConfigEntity())

    val activePlans: StateFlow<List<RewardPlanEntity>> = repository.observeActivePlans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val authState: StateFlow<AuthUiState> = repository.sessionFlow
        .flatMapLatest { session ->
            val uid = session.userId
            if (uid.isNullOrBlank()) {
                flowOf(AuthUiState.Unauthenticated)
            } else {
                repository.observeUser(uid).map { user ->
                    if (user == null) {
                        AuthUiState.Unauthenticated
                    } else {
                        AuthUiState.Authenticated(
                            user = user,
                            isAdminSessionActive = session.isAdminSessionActive
                        )
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AuthUiState.Loading)

    private val currentUidFlow = authState.map { (it as? AuthUiState.Authenticated)?.user?.uid }

    val userSubscriptions: StateFlow<List<UserPlanSubscriptionEntity>> = currentUidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repository.observeUserSubscriptions(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userDeposits: StateFlow<List<DepositRequestEntity>> = currentUidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repository.observeUserDeposits(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userWithdrawals: StateFlow<List<WithdrawalRequestEntity>> = currentUidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repository.observeUserWithdrawals(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userLedger: StateFlow<List<LedgerTransactionEntity>> = currentUidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repository.observeUserLedger(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userReferrals: StateFlow<List<ReferralRecordEntity>> = currentUidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repository.observeUserReferrals(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Admin-Only Flows (gated behind authenticated OWNER_ADMIN session) ---

    private val isAdminFlow = authState.map {
        it is AuthUiState.Authenticated && it.isAdminSessionActive
    }

    val adminUsers: StateFlow<List<UserEntity>> = isAdminFlow
        .flatMapLatest { isAdmin -> if (isAdmin) repository.observeAllUsers() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminDeposits: StateFlow<List<DepositRequestEntity>> = isAdminFlow
        .flatMapLatest { isAdmin -> if (isAdmin) repository.observeAllDeposits() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminWithdrawals: StateFlow<List<WithdrawalRequestEntity>> = isAdminFlow
        .flatMapLatest { isAdmin -> if (isAdmin) repository.observeAllWithdrawals() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminPlans: StateFlow<List<RewardPlanEntity>> = isAdminFlow
        .flatMapLatest { isAdmin -> if (isAdmin) repository.observeAllPlans() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminSubscriptions: StateFlow<List<UserPlanSubscriptionEntity>> = isAdminFlow
        .flatMapLatest { isAdmin -> if (isAdmin) repository.observeAllSubscriptions() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminLedger: StateFlow<List<LedgerTransactionEntity>> = isAdminFlow
        .flatMapLatest { isAdmin -> if (isAdmin) repository.observeAllLedger() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminReportSummary: StateFlow<AdminReportSummary> = combine(
        adminUsers,
        adminDeposits,
        adminWithdrawals,
        adminSubscriptions
    ) { users, deposits, withdrawals, subs ->
        val verifiedDeps = deposits.filter { it.status == DepositStatus.VERIFIED }
        val pendingDeps = deposits.filter { it.status == DepositStatus.PENDING_VERIFICATION }
        val approvedWiths = withdrawals.filter { it.status == WithdrawalStatus.APPROVED }
        val pendingWiths = withdrawals.filter { it.status == WithdrawalStatus.PENDING }
        val activeSubs = subs.filter { it.status == PlanSubscriptionStatus.ACTIVE }
        AdminReportSummary(
            totalUsers = users.size,
            verifiedDepositsPaise = verifiedDeps.sumOf { it.amountPaise },
            pendingDepositsCount = pendingDeps.size,
            pendingDepositsPaise = pendingDeps.sumOf { it.amountPaise },
            approvedWithdrawalsPaise = approvedWiths.sumOf { it.amountPaise },
            pendingWithdrawalsCount = pendingWiths.size,
            pendingWithdrawalsPaise = pendingWiths.sumOf { it.amountPaise },
            activeSubscriptionsCount = activeSubs.size,
            totalRewardsCreditedPaise = users.sumOf { it.totalRewardsEarnedPaise }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdminReportSummary())

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(text: String, isError: Boolean = false) {
        _bannerMessage.value = UiBannerMessage(text, isError)
    }

    fun signUp(fullName: String, email: String, password: String, referralCode: String) {
        runAction(successMessage = "Welcome to PAYOLA!") {
            repository.signUpUser(fullName, email, password, referralCode)
        }
    }

    fun signIn(email: String, password: String) {
        runAction(successMessage = "Signed in securely.") {
            repository.signInUser(email, password)
        }
    }

    fun setupHiddenAdminOnAuth(fullName: String, email: String, pinOrPassword: String) {
        runAction(successMessage = "Admin PIN configured & panel unlocked.") {
            repository.setupHiddenAdminOnAuth(fullName, email, pinOrPassword)
        }
    }

    fun unlockHiddenAdminOnAuth(pinOrPassword: String) {
        runAction(successMessage = "Admin panel unlocked.") {
            repository.unlockHiddenAdminOnAuth(pinOrPassword)
        }
    }

    fun unlockOrSetupAdminWithPin(pinOrPassword: String) {
        runAction(successMessage = "Admin panel unlocked.") {
            repository.unlockOrSetupAdminWithPin(pinOrPassword)
        }
    }

    fun changeAdminPin(currentPin: String, newPin: String) {
        runAction(successMessage = "Admin PIN / Password updated.") {
            repository.changeAdminPin(currentPin, newPin)
        }
    }

    fun lockAdminSession() {
        viewModelScope.launch {
            repository.lockAdminSession()
            showBanner("Owner portal locked.")
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            showBanner("Signed out securely.")
        }
    }

    fun submitDeposit(amountText: String, utrRef: String) {
        val uid = (authState.value as? AuthUiState.Authenticated)?.user?.uid ?: return
        runResultMessageAction {
            repository.submitDeposit(uid, amountText, utrRef)
        }
    }

    fun submitWithdrawal(upiId: String, amountText: String) {
        val uid = (authState.value as? AuthUiState.Authenticated)?.user?.uid ?: return
        runResultMessageAction {
            repository.submitWithdrawal(uid, upiId, amountText)
        }
    }

    fun activatePlan(planId: String) {
        val uid = (authState.value as? AuthUiState.Authenticated)?.user?.uid ?: return
        runResultMessageAction {
            repository.activatePlan(uid, planId)
        }
    }

    // --- Admin Actions ---

    fun adminVerifyDeposit(depositId: String, note: String) {
        runAction(successMessage = "Deposit verified and credited to user balance.") {
            repository.adminVerifyDeposit(depositId, note)
        }
    }

    fun adminRejectDeposit(depositId: String, reason: String) {
        runAction(successMessage = "Deposit marked rejected.") {
            repository.adminRejectDeposit(depositId, reason)
        }
    }

    fun adminApproveWithdrawal(withdrawalId: String, payoutRef: String, note: String) {
        runAction(successMessage = "Withdrawal approved and finalized.") {
            repository.adminApproveWithdrawal(withdrawalId, payoutRef, note)
        }
    }

    fun adminRejectWithdrawal(withdrawalId: String, reason: String) {
        runAction(successMessage = "Withdrawal rejected and funds returned to available balance.") {
            repository.adminRejectWithdrawal(withdrawalId, reason)
        }
    }

    fun adminSetUserStatus(targetUid: String, status: String) {
        runAction(successMessage = "User status updated to $status.") {
            repository.adminSetUserStatus(targetUid, status)
        }
    }

    fun adminSavePlan(
        id: String?,
        title: String,
        priceText: String,
        ratePercent: Double,
        cycleDays: Int,
        description: String,
        isActive: Boolean
    ) {
        runAction(successMessage = "Reward plan saved.") {
            repository.adminSaveRewardPlan(id, title, priceText, ratePercent, cycleDays, description, isActive)
        }
    }

    fun adminSettleSubscriptionReward(subscriptionId: String) {
        runAction(successMessage = "8% eligible purchase reward credited.") {
            repository.adminSettleSubscriptionReward(subscriptionId)
        }
    }

    fun adminUpdateConfig(
        merchantUpiId: String,
        merchantName: String,
        telegramHandle: String,
        supportHours: String,
        supportNotice: String,
        gatewayVerifyUrl: String
    ) {
        runAction(successMessage = "Payment & customer support configuration updated.") {
            repository.adminUpdatePaymentAndSupportConfig(
                merchantUpiId = merchantUpiId,
                merchantName = merchantName,
                telegramHandle = telegramHandle,
                supportHours = supportHours,
                supportNotice = supportNotice,
                gatewayVerifyUrl = gatewayVerifyUrl
            )
        }
    }

    fun adminSaveCustomQr(uri: Uri) {
        runAction(successMessage = "Custom UPI QR image updated.") {
            repository.adminSaveCustomQrImage(uri)
        }
    }

    fun adminClearCustomQr() {
        runAction(successMessage = "Reverted to dynamic merchant UPI QR.") {
            repository.adminClearCustomQrImage()
        }
    }

    fun decryptUpi(encrypted: String): String = repository.decryptUpiForOwner(encrypted)
    fun decryptUtr(encrypted: String): String = repository.decryptUtrForOwner(encrypted)

    private fun <T> runAction(successMessage: String, block: suspend () -> Result<T>) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                _bannerMessage.value = UiBannerMessage(successMessage, isError = false)
            }.onFailure { err ->
                _bannerMessage.value = UiBannerMessage(
                    err.message ?: "Operation could not be completed.",
                    isError = true
                )
            }
        }
    }

    private fun runResultMessageAction(block: suspend () -> Result<String>) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess { msg ->
                _bannerMessage.value = UiBannerMessage(msg, isError = false)
            }.onFailure { err ->
                _bannerMessage.value = UiBannerMessage(
                    err.message ?: "Operation could not be completed.",
                    isError = true
                )
            }
        }
    }
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.outlined.CallMade
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AddCard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.RewardPlanEntity
import com.example.ui.components.FloatingFeedbackBanner
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DepositScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RewardPlansScreen
import com.example.ui.screens.TeamScreen
import com.example.ui.screens.WithdrawScreen
import com.example.ui.state.ApexViewModel
import com.example.ui.state.AuthUiState
import com.example.ui.theme.ApexVaultTheme
import com.example.ui.theme.GlassNavyCard
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

enum class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    DEPOSIT("deposit", "Deposit", Icons.Filled.AddCard, Icons.Outlined.AddCard, "nav_deposit"),
    WITHDRAW("withdraw", "Withdraw", Icons.AutoMirrored.Filled.CallMade, Icons.AutoMirrored.Outlined.CallMade, "nav_withdraw"),
    TEAM("team", "Team", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_team"),
    PROFILE("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianBlack.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(MidnightNavy.toArgb())
        )
        setContent {
            ApexVaultTheme {
                ApexVaultApp()
            }
        }
    }
}

@Composable
fun ApexVaultApp(viewModel: ApexViewModel = viewModel()) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val banner by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val hasAdminPin by viewModel.hasAdminPin.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val activePlans by viewModel.activePlans.collectAsStateWithLifecycle()

    LaunchedEffect(banner) {
        if (banner != null) {
            delay(3600)
            viewModel.clearBanner()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MidnightNavy, ObsidianBlack)))
    ) {
        when (val state = authState) {
            AuthUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NeonCyan)
                }
            }
            AuthUiState.Unauthenticated -> {
                AuthScreen(
                    isBusy = isBusy,
                    hasAdminPin = hasAdminPin,
                    onSignIn = viewModel::signIn,
                    onSignUp = viewModel::signUp,
                    onSetupHiddenAdmin = viewModel::setupHiddenAdminOnAuth,
                    onUnlockHiddenAdmin = viewModel::unlockHiddenAdminOnAuth
                )
            }
            is AuthUiState.Authenticated -> {
                AuthenticatedShell(
                    viewModel = viewModel,
                    auth = state,
                    hasAdminPin = hasAdminPin,
                    appConfig = appConfig,
                    activePlans = activePlans,
                    isBusy = isBusy
                )
            }
        }

        FloatingFeedbackBanner(
            message = banner?.text,
            isError = banner?.isError == true,
            onDismiss = viewModel::clearBanner,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        )
    }
}

@Composable
private fun AuthenticatedShell(
    viewModel: ApexViewModel,
    auth: AuthUiState.Authenticated,
    hasAdminPin: Boolean,
    appConfig: com.example.data.local.AppConfigEntity,
    activePlans: List<RewardPlanEntity>,
    isBusy: Boolean
) {
    val user = auth.user
    val subscriptions by viewModel.userSubscriptions.collectAsStateWithLifecycle()
    val deposits by viewModel.userDeposits.collectAsStateWithLifecycle()
    val withdrawals by viewModel.userWithdrawals.collectAsStateWithLifecycle()
    val ledger by viewModel.userLedger.collectAsStateWithLifecycle()
    val referrals by viewModel.userReferrals.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable(user.uid) { mutableStateOf(BottomTab.HOME) }
    var showPlansScreen by rememberSaveable(user.uid) { mutableStateOf(false) }
    var preselectedPlanId by rememberSaveable(user.uid) { mutableStateOf<String?>(null) }
    var showAdminDashboard by rememberSaveable(user.uid) { mutableStateOf(false) }

    // Automatically open Admin Dashboard when Admin session is unlocked via PIN/Password
    LaunchedEffect(auth.isAdminSessionActive) {
        showAdminDashboard = auth.isAdminSessionActive
    }

    if (showAdminDashboard && auth.isAdminSessionActive) {
        val reportSummary by viewModel.adminReportSummary.collectAsStateWithLifecycle()
        val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
        val adminDeposits by viewModel.adminDeposits.collectAsStateWithLifecycle()
        val adminWithdrawals by viewModel.adminWithdrawals.collectAsStateWithLifecycle()
        val adminPlans by viewModel.adminPlans.collectAsStateWithLifecycle()
        val adminSubscriptions by viewModel.adminSubscriptions.collectAsStateWithLifecycle()
        val adminLedger by viewModel.adminLedger.collectAsStateWithLifecycle()

        AdminDashboardScreen(
            reportSummary = reportSummary,
            users = adminUsers,
            deposits = adminDeposits,
            withdrawals = adminWithdrawals,
            plans = adminPlans,
            subscriptions = adminSubscriptions,
            ledger = adminLedger,
            appConfig = appConfig,
            isBusy = isBusy,
            decryptUpi = viewModel::decryptUpi,
            decryptUtr = viewModel::decryptUtr,
            onVerifyDeposit = viewModel::adminVerifyDeposit,
            onRejectDeposit = viewModel::adminRejectDeposit,
            onApproveWithdrawal = viewModel::adminApproveWithdrawal,
            onRejectWithdrawal = viewModel::adminRejectWithdrawal,
            onSetUserStatus = viewModel::adminSetUserStatus,
            onSavePlan = viewModel::adminSavePlan,
            onSettleSubscription = viewModel::adminSettleSubscriptionReward,
            onUpdateConfig = viewModel::adminUpdateConfig,
            onSaveCustomQr = viewModel::adminSaveCustomQr,
            onClearCustomQr = viewModel::adminClearCustomQr,
            onChangeAdminPin = viewModel::changeAdminPin,
            onLockAdmin = {
                viewModel.lockAdminSession()
                showAdminDashboard = false
            },
            onBack = { showAdminDashboard = false }
        )
        return
    }

    if (showPlansScreen) {
        val initialPlan = activePlans.firstOrNull { it.id == preselectedPlanId }
        RewardPlansScreen(
            user = user,
            plans = activePlans,
            isBusy = isBusy,
            initialSelectedPlan = initialPlan,
            onActivatePlan = viewModel::activatePlan,
            onBack = {
                showPlansScreen = false
                preselectedPlanId = null
            }
        )
        return
    }

    androidx.activity.compose.BackHandler(enabled = currentTab != BottomTab.HOME) {
        currentTab = BottomTab.HOME
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp
        if (useNavRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = MidnightNavy,
                    contentColor = NeonCyan,
                    modifier = Modifier.statusBarsPadding().navigationBarsPadding()
                ) {
                    BottomTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = NeonCyan,
                                selectedTextColor = NeonCyan,
                                indicatorColor = GlassNavyCard,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    TabDestinationContent(
                        tab = currentTab,
                        user = user,
                        appConfig = appConfig,
                        activePlans = activePlans,
                        subscriptions = subscriptions,
                        deposits = deposits,
                        withdrawals = withdrawals,
                        ledger = ledger,
                        referrals = referrals,
                        auth = auth,
                        hasAdminPin = hasAdminPin,
                        isBusy = isBusy,
                        viewModel = viewModel,
                        onNavigateTab = { currentTab = it },
                        onOpenPlans = { planId ->
                            preselectedPlanId = planId
                            showPlansScreen = true
                        },
                        onOpenAdmin = { showAdminDashboard = true }
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    NavigationBar(
                        containerColor = MidnightNavy.copy(alpha = 0.96f),
                        tonalElevation = 8.dp,
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        BottomTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = GlassNavyCard,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .statusBarsPadding(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    TabDestinationContent(
                        tab = currentTab,
                        user = user,
                        appConfig = appConfig,
                        activePlans = activePlans,
                        subscriptions = subscriptions,
                        deposits = deposits,
                        withdrawals = withdrawals,
                        ledger = ledger,
                        referrals = referrals,
                        auth = auth,
                        hasAdminPin = hasAdminPin,
                        isBusy = isBusy,
                        viewModel = viewModel,
                        onNavigateTab = { currentTab = it },
                        onOpenPlans = { planId ->
                            preselectedPlanId = planId
                            showPlansScreen = true
                        },
                        onOpenAdmin = { showAdminDashboard = true }
                    )
                }
            }
        }
    }
}

@Composable
private fun TabDestinationContent(
    tab: BottomTab,
    user: com.example.data.local.UserEntity,
    appConfig: com.example.data.local.AppConfigEntity,
    activePlans: List<RewardPlanEntity>,
    subscriptions: List<com.example.data.local.UserPlanSubscriptionEntity>,
    deposits: List<com.example.data.local.DepositRequestEntity>,
    withdrawals: List<com.example.data.local.WithdrawalRequestEntity>,
    ledger: List<com.example.data.local.LedgerTransactionEntity>,
    referrals: List<com.example.data.local.ReferralRecordEntity>,
    auth: AuthUiState.Authenticated,
    hasAdminPin: Boolean,
    isBusy: Boolean,
    viewModel: ApexViewModel,
    onNavigateTab: (BottomTab) -> Unit,
    onOpenPlans: (String?) -> Unit,
    onOpenAdmin: () -> Unit
) {
    when (tab) {
        BottomTab.HOME -> HomeScreen(
            user = user,
            appConfig = appConfig,
            plans = activePlans,
            subscriptions = subscriptions,
            ledger = ledger,
            onDepositClick = { onNavigateTab(BottomTab.DEPOSIT) },
            onWithdrawClick = { onNavigateTab(BottomTab.WITHDRAW) },
            onViewAllPlansClick = { onOpenPlans(null) },
            onSelectPlanClick = { plan -> onOpenPlans(plan.id) },
            onOpenSupportClick = { onNavigateTab(BottomTab.PROFILE) },
            onProfileClick = { onNavigateTab(BottomTab.PROFILE) }
        )
        BottomTab.DEPOSIT -> DepositScreen(
            appConfig = appConfig,
            deposits = deposits,
            isBusy = isBusy,
            onSubmitDeposit = viewModel::submitDeposit,
            onShowMessage = viewModel::showBanner
        )
        BottomTab.WITHDRAW -> WithdrawScreen(
            user = user,
            withdrawals = withdrawals,
            isBusy = isBusy,
            onSubmitWithdrawal = viewModel::submitWithdrawal
        )
        BottomTab.TEAM -> TeamScreen(
            user = user,
            referrals = referrals,
            onShowMessage = viewModel::showBanner
        )
        BottomTab.PROFILE -> ProfileScreen(
            user = user,
            appConfig = appConfig,
            isAdminSessionActive = auth.isAdminSessionActive,
            hasAdminPin = hasAdminPin,
            isBusy = isBusy,
            onOpenRewardPlans = { onOpenPlans(null) },
            onOpenAdminDashboard = onOpenAdmin,
            onUnlockOrSetupAdminPin = viewModel::unlockOrSetupAdminWithPin,
            onSignOut = viewModel::signOut,
            onShowMessage = viewModel::showBanner
        )
    }
}

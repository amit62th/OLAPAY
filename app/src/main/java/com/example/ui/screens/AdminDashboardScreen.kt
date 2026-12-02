package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.AppConfigEntity
import com.example.data.local.DepositRequestEntity
import com.example.data.local.DepositStatus
import com.example.data.local.LedgerTransactionEntity
import com.example.data.local.PlanSubscriptionStatus
import com.example.data.local.RewardPlanEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserPlanSubscriptionEntity
import com.example.data.local.UserRole
import com.example.data.local.UserStatus
import com.example.data.local.WithdrawalRequestEntity
import com.example.data.local.WithdrawalStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonButtonStyle
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.components.UpiQrDisplay
import com.example.ui.components.formatDateTime
import com.example.ui.components.formatInr
import com.example.ui.components.formatInrDetailed
import com.example.ui.state.AdminReportSummary
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    reportSummary: AdminReportSummary,
    users: List<UserEntity>,
    deposits: List<DepositRequestEntity>,
    withdrawals: List<WithdrawalRequestEntity>,
    plans: List<RewardPlanEntity>,
    subscriptions: List<UserPlanSubscriptionEntity>,
    ledger: List<LedgerTransactionEntity>,
    appConfig: AppConfigEntity,
    isBusy: Boolean,
    decryptUpi: (String) -> String,
    decryptUtr: (String) -> String,
    onVerifyDeposit: (depositId: String, note: String) -> Unit,
    onRejectDeposit: (depositId: String, reason: String) -> Unit,
    onApproveWithdrawal: (withdrawalId: String, payoutRef: String, note: String) -> Unit,
    onRejectWithdrawal: (withdrawalId: String, reason: String) -> Unit,
    onSetUserStatus: (uid: String, status: String) -> Unit,
    onSavePlan: (id: String?, title: String, priceText: String, ratePercent: Double, cycleDays: Int, desc: String, isActive: Boolean) -> Unit,
    onSettleSubscription: (subId: String) -> Unit,
    onUpdateConfig: (upiId: String, merchantName: String, telegram: String, hours: String, notice: String, gatewayUrl: String) -> Unit,
    onSaveCustomQr: (Uri) -> Unit,
    onClearCustomQr: () -> Unit,
    onChangeAdminPin: (currentPin: String, newPin: String) -> Unit,
    onLockAdmin: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val tabs = listOf(
        "Reports",
        "Deposits (${reportSummary.pendingDepositsCount})",
        "Withdrawals (${reportSummary.pendingWithdrawalsCount})",
        "Plans",
        "Users",
        "UPI QR & Support"
    )
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            TopAppBar(
                title = { Text("Owner Admin Dashboard", color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = onLockAdmin, modifier = Modifier.testTag("admin_lock_button")) {
                        Icon(Icons.Outlined.Lock, contentDescription = "Lock Admin Session", tint = WarningAmber)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MidnightNavy)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MidnightNavy,
                contentColor = NeonCyan,
                edgePadding = 12.dp
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                color = if (selectedTab == idx) NeonCyan else TextSecondary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        modifier = Modifier.testTag("admin_tab_$idx")
                    )
                }
            }

            when (selectedTab) {
                0 -> AdminReportsTab(
                    summary = reportSummary,
                    subscriptions = subscriptions,
                    ledger = ledger,
                    onSettleSubscription = onSettleSubscription
                )
                1 -> AdminDepositsTab(
                    deposits = deposits,
                    decryptUtr = decryptUtr,
                    onVerifyDeposit = onVerifyDeposit,
                    onRejectDeposit = onRejectDeposit
                )
                2 -> AdminWithdrawalsTab(
                    withdrawals = withdrawals,
                    decryptUpi = decryptUpi,
                    onApproveWithdrawal = onApproveWithdrawal,
                    onRejectWithdrawal = onRejectWithdrawal
                )
                3 -> AdminPlansTab(
                    plans = plans,
                    isBusy = isBusy,
                    onSavePlan = onSavePlan
                )
                4 -> AdminUsersTab(
                    users = users,
                    onSetUserStatus = onSetUserStatus
                )
                5 -> AdminConfigTab(
                    appConfig = appConfig,
                    isBusy = isBusy,
                    onUpdateConfig = onUpdateConfig,
                    onSaveCustomQr = onSaveCustomQr,
                    onClearCustomQr = onClearCustomQr,
                    onChangeAdminPin = onChangeAdminPin
                )
            }
        }
    }
}

@Composable
private fun AdminReportsTab(
    summary: AdminReportSummary,
    subscriptions: List<UserPlanSubscriptionEntity>,
    ledger: List<LedgerTransactionEntity>,
    onSettleSubscription: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(accentStart = NeonCyan, accentEnd = NeonGreen) {
                Text("Platform Financial Report", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(10.dp))
                ReportMetricRow("Total Registered Users", summary.totalUsers.toString())
                ReportMetricRow("Verified Deposits Volume", formatInrDetailed(summary.verifiedDepositsPaise))
                ReportMetricRow("Pending Deposits", "${summary.pendingDepositsCount} (${formatInrDetailed(summary.pendingDepositsPaise)})")
                ReportMetricRow("Approved Withdrawals", formatInrDetailed(summary.approvedWithdrawalsPaise))
                ReportMetricRow("Pending Withdrawals", "${summary.pendingWithdrawalsCount} (${formatInrDetailed(summary.pendingWithdrawalsPaise)})")
                ReportMetricRow("Active Reward Plans", summary.activeSubscriptionsCount.toString())
                ReportMetricRow("Total Rewards Credited", formatInrDetailed(summary.totalRewardsCreditedPaise))
            }
        }

        val activeSubs = subscriptions.filter { it.status == PlanSubscriptionStatus.ACTIVE }
        if (activeSubs.isNotEmpty()) {
            item {
                Text("Active Plan Cycles (Settle 8% Reward)", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
            }
            items(activeSubs, key = { it.id }) { sub ->
                GlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${sub.planTitle} • ${formatInr(sub.principalPaise)}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Eligible 8% Reward: ${formatInrDetailed(sub.eligibleRewardPaise)}", style = MaterialTheme.typography.bodyMedium, color = NeonGreen)
                            Text(formatDateTime(sub.activatedAtMillis), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Button(
                            onClick = { onSettleSubscription(sub.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = ObsidianBlack),
                            modifier = Modifier.testTag("admin_settle_plan_${sub.id}")
                        ) {
                            Text("Credit 8%")
                        }
                    }
                }
            }
        }

        item {
            Text("Recent Transaction Ledger", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
        if (ledger.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Check,
                    title = "No Ledger Activity",
                    message = "Verified deposits, plan rewards, and withdrawals will appear in the report."
                )
            }
        } else {
            items(ledger.take(30), key = { it.id }) { entry ->
                LedgerRowCard(entry)
            }
        }
    }
}

@Composable
private fun ReportMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
    }
}

@Composable
private fun AdminDepositsTab(
    deposits: List<DepositRequestEntity>,
    decryptUtr: (String) -> String,
    onVerifyDeposit: (String, String) -> Unit,
    onRejectDeposit: (String, String) -> Unit
) {
    var rejectTarget by remember { mutableStateOf<DepositRequestEntity?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (deposits.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Check,
                    title = "No Deposit Transactions",
                    message = "User UPI deposit references awaiting verification will appear here."
                )
            }
        } else {
            items(deposits, key = { it.id }) { dep ->
                val rawUtr = remember(dep.encryptedUtrRef) { decryptUtr(dep.encryptedUtrRef) }
                GlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(formatInrDetailed(dep.amountPaise), style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("${dep.userName} (${dep.userEmail})", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Text("UTR: $rawUtr", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            Text(formatDateTime(dep.createdAtMillis), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        StatusPill(status = dep.status)
                    }
                    if (dep.status == DepositStatus.PENDING_VERIFICATION) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onVerifyDeposit(dep.id, "Verified against UPI statement") },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = ObsidianBlack),
                                modifier = Modifier.weight(1f).testTag("admin_verify_deposit_${dep.id}")
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Verify & Credit")
                            }
                            OutlinedButton(
                                onClick = { rejectTarget = dep; rejectReason = "" },
                                modifier = Modifier.weight(1f).testTag("admin_reject_deposit_${dep.id}")
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = null, tint = ErrorCoral, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reject", color = ErrorCoral)
                            }
                        }
                    }
                }
            }
        }
    }

    rejectTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            containerColor = MidnightNavy,
            title = { Text("Reject Deposit", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = rejectReason,
                    onValueChange = { rejectReason = it },
                    label = { Text("Rejection Reason") },
                    colors = apexTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRejectDeposit(target.id, rejectReason)
                    rejectTarget = null
                }) { Text("Confirm Reject", color = ErrorCoral) }
            },
            dismissButton = {
                TextButton(onClick = { rejectTarget = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun AdminWithdrawalsTab(
    withdrawals: List<WithdrawalRequestEntity>,
    decryptUpi: (String) -> String,
    onApproveWithdrawal: (String, String, String) -> Unit,
    onRejectWithdrawal: (String, String) -> Unit
) {
    var approveTarget by remember { mutableStateOf<WithdrawalRequestEntity?>(null) }
    var payoutRef by remember { mutableStateOf("") }
    var rejectTarget by remember { mutableStateOf<WithdrawalRequestEntity?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (withdrawals.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Check,
                    title = "No Withdrawal Requests",
                    message = "Pending, approved, and rejected withdrawal requests appear here."
                )
            }
        } else {
            items(withdrawals, key = { it.id }) { w ->
                val rawUpi = remember(w.encryptedUpiId) { decryptUpi(w.encryptedUpiId) }
                GlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(formatInrDetailed(w.amountPaise), style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("${w.userName} (${w.userEmail})", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Text("UPI: $rawUpi", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            Text(formatDateTime(w.createdAtMillis), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        StatusPill(status = w.status)
                    }
                    if (w.status == WithdrawalStatus.PENDING) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { approveTarget = w; payoutRef = "" },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = ObsidianBlack),
                                modifier = Modifier.weight(1f).testTag("admin_approve_withdrawal_${w.id}")
                            ) {
                                Text("Approve Payout")
                            }
                            OutlinedButton(
                                onClick = { rejectTarget = w; rejectReason = "" },
                                modifier = Modifier.weight(1f).testTag("admin_reject_withdrawal_${w.id}")
                            ) {
                                Text("Reject & Refund", color = ErrorCoral)
                            }
                        }
                    }
                }
            }
        }
    }

    approveTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { approveTarget = null },
            containerColor = MidnightNavy,
            title = { Text("Approve Withdrawal (${formatInrDetailed(target.amountPaise)})", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = payoutRef,
                    onValueChange = { payoutRef = it.uppercase() },
                    label = { Text("Bank / UPI Payout UTR Ref") },
                    colors = apexTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_payout_ref_input")
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onApproveWithdrawal(target.id, payoutRef, "Approved by owner")
                    approveTarget = null
                }) { Text("Confirm Approval", color = NeonGreen) }
            },
            dismissButton = {
                TextButton(onClick = { approveTarget = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    rejectTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            containerColor = MidnightNavy,
            title = { Text("Reject & Refund Withdrawal", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = rejectReason,
                    onValueChange = { rejectReason = it },
                    label = { Text("Reason (funds return to user available balance)") },
                    colors = apexTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRejectWithdrawal(target.id, rejectReason)
                    rejectTarget = null
                }) { Text("Reject & Refund", color = ErrorCoral) }
            },
            dismissButton = {
                TextButton(onClick = { rejectTarget = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun AdminPlansTab(
    plans: List<RewardPlanEntity>,
    isBusy: Boolean,
    onSavePlan: (id: String?, title: String, priceText: String, ratePercent: Double, cycleDays: Int, desc: String, isActive: Boolean) -> Unit
) {
    var editingPlan by remember { mutableStateOf<RewardPlanEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NeonGradientButton(
                text = "Add New Reward Plan",
                onClick = { showCreateDialog = true },
                icon = Icons.Outlined.Add,
                testTag = "admin_add_plan_button",
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(plans, key = { it.id }) { plan ->
            GlassCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${plan.title} • ${formatInr(plan.pricePaise)}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("${plan.rewardRatePercent}% reward • ${plan.cycleDays} days", style = MaterialTheme.typography.bodyMedium, color = NeonGreen)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = plan.isActive,
                            onCheckedChange = { active ->
                                onSavePlan(
                                    plan.id,
                                    plan.title,
                                    (plan.pricePaise / 100.0).toString(),
                                    plan.rewardRatePercent,
                                    plan.cycleDays,
                                    plan.description,
                                    active
                                )
                            }
                        )
                        IconButton(onClick = { editingPlan = plan }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit plan", tint = NeonCyan)
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingPlan != null) {
        val target = editingPlan
        var title by remember(target) { mutableStateOf(target?.title ?: "") }
        var price by remember(target) { mutableStateOf(target?.let { (it.pricePaise / 100L).toString() } ?: "") }
        var rate by remember(target) { mutableStateOf(target?.rewardRatePercent?.toString() ?: "8.0") }
        var days by remember(target) { mutableStateOf(target?.cycleDays?.toString() ?: "30") }
        var desc by remember(target) { mutableStateOf(target?.description ?: "") }

        AlertDialog(
            onDismissRequest = { editingPlan = null; showCreateDialog = false },
            containerColor = MidnightNavy,
            title = { Text(if (target == null) "Create Reward Plan" else "Edit ${target.title}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Plan Title") }, colors = apexTextFieldColors())
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Amount (INR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = apexTextFieldColors())
                    OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("Reward Rate (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = apexTextFieldColors())
                    OutlinedTextField(value = days, onValueChange = { days = it }, label = { Text("Cycle Days") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = apexTextFieldColors())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, colors = apexTextFieldColors())
                }
            },
            confirmButton = {
                NeonGradientButton(
                    text = "Save Plan",
                    onClick = {
                        onSavePlan(
                            target?.id,
                            title,
                            price,
                            rate.toDoubleOrNull() ?: 8.0,
                            days.toIntOrNull() ?: 30,
                            desc,
                            target?.isActive ?: true
                        )
                        editingPlan = null
                        showCreateDialog = false
                    },
                    isLoading = isBusy,
                    testTag = "admin_save_plan_confirm",
                    modifier = Modifier.widthIn(min = 120.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { editingPlan = null; showCreateDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AdminUsersTab(
    users: List<UserEntity>,
    onSetUserStatus: (String, String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(users, key = { it.uid }) { user ->
            GlassCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.fullName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(user.email, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text(
                            text = "Avail: ${formatInrDetailed(user.availableBalancePaise)} • Pend: ${formatInrDetailed(user.pendingBalancePaise)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        StatusPill(status = if (user.role == UserRole.OWNER_ADMIN) "OWNER" else user.status)
                        if (user.role != UserRole.OWNER_ADMIN) {
                            Spacer(Modifier.height(6.dp))
                            val nextStatus = if (user.status == UserStatus.ACTIVE) UserStatus.SUSPENDED else UserStatus.ACTIVE
                            TextButton(
                                onClick = { onSetUserStatus(user.uid, nextStatus) },
                                modifier = Modifier.testTag("admin_toggle_user_${user.uid}")
                            ) {
                                Icon(Icons.Outlined.Block, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (user.status == UserStatus.ACTIVE) "Suspend" else "Reactivate",
                                    color = WarningAmber
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminConfigTab(
    appConfig: AppConfigEntity,
    isBusy: Boolean,
    onUpdateConfig: (upiId: String, merchantName: String, telegram: String, hours: String, notice: String, gatewayUrl: String) -> Unit,
    onSaveCustomQr: (Uri) -> Unit,
    onClearCustomQr: () -> Unit,
    onChangeAdminPin: (currentPin: String, newPin: String) -> Unit
) {
    var merchantUpi by remember(appConfig.merchantUpiId) { mutableStateOf(appConfig.merchantUpiId) }
    var merchantName by remember(appConfig.merchantName) { mutableStateOf(appConfig.merchantName) }
    var telegram by remember(appConfig.telegramHandle) { mutableStateOf(appConfig.telegramHandle) }
    var supportHours by remember(appConfig.supportHours) { mutableStateOf(appConfig.supportHours) }
    var supportNotice by remember(appConfig.supportNotice) { mutableStateOf(appConfig.supportNotice) }
    var gatewayUrl by remember(appConfig.gatewayVerifyUrl) { mutableStateOf(appConfig.gatewayVerifyUrl) }

    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmNewPin by remember { mutableStateOf("") }
    var showPinFields by remember { mutableStateOf(false) }
    var pinValidationError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) onSaveCustomQr(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GlassCard(accentStart = NeonCyan, accentEnd = NeonPurple) {
                Text("UPI QR Code Management", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(12.dp))
                UpiQrDisplay(
                    merchantUpiId = merchantUpi,
                    merchantName = merchantName,
                    customQrImagePath = appConfig.customQrImagePath
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonGradientButton(
                        text = "Upload Custom QR",
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        icon = Icons.Outlined.Image,
                        style = NeonButtonStyle.PURPLE_CYAN,
                        testTag = "admin_upload_qr_button",
                        modifier = Modifier.weight(1f)
                    )
                    if (appConfig.customQrImagePath != null) {
                        OutlinedButton(
                            onClick = onClearCustomQr,
                            modifier = Modifier.height(52.dp).testTag("admin_clear_qr_button")
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove custom QR", tint = ErrorCoral)
                        }
                    }
                }
            }
        }

        item {
            GlassCard {
                Text("UPI, Gateway & Support Settings", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = merchantUpi,
                    onValueChange = { merchantUpi = it.trim() },
                    label = { Text("Merchant UPI ID (e.g., business@okicici)") },
                    singleLine = true,
                    colors = apexTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_merchant_upi_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = merchantName,
                    onValueChange = { merchantName = it },
                    label = { Text("Merchant Display Name") },
                    singleLine = true,
                    colors = apexTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = gatewayUrl,
                    onValueChange = { gatewayUrl = it },
                    label = { Text("Payment Verification HTTPS Endpoint (Optional)") },
                    singleLine = true,
                    colors = apexTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = telegram,
                    onValueChange = { telegram = it },
                    label = { Text("Telegram Support Handle") },
                    singleLine = true,
                    colors = apexTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_telegram_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = supportHours,
                    onValueChange = { supportHours = it },
                    label = { Text("Support Hours") },
                    singleLine = true,
                    colors = apexTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = supportNotice,
                    onValueChange = { supportNotice = it },
                    label = { Text("Customer Support Notice") },
                    colors = apexTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                NeonGradientButton(
                    text = "Save Payment & Support Config",
                    onClick = {
                        onUpdateConfig(merchantUpi, merchantName, telegram, supportHours, supportNotice, gatewayUrl)
                    },
                    isLoading = isBusy,
                    testTag = "admin_save_config_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            GlassCard(accentStart = NeonPurple, accentEnd = NeonCyan) {
                Text("Change Admin PIN / Password", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Protect hidden Admin Panel access with a secret PIN or Password (minimum 6 characters).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { currentPin = it; pinValidationError = null },
                    label = { Text("Current Admin PIN / Password") },
                    singleLine = true,
                    visualTransformation = if (showPinFields) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPinFields = !showPinFields }) {
                            Icon(
                                imageVector = if (showPinFields) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = "Toggle PIN visibility",
                                tint = TextSecondary
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = apexTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_current_pin_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it; pinValidationError = null },
                    label = { Text("New Admin PIN / Password (min 6 chars)") },
                    singleLine = true,
                    visualTransformation = if (showPinFields) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = apexTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_new_pin_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = confirmNewPin,
                    onValueChange = { confirmNewPin = it; pinValidationError = null },
                    label = { Text("Confirm New PIN / Password") },
                    singleLine = true,
                    visualTransformation = if (showPinFields) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = apexTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_confirm_new_pin_input")
                )
                if (pinValidationError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = pinValidationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorCoral
                    )
                }
                Spacer(Modifier.height(14.dp))
                NeonGradientButton(
                    text = "Update Admin PIN / Password",
                    onClick = {
                        val trimmedNew = newPin.trim()
                        val trimmedConfirm = confirmNewPin.trim()
                        when {
                            currentPin.isBlank() -> pinValidationError = "Enter your current Admin PIN / Password."
                            trimmedNew.length < 6 -> pinValidationError = "New PIN / Password must be at least 6 characters."
                            trimmedNew != trimmedConfirm -> pinValidationError = "New PIN / Password entries do not match."
                            else -> {
                                onChangeAdminPin(currentPin.trim(), trimmedNew)
                                currentPin = ""
                                newPin = ""
                                confirmNewPin = ""
                                pinValidationError = null
                            }
                        }
                    },
                    isLoading = isBusy,
                    style = NeonButtonStyle.PURPLE_CYAN,
                    testTag = "admin_change_pin_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Redeem
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AppConfigEntity
import com.example.data.local.DepositRequestEntity
import com.example.data.local.DepositStatus
import com.example.data.local.RewardPlanEntity
import com.example.data.local.UserEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonButtonStyle
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.UpiQrDisplay
import com.example.ui.components.formatDateTime
import com.example.ui.components.formatInr
import com.example.ui.components.formatInrDetailed
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DepositScreen(
    appConfig: AppConfigEntity,
    deposits: List<DepositRequestEntity>,
    isBusy: Boolean,
    onSubmitDeposit: (amountText: String, utrRef: String) -> Unit,
    onShowMessage: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    var amountText by rememberSaveable { mutableStateOf("") }
    var utrRef by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. UPI QR Card
        item {
            GlassCard(accentStart = NeonCyan, accentEnd = NeonGreen) {
                SectionHeader(
                    title = "Scan & Pay via UPI",
                    subtitle = "Merchant: ${appConfig.merchantName}"
                )
                Spacer(Modifier.height(16.dp))

                UpiQrDisplay(
                    merchantUpiId = appConfig.merchantUpiId,
                    merchantName = appConfig.merchantName,
                    customQrImagePath = appConfig.customQrImagePath
                )

                Spacer(Modifier.height(14.dp))

                if (appConfig.merchantUpiId.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianBlack.copy(alpha = 0.5f))
                            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Official UPI ID", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = appConfig.merchantUpiId,
                                style = MaterialTheme.typography.titleMedium,
                                color = NeonCyan
                            )
                        }
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("UPI ID", appConfig.merchantUpiId))
                                onShowMessage("Merchant UPI ID copied.", false)
                            },
                            modifier = Modifier.testTag("deposit_copy_upi_button")
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy UPI ID", tint = NeonCyan)
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {
                            val amountParam = amountText.trim().toDoubleOrNull()?.takeIf { it > 0 }?.let { "&am=$it" } ?: ""
                            val upiUri = Uri.parse(
                                "upi://pay?pa=${Uri.encode(appConfig.merchantUpiId)}" +
                                    "&pn=${Uri.encode(appConfig.merchantName)}$amountParam&cu=INR"
                            )
                            val intent = Intent(Intent.ACTION_VIEW, upiUri)
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                onShowMessage("No UPI app detected. Scan the QR code from your UPI app.", true)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("deposit_open_upi_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open UPI App to Pay", color = NeonCyan)
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianBlack.copy(alpha = 0.5f))
                            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Scan & Pay with Any UPI App", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                            Text(
                                text = "Use Navi, GPay, PhonePe, or Paytm to scan the QR above, then submit your 12-digit UTR below. (Owner can also set a copyable UPI ID in Owner Portal.)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // 2. Payment Instructions
        item {
            GlassCard(accentStart = NeonPurple, accentEnd = NeonCyan) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Payment Verification Rules", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Spacer(Modifier.height(8.dp))
                val steps = listOf(
                    "1. Scan the QR code or pay to the configured Merchant UPI ID above.",
                    "2. Copy your 10–24 character UPI UTR / Payment Reference ID from your bank receipt.",
                    "3. Submit the exact amount and UTR below. Duplicate UTRs are automatically blocked.",
                    "4. Balance updates ONLY after genuine gateway or owner verification. Unverified deposits stay Pending."
                )
                steps.forEach { step ->
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }

        // 3. Submit UTR Reference Form
        item {
            GlassCard {
                Text("Submit Payment Reference", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Deposit Amount (INR, min ₹100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = apexTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deposit_amount_input")
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = utrRef,
                    onValueChange = { utrRef = it.uppercase() },
                    label = { Text("UPI UTR / Transaction Reference ID") },
                    singleLine = true,
                    colors = apexTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deposit_utr_input")
                )
                Spacer(Modifier.height(16.dp))
                NeonGradientButton(
                    text = "Submit for Payment Verification",
                    onClick = {
                        onSubmitDeposit(amountText, utrRef)
                        amountText = ""
                        utrRef = ""
                    },
                    isLoading = isBusy,
                    icon = Icons.Outlined.VerifiedUser,
                    testTag = "deposit_submit_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 4. Deposit Verification History
        item {
            SectionHeader(
                title = "Deposit Verification History",
                subtitle = "Unverified deposits are never marked successful"
            )
            Spacer(Modifier.height(8.dp))
            if (deposits.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.ReceiptLong,
                    title = "No Deposit Submissions",
                    message = "Your submitted UPI payment references and their verification status will appear here."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    deposits.forEach { dep ->
                        GlassCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = formatInrDetailed(dep.amountPaise),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Ref: ${dep.maskedUtrRef} • ${formatDateTime(dep.createdAtMillis)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                StatusPill(status = dep.status)
                            }
                            if (dep.adminNote.isNotBlank() || dep.gatewayResponseMessage.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = dep.adminNote.ifBlank { dep.gatewayResponseMessage },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (dep.status == DepositStatus.REJECTED) ErrorCoral else TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RewardPlansScreen(
    user: UserEntity,
    plans: List<RewardPlanEntity>,
    isBusy: Boolean,
    initialSelectedPlan: RewardPlanEntity?,
    onActivatePlan: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var confirmPlan by remember { mutableStateOf(initialSelectedPlan) }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            TopAppBar(
                title = { Text("Rewards & Plans (8%)", color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("plans_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MidnightNavy)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard(accentStart = NeonPurple, accentEnd = NeonCyan) {
                    Text(
                        text = "Eligible Purchase Reward Terms (8%)",
                        style = MaterialTheme.typography.titleMedium,
                        color = NeonCyan
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Available Verified Balance: ${formatInrDetailed(user.availableBalancePaise)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonGreen
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Conditions: Plan activations use your verified Available Balance. An 8% eligible purchase reward applies upon qualifying cycle completion and transaction validation. Rewards are promotional rebates, NOT guaranteed investment returns, fixed income, or deposit interest.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            items(plans, key = { it.id }) { plan ->
                val rewardPaise = (plan.pricePaise * (plan.rewardRatePercent / 100.0)).toLong()
                val canAfford = user.availableBalancePaise >= plan.pricePaise
                GlassCard(
                    accentStart = NeonCyan,
                    accentEnd = NeonPurple,
                    modifier = Modifier.testTag("plan_card_${plan.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(plan.title, style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                            Text(
                                text = formatInr(plan.pricePaise),
                                style = MaterialTheme.typography.headlineLarge,
                                color = TextPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${plan.rewardRatePercent.toInt()}% Purchase Reward",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonGreen
                            )
                            Text(
                                text = "Eligible: +${formatInrDetailed(rewardPaise)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(plan.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Cycle: ${plan.cycleDays} days • ${plan.termsSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Spacer(Modifier.height(14.dp))
                    NeonGradientButton(
                        text = if (canAfford) "Activate ${formatInr(plan.pricePaise)} Plan" else "Insufficient Verified Balance",
                        onClick = { confirmPlan = plan },
                        enabled = canAfford,
                        style = if (canAfford) NeonButtonStyle.PURPLE_CYAN else NeonButtonStyle.OUTLINE_SUBTLE,
                        icon = Icons.Outlined.Redeem,
                        testTag = "activate_plan_${plan.id}",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    confirmPlan?.let { selected ->
        val rewardPaise = (selected.pricePaise * (selected.rewardRatePercent / 100.0)).toLong()
        AlertDialog(
            onDismissRequest = { confirmPlan = null },
            containerColor = DeepNavySurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircleOutline, contentDescription = null, tint = NeonGreen)
                    Spacer(Modifier.width(8.dp))
                    Text("Confirm ${selected.title} Plan")
                }
            },
            text = {
                Text(
                    "Activate ${selected.title} for ${formatInr(selected.pricePaise)} from your verified Available Balance?\n\n" +
                        "Eligible 8% purchase reward: ${formatInrDetailed(rewardPaise)} upon qualifying ${selected.cycleDays}-day cycle completion. Not a guaranteed return."
                )
            },
            confirmButton = {
                NeonGradientButton(
                    text = "Confirm Activation",
                    onClick = {
                        onActivatePlan(selected.id)
                        confirmPlan = null
                    },
                    isLoading = isBusy,
                    testTag = "confirm_activate_plan_button",
                    modifier = Modifier.widthIn(min = 150.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmPlan = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

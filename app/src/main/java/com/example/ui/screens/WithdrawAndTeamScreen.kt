package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallMade
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Redeem
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.example.data.local.ReferralRecordEntity
import com.example.data.local.ReferralStatus
import com.example.data.local.UserEntity
import com.example.data.local.WithdrawalRequestEntity
import com.example.data.local.WithdrawalStatus
import com.example.security.CryptoVault
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonButtonStyle
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDateTime
import com.example.ui.components.formatInrDetailed
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WithdrawScreen(
    user: UserEntity,
    withdrawals: List<WithdrawalRequestEntity>,
    isBusy: Boolean,
    onSubmitWithdrawal: (upiId: String, amountText: String) -> Unit
) {
    val savedDecryptedUpi = remember(user.encryptedSavedUpiId) {
        user.encryptedSavedUpiId?.let { CryptoVault.decrypt(it) } ?: ""
    }
    var upiId by rememberSaveable(savedDecryptedUpi) { mutableStateOf(savedDecryptedUpi) }
    var amountText by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GlassCard(accentStart = NeonPurple, accentEnd = NeonCyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Withdrawable Balance", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = formatInrDetailed(user.availableBalancePaise),
                            style = MaterialTheme.typography.headlineLarge,
                            color = NeonGreen
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.AccountBalance,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Pending Review: ${formatInrDetailed(user.pendingBalancePaise)} • All withdrawals are reviewed by the platform owner before payout.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        item {
            GlassCard {
                Text("Request UPI Withdrawal", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = upiId,
                    onValueChange = { upiId = it.trim() },
                    label = { Text("Your UPI ID (e.g., name@okaxis)") },
                    singleLine = true,
                    colors = apexTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_upi_input")
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (INR, min ₹100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = apexTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_amount_input")
                )
                Spacer(Modifier.height(16.dp))
                NeonGradientButton(
                    text = "Submit Withdrawal Request",
                    onClick = {
                        onSubmitWithdrawal(upiId, amountText)
                        amountText = ""
                    },
                    isLoading = isBusy,
                    icon = Icons.AutoMirrored.Outlined.CallMade,
                    style = NeonButtonStyle.PURPLE_CYAN,
                    testTag = "withdraw_submit_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            SectionHeader(
                title = "Withdrawal Request History",
                subtitle = "Admin-reviewed payout statuses"
            )
            Spacer(Modifier.height(8.dp))
            if (withdrawals.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.History,
                    title = "No Withdrawal Requests",
                    message = "Your Pending, Approved, and Rejected withdrawal requests will appear here."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    withdrawals.forEach { w ->
                        GlassCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = formatInrDetailed(w.amountPaise),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "UPI: ${w.maskedUpiId} • ${formatDateTime(w.createdAtMillis)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                StatusPill(status = w.status)
                            }
                            if (w.payoutRef.isNotBlank() || w.adminNote.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                val detail = buildString {
                                    if (w.payoutRef.isNotBlank()) append("Payout Ref: ${w.payoutRef}")
                                    if (w.adminNote.isNotBlank()) {
                                        if (isNotEmpty()) append(" • ")
                                        append(w.adminNote)
                                    }
                                }
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (w.status == WithdrawalStatus.REJECTED) ErrorCoral else NeonGreen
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
fun TeamScreen(
    user: UserEntity,
    referrals: List<ReferralRecordEntity>,
    onShowMessage: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val qualifiedCount = referrals.count { it.status == ReferralStatus.QUALIFIED }
    val totalReferralRewards = referrals.sumOf { it.rewardPaise }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GlassCard(accentStart = NeonCyan, accentEnd = NeonGreen) {
                Text("Invite & Referral Program", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Earn an eligible 2% referral reward when an invited member activates and completes a verified reward plan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianBlack.copy(alpha = 0.55f))
                        .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Your Referral Code", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            text = user.referralCode,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = NeonCyan
                        )
                    }
                    IconButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Referral Code", user.referralCode))
                            onShowMessage("Referral code copied.", false)
                        },
                        modifier = Modifier.testTag("team_copy_code_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy referral code", tint = NeonCyan)
                    }
                }

                Spacer(Modifier.height(14.dp))

                NeonGradientButton(
                    text = "Invite Friends",
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Join PAYOLA for transparent purchase rewards! Use my referral code ${user.referralCode} when creating your account."
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Invite via"))
                    },
                    icon = Icons.Outlined.Share,
                    style = NeonButtonStyle.CYAN_GREEN,
                    testTag = "team_invite_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Team Statistics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TeamStatCard(
                    label = "Total Invited",
                    value = referrals.size.toString(),
                    icon = Icons.Outlined.Groups,
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                TeamStatCard(
                    label = "Qualified",
                    value = qualifiedCount.toString(),
                    icon = Icons.Outlined.GroupAdd,
                    accent = NeonPurple,
                    modifier = Modifier.weight(1f)
                )
                TeamStatCard(
                    label = "Earned",
                    value = formatInrDetailed(totalReferralRewards),
                    icon = Icons.Outlined.Redeem,
                    accent = NeonGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SectionHeader(
                title = "Referral History",
                subtitle = "Transparent qualification tracking"
            )
            Spacer(Modifier.height(8.dp))
            if (referrals.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.Groups,
                    title = "No Team Members Yet",
                    message = "Share your referral code using the Invite button above to build your team."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    referrals.forEach { rec ->
                        GlassCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rec.referredUserName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Joined ${formatDateTime(rec.createdAtMillis)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    StatusPill(status = rec.status)
                                    if (rec.rewardPaise > 0L) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "+${formatInrDetailed(rec.rewardPaise)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = NeonGreen
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamStatCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        accentStart = accent,
        accentEnd = accent,
        contentPadding = PaddingValues(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

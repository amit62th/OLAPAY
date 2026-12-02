package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.AppConfigEntity
import com.example.data.local.UserEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonButtonStyle
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDateTime
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProfileScreen(
    user: UserEntity,
    appConfig: AppConfigEntity,
    isAdminSessionActive: Boolean,
    hasAdminPin: Boolean,
    isBusy: Boolean,
    onOpenRewardPlans: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onUnlockOrSetupAdminPin: (pinOrPassword: String) -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    var showPrivacyDialog by rememberSaveable { mutableStateOf(false) }
    var showTermsDialog by rememberSaveable { mutableStateOf(false) }
    var showPinGateDialog by rememberSaveable { mutableStateOf(false) }
    var footerTapCount by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Account Card
        item {
            GlassCard(accentStart = NeonCyan, accentEnd = NeonPurple) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(NeonCyan, NeonPurple))),
                        contentAlignment = Alignment.Center
                    ) {
                        val initials = user.fullName.split(" ").filter { it.isNotBlank() }.take(2)
                            .joinToString("") { it.first().uppercase() }.ifBlank { "PA" }
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = ObsidianBlack
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.fullName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(user.email, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(status = user.status)
                            if (isAdminSessionActive) {
                                StatusPill(status = "ADMIN ACTIVE")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Referral Code: ${user.referralCode} • Member since ${formatDateTime(user.createdAtMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }

        // 2. Customer Support (@Datasalingapp)
        item {
            GlassCard(accentStart = NeonGreen, accentEnd = NeonCyan) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.SupportAgent, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Telegram Customer Support", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(appConfig.telegramHandle, style = MaterialTheme.typography.labelLarge, color = NeonGreen)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(appConfig.supportNotice, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Spacer(Modifier.height(4.dp))
                Text("Hours: ${appConfig.supportHours}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Spacer(Modifier.height(14.dp))
                NeonGradientButton(
                    text = "Open Telegram (${appConfig.telegramHandle})",
                    onClick = {
                        val handle = appConfig.telegramHandle.removePrefix("@").ifBlank { "Datasalingapp" }
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/$handle"))
                        try {
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            onShowMessage("Telegram app/browser unavailable. Contact @Datasalingapp directly.", true)
                        }
                    },
                    icon = Icons.Outlined.OpenInNew,
                    style = NeonButtonStyle.CYAN_GREEN,
                    testTag = "profile_open_telegram_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 3. Security, Privacy & Reward Terms
        item {
            GlassCard {
                Text("Security & Transparency", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(10.dp))

                ProfileLinkRow(
                    icon = Icons.Outlined.Description,
                    title = "Reward Plans & 8% Terms",
                    subtitle = "View all 7 tiers and transparent conditions",
                    testTag = "profile_reward_terms_row",
                    onClick = onOpenRewardPlans
                )
                ProfileLinkRow(
                    icon = Icons.Outlined.PrivacyTip,
                    title = "Privacy Policy",
                    subtitle = "How your data & payment IDs are encrypted",
                    testTag = "profile_privacy_policy_row",
                    onClick = { showPrivacyDialog = true }
                )
                ProfileLinkRow(
                    icon = Icons.Outlined.Lock,
                    title = "Reward Conditions & Disclosures",
                    subtitle = "Clear eligibility rules with zero hidden claims",
                    testTag = "profile_disclosures_row",
                    onClick = { showTermsDialog = true }
                )
            }
        }

        // 4. Sign Out & Discreet Version Footer (Hidden Admin Panel Trigger)
        item {
            NeonGradientButton(
                text = "Sign Out",
                onClick = onSignOut,
                icon = Icons.AutoMirrored.Outlined.Logout,
                style = NeonButtonStyle.OUTLINE_SUBTLE,
                testTag = "profile_sign_out_button",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .combinedClickable(
                        onLongClick = {
                            footerTapCount = 0
                            if (isAdminSessionActive) {
                                onOpenAdminDashboard()
                            } else {
                                showPinGateDialog = true
                            }
                        },
                        onClick = {
                            footerTapCount += 1
                            if (footerTapCount >= 5) {
                                footerTapCount = 0
                                if (isAdminSessionActive) {
                                    onOpenAdminDashboard()
                                } else {
                                    showPinGateDialog = true
                                }
                            }
                        }
                    )
                    .padding(vertical = 14.dp, horizontal = 16.dp)
                    .testTag("profile_hidden_admin_trigger"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "PAYOLA v1.0 • Encrypted Ledger",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = MidnightNavy,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Privacy & Data Security Policy") },
            text = {
                Text(
                    "• Credential Protection: Account passwords and admin PINs are salted and hashed using PBKDF2WithHmacSHA256. Plaintext secrets are never stored.\n\n" +
                        "• Encrypted Payment Details: UPI IDs and UTR payment references are encrypted at rest with AES-256-GCM backed by Android Keystore.\n\n" +
                        "• Fraud Prevention: Duplicate UTR hashes are blocked automatically. Balances update only after genuine payment verification.\n\n" +
                        "• Support: Contact ${appConfig.telegramHandle} for account or data deletion requests."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Close", color = NeonCyan)
                }
            }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            containerColor = MidnightNavy,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Transparent Reward Conditions") },
            text = {
                Text(
                    "• 8% Eligible Purchase Reward: Applies strictly to verified reward plan activations (₹350, ₹520, ₹1,000, ₹1,350, ₹1,600, ₹2,000, ₹2,600) upon qualifying cycle completion and transaction validation.\n\n" +
                        "• Non-Guaranteed Disclosure: Rewards are promotional purchase rebates, NOT guaranteed investment returns, fixed income, or interest on deposits.\n\n" +
                        "• Verification Policy: No unverified deposit is ever credited or shown as successful. Withdrawals require manual owner review."
                )
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) {
                    Text("Understood", color = NeonCyan)
                }
            }
        )
    }

    if (showPinGateDialog) {
        AdminPinGateDialog(
            hasAdminPin = hasAdminPin,
            isBusy = isBusy,
            onDismiss = { showPinGateDialog = false },
            onConfirmPin = { pin ->
                onUnlockOrSetupAdminPin(pin)
                showPinGateDialog = false
            }
        )
    }
}

@Composable
private fun AdminPinGateDialog(
    hasAdminPin: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmPin: (String) -> Unit
) {
    var pinOrPassword by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = NeonCyan)
                Spacer(Modifier.size(8.dp))
                Text(
                    text = if (hasAdminPin) "Admin Panel Access" else "Set Secret Admin PIN",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hasAdminPin) {
                        "Enter your secret Admin PIN or Password to unlock the Admin Panel."
                    } else {
                        "First-run setup: choose a secret Admin PIN or Password (min 6 characters) to protect the Admin Panel."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = pinOrPassword,
                    onValueChange = { pinOrPassword = it; validationError = null },
                    label = {
                        Text(if (hasAdminPin) "Enter Admin PIN / Password" else "Secret PIN / Password (min 6 chars)")
                    },
                    singleLine = true,
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPin = !showPin }) {
                            Icon(
                                imageVector = if (showPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = "Toggle PIN visibility",
                                tint = TextSecondary
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = apexTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_admin_pin_input")
                )
                if (!hasAdminPin) {
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { confirmPin = it; validationError = null },
                        label = { Text("Confirm Admin PIN / Password") },
                        singleLine = true,
                        visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = apexTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_admin_pin_confirm_input")
                    )
                }
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorCoral
                    )
                }
            }
        },
        confirmButton = {
            NeonGradientButton(
                text = if (hasAdminPin) "Unlock Admin" else "Set & Unlock",
                onClick = {
                    val trimmed = pinOrPassword.trim()
                    if (hasAdminPin) {
                        if (trimmed.isEmpty()) {
                            validationError = "Enter your Admin PIN / Password."
                        } else {
                            onConfirmPin(trimmed)
                        }
                    } else {
                        if (trimmed.length < 6) {
                            validationError = "PIN / Password must be at least 6 characters."
                        } else if (trimmed != confirmPin.trim()) {
                            validationError = "PIN / Password entries do not match."
                        } else {
                            onConfirmPin(trimmed)
                        }
                    }
                },
                isLoading = isBusy,
                testTag = "profile_admin_pin_confirm_button",
                modifier = Modifier.widthIn(min = 140.dp)
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun ProfileLinkRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

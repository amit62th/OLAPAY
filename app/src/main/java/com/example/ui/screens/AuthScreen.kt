package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Redeem
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonButtonStyle
import com.example.ui.components.NeonGradientButton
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuthScreen(
    isBusy: Boolean,
    hasAdminPin: Boolean,
    onSignIn: (email: String, password: String) -> Unit,
    onSignUp: (fullName: String, email: String, password: String, referralCode: String) -> Unit,
    onSetupHiddenAdmin: (fullName: String, email: String, pinOrPassword: String) -> Unit,
    onUnlockHiddenAdmin: (pinOrPassword: String) -> Unit
) {
    var isCreateMode by rememberSaveable { mutableStateOf(false) }
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var referralCode by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showHiddenAdminDialog by rememberSaveable { mutableStateOf(false) }
    var shieldTapCount by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MidnightNavy, ObsidianBlack, ObsidianBlack)
                )
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_vault_hero_1796227290219),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .alpha(0.32f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = CircleShape,
                        color = DeepNavySurface,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onLongClick = {
                                    shieldTapCount = 0
                                    showHiddenAdminDialog = true
                                },
                                onClick = {
                                    shieldTapCount += 1
                                    if (shieldTapCount >= 5) {
                                        shieldTapCount = 0
                                        showHiddenAdminDialog = true
                                    }
                                }
                            )
                            .testTag("hidden_admin_shield_trigger")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = "PAYOLA Security Shield",
                                tint = NeonCyan,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "PAYOLA",
                        style = MaterialTheme.typography.displayLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Transparent Finance & Purchase Rewards",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(22.dp))

                    // Mode Toggle Pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(DeepNavySurface)
                            .padding(4.dp)
                    ) {
                        val signInBg = if (!isCreateMode) NeonCyan.copy(alpha = 0.18f) else DeepNavySurface
                        val signUpBg = if (isCreateMode) NeonPurple.copy(alpha = 0.22f) else DeepNavySurface
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(signInBg)
                                .clickable { isCreateMode = false }
                                .testTag("auth_mode_signin")
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Sign In",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (!isCreateMode) NeonCyan else TextSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(signUpBg)
                                .clickable { isCreateMode = true }
                                .testTag("auth_mode_signup")
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Create Account",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isCreateMode) NeonCyan else TextSecondary
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    GlassCard {
                        AnimatedVisibility(visible = isCreateMode) {
                            Column {
                                OutlinedTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it },
                                    label = { Text("Full Name") },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Person, contentDescription = null, tint = NeonCyan)
                                    },
                                    singleLine = true,
                                    colors = apexTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_fullname_input")
                                )
                                Spacer(Modifier.height(12.dp))
                            }
                        }

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email Address") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Email, contentDescription = null, tint = NeonCyan)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = apexTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_email_input")
                        )

                        Spacer(Modifier.height(12.dp))

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(if (isCreateMode) "Password (min 8 chars)" else "Password") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = NeonCyan)
                            },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = "Toggle password visibility",
                                        tint = TextSecondary
                                    )
                                }
                            },
                            singleLine = true,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            colors = apexTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_password_input")
                        )

                        AnimatedVisibility(visible = isCreateMode) {
                            Column {
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = referralCode,
                                    onValueChange = { referralCode = it.uppercase() },
                                    label = { Text("Referral Code (Optional)") },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Redeem, contentDescription = null, tint = NeonGreen)
                                    },
                                    singleLine = true,
                                    colors = apexTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_referral_input")
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        NeonGradientButton(
                            text = if (isCreateMode) "Create Verified Account" else "Sign In Securely",
                            onClick = {
                                if (isCreateMode) {
                                    onSignUp(fullName, email, password, referralCode)
                                } else {
                                    onSignIn(email, password)
                                }
                            },
                            isLoading = isBusy,
                            style = if (isCreateMode) NeonButtonStyle.PURPLE_CYAN else NeonButtonStyle.CYAN_GREEN,
                            testTag = "auth_submit_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = "Sensitive credentials are salted & hashed (PBKDF2) and payment IDs are encrypted via Android Keystore. Rewards are promotional rebates on eligible purchases, not guaranteed investment returns.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }

    if (showHiddenAdminDialog) {
        HiddenAdminPinDialog(
            hasAdminPin = hasAdminPin,
            isBusy = isBusy,
            onDismiss = { showHiddenAdminDialog = false },
            onSetupHiddenAdmin = { name, mail, pin ->
                onSetupHiddenAdmin(name, mail, pin)
                showHiddenAdminDialog = false
            },
            onUnlockHiddenAdmin = { pin ->
                onUnlockHiddenAdmin(pin)
                showHiddenAdminDialog = false
            }
        )
    }
}

@Composable
private fun HiddenAdminPinDialog(
    hasAdminPin: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSetupHiddenAdmin: (fullName: String, email: String, pinOrPassword: String) -> Unit,
    onUnlockHiddenAdmin: (pinOrPassword: String) -> Unit
) {
    var ownerName by remember { mutableStateOf("") }
    var ownerEmail by remember { mutableStateOf("") }
    var pinOrPassword by remember { mutableStateOf("") }
    var confirmPinOrPassword by remember { mutableStateOf("") }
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
                    text = if (hasAdminPin) "Restricted Admin Access" else "Set Secret Admin PIN",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hasAdminPin) {
                        "Enter your secret Admin PIN or Password to unlock the administration panel."
                    } else {
                        "First-run setup: register the owner account and set a secret Admin PIN / Password (minimum 6 characters)."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                if (!hasAdminPin) {
                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it; validationError = null },
                        label = { Text("Owner Name") },
                        singleLine = true,
                        colors = apexTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_claim_name_input")
                    )
                    OutlinedTextField(
                        value = ownerEmail,
                        onValueChange = { ownerEmail = it; validationError = null },
                        label = { Text("Owner Email") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        colors = apexTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_email_input")
                    )
                }
                OutlinedTextField(
                    value = pinOrPassword,
                    onValueChange = { pinOrPassword = it; validationError = null },
                    label = {
                        Text(if (hasAdminPin) "Admin PIN / Password" else "Secret PIN / Password (min 6 chars)")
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
                        .testTag("admin_pin_input")
                )
                if (!hasAdminPin) {
                    OutlinedTextField(
                        value = confirmPinOrPassword,
                        onValueChange = { confirmPinOrPassword = it; validationError = null },
                        label = { Text("Confirm Secret PIN / Password") },
                        singleLine = true,
                        visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = apexTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_pin_confirm_input")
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
                            onUnlockHiddenAdmin(trimmed)
                        }
                    } else {
                        if (trimmed.length < 6) {
                            validationError = "PIN / Password must be at least 6 characters."
                        } else if (trimmed != confirmPinOrPassword.trim()) {
                            validationError = "PIN / Password entries do not match."
                        } else {
                            onSetupHiddenAdmin(ownerName, ownerEmail, trimmed)
                        }
                    }
                },
                isLoading = isBusy,
                testTag = "owner_auth_confirm_button",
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
fun apexTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NeonCyan,
    unfocusedBorderColor = GlassBorder,
    focusedLabelColor = NeonCyan,
    unfocusedLabelColor = TextSecondary,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = NeonCyan,
    focusedContainerColor = ObsidianBlack.copy(alpha = 0.45f),
    unfocusedContainerColor = ObsidianBlack.copy(alpha = 0.3f)
)

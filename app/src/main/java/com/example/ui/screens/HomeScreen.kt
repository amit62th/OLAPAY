package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallMade
import androidx.compose.material.icons.automirrored.outlined.CallReceived
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCard
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppConfigEntity
import com.example.data.local.LedgerTransactionEntity
import com.example.data.local.RewardPlanEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserPlanSubscriptionEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonButtonStyle
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDateTime
import com.example.ui.components.formatInr
import com.example.ui.components.formatInrDetailed
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassNavyCard
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@Composable
fun HomeScreen(
    user: UserEntity,
    appConfig: AppConfigEntity,
    plans: List<RewardPlanEntity>,
    subscriptions: List<UserPlanSubscriptionEntity>,
    ledger: List<LedgerTransactionEntity>,
    onDepositClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    onViewAllPlansClick: () -> Unit,
    onSelectPlanClick: (RewardPlanEntity) -> Unit,
    onOpenSupportClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    val activePlanPrincipal = subscriptions
        .filter { it.status == "ACTIVE" }
        .sumOf { it.principalPaise }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. User Profile Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onProfileClick)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(NeonCyan, NeonPurple))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val initials = user.fullName
                            .split(" ")
                            .filter { it.isNotBlank() }
                            .take(2)
                            .joinToString("") { it.first().uppercase() }
                            .ifBlank { "AV" }
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ObsidianBlack
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = user.fullName,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = NeonGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Code: ${user.referralCode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = GlassNavyCard,
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(1.dp, GlassBorder, CircleShape)
                        .clickable(onClick = onOpenSupportClick)
                        .testTag("home_support_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SupportAgent,
                            contentDescription = "Customer Support",
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = appConfig.telegramHandle,
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                }
            }
        }

        // 2. Total / Available / Pending Balance Hero Card
        item {
            val heroShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(GlassNavyCard, DeepNavySurface)
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(listOf(NeonCyan.copy(0.6f), NeonPurple.copy(0.55f), NeonGreen.copy(0.5f))),
                        shape = heroShape
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_vault_hero_1796227290219),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.35f)
                )

                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Total Verified Balance",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = ObsidianBlack.copy(alpha = 0.55f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = NeonGreen,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Encrypted",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonGreen
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = formatInrDetailed(user.totalBalancePaise),
                        style = MaterialTheme.typography.displayLarge,
                        color = TextPrimary,
                        modifier = Modifier.testTag("home_total_balance")
                    )

                    if (activePlanPrincipal > 0L) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Includes ${formatInr(activePlanPrincipal)} in active reward plans",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NeonCyan
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Split Available & Pending Balance
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BalanceSubPill(
                            label = "Available Balance",
                            value = formatInrDetailed(user.availableBalancePaise),
                            accent = NeonGreen,
                            icon = Icons.Outlined.Payments,
                            testTag = "home_available_balance",
                            modifier = Modifier.weight(1f)
                        )
                        BalanceSubPill(
                            label = "Pending Balance",
                            value = formatInrDetailed(user.pendingBalancePaise),
                            accent = WarningAmber,
                            icon = Icons.Outlined.HourglassTop,
                            testTag = "home_pending_balance",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    // Deposit & Withdraw Primary Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NeonGradientButton(
                            text = "Deposit",
                            onClick = onDepositClick,
                            icon = Icons.Outlined.AddCard,
                            style = NeonButtonStyle.CYAN_GREEN,
                            testTag = "home_deposit_button",
                            modifier = Modifier.weight(1f)
                        )
                        NeonGradientButton(
                            text = "Withdraw",
                            onClick = onWithdrawClick,
                            icon = Icons.AutoMirrored.Outlined.CallMade,
                            style = NeonButtonStyle.PURPLE_CYAN,
                            testTag = "home_withdraw_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Available Reward Plans (8% Eligible Purchase Rewards)
        item {
            SectionHeader(
                title = "Available Reward Plans",
                subtitle = "8% eligible purchase rewards • transparent terms",
                actionLabel = "See All",
                onActionClick = onViewAllPlansClick
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(plans, key = { it.id }) { plan ->
                    val rewardPaise = (plan.pricePaise * (plan.rewardRatePercent / 100.0)).toLong()
                    GlassCard(
                        modifier = Modifier
                            .widthIn(min = 188.dp, max = 200.dp)
                            .testTag("home_plan_card_${plan.id}"),
                        accentStart = NeonPurple,
                        accentEnd = NeonCyan,
                        onClick = { onSelectPlanClick(plan) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = plan.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan
                            )
                            Surface(
                                shape = CircleShape,
                                color = NeonGreen.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${plan.rewardRatePercent.toInt()}% Reward",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = formatInr(plan.pricePaise),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Eligible rebate: ${formatInr(rewardPaise)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "${plan.cycleDays}-day qualifying cycle",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        // 4. Active Plan Progress (if any)
        if (subscriptions.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Your Reward Plans",
                    subtitle = "${subscriptions.size} recorded activation(s)"
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    subscriptions.take(3).forEach { sub ->
                        GlassCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${sub.planTitle} • ${formatInr(sub.principalPaise)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "8% Eligible Reward: ${formatInrDetailed(sub.eligibleRewardPaise)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NeonGreen
                                    )
                                }
                                StatusPill(status = sub.status)
                            }
                        }
                    }
                }
            }
        }

        // 5. Rewards & Income History
        item {
            SectionHeader(
                title = "Rewards & Income History",
                subtitle = "Earned total: ${formatInrDetailed(user.totalRewardsEarnedPaise)}"
            )
            Spacer(Modifier.height(8.dp))
            if (ledger.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.History,
                    title = "No Verified Transactions Yet",
                    message = "Verified UPI deposits, eligible 8% plan rewards, referral credits, and withdrawals will appear here."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ledger.take(15).forEach { entry ->
                        LedgerRowCard(entry)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun BalanceSubPill(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianBlack.copy(alpha = 0.55f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(12.dp)
            .testTag(testTag)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
    }
}

@Composable
fun LedgerRowCard(entry: LedgerTransactionEntity) {
    val accent = if (entry.isCredit) NeonGreen else NeonCyan
    val icon = if (entry.isCredit) Icons.AutoMirrored.Outlined.CallReceived else Icons.Outlined.AutoGraph
    GlassCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatDateTime(entry.createdAtMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = (if (entry.isCredit) "+" else "-") + formatInrDetailed(entry.amountPaise),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}

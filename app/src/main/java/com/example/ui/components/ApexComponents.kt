package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DepositStatus
import com.example.data.local.PlanSubscriptionStatus
import com.example.data.local.ReferralStatus
import com.example.data.local.WithdrawalStatus
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassNavyCard
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatInr(paise: Long): String {
    val rupees = paise / 100.0
    val format = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    format.maximumFractionDigits = if (paise % 100L == 0L) 0 else 2
    format.minimumFractionDigits = if (paise % 100L == 0L) 0 else 2
    return format.format(rupees)
}

fun formatInrDetailed(paise: Long): String {
    val rupees = paise / 100.0
    val format = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    format.maximumFractionDigits = 2
    format.minimumFractionDigits = 2
    return format.format(rupees)
}

fun formatDateTime(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    return sdf.format(Date(millis))
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentStart: Color = NeonCyan,
    accentEnd: Color = NeonPurple,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val baseModifier = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    GlassNavyCard.copy(alpha = 0.88f),
                    DeepNavySurface.copy(alpha = 0.92f)
                )
            )
        )
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    accentStart.copy(alpha = 0.35f),
                    GlassBorder.copy(alpha = 0.55f),
                    accentEnd.copy(alpha = 0.35f)
                )
            ),
            shape = shape
        )
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(contentPadding)

    Column(modifier = baseModifier, content = content)
}

enum class NeonButtonStyle {
    CYAN_GREEN,
    PURPLE_CYAN,
    OUTLINE_SUBTLE
}

@Composable
fun NeonGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
    icon: ImageVector? = null,
    style: NeonButtonStyle = NeonButtonStyle.CYAN_GREEN,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    val shape = RoundedCornerShape(14.dp)
    val gradient = when (style) {
        NeonButtonStyle.CYAN_GREEN -> Brush.horizontalGradient(listOf(NeonCyan, NeonGreen))
        NeonButtonStyle.PURPLE_CYAN -> Brush.horizontalGradient(listOf(NeonPurple, ElectricViolet, NeonCyan))
        NeonButtonStyle.OUTLINE_SUBTLE -> Brush.horizontalGradient(
            listOf(GlassNavyCard, DeepNavySurface)
        )
    }

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = if (style == NeonButtonStyle.OUTLINE_SUBTLE) TextPrimary else ObsidianBlack
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(52.dp)
            .testTag(testTag)
            .clip(shape)
            .background(
                brush = gradient,
                alpha = if (enabled) 1f else 0.45f
            )
            .let {
                if (style == NeonButtonStyle.OUTLINE_SUBTLE) {
                    it.border(1.dp, GlassBorder, shape)
                } else it
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = if (style == NeonButtonStyle.OUTLINE_SUBTLE) NeonCyan else ObsidianBlack
                )
            } else {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StatusPill(status: String, modifier: Modifier = Modifier) {
    val (bg, fg, label) = when (status) {
        DepositStatus.VERIFIED,
        WithdrawalStatus.APPROVED,
        PlanSubscriptionStatus.REWARD_CREDITED,
        ReferralStatus.QUALIFIED,
        "ACTIVE" -> Triple(NeonGreen.copy(alpha = 0.16f), NeonGreen, status.replace('_', ' '))

        DepositStatus.PENDING_VERIFICATION,
        WithdrawalStatus.PENDING,
        ReferralStatus.REGISTERED -> Triple(WarningAmber.copy(alpha = 0.16f), WarningAmber, status.replace('_', ' '))

        DepositStatus.REJECTED,
        WithdrawalStatus.REJECTED,
        "SUSPENDED" -> Triple(ErrorCoral.copy(alpha = 0.16f), ErrorCoral, status.replace('_', ' '))

        else -> Triple(NeonCyan.copy(alpha = 0.16f), NeonCyan, status.replace('_', ' '))
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = NeonCyan,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun UpiQrDisplay(
    merchantUpiId: String,
    merchantName: String,
    customQrImagePath: String?,
    modifier: Modifier = Modifier
) {
    val qrFile = remember(customQrImagePath) {
        customQrImagePath?.let { File(it) }?.takeIf { it.exists() }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(228.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(NeonCyan, NeonPurple, NeonGreen)),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            if (qrFile != null) {
                AsyncImage(
                    model = qrFile,
                    contentDescription = "Owner UPI Payment QR Code",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Fit
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_owner_upi_qr),
                    contentDescription = "PAYOLA Owner UPI QR Code",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

@Composable
private fun DeterministicUpiQrCanvas(
    payload: String,
    modifier: Modifier = Modifier
) {
    val matrix = remember(payload) {
        val size = 25
        val grid = Array(size) { BooleanArray(size) }
        fun drawFinder(top: Int, left: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val isBorder = r == 0 || r == 6 || c == 0 || c == 6
                    val isCenter = r in 2..4 && c in 2..4
                    grid[top + r][left + c] = isBorder || isCenter
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        var seed = payload.fold(0x811C9DC5.toInt()) { acc, ch ->
            (acc xor ch.code) * 0x01000193
        }
        for (r in 0 until size) {
            for (c in 0 until size) {
                val inFinder =
                    (r < 8 && c < 8) || (r < 8 && c >= size - 8) || (r >= size - 8 && c < 8)
                if (!inFinder) {
                    seed = seed xor (seed shl 13)
                    seed = seed xor (seed ushr 17)
                    seed = seed xor (seed shl 5)
                    grid[r][c] = (seed and 1) == 1 || (r == 6 && c % 2 == 0) || (c == 6 && r % 2 == 0)
                }
            }
        }
        grid
    }

    Canvas(modifier = modifier) {
        val count = matrix.size
        val cell = size.minDimension / count
        for (r in 0 until count) {
            for (c in 0 until count) {
                if (matrix[r][c]) {
                    drawRoundRect(
                        color = Color(0xFF060C1D),
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell * 0.94f, cell * 0.94f),
                        cornerRadius = CornerRadius(cell * 0.15f, cell * 0.15f)
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingFeedbackBanner(
    message: String?,
    isError: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        if (message != null) {
            val accent = if (isError) ErrorCoral else NeonGreen
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clickable(onClick = onDismiss),
                shape = RoundedCornerShape(14.dp),
                color = GlassNavyCard,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                shadowElevation = 8.dp
            ) {
                Text(
                    text = message,
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(NeonCyan.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

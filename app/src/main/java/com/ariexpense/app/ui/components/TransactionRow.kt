package com.ariexpense.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateUtils

/**
 * Shared flat edge-to-edge date group header used across Home, Transactions, and Budget Detail.
 */
@Composable
fun TransactionDateHeader(
    header: String,
    dailyNet: Double,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 6.dp)
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = header,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (kotlin.math.abs(dailyNet) > 0.01) {
            val isPos = dailyNet > 0
            Text(
                text = "${if (isPos) "▲ +" else "▼ -"}${CurrencyFormatter.formatInr(kotlin.math.abs(dailyNet))}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isPos) SageBright else CoralPrimary.copy(alpha = 0.9f)
            )
        }
    }
}

/**
 * Shared flat edge-to-edge transaction row (~60dp) with:
 *  - 42dp circular colored category icon badge
 *  - Single-line title with smooth right-edge horizontal alpha fade (BlendMode.DstIn)
 *  - Right-aligned semantic INR amount (▼ coral / ▲ green)
 */
@Composable
fun FlatTransactionRow(
    transaction: TransactionEntity,
    category: CategoryEntity?,
    account: AccountEntity?,
    onClick: () -> Unit,
    showDateSubtitle: Boolean = false,
    showDivider: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tint = Color(category?.colorHex ?: 0xFF8EC18BL)
    val (prefix, amountColor) = when (transaction.type) {
        TransactionType.INCOME.name -> "▲ " to SageBright
        TransactionType.TRANSFER.name -> "↔ " to MaterialTheme.colorScheme.secondary
        TransactionType.SAVINGS.name -> "★ " to Color(0xFF7CD4C8)
        else -> "▼ " to CoralPrimary
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconBadge(
                iconKey = category?.iconKey ?: "payments",
                tint = tint,
                size = 42.dp,
                iconSize = 20.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        // Smooth horizontal alpha fade on the right edge
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0.0f to Color.Black,
                                0.86f to Color.Black,
                                1.0f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            ) {
                Text(
                    text = transaction.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
                val sub = buildString {
                    if (showDateSubtitle) {
                        append(DateUtils.formatDayMonth(transaction.timestamp))
                    }
                    account?.name?.let {
                        if (isNotEmpty()) append(" • ")
                        append(it)
                    }
                    if (transaction.notes.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append(transaction.notes)
                    }
                }
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "$prefix${CurrencyFormatter.formatInrAuto(transaction.amount)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = amountColor,
                maxLines = 1
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 72.dp, end = 18.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
        }
    }
}

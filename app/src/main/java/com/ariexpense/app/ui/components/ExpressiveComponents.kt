package com.ariexpense.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.util.CurrencyFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun iconForKey(key: String): ImageVector = when (key) {
    "restaurant" -> Icons.Rounded.Restaurant
    "shopping_basket" -> Icons.Rounded.ShoppingBasket
    "home" -> Icons.Rounded.Home
    "directions_car" -> Icons.Rounded.DirectionsCar
    "shopping_bag" -> Icons.Rounded.ShoppingBag
    "movie" -> Icons.Rounded.Movie
    "medical_services" -> Icons.Rounded.MedicalServices
    "payments" -> Icons.Rounded.Payments
    "swap_horiz" -> Icons.Rounded.SwapHoriz
    "savings" -> Icons.Rounded.Savings
    "account_balance" -> Icons.Rounded.AccountBalance
    "trending_up" -> Icons.Rounded.TrendingUp
    "pie_chart" -> Icons.Rounded.PieChart
    "shield" -> Icons.Rounded.Shield
    "workspace_premium" -> Icons.Rounded.WorkspacePremium
    "credit_card" -> Icons.Rounded.CreditCard
    "receipt_long" -> Icons.Rounded.ReceiptLong
    else -> Icons.Rounded.Payments
}

/**
 * Hero card with Material 3 Expressive scalloped organic geometric decorations.
 */
@Composable
fun ScallopedHeroCard(
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = ExpressiveRadii.HeroCard,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape),
        shape = shape,
        color = containerColor,
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.16f),
                            containerColor,
                            containerColor.copy(alpha = 0.96f)
                        ),
                        start = Offset.Zero,
                        end = Offset(900f, 520f)
                    )
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                // Top-right organic scalloped flower decoration
                val scallopCenter = Offset(w * 0.93f, h * 0.18f)
                val lobes = 8
                val baseRadius = minOf(w, h) * 0.34f
                val path = Path()
                val steps = 120
                for (i in 0..steps) {
                    val theta = (i.toFloat() / steps) * 2f * PI.toFloat()
                    val r = baseRadius * (1f + 0.13f * cos(lobes * theta))
                    val x = scallopCenter.x + r * cos(theta)
                    val y = scallopCenter.y + r * sin(theta)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path = path, color = accentColor.copy(alpha = 0.08f))

                // Subtle bottom-left organic orb
                drawCircle(
                    color = accentColor.copy(alpha = 0.05f),
                    radius = minOf(w, h) * 0.36f,
                    center = Offset(w * 0.08f, h * 1.05f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                content = content
            )
        }
    }
}

@Composable
fun AnimatedCurrencyText(
    amount: Double,
    showDecimals: Boolean = false,
    showSign: Boolean = false,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.displayMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = amount.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "currency_anim"
    )
    Text(
        text = CurrencyFormatter.formatInr(animated.toDouble(), showDecimals = showDecimals, showSign = showSign),
        style = style,
        color = color,
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
fun TrendPillBadge(
    text: String,
    isPositive: Boolean,
    positiveColor: Color,
    negativeColor: Color,
    modifier: Modifier = Modifier
) {
    val tint = if (isPositive) positiveColor else negativeColor
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(ExpressiveRadii.Pill),
        color = tint.copy(alpha = 0.16f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isPositive) Icons.Rounded.ArrowDropUp else Icons.Rounded.ArrowDropDown,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = tint,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Thick pill-shaped budget progress bar with a floating "Today" marker pill.
 */
@Composable
fun BudgetCycleProgressBar(
    spendRatio: Float,
    todayRatio: Float,
    startLabel: String,
    endLabel: String,
    barColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val animatedSpend by animateFloatAsState(
        targetValue = spendRatio.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "budget_progress"
    )
    val clampedToday = todayRatio.coerceIn(0.05f, 0.95f)

    Column(modifier = modifier.fillMaxWidth()) {
        // Floating Today pill marker aligned above bar
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val widthPx = constraints.maxWidth.toFloat()
            val offsetX = (widthPx * clampedToday - 52f).coerceIn(0f, (widthPx - 104f).coerceAtLeast(0f))
            Surface(
                modifier = Modifier.offset { IntOffset(offsetX.roundToInt(), 0) },
                shape = RoundedCornerShape(ExpressiveRadii.Pill),
                color = MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                Text(
                    text = "Today",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        // Thick pill progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedSpend.coerceAtLeast(if (spendRatio > 0f) 0.04f else 0f))
                    .height(18.dp)
                    .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                    .background(barColor)
            )
            // Vertical Today marker line inside bar
            Canvas(modifier = Modifier.fillMaxSize()) {
                val x = size.width * clampedToday
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 3.5f
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = startLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${(spendRatio * 100).roundToInt()}% used",
                style = MaterialTheme.typography.labelSmall,
                color = barColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = endLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CategoryIconBadge(
    iconKey: String,
    tint: Color,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = iconForKey(iconKey),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun SyncAvatarChip(
    displayName: String,
    isSignedIn: Boolean,
    isSyncing: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val initials = displayName.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "A" }

    Box(modifier = modifier.size(40.dp)) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
        }
        // Sync status indicator dot
        val dotColor = when {
            isSyncing -> Color(0xFFF6D096)
            isSignedIn -> Color(0xFFA7D8A4)
            else -> Color(0xFF7D857B)
        }
        Box(
            modifier = Modifier
                .size(12.dp)
                .align(Alignment.BottomEnd)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.background)
                .padding(2.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
    }
}

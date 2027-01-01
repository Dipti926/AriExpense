package com.ariexpense.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ariexpense.app.data.settings.AnimationLevel
import com.ariexpense.app.data.settings.CategoryIconPack
import com.ariexpense.app.data.settings.IconStyle
import com.ariexpense.app.data.settings.NetTotalStyle
import com.ariexpense.app.data.settings.ProgressBarStyle
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.floatSpringSpec
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun iconForKey(key: String, style: IconStyle = IconStyle.ROUNDED): ImageVector =
    IconProvider.iconFor(key, style)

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
    val cs = MaterialTheme.colorScheme
    // Theme surfaces become light glass; fixed brand colors stay denser so their text keeps contrast.
    val fillAlpha = if (containerColor == cs.surfaceContainer) 0.56f else 0.90f
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape),
        shape = shape,
        color = Color.Transparent,
        contentColor = cs.onSurface,
        border = glassBorder()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.20f).compositeOver(containerColor.copy(alpha = fillAlpha)),
                            containerColor.copy(alpha = fillAlpha),
                            containerColor.copy(alpha = fillAlpha)
                        ),
                        start = Offset.Zero,
                        end = Offset(900f, 520f)
                    )
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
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
    showDecimals: Boolean? = null,
    showSign: Boolean = false,
    style: TextStyle = MaterialTheme.typography.displayMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    val settings = LocalAppSettings.current
    val config = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
    val displayValue = if (settings.animationLevel == AnimationLevel.NONE) {
        amount
    } else {
        val animated by animateFloatAsState(
            targetValue = amount.toFloat(),
            animationSpec = settings.floatSpringSpec(),
            label = "currency_anim"
        )
        animated.toDouble()
    }
    Text(
        text = CurrencyFormatter.formatAmount(
            amount = displayValue,
            config = config,
            showDecimals = showDecimals,
            showSign = showSign
        ),
        style = style,
        color = color,
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
fun NetTotalDisplay(
    text: String,
    isPositive: Boolean,
    positiveColor: Color,
    negativeColor: Color,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    modifier: Modifier = Modifier
) {
    val netStyle = LocalAppSettings.current.netTotalStyle
    val semanticColor = if (isPositive) positiveColor else negativeColor
    when (netStyle) {
        NetTotalStyle.COLORFUL -> {
            Text(
                text = text,
                style = style,
                color = semanticColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = modifier
            )
        }
        NetTotalStyle.MONOCHROME -> {
            Text(
                text = text,
                style = style,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = modifier
            )
        }
        NetTotalStyle.BADGE_PILL -> {
            GlassSurface(
                modifier = modifier,
                shape = RoundedCornerShape(ExpressiveRadii.Pill),
                color = semanticColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = text,
                    style = style,
                    color = semanticColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun TrendPillBadge(
    text: String,
    isPositive: Boolean,
    positiveColor: Color,
    negativeColor: Color,
    modifier: Modifier = Modifier
) {
    val netStyle = LocalAppSettings.current.netTotalStyle
    val tint = if (netStyle == NetTotalStyle.MONOCHROME) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else if (isPositive) {
        positiveColor
    } else {
        negativeColor
    }
    val containerColor = if (netStyle == NetTotalStyle.COLORFUL) {
        Color.Transparent
    } else {
        tint.copy(alpha = 0.16f)
    }

    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(ExpressiveRadii.Pill),
        color = containerColor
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

@Composable
fun ExpressiveProgressBar(
    ratio: Float,
    barColor: Color,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    styleOverride: ProgressBarStyle? = null,
    heightOverride: Dp? = null,
    modifier: Modifier = Modifier
) {
    val settings = LocalAppSettings.current
    val style = styleOverride ?: settings.progressBarStyle
    val target = ratio.coerceIn(0f, 1f)
    val animatedRatio = if (settings.animationLevel == AnimationLevel.NONE) {
        target
    } else {
        val state by animateFloatAsState(
            targetValue = target,
            animationSpec = settings.floatSpringSpec(),
            label = "expr_progress"
        )
        state
    }

    when (style) {
        ProgressBarStyle.SIMPLE -> {
            val h = heightOverride ?: 6.dp
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(h)
                    .clip(RoundedCornerShape(4.dp))
                    .background(trackColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedRatio.coerceAtLeast(if (ratio > 0f) 0.03f else 0f))
                        .height(h)
                        .clip(RoundedCornerShape(4.dp))
                        .background(barColor)
                )
            }
        }
        ProgressBarStyle.THICK_PILL -> {
            val h = heightOverride ?: 14.dp
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(h)
                    .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                    .background(trackColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedRatio.coerceAtLeast(if (ratio > 0f) 0.04f else 0f))
                        .height(h)
                        .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                        .background(barColor)
                )
            }
        }
        ProgressBarStyle.SEGMENTED -> {
            val h = heightOverride ?: 12.dp
            val segments = 12
            val activeSegments = (animatedRatio * segments).roundToInt()
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .height(h),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                repeat(segments) { idx ->
                    val filled = idx < activeSegments || (idx == 0 && ratio > 0f)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (filled) barColor else trackColor)
                    )
                }
            }
        }
    }
}

/**
 * Budget progress bar with a floating "Today" marker pill honoring ProgressBarStyle & AnimationLevel.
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
    val settings = LocalAppSettings.current
    val clampedToday = todayRatio.coerceIn(0.05f, 0.95f)
    val barHeight = when (settings.progressBarStyle) {
        ProgressBarStyle.SIMPLE -> 8.dp
        ProgressBarStyle.THICK_PILL -> 18.dp
        ProgressBarStyle.SEGMENTED -> 14.dp
    }

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val widthPx = constraints.maxWidth.toFloat()
            val offsetX = (widthPx * clampedToday - 52f).coerceIn(0f, (widthPx - 104f).coerceAtLeast(0f))
            GlassSurface(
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
        ) {
            ExpressiveProgressBar(
                ratio = spendRatio,
                barColor = barColor,
                trackColor = trackColor,
                heightOverride = barHeight
            )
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
    iconPackOverride: CategoryIconPack? = null,
    iconStyleOverride: IconStyle? = null,
    modifier: Modifier = Modifier
) {
    val settings = LocalAppSettings.current
    val pack = iconPackOverride ?: settings.categoryIconPack
    val iconStyle = iconStyleOverride ?: settings.iconStyle

    val shape = when (pack) {
        CategoryIconPack.MATERIAL_EXPRESSIVE -> CircleShape
        CategoryIconPack.MINIMAL_LINE -> RoundedCornerShape(14.dp)
        CategoryIconPack.VIBRANT_FILLED -> RoundedCornerShape(16.dp)
    }
    val bgColor = when (pack) {
        CategoryIconPack.MATERIAL_EXPRESSIVE -> tint.copy(alpha = 0.16f)
        CategoryIconPack.MINIMAL_LINE -> Color.Transparent
        CategoryIconPack.VIBRANT_FILLED -> tint
    }
    val fgColor = when (pack) {
        CategoryIconPack.MATERIAL_EXPRESSIVE -> tint
        CategoryIconPack.MINIMAL_LINE -> tint
        CategoryIconPack.VIBRANT_FILLED -> Color(0xFF0D0F14)
    }
    val effectiveStyle = if (pack == CategoryIconPack.MINIMAL_LINE && iconStyleOverride == null) {
        IconStyle.OUTLINED
    } else {
        iconStyle
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bgColor)
            .then(
                if (pack == CategoryIconPack.MINIMAL_LINE) {
                    Modifier.border(1.25.dp, tint.copy(alpha = 0.55f), shape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = IconProvider.iconFor(iconKey, effectiveStyle),
            contentDescription = null,
            tint = fgColor,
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

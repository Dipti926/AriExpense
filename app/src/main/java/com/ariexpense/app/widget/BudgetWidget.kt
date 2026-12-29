package com.ariexpense.app.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.ariexpense.app.AriExpenseApplication
import com.ariexpense.app.MainActivity
import com.ariexpense.app.ui.state.computeMonthlyBudgetAggregation
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

class BudgetWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as AriExpenseApplication
        val container = app.container
        val data = withContext(Dispatchers.IO) {
            val settings = container.settingsRepository.getCurrentSettings()
            val categories = container.database.categoryDao().getAllIncludingDeleted().filterNot { it.isDeleted }
            val txs = container.database.transactionDao().getAllIncludingDeleted().filterNot { it.isDeleted }
            val budgets = container.database.budgetDao().getAllIncludingDeleted().filterNot { it.isDeleted }
            val agg = computeMonthlyBudgetAggregation(
                categories = categories,
                transactions = txs,
                budgets = budgets,
                activeMonthKey = DateUtils.currentMonthKey()
            )
            val targetId = settings.budgetWidgetTargetId
            val targetCat = targetId.takeIf { it.isNotBlank() }?.let { cid ->
                agg.categorySummaries.firstOrNull { it.categoryId == cid }
            }
            if (targetCat != null) {
                Triple(settings, targetCat.categoryName, targetCat.spent to targetCat.budgetLimit)
            } else {
                Triple(settings, "Monthly Budget", agg.currentMonthExpense to agg.overallBudgetLimit)
            }
        }

        val (settings, title, amounts) = data
        val (spent, limit) = amounts
        val remaining = limit - spent
        val isOver = limit > 0.0 && spent > limit
        val progress = if (limit > 0.0) (spent / limit).toFloat().coerceIn(0f, 1f) else 0f
        val colors = WidgetThemePalette.resolve(context, settings)
        val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
        val monthLabel = DateUtils.formatMonthLabel(DateUtils.currentMonthKey())

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(colors.background)
                    .cornerRadius(22.dp)
                    .clickable(actionStartActivity<MainActivity>())
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title.uppercase(),
                        style = TextStyle(
                            color = if (isOver) colors.negative else colors.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Spacer(GlanceModifier.defaultWeight())
                    Text(
                        text = monthLabel,
                        style = TextStyle(color = colors.onSurfaceVariant, fontSize = 10.sp)
                    )
                }
                Spacer(GlanceModifier.height(6.dp))
                val headline = when {
                    limit <= 0.0 -> "No limit set"
                    isOver -> "${CurrencyFormatter.formatAmountAuto(abs(remaining), currCfg)} over"
                    else -> "${CurrencyFormatter.formatAmountAuto(remaining, currCfg)} left"
                }
                Text(
                    text = headline,
                    style = TextStyle(
                        color = if (isOver) colors.negative else colors.onSurface,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(GlanceModifier.height(10.dp))
                LinearProgressIndicator(
                    progress = progress,
                    modifier = GlanceModifier.fillMaxWidth().height(10.dp),
                    color = if (isOver) colors.negative else colors.primary,
                    backgroundColor = colors.cardSurface
                )
                Spacer(GlanceModifier.height(8.dp))
                Text(
                    text = if (limit > 0.0) {
                        "Spent ${CurrencyFormatter.formatCompactAmount(spent, currCfg)} of ${CurrencyFormatter.formatCompactAmount(limit, currCfg)}"
                    } else {
                        "Spent ${CurrencyFormatter.formatCompactAmount(spent, currCfg)} • Tap to configure"
                    },
                    style = TextStyle(color = colors.onSurfaceVariant, fontSize = 11.sp),
                    maxLines = 1
                )
            }
        }
    }
}

class BudgetWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BudgetWidget()
}

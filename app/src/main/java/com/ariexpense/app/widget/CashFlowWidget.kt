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
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.ariexpense.app.AriExpenseApplication
import com.ariexpense.app.MainActivity
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.settings.WidgetCashFlowPeriod
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CashFlowWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as AriExpenseApplication
        val container = app.container
        val data = withContext(Dispatchers.IO) {
            val settings = container.settingsRepository.getCurrentSettings()
            val txs = container.database.transactionDao().getAllIncludingDeleted().filterNot { it.isDeleted }
            val startMs = when (settings.cashFlowWidgetPeriod) {
                WidgetCashFlowPeriod.THIS_WEEK -> DateUtils.startOfCurrentWeekMillis(settings.firstWeekday)
                WidgetCashFlowPeriod.THIS_MONTH -> DateUtils.startOfMonthMillis(DateUtils.currentMonthKey())
                WidgetCashFlowPeriod.LAST_30_DAYS -> DateUtils.daysAgoMillis(29, 0, 0)
            }
            val selectedAccs = settings.cashFlowWidgetAccountIds
            val filtered = txs.filter { tx ->
                tx.timestamp >= startMs &&
                    (selectedAccs.isEmpty() || tx.accountId in selectedAccs || tx.toAccountId in selectedAccs)
            }
            val income = filtered.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
            val expense = filtered.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
            Triple(settings, income, expense)
        }

        val (settings, income, expense) = data
        val net = income - expense
        val colors = WidgetThemePalette.resolve(context, settings)
        val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)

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
                        text = "CASH FLOW",
                        style = TextStyle(
                            color = colors.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(GlanceModifier.defaultWeight())
                    Text(
                        text = settings.cashFlowWidgetPeriod.label,
                        style = TextStyle(
                            color = colors.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                    )
                }
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = CurrencyFormatter.formatAmountAuto(net, currCfg, showSign = true),
                    style = TextStyle(
                        color = if (net >= 0) colors.positive else colors.negative,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(GlanceModifier.height(10.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .background(colors.cardSurface)
                            .cornerRadius(12.dp)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Income",
                            style = TextStyle(color = colors.onSurfaceVariant, fontSize = 10.sp)
                        )
                        Text(
                            text = CurrencyFormatter.formatCompactAmount(income, currCfg),
                            style = TextStyle(color = colors.positive, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .background(colors.cardSurface)
                            .cornerRadius(12.dp)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Expenses",
                            style = TextStyle(color = colors.onSurfaceVariant, fontSize = 10.sp)
                        )
                        Text(
                            text = CurrencyFormatter.formatCompactAmount(expense, currCfg),
                            style = TextStyle(color = colors.negative, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

class CashFlowWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CashFlowWidget()
}

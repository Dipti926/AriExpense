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
import com.ariexpense.app.data.model.WealthBucketType
import com.ariexpense.app.data.settings.WidgetNetWorthPeriod
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

class NetWorthWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as AriExpenseApplication
        val container = app.container
        val data = withContext(Dispatchers.IO) {
            val settings = container.settingsRepository.getCurrentSettings()
            val wealthItems = container.database.wealthDao().getAllItemsIncludingDeleted().filterNot { it.isDeleted }
            val snapshots = container.database.wealthDao().getAllSnapshotsIncludingDeleted().filterNot { it.isDeleted }
            val selectedIds = settings.netWorthWidgetAccountIds
            val filteredItems = if (selectedIds.isEmpty()) wealthItems else wealthItems.filter { it.id in selectedIds }
            val filteredIds = filteredItems.map { it.id }.toSet()
            val bucketMap = filteredItems.associateBy({ it.id }, { it.bucketType })

            val accounts = container.database.accountDao().getAllIncludingDeleted().filterNot { it.isDeleted }
            val selectedAccounts = if (selectedIds.isEmpty()) accounts else accounts.filter { it.id in selectedIds }

            val allMonthKeys = snapshots.map { it.monthKey }.distinct().sorted()
            val currentMonth = allMonthKeys.lastOrNull() ?: DateUtils.currentMonthKey()
            val compareMonth = when (settings.netWorthWidgetPeriod) {
                WidgetNetWorthPeriod.ONE_MONTH -> DateUtils.shiftMonthKey(currentMonth, -1)
                WidgetNetWorthPeriod.SIX_MONTHS -> DateUtils.shiftMonthKey(currentMonth, -6)
                WidgetNetWorthPeriod.ONE_YEAR -> DateUtils.shiftMonthKey(currentMonth, -12)
                WidgetNetWorthPeriod.ALL -> allMonthKeys.firstOrNull() ?: currentMonth
            }

            fun totalsFor(monthKey: String): Pair<Double, Double> {
                val monthSnaps = snapshots.filter { it.monthKey == monthKey && it.wealthItemId in filteredIds }
                val assets = monthSnaps.filter { bucketMap[it.wealthItemId] == WealthBucketType.ASSET.name }.sumOf { it.value }
                val liabs = monthSnaps.filter { bucketMap[it.wealthItemId] == WealthBucketType.LIABILITY.name }.sumOf { it.value }
                return assets to liabs
            }

            val (wealthAssets, wealthLiabs) = totalsFor(currentMonth)
            val useWealth = filteredItems.isNotEmpty() && snapshots.any { it.wealthItemId in filteredIds }
            val currentAssets = if (useWealth) wealthAssets else selectedAccounts.filter { it.currentBalance >= 0 }.sumOf { it.currentBalance }
            val currentLiabs = if (useWealth) wealthLiabs else selectedAccounts.filter { it.currentBalance < 0 }.sumOf { abs(it.currentBalance) }
            val currentNet = currentAssets - currentLiabs

            val (prevAssets, prevLiabs) = totalsFor(compareMonth)
            val prevNet = if (useWealth && (prevAssets > 0.0 || prevLiabs > 0.0)) prevAssets - prevLiabs else currentNet
            val delta = currentNet - prevNet

            Triple(settings, Triple(currentNet, currentAssets, currentLiabs), delta)
        }

        val (settings, totals, delta) = data
        val (netWorth, assets, liabilities) = totals
        val colors = WidgetThemePalette.resolve(context, settings)
        val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
        val deltaText = "${if (delta >= 0) "+" else "-"}${CurrencyFormatter.formatCompactAmount(abs(delta), currCfg)} (${settings.netWorthWidgetPeriod.label})"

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
                        text = "NET WORTH",
                        style = TextStyle(
                            color = colors.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(GlanceModifier.defaultWeight())
                    Text(
                        text = deltaText,
                        style = TextStyle(
                            color = if (delta >= 0) colors.positive else colors.negative,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = CurrencyFormatter.formatAmountAuto(netWorth, currCfg),
                    style = TextStyle(
                        color = colors.onSurface,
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
                            text = "Assets",
                            style = TextStyle(color = colors.onSurfaceVariant, fontSize = 10.sp)
                        )
                        Text(
                            text = CurrencyFormatter.formatCompactAmount(assets, currCfg),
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
                            text = "Liabilities",
                            style = TextStyle(color = colors.onSurfaceVariant, fontSize = 10.sp)
                        )
                        Text(
                            text = CurrencyFormatter.formatCompactAmount(liabilities, currCfg),
                            style = TextStyle(color = colors.negative, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

class NetWorthWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NetWorthWidget()
}

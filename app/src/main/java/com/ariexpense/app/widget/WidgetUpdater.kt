package com.ariexpense.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.updateAll

object WidgetUpdater {
    suspend fun refreshAll(context: Context) {
        val appCtx = context.applicationContext
        runCatching { NetWorthWidget().updateAll(appCtx) }
        runCatching { CashFlowWidget().updateAll(appCtx) }
        runCatching { BudgetWidget().updateAll(appCtx) }
    }

    fun requestPinWidget(context: Context, receiverClass: Class<*>): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, receiverClass)
        return runCatching {
            manager.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)
    }
}

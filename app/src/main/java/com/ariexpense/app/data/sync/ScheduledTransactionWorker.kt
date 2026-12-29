package com.ariexpense.app.data.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ariexpense.app.AriExpenseApplication
import com.ariexpense.app.MainActivity
import com.ariexpense.app.R
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateTimeConfig
import com.ariexpense.app.util.DateUtils
import com.ariexpense.app.widget.WidgetUpdater
import java.util.concurrent.TimeUnit

/**
 * WorkManager worker responsible for:
 *  1. Auto-posting overdue scheduled transactions when enabled.
 *  2. Posting upcoming bill reminder notifications when enabled and permitted.
 */
class ScheduledTransactionWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? AriExpenseApplication ?: return Result.failure()
        val container = app.container
        val settings = container.settingsRepository.getCurrentSettings()
        val now = System.currentTimeMillis()

        if (settings.autoPayScheduled) {
            val posted = container.expenseRepository.processOverdueScheduledTransactions(now)
            if (posted > 0) {
                WidgetUpdater.refreshAll(applicationContext)
            }
        }

        if (settings.billRemindersEnabled && hasNotificationPermission(applicationContext)) {
            val windowEnd = now + TimeUnit.DAYS.toMillis(settings.reminderDaysBefore.toLong().coerceAtLeast(1))
            val upcoming = container.expenseRepository.getUpcomingScheduledTransactions(now, windowEnd)
            if (upcoming.isNotEmpty()) {
                val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
                val dtCfg = DateTimeConfig(
                    dateFormatStyle = settings.dateFormatStyle,
                    clockFormat = settings.clockFormat,
                    firstWeekday = settings.firstWeekday
                )
                val first = upcoming.first()
                val title = if (upcoming.size == 1) {
                    "Upcoming bill: ${first.title}"
                } else {
                    "${upcoming.size} upcoming scheduled bills"
                }
                val body = if (upcoming.size == 1) {
                    "${CurrencyFormatter.formatAmount(first.amount, currCfg)} due ${DateUtils.formatDate(first.nextDueAt, dtCfg)}"
                } else {
                    val names = upcoming.take(3).joinToString(", ") { it.title }
                    "Next due: $names"
                }
                postReminderNotification(applicationContext, title, body, NOTIF_ID_UPCOMING)
            }
        }
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "ariexpense_scheduled_reminders"
        private const val PERIODIC_WORK_NAME = "ariexpense_scheduled_tx_periodic"
        private const val ONDEMAND_WORK_NAME = "ariexpense_scheduled_tx_now"
        private const val NOTIF_ID_UPCOMING = 4101
        private const val NOTIF_ID_TEST = 4102

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<ScheduledTransactionWorker>(6, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun runNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<ScheduledTransactionWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                ONDEMAND_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                NotificationManagerCompat.from(context).areNotificationsEnabled()
            }
        }

        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_bills),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_bills_desc)
            }
            manager.createNotificationChannel(channel)
        }

        fun sendTestReminderNotification(context: Context): Boolean {
            if (!hasNotificationPermission(context)) return false
            postReminderNotification(
                context = context,
                title = "AriExpense Bill Reminder Test",
                body = "Upcoming scheduled transaction reminders are working.",
                notificationId = NOTIF_ID_TEST
            )
            return true
        }

        private fun postReminderNotification(
            context: Context,
            title: String,
            body: String,
            notificationId: Int
        ) {
            ensureChannel(context)
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()

            runCatching {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
            }
        }
    }
}

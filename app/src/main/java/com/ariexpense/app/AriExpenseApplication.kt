package com.ariexpense.app

import android.app.Application
import com.ariexpense.app.data.sync.ScheduledTransactionWorker
import com.ariexpense.app.di.AppContainer
import com.ariexpense.app.widget.WidgetUpdater
import kotlinx.coroutines.launch

class AriExpenseApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ScheduledTransactionWorker.ensureChannel(this)
        ScheduledTransactionWorker.schedulePeriodic(this)
        container.applicationScope.launch {
            container.ensureSeeded()
            container.runStartupScheduledCheck()
            WidgetUpdater.refreshAll(this@AriExpenseApplication)
        }
    }
}

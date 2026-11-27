package com.prashant.prepvault

import android.app.Application
import android.content.Context
import com.prashant.prepvault.backup.BackupManager
import com.prashant.prepvault.data.AppDatabase
import com.prashant.prepvault.data.Repository
import com.prashant.prepvault.notify.NotificationHelper
import com.prashant.prepvault.notify.NotifyPrefs
import com.prashant.prepvault.notify.Reminders

/** Manual DI: one container per process, created by the Application. No Hilt. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: AppDatabase by lazy { AppDatabase.build(appContext) }
    val repository: Repository by lazy { Repository(database) }
    val notifyPrefs: NotifyPrefs by lazy { NotifyPrefs(appContext) }
    val reminders: Reminders by lazy { Reminders(appContext, notifyPrefs) }
    val backup: BackupManager by lazy { BackupManager(appContext, database) }
}

class PrepVaultApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        container.reminders.ensureDailyScheduled()
    }
}

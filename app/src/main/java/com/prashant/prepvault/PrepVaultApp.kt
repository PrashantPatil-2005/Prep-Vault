package com.prashant.prepvault

import android.app.Application
import android.content.Context
import com.prashant.prepvault.backup.AutoBackup
import com.prashant.prepvault.backup.AutoBackupStore
import com.prashant.prepvault.backup.BackupManager
import com.prashant.prepvault.data.AppDatabase
import com.prashant.prepvault.data.ContentSource
import com.prashant.prepvault.data.ProfileStore
import com.prashant.prepvault.data.Repository
import com.prashant.prepvault.notify.NotificationHelper
import com.prashant.prepvault.notify.NotifyPrefs
import com.prashant.prepvault.notify.Reminders
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual DI: one container per process, created by the Application. No Hilt. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    /** Process-wide scope for work that must outlive a screen (alert sync, undo restore). */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val database: AppDatabase by lazy { AppDatabase.build(appContext) }
    val repository: Repository by lazy { Repository(database) }
    val notifyPrefs: NotifyPrefs by lazy { NotifyPrefs(appContext) }
    val reminders: Reminders by lazy { Reminders(appContext, notifyPrefs) }
    val profileStore: ProfileStore by lazy { ProfileStore(appContext) }
    val contentSource: ContentSource by lazy { ContentSource(appContext) }
    val backup: BackupManager by lazy { BackupManager(appContext, database, profileStore) }
    val autoBackup: AutoBackup by lazy { AutoBackup(appContext, AutoBackupStore(appContext), backup) }
}

class PrepVaultApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        // Reminders: one-time switch from the old periodic workers after the v3 upgrade,
        // otherwise a KEEP sync (opening the app never resets a pending reminder).
        container.reminders.startReminders(container.repository, container.appScope)
        container.autoBackup.sync()
        // After the v1 -> v2 upgrade: swap old interview alerts for round alerts, once.
        container.reminders.migrateAlertsIfNeeded({ container.repository.allStates() }, container.appScope)
    }
}

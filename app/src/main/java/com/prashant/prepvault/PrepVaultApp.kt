package com.prashant.prepvault

import android.app.Application
import android.content.Context
import com.prashant.prepvault.data.AppDatabase
import com.prashant.prepvault.data.Repository

/** Manual DI: one container per process, created by the Application. No Hilt. */
class AppContainer(context: Context) {
    val database: AppDatabase by lazy { AppDatabase.build(context) }
    val repository: Repository by lazy { Repository(database) }
}

class PrepVaultApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

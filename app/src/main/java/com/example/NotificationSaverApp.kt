package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.NotificationRepository
import com.example.data.PreferencesRepository
import com.example.data.remote.GoogleSheetsApiClient
import com.example.sync.SyncManager

class AppContainer(application: Application) {
    private val database: AppDatabase = AppDatabase.getInstance(application)
    val notificationRepository: NotificationRepository = NotificationRepository(
        notificationDao = database.notificationDao(),
        mediaDao = database.mediaDao(),
        authorizedAppDao = database.authorizedAppDao(),
        logDao = database.logDao(),
    )
    val preferencesRepository: PreferencesRepository = PreferencesRepository(application)
    val sheetsApiClient: GoogleSheetsApiClient = GoogleSheetsApiClient()
    val syncManager: SyncManager = SyncManager(application)
}

class NotificationSaverApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.syncManager.schedulePeriodicTasks(wifiOnly = false)
    }
}

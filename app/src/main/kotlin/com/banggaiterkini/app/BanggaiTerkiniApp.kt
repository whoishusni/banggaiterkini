package com.banggaiterkini.app

import android.app.Application
import com.banggaiterkini.app.data.NewsRepository
import com.banggaiterkini.app.data.local.PreferencesStore
import com.banggaiterkini.app.data.local.SqliteBookmarkStore
import com.banggaiterkini.app.data.network.NetworkMonitor
import com.banggaiterkini.app.data.remote.WordPressApiClient
import com.banggaiterkini.app.notifications.NewsNotificationScheduler

class BanggaiTerkiniApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NewsNotificationScheduler.sync(this, enabled = true)
    }
}

class AppContainer(app: Application) {
    private val apiClient = WordPressApiClient()
    private val bookmarkStore = SqliteBookmarkStore(app)
    private val networkMonitor = NetworkMonitor(app)
    val preferencesStore = PreferencesStore(app)

    val newsRepository: NewsRepository = NewsRepository(
        apiClient = apiClient,
        bookmarkStore = bookmarkStore,
        preferencesStore = preferencesStore,
        connectivityObserver = networkMonitor,
    )
}

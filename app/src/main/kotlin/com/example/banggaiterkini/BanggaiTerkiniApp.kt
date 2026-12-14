package com.example.banggaiterkini

import android.app.Application
import com.example.banggaiterkini.data.NewsRepository
import com.example.banggaiterkini.data.local.PreferencesStore
import com.example.banggaiterkini.data.local.SqliteBookmarkStore
import com.example.banggaiterkini.data.network.NetworkMonitor
import com.example.banggaiterkini.data.remote.WordPressApiClient
import com.example.banggaiterkini.notifications.NewsNotificationScheduler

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

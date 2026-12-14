package com.example.banggaiterkini

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.banggaiterkini.data.NewsRepository
import com.example.banggaiterkini.data.model.ThemeMode
import com.example.banggaiterkini.notifications.NewsCheckWorker
import com.example.banggaiterkini.ui.main.MainViewModel
import com.example.banggaiterkini.ui.splash.AnimatedSplashScreen
import com.example.banggaiterkini.ui.theme.BanggaiterkiniTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var pendingArticleId by mutableStateOf<Long?>(null)
    private var showAnimatedSplash by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val repository = (application as BanggaiTerkiniApp).container.newsRepository
        handleIntent(intent, repository)

        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainViewModel = viewModel(factory = MainViewModel.factory(repository))
            val themeMode by mainViewModel.themeMode.observeAsState(ThemeMode.SYSTEM)
            val isDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            BanggaiterkiniTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        MainNavigation(
                            repository = repository,
                            mainViewModel = mainViewModel,
                            themeMode = themeMode,
                            pendingArticleId = pendingArticleId,
                            onPendingArticleConsumed = { pendingArticleId = null },
                        )
                        AnimatedVisibility(
                            visible = showAnimatedSplash,
                            exit = fadeOut(animationSpec = tween(durationMillis = 350)),
                        ) {
                            AnimatedSplashScreen(
                                onFinished = { showAnimatedSplash = false },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val repository = (application as BanggaiTerkiniApp).container.newsRepository
        handleIntent(intent, repository)
    }

    private fun handleIntent(intent: Intent?, repository: NewsRepository) {
        if (intent == null) return
        val fromNotification = intent.getLongExtra(NewsCheckWorker.EXTRA_ARTICLE_ID, -1L)
        if (fromNotification > 0L) {
            pendingArticleId = fromNotification
            return
        }
        val uriString = intent.dataString
        if (intent.action == Intent.ACTION_VIEW && !uriString.isNullOrBlank()) {
            lifecycleScope.launch {
                val resolvedId = repository.resolveArticleIdFromUrl(uriString)
                if (resolvedId != null) {
                    pendingArticleId = resolvedId
                }
            }
        }
    }
}

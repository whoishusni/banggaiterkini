package com.example.banggaiterkini

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.banggaiterkini.data.NewsRepository
import com.example.banggaiterkini.data.model.ThemeMode
import com.example.banggaiterkini.notifications.NewsNotificationScheduler
import com.example.banggaiterkini.ui.about.AboutScreen
import com.example.banggaiterkini.ui.detail.ArticleDetailScreen
import com.example.banggaiterkini.ui.detail.ArticleDetailViewModel
import com.example.banggaiterkini.ui.main.MainScreen
import com.example.banggaiterkini.ui.main.MainViewModel

@Composable
fun MainNavigation(
    repository: NewsRepository,
    mainViewModel: MainViewModel,
    themeMode: ThemeMode,
    pendingArticleId: Long?,
    onPendingArticleConsumed: () -> Unit,
) {
    val backStack = rememberNavBackStack(Main)
    val context = LocalContext.current
    val notificationsEnabled by mainViewModel.notificationsEnabled.observeAsState(true)

    LaunchedEffect(pendingArticleId) {
        if (pendingArticleId != null) {
            backStack.add(ArticleDetail(pendingArticleId))
            onPendingArticleConsumed()
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<Main> {
                MainScreen(
                    repository = repository,
                    themeMode = themeMode,
                    onSelectThemeMode = mainViewModel::setThemeMode,
                    onOpenAbout = { backStack.add(AboutRedaksi) },
                    onArticleClick = { articleId ->
                        backStack.add(ArticleDetail(articleId))
                    },
                )
            }
            entry<ArticleDetail> { key ->
                val detailViewModel: ArticleDetailViewModel = viewModel(
                    key = "article_${key.articleId}",
                    factory = ArticleDetailViewModel.factory(key.articleId, repository),
                )
                ArticleDetailScreen(
                    viewModel = detailViewModel,
                    onBack = { backStack.removeLastOrNull() },
                    onArticleClick = { relatedId ->
                        backStack.add(ArticleDetail(relatedId))
                    },
                )
            }
            entry<AboutRedaksi> {
                AboutScreen(
                    notificationsEnabled = notificationsEnabled,
                    onToggleNotifications = { enabled ->
                        mainViewModel.setNotificationsEnabled(enabled)
                        NewsNotificationScheduler.sync(context, enabled)
                    },
                    onBack = { backStack.removeLastOrNull() },
                )
            }
        },
    )
}

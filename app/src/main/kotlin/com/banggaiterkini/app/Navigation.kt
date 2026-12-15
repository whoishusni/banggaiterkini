package com.banggaiterkini.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.banggaiterkini.app.data.NewsRepository
import com.banggaiterkini.app.data.model.ThemeMode
import com.banggaiterkini.app.notifications.NewsNotificationScheduler
import com.banggaiterkini.app.ui.about.AboutScreen
import com.banggaiterkini.app.ui.detail.ArticleDetailScreen
import com.banggaiterkini.app.ui.detail.ArticleDetailViewModel
import com.banggaiterkini.app.ui.main.MainScreen
import com.banggaiterkini.app.ui.main.MainViewModel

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

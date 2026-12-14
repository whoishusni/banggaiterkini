package com.example.banggaiterkini.ui.main

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.banggaiterkini.R
import com.example.banggaiterkini.data.NewsRepository
import com.example.banggaiterkini.data.model.ThemeMode
import com.example.banggaiterkini.ui.bookmarks.BookmarksScreen
import com.example.banggaiterkini.ui.bookmarks.BookmarksViewModel
import com.example.banggaiterkini.ui.components.ThemeSelectorDialog
import com.example.banggaiterkini.ui.home.HomeScreen
import com.example.banggaiterkini.ui.home.HomeViewModel
import com.example.banggaiterkini.ui.search.SearchScreen
import com.example.banggaiterkini.ui.search.SearchViewModel

private enum class MainTab(
    val label: String,
    val selectedIcon: @Composable () -> ImageVector,
    val unselectedIcon: @Composable () -> ImageVector,
) {
    HOME("Beranda", { Icons.Filled.Home }, { Icons.Outlined.Home }),
    SEARCH("Cari", { Icons.Filled.Search }, { Icons.Outlined.Search }),
    BOOKMARKS(
        "Tersimpan",
        { ImageVector.vectorResource(R.drawable.ic_bookmark) },
        { ImageVector.vectorResource(R.drawable.ic_bookmark_border) },
    ),
}

@Composable
fun MainScreen(
    repository: NewsRepository,
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onOpenAbout: () -> Unit,
    onArticleClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var showThemeDialog by remember { mutableStateOf(false) }

    val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.factory(repository))
    val searchViewModel: SearchViewModel = viewModel(factory = SearchViewModel.factory(repository))
    val bookmarksViewModel: BookmarksViewModel = viewModel(factory = BookmarksViewModel.factory(repository))

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column {
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectedTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon() else tab.unselectedIcon(),
                                    contentDescription = tab.label,
                                )
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = Color.Transparent,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        when (selectedTab) {
            MainTab.HOME -> HomeScreen(
                viewModel = homeViewModel,
                themeMode = themeMode,
                onOpenThemeDialog = { showThemeDialog = true },
                onOpenAbout = onOpenAbout,
                onArticleClick = onArticleClick,
                modifier = Modifier.padding(innerPadding),
            )
            MainTab.SEARCH -> SearchScreen(
                viewModel = searchViewModel,
                onArticleClick = onArticleClick,
                modifier = Modifier.padding(innerPadding),
            )
            MainTab.BOOKMARKS -> BookmarksScreen(
                viewModel = bookmarksViewModel,
                onArticleClick = onArticleClick,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }

    if (showThemeDialog) {
        ThemeSelectorDialog(
            currentMode = themeMode,
            onSelect = onSelectThemeMode,
            onDismiss = { showThemeDialog = false },
        )
    }
}

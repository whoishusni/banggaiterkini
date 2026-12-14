package com.example.banggaiterkini.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.banggaiterkini.R
import com.example.banggaiterkini.data.model.NewsCategory
import com.example.banggaiterkini.data.model.ThemeMode
import com.example.banggaiterkini.ui.components.CompactNewsCard
import com.example.banggaiterkini.ui.components.EmptyStateView
import com.example.banggaiterkini.ui.components.ErrorStateView
import com.example.banggaiterkini.ui.components.HeadlineCarousel
import com.example.banggaiterkini.ui.components.NewsFeedShimmer
import com.example.banggaiterkini.ui.components.OfflineStatusBanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    themeMode: ThemeMode,
    onOpenThemeDialog: () -> Unit,
    onOpenAbout: () -> Unit,
    onArticleClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.observeAsState(HomeUiState())
    val listState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 3
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            viewModel.loadMore()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TopAppBar(
            title = {
                Image(
                    painter = painterResource(id = R.drawable.header),
                    contentDescription = "Banggai Terkini",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(26.dp),
                )
            },
            actions = {
                IconButton(onClick = viewModel::refresh) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Muat ulang berita",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onOpenThemeDialog) {
                    Icon(
                        painter = painterResource(
                            when (themeMode) {
                                ThemeMode.DARK -> R.drawable.ic_dark_mode
                                ThemeMode.LIGHT -> R.drawable.ic_light_mode
                                ThemeMode.SYSTEM -> R.drawable.ic_brightness_auto
                            },
                        ),
                        contentDescription = "Ubah tema tampilan",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onOpenAbout) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Tentang & Redaksi",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        )
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

        if (state.categories.isNotEmpty()) {
            EditorialCategoryTabs(
                categories = state.categories,
                selectedCategoryId = state.selectedCategoryId,
                onSelectCategory = viewModel::selectCategory,
            )
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }

        if (!state.isOnline) {
            OfflineStatusBanner(onRefresh = viewModel::refresh)
        }

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                state.isLoading && state.articles.isEmpty() -> {
                    NewsFeedShimmer(
                        includeHeadline = true,
                        rowCount = 5,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                state.errorMessage != null && state.articles.isEmpty() -> {
                    ErrorStateView(
                        message = state.errorMessage ?: "Gagal memuat berita.",
                        onRetry = viewModel::refresh,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                state.articles.isEmpty() -> {
                    EmptyStateView(
                        title = "Belum ada berita",
                        subtitle = "Tarik ke bawah untuk memuat ulang berita terbaru.",
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                else -> {
                    val headlineCount = minOf(4, state.articles.size)
                    val headlineArticles = state.articles.take(headlineCount)
                    val feedArticles = state.articles.drop(headlineCount)

                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = 16.dp),
                    ) {
                        item(key = "headline_carousel") {
                            HeadlineCarousel(
                                articles = headlineArticles,
                                bookmarkedIds = state.bookmarkedIds,
                                onArticleClick = onArticleClick,
                                onToggleBookmark = viewModel::toggleBookmark,
                            )
                        }
                        items(
                            items = feedArticles,
                            key = { it.id },
                        ) { article ->
                            CompactNewsCard(
                                article = article,
                                isBookmarked = article.id in state.bookmarkedIds,
                                onClick = { onArticleClick(article.id) },
                                onToggleBookmark = { viewModel.toggleBookmark(article) },
                            )
                        }

                        if (state.isLoadingMore) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(26.dp))
                                }
                            }
                        } else if (state.hasMore) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    OutlinedButton(
                                        onClick = viewModel::loadMore,
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Text("Muat Berita Lainnya")
                                    }
                                }
                            }
                        } else {
                            item { Spacer(modifier = Modifier.height(8.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialCategoryTabs(
    categories: List<NewsCategory>,
    selectedCategoryId: Int?,
    onSelectCategory: (Int?) -> Unit,
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            CategoryTabItem(
                label = "Semua",
                selected = selectedCategoryId == null,
                onClick = { onSelectCategory(null) },
            )
        }
        items(categories, key = { it.id }) { category ->
            CategoryTabItem(
                label = category.name,
                selected = selectedCategoryId == category.id,
                onClick = { onSelectCategory(category.id) },
            )
        }
    }
}

@Composable
private fun CategoryTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 36.dp else 0.dp)
                .height(2.5.dp)
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

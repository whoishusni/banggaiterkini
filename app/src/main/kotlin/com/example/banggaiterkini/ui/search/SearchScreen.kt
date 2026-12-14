package com.example.banggaiterkini.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.banggaiterkini.ui.components.CompactNewsCard
import com.example.banggaiterkini.ui.components.EmptyStateView
import com.example.banggaiterkini.ui.components.ErrorStateView
import com.example.banggaiterkini.ui.components.NewsFeedShimmer
import com.example.banggaiterkini.ui.components.OfflineStatusBanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onArticleClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.observeAsState(SearchUiState())
    val keyboard = LocalSoftwareKeyboardController.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Cari Berita",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        )
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

        if (!state.isOnline) {
            OfflineStatusBanner(onRefresh = viewModel::submitSearch)
        }

        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::onQueryChange,
            placeholder = { Text("Ketik kata kunci berita...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onQueryChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Hapus kata kunci")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    keyboard?.hide()
                    viewModel.submitSearch()
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

        if (!state.isOnline) {
            OfflineStatusBanner(onRefresh = viewModel::submitSearch)
        }

        when {
            state.isSearching -> {
                NewsFeedShimmer(
                    includeHeadline = false,
                    rowCount = 6,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            state.errorMessage != null -> {
                ErrorStateView(
                    message = state.errorMessage ?: "Gagal mencari berita.",
                    onRetry = viewModel::submitSearch,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            !state.hasSearched -> {
                EmptyStateView(
                    title = "Cari informasi terkini",
                    subtitle = "Masukkan topik, nama daerah, atau tokoh untuk mencari berita di Banggai Terkini.",
                    modifier = Modifier.fillMaxSize(),
                )
            }
            state.results.isEmpty() -> {
                EmptyStateView(
                    title = "Tidak ditemukan",
                    subtitle = "Tidak ada berita yang cocok dengan \"${state.query}\".",
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(state.results, key = { it.id }) { article ->
                        CompactNewsCard(
                            article = article,
                            isBookmarked = article.id in state.bookmarkedIds,
                            onClick = { onArticleClick(article.id) },
                            onToggleBookmark = { viewModel.toggleBookmark(article) },
                        )
                    }
                }
            }
        }
    }
}

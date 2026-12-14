package com.example.banggaiterkini.ui.bookmarks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.banggaiterkini.ui.components.CompactNewsCard
import com.example.banggaiterkini.ui.components.EmptyStateView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(
    viewModel: BookmarksViewModel,
    onArticleClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bookmarks by viewModel.bookmarks.observeAsState(emptyList())

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Berita Tersimpan",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        )
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

        if (bookmarks.isEmpty()) {
            EmptyStateView(
                title = "Belum ada berita tersimpan",
                subtitle = "Ketuk ikon bookmark pada berita untuk menyimpannya agar bisa dibaca kembali secara offline.",
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                items(bookmarks, key = { it.id }) { article ->
                    CompactNewsCard(
                        article = article,
                        isBookmarked = true,
                        onClick = { onArticleClick(article.id) },
                        onToggleBookmark = { viewModel.removeBookmark(article.id) },
                    )
                }
            }
        }
    }
}

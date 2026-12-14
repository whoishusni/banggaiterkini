package com.example.banggaiterkini.ui.detail

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.banggaiterkini.R
import com.example.banggaiterkini.data.model.ArticleBlock
import com.example.banggaiterkini.data.model.ReaderFontSize
import com.example.banggaiterkini.ui.components.CompactNewsCard
import com.example.banggaiterkini.ui.components.ErrorStateView
import com.example.banggaiterkini.ui.components.NewsFeedShimmer

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ArticleDetailScreen(
    viewModel: ArticleDetailViewModel,
    onBack: () -> Unit,
    onArticleClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.observeAsState(ArticleDetailUiState())
    val context = LocalContext.current
    var showFontMenu by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {},
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Kembali",
                            )
                        }
                    },
                    actions = {
                        Box {
                            IconButton(onClick = { showFontMenu = true }) {
                                Icon(painterResource(R.drawable.ic_format_size), contentDescription = "Ukuran huruf")
                            }
                            DropdownMenu(
                                expanded = showFontMenu,
                                onDismissRequest = { showFontMenu = false },
                            ) {
                                ReaderFontSize.entries.forEach { size ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                RadioButton(
                                                    selected = state.fontSize == size,
                                                    onClick = null,
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Huruf ${size.label}")
                                            }
                                        },
                                        onClick = {
                                            viewModel.setFontSize(size)
                                            showFontMenu = false
                                        },
                                    )
                                }
                            }
                        }

                        state.article?.let { article ->
                            IconButton(onClick = viewModel::toggleBookmark) {
                                Icon(
                                    painter = painterResource(if (state.isBookmarked) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border),
                                    contentDescription = if (state.isBookmarked) "Hapus bookmark" else "Simpan berita",
                                    tint = if (state.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            IconButton(onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, article.title)
                                    putExtra(Intent.EXTRA_TEXT, "${article.title}\n\n${article.articleUrl}")
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Bagikan berita"))
                            }) {
                                Icon(Icons.Outlined.Share, contentDescription = "Bagikan")
                            }
                            IconButton(onClick = {
                                val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(article.articleUrl))
                                context.startActivity(browserIntent)
                            }) {
                                Icon(painterResource(R.drawable.ic_open_in_browser), contentDescription = "Buka di browser")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
    ) { innerPadding ->
        when {
            state.isLoading -> {
                NewsFeedShimmer(
                    includeHeadline = true,
                    rowCount = 3,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                )
            }
            state.errorMessage != null && state.article == null -> {
                ErrorStateView(
                    message = state.errorMessage ?: "Gagal memuat artikel.",
                    onRetry = viewModel::loadArticle,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                )
            }
            state.article != null -> {
                val article = state.article!!
                val fontSize = state.fontSize

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(bottom = 32.dp),
                ) {
                    if (article.categoryNames.isNotEmpty()) {
                        item {
                            FlowRow(
                                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                article.categoryNames.forEach { catName ->
                                    Text(
                                        text = catName.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = article.title,
                            style = MaterialTheme.typography.headlineSmall,
                            lineHeight = 32.sp,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        )
                    }

                    item {
                        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                            Text(
                                text = "Oleh ${article.authorName} · ${article.readingMinutes} menit baca",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = article.publishedLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }

                    if (article.imageUrl != null) {
                        item {
                            Column {
                                AsyncImage(
                                    model = article.imageUrl,
                                    contentDescription = article.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                )
                                if (!article.imageCaption.isNullOrBlank()) {
                                    Text(
                                        text = article.imageCaption,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontStyle = FontStyle.Italic,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }

                    item {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }

                    items(state.blocks) { block ->
                        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 7.dp)) {
                            ArticleBlockView(block = block, fontSize = fontSize)
                        }
                    }

                    if (state.relatedArticles.isNotEmpty()) {
                        item {
                            Column(modifier = Modifier.padding(top = 20.dp)) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                                Text(
                                    text = "BACA JUGA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                                )
                            }
                        }
                        items(state.relatedArticles, key = { "related_${it.id}" }) { related ->
                            CompactNewsCard(
                                article = related,
                                isBookmarked = related.id in state.bookmarkedIds,
                                onClick = { onArticleClick(related.id) },
                                onToggleBookmark = { viewModel.toggleRelatedBookmark(related) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleBlockView(
    block: ArticleBlock,
    fontSize: ReaderFontSize,
) {
    when (block) {
        is ArticleBlock.Heading -> {
            Text(
                text = block.text,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        is ArticleBlock.Paragraph -> {
            Text(
                text = block.text,
                fontSize = fontSize.bodySp.sp,
                lineHeight = fontSize.lineHeightSp.sp,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        is ArticleBlock.Quote -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(36.dp)
                        .background(MaterialTheme.colorScheme.primary),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = block.text,
                    fontSize = fontSize.bodySp.sp,
                    lineHeight = fontSize.lineHeightSp.sp,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        is ArticleBlock.ImageBlock -> {
            Column {
                AsyncImage(
                    model = block.url,
                    contentDescription = block.caption,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
                if (!block.caption.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = block.caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontStyle = FontStyle.Italic,
                    )
                }
            }
        }
        is ArticleBlock.ListBlock -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                block.items.forEachIndexed { idx, item ->
                    val prefix = if (block.ordered) "${idx + 1}." else "•"
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = prefix,
                            fontSize = fontSize.bodySp.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(24.dp),
                        )
                        Text(
                            text = item,
                            fontSize = fontSize.bodySp.sp,
                            lineHeight = fontSize.lineHeightSp.sp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

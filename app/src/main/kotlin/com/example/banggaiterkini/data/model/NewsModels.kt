package com.example.banggaiterkini.data.model

import kotlinx.serialization.Serializable

@Serializable
data class NewsArticle(
    val id: Long,
    val title: String,
    val excerpt: String,
    val contentHtml: String,
    val publishedAtIso: String,
    val publishedLabel: String,
    val relativeTimeLabel: String,
    val authorName: String,
    val categoryIds: List<Int>,
    val categoryNames: List<String>,
    val imageUrl: String?,
    val imageCaption: String?,
    val articleUrl: String,
    val readingMinutes: Int,
)

data class NewsCategory(
    val id: Int,
    val name: String,
    val count: Int,
)

data class PagedArticles(
    val articles: List<NewsArticle>,
    val page: Int,
    val totalPages: Int,
) {
    val hasMore: Boolean get() = page < totalPages
}

sealed interface ArticleBlock {
    data class Heading(val text: String, val level: Int) : ArticleBlock
    data class Paragraph(val text: String) : ArticleBlock
    data class Quote(val text: String) : ArticleBlock
    data class ImageBlock(val url: String, val caption: String?) : ArticleBlock
    data class ListBlock(val items: List<String>, val ordered: Boolean) : ArticleBlock
}

enum class ThemeMode(val label: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Terang"),
    DARK("Gelap"),
}

enum class ReaderFontSize(val label: String, val bodySp: Float, val lineHeightSp: Float) {
    SMALL("Kecil", 15f, 24f),
    MEDIUM("Sedang", 17f, 27f),
    LARGE("Besar", 20f, 31f),
}

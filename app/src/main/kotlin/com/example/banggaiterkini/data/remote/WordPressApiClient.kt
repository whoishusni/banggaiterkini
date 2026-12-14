package com.example.banggaiterkini.data.remote

import com.example.banggaiterkini.data.html.ArticleHtmlParser
import com.example.banggaiterkini.data.model.NewsArticle
import com.example.banggaiterkini.data.model.NewsCategory
import com.example.banggaiterkini.data.model.PagedArticles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class WordPressApiClient(
    private val baseUrl: String = "https://banggaiterkini.com/wp-json/wp/v2",
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    },
) {
    private val excludedCategorySlugs = setOf("uncategory", "uncategorized", "iklan")

    suspend fun fetchCategories(): List<NewsCategory> = withContext(Dispatchers.IO) {
        val url = "$baseUrl/categories".toHttpUrl().newBuilder()
            .addQueryParameter("per_page", "30")
            .addQueryParameter("orderby", "count")
            .addQueryParameter("order", "desc")
            .build()

        val body = executeGet(url.toString()).body
        val dtos = json.decodeFromString<List<WpCategoryDto>>(body)
        dtos.filter { dto ->
            dto.count > 0 && dto.slug.lowercase() !in excludedCategorySlugs
        }.map { dto ->
            NewsCategory(
                id = dto.id,
                name = ArticleHtmlParser.decodePlainText(dto.name),
                count = dto.count,
            )
        }.sortedWith(
            compareByDescending<NewsCategory> { it.name.equals("Berita Utama", ignoreCase = true) }
                .thenByDescending { it.count },
        )
    }

    suspend fun fetchPosts(
        page: Int = 1,
        perPage: Int = 12,
        categoryId: Int? = null,
        searchQuery: String? = null,
    ): PagedArticles = withContext(Dispatchers.IO) {
        val urlBuilder = "$baseUrl/posts".toHttpUrl().newBuilder()
            .addQueryParameter("_embed", "1")
            .addQueryParameter("page", page.toString())
            .addQueryParameter("per_page", perPage.toString())

        if (categoryId != null) {
            urlBuilder.addQueryParameter("categories", categoryId.toString())
        }
        if (!searchQuery.isNullOrBlank()) {
            urlBuilder.addQueryParameter("search", searchQuery.trim())
        }

        val response = executeGet(urlBuilder.build().toString())
        val dtos = json.decodeFromString<List<WpPostDto>>(response.body)
        val totalPages = response.totalPages.coerceAtLeast(page)

        PagedArticles(
            articles = dtos.map { it.toDomain() },
            page = page,
            totalPages = totalPages,
        )
    }

    suspend fun fetchPostById(postId: Long): NewsArticle = withContext(Dispatchers.IO) {
        val url = "$baseUrl/posts/$postId".toHttpUrl().newBuilder()
            .addQueryParameter("_embed", "1")
            .build()
        val response = executeGet(url.toString())
        json.decodeFromString<WpPostDto>(response.body).toDomain()
    }

    suspend fun fetchPostBySlug(slug: String): NewsArticle? = withContext(Dispatchers.IO) {
        val url = "$baseUrl/posts".toHttpUrl().newBuilder()
            .addQueryParameter("_embed", "1")
            .addQueryParameter("slug", slug)
            .build()
        val response = executeGet(url.toString())
        json.decodeFromString<List<WpPostDto>>(response.body).firstOrNull()?.toDomain()
    }

    companion object {
        fun extractSlugFromUrl(rawUrl: String): String? {
            val trimmed = rawUrl.trim().substringBefore("?").substringBefore("#").trimEnd('/')
            if (!trimmed.contains("banggaiterkini.com")) return null
            val path = trimmed.substringAfter("banggaiterkini.com").trim('/')
            if (path.isBlank()) return null
            return path.substringAfterLast('/').takeIf { it.isNotBlank() }
        }
    }

    private fun executeGet(url: String): HttpResult {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Gagal memuat data dari server (HTTP ${response.code})")
            }
            val body = response.body?.string() ?: throw IOException("Respons server kosong")
            val totalPages = response.header("X-WP-TotalPages")?.toIntOrNull() ?: 1
            return HttpResult(body = body, totalPages = totalPages)
        }
    }

    private data class HttpResult(
        val body: String,
        val totalPages: Int,
    )
}

internal fun WpPostDto.toDomain(): NewsArticle {
    val media = embedded?.featuredMedia?.firstOrNull()
    val author = embedded?.author?.firstOrNull()?.name?.takeIf { it.isNotBlank() } ?: "Redaksi"
    val categoryTerms = embedded?.terms
        ?.flatten()
        ?.filter { it.taxonomy == "category" }
        ?.map { ArticleHtmlParser.decodePlainText(it.name) }
        ?.filter {
            it.isNotBlank() &&
                !it.equals("Uncategory", ignoreCase = true) &&
                !it.equals("Iklan", ignoreCase = true)
        }
        .orEmpty()

    val cleanTitle = ArticleHtmlParser.decodePlainText(title.rendered)
    val cleanExcerpt = ArticleHtmlParser.decodePlainText(excerpt.rendered)
    val cleanCaption = media?.caption?.rendered
        ?.let { ArticleHtmlParser.decodePlainText(it) }
        ?.takeIf { it.isNotBlank() }

    return NewsArticle(
        id = id,
        title = cleanTitle,
        excerpt = cleanExcerpt,
        contentHtml = content.rendered,
        publishedAtIso = date,
        publishedLabel = ArticleHtmlParser.formatPublishedDate(date),
        relativeTimeLabel = ArticleHtmlParser.formatRelativeTime(date),
        authorName = author,
        categoryIds = categories,
        categoryNames = categoryTerms,
        imageUrl = media?.sourceUrl?.takeIf { it.startsWith("http") },
        imageCaption = cleanCaption,
        articleUrl = link,
        readingMinutes = ArticleHtmlParser.estimateReadingMinutes(content.rendered),
    )
}

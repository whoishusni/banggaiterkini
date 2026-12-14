package com.example.banggaiterkini.data

import com.example.banggaiterkini.data.local.BookmarkStore
import com.example.banggaiterkini.data.local.PreferencesStore
import com.example.banggaiterkini.data.model.NewsArticle
import com.example.banggaiterkini.data.model.NewsCategory
import com.example.banggaiterkini.data.model.PagedArticles
import com.example.banggaiterkini.data.model.ReaderFontSize
import com.example.banggaiterkini.data.model.ThemeMode
import com.example.banggaiterkini.data.network.ConnectivityObserver
import com.example.banggaiterkini.data.remote.WordPressApiClient
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.ConcurrentHashMap

class NewsRepository(
    private val apiClient: WordPressApiClient,
    private val bookmarkStore: BookmarkStore,
    private val preferencesStore: PreferencesStore,
    private val connectivityObserver: ConnectivityObserver,
) {
    private val articleCache = ConcurrentHashMap<Long, NewsArticle>()

    val bookmarks: Flow<List<NewsArticle>> = bookmarkStore.bookmarks
    val themeMode: Flow<ThemeMode> = preferencesStore.themeMode
    val readerFontSize: Flow<ReaderFontSize> = preferencesStore.readerFontSize
    val notificationsEnabled: Flow<Boolean> = preferencesStore.notificationsEnabled
    val isOnline: Flow<Boolean> = connectivityObserver.isOnline

    fun isNetworkAvailable(): Boolean = connectivityObserver.isConnectedNow()

    suspend fun getCategories(): List<NewsCategory> = apiClient.fetchCategories()

    suspend fun getPosts(
        page: Int = 1,
        perPage: Int = 12,
        categoryId: Int? = null,
        searchQuery: String? = null,
    ): PagedArticles {
        val result = apiClient.fetchPosts(
            page = page,
            perPage = perPage,
            categoryId = categoryId,
            searchQuery = searchQuery,
        )
        result.articles.forEach { articleCache[it.id] = it }
        return result
    }

    suspend fun getArticle(articleId: Long): NewsArticle {
        articleCache[articleId]?.let { return it }
        return runCatching {
            apiClient.fetchPostById(articleId).also { articleCache[it.id] = it }
        }.getOrElse { error ->
            bookmarkStore.getById(articleId) ?: throw error
        }
    }

    suspend fun resolveArticleIdFromUrl(url: String): Long? {
        val slug = WordPressApiClient.extractSlugFromUrl(url) ?: return null
        return runCatching {
            apiClient.fetchPostBySlug(slug)?.also { articleCache[it.id] = it }?.id
        }.getOrNull()
    }

    fun isBookmarked(articleId: Long): Flow<Boolean> = bookmarkStore.isBookmarked(articleId)

    suspend fun toggleBookmark(article: NewsArticle): Boolean = bookmarkStore.toggle(article)

    suspend fun removeBookmark(articleId: Long) = bookmarkStore.remove(articleId)

    suspend fun setThemeMode(mode: ThemeMode) = preferencesStore.setThemeMode(mode)

    suspend fun setReaderFontSize(size: ReaderFontSize) = preferencesStore.setReaderFontSize(size)

    suspend fun setNotificationsEnabled(enabled: Boolean) = preferencesStore.setNotificationsEnabled(enabled)
}

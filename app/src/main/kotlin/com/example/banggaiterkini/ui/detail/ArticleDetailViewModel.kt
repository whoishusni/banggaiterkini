package com.example.banggaiterkini.ui.detail

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.banggaiterkini.data.NewsRepository
import com.example.banggaiterkini.data.html.ArticleHtmlParser
import com.example.banggaiterkini.data.model.ArticleBlock
import com.example.banggaiterkini.data.model.NewsArticle
import com.example.banggaiterkini.data.model.ReaderFontSize
import kotlinx.coroutines.launch

data class ArticleDetailUiState(
    val article: NewsArticle? = null,
    val blocks: List<ArticleBlock> = emptyList(),
    val relatedArticles: List<NewsArticle> = emptyList(),
    val bookmarkedIds: Set<Long> = emptySet(),
    val isBookmarked: Boolean = false,
    val fontSize: ReaderFontSize = ReaderFontSize.MEDIUM,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

class ArticleDetailViewModel(
    private val articleId: Long,
    private val repository: NewsRepository,
) : ViewModel() {

    private val _uiState = MutableLiveData(ArticleDetailUiState())
    val uiState: LiveData<ArticleDetailUiState> = _uiState

    init {
        observeUserState()
        loadArticle()
    }

    private fun observeUserState() {
        viewModelScope.launch {
            repository.bookmarks.collect { bookmarks ->
                val ids = bookmarks.map { it.id }.toSet()
                updateState {
                    it.copy(
                        bookmarkedIds = ids,
                        isBookmarked = articleId in ids,
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.readerFontSize.collect { fontSize ->
                updateState { it.copy(fontSize = fontSize) }
            }
        }
    }

    fun loadArticle() {
        viewModelScope.launch {
            updateState { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                repository.getArticle(articleId)
            }.onSuccess { article ->
                val blocks = ArticleHtmlParser.parseArticleBlocks(article.contentHtml)
                updateState {
                    it.copy(
                        article = article,
                        blocks = blocks,
                        isLoading = false,
                        errorMessage = null,
                    )
                }
                loadRelated(article)
            }.onFailure { error ->
                updateState {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Gagal memuat artikel.",
                    )
                }
            }
        }
    }

    private fun loadRelated(article: NewsArticle) {
        val primaryCategoryId = article.categoryIds.firstOrNull()
        viewModelScope.launch {
            runCatching {
                repository.getPosts(page = 1, perPage = 6, categoryId = primaryCategoryId)
            }.onSuccess { paged ->
                val related = paged.articles
                    .filter { it.id != article.id }
                    .take(4)
                updateState { it.copy(relatedArticles = related) }
            }
        }
    }

    fun toggleBookmark() {
        val article = _uiState.value?.article ?: return
        viewModelScope.launch {
            repository.toggleBookmark(article)
        }
    }

    fun toggleRelatedBookmark(article: NewsArticle) {
        viewModelScope.launch {
            repository.toggleBookmark(article)
        }
    }

    fun setFontSize(size: ReaderFontSize) {
        viewModelScope.launch {
            repository.setReaderFontSize(size)
        }
    }

    private inline fun updateState(transform: (ArticleDetailUiState) -> ArticleDetailUiState) {
        _uiState.value = transform(_uiState.value ?: ArticleDetailUiState())
    }

    companion object {
        fun factory(articleId: Long, repository: NewsRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ArticleDetailViewModel(articleId, repository) as T
            }
    }
}

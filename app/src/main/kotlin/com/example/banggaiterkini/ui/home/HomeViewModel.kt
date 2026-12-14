package com.example.banggaiterkini.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.banggaiterkini.data.NewsRepository
import com.example.banggaiterkini.data.model.NewsArticle
import com.example.banggaiterkini.data.model.NewsCategory
import kotlinx.coroutines.launch

data class HomeUiState(
    val categories: List<NewsCategory> = emptyList(),
    val selectedCategoryId: Int? = null,
    val articles: List<NewsArticle> = emptyList(),
    val bookmarkedIds: Set<Long> = emptySet(),
    val isOnline: Boolean = true,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val currentPage: Int = 1,
    val errorMessage: String? = null,
)

class HomeViewModel(private val repository: NewsRepository) : ViewModel() {

    private val _uiState = MutableLiveData(HomeUiState(isOnline = repository.isNetworkAvailable()))
    val uiState: LiveData<HomeUiState> = _uiState

    init {
        observeBookmarks()
        observeConnectivity()
        loadInitial()
    }

    private fun observeConnectivity() {
        viewModelScope.launch {
            repository.isOnline.collect { online ->
                val wasOffline = _uiState.value?.isOnline == false
                updateState { it.copy(isOnline = online) }
                if (online && wasOffline && (_uiState.value?.articles ?: emptyList()).isEmpty()) {
                    refresh()
                }
            }
        }
    }

    private fun observeBookmarks() {
        viewModelScope.launch {
            repository.bookmarks.collect { bookmarks ->
                val ids = bookmarks.map { it.id }.toSet()
                updateState { it.copy(bookmarkedIds = ids) }
            }
        }
    }

    private fun loadInitial() {
        viewModelScope.launch {
            updateState { it.copy(isLoading = true, errorMessage = null) }
            runCatching { repository.getCategories() }
                .onSuccess { cats -> updateState { it.copy(categories = cats) } }
            fetchPage(page = 1, reset = true)
        }
    }

    fun selectCategory(categoryId: Int?) {
        val current = _uiState.value ?: HomeUiState()
        if (current.selectedCategoryId == categoryId && current.articles.isNotEmpty()) return
        updateState {
            it.copy(
                selectedCategoryId = categoryId,
                isLoading = true,
                errorMessage = null,
                articles = emptyList(),
            )
        }
        viewModelScope.launch {
            fetchPage(page = 1, reset = true)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            updateState { it.copy(isRefreshing = true, errorMessage = null) }
            if ((_uiState.value?.categories ?: emptyList()).isEmpty()) {
                runCatching { repository.getCategories() }
                    .onSuccess { cats -> updateState { it.copy(categories = cats) } }
            }
            fetchPage(page = 1, reset = true)
        }
    }

    fun loadMore() {
        val current = _uiState.value ?: return
        if (current.isLoading || current.isRefreshing || current.isLoadingMore || !current.hasMore) return
        updateState { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            fetchPage(page = current.currentPage + 1, reset = false)
        }
    }

    fun toggleBookmark(article: NewsArticle) {
        viewModelScope.launch {
            repository.toggleBookmark(article)
        }
    }

    private suspend fun fetchPage(page: Int, reset: Boolean) {
        if (!repository.isNetworkAvailable()) {
            updateState { state ->
                state.copy(
                    isOnline = false,
                    isLoading = false,
                    isRefreshing = false,
                    isLoadingMore = false,
                    errorMessage = "Tidak ada koneksi internet. Periksa Wi-Fi atau data seluler Anda.",
                )
            }
            return
        }
        val categoryId = _uiState.value?.selectedCategoryId
        runCatching {
            repository.getPosts(page = page, categoryId = categoryId)
        }.onSuccess { paged ->
            updateState { state ->
                val merged = if (reset) {
                    paged.articles
                } else {
                    (state.articles + paged.articles).distinctBy { it.id }
                }
                state.copy(
                    articles = merged,
                    currentPage = paged.page,
                    hasMore = paged.hasMore,
                    isLoading = false,
                    isRefreshing = false,
                    isLoadingMore = false,
                    errorMessage = null,
                )
            }
        }.onFailure { error ->
            updateState { state ->
                state.copy(
                    isLoading = false,
                    isRefreshing = false,
                    isLoadingMore = false,
                    errorMessage = error.message ?: "Tidak dapat memuat berita. Periksa koneksi internet Anda.",
                )
            }
        }
    }

    private inline fun updateState(transform: (HomeUiState) -> HomeUiState) {
        _uiState.value = transform(_uiState.value ?: HomeUiState())
    }

    companion object {
        fun factory(repository: NewsRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    HomeViewModel(repository) as T
            }
    }
}

package com.example.banggaiterkini.ui.search

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.banggaiterkini.data.NewsRepository
import com.example.banggaiterkini.data.model.NewsArticle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val results: List<NewsArticle> = emptyList(),
    val bookmarkedIds: Set<Long> = emptySet(),
    val isOnline: Boolean = true,
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val errorMessage: String? = null,
)

class SearchViewModel(private val repository: NewsRepository) : ViewModel() {

    private val _uiState = MutableLiveData(SearchUiState(isOnline = repository.isNetworkAvailable()))
    val uiState: LiveData<SearchUiState> = _uiState
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            repository.bookmarks.collect { bookmarks ->
                val ids = bookmarks.map { it.id }.toSet()
                updateState { it.copy(bookmarkedIds = ids) }
            }
        }
        viewModelScope.launch {
            repository.isOnline.collect { online ->
                updateState { it.copy(isOnline = online) }
            }
        }
    }

    fun onQueryChange(newQuery: String) {
        updateState { it.copy(query = newQuery, errorMessage = null) }
        searchJob?.cancel()
        if (newQuery.isBlank()) {
            updateState { it.copy(results = emptyList(), isSearching = false, hasSearched = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(450)
            executeSearch(newQuery)
        }
    }

    fun submitSearch() {
        val q = _uiState.value?.query.orEmpty()
        if (q.isBlank()) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            executeSearch(q)
        }
    }

    fun toggleBookmark(article: NewsArticle) {
        viewModelScope.launch { repository.toggleBookmark(article) }
    }

    private suspend fun executeSearch(query: String) {
        if (!repository.isNetworkAvailable()) {
            updateState {
                it.copy(
                    isOnline = false,
                    isSearching = false,
                    hasSearched = true,
                    errorMessage = "Tidak ada koneksi internet. Periksa Wi-Fi atau data seluler Anda.",
                )
            }
            return
        }
        updateState { it.copy(isSearching = true, errorMessage = null) }
        runCatching {
            repository.getPosts(page = 1, perPage = 20, searchQuery = query)
        }.onSuccess { paged ->
            updateState {
                it.copy(
                    results = paged.articles,
                    isSearching = false,
                    hasSearched = true,
                )
            }
        }.onFailure { error ->
            updateState {
                it.copy(
                    isSearching = false,
                    hasSearched = true,
                    errorMessage = error.message ?: "Pencarian gagal. Periksa koneksi internet Anda.",
                )
            }
        }
    }

    private inline fun updateState(transform: (SearchUiState) -> SearchUiState) {
        _uiState.value = transform(_uiState.value ?: SearchUiState())
    }

    companion object {
        fun factory(repository: NewsRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    SearchViewModel(repository) as T
            }
    }
}

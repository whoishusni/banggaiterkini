package com.example.banggaiterkini.ui.bookmarks

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.banggaiterkini.data.NewsRepository
import com.example.banggaiterkini.data.model.NewsArticle
import kotlinx.coroutines.launch

class BookmarksViewModel(private val repository: NewsRepository) : ViewModel() {

    val bookmarks: LiveData<List<NewsArticle>> = repository.bookmarks.asLiveData()

    fun removeBookmark(articleId: Long) {
        viewModelScope.launch {
            repository.removeBookmark(articleId)
        }
    }

    companion object {
        fun factory(repository: NewsRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    BookmarksViewModel(repository) as T
            }
    }
}

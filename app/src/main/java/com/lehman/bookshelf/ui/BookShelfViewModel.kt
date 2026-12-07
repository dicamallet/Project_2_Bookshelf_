package com.lehman.bookshelf.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lehman.bookshelf.model.BookEntity
import com.lehman.bookshelf.model.BookItem
import com.lehman.bookshelf.repository.BookRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data class Success(val books: List<BookItem>) : SearchUiState
    data class Error(val message: String) : SearchUiState
}

class BookShelfViewModel(
    private val repository: BookRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchUiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val searchUiState: StateFlow<SearchUiState> = _searchUiState.asStateFlow()

    // Reactive Room stream exposed as StateFlow
    val savedBooks: StateFlow<List<BookEntity>> = repository.savedBooksStream
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    // Fast lookup set for "Saved in Library" badges on the Search screen
    val savedBookIds: StateFlow<Set<String>> = savedBooks
        .map { list -> list.map { it.id }.toSet() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet()
        )

    fun onQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun executeSearch() {
        val query = _searchQuery.value.trim()
        if (query.isEmpty()) return

        _searchUiState.value = SearchUiState.Loading
        viewModelScope.launch {
            repository.searchRemoteBooks(query)
                .onSuccess { books ->
                    _searchUiState.value = SearchUiState.Success(books)
                }
                .onFailure { error ->
                    _searchUiState.value = SearchUiState.Error(
                        error.localizedMessage ?: "Network error. Check your connection."
                    )
                }
        }
    }

    fun addToLibrary(book: BookItem) {
        viewModelScope.launch {
            repository.saveBook(book)
        }
    }

    fun removeFromLibrary(book: BookEntity) {
        viewModelScope.launch {
            repository.deleteBook(book)
        }
    }

    fun toggleReadStatus(book: BookEntity) {
        viewModelScope.launch {
            repository.toggleReadStatus(book.id, !book.isCompleted)
        }
    }

    companion object {
        fun provideFactory(repository: BookRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return BookShelfViewModel(repository) as T
                }
            }
    }
}

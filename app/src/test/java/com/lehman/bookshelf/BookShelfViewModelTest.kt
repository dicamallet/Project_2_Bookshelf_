package com.lehman.bookshelf

import com.lehman.bookshelf.model.BookEntity
import com.lehman.bookshelf.model.BookItem
import com.lehman.bookshelf.model.toEntity
import com.lehman.bookshelf.repository.BookRepository
import com.lehman.bookshelf.ui.BookShelfViewModel
import com.lehman.bookshelf.ui.SearchUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val testDispatcher: TestDispatcher = StandardTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }
    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

class FakeBookRepository : BookRepository {
    var shouldReturnError = false
    var fakeRemoteResults: List<BookItem> = emptyList()

    private val _savedBooks = MutableStateFlow<List<BookEntity>>(emptyList())
    override val savedBooksStream: Flow<List<BookEntity>> = _savedBooks

    override suspend fun searchRemoteBooks(query: String): Result<List<BookItem>> {
        return if (shouldReturnError) {
            Result.failure(RuntimeException("Simulated network failure"))
        } else {
            Result.success(fakeRemoteResults)
        }
    }

    override suspend fun saveBook(book: BookItem) {
        _savedBooks.update { current ->
            current.filterNot { it.id == book.id } + book.toEntity()
        }
    }

    override suspend fun deleteBook(book: BookEntity) {
        _savedBooks.update { current -> current.filterNot { it.id == book.id } }
    }

    override suspend fun toggleReadStatus(bookId: String, isCompleted: Boolean) {
        _savedBooks.update { current ->
            current.map { if (it.id == bookId) it.copy(isCompleted = isCompleted) else it }
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BookShelfViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var fakeRepository: FakeBookRepository
    private lateinit var viewModel: BookShelfViewModel

    @Before
    fun setup() {
        fakeRepository = FakeBookRepository()
        viewModel = BookShelfViewModel(fakeRepository)
    }

    @Test
    fun `executeSearch transitions from Idle to Loading to Success`() = runTest {
        val sampleBooks = listOf(
            BookItem(id = "/works/1", title = "Clean Code", author = "Robert Martin", coverUrl = null)
        )
        fakeRepository.fakeRemoteResults = sampleBooks

        assertEquals(SearchUiState.Idle, viewModel.searchUiState.value)

        viewModel.onQueryChanged("Clean Code")
        viewModel.executeSearch()


        assertEquals(SearchUiState.Loading, viewModel.searchUiState.value)

        advanceUntilIdle()

        val state = viewModel.searchUiState.value
        assertTrue(state is SearchUiState.Success)
        assertEquals(sampleBooks, (state as SearchUiState.Success).books)
    }

    @Test
    fun `executeSearch transitions to Error when repository fails`() = runTest {
        fakeRepository.shouldReturnError = true

        viewModel.onQueryChanged("Kotlin")
        viewModel.executeSearch()
        advanceUntilIdle()

        val state = viewModel.searchUiState.value
        assertTrue(state is SearchUiState.Error)
        assertEquals("Simulated network failure", (state as SearchUiState.Error).message)
    }

    @Test
    fun `addToLibrary toggleReadStatus and removeFromLibrary update savedBooks stream`() = runTest {

        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.savedBooks.collect {}
        }

        val book = BookItem(id = "/works/42", title = "Dune", author = "Frank Herbert", coverUrl = null)
        viewModel.addToLibrary(book)
        advanceUntilIdle()

        assertEquals(1, viewModel.savedBooks.value.size)
        assertFalse(viewModel.savedBooks.value.first().isCompleted)

        val savedEntity = viewModel.savedBooks.value.first()
        viewModel.toggleReadStatus(savedEntity)
        advanceUntilIdle()

        assertTrue(viewModel.savedBooks.value.first().isCompleted)

        viewModel.removeFromLibrary(viewModel.savedBooks.value.first())
        advanceUntilIdle()

        assertTrue(viewModel.savedBooks.value.isEmpty())
        collectJob.cancel()
    }
}

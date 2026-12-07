package com.lehman.bookshelf.repository

import com.lehman.bookshelf.local.BookDao
import com.lehman.bookshelf.model.BookEntity
import com.lehman.bookshelf.model.BookItem
import com.lehman.bookshelf.model.toEntity
import com.lehman.bookshelf.network.BookApiService
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

interface BookRepository {
    val savedBooksStream: Flow<List<BookEntity>>
    suspend fun searchRemoteBooks(query: String): Result<List<BookItem>>
    suspend fun saveBook(book: BookItem)
    suspend fun deleteBook(book: BookEntity)
    suspend fun toggleReadStatus(bookId: String, isCompleted: Boolean)
}

class BookRepositoryImpl(
    private val apiService: BookApiService,
    private val bookDao: BookDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : BookRepository {

    override val savedBooksStream: Flow<List<BookEntity>> = bookDao.getAllSavedBooks()

    override suspend fun searchRemoteBooks(query: String): Result<List<BookItem>> =
        withContext(ioDispatcher) {
            try {
                val response = apiService.searchBooks(query.trim())
                Result.success(response.docs.map { it.toDomain() })
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun saveBook(book: BookItem) = withContext(ioDispatcher) {
        bookDao.insertBook(book.toEntity())
    }

    override suspend fun deleteBook(book: BookEntity) = withContext(ioDispatcher) {
        bookDao.deleteBook(book)
    }

    override suspend fun toggleReadStatus(bookId: String, isCompleted: Boolean) =
        withContext(ioDispatcher) {
            bookDao.updateReadStatus(bookId, isCompleted)
        }
}

package com.lehman.bookshelf

import android.app.Application
import com.lehman.bookshelf.local.BookDatabase
import com.lehman.bookshelf.network.BookApiService
import com.lehman.bookshelf.repository.BookRepository
import com.lehman.bookshelf.repository.BookRepositoryImpl

class AppContainer(application: Application) {
    private val database by lazy { BookDatabase.getInstance(application) }
    private val apiService by lazy { BookApiService.create() }
    val bookRepository: BookRepository by lazy {
        BookRepositoryImpl(apiService, database.bookDao())
    }
}

class BookShelfApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

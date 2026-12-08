package com.mukund.bookcompanion.ui.home

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.datastore.core.DataStore
import com.mukund.bookcompanion.R
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mukund.bookcompanion.core.Constants.Companion.NEW_BOOK_ID
import com.mukund.bookcompanion.data.network.BooksDao
import com.mukund.bookcompanion.domain.model.Book
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

val SORT_OPTION_KEY = stringPreferencesKey("sort_option")

enum class SortOption(@StringRes val labelRes: Int) {
    TITLE(R.string.sort_title),
    YEAR(R.string.sort_year),
}

/** Explicit load state for the single-book detail (Overview) screen. */
sealed interface BookDetailState {
    data object Loading : BookDetailState
    data object NotFound : BookDetailState
    data class Loaded(val book: Book) : BookDetailState
}

@HiltViewModel
class BooksViewModel @Inject constructor(
    private val booksDao: BooksDao,
    private val dataStore: DataStore<Preferences>,
) : ViewModel() {

    var books: List<Book> by mutableStateOf(emptyList())
        private set

    var sortOption by mutableStateOf(SortOption.TITLE)
        private set

    // Drives the Overview screen: Loading → Loaded(book) / NotFound.
    var bookDetail: BookDetailState by mutableStateOf(BookDetailState.Loading)
        private set

    private var booksFetchJob: Job? = null
    private var bookFetchJob: Job? = null

    init {
        viewModelScope.launch {
            val stored = dataStore.data.map { it[SORT_OPTION_KEY] }.first()
            stored?.let { name ->
                SortOption.entries.firstOrNull { it.name == name }?.let { sortOption = it }
            }
            getBooks()
        }
    }

    fun updateSortOption(option: SortOption) {
        sortOption = option
        viewModelScope.launch { dataStore.edit { it[SORT_OPTION_KEY] = option.name } }
        getBooks()
    }

    fun getBook(id: Int) {
        bookFetchJob?.cancel()
        bookFetchJob = viewModelScope.launch {
            bookDetail = BookDetailState.Loading
            booksDao.getBook(id).collectLatest { fetched ->
                bookDetail = when (fetched) {
                    null -> BookDetailState.NotFound
                    else -> BookDetailState.Loaded(fetched)
                }
            }
        }
    }

    fun getBooks() {
        booksFetchJob?.cancel()
        booksFetchJob = viewModelScope.launch {
            when (sortOption) {
                SortOption.TITLE -> booksDao.getBooksSortedByTitle()
                SortOption.YEAR  -> booksDao.getBooksSortedByYear()
            }.collectLatest { this@BooksViewModel.books = it }
        }
    }

    suspend fun getBooksSnapshot(): List<Book> = when (sortOption) {
        SortOption.TITLE -> booksDao.getBooksSortedByTitle()
        SortOption.YEAR  -> booksDao.getBooksSortedByYear()
    }.first()

    fun addBook(book: Book) = viewModelScope.launch(Dispatchers.IO) {
        booksDao.addBook(book)
    }

    /** Insert when the book has no id yet, otherwise update. Returns the write job. */
    fun saveBook(book: Book): Job =
        if (book.id == NEW_BOOK_ID) addBook(book) else updateBook(book)

    fun updateBook(book: Book) = viewModelScope.launch(Dispatchers.IO) {
        booksDao.updateBook(book)
    }

    fun deleteBook(book: Book) = viewModelScope.launch(Dispatchers.IO) {
        booksDao.deleteBook(book)
    }

    suspend fun insertAllBooks(books: List<Book>) {
        withContext(Dispatchers.IO) {
            booksDao.insertAll(books)
        }
    }

}

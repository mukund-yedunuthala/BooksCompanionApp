package com.mukund.bookcompanion.ui.home

import androidx.annotation.StringRes
import com.mukund.bookcompanion.R
import com.mukund.bookcompanion.domain.model.Book

enum class BookCategory(
    val statusLabel: String?,
    @StringRes val labelRes: Int,
) {
    All(null, R.string.category_all),
    Read("Read", R.string.category_read),
    Unread("Unread", R.string.category_unread),
    Reading("Reading", R.string.category_reading);

    companion object {
        fun statusOf(value: String?): BookCategory? =
            entries.firstOrNull { it.statusLabel?.equals(value, ignoreCase = true) == true }
    }
}

/** Same (title, author, year) as another entry, ignoring the one being edited. */
internal fun isDuplicateEntry(
    books: List<Book>,
    excludeId: Int?,
    title: String,
    author: String,
    year: Long,
): Boolean = books.any { book ->
    book.id != excludeId &&
        book.title.trim().equals(title.trim(), ignoreCase = true) &&
        book.author.trim().equals(author.trim(), ignoreCase = true) &&
        book.year == year
}

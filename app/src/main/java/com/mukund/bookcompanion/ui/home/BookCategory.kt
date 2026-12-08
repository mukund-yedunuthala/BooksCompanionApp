package com.mukund.bookcompanion.ui.home

import androidx.annotation.StringRes
import com.mukund.bookcompanion.R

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

package com.mukund.bookcompanion.core

class Constants {
    companion object {
        //Room
        const val BOOK_TABLE = "book_table"

        //Screens
        const val BOOKS_SCREEN = "Books"
        const val SETTINGS_SCREEN = "Settings"
        const val LIBRARIES_SCREEN = "Libraries"
        const val OVERVIEW_SCREEN = "Overview"
        const val EDITOR_SCREEN = "Editor"
        const val BACKUP_SCREEN = "Backup"

        //Arguments
        const val BOOK_ID = "bookId"

        // Sentinel id for a book that Room has not inserted yet
        const val NEW_BOOK_ID = 0

        //Empty optional value
        const val NO_VALUE = ""
    }
}
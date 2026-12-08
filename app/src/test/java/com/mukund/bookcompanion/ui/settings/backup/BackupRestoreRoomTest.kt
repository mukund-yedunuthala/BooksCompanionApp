package com.mukund.bookcompanion.ui.settings.backup

import android.content.ContentResolver
import android.net.Uri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import com.mukund.bookcompanion.data.network.BooksDatabase
import com.mukund.bookcompanion.domain.model.Book
import com.mukund.bookcompanion.ui.home.BooksViewModel
import com.mukund.bookcompanion.util.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Restores into a real Room database. The fake DAO records the list it was given, so it cannot
 * show what SQLite does with explicit ids and REPLACE.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class BackupRestoreRoomTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var database: BooksDatabase
    private lateinit var viewModel: BooksViewModel
    private val mockResolver = mockk<ContentResolver>(relaxed = true)
    private val mockUri = mockk<Uri>()

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            BooksDatabase::class.java,
        )
            .allowMainThreadQueries()
            .build()
        viewModel = BooksViewModel(
            database.booksDao(),
            PreferenceDataStoreFactory.create(
                scope = CoroutineScope(mainDispatcherRule.testDispatcher),
                produceFile = { tempFolder.newFile("prefs_${System.nanoTime()}.preferences_pb") },
            ),
        )
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun restore_batchWithAutoAndExplicitIds_keepsEveryBook() = runBlocking {
        repeat(8) { index -> database.booksDao().addBook(book(0, "Filler $index")) }

        // One row without an id and one with id 9 in the same batch. If the id-0 row is
        // inserted first it takes the next auto id (9) and REPLACE drops the other book.
        every { mockResolver.openInputStream(mockUri) } returns """[
            {"id":0,"title":"Auto","author":"A","year":2000},
            {"id":9,"title":"Explicit","author":"B","year":2001}
        ]""".byteInputStream()

        val result = importBackupFile(viewModel, mockResolver, mockUri)

        val titles = database.booksDao().getBooksSortedByTitle().first().map { it.title }
        assertEquals(10, titles.size)
        assertEquals(listOf("Auto", "Explicit"), titles.filter { it == "Auto" || it == "Explicit" })
        assertEquals(ImportResult.Success(2), result)
    }

    @Test
    fun restore_twoRowsWithoutIds_insertsBoth() = runBlocking {
        // Book only says id 0 means "let Room assign one"; if that were literal rowid 0 the
        // second row would replace the first.
        every { mockResolver.openInputStream(mockUri) } returns """[
            {"title":"First","author":"A","year":2000},
            {"title":"Second","author":"B","year":2001}
        ]""".byteInputStream()

        val result = importBackupFile(viewModel, mockResolver, mockUri)

        val titles = database.booksDao().getBooksSortedByTitle().first().map { it.title }
        assertEquals(listOf("First", "Second"), titles)
        assertEquals(ImportResult.Success(2), result)
    }

    @Test
    fun restore_twice_doesNotDuplicateBooks() = runBlocking {
        database.booksDao().addBook(book(0, "Local"))

        val json = """[{"id":1,"title":"Foreign","author":"Them","year":1999}]"""
        every { mockResolver.openInputStream(mockUri) } returns json.byteInputStream()

        importBackupFile(viewModel, mockResolver, mockUri)
        importBackupFile(viewModel, mockResolver, mockUri)

        val titles = database.booksDao().getBooksSortedByTitle().first().map { it.title }
        assertEquals(listOf("Foreign", "Local"), titles)
    }

    private fun book(id: Int, title: String) = Book(
        id = id,
        title = title,
        author = "Author",
        year = 2000,
        status = "Read",
        genre = "",
        isbn = "",
    )
}

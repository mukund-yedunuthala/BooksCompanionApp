package com.mukund.bookcompanion.ui.settings.backup

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.google.gson.reflect.TypeToken
import com.google.gson.stream.JsonWriter
import com.mukund.bookcompanion.domain.model.Book
import com.mukund.bookcompanion.ui.home.BookCategory
import com.mukund.bookcompanion.ui.home.BooksViewModel
import com.mukund.bookcompanion.ui.home.components.isDuplicateEntry
import kotlinx.coroutines.CancellationException
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val MAX_BACKUP_BYTES = 10 * 1024 * 1024  // 10 MB

/** Outcome of a restore so the caller can give the user honest feedback. */
sealed interface ImportResult {
    data class Success(val count: Int) : ImportResult
    data object EmptyStream : ImportResult
    data object IoFailure : ImportResult
    data object FileTooLarge : ImportResult
    data object Malformed : ImportResult
    data object RestoreFailed : ImportResult
}

/** Outcome of an export. */
sealed interface ExportResult {
    data object Success : ExportResult
    data object NoOutputStream : ExportResult
    data object FileTooLarge : ExportResult
    data object Failure : ExportResult
}

suspend fun importBackupFile(
    viewModel: BooksViewModel,
    contentResolver: ContentResolver,
    uri: Uri,
): ImportResult {
    return try {
        val inputStream = contentResolver.openInputStream(uri) ?: return ImportResult.EmptyStream
        inputStream.use { stream ->
            val bytes = readBackupBytes(stream) ?: return ImportResult.FileTooLarge
            val backupData = bytes.decodeToString()
            val books = try {
                Gson().fromJson(backupData, Array<Book>::class.java) ?: return ImportResult.Malformed
            } catch (e: JsonSyntaxException) {
                return ImportResult.Malformed
            }
            // unchecked: Gson reflection-fills missing fields, so partial JSON parses into
            // rows with null "non-null" fields. Room would reject them one book at a time;
            // reject the whole file here instead of failing the write half-way.
            val parsed = books.filterNotNull()
            if (parsed.size != books.size) return ImportResult.Malformed
            @Suppress("SENSELESS_COMPARISON")
            if (parsed.any { it.title == null || it.author == null }) {
                return ImportResult.Malformed
            }
            // Same reason: a missing status/genre/isbn arrives as null and would fail the
            // NOT NULL insert. Fill in what the app itself would have written.
            @Suppress("USELESS_ELVIS")
            val normalized = parsed.map { book ->
                book.copy(
                    status = BookCategory.statusOf(book.status)?.statusLabel
                        ?: BookCategory.Unread.statusLabel.orEmpty(),
                    genre = book.genre ?: "",
                    isbn = book.isbn ?: "",
                )
            }
            // Reuse the row of a book that is already in the library — matched by id or by the
            // same title/author/year — so restoring the same backup again updates that row
            // instead of adding a copy. A different local book with the same id is never
            // overwritten; its row is left alone and the imported book gets a new id.
            val existing = viewModel.getBooksSnapshot()
            val existingById = existing.associateBy { it.id }
            val claimedIds = mutableSetOf<Int>()
            val toInsert = normalized.map { book ->
                val idOwner = existingById[book.id]
                val sameBookById = idOwner != null && isDuplicateEntry(
                    books = listOf(idOwner),
                    excludeId = null,
                    title = book.title,
                    author = book.author,
                    year = book.year,
                )
                val localMatch = existing.firstOrNull {
                    isDuplicateEntry(
                        books = listOf(it),
                        excludeId = null,
                        title = book.title,
                        author = book.author,
                        year = book.year,
                    )
                }
                val id = when {
                    sameBookById && claimedIds.add(book.id) -> book.id
                    localMatch != null -> localMatch.id
                    book.id != 0 && idOwner == null && claimedIds.add(book.id) -> book.id
                    else -> 0
                }
                book.copy(id = id)
            }
                // Insert rows that bring their own id before auto-generated ones: a fresh id is
                // max(rowid)+1, which could otherwise collide with an explicit id later in the list.
                .sortedBy { it.id == 0 }
            try {
                viewModel.insertAllBooks(toInsert)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                return ImportResult.RestoreFailed
            }
            ImportResult.Success(toInsert.size)
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: IOException) {
        ImportResult.IoFailure
    } catch (_: SecurityException) {
        ImportResult.IoFailure
    } catch (_: Exception) {
        ImportResult.IoFailure
    }
}

private fun readBackupBytes(stream: InputStream): ByteArray? {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var totalBytes = 0

    while (true) {
        val remainingIncludingOverflowByte = MAX_BACKUP_BYTES + 1 - totalBytes
        val bytesRead = stream.read(buffer, 0, minOf(buffer.size, remainingIncludingOverflowByte))
        if (bytesRead < 0) break
        if (bytesRead == 0) {
            val nextByte = stream.read()
            if (nextByte < 0) break
            if (totalBytes == MAX_BACKUP_BYTES) return null
            output.write(nextByte)
            totalBytes++
            continue
        }
        totalBytes += bytesRead
        if (totalBytes > MAX_BACKUP_BYTES) return null
        output.write(buffer, 0, bytesRead)
    }

    return output.toByteArray()
}

fun createBackupIntent(): Intent {
    val timestamp = SimpleDateFormat("yyyyMMddHHmmss", Locale.getDefault()).format(Date())
    val defaultFileName = "bookCompanion_backup_$timestamp.json"
    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT)
    intent.addCategory(Intent.CATEGORY_OPENABLE)
    intent.type = "application/json"
    intent.putExtra(Intent.EXTRA_TITLE, defaultFileName)

    return intent
}

fun performBackup(resolver: ContentResolver, books: List<Book>, backupUri: Uri): ExportResult {
    // Serialize into bytes directly: going through a String doubles peak memory for no gain.
    val buffer = ByteArrayOutputStream()
    JsonWriter(OutputStreamWriter(buffer, Charsets.UTF_8)).use { json ->
        Gson().toJson(books, object : TypeToken<List<Book>>() {}.type, json)
    }
    if (buffer.size() > MAX_BACKUP_BYTES) return ExportResult.FileTooLarge
    val outputStream = resolver.openOutputStream(backupUri) ?: return ExportResult.NoOutputStream
    outputStream.use { stream ->
        buffer.writeTo(stream)
    }
    return ExportResult.Success
}

package com.mukund.bookcompanion.ui.editor

import com.mukund.bookcompanion.design.BookCompanionBorders
import com.mukund.bookcompanion.design.BookCompanionSpacing
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.mukund.bookcompanion.R
import com.mukund.bookcompanion.core.Constants.Companion.NEW_BOOK_ID
import com.mukund.bookcompanion.domain.model.Book
import com.mukund.bookcompanion.ui.home.BookCategory
import com.mukund.bookcompanion.ui.home.BookDetailState
import com.mukund.bookcompanion.ui.home.BooksViewModel
import com.mukund.bookcompanion.ui.home.components.CategoryButtonGroupNew
import com.mukund.bookcompanion.ui.home.components.EditorialDateField
import com.mukund.bookcompanion.ui.home.components.EditorialTextField
import com.mukund.bookcompanion.ui.home.isDuplicateEntry
import com.mukund.bookcompanion.ui.settings.components.BackNavRow
import com.mukund.bookcompanion.ui.theme.AppType
import com.mukund.bookcompanion.ui.theme.bookColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookEditor(
    bookId: Int,
    backPress: () -> Unit,
    viewModel: BooksViewModel = hiltViewModel(),
) {
    LaunchedEffect(bookId) {
        // The duplicate check compares against all other books.
        viewModel.getBooks()
        if (bookId != NEW_BOOK_ID) viewModel.getBook(bookId)
    }

    val scope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }
    // One write at a time, and the screen cannot be left until it completes:
    // popping clears the ViewModel, which cancels its write.
    val saveBook: (Book) -> Unit = { book ->
        if (!isSaving) {
            isSaving = true
            scope.afterCompletion(viewModel.saveBook(book)) {
                isSaving = false
                backPress()
            }
        }
    }
    BackHandler(enabled = isSaving) { }

    Scaffold(
        containerColor = bookColors.paper,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = bookColors.paper,
                    scrolledContainerColor = bookColors.paper,
                ),
                navigationIcon = {
                    BackNavRow(
                        text = stringResource(R.string.cancel),
                        description = stringResource(R.string.cancel),
                        onClick = { if (!isSaving) backPress() },
                    )
                },
                title = {},
            )
        }
    ) { innerPadding ->
        when {
            bookId == NEW_BOOK_ID -> BookEditorForm(
                modifier = Modifier.padding(innerPadding),
                bookToEdit = null,
                books = viewModel.books,
                saving = isSaving,
                onSave = saveBook,
            )

            else -> when (val state = viewModel.bookDetail) {
                BookDetailState.Loading -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = bookColors.ink)
                }

                BookDetailState.NotFound -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.overview_not_found),
                        style = AppType.body,
                        color = bookColors.inkSoft,
                    )
                }

                is BookDetailState.Loaded -> BookEditorForm(
                    modifier = Modifier.padding(innerPadding),
                    bookToEdit = state.book,
                    books = viewModel.books,
                    saving = isSaving,
                    onSave = saveBook,
                )
            }
        }
    }
}

@Composable
private fun BookEditorForm(
    modifier: Modifier,
    bookToEdit: Book?,
    books: List<Book>,
    saving: Boolean,
    onSave: (Book) -> Unit,
) {
    val isEditMode = bookToEdit != null
    val haptic = LocalHapticFeedback.current

    var title       by rememberSaveable { mutableStateOf(bookToEdit?.title        ?: "") }
    var author      by rememberSaveable { mutableStateOf(bookToEdit?.author       ?: "") }
    var year        by rememberSaveable {
        mutableStateOf(bookToEdit?.year?.takeIf { it != 0L }?.toString() ?: "")
    }
    var genre       by rememberSaveable { mutableStateOf(bookToEdit?.genre        ?: "") }
    var isbn        by rememberSaveable { mutableStateOf(bookToEdit?.isbn         ?: "") }
    var category    by rememberSaveable {
        mutableStateOf(bookToEdit?.status ?: BookCategory.Unread.statusLabel.orEmpty())
    }
    var language    by rememberSaveable { mutableStateOf(bookToEdit?.language     ?: "") }
    var notes       by rememberSaveable { mutableStateOf(bookToEdit?.notes        ?: "") }
    var dateStarted by rememberSaveable { mutableStateOf(bookToEdit?.dateStarted  ?: "") }
    var dateFinished by rememberSaveable { mutableStateOf(bookToEdit?.dateFinished ?: "") }

    val isDuplicate = remember(books, title, author, year, bookToEdit) {
        isDuplicateEntry(
            books = books,
            excludeId = bookToEdit?.id,
            title = title,
            author = author,
            year = year.toLongOrNull() ?: 0L,
        )
    }
    val isYearValid = year.isBlank() || year.toLongOrNull() != null
    val isValid = title.isNotBlank() && author.isNotBlank() && isYearValid && !isDuplicate
    val canSubmit = isValid && !saving

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(
            start = BookCompanionSpacing.gutter,
            end = BookCompanionSpacing.gutter,
            bottom = BookCompanionSpacing.xxl,
        ),
    ) {
        item {
            // ── Header ────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = BookCompanionSpacing.xs, bottom = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Text(
                        text = stringResource(
                            if (isEditMode) R.string.sheet_edit_eyebrow
                            else R.string.sheet_new_eyebrow
                        ).uppercase(),
                        style = AppType.labelMicroMono,
                        color = bookColors.inkFaint,
                    )
                    Spacer(Modifier.height(BookCompanionSpacing.xs))
                    Text(
                        text = stringResource(
                            if (isEditMode) R.string.sheet_edit_title
                            else R.string.sheet_new_title
                        ),
                        style = AppType.titleSerif,
                        color = bookColors.ink,
                    )
                }
            }

            HorizontalDivider(
                color = bookColors.rule,
                thickness = BookCompanionBorders.hairline,
                modifier = Modifier.padding(bottom = 20.dp),
            )

            // ── Fields ────────────────────────────────────
            EditorialTextField(
                value = title,
                label = stringResource(R.string.sheet_field_title).uppercase(),
                placeholder = stringResource(R.string.sheet_placeholder_title),
                onChange = { title = it },
                useSerif = true,
                required = true,
            )
            EditorialTextField(
                value = author,
                label = stringResource(R.string.sheet_field_author).uppercase(),
                placeholder = stringResource(R.string.sheet_placeholder_author),
                onChange = { author = it },
                required = true,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                EditorialTextField(
                    value = year,
                    label = stringResource(R.string.sheet_field_year).uppercase(),
                    placeholder = stringResource(R.string.sheet_placeholder_year),
                    onChange = { year = it },
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
                EditorialTextField(
                    value = genre,
                    label = stringResource(R.string.sheet_field_genre).uppercase(),
                    placeholder = stringResource(R.string.sheet_placeholder_genre),
                    onChange = { genre = it },
                    modifier = Modifier.weight(2f),
                )
            }
            EditorialTextField(
                value = isbn,
                label = stringResource(R.string.sheet_field_isbn).uppercase(),
                placeholder = stringResource(R.string.sheet_placeholder_isbn),
                onChange = { isbn = it },
                keyboardType = KeyboardType.Ascii,
            )
            EditorialTextField(
                value = language,
                label = stringResource(R.string.sheet_field_language).uppercase(),
                placeholder = stringResource(R.string.sheet_placeholder_language),
                onChange = { language = it },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                EditorialDateField(
                    value = dateStarted,
                    label = stringResource(R.string.sheet_field_started).uppercase(),
                    placeholder = stringResource(R.string.sheet_placeholder_date),
                    onChange = { dateStarted = it },
                    modifier = Modifier.weight(1f),
                )
                EditorialDateField(
                    value = dateFinished,
                    label = stringResource(R.string.sheet_field_finished).uppercase(),
                    placeholder = stringResource(R.string.sheet_placeholder_date),
                    onChange = { dateFinished = it },
                    modifier = Modifier.weight(1f),
                )
            }
            EditorialTextField(
                value = notes,
                label = stringResource(R.string.sheet_field_notes).uppercase(),
                placeholder = stringResource(R.string.sheet_placeholder_notes),
                onChange = { notes = it },
                singleLine = false,
            )

            Spacer(Modifier.height(BookCompanionSpacing.sm))

            // ── Status ────────────────────────────────────
            Text(
                text = stringResource(R.string.sheet_field_status).uppercase(),
                style = AppType.labelMicroMono,
                color = bookColors.inkFaint,
                modifier = Modifier.padding(bottom = BookCompanionSpacing.sm),
            )
            CategoryButtonGroupNew(
                currentCategory = category,
                onCategorySelect = { category = it },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(BookCompanionSpacing.lg))

            // ── Validation message ────────────────────────
            Text(
                text = when {
                    !isYearValid -> stringResource(R.string.sheet_invalid_year)
                    isDuplicate -> stringResource(R.string.sheet_duplicate, title.trim())
                    else -> stringResource(R.string.sheet_required_hint)
                },
                style = AppType.labelSmallLight,
                color = if (isDuplicate || !isYearValid) bookColors.terracottaText
                else bookColors.inkFaint,
                modifier = Modifier.padding(bottom = BookCompanionSpacing.xs),
            )

            Spacer(Modifier.height(BookCompanionSpacing.sm))

            // ── Submit button ─────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = BookCompanionSpacing.lg)
                    .background(
                        color = if (canSubmit) bookColors.ink else bookColors.rule
                    )
                    .clickable(enabled = canSubmit, role = Role.Button) {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onSave(
                            if (bookToEdit != null) {
                                bookToEdit.copy(
                                    title        = title.trim(),
                                    author       = author.trim(),
                                    genre        = genre.trim(),
                                    isbn         = isbn.trim(),
                                    year         = year.toLongOrNull() ?: 0L,
                                    status       = category,
                                    language     = language.trimToNull(),
                                    notes        = notes.trimToNull(),
                                    dateStarted  = dateStarted.trimToNull(),
                                    dateFinished = dateFinished.trimToNull(),
                                )
                            } else {
                                Book(
                                    id           = NEW_BOOK_ID,
                                    title        = title.trim(),
                                    author       = author.trim(),
                                    genre        = genre.trim(),
                                    isbn         = isbn.trim(),
                                    year         = year.toLongOrNull() ?: 0L,
                                    status       = category,
                                    language     = language.trimToNull(),
                                    notes        = notes.trimToNull(),
                                    dateStarted  = dateStarted.trimToNull(),
                                    dateFinished = dateFinished.trimToNull(),
                                )
                            }
                        )
                    }
                    .padding(vertical = BookCompanionSpacing.lg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(
                        if (isEditMode) R.string.sheet_submit_save
                        else R.string.sheet_submit_add
                    ),
                    style = AppType.sheetActionSerif,
                    color = if (canSubmit) bookColors.paper else bookColors.inkFaint,
                )
            }
        }
    }
}

private fun String.trimToNull(): String? = trim().ifBlank { null }

/** Runs [onDone] only after [write] finishes, so navigation cannot outrun the write. */
internal fun CoroutineScope.afterCompletion(write: Job, onDone: () -> Unit) {
    launch {
        write.join()
        onDone()
    }
}

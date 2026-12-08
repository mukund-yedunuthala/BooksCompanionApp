package com.mukund.bookcompanion.ui.settings.backup

import com.mukund.bookcompanion.design.BookCompanionBorders
import com.mukund.bookcompanion.design.BookCompanionSpacing
import android.app.Activity
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.mukund.bookcompanion.ui.home.BooksViewModel
import com.mukund.bookcompanion.ui.settings.components.BackNavRow
import com.mukund.bookcompanion.ui.settings.components.CustomEntryButton
import com.mukund.bookcompanion.R
import com.mukund.bookcompanion.ui.theme.AppType
import com.mukund.bookcompanion.ui.theme.bookColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Backup_Screen(
    viewModel: BooksViewModel = hiltViewModel(),
    backPress: () -> Boolean
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val resolver = context.contentResolver
    val scope = rememberCoroutineScope()

    var pendingRestoreUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                pendingRestoreUri = uri
            }
        }
    val activityResultLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val uri = result.data?.data
                uri?.let { backupUri ->
                    scope.launch(Dispatchers.IO) {
                        val result = try {
                            val books = viewModel.getBooksSnapshot()
                            performBackup(resolver, books, backupUri)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            ExportResult.Failure
                        }
                        val message = when (result) {
                            ExportResult.Success ->
                                resources.getString(R.string.backup_export_success)
                            ExportResult.NoOutputStream, ExportResult.Failure ->
                                resources.getString(R.string.backup_export_error)
                            ExportResult.FileTooLarge ->
                                resources.getString(R.string.backup_export_error_too_large)
                        }
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    Scaffold(
        containerColor = bookColors.paper,
        topBar = {
            Surface(
                color = bookColors.paper,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = BookCompanionSpacing.gutter)
                ) {
                    BackNavRow(
                        text = stringResource(R.string.backup_back_to_settings),
                        description = stringResource(R.string.backup_back_description),
                        onClick = { backPress.invoke() },
                    )

                    Text(
                        text = stringResource(R.string.backup_title),
                        style = AppType.displaySerifItalic,
                        color = bookColors.ink,
                        modifier = Modifier.padding(bottom = 20.dp)
                    )

                    HorizontalDivider(
                        color = bookColors.rule,
                        thickness = BookCompanionBorders.hairline,
                    )
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            item {
                Spacer(Modifier.height(BookCompanionSpacing.sm))
                CustomEntryButton(
                    onClick = { activityResultLauncher.launch(createBackupIntent()) },
                    leadText = stringResource(R.string.backup_create),
                    subText = stringResource(R.string.backup_create_subtext)
                )
                CustomEntryButton(
                    onClick = { importLauncher.launch("application/json") },
                    leadText = stringResource(R.string.backup_restore),
                    subText = stringResource(R.string.backup_restore_subtext)
                )
            }
        }
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            containerColor = bookColors.paper,
            title = { Text(stringResource(R.string.backup_restore_warning_title)) },
            text = { Text(stringResource(R.string.backup_restore_warning_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestoreUri = null
                        scope.launch(Dispatchers.IO) {
                            val result = try {
                                importBackupFile(viewModel, resolver, uri)
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                ImportResult.IoFailure
                            }
                            val message = when (result) {
                                is ImportResult.Success ->
                                    resources.getString(R.string.backup_import_success, result.count)
                                ImportResult.EmptyStream, ImportResult.IoFailure ->
                                    resources.getString(R.string.backup_import_error_unreadable)
                                ImportResult.FileTooLarge ->
                                    resources.getString(R.string.backup_import_error_too_large)
                                ImportResult.Malformed ->
                                    resources.getString(R.string.backup_import_error_invalid)
                                ImportResult.RestoreFailed ->
                                    resources.getString(R.string.backup_import_error_restore)
                            }
                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) { Text(stringResource(R.string.backup_restore_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}


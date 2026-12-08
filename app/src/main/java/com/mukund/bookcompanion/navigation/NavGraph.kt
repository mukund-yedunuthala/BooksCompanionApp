package com.mukund.bookcompanion.navigation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType.Companion.IntType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.mukund.bookcompanion.core.Constants.Companion.BACKUP_SCREEN
import com.mukund.bookcompanion.core.Constants.Companion.BOOK_ID
import com.mukund.bookcompanion.core.Constants.Companion.BOOKS_SCREEN
import com.mukund.bookcompanion.core.Constants.Companion.EDITOR_SCREEN
import com.mukund.bookcompanion.core.Constants.Companion.LIBRARIES_SCREEN
import com.mukund.bookcompanion.core.Constants.Companion.NEW_BOOK_ID
import com.mukund.bookcompanion.core.Constants.Companion.OVERVIEW_SCREEN
import com.mukund.bookcompanion.core.Constants.Companion.SETTINGS_SCREEN
import com.mukund.bookcompanion.ui.home.HomeScreen
import com.mukund.bookcompanion.ui.editor.BookEditor
import com.mukund.bookcompanion.ui.overview.Overview
import com.mukund.bookcompanion.ui.settings.SettingScreen
import com.mukund.bookcompanion.ui.settings.backup.Backup_Screen
import com.mukund.bookcompanion.ui.settings.LibsScreen
import com.mukund.bookcompanion.ui.settings.SettingsViewModel
import com.mukund.bookcompanion.ui.theme.BooksCompanionTheme

/**
 * Pure function extracted from NavGraph so it can be tested without Compose.
 * Returns true when dark mode should be active.
 */
fun resolveTheme(followSystem: Boolean, userDark: Boolean, isSystemDark: Boolean): Boolean =
    if (followSystem) isSystemDark else userDark

@Composable
fun NavGraph(
    navController: NavHostController,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val darkTheme = viewModel.hasUserDarkThemeEnabled
    val systemTheme = viewModel.followSystemTheme
    val darkSetting = resolveTheme(systemTheme, darkTheme, isSystemInDarkTheme())
    BooksCompanionTheme(darkTheme = darkSetting) {
        Surface {
            // Transitions are defined once here (see AnimationDefaults) so every
            // screen animates identically — destinations must not override them.
            NavHost(
                navController = navController,
                startDestination = BOOKS_SCREEN,
                enterTransition = customEnterTransition(),
                exitTransition = customExitTransition(),
                popEnterTransition = customPopEnterTransition(),
                popExitTransition = customPopExitTransition(),
                predictivePopEnterTransition = { customPopEnterTransition()(this) },
                predictivePopExitTransition = { customPopExitTransition()(this) }
            ) {
                // HOME
                composable(route = BOOKS_SCREEN) {
                    HomeScreen(
                        navigateTo = {
                            navController.navigate("$OVERVIEW_SCREEN/${it}")
                        },
                        settings = {
                            navController.navigate(SETTINGS_SCREEN)
                        },
                        addBook = {
                            navController.navigate("$EDITOR_SCREEN/$NEW_BOOK_ID")
                        }
                    )
                }
                // SETTINGS
                composable(route = SETTINGS_SCREEN) {
                    SettingScreen(
                        backPress = { navController.popBackStack() },
                        libraries = { navController.navigate(LIBRARIES_SCREEN) },
                        backup = { navController.navigate(BACKUP_SCREEN) }
                    )
                }
                // OSS LIBS
                composable(route = LIBRARIES_SCREEN) {
                    LibsScreen {
                        navController.popBackStack()
                    }
                }
                // OVERVIEW
                composable(
                    route = "$OVERVIEW_SCREEN/{$BOOK_ID}",
                    arguments = listOf(
                        navArgument(BOOK_ID) {
                            type = IntType
                        },
                    )
                ) { navBackStackEntry ->
                    val bookId = navBackStackEntry.arguments?.getInt(BOOK_ID) ?: 0
                    Overview(
                        bookId = bookId,
                        backPress = { navController.popBackStack() },
                        editBook = {
                            navController.navigate("$EDITOR_SCREEN/$bookId")
                        },
                    )
                }
                // EDITOR (new entry or edit existing)
                composable(
                    route = "$EDITOR_SCREEN/{$BOOK_ID}",
                    arguments = listOf(
                        navArgument(BOOK_ID) {
                            type = IntType
                        },
                    )
                ) { navBackStackEntry ->
                    val bookId = navBackStackEntry.arguments?.getInt(BOOK_ID) ?: NEW_BOOK_ID
                    BookEditor(
                        bookId = bookId,
                        backPress = { navController.popBackStack() },
                    )
                }
                // BACKUP
                composable(route = BACKUP_SCREEN) {
                    Backup_Screen { navController.popBackStack() }
                }
            }
        }
    }
}

package com.mukund.bookcompanion.ui.overview.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.mukund.bookcompanion.R
import com.mukund.bookcompanion.ui.settings.components.BackNavRow
import com.mukund.bookcompanion.ui.theme.bookColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverviewTopBar(
    onBackPress: () -> Boolean,
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = bookColors.paper,
            scrolledContainerColor = bookColors.paper,
        ),
        navigationIcon = {
            BackNavRow(
                text = stringResource(R.string.home_library),
                description = stringResource(R.string.back),
                onClick = { onBackPress() },
            )
        },
        title = {},
        scrollBehavior = scrollBehavior
    )
}

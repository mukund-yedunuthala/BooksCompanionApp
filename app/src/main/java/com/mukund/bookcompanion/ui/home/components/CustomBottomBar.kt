package com.mukund.bookcompanion.ui.home.components

import com.mukund.bookcompanion.design.BookCompanionBorders
import com.mukund.bookcompanion.design.BookCompanionRadius
import com.mukund.bookcompanion.design.BookCompanionSpacing
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mukund.bookcompanion.R
import com.mukund.bookcompanion.ui.theme.AppType
import com.mukund.bookcompanion.ui.theme.bookColors


// ── Bottom bar ────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@ExperimentalMaterial3Api
@Composable
fun CustomBottomBar(
    onAddBook: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val borderColor = bookColors.rule

    BottomAppBar(
        containerColor = bookColors.paper,
        contentPadding = PaddingValues(horizontal = BookCompanionSpacing.gutter, vertical = 0.dp),
        modifier = Modifier
            .drawBehind {
                // Hairline top border replacing Material's default elevation shadow
                drawLine(
                    color = borderColor,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = BookCompanionBorders.hairline.toPx()
                )
            },
        actions = {
            // Wordmark — left-anchored, replaces filter buttons
            Text(
                text = stringResource(R.string.home_library),
                style = AppType.labelMicroMono,
                color = bookColors.inkFaint,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onAddBook()
                },
                containerColor = bookColors.ink,
                contentColor = bookColors.paper,
                shape = RoundedCornerShape(BookCompanionRadius.pill),
                icon = {
                    Icon(
                        painter = painterResource(id = R.drawable.add),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.home_new_entry),
                        style = AppType.fabLabelSerif,
                    )
                }
            )
        }
    )
}

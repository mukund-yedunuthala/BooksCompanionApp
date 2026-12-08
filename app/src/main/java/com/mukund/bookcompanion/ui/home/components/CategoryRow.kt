package com.mukund.bookcompanion.ui.home.components

import com.mukund.bookcompanion.design.BookCompanionBorders
import com.mukund.bookcompanion.design.BookCompanionOpacity
import com.mukund.bookcompanion.design.BookCompanionSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mukund.bookcompanion.ui.home.BookCategory
import com.mukund.bookcompanion.ui.components.StatusDot
import com.mukund.bookcompanion.ui.theme.AppType
import com.mukund.bookcompanion.ui.theme.bookColors

@Composable
fun CategoryButtonGroupNew(
    currentCategory: String,
    onCategorySelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val categories = listOf(BookCategory.Unread, BookCategory.Reading, BookCategory.Read)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(BookCompanionSpacing.sm)
    ) {
        categories.forEach { category ->
            val isActive = BookCategory.statusOf(currentCategory) == category

            Box(
                modifier = Modifier
                    .weight(1f)
                    .border(
                        width = BookCompanionBorders.hairline,
                        color = if (isActive) bookColors.ink else bookColors.rule,
                    )
                    .background(
                        color = if (isActive) bookColors.ink
                        else Color.Transparent
                    )
                    .selectable(
                        selected = isActive,
                        role = Role.RadioButton,
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onCategorySelect(category.statusLabel.orEmpty())
                    }
                    .heightIn(min = 48.dp)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Status dot — matches the design's StatusDot
                    StatusDot(
                        status = category.statusLabel.orEmpty(),
                        unreadRingColor = if (isActive)
                            bookColors.paper.copy(alpha = BookCompanionOpacity.medium)
                            else bookColors.inkFaint,
                    )
                    Text(
                        text = stringResource(category.labelRes),
                        style = AppType.labelSmallLight,
                        color = if (isActive) bookColors.paper else bookColors.inkSoft,
                    )
                }
            }
        }
    }
}

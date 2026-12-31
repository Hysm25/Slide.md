package com.slidemd.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp

/**
 * Simple two-pane glyph for the tablet Split destination. Uses the current
 * content color so selected/unselected states are handled by NavigationRailItem.
 */
@Composable
internal fun SplitPaneIcon(modifier: Modifier = Modifier) {
    val color = LocalContentColor.current
    Canvas(modifier = modifier.size(24.dp)) {
        val gap = 2.dp.toPx()
        val paneWidth = (size.width - gap) / 2f
        val radius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        drawRoundRect(
            color = color,
            topLeft = Offset.Zero,
            size = Size(paneWidth, size.height),
            cornerRadius = radius,
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(paneWidth + gap, 0f),
            size = Size(paneWidth, size.height),
            cornerRadius = radius,
        )
    }
}

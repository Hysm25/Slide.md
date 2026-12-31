package com.slidemd.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.slidemd.core.model.AspectRatio
import com.slidemd.core.model.Deck
import com.slidemd.core.model.Slide

/**
 * Preview surface with ratio-correct slide stage and explicit Previous / Next
 * navigation. The placeholder slide renderer preserves the earlier raw-text
 * preview behavior and is not the final SlideMD renderer.
 */
@Composable
internal fun PreviewPane(
    deck: Deck,
    slideIndex: Int,
    onSlideIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val slideCount = deck.slides.size
    val slide = deck.slides.getOrNull(slideIndex)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PaneHeader(
            title = "Slide preview",
            trailing = if (slide == null) null else "Slide ${slideIndex + 1} of $slideCount",
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            if (slide == null) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No slides yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SlideStage(
                        slide = slide,
                        aspectRatio = deck.meta.aspectRatio,
                        modifier = Modifier.fillMaxWidth().weight(1f),
                    )
                    NavigationControls(
                        slideIndex = slideIndex,
                        slideCount = slideCount,
                        onSlideIndexChange = onSlideIndexChange,
                    )
                }
            }
        }
    }
}

/** Centers the slide in the available stage and fits it within both axes. */
@Composable
private fun SlideStage(
    slide: Slide,
    aspectRatio: AspectRatio,
    modifier: Modifier = Modifier,
) {
    val ratio = aspectRatio.widthInches / aspectRatio.heightInches
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val slideWidth = minOf(maxWidth, maxHeight * ratio)
        Surface(
            modifier = Modifier.width(slideWidth).aspectRatio(ratio),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp,
        ) {
            SlideCanvas(slide = slide)
        }
    }
}

@Composable
private fun NavigationControls(
    slideIndex: Int,
    slideCount: Int,
    onSlideIndexChange: (Int) -> Unit,
) {
    val progress = if (slideCount <= 0) {
        0f
    } else {
        ((slideIndex + 1).toFloat() / slideCount).coerceIn(0f, 1f)
    }
    val lastIndex = (slideCount - 1).coerceAtLeast(0)
    // Keep boundary-disabled buttons readable instead of relying on the faint
    // Material default disabled alpha; colors still come from theme roles.
    val buttonColors = ButtonDefaults.filledTonalButtonColors(
        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(4.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FilledTonalButton(
                onClick = { onSlideIndexChange((slideIndex - 1).coerceAtLeast(0)) },
                enabled = slideIndex > 0,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                colors = buttonColors,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(text = "Previous", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            FilledTonalButton(
                onClick = { onSlideIndexChange((slideIndex + 1).coerceAtMost(lastIndex)) },
                enabled = slideIndex < lastIndex,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                colors = buttonColors,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(text = "Next", maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Placeholder renderer: shows raw slide text with minimal heading emphasis.
 * It deliberately does not pretend to be the final SlideMD Markdown renderer.
 */
@Composable
private fun SlideCanvas(slide: Slide) {
    val lines = remember(slide.body) {
        slide.body.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (lines.isEmpty()) {
            Text(
                text = "Empty slide",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        lines.forEach { line ->
            val trimmed = line.trimStart()
            when {
                trimmed.startsWith("# ") -> Text(
                    text = trimmed.removePrefix("# ").trim(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                trimmed.startsWith("## ") -> Text(
                    text = trimmed.removePrefix("## ").trim(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                else -> Text(
                    text = trimmed,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

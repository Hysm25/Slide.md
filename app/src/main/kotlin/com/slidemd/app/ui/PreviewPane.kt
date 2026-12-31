package com.slidemd.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.slidemd.core.model.AspectRatio
import com.slidemd.core.model.Deck
import com.slidemd.core.model.Slide

/**
 * Preview stage fitted to the available space at the deck's exact aspect ratio,
 * with compact Previous/Next controls. The slide itself always uses the fixed
 * light presentation palette, independent of the app's Material 3 theme.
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
        if (slide == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No slides yet.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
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
            shape = MaterialTheme.shapes.small,
            color = SlideTheme.Light.background,
            border = BorderStroke(1.dp, SlideTheme.Light.border),
            shadowElevation = 3.dp,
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
    val buttonColors = IconButtonDefaults.filledTonalIconButtonColors(
        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(3.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            FilledTonalIconButton(
                onClick = { onSlideIndexChange((slideIndex - 1).coerceAtLeast(0)) },
                enabled = slideIndex > 0,
                modifier = Modifier.size(48.dp),
                colors = buttonColors,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous slide",
                )
            }
            Text(
                text = "Slide ${slideIndex + 1} of $slideCount",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FilledTonalIconButton(
                onClick = { onSlideIndexChange((slideIndex + 1).coerceAtMost(lastIndex)) },
                enabled = slideIndex < lastIndex,
                modifier = Modifier.size(48.dp),
                colors = buttonColors,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next slide",
                )
            }
        }
    }
}

/**
 * Lightweight slide preview: shows headings, lists, quotes, and code blocks
 * with the presentation palette. Full SlideMD rendering is still planned.
 */
@Composable
private fun SlideCanvas(slide: Slide) {
    val palette = SlideTheme.Light
    val lines = remember(slide.body) {
        slide.body.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
    }
    var inFence = false
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (lines.isEmpty()) {
            Text(
                text = "Empty slide",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onSurfaceMuted,
            )
        }
        lines.forEach { line ->
            val trimmed = line.trimStart()
            if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
                inFence = !inFence
                return@forEach
            }
            when {
                inFence -> Text(
                    text = line,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                    ),
                    color = palette.onSurface,
                )
                trimmed.startsWith("# ") -> Text(
                    text = trimmed.removePrefix("# ").trim(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurface,
                )
                trimmed.startsWith("## ") -> Text(
                    text = trimmed.removePrefix("## ").trim(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                )
                trimmed.startsWith("### ") -> Text(
                    text = trimmed.removePrefix("### ").trim(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                )
                trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("+ ") -> Text(
                    text = "• ${trimmed.substring(2).trim()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onSurface,
                )
                trimmed.startsWith("> ") -> Text(
                    text = trimmed.removePrefix("> ").trim(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = palette.onSurfaceMuted,
                )
                else -> Text(
                    text = trimmed,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onSurface,
                )
            }
        }
    }
}

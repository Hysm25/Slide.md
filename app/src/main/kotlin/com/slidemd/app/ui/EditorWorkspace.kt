package com.slidemd.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.slidemd.core.model.Deck
import com.slidemd.core.model.Slide
import com.slidemd.core.parse.DeckParser

/** Rough tablet threshold; the real breakpoints are still to be designed. */
private const val TABLET_MIN_WIDTH_DP = 720

private enum class PhonePane(val label: String) { EDIT("Edit"), PREVIEW("Preview") }

/**
 * First implementation slice: a writing-first source editor next to a live,
 * very plain slide preview. Tablet = split view; phone = one pane at a time.
 * Markdown rendering, SAF persistence, theming and PDF are not wired yet.
 */
@Composable
fun EditorWorkspace() {
    var source by remember { mutableStateOf(SampleDeck.SOURCE) }
    val deck = remember(source) { DeckParser.parse(source) }
    var slideIndex by remember { mutableIntStateOf(0) }
    var phonePane by remember { mutableStateOf(PhonePane.EDIT) }

    val lastIndex = (deck.slides.size - 1).coerceAtLeast(0)
    val currentIndex = slideIndex.coerceIn(0, lastIndex)
    val twoPane = LocalConfiguration.current.screenWidthDp >= TABLET_MIN_WIDTH_DP

    Column(modifier = Modifier.fillMaxSize()) {
        HeaderBar(deck = deck)
        if (twoPane) {
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                EditorPane(
                    source = source,
                    onSourceChange = { source = it },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                PreviewPane(
                    deck = deck,
                    slideIndex = currentIndex,
                    onSlideIndexChange = { slideIndex = it },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PhonePane.values().forEach { pane ->
                        if (phonePane == pane) {
                            FilledTonalButton(
                                onClick = { phonePane = pane },
                                modifier = Modifier.weight(1f),
                            ) { Text(pane.label) }
                        } else {
                            OutlinedButton(
                                onClick = { phonePane = pane },
                                modifier = Modifier.weight(1f),
                            ) { Text(pane.label) }
                        }
                    }
                }
                when (phonePane) {
                    PhonePane.EDIT -> EditorPane(
                        source = source,
                        onSourceChange = { source = it },
                        modifier = Modifier.fillMaxWidth().weight(1f),
                    )
                    PhonePane.PREVIEW -> PreviewPane(
                        deck = deck,
                        slideIndex = currentIndex,
                        onSlideIndexChange = { slideIndex = it },
                        modifier = Modifier.fillMaxWidth().weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderBar(deck: Deck) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "SlideMD",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = deck.meta.title ?: "Untitled deck",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${deck.slides.size} slides",
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun EditorPane(
    source: String,
    onSourceChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = source,
        onValueChange = onSourceChange,
        modifier = modifier.padding(8.dp),
        textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp),
        placeholder = { Text("Write SlideMD here…") },
    )
}

@Composable
private fun PreviewPane(
    deck: Deck,
    slideIndex: Int,
    onSlideIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val slide = deck.slides.getOrNull(slideIndex)
    Column(
        modifier = modifier.padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (slide == null) {
            Text("No slides yet.", style = MaterialTheme.typography.bodyMedium)
            return@Column
        }
        Surface(
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
        ) {
            SlideCanvas(slide = slide)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = { onSlideIndexChange((slideIndex - 1).coerceAtLeast(0)) },
                enabled = slideIndex > 0,
            ) { Text("Prev") }
            Text(
                text = "Slide ${slideIndex + 1} / ${deck.slides.size}",
                style = MaterialTheme.typography.labelMedium,
            )
            TextButton(
                onClick = { onSlideIndexChange((slideIndex + 1).coerceAtMost(deck.slides.size - 1)) },
                enabled = slideIndex < deck.slides.size - 1,
            ) { Text("Next") }
        }
    }
}

/**
 * Placeholder renderer: shows the raw slide text with minimal heading
 * emphasis. It deliberately does not pretend to be the final SlideMD renderer.
 */
@Composable
private fun SlideCanvas(slide: Slide) {
    val lines = slide.body.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        if (lines.isEmpty()) {
            Text(
                text = "Empty slide",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline,
            )
        }
        lines.forEach { line ->
            when {
                line.startsWith("# ") -> Text(
                    text = line.removePrefix("# ").trim(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                line.startsWith("## ") -> Text(
                    text = line.removePrefix("## ").trim(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                )
                else -> Text(
                    text = line,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** Sample content for the first run; replaced by real deck files in the SAF step. */
private object SampleDeck {
    val SOURCE = """
        ---
        title: SlideMD Sample Deck
        author: You
        aspect: 16:9
        ---

        # Welcome to SlideMD

        A writing-first Markdown presentation tool.

        ---

        ## Arabic and English

        مرحباً بالعالم — this line mixes Arabic and English.
    """.trimIndent()
}

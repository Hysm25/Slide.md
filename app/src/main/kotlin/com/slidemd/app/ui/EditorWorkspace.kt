package com.slidemd.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.slidemd.core.model.Deck
import com.slidemd.core.parse.DeckParser

private enum class PhonePane(val label: String) { EDIT("Edit"), PREVIEW("Preview") }

private enum class TabletMode(val label: String) { EDIT("Edit"), SPLIT("Split"), PREVIEW("Preview") }

/**
 * Root of the writing-first workspace. Holds the in-memory sample deck and the
 * current slide, then chooses a phone or tablet layout from the window size.
 * File persistence is intentionally not wired yet.
 */
@Composable
fun SlideMDApp() {
    var source by rememberSaveable { mutableStateOf(SampleDeck.SOURCE) }
    val deck = remember(source) { DeckParser.parse(source) }
    var slideIndex by rememberSaveable { mutableIntStateOf(0) }

    val lastIndex = (deck.slides.size - 1).coerceAtLeast(0)
    val currentIndex = slideIndex.coerceIn(0, lastIndex)

    LaunchedEffect(lastIndex) {
        if (slideIndex > lastIndex) slideIndex = lastIndex
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Material medium/expanded width breakpoints: narrow windows (portrait
        // phones) keep the bottom-bar workflow; wide windows (tablets and
        // landscape phones) get the navigation rail.
        val isTablet = maxWidth >= 600.dp
        val isExpanded = maxWidth >= 840.dp
        var phonePane by rememberSaveable { mutableStateOf(PhonePane.EDIT) }
        var tabletMode by rememberSaveable {
            mutableStateOf(if (isExpanded) TabletMode.SPLIT else TabletMode.EDIT)
        }

        val onSourceChange: (String) -> Unit = { source = it }
        val onSlideIndexChange: (Int) -> Unit = { newIndex ->
            slideIndex = newIndex.coerceIn(0, lastIndex)
        }

        if (isTablet) {
            TabletWorkspace(
                deck = deck,
                source = source,
                onSourceChange = onSourceChange,
                slideIndex = currentIndex,
                onSlideIndexChange = onSlideIndexChange,
                mode = tabletMode,
                onModeChange = { tabletMode = it },
            )
        } else {
            PhoneWorkspace(
                deck = deck,
                source = source,
                onSourceChange = onSourceChange,
                slideIndex = currentIndex,
                onSlideIndexChange = onSlideIndexChange,
                pane = phonePane,
                onPaneChange = { phonePane = it },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhoneWorkspace(
    deck: Deck,
    source: String,
    onSourceChange: (String) -> Unit,
    slideIndex: Int,
    onSlideIndexChange: (Int) -> Unit,
    pane: PhonePane,
    onPaneChange: (PhonePane) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = { SlideMDTopBar(deck = deck) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = pane == PhonePane.EDIT,
                    onClick = {
                        focusManager.clearFocus()
                        onPaneChange(PhonePane.EDIT)
                    },
                    icon = { Icon(Icons.Default.Edit, contentDescription = null) },
                    label = { Text(PhonePane.EDIT.label) },
                )
                NavigationBarItem(
                    selected = pane == PhonePane.PREVIEW,
                    onClick = {
                        focusManager.clearFocus()
                        onPaneChange(PhonePane.PREVIEW)
                    },
                    icon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
                    label = { Text(PhonePane.PREVIEW.label) },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            when (pane) {
                PhonePane.EDIT -> EditorPane(
                    source = source,
                    onSourceChange = onSourceChange,
                    slideCount = deck.slides.size,
                    modifier = Modifier.fillMaxSize(),
                )
                PhonePane.PREVIEW -> PreviewPane(
                    deck = deck,
                    slideIndex = slideIndex,
                    onSlideIndexChange = onSlideIndexChange,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabletWorkspace(
    deck: Deck,
    source: String,
    onSourceChange: (String) -> Unit,
    slideIndex: Int,
    onSlideIndexChange: (Int) -> Unit,
    mode: TabletMode,
    onModeChange: (TabletMode) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = { SlideMDTopBar(deck = deck) },
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            NavigationRail(modifier = Modifier.fillMaxHeight()) {
                TabletMode.values().forEach { item ->
                    NavigationRailItem(
                        selected = mode == item,
                        onClick = {
                            if (item != TabletMode.EDIT) focusManager.clearFocus()
                            onModeChange(item)
                        },
                        icon = {
                            when (item) {
                                TabletMode.EDIT -> Icon(Icons.Default.Edit, contentDescription = null)
                                TabletMode.SPLIT -> SplitPaneIcon()
                                TabletMode.PREVIEW -> Icon(Icons.Default.PlayArrow, contentDescription = null)
                            }
                        },
                        label = { Text(item.label) },
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (mode) {
                    TabletMode.EDIT -> EditorPane(
                        source = source,
                        onSourceChange = onSourceChange,
                        slideCount = deck.slides.size,
                        modifier = Modifier.fillMaxHeight().widthIn(max = 840.dp).fillMaxWidth(),
                    )
                    TabletMode.SPLIT -> Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        EditorPane(
                            source = source,
                            onSourceChange = onSourceChange,
                            slideCount = deck.slides.size,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        PreviewPane(
                            deck = deck,
                            slideIndex = slideIndex,
                            onSlideIndexChange = onSlideIndexChange,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    TabletMode.PREVIEW -> PreviewPane(
                        deck = deck,
                        slideIndex = slideIndex,
                        onSlideIndexChange = onSlideIndexChange,
                        modifier = Modifier.fillMaxHeight().widthIn(max = 840.dp).fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SlideMDTopBar(deck: Deck) {
    val deckTitle = deck.meta.title?.takeIf { it.isNotBlank() } ?: "Untitled deck"
    TopAppBar(
        title = {
            Column {
                Text(
                    text = "SlideMD",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = deckTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
    )
}

package com.slidemd.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.slidemd.app.data.readMarkdownFile
import com.slidemd.core.model.Deck
import com.slidemd.core.parse.DeckParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class PhonePane(val label: String) { EDIT("Edit"), PREVIEW("Preview") }

private enum class TabletMode(val label: String) { EDIT("Edit"), SPLIT("Split"), PREVIEW("Preview") }

/**
 * Root of the writing-first workspace. Holds the in-memory Markdown source,
 * parses it on each edit, and chooses a phone or tablet layout from the window
 * size. Opening a Markdown file reads it through SAF without modifying it;
 * saving is not part of this milestone.
 */
@Composable
fun SlideMDApp() {
    var editorValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(SampleDeck.SOURCE))
    }
    val source = editorValue.text
    val deck = remember(source) { DeckParser.parse(source) }
    var slideIndex by rememberSaveable { mutableIntStateOf(0) }
    var openedName by rememberSaveable { mutableStateOf<String?>(null) }
    var isOpening by remember { mutableStateOf(false) }
    var openGeneration by remember { mutableIntStateOf(0) }
    var phonePane by rememberSaveable { mutableStateOf(PhonePane.EDIT) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val lastIndex = (deck.slides.size - 1).coerceAtLeast(0)
    val currentIndex = slideIndex.coerceIn(0, lastIndex)

    LaunchedEffect(lastIndex) {
        if (slideIndex > lastIndex) slideIndex = lastIndex
    }

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            isOpening = true
            scope.launch {
                val result = withContext(Dispatchers.IO) { readMarkdownFile(context, uri) }
                isOpening = false
                result.onSuccess { file ->
                    openedName = file.displayName
                    editorValue = TextFieldValue(file.content, selection = TextRange.Zero)
                    slideIndex = 0
                    phonePane = PhonePane.EDIT
                    openGeneration++
                    snackbarHostState.showSnackbar("Opened ${file.displayName}")
                }.onFailure { error ->
                    snackbarHostState.showSnackbar(
                        error.message?.takeIf { it.isNotBlank() } ?: "Could not open the file.",
                    )
                }
            }
        }
    }

    val onOpenClick: () -> Unit = {
        if (!isOpening) openLauncher.launch(arrayOf("*/*"))
    }

    val deckTitle = openedName
        ?: deck.meta.title?.takeIf { it.isNotBlank() }
        ?: "Untitled deck"
    val slidesLabel = if (deck.slides.size == 1) "1 slide" else "${deck.slides.size} slides"
    val subtitle = if (openedName == null) "Sample deck · $slidesLabel" else "Markdown file · $slidesLabel"

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Material medium/expanded width breakpoints: narrow windows (portrait
        // phones) keep the bottom-bar workflow; wide windows (tablets and
        // landscape phones) get the navigation rail.
        val isTablet = maxWidth >= 600.dp
        val isExpanded = maxWidth >= 840.dp
        var tabletMode by rememberSaveable {
            mutableStateOf(if (isExpanded) TabletMode.SPLIT else TabletMode.EDIT)
        }

        val onEditorValueChange: (TextFieldValue) -> Unit = { editorValue = it }
        val onSlideIndexChange: (Int) -> Unit = { newIndex ->
            slideIndex = newIndex.coerceIn(0, lastIndex)
        }

        if (isTablet) {
            TabletWorkspace(
                deck = deck,
                editorValue = editorValue,
                onEditorValueChange = onEditorValueChange,
                slideIndex = currentIndex,
                onSlideIndexChange = onSlideIndexChange,
                mode = tabletMode,
                onModeChange = { tabletMode = it },
                snackbarHostState = snackbarHostState,
                title = deckTitle,
                subtitle = subtitle,
                onOpenClick = onOpenClick,
                openEnabled = !isOpening,
                openGeneration = openGeneration,
                openedMode = if (isExpanded) TabletMode.SPLIT else TabletMode.EDIT,
            )
        } else {
            PhoneWorkspace(
                deck = deck,
                editorValue = editorValue,
                onEditorValueChange = onEditorValueChange,
                slideIndex = currentIndex,
                onSlideIndexChange = onSlideIndexChange,
                pane = phonePane,
                onPaneChange = { phonePane = it },
                snackbarHostState = snackbarHostState,
                title = deckTitle,
                subtitle = subtitle,
                onOpenClick = onOpenClick,
                openEnabled = !isOpening,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhoneWorkspace(
    deck: Deck,
    editorValue: TextFieldValue,
    onEditorValueChange: (TextFieldValue) -> Unit,
    slideIndex: Int,
    onSlideIndexChange: (Int) -> Unit,
    pane: PhonePane,
    onPaneChange: (PhonePane) -> Unit,
    snackbarHostState: SnackbarHostState,
    title: String,
    subtitle: String,
    onOpenClick: () -> Unit,
    openEnabled: Boolean,
) {
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            SlideMDTopBar(
                title = title,
                subtitle = subtitle,
                onOpenClick = onOpenClick,
                openEnabled = openEnabled,
            )
        },
        bottomBar = {
            if (!imeVisible) {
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
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            when (pane) {
                PhonePane.EDIT -> EditorPane(
                    value = editorValue,
                    onValueChange = onEditorValueChange,
                    modifier = Modifier.fillMaxSize(),
                )
                PhonePane.PREVIEW -> PreviewPane(
                    deck = deck,
                    slideIndex = slideIndex,
                    onSlideIndexChange = onSlideIndexChange,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabletWorkspace(
    deck: Deck,
    editorValue: TextFieldValue,
    onEditorValueChange: (TextFieldValue) -> Unit,
    slideIndex: Int,
    onSlideIndexChange: (Int) -> Unit,
    mode: TabletMode,
    onModeChange: (TabletMode) -> Unit,
    snackbarHostState: SnackbarHostState,
    title: String,
    subtitle: String,
    onOpenClick: () -> Unit,
    openEnabled: Boolean,
    openGeneration: Int,
    openedMode: TabletMode,
) {
    val focusManager = LocalFocusManager.current
    // A newly opened file should be visible in the editor. Keep manual mode
    // switches untouched by only reacting when an open actually completes.
    LaunchedEffect(openGeneration) {
        if (openGeneration > 0) {
            focusManager.clearFocus()
            onModeChange(openedMode)
        }
    }
    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            SlideMDTopBar(
                title = title,
                subtitle = subtitle,
                onOpenClick = onOpenClick,
                openEnabled = openEnabled,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (mode) {
                    TabletMode.EDIT -> EditorPane(
                        value = editorValue,
                        onValueChange = onEditorValueChange,
                        modifier = Modifier.fillMaxHeight().widthIn(max = 840.dp).fillMaxWidth(),
                    )
                    TabletMode.SPLIT -> Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        EditorPane(
                            value = editorValue,
                            onValueChange = onEditorValueChange,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        PreviewPane(
                            deck = deck,
                            slideIndex = slideIndex,
                            onSlideIndexChange = onSlideIndexChange,
                            modifier = Modifier.weight(1f).fillMaxHeight().padding(top = 4.dp),
                        )
                    }
                    TabletMode.PREVIEW -> PreviewPane(
                        deck = deck,
                        slideIndex = slideIndex,
                        onSlideIndexChange = onSlideIndexChange,
                        modifier = Modifier.fillMaxHeight().widthIn(max = 1000.dp).fillMaxWidth().padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SlideMDTopBar(
    title: String,
    subtitle: String,
    onOpenClick: () -> Unit,
    openEnabled: Boolean,
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        actions = {
            TextButton(
                onClick = onOpenClick,
                enabled = openEnabled,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(if (openEnabled) "Open" else "Opening…")
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
    )
}

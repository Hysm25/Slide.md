package com.slidemd.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Full-bleed Markdown source editor with Obsidian-like live styling. The
 * underlying Markdown text is unchanged; [MarkdownVisualTransformation] only
 * changes how it is drawn.
 */
@Composable
internal fun EditorPane(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val markdownColors = remember(colorScheme) {
        MarkdownEditorColors(
            text = colorScheme.onSurface,
            muted = colorScheme.onSurfaceVariant,
            accent = colorScheme.primary,
            codeBackground = colorScheme.surfaceContainerHigh,
        )
    }
    val activeLines = remember(value.text, value.selection) {
        activeLineRange(value.text, value.selection.start, value.selection.end)
    }
    val transformation = remember(activeLines, markdownColors) {
        MarkdownVisualTransformation(activeLines, markdownColors)
    }
    val editorStyle = MaterialTheme.typography.bodyLarge.copy(
        color = colorScheme.onSurface,
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp,
        textAlign = TextAlign.Start,
        textDirection = TextDirection.ContentOrLtr,
    )
    val keyboardOptions = remember {
        KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
        )
    }

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        textStyle = editorStyle,
        keyboardOptions = keyboardOptions,
        cursorBrush = SolidColor(colorScheme.primary),
        visualTransformation = transformation,
        decorationBox = { innerTextField ->
            Box(modifier = Modifier.fillMaxSize()) {
                if (value.text.isEmpty()) {
                    Text(
                        text = "Start writing Markdown…",
                        style = editorStyle,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                innerTextField()
            }
        },
    )
}

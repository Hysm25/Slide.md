package com.slidemd.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

internal data class MarkdownEditorColors(
    val text: Color,
    val muted: Color,
    val accent: Color,
    val codeBackground: Color,
)

/** Returns the line numbers touched by the current cursor or selection. */
internal fun activeLineRange(text: String, selectionStart: Int, selectionEnd: Int): IntRange {
    val start = selectionStart.coerceIn(0, text.length)
    val end = selectionEnd.coerceIn(0, text.length)
    val first = lineNumberAt(text, minOf(start, end))
    val last = lineNumberAt(text, maxOf(start, end))
    return if (first <= last) first..last else last..first
}

private fun lineNumberAt(text: String, offset: Int): Int {
    var line = 0
    for (i in 0 until offset) {
        if (text[i] == '\n') line++
    }
    return line
}

/**
 * Obsidian-like Live Preview styling for the editable Markdown source.
 *
 * The transformation never inserts or removes characters, so the original
 * Markdown text, selection, cursor offsets, IME composition, and keyboard
 * editing stay intact. Syntax emphasis markers are collapsed visually on
 * inactive lines and shown when the line is active. Block markers (headings,
 * blockquotes, lists, fences, frontmatter, separators) are styled in place.
 */
internal class MarkdownVisualTransformation(
    private val activeLines: IntRange,
    private val colors: MarkdownEditorColors,
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val source = text.text
        val builder = buildAnnotatedString { append(text) }

        val hiddenMarker = SpanStyle(color = Color.Transparent, fontSize = 1.sp)
        val visibleMarker = SpanStyle(color = colors.muted, fontWeight = FontWeight.Normal)
        val accentMarker = SpanStyle(color = colors.accent, fontWeight = FontWeight.SemiBold)

        fun style(from: Int, to: Int, span: SpanStyle) {
            if (from < to && from >= 0 && to <= source.length) {
                builder.addStyle(span, from, to)
            }
        }

        fun marker(from: Int, to: Int, lineActive: Boolean) {
            style(from, to, if (lineActive) visibleMarker else hiddenMarker)
        }

        val lineRanges = mutableListOf<Pair<Int, Int>>()
        var cursor = 0
        while (cursor <= source.length) {
            val newline = source.indexOf('\n', cursor)
            val end = if (newline < 0) source.length else newline
            lineRanges.add(cursor to end)
            if (newline < 0) break
            cursor = newline + 1
        }

        // Detect a leading YAML frontmatter block so its keys are not styled as
        // Markdown inline emphasis.
        var frontmatterCloseLine = -1
        if (lineRanges.isNotEmpty()) {
            val firstLine = source.substring(lineRanges[0].first, lineRanges[0].second).trim()
            if (firstLine == "---") {
                val close = (1 until lineRanges.size).firstOrNull { index ->
                    source.substring(lineRanges[index].first, lineRanges[index].second).trim() == "---"
                }
                if (close != null) {
                    val hasKeyValue = (1 until close).any { index ->
                        val line = source.substring(lineRanges[index].first, lineRanges[index].second).trim()
                        if (line.isEmpty() || line.startsWith("#")) return@any false
                        val colon = line.indexOf(':')
                        colon > 0 && line.substring(0, colon).isNotBlank()
                    }
                    if (hasKeyValue) frontmatterCloseLine = close
                }
            }
        }

        fun findClosing(marker: String, from: Int, limit: Int): Int {
            if (from >= limit) return -1
            val index = source.indexOf(marker, from)
            return if (index >= 0 && index + marker.length <= limit) index else -1
        }

        fun styleInline(from: Int, to: Int, lineActive: Boolean) {
            var i = from
            while (i < to) {
                val ch = source[i]
                if (ch == '\\' && i + 1 < to) {
                    i += 2
                    continue
                }
                if (ch == '`') {
                    val close = findClosing("`", i + 1, to)
                    if (close > i + 1) {
                        marker(i, i + 1, lineActive)
                        style(
                            i + 1,
                            close,
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                background = colors.codeBackground,
                                color = colors.text,
                            ),
                        )
                        marker(close, close + 1, lineActive)
                        i = close + 1
                        continue
                    }
                }
                if (ch == '~' && i + 1 < to && source[i + 1] == '~') {
                    val close = findClosing("~~", i + 2, to)
                    if (close > i + 2 && !source[i + 2].isWhitespace() && !source[close - 1].isWhitespace()) {
                        marker(i, i + 2, lineActive)
                        style(i + 2, close, SpanStyle(textDecoration = TextDecoration.LineThrough))
                        marker(close, close + 2, lineActive)
                        i = close + 2
                        continue
                    }
                }
                val triple = when {
                    source.startsWith("***", i) && i + 3 <= to -> "***"
                    source.startsWith("___", i) && i + 3 <= to &&
                        (i == from || !source[i - 1].isLetterOrDigit()) -> "___"
                    else -> null
                }
                if (triple != null) {
                    val close = findClosing(triple, i + 3, to)
                    if (close > i + 3 && !source[i + 3].isWhitespace() && !source[close - 1].isWhitespace()) {
                        marker(i, i + 3, lineActive)
                        style(i + 3, close, SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))
                        marker(close, close + 3, lineActive)
                        i = close + 3
                        continue
                    }
                }
                val double = when {
                    source.startsWith("**", i) && i + 2 <= to -> "**"
                    source.startsWith("__", i) && i + 2 <= to &&
                        (i == from || !source[i - 1].isLetterOrDigit()) -> "__"
                    else -> null
                }
                if (double != null) {
                    val close = findClosing(double, i + 2, to)
                    if (close > i + 2 && !source[i + 2].isWhitespace() && !source[close - 1].isWhitespace()) {
                        marker(i, i + 2, lineActive)
                        style(i + 2, close, SpanStyle(fontWeight = FontWeight.Bold))
                        marker(close, close + 2, lineActive)
                        i = close + 2
                        continue
                    }
                }
                if ((ch == '*' || ch == '_') &&
                    (ch != '_' || i == from || !source[i - 1].isLetterOrDigit()) &&
                    i + 1 < to && source[i + 1] != ch && !source[i + 1].isWhitespace() &&
                    !source.startsWith("$ch$ch", i)
                ) {
                    val close = findClosing(ch.toString(), i + 1, to)
                    if (close > i + 1 && close < to && !source[close - 1].isWhitespace() &&
                        (ch != '_' || close + 1 >= to || !source[close + 1].isLetterOrDigit())
                    ) {
                        marker(i, i + 1, lineActive)
                        style(i + 1, close, SpanStyle(fontStyle = FontStyle.Italic))
                        marker(close, close + 1, lineActive)
                        i = close + 1
                        continue
                    }
                }
                i++
            }
        }

        var fenceChar: Char? = null
        var fenceLength = 0

        lineRanges.forEachIndexed { lineIndex, (start, end) ->
            val lineText = source.substring(start, end)
            if (lineIndex <= frontmatterCloseLine) {
                val isDelimiter = lineText.trim() == "---"
                style(
                    start,
                    end,
                    SpanStyle(
                        color = colors.muted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = if (isDelimiter) 13.sp else 14.sp,
                    ),
                )
                return@forEachIndexed
            }

            val active = lineIndex in activeLines
            val leading = lineText.indexOfFirst { !it.isWhitespace() }.let { if (it < 0) lineText.length else it }
            val trimmed = lineText.substring(leading)

            if (fenceChar != null) {
                val openChar = fenceChar ?: '`'
                val closingLength = trimmed.takeWhile { it == openChar }.length
                val isClosing = closingLength >= fenceLength && trimmed.substring(closingLength).isBlank()
                if (isClosing) {
                    fenceChar = null
                    style(start + leading, end, SpanStyle(color = colors.muted, fontFamily = FontFamily.Monospace, fontSize = 14.sp))
                } else {
                    style(
                        start,
                        end,
                        SpanStyle(
                            color = colors.text,
                            fontFamily = FontFamily.Monospace,
                            background = colors.codeBackground,
                            fontSize = 14.sp,
                        ),
                    )
                }
                return@forEachIndexed
            }

            val fenceFirst = trimmed.firstOrNull()
            if (fenceFirst == '`' || fenceFirst == '~') {
                val runLength = trimmed.takeWhile { it == fenceFirst }.length
                val validInfo = fenceFirst != '`' || !trimmed.substring(runLength).contains('`')
                if (runLength >= 3 && validInfo) {
                    fenceChar = fenceFirst
                    fenceLength = runLength
                    style(start + leading, end, SpanStyle(color = colors.muted, fontFamily = FontFamily.Monospace, fontSize = 14.sp))
                    return@forEachIndexed
                }
            }

            if (trimmed == "---") {
                style(
                    start + leading,
                    end,
                    SpanStyle(color = colors.accent, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp),
                )
                return@forEachIndexed
            }

            val hashCount = trimmed.takeWhile { it == '#' }.length
            if (hashCount in 1..6 && trimmed.length > hashCount && trimmed[hashCount].isWhitespace()) {
                val wsCount = trimmed.substring(hashCount).takeWhile { it.isWhitespace() }.length
                val prefixEnd = start + leading + hashCount + wsCount
                style(
                    start + leading,
                    prefixEnd,
                    if (active) visibleMarker else hiddenMarker,
                )
                val headingSize = when (hashCount) {
                    1 -> 24.sp
                    2 -> 21.sp
                    3 -> 18.sp
                    else -> 16.sp
                }
                style(
                    prefixEnd,
                    end,
                    SpanStyle(
                        fontSize = headingSize,
                        fontWeight = if (hashCount <= 2) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (hashCount >= 4) colors.muted else colors.text,
                    ),
                )
                styleInline(prefixEnd, end, active)
                return@forEachIndexed
            }

            if (trimmed.startsWith(">")) {
                style(start + leading, start + leading + 1, accentMarker)
                val contentStart = start + leading + 1
                if (contentStart < end) {
                    val skipSpace = if (source[contentStart] == ' ') 1 else 0
                    style(contentStart, end, SpanStyle(color = colors.muted, fontStyle = FontStyle.Italic))
                    styleInline(contentStart + skipSpace, end, active)
                }
                return@forEachIndexed
            }

            val unorderedMarker = trimmed.length >= 2 &&
                (trimmed[0] == '-' || trimmed[0] == '+' || trimmed[0] == '*') &&
                trimmed[1].isWhitespace()
            val orderedPrefixLength = trimmed.takeWhile { it.isDigit() }.length
            val orderedMarker = orderedPrefixLength in 1..9 &&
                orderedPrefixLength + 1 < trimmed.length &&
                (trimmed[orderedPrefixLength] == '.' || trimmed[orderedPrefixLength] == ')') &&
                trimmed[orderedPrefixLength + 1].isWhitespace()
            if (unorderedMarker || orderedMarker) {
                val markerLength = if (unorderedMarker) 2 else orderedPrefixLength + 2
                val markerEnd = start + leading + markerLength
                style(start + leading, markerEnd, accentMarker)
                if (markerEnd < end) {
                    styleInline(markerEnd, end, active)
                }
                return@forEachIndexed
            }

            styleInline(start, end, active)
        }

        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}

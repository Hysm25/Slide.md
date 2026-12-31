package com.slidemd.core.parse

import com.slidemd.core.model.AspectRatio
import com.slidemd.core.model.Deck
import com.slidemd.core.model.DeckMeta
import com.slidemd.core.model.Direction
import com.slidemd.core.model.Slide

/**
 * First, deliberately small parser slice for SlideMD decks:
 * optional YAML-style frontmatter, `---` slide separators outside fenced code
 * blocks, and a plain-text body. Inline Markdown, directives, math, diagrams
 * and layout come later; this is only the document shell.
 */
object DeckParser {
    private const val DELIMITER = "---"

    fun parse(source: String): Deck {
        val text = source
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        val lines = text.split('\n')

        var meta = DeckMeta()
        var hasFrontmatter = false
        var bodyStart = 0

        val frontmatterEnd = findFrontmatterEnd(lines)
        if (frontmatterEnd != null) {
            hasFrontmatter = true
            meta = parseFrontmatter(lines.subList(1, frontmatterEnd))
            bodyStart = frontmatterEnd + 1
        }

        val bodies = splitSlides(lines.subList(bodyStart, lines.size))
        val slides = bodies.mapIndexed { i, body -> Slide(number = i + 1, body = body) }
        return Deck(meta = meta, slides = slides, hasFrontmatter = hasFrontmatter)
    }

    /**
     * A leading delimiter pair is frontmatter only when the block contains at
     * least one YAML-style `key: value` line. Otherwise a document that starts
     * with a bare `---` and later adds slide separators would silently swallow
     * its first slide as metadata.
     */
    private fun findFrontmatterEnd(lines: List<String>): Int? {
        if (lines.firstOrNull()?.trim() != DELIMITER) return null
        val close = (1 until lines.size).firstOrNull { lines[it].trim() == DELIMITER }
            ?: return null
        val hasMetadata = lines.subList(1, close).any { raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) return@any false
            val colon = line.indexOf(':')
            colon > 0 && line.substring(0, colon).isNotBlank()
        }
        return if (hasMetadata) close else null
    }

    private fun splitSlides(lines: List<String>): List<String> {
        val chunks = mutableListOf(mutableListOf<String>())
        var fence: Fence? = null
        var sawSeparator = false

        for (line in lines) {
            val trimmed = line.trim()
            if (fence == null) {
                val opening = openingFence(trimmed)
                if (opening != null) {
                    fence = opening
                    chunks.last().add(line)
                    continue
                }
                if (trimmed == DELIMITER) {
                    chunks.add(mutableListOf())
                    sawSeparator = true
                } else {
                    chunks.last().add(line)
                }
            } else {
                if (isClosingFence(trimmed, fence)) fence = null
                chunks.last().add(line)
            }
        }

        val bodies = chunks.map { it.joinToString("\n").trim('\n').trimEnd() }
        val slides = mutableListOf<String>()
        for (i in bodies.indices) {
            val body = bodies[i]
            if (body.isNotBlank()) {
                slides.add(body)
            } else if (i == bodies.lastIndex && sawSeparator && slides.isNotEmpty()) {
                // Keep a pending empty slide when the document ends with a
                // separator, so typing `---` immediately creates the next slide.
                slides.add("")
            }
        }
        return slides.ifEmpty { listOf("") }
    }

    private data class Fence(val char: Char, val length: Int)

    private fun openingFence(trimmedLine: String): Fence? {
        val first = trimmedLine.firstOrNull() ?: return null
        if (first != '`' && first != '~') return null
        val length = trimmedLine.takeWhile { it == first }.length
        if (length < 3) return null
        // CommonMark forbids backticks in the info string of a backtick fence.
        if (first == '`' && trimmedLine.substring(length).contains('`')) return null
        return Fence(first, length)
    }

    private fun isClosingFence(trimmedLine: String, fence: Fence): Boolean {
        val length = trimmedLine.takeWhile { it == fence.char }.length
        if (length < fence.length) return false
        return trimmedLine.substring(length).isBlank()
    }

    private fun parseFrontmatter(lines: List<String>): DeckMeta {
        val map = mutableMapOf<String, String>()
        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val colon = line.indexOf(':')
            if (colon <= 0) continue
            val key = line.substring(0, colon).trim().lowercase()
            var value = line.substring(colon + 1).trim()
            if (value.length >= 2) {
                val first = value.first()
                val last = value.last()
                if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                    value = value.substring(1, value.length - 1)
                }
            }
            map[key] = value
        }

        return DeckMeta(
            title = map["title"]?.takeIf { it.isNotBlank() },
            shortTitle = (map["short_title"] ?: map["short-title"])?.takeIf { it.isNotBlank() },
            author = map["author"]?.takeIf { it.isNotBlank() },
            date = map["date"]?.takeIf { it.isNotBlank() },
            direction = when (map["direction"]?.trim()?.lowercase()) {
                "ltr" -> Direction.LTR
                "rtl" -> Direction.RTL
                else -> Direction.AUTO
            },
            aspectRatio = when (map["aspect"]?.trim()) {
                "4:3" -> AspectRatio.RATIO_4_3
                else -> AspectRatio.RATIO_16_9
            },
        )
    }
}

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
    private const val FENCE_TICK = "```"
    private const val FENCE_TILDE = "~~~"

    fun parse(source: String): Deck {
        val text = source
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        val lines = text.split('\n')

        var meta = DeckMeta()
        var hasFrontmatter = false
        var bodyStart = 0

        if (lines.firstOrNull()?.trim() == DELIMITER) {
            val close = (1 until lines.size).firstOrNull { lines[it].trim() == DELIMITER }
            if (close != null) {
                hasFrontmatter = true
                meta = parseFrontmatter(lines.subList(1, close))
                bodyStart = close + 1
            }
        }

        val bodies = splitSlides(lines.subList(bodyStart, lines.size))
        val slides = bodies.mapIndexed { i, body -> Slide(number = i + 1, body = body) }
        return Deck(meta = meta, slides = slides, hasFrontmatter = hasFrontmatter)
    }

    private fun splitSlides(lines: List<String>): List<String> {
        val chunks = mutableListOf(mutableListOf<String>())
        var openFence: String? = null

        for (line in lines) {
            val trimmed = line.trim()
            val marker = fenceMarker(trimmed)
            if (openFence == null && marker != null) {
                openFence = marker
            } else if (openFence != null && marker == openFence) {
                openFence = null
            }

            if (openFence == null && marker == null && trimmed == DELIMITER) {
                chunks.add(mutableListOf())
            } else {
                chunks.last().add(line)
            }
        }

        return chunks
            .map { it.joinToString("\n").trim('\n').trimEnd() }
            .filter { it.isNotBlank() }
            .ifEmpty { listOf("") }
    }

    private fun fenceMarker(trimmedLine: String): String? = when {
        trimmedLine.startsWith(FENCE_TICK) -> FENCE_TICK
        trimmedLine.startsWith(FENCE_TILDE) -> FENCE_TILDE
        else -> null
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

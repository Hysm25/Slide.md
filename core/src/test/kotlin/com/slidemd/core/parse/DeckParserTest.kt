package com.slidemd.core.parse

import com.slidemd.core.model.AspectRatio
import com.slidemd.core.model.Direction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeckParserTest {

    @Test
    fun `splits slides on horizontal rule lines`() {
        val deck = DeckParser.parse("# One\n\nbody\n\n---\n\n# Two\n\nmore")
        assertEquals(2, deck.slides.size)
        assertEquals("# One\n\nbody", deck.slides[0].body)
        assertEquals("# Two\n\nmore", deck.slides[1].body)
        assertEquals(listOf(1, 2), deck.slides.map { it.number })
        assertFalse(deck.hasFrontmatter)
    }

    @Test
    fun `does not split on rule lines inside fenced code blocks`() {
        val source = """
            # Code

            ```kotlin
            val a = 1
            ---
            val b = 2
            ```
            done

            ---

            # Next
        """.trimIndent()
        val deck = DeckParser.parse(source)
        assertEquals(2, deck.slides.size)
        assertTrue(deck.slides[0].body.contains("---"))
        assertTrue(deck.slides[0].body.contains("val b = 2"))
        assertEquals("# Next", deck.slides[1].body)
    }

    @Test
    fun `does not split on rule lines inside tilde fences`() {
        val source = "~~~\na\n---\nb\n~~~\n\n---\n\nsecond"
        val deck = DeckParser.parse(source)
        assertEquals(2, deck.slides.size)
        assertTrue(deck.slides[0].body.contains("---"))
    }

    @Test
    fun `longer fences ignore nested fence markers and separators`() {
        val source = """
            ````markdown
            ```kotlin
            val a = 1
            ---
            ```
            ````
            still code: ---

            ---

            # Next
        """.trimIndent()
        val deck = DeckParser.parse(source)
        assertEquals(2, deck.slides.size)
        assertTrue(deck.slides[0].body.contains("val a = 1"))
        assertTrue(deck.slides[0].body.contains("```kotlin"))
        assertTrue(deck.slides[0].body.contains("still code: ---"))
        assertEquals("# Next", deck.slides[1].body)
    }

    @Test
    fun `closing fence must match opening character and minimum length`() {
        val source = """
            ```
            ---
            ~~~~
            ---
            ````

            ---

            # Next
        """.trimIndent()
        val deck = DeckParser.parse(source)
        assertEquals(2, deck.slides.size)
        assertTrue(deck.slides[0].body.contains("~~~~"))
        assertTrue(deck.slides[0].body.contains("---"))
        assertEquals("# Next", deck.slides[1].body)
    }

    @Test
    fun `parses frontmatter and starts the first slide after it`() {
        val source = """
            ---
            title: "Linear Algebra"
            short_title: LA
            author: 'A. Author'
            date: 2026-12-31
            direction: rtl
            aspect: 4:3
            ---

            # First
        """.trimIndent()
        val deck = DeckParser.parse(source)
        assertTrue(deck.hasFrontmatter)
        assertEquals("Linear Algebra", deck.meta.title)
        assertEquals("LA", deck.meta.shortTitle)
        assertEquals("A. Author", deck.meta.author)
        assertEquals("2026-12-31", deck.meta.date)
        assertEquals(Direction.RTL, deck.meta.direction)
        assertEquals(AspectRatio.RATIO_4_3, deck.meta.aspectRatio)
        assertEquals(1, deck.slides.size)
        assertEquals("# First", deck.slides[0].body)
    }

    @Test
    fun `frontmatter delimiters do not create extra slides with code blocks and separators`() {
        val source = "---\ntitle: T\n---\n# A\n\n```\n---\n```\n\n---\n\n# B\n"
        val deck = DeckParser.parse(source)
        assertTrue(deck.hasFrontmatter)
        assertEquals("T", deck.meta.title)
        assertEquals(2, deck.slides.size)
        assertEquals("# A\n\n```\n---\n```", deck.slides[0].body)
        assertEquals("# B", deck.slides[1].body)
    }

    @Test
    fun `uses defaults for missing or unknown frontmatter keys`() {
        val deck = DeckParser.parse("---\ntitle: T\nsomething_unknown: x\n---\nbody")
        assertEquals(Direction.AUTO, deck.meta.direction)
        assertEquals(AspectRatio.RATIO_16_9, deck.meta.aspectRatio)
        assertEquals("T", deck.meta.title)
    }

    @Test
    fun `without frontmatter a leading rule still separates slides`() {
        val deck = DeckParser.parse("---\n# Second slide")
        assertFalse(deck.hasFrontmatter)
        assertEquals(1, deck.slides.size)
        assertEquals("# Second slide", deck.slides[0].body)
    }

    @Test
    fun `leading separator followed by headings is not mistaken for frontmatter`() {
        val deck = DeckParser.parse("---\n# First\n---\n# Second")
        assertFalse(deck.hasFrontmatter)
        assertNull(deck.meta.title)
        assertEquals(listOf("# First", "# Second"), deck.slides.map { it.body })
        assertEquals(listOf(1, 2), deck.slides.map { it.number })
    }

    @Test
    fun `normalizes line endings and BOM`() {
        val deck = DeckParser.parse("\uFEFF# A\r\n\r\n---\r\n\r\n# B\r\n")
        assertEquals(2, deck.slides.size)
        assertEquals("# A", deck.slides[0].body)
        assertEquals("# B", deck.slides[1].body)
    }

    @Test
    fun `empty source yields one empty slide`() {
        val deck = DeckParser.parse("")
        assertEquals(1, deck.slides.size)
        assertEquals("", deck.slides[0].body)
    }

    @Test
    fun `consecutive and padded separators do not create empty intermediate slides`() {
        val source = "# A\n\n---\n   ---   \n\n# B\n\n---\n"
        val deck = DeckParser.parse(source)
        assertEquals(3, deck.slides.size)
        assertEquals(listOf("# A", "# B", ""), deck.slides.map { it.body })
        assertEquals(listOf(1, 2, 3), deck.slides.map { it.number })
    }

    @Test
    fun `trailing separator immediately opens an empty next slide`() {
        assertEquals(listOf("# A", ""), DeckParser.parse("# A\n---").slides.map { it.body })
        assertEquals(listOf("# A", ""), DeckParser.parse("# A\n---\n").slides.map { it.body })
        assertEquals(listOf("# A", ""), DeckParser.parse("# A\r\n---\r\n  ").slides.map { it.body })
        assertEquals(listOf("# A", ""), DeckParser.parse("# A\n---\n---").slides.map { it.body })
    }

    @Test
    fun `editing sequence from separator to new slide re-parses reliably`() {
        val prefix = "---\ntitle: T\n---\n\n# A"
        assertEquals(listOf("# A"), DeckParser.parse(prefix).slides.map { it.body })

        val afterSeparator = DeckParser.parse("$prefix\n\n---")
        assertEquals(listOf("# A", ""), afterSeparator.slides.map { it.body })

        val afterContent = DeckParser.parse("$prefix\n\n---\n\n# B")
        assertEquals(listOf("# A", "# B"), afterContent.slides.map { it.body })
    }

    @Test
    fun `unclosed leading delimiter is not frontmatter and acts as a separator`() {
        val deck = DeckParser.parse("---\ntitle: Not metadata\n\n# Body")
        assertFalse(deck.hasFrontmatter)
        assertNull(deck.meta.title)
        assertEquals(1, deck.slides.size)
        assertEquals("title: Not metadata\n\n# Body", deck.slides[0].body)
    }

    @Test
    fun `malformed frontmatter lines are ignored while valid keys still parse`() {
        val source = "---\ntitle: T\nthis line has no colon\nauthor: A\n---\nbody"
        val deck = DeckParser.parse(source)
        assertTrue(deck.hasFrontmatter)
        assertEquals("T", deck.meta.title)
        assertEquals("A", deck.meta.author)
        assertEquals("body", deck.slides[0].body)
    }

    @Test
    fun `preserves Markdown content and indentation inside a slide`() {
        val body = "## Results\n\n- **Bold** and `code`\n  - nested item\n\n```python\nprint(\"مرحبا\")\n```\n\n> quote"
        val deck = DeckParser.parse("$body\n\n---\n\n# Next")
        assertEquals(2, deck.slides.size)
        assertEquals(body, deck.slides[0].body)
        assertEquals("# Next", deck.slides[1].body)
    }
}

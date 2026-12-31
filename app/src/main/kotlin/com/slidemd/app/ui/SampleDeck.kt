package com.slidemd.app.ui

/** Sample content for the first run before a Markdown file is opened. */
internal object SampleDeck {
    val SOURCE = """
        ---
        title: SlideMD Sample Deck
        author: You
        aspect: 16:9
        ---

        # Welcome to SlideMD

        A **writing-first** Markdown presentation tool with *live formatting*.

        - Type headings, **bold**, *italic*, and `inline code`
        - Separate slides with a standalone --- on its own line

        ---

        ## Arabic and English

        مرحباً بالعالم — this line mixes Arabic and English.

        > Slides keep their own light appearance even in dark mode.
    """.trimIndent()
}

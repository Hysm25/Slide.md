package com.slidemd.core.model

/** Text direction for a deck or slide. */
enum class Direction { AUTO, LTR, RTL }

/**
 * Supported slide aspect ratios. Both are landscape and map to fixed PDF page
 * sizes in inches (T9, T14).
 */
enum class AspectRatio(val widthInches: Float, val heightInches: Float) {
    RATIO_16_9(13.333f, 7.5f),
    RATIO_4_3(10f, 7.5f),
}

/** Deck-level metadata read from optional YAML frontmatter. */
data class DeckMeta(
    val title: String? = null,
    val shortTitle: String? = null,
    val author: String? = null,
    val date: String? = null,
    val direction: Direction = Direction.AUTO,
    val aspectRatio: AspectRatio = AspectRatio.RATIO_16_9,
)

/** One slide. [number] is 1-based and used for display only. */
data class Slide(
    val number: Int,
    val body: String,
)

/** A parsed SlideMD deck. `---` between slides is the only way to add a slide (T5). */
data class Deck(
    val meta: DeckMeta,
    val slides: List<Slide>,
    val hasFrontmatter: Boolean,
)

package com.slidemd.app.ui

import androidx.compose.ui.graphics.Color

/**
 * Presentation palette kept intentionally separate from the app's Material 3
 * color scheme. Slides default to this light appearance even when the app is
 * in dark mode; a future deck theme feature can supply a different palette
 * without changing the editor chrome.
 */
internal data class SlidePalette(
    val background: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val accent: Color,
    val border: Color,
    val codeBackground: Color,
)

internal object SlideTheme {
    val Light = SlidePalette(
        background = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1A1C1E),
        onSurfaceMuted = Color(0xFF44474E),
        accent = Color(0xFF3D5F90),
        border = Color(0xFFD5D8E0),
        codeBackground = Color(0xFFEFF1F5),
    )
}

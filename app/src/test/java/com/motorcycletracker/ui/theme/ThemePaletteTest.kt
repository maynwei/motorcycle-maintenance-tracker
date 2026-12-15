package com.motorcycletracker.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

class ThemePaletteTest {
    @Test
    fun outlineColorsMeetThreeToOneContrastInBothPalettes() {
        assertTrue(contrastRatio(AppOutline, Color.White) >= 3.0)
        assertTrue(
            contrastRatio(AppOutlineDark, Color(0xFF1C1A16)) >= 3.0
        )
    }

    private fun contrastRatio(first: Color, second: Color): Double {
        val lighter = max(first.luminance(), second.luminance())
        val darker = min(first.luminance(), second.luminance())
        return (lighter + 0.05) / (darker + 0.05)
    }
}

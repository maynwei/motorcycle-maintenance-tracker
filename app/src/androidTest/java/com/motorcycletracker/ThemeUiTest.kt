package com.motorcycletracker

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.motorcycletracker.ui.theme.MotorcycleMaintenanceTrackerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ThemeUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun darkThemeAppliesDarkSurfacePalette() {
        var background = Color.Transparent
        composeTestRule.setContent {
            MotorcycleMaintenanceTrackerTheme(darkTheme = true) {
                background = MaterialTheme.colorScheme.background
                Text("dark theme")
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(Color(0xFF151310), background)
    }
}

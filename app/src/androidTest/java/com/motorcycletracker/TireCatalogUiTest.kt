package com.motorcycletracker

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.motorcycletracker.data.seed.MotorcycleModelIds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TireCatalogUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun seedCatalog() {
        val app = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as MotorcycleTrackerApp
        runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.clearAllTables()
                app.container.initializeM8Data()
                createTestVixion(app)
                createTestMotorcycle(app, MotorcycleModelIds.HONDA_GENIO_110)
            }
        }
    }

    @Test
    fun comparesCatalogTiresUsingSingleLabelColumn() {
        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_tire_info").performClick()
        composeTestRule.onNodeWithTag("btn_tire_catalog_compare_mode").performClick()

        val catalog = composeTestRule.onNodeWithTag("tire_information_list")
        catalog.performScrollToNode(hasTestTag("tire_catalog_federal_ft_293"))
        composeTestRule.onNodeWithTag("tire_compare_checkbox_federal_ft_293")
            .performClick()
        catalog.performScrollToNode(hasTestTag("tire_catalog_pirelli_diablo_rosso_sport"))
        composeTestRule.onNodeWithTag("tire_compare_checkbox_pirelli_diablo_rosso_sport")
            .performClick()
        composeTestRule.onNodeWithTag("btn_tire_compare").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("tire_compare_table")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("tire_compare_table").assertIsDisplayed()
        composeTestRule.onNodeWithTag(
            "tire_compare_table_value_brand_model_federal_ft_293"
        ).assertTextContains("Federal FT 293")
        composeTestRule.onNodeWithTag(
            "tire_compare_table_value_speed_pirelli_diablo_rosso_sport"
        ).assertTextEquals("46S (max. 180 km/h), 62S (max. 180 km/h)")
        composeTestRule.onNodeWithTag(
            "tire_compare_table_value_source_federal_ft_293"
        ).assertTextEquals(
            "Honda Genio Owner Manual p. 105; factory fitment is owner-confirmed"
        )
        composeTestRule.onAllNodesWithText(
            composeTestRule.activity.getString(R.string.tire_catalog_compare_brand_model),
            useUnmergedTree = true
        ).assertCountEquals(1)
    }
}

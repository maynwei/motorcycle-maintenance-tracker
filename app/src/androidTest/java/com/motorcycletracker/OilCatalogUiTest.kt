package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.motorcycletracker.data.preferences.GenioSeedMarker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OilCatalogUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun seedOilCatalog() {
        val app = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as MotorcycleTrackerApp
        runBlocking {
            withContext(Dispatchers.IO) {
                (app.container.reminderPreferences as GenioSeedMarker).resetGenioSeeded()
                app.container.database.clearAllTables()
                app.container.initializeM8Data()
            }
        }
    }

    @Test
    fun compareThreeOilsShowsReadableProductDetailsOnNarrowScreen() {
        val context = composeTestRule.activity
        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_oil_catalog")
            .assertTextContains(
                context.getString(R.string.more_oil_catalog),
                substring = true
            )
            .performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.section_oil_catalog))
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_oil_catalog_compare_mode").performClick()

        val catalogList = composeTestRule.onNodeWithTag("oil_catalog_list")
        catalogList.performScrollToNode(hasTestTag("oil_product_card_castrol_power1"))
        composeTestRule.onNodeWithTag("oil_compare_checkbox_castrol_power1").performClick()
        catalogList.performScrollToNode(hasTestTag("oil_product_card_yamalube_super_sport"))
        composeTestRule.onNodeWithTag("oil_compare_checkbox_yamalube_super_sport").performClick()
        catalogList.performScrollToNode(hasTestTag("oil_product_card_castrol_power1_ultimate"))
        composeTestRule.onNodeWithTag("oil_compare_checkbox_castrol_power1_ultimate").performClick()
        composeTestRule.onNodeWithTag("btn_oil_compare").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("oil_compare_table")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("oil_compare_table").assertIsDisplayed()
        composeTestRule.onNodeWithTag("oil_compare_value_brand_product_castrol_power1")
            .assertTextContains("Castrol POWER1 4T")
        composeTestRule.onNodeWithTag("oil_compare_value_sae_castrol_power1")
            .assertTextContains("10W-40")
        composeTestRule.onNodeWithTag("oil_compare_value_brand_product_yamalube_super_sport")
            .assertTextContains("Yamalube Super Sport")
        composeTestRule.onNodeWithTag("oil_compare_value_brand_product_castrol_power1_ultimate")
            .assertTextContains("Castrol POWER1 Ultimate 4T")
        composeTestRule.onNodeWithTag("oil_compare_column_castrol_power1")
            .assertTextContains("Castrol POWER1 4T")
        composeTestRule.onNodeWithTag("oil_compare_column_yamalube_super_sport")
            .assertTextContains("Yamalube Super Sport")
        composeTestRule.onNodeWithTag("oil_compare_column_castrol_power1_ultimate")
            .assertTextContains("Castrol POWER1 Ultimate 4T")
        composeTestRule.onNodeWithText(
            composeTestRule.activity.getString(R.string.oil_catalog_compare_sae),
            useUnmergedTree = true
        ).assertIsDisplayed()

        listOf(
            "castrol_power1",
            "yamalube_super_sport",
            "castrol_power1_ultimate"
        ).forEach { productId ->
            composeTestRule.onNodeWithTag("oil_compare_column_$productId")
                .performScrollTo()
                .assertIsDisplayed()
            composeTestRule.onNodeWithTag("oil_compare_value_brand_product_$productId")
                .performScrollTo()
                .assertIsDisplayed()
        }
    }
}

package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.motorcycletracker.data.preferences.GenioSeedMarker
import com.motorcycletracker.ui.education.EducationArticleIds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EducationUiTest {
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
    fun guideArticlesAndCatalogLinksOpenTheirDetails() {
        val context = composeTestRule.activity
        val articleIds = listOf(
            EducationArticleIds.TIRE_RATINGS,
            EducationArticleIds.TIRE_DOT,
            EducationArticleIds.TIRE_COMPOUND,
            EducationArticleIds.ENGINE_OIL,
            EducationArticleIds.FINAL_DRIVE_OIL
        )

        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_guide")
            .assertTextContains(context.getString(R.string.more_guide))
            .performClick()
        composeTestRule.onNodeWithTag("guide_list").assertIsDisplayed()

        articleIds.forEach { articleId ->
            composeTestRule.onNodeWithTag("guide_list")
                .performScrollToNode(hasTestTag("guide_item_$articleId"))
            composeTestRule.onNodeWithTag("guide_item_$articleId").assertIsDisplayed()
        }

        composeTestRule.onNodeWithTag("guide_list")
            .performScrollToNode(hasTestTag("guide_item_${EducationArticleIds.TIRE_RATINGS}"))
        composeTestRule.onNodeWithTag(
            "guide_item_${EducationArticleIds.TIRE_RATINGS}"
        ).performClick()
        composeTestRule.onNodeWithTag(
            "guide_article_title_${EducationArticleIds.TIRE_RATINGS}"
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag(
            "guide_article_content_${EducationArticleIds.TIRE_RATINGS}"
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.more_guide)).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()

        composeTestRule.onNodeWithTag("more_oil_catalog").performClick()
        composeTestRule.onNodeWithTag("oil_catalog_list")
            .performScrollToNode(hasTestTag("oil_catalog_group_info_all_engine_10w30"))
        composeTestRule.onNodeWithTag("oil_catalog_group_info_all_engine_10w30")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("oil_catalog_list")
            .performScrollToNode(hasTestTag("oil_catalog_group_info_all_final_drive"))
        composeTestRule.onNodeWithTag("oil_catalog_group_info_all_final_drive")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_oil_catalog_learn").performClick()
        openGuideLink(
            "oil_catalog_learn_engine_oil",
            EducationArticleIds.ENGINE_OIL
        )
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithTag("btn_oil_catalog_learn").performClick()
        openGuideLink(
            "oil_catalog_learn_final_drive_oil",
            EducationArticleIds.FINAL_DRIVE_OIL
        )
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()

        composeTestRule.onNodeWithTag("more_tire_info").performClick()
        composeTestRule.onNodeWithTag("btn_tire_catalog_learn").performClick()
        openGuideLink("tire_catalog_learn_compound", EducationArticleIds.TIRE_COMPOUND)
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithTag("btn_tire_catalog_learn").performClick()
        openGuideLink("tire_catalog_learn_dot", EducationArticleIds.TIRE_DOT)
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithTag("btn_tire_catalog_learn").performClick()
        openGuideLink("tire_catalog_learn_ratings", EducationArticleIds.TIRE_RATINGS)
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithTag("btn_tire_catalog_learn").performClick()
        composeTestRule.onNodeWithTag("tire_catalog_learn_my_specs").performClick()
        composeTestRule.onNodeWithTag("profile_list").assertIsDisplayed()
    }

    private fun openGuideLink(linkTag: String, articleId: String) {
        composeTestRule.onNodeWithTag(linkTag).performClick()
        composeTestRule.onNodeWithTag("guide_article_title_$articleId").assertIsDisplayed()
        composeTestRule.onNodeWithTag("guide_article_content_$articleId").assertIsDisplayed()
    }
}

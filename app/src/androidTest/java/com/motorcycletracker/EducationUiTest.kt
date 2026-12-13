package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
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
import org.junit.Assert.assertTrue
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EducationUiTest {
    private var seededBikeId: Long = 0L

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
                seededBikeId = app.container.database.motorcycleDao().getAll()
                    .single { it.modelId == "yamaha_vixion_3c1" }
                    .id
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
        composeTestRule.onNodeWithTag("btn_oil_catalog_learn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_oil_catalog_learn").performClick()
        openGuideLink(
            "oil_catalog_learn_final_drive_oil",
            EducationArticleIds.FINAL_DRIVE_OIL
        )
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithTag("btn_oil_catalog_learn").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()

        composeTestRule.onNodeWithTag("more_tire_info").performClick()
        composeTestRule.onNodeWithTag("btn_tire_catalog_learn").performClick()
        openGuideLink("tire_catalog_learn_compound", EducationArticleIds.TIRE_COMPOUND)
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithTag("btn_tire_catalog_learn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_tire_catalog_learn").performClick()
        openGuideLink("tire_catalog_learn_dot", EducationArticleIds.TIRE_DOT)
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithTag("btn_tire_catalog_learn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_tire_catalog_learn").performClick()
        openGuideLink("tire_catalog_learn_ratings", EducationArticleIds.TIRE_RATINGS)
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithTag("btn_tire_catalog_learn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_tire_catalog_learn").performClick()
        composeTestRule.onNodeWithTag("tire_catalog_learn_my_specs").performClick()
        composeTestRule.onNodeWithTag("profile_list").assertIsDisplayed()
    }

    @Test
    fun guideArticleRelatedActionOpensCatalogAndBackReturnsToArticle() {
        val context = composeTestRule.activity
        val articleTag = "guide_article_title_${EducationArticleIds.ENGINE_OIL}"

        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_guide").performClick()
        composeTestRule.onNodeWithTag("guide_list")
            .performScrollToNode(hasTestTag("guide_item_${EducationArticleIds.ENGINE_OIL}"))
        composeTestRule.onNodeWithTag("guide_item_${EducationArticleIds.ENGINE_OIL}").performClick()

        composeTestRule.onNodeWithTag(articleTag).assertIsDisplayed()
        composeTestRule.onNodeWithTag("guide_article_summary_${EducationArticleIds.ENGINE_OIL}")
            .assertIsDisplayed()
        val sectionBodyTag = "guide_article_section_body_${EducationArticleIds.ENGINE_OIL}_0"
        composeTestRule.onNodeWithTag(sectionBodyTag, useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag(
            "guide_article_section_card_${EducationArticleIds.ENGINE_OIL}_0"
        ).performClick()
        assertTrue(
            composeTestRule.onAllNodesWithTag(
                sectionBodyTag,
                useUnmergedTree = true
            ).fetchSemanticsNodes().isEmpty()
        )
        composeTestRule.onNodeWithTag(
            "guide_article_section_card_${EducationArticleIds.ENGINE_OIL}_0"
        ).performClick()
        composeTestRule.onNodeWithTag("guide_article_key_points_${EducationArticleIds.ENGINE_OIL}")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("guide_related_oil_catalog")
            .performScrollTo()
            .performClick()

        composeTestRule.onNodeWithTag("oil_catalog_list").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithTag(articleTag).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithTag("guide_list").assertIsDisplayed()
    }

    @Test
    fun maintenanceLogLearnLinksOpenCorrectGuideAndReturnToDialog() {
        val context = composeTestRule.activity
        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        composeTestRule.onNodeWithTag("btn_motorcycle_more").performClick()
        composeTestRule.onNodeWithTag("detail_action_1").performClick()
        composeTestRule.onNodeWithTag("input_maint_component")
            .performTextReplacement("Engine Oil")
        composeTestRule.onNodeWithTag("maintenance_log_learn_${EducationArticleIds.ENGINE_OIL}")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag(
            "guide_article_title_${EducationArticleIds.ENGINE_OIL}"
        ).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithTag("input_maint_component")
            .assertTextContains("Engine Oil")
            .performTextReplacement("Final Drive Oil")
        composeTestRule.onNodeWithTag(
            "maintenance_log_learn_${EducationArticleIds.FINAL_DRIVE_OIL}"
        ).performScrollTo().performClick()
        composeTestRule.onNodeWithTag(
            "guide_article_title_${EducationArticleIds.FINAL_DRIVE_OIL}"
        ).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithTag("input_maint_component")
            .assertTextContains("Final Drive Oil")
    }

    private fun openGuideLink(linkTag: String, articleId: String) {
        composeTestRule.onNodeWithTag(linkTag).performClick()
        composeTestRule.onNodeWithTag("guide_article_title_$articleId").assertIsDisplayed()
        composeTestRule.onNodeWithTag("guide_article_content_$articleId").assertIsDisplayed()
    }
}

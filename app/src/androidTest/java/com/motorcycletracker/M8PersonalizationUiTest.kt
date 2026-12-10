package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import java.time.LocalDate
import java.time.ZoneId

class M8PersonalizationUiTest {
    private var seededBikeId: Long = 0L

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun seedInitialProfile() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MotorcycleTrackerApp
        runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.clearAllTables()
                app.container.initializeM8Data()
                seededBikeId = app.container.database.motorcycleDao().getAll().single().id
            }
        }
    }

    @Test
    fun profileShowsRegistrationTiresAndOilCatalog_andConfirmsReset() {
        val context = composeTestRule.activity
        composeTestRule
            .onNodeWithTag("bike_card_$seededBikeId")
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.getString(
                R.string.garage_engine_oil_status,
                context.getString(R.string.oil_status_unknown)
            )
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.getString(
                R.string.garage_oil_filter_status,
                context.getString(R.string.status_unknown_baseline)
            )
        ).assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.garage_genio_title))
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_motorcycle_profile").performClick()

        composeTestRule.onNodeWithText(
            context.getString(R.string.label_registration, "B 3515 TDL")
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.getString(
                R.string.label_rear_tire,
                "Pirelli Diablo Rosso Sport",
                "130/70-17"
            )
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("oil_selector_$seededBikeId").performClick()
        composeTestRule.onNodeWithText("Yamalube Super Sport (10W-40, MA)").performClick()
        composeTestRule.onNodeWithText("Super Sport").assertIsDisplayed()

        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasText("Castrol POWER1 Ultimate 4T"))
        composeTestRule.onNodeWithText("Castrol POWER1 Ultimate 4T").assertIsDisplayed()

        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("btn_reset_vixion_profile"))
        composeTestRule.onNodeWithTag("btn_reset_vixion_profile").performClick()
        composeTestRule.onNodeWithTag("btn_confirm_reset_vixion").performClick()
        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("msg_reset_vixion_success"))
        composeTestRule.onNodeWithTag("msg_reset_vixion_success")
            .assertIsDisplayed()
    }

    @Test
    fun logHistoryTabLetsUserOpenMotorcycleHistory() {
        val context = composeTestRule.activity

        composeTestRule.onNodeWithTag("tab_log_history").performClick()
        composeTestRule.onNodeWithTag("title_log_history")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("history_bike_$seededBikeId")
            .performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.empty_history))
            .assertIsDisplayed()
    }

    @Test
    fun dashboardShowsRegistrationStripAndValidatesDateUpdate() {
        val context = composeTestRule.activity
        val today = LocalDate.now(ZoneId.of("Asia/Jakarta"))
        val dueDate = today.plusDays(30)
        val expiredDate = today.minusDays(2)
        val app = context.applicationContext as MotorcycleTrackerApp
        runBlocking {
            withContext(Dispatchers.IO) {
                val dao = app.container.database.motorcycleDao()
                val motorcycle = dao.getById(seededBikeId)!!
                dao.update(motorcycle.copy(registrationExpiryDate = dueDate.toString()))
            }
        }

        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        composeTestRule.onNodeWithText(
            context.getString(R.string.registration_expiry_soon, 30)
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_update_registration").performClick()
        composeTestRule.onNodeWithTag("registration_expiry_input")
            .performTextReplacement("2026-02-31")
        composeTestRule.onNodeWithTag("btn_save_registration_expiry").performClick()
        composeTestRule.onNodeWithText(
            context.getString(R.string.error_invalid_registration_date)
        ).assertIsDisplayed()

        composeTestRule.onNodeWithTag("registration_expiry_input")
            .performTextReplacement(expiredDate.toString())
        composeTestRule.onNodeWithTag("btn_save_registration_expiry").performClick()
        composeTestRule.onNodeWithText(
            context.getString(R.string.registration_expiry_overdue, 2)
        ).assertIsDisplayed()
    }

    @Test
    fun profileHasPermanentRegistrationUpdateAction() {
        val context = composeTestRule.activity
        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_motorcycle_profile").performClick()
        composeTestRule.onNodeWithTag("btn_update_registration_$seededBikeId")
            .performClick()
        composeTestRule.onNodeWithTag("btn_save_registration_expiry").performClick()
        composeTestRule.onNodeWithText(
            context.getString(R.string.label_registration_expires, "2032-08-02")
        ).assertIsDisplayed()
    }

    @Test
    fun dashboardPlateWarningOpensMonthYearUpdateDialog() {
        val context = composeTestRule.activity
        val dueDate = LocalDate.now(ZoneId.of("Asia/Jakarta")).plusDays(20)
        val app = context.applicationContext as MotorcycleTrackerApp
        runBlocking {
            withContext(Dispatchers.IO) {
                val dao = app.container.database.motorcycleDao()
                val motorcycle = dao.getById(seededBikeId)!!
                dao.update(motorcycle.copy(plateExpiryDate = dueDate.toString()))
            }
        }

        composeTestRule.onNodeWithText(
            context.getString(R.string.plate_expiry_soon, 20)
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_update_plate").performClick()
        composeTestRule.onNodeWithTag("plate_expiry_input")
            .performTextReplacement("06.27")
        composeTestRule.onNodeWithTag("btn_save_plate_expiry").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    app.container.database.motorcycleDao()
                        .getById(seededBikeId)
                        ?.plateExpiryDate == "2027-06-30"
                }
            }
        }
        runBlocking {
            withContext(Dispatchers.IO) {
                assertEquals(
                    "2027-06-30",
                    app.container.database.motorcycleDao().getById(seededBikeId)?.plateExpiryDate
                )
            }
        }
    }

    @Test
    fun profilePlateActionOpensExpiryEditor() {
        val context = composeTestRule.activity
        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_motorcycle_profile").performClick()
        composeTestRule.onNodeWithTag("btn_update_plate_$seededBikeId").performClick()
        composeTestRule.onNodeWithTag("plate_expiry_input")
            .performTextReplacement("06.27")
        composeTestRule.onNodeWithTag("btn_save_plate_expiry").performClick()
        composeTestRule.onNodeWithText(
            context.getString(R.string.label_plate_expires, "2027-06-30")
        ).assertIsDisplayed()
    }

    @Test
    fun addMotorcycleModelSelectorAppliesGenioSpecification() {
        composeTestRule.onNodeWithTag("fab_add_motorcycle").performClick()
        composeTestRule.onNodeWithTag("model_selector").performClick()
        composeTestRule.onNodeWithTag("model_option_honda_genio_110").performClick()
        composeTestRule.onNodeWithTag("input_bike_brand").assertTextContains("Honda")
        composeTestRule.onNodeWithTag("input_bike_model").assertTextContains("Genio")
        composeTestRule.onNodeWithTag("input_plate_expiry")
            .performScrollTo()
            .assertIsDisplayed()
    }
}

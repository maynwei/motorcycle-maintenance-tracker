package com.motorcycletracker

import androidx.compose.material3.DatePickerDefaults
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

@RunWith(AndroidJUnit4::class)
class LicenseDocumentsUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun clearLicenseDocuments() {
        val app = composeTestRule.activity.application as MotorcycleTrackerApp
        runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.licenseDao().deleteAll()
            }
        }
    }

    @Test
    fun canAddCheckStatusRenewAndDeleteLicenseDocument() {
        val today = LocalDate.now(ZoneId.systemDefault())
        val expiry = today.plusDays(20)

        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_documents").performClick()
        composeTestRule.onNodeWithTag("btn_add_license").performClick()

        composeTestRule.onNodeWithTag("license_holder_input")
            .performTextReplacement("Test License Holder")
        composeTestRule.onNodeWithTag("license_type_chip_C").performClick()
        composeTestRule.onNodeWithTag("btn_license_select_expiry").performClick()
        chooseDate("license_expiry_date_input", today.plusYears(5), expiry)
        composeTestRule.onNodeWithTag("btn_save_license_expiry").performClick()
        composeTestRule.onNodeWithTag("btn_license_save").performClick()

        val app = composeTestRule.activity.application as MotorcycleTrackerApp
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    app.container.database.licenseDao().getAll().isNotEmpty()
                }
            }
        }
        val savedLicense = runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.licenseDao().getAll().single()
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("license_status_${savedLicense.id}")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("license_holder_group_Test License Holder")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("license_status_${savedLicense.id}")
            .assertTextEquals(composeTestRule.activity.getString(R.string.license_status_due_soon))

        composeTestRule.onNodeWithTag("btn_renew_license_${savedLicense.id}").performClick()
        val renewedDate = today.plusDays(60)
        chooseDate(
            "license_renewal_expiry_date_input",
            expiry,
            renewedDate
        )
        composeTestRule.onNodeWithTag("btn_confirm_renew_license").performClick()
        composeTestRule.onNodeWithTag("license_status_${savedLicense.id}")
            .assertTextEquals(composeTestRule.activity.getString(R.string.license_status_good))
        composeTestRule.onNodeWithTag("license_expiry_${savedLicense.id}")
            .assertTextEquals(renewedDate.toString())

        composeTestRule.onNodeWithTag("btn_delete_license_${savedLicense.id}").performClick()
        composeTestRule.onNodeWithTag("btn_confirm_delete_license").performClick()
        composeTestRule.onNodeWithTag("empty_license_documents").assertIsDisplayed()
    }

    @Test
    fun newLicenseDefaultsToAAndOnlyShowsCustomTypeForOther() {
        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_documents").performClick()
        composeTestRule.onNodeWithTag("btn_add_license").performClick()

        composeTestRule.onNodeWithTag("license_type_chip_A").assertIsSelected()
        composeTestRule.onAllNodesWithTag("license_custom_type_input").assertCountEquals(0)

        composeTestRule.onNodeWithTag("license_type_chip_OTHER").performClick()
        composeTestRule.onNodeWithTag("license_custom_type_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("license_type_chip_A").performClick()
        composeTestRule.onAllNodesWithTag("license_custom_type_input").assertCountEquals(0)
    }

    private fun chooseDate(fieldTag: String, displayedDate: LocalDate, targetDate: LocalDate) {
        composeTestRule.onNodeWithTag("${fieldTag}_open").performClick()
        composeTestRule.onNodeWithTag("${fieldTag}_calendar").assertIsDisplayed()
        val monthCount = ChronoUnit.MONTHS.between(
            YearMonth.from(displayedDate),
            YearMonth.from(targetDate)
        ).toInt()
        if (monthCount != 0) {
            val resourceName = if (monthCount > 0) {
                "m3c_date_picker_switch_to_next_month"
            } else {
                "m3c_date_picker_switch_to_previous_month"
            }
            val descriptionId = composeTestRule.activity.resources.getIdentifier(
                resourceName,
                "string",
                composeTestRule.activity.packageName
            )
            val monthChangeDescription = composeTestRule.activity.getString(descriptionId)
            repeat(kotlin.math.abs(monthCount)) {
                composeTestRule.onNodeWithContentDescription(
                    monthChangeDescription,
                    useUnmergedTree = true
                ).performClick()
            }
        }
        val targetDescription = checkNotNull(
            DatePickerDefaults.dateFormatter().formatDate(
                targetDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
                composeTestRule.activity.resources.configuration.locales[0],
                forContentDescription = true
            )
        )
        composeTestRule.onNodeWithText(
            targetDescription,
            substring = true,
            useUnmergedTree = true
        ).performClick()
        composeTestRule.onNodeWithTag("${fieldTag}_confirm").performClick()
    }
}

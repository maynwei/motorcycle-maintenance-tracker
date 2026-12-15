package com.motorcycletracker

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motorcycletracker.data.local.entity.MotorcycleModelTirePressureEntity
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.data.seed.TireCatalog
import com.motorcycletracker.ui.garage.LogTireChangeDialog
import com.motorcycletracker.ui.garage.LogTirePressureDialog
import com.motorcycletracker.ui.garage.TireChangeDialogState
import com.motorcycletracker.ui.garage.TireChangePositionSelection
import com.motorcycletracker.ui.garage.TireManualField
import com.motorcycletracker.ui.garage.TirePressureDialogState
import com.motorcycletracker.data.model.TirePosition
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.assertTrue

@RunWith(AndroidJUnit4::class)
class TireLoggingUiTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun tireChangeDialogSupportsCatalogManualEntryPositionAndDot() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeTestRule.setContent {
            MaterialTheme {
                var state by remember {
                    mutableStateOf(
                        TireChangeDialogState(
                            isOpen = true,
                            catalogProductId = null,
                            odometerKm = 42_000
                        )
                    )
                }

                LogTireChangeDialog(
                    state = state,
                    catalog = TireCatalog.forModel(MotorcycleModelIds.YAMAHA_VIXION_3C1),
                    onPositionChange = { state = state.copy(positionSelection = it) },
                    onCatalogSelectionChange = { state = state.copy(catalogProductId = it) },
                    onManualInputChange = { position, field, value ->
                        state = when (position) {
                            TirePosition.FRONT -> when (field) {
                                TireManualField.BRAND -> state.copy(frontBrandInput = value)
                                TireManualField.MODEL -> state.copy(frontModelInput = value)
                                TireManualField.SIZE -> state.copy(frontSizeInput = value)
                            }
                            TirePosition.REAR -> when (field) {
                                TireManualField.BRAND -> state.copy(rearBrandInput = value)
                                TireManualField.MODEL -> state.copy(rearModelInput = value)
                                TireManualField.SIZE -> state.copy(rearSizeInput = value)
                            }
                        }
                    },
                    onDotInputChange = { position, value ->
                        state = if (position == TirePosition.FRONT) {
                            state.copy(frontDotInput = value)
                        } else {
                            state.copy(rearDotInput = value)
                        }
                    },
                    onDismiss = {},
                    onConfirm = {}
                )
            }
        }

        composeTestRule.onNodeWithText(context.getString(R.string.dialog_log_tire_change)).assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_select_tire_catalog").performClick()
        composeTestRule.onNodeWithTag("option_tire_catalog_pirelli_diablo_rosso_sport")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithText(
            context.getString(
                R.string.label_tire_size_for_position,
                context.getString(R.string.label_unknown)
            )
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.getString(
                R.string.label_tire_size_for_position,
                "130/70-17 62S"
            )
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.getString(
                R.string.label_source,
                context.getString(R.string.label_tire_suspected)
            )
        ).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("input_tire_dot_front").assertIsDisplayed()
        composeTestRule.onNodeWithTag("input_tire_dot_rear").assertIsDisplayed()
        composeTestRule.onNodeWithTag("text_tire_change_odometer").assertIsDisplayed()

        composeTestRule.onNodeWithTag("btn_select_tire_catalog").performClick()
        composeTestRule.onNodeWithTag("option_tire_catalog_manual").performClick()
        composeTestRule.onNodeWithTag("input_tire_brand_front").assertIsDisplayed()
        composeTestRule.onNodeWithTag("input_tire_brand_rear").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chip_tire_position_FRONT").performClick()
        composeTestRule.onNodeWithTag("input_tire_brand_front").assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithTag("input_tire_brand_rear")
                .fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun confirmedGenioFactoryTireShowsManualFitmentWithoutSuspectedLabel() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val federalTire = TireCatalog.forModel(MotorcycleModelIds.HONDA_GENIO_110).single()
        composeTestRule.setContent {
            MaterialTheme {
                LogTireChangeDialog(
                    state = TireChangeDialogState(
                        isOpen = true,
                        catalogProductId = federalTire.id,
                        odometerKm = 42_000
                    ),
                    catalog = listOf(federalTire),
                    onPositionChange = {},
                    onCatalogSelectionChange = {},
                    onManualInputChange = { _, _, _ -> },
                    onDotInputChange = { _, _ -> },
                    onDismiss = {},
                    onConfirm = {}
                )
            }
        }

        composeTestRule.onNodeWithText(context.getString(R.string.tire_catalog_federal_fitment))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.getString(
                R.string.label_source,
                context.getString(R.string.source_owner_manual_genio)
            )
        ).performScrollTo().assertIsDisplayed()
        composeTestRule.onAllNodesWithText(
            context.getString(R.string.label_tire_suspected),
            useUnmergedTree = true
        ).assertCountEquals(0)
    }

    @Test
    fun tirePressureDialogShowsBothReadingsAndOdometer() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeTestRule.setContent {
            MaterialTheme {
                LogTirePressureDialog(
                    state = TirePressureDialogState(isOpen = true, odometerKm = 18_500),
                    specifications = listOf(
                        MotorcycleModelTirePressureEntity(
                            id = "test_pressure",
                            modelId = "test_model",
                            loadMinKg = null,
                            loadMaxKg = null,
                            sameForSoloAndPassenger = true,
                            frontPressureKpa = 200,
                            rearPressureKpa = 225,
                            source = ScheduleSource.MANUFACTURER,
                            sourceReference = "Test manual"
                        )
                    ),
                    onPressureChange = { _, _ -> },
                    onDismiss = {},
                    onConfirm = {}
                )
            }
        }

        composeTestRule.onNodeWithText(context.getString(R.string.dialog_log_tire_pressure)).assertIsDisplayed()
        composeTestRule.onNodeWithTag("input_tire_pressure_front").assertIsDisplayed()
        composeTestRule.onNodeWithTag("input_tire_pressure_rear").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.getString(R.string.dialog_tire_pressure_reference)
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("dialog_tire_pressure_spec_test_pressure")
            .assertTextContains(
                "${context.getString(R.string.dashboard_tire_pressure_solo_and_passenger)} · " +
                    context.getString(
                        R.string.dashboard_tire_pressure_values,
                        context.getString(R.string.label_tire_pressure_kpa_psi, 200, 29),
                        context.getString(R.string.label_tire_pressure_kpa_psi, 225, 33)
                    )
            )
        composeTestRule.onNodeWithTag("text_tire_pressure_odometer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_confirm_tire_pressure").assertIsDisplayed()
    }
}

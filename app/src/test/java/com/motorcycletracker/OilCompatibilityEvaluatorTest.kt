package com.motorcycletracker

import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.seed.MotorcycleModelCatalog
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.data.seed.OilProductCatalog
import com.motorcycletracker.domain.oil.OilCompatibilityEvaluator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OilCompatibilityEvaluatorTest {
    private val vixion = MotorcycleModelCatalog.models
        .single { it.id == MotorcycleModelIds.YAMAHA_VIXION_3C1 }
    private val genio = MotorcycleModelCatalog.models
        .single { it.id == MotorcycleModelIds.HONDA_GENIO_110 }
    private val genioEngineOil = OilProductCatalog.products
        .single { it.id == "castrol_power1_matic_10w30" }
    private val genioFinalDriveOil = OilProductCatalog.products
        .single { it.id == "castrol_scooter_gear_oil" }
    private val vixionEngineOil = OilProductCatalog.products
        .single { it.id == "castrol_power1" }

    @Test
    fun wetClutchWarningUsesModelJasoAndOilCategory() {
        assertTrue(OilCompatibilityEvaluator.isWetClutchMismatch(vixion, genioEngineOil))
        assertFalse(OilCompatibilityEvaluator.isWetClutchMismatch(genio, genioEngineOil))
        assertFalse(OilCompatibilityEvaluator.isWetClutchMismatch(vixion, vixionEngineOil))
        assertFalse(OilCompatibilityEvaluator.isWetClutchMismatch(vixion, genioFinalDriveOil))
        assertFalse(OilCompatibilityEvaluator.isWetClutchMismatch(null, genioEngineOil))
    }

    @Test
    fun vixionManualSaeNoteOnlyAppearsOutsideManualSae() {
        assertFalse(OilCompatibilityEvaluator.shouldShowVixionManualSaeNote(vixion, "20W-40"))
        assertFalse(OilCompatibilityEvaluator.shouldShowVixionManualSaeNote(vixion, "20W-50"))
        assertTrue(OilCompatibilityEvaluator.shouldShowVixionManualSaeNote(vixion, "10W-40"))
        assertFalse(OilCompatibilityEvaluator.shouldShowVixionManualSaeNote(genio, "10W-40"))
    }

    @Test
    fun genioGearOilHasFinalDriveCompatibilityRow() {
        val compatibility = MotorcycleModelCatalog.oilCompatibility.single {
            it.modelId == MotorcycleModelIds.HONDA_GENIO_110 &&
                it.oilProductId == "castrol_scooter_gear_oil"
        }

        assertTrue(compatibility.category == OilCategory.FINAL_DRIVE)
        assertFalse(compatibility.isVerified)
    }
}

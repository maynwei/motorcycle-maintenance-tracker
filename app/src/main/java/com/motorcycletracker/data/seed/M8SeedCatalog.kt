package com.motorcycletracker.data.seed

import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MaintenanceComponentTemplateEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelTirePressureEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.repository.NewMotorcycleInput
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.model.TIRE_PRESSURE_COMPONENT_NAME
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.domain.tire.TireDotCode

object OilProductCatalog {
    val products = listOf(
        oil("castrol_power1_ultimate", "Castrol", "POWER1 Ultimate 4T", "10W-40", "Full Synthetic", "SP (batch-dependent: SN)", "MA2", "1L", "oil_castrol_power1_ultimate_10w40"),
        oil("castrol_power1", "Castrol", "POWER1 4T", "10W-40", "Semi-Synthetic", "SN (batch-dependent: SL/SP)", "MA2", "1L", "oil_castrol_power1_10w40"),
        oil("yamalube_super_sport", "Yamalube", "Super Sport", "10W-40", "Full Synthetic", "SL", "MA", "1L", "oil_yamahalube_super_sport_10w40"),
        oil("motul_gp_ultimate", "Motul", "GP Ultimate 4T", "10W-40", "Full Synthetic", "SP", "MA2", "1L", "oil_motul_gp_ultimate_10w40"),
        oil("motul_5100", "Motul", "5100 4T", "10W-40", "Semi-Synthetic + Ester", "SP (batch-dependent: SM/SL)", "MA2", "1L (photo: 4L)", "oil_motul_5100_10w40"),
        oil("shell_advance_ultra", "Shell", "Advance Ultra 4T", "10W-40", "Full Synthetic (PurePlus)", "SN (regional: SP)", "MA2", "1L", "oil_shell_advance_ultra_10w40"),
        oil("shell_advance_ax7", "Shell", "Advance AX7 4T", "10W-40", "Semi-Synthetic", "SM/SN (batch-dependent)", "MA2", "1L", "oil_shell_advance_ax7_10w40"),
        oil("pertamina_enduro_racing", "Pertamina", "Enduro 4T Racing", "10W-40", "Full Synthetic", "SN (batch-dependent: SL)", "MA2", "1L", "oil_pertamina_enduro_racing_10w40"),
        oil("total_hiperf_700", "TotalEnergies", "Hi-Perf 4T 700", "20W-40", "Semi-Synthetic", "SN", "MA2", "1L", "oil_total_hiperf_4t_700_20w40"),
        oil(
            id = "castrol_power1_matic_10w30",
            brand = "Castrol",
            productName = "POWER1 Matic",
            sae = "10W-30",
            baseOil = "Not specified",
            api = "Not verified",
            jaso = "MB (verify product label)",
            packaging = "0.8 L",
            imageResourceName = "oil_castrol_power1_matic_10w30",
            category = OilCategory.ENGINE,
            wetClutchCompatible = false
        ),
        oil(
            id = "ahm_mpx2_10w30",
            brand = "AHM",
            productName = "MPX2 Matic",
            sae = "10W-30",
            baseOil = "Not specified",
            api = "Not verified",
            jaso = "MB (verify product label)",
            packaging = "0.65 L",
            imageResourceName = "oil_ahm_mpx2_10w30",
            category = OilCategory.ENGINE,
            wetClutchCompatible = false
        ),
        oil(
            id = "castrol_scooter_gear_oil",
            brand = "Castrol",
            productName = "Scooter Gear Oil",
            sae = "Not specified",
            baseOil = "Gear oil",
            api = "Not verified",
            jaso = "Not applicable",
            packaging = "0.12 L",
            imageResourceName = "oil_castrol_scooter_gear_oil",
            category = OilCategory.FINAL_DRIVE,
            wetClutchCompatible = false
        )
    )

    private fun oil(
        id: String,
        brand: String,
        productName: String,
        sae: String,
        baseOil: String,
        api: String,
        jaso: String,
        packaging: String,
        imageResourceName: String,
        category: OilCategory = OilCategory.ENGINE,
        wetClutchCompatible: Boolean = true
    ) = OilProductEntity(
        id = id,
        brand = brand,
        productName = productName,
        sae = sae,
        baseOil = baseOil,
        api = api,
        jaso = jaso,
        packaging = packaging,
        imageResourceName = imageResourceName,
        wetClutchCompatible = wetClutchCompatible,
        oilMaxKm = null,
        category = category
    )
}

object MotorcycleModelIds {
    const val YAMAHA_VIXION_3C1 = "yamaha_vixion_3c1"
    const val HONDA_GENIO_110 = "honda_genio_110"
}

object MotorcycleModelCatalog {
    private const val VIXION_REFERENCE =
        "Yamaha V-IXION Owner Manual 3C1-F8199-B3 (pp. 6-2..6-4, 8-1..8-3)"
    private const val VIXION_TIRE_PRESSURE_REFERENCE =
        "Yamaha V-IXION Owner Manual 3C1-F8199-B3 (pp. 6-16, 8-2)"
    const val GENIO_REFERENCE =
        "Honda Genio Owner Manual (pp. 49-50, 105); Service Book (pp. 12-15)"
    const val GENIO_ENGINE_OIL_INTERVAL_KM = 4_000
    const val GENIO_ENGINE_OIL_INTERVAL_DAYS = 120
    const val LEGACY_GENIO_MODEL_SPECIFICATION_REFERENCE =
        "$GENIO_REFERENCE; manual fitment applicability requires confirmation"
    const val GENIO_MODEL_SPECIFICATION_REFERENCE =
        "$GENIO_REFERENCE; Federal FT 293 factory fitment is owner-confirmed and listed in manual p. 105"
    const val LEGACY_GENIO_TIRE_SPECIFICATION =
        "Distance is measured from each tire's installation odometer; age is measured from its DOT week and year. Federal FT 293 fitment is suspected, not confirmed."
    const val GENIO_TIRE_SPECIFICATION =
        "Distance is measured from each tire's installation odometer; age is measured from its DOT week and year. Factory-fitted, owner-confirmed; matches the manual, p. 105."
    private val VIXION_TIRES_REFERENCE = TireCompoundScheduleDefaults.sourceReference(
        TireCompoundScheduleDefaults.intervalForModel(MotorcycleModelIds.YAMAHA_VIXION_3C1)
            ?: TireCompoundScheduleDefaults.DEFAULT_INTERVAL_KM
    )
    private const val TIRE_PRESSURE_REFERENCE =
        "Check every 1,000 km from the last recorded pressure check: Custom"

    val models = listOf(
        MotorcycleModelEntity(
            id = MotorcycleModelIds.YAMAHA_VIXION_3C1,
            manufacturer = "Yamaha",
            modelName = "V-IXION 150",
            modelCode = "3C1",
            vehicleType = "SPORT",
            manufacturerEngineOilIntervalKm = 3_000,
            manufacturerEngineOilIntervalDays = 365,
            defaultPersonalOilTargetKm = 2_000,
            engineOilChangeCapacityMl = 950,
            engineOilCapacityWithFilterChangeMl = 1_000,
            engineOilCapacityAfterDisassemblyMl = null,
            engineOilSae = "20W-40 or 20W-50",
            engineOilJaso = "MA/MA2 compatible",
            engineOilApiMinimum = "SF/SG/SJ",
            finalDriveOilChangeIntervalKm = null,
            finalDriveOilChangeIntervalDays = null,
            finalDriveOilChangeCapacityMl = null,
            frontTireSize = "2.75-17 41P",
            rearTireSize = "90/90-17 49P",
            specificationReference = VIXION_REFERENCE
        ),
        MotorcycleModelEntity(
            id = MotorcycleModelIds.HONDA_GENIO_110,
            manufacturer = "Honda",
            modelName = "Genio",
            modelCode = null,
            vehicleType = "SCOOTER",
            manufacturerEngineOilIntervalKm = GENIO_ENGINE_OIL_INTERVAL_KM,
            manufacturerEngineOilIntervalDays = GENIO_ENGINE_OIL_INTERVAL_DAYS,
            defaultPersonalOilTargetKm = 2_000,
            engineOilChangeCapacityMl = 650,
            engineOilCapacityWithFilterChangeMl = null,
            engineOilCapacityAfterDisassemblyMl = 800,
            engineOilSae = "10W-30",
            engineOilJaso = "MB",
            engineOilApiMinimum = "SJ",
            finalDriveOilChangeIntervalKm = 8_000,
            finalDriveOilChangeIntervalDays = 730,
            finalDriveOilChangeCapacityMl = 70,
            frontTireSize = "100/90-12 59J",
            rearTireSize = "110/90-12 64J",
            specificationReference = GENIO_MODEL_SPECIFICATION_REFERENCE
        )
    )

    val templates = listOf(
        template(
            MotorcycleModelIds.YAMAHA_VIXION_3C1,
            "engine_oil",
            "Engine Oil",
            ActivityType.REPLACEMENT,
            IntervalType.HYBRID,
            3_000,
            365,
            VIXION_REFERENCE,
            specificationText = "0.95 L without oil filter element change; 1.00 L with element change; SAE 20W-40 or 20W-50; API SF, SG, or SJ."
        ),
        template(MotorcycleModelIds.YAMAHA_VIXION_3C1, "oil_filter_element", "Oil Filter Element", ActivityType.REPLACEMENT, IntervalType.DISTANCE, 10_000, null, VIXION_REFERENCE),
        template(
            MotorcycleModelIds.YAMAHA_VIXION_3C1,
            "spark_plug",
            "Spark Plug",
            ActivityType.REPLACEMENT,
            IntervalType.DISTANCE,
            6_000,
            null,
            VIXION_REFERENCE,
            specificationText = "NGK CR8E / DENSO U24ESR-N; spark plug gap 0.7-0.8 mm."
        ),
        template(MotorcycleModelIds.YAMAHA_VIXION_3C1, "air_filter", "Air Filter", ActivityType.REPLACEMENT, IntervalType.DISTANCE, 10_000, null, VIXION_REFERENCE),
        template(MotorcycleModelIds.YAMAHA_VIXION_3C1, "drive_chain", "Drive Chain", ActivityType.INSPECTION, IntervalType.DISTANCE, 500, null, VIXION_REFERENCE),
        template(MotorcycleModelIds.YAMAHA_VIXION_3C1, "valve_clearance", "Valve Clearance", ActivityType.INSPECTION, IntervalType.DISTANCE, 10_000, null, VIXION_REFERENCE),
        template(MotorcycleModelIds.YAMAHA_VIXION_3C1, "throttle_body_injector", "Throttle Body & Injector", ActivityType.INSPECTION, IntervalType.HYBRID, 3_000, 365, VIXION_REFERENCE),
        template(MotorcycleModelIds.YAMAHA_VIXION_3C1, "brake_system", "Brake System", ActivityType.INSPECTION, IntervalType.HYBRID, 3_000, 365, VIXION_REFERENCE),
        template(MotorcycleModelIds.YAMAHA_VIXION_3C1, "brake_fluid", "Brake Fluid", ActivityType.REPLACEMENT, IntervalType.TIME, null, 730, VIXION_REFERENCE),
        template(MotorcycleModelIds.YAMAHA_VIXION_3C1, "brake_hoses", "Brake Hoses", ActivityType.REPLACEMENT, IntervalType.TIME, null, 1_460, VIXION_REFERENCE),
        template(MotorcycleModelIds.YAMAHA_VIXION_3C1, "coolant", "Coolant", ActivityType.REPLACEMENT, IntervalType.TIME, null, 1_095, VIXION_REFERENCE),
        template(MotorcycleModelIds.YAMAHA_VIXION_3C1, "steering_swingarm_bearings", "Steering & Swingarm Bearings", ActivityType.INSPECTION, IntervalType.DISTANCE, 24_000, null, VIXION_REFERENCE),
        template(
            MotorcycleModelIds.YAMAHA_VIXION_3C1,
            "tires",
            TIRES_COMPONENT_NAME,
            ActivityType.REPLACEMENT,
            IntervalType.HYBRID,
            TireCompoundScheduleDefaults.intervalForModel(MotorcycleModelIds.YAMAHA_VIXION_3C1)
                ?: TireCompoundScheduleDefaults.DEFAULT_INTERVAL_KM,
            TireCompoundScheduleDefaults.DEFAULT_AGE_INTERVAL_DAYS,
            VIXION_TIRES_REFERENCE,
            ScheduleSource.CUSTOM,
            "Distance is measured from each tire's installation odometer; age is measured from its DOT week and year."
        ),
        template(
            MotorcycleModelIds.YAMAHA_VIXION_3C1,
            "tire_pressure",
            TIRE_PRESSURE_COMPONENT_NAME,
            ActivityType.INSPECTION,
            IntervalType.DISTANCE,
            1_000,
            null,
            TIRE_PRESSURE_REFERENCE,
            ScheduleSource.CUSTOM
        ),
        template(
            MotorcycleModelIds.HONDA_GENIO_110,
            "engine_oil",
            "Engine Oil",
            ActivityType.REPLACEMENT,
            IntervalType.HYBRID,
            GENIO_ENGINE_OIL_INTERVAL_KM,
            GENIO_ENGINE_OIL_INTERVAL_DAYS,
            GENIO_REFERENCE,
            specificationText = "0.65 L for routine replacement; 0.8 L after engine disassembly; SAE 10W-30; JASO T 903 MB; API SJ or higher."
        ),
        template(
            MotorcycleModelIds.HONDA_GENIO_110,
            "oil_strainer",
            "Oil Strainer",
            ActivityType.INSPECTION,
            IntervalType.DISTANCE,
            12_000,
            null,
            GENIO_REFERENCE,
            specificationText = "Clean every 12,000 km."
        ),
        template(
            MotorcycleModelIds.HONDA_GENIO_110,
            "final_drive_oil",
            "Final Drive Oil",
            ActivityType.REPLACEMENT,
            IntervalType.HYBRID,
            8_000,
            730,
            GENIO_REFERENCE,
            specificationText = "0.07 L for routine replacement; 0.09 L after disassembly; replace every 8,000 km or 2 years."
        ),
        template(
            MotorcycleModelIds.HONDA_GENIO_110,
            "brake_fluid",
            "Brake Fluid",
            ActivityType.REPLACEMENT,
            IntervalType.TIME,
            null,
            730,
            GENIO_REFERENCE,
            specificationText = "Replace every 2 years."
        ),
        template(
            MotorcycleModelIds.HONDA_GENIO_110,
            "drive_belt_inspection",
            "Drive Belt Inspection",
            ActivityType.INSPECTION,
            IntervalType.DISTANCE,
            8_000,
            null,
            GENIO_REFERENCE,
            specificationText = "Inspect at 8,000 and 16,000 km; replace at 24,000 km; inspect at 32,000 and 40,000 km; replace at 48,000 km."
        ),
        template(
            MotorcycleModelIds.HONDA_GENIO_110,
            "drive_belt_replacement",
            "Drive Belt",
            ActivityType.REPLACEMENT,
            IntervalType.DISTANCE,
            24_000,
            null,
            GENIO_REFERENCE,
            specificationText = "Inspect at 8,000 and 16,000 km; replace at 24,000 km; inspect at 32,000 and 40,000 km; replace at 48,000 km."
        ),
        template(
            MotorcycleModelIds.HONDA_GENIO_110,
            "air_filter",
            "Air Filter",
            ActivityType.REPLACEMENT,
            IntervalType.DISTANCE,
            16_000,
            null,
            GENIO_REFERENCE,
            specificationText = "Replace every 16,000 km; service more often in wet or dusty conditions."
        ),
        template(
            MotorcycleModelIds.HONDA_GENIO_110,
            "spark_plug_inspection",
            "Spark Plug Inspection",
            ActivityType.INSPECTION,
            IntervalType.DISTANCE,
            4_000,
            null,
            GENIO_REFERENCE,
            specificationText = "NGK MR9C-9N; spark plug gap 0.8-0.9 mm; replace every 8,000 km."
        ),
        template(
            MotorcycleModelIds.HONDA_GENIO_110,
            "spark_plug",
            "Spark Plug",
            ActivityType.REPLACEMENT,
            IntervalType.DISTANCE,
            8_000,
            null,
            GENIO_REFERENCE,
            specificationText = "NGK MR9C-9N; spark plug gap 0.8-0.9 mm."
        ),
        template(
            MotorcycleModelIds.HONDA_GENIO_110,
            "roller_weight",
            "Roller Weight",
            ActivityType.INSPECTION,
            IntervalType.HYBRID,
            25_000,
            730,
            GenioScheduleRuleDefaults.GENIO_ROLLER_SOURCE_REFERENCE,
            ScheduleSource.CUSTOM
        ),
        template(
            MotorcycleModelIds.HONDA_GENIO_110,
            "tires",
            TIRES_COMPONENT_NAME,
            ActivityType.REPLACEMENT,
            IntervalType.HYBRID,
            TireCompoundScheduleDefaults.intervalForModel(MotorcycleModelIds.HONDA_GENIO_110)
                ?: TireCompoundScheduleDefaults.DEFAULT_INTERVAL_KM,
            TireCompoundScheduleDefaults.DEFAULT_AGE_INTERVAL_DAYS,
            GenioScheduleRuleDefaults.GENIO_TIRES_SOURCE_REFERENCE,
            ScheduleSource.CUSTOM,
            GENIO_TIRE_SPECIFICATION
        ),
        template(
            MotorcycleModelIds.HONDA_GENIO_110,
            "tire_pressure",
            TIRE_PRESSURE_COMPONENT_NAME,
            ActivityType.INSPECTION,
            IntervalType.DISTANCE,
            1_000,
            null,
            TIRE_PRESSURE_REFERENCE,
            ScheduleSource.CUSTOM
        )
    )

    val tirePressures = listOf(
        pressure("vixion_0_90", MotorcycleModelIds.YAMAHA_VIXION_3C1, 0, 90, false, 175, 200, VIXION_TIRE_PRESSURE_REFERENCE),
        pressure("vixion_90_110", MotorcycleModelIds.YAMAHA_VIXION_3C1, 90, 110, false, 200, 225, VIXION_TIRE_PRESSURE_REFERENCE),
        pressure("genio_all_loads", MotorcycleModelIds.HONDA_GENIO_110, null, null, true, 200, 225, "$GENIO_REFERENCE, p.105")
    )

    private val garageSecondaryComponentKeys = mapOf(
        MotorcycleModelIds.YAMAHA_VIXION_3C1 to "oil_filter_element",
        MotorcycleModelIds.HONDA_GENIO_110 to "final_drive_oil"
    )

    fun garageSecondaryComponentTemplate(modelId: String): MaintenanceComponentTemplateEntity? {
        val componentKey = garageSecondaryComponentKeys[modelId] ?: return null
        return templates.firstOrNull {
            it.modelId == modelId && it.componentKey == componentKey
        }
    }

    val oilCompatibility = buildList {
        OilProductCatalog.products
            .filter { it.category == OilCategory.ENGINE && it.wetClutchCompatible }
            .forEach { product ->
                add(
                    MotorcycleModelOilCompatibilityEntity(
                        modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1,
                        oilProductId = product.id,
                        category = OilCategory.ENGINE,
                        isVerified = true,
                        verificationNote = "JASO MA/MA2 compatible for wet clutch per product catalog."
                    )
                )
            }
        add(
            MotorcycleModelOilCompatibilityEntity(
                modelId = MotorcycleModelIds.HONDA_GENIO_110,
                oilProductId = "castrol_power1_matic_10w30",
                category = OilCategory.ENGINE,
                isVerified = false,
                verificationNote = "SAE matches model specification; confirm JASO/API from the product label."
            )
        )
        add(
            MotorcycleModelOilCompatibilityEntity(
                modelId = MotorcycleModelIds.HONDA_GENIO_110,
                oilProductId = "ahm_mpx2_10w30",
                category = OilCategory.ENGINE,
                isVerified = false,
                verificationNote = "SAE matches model specification; confirm JASO/API from the product label."
            )
        )
        add(
            MotorcycleModelOilCompatibilityEntity(
                modelId = MotorcycleModelIds.HONDA_GENIO_110,
                oilProductId = "castrol_scooter_gear_oil",
                category = OilCategory.FINAL_DRIVE,
                isVerified = false,
                verificationNote = "Owner-selected product; grade and compatibility have not been verified."
            )
        )
    }

    private fun template(
        modelId: String,
        key: String,
        name: String,
        activity: ActivityType,
        intervalType: IntervalType,
        km: Int?,
        days: Int?,
        reference: String,
        source: ScheduleSource = ScheduleSource.MANUFACTURER,
        specificationText: String? = null
    ) = MaintenanceComponentTemplateEntity(
        modelId = modelId,
        componentKey = key,
        componentName = name,
        activityType = activity,
        intervalType = intervalType,
        intervalKm = km,
        intervalDays = days,
        source = source,
        sourceReference = reference,
        specificationText = specificationText
    )

    private fun pressure(
        id: String,
        modelId: String,
        minKg: Int?,
        maxKg: Int?,
        sameForSoloAndPassenger: Boolean,
        frontKpa: Int,
        rearKpa: Int,
        reference: String
    ) = MotorcycleModelTirePressureEntity(
        id = id,
        modelId = modelId,
        loadMinKg = minKg,
        loadMaxKg = maxKg,
        sameForSoloAndPassenger = sameForSoloAndPassenger,
        frontPressureKpa = frontKpa,
        rearPressureKpa = rearKpa,
        source = ScheduleSource.MANUFACTURER,
        sourceReference = reference
    )
}

object M8SeedCatalog {
    const val GENIO_SEED_NAME = "Genio Hitam Coklat (C1M02N41L1)"

    fun initialGenioInput(): NewMotorcycleInput {
        val model = MotorcycleModelCatalog.models.single {
            it.id == MotorcycleModelIds.HONDA_GENIO_110
        }
        return NewMotorcycleInput(
            name = GENIO_SEED_NAME,
            brand = model.manufacturer,
            model = model.modelName,
            year = 2022,
            variant = "C1M02N41L1 AT",
            isVariantConfirmed = true,
            initialOdometerKm = 0,
            hasUnknownServiceHistory = true,
            notes = "110 cc; warna hitam coklat; tahun registrasi 2025 (catatan); Odometer belum diisi.",
            registrationNumber = "B 5124 TKV",
            registrationExpiryDate = "2027-06-13",
            plateExpiryDate = "2027-06-30",
            annualTaxIdr = 263_000L,
            frontTireBrand = "Federal",
            frontTireSize = model.frontTireSize,
            frontTireDotCode = TireDotCode(week = 17, year = 2022),
            rearTireBrand = "Federal",
            rearTireSize = model.rearTireSize,
            rearTireDotCode = TireDotCode(week = 16, year = 2022),
            selectedOilProductId = "castrol_power1_matic_10w30",
            selectedFinalDriveOilProductId = "castrol_scooter_gear_oil",
            modelId = model.id
        )
    }

    fun initialVixion(nowEpochMillis: Long) = MotorcycleEntity(
        name = "Vixion Merah (3C1)",
        brand = "Yamaha",
        model = "3C1 V-IXION 150",
        modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1,
        year = 2010,
        variant = "3C1",
        isVariantConfirmed = true,
        currentOdometerKm = 100_000,
        hasUnknownServiceHistory = true,
        notes = "Merah; STNK dan buku petunjuk pemilik 3C1-F8199-B3 terkonfirmasi.",
        registrationNumber = "B 3515 TDL",
        registrationExpiryDate = "2027-08-02",
        annualTaxIdr = 233_000L,
        frontTireBrand = "Pirelli Diablo Rosso Sport",
        frontTireSize = "90/80-17 46S",
        rearTireBrand = "Pirelli Diablo Rosso Sport",
        rearTireSize = "130/70-17 62S",
        createdAtEpochMillis = nowEpochMillis,
        updatedAtEpochMillis = nowEpochMillis,
        personalOilTargetKm = requireNotNull(MotorcycleModelCatalog.models
            .first { it.id == MotorcycleModelIds.YAMAHA_VIXION_3C1 }
            .defaultPersonalOilTargetKm)
    )

    fun modelRules(motorcycleId: Long, modelId: String): List<MaintenanceRuleEntity> =
        MotorcycleModelCatalog.templates
            .filter { it.modelId == modelId }
            .map { template ->
                MaintenanceRuleEntity(
                    motorcycleId = motorcycleId,
                    componentName = template.componentName,
                    activityType = template.activityType,
                    intervalType = template.intervalType,
                    intervalKm = template.intervalKm,
                    intervalDays = template.intervalDays,
                    source = template.source,
                    sourceReference = template.sourceReference,
                    baselineOdometerKm = null,
                    baselineDateEpochMillis = null
                )
            }

    fun manufacturerRules(motorcycleId: Long): List<MaintenanceRuleEntity> =
        modelRules(motorcycleId, MotorcycleModelIds.YAMAHA_VIXION_3C1)
            .filter { it.source == ScheduleSource.MANUFACTURER }
}

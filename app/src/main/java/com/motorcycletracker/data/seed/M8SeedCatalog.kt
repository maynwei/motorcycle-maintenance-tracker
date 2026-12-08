package com.motorcycletracker.data.seed

import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource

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
        oil("total_hiperf_700", "TotalEnergies", "Hi-Perf 4T 700", "20W-40", "Semi-Synthetic", "SN", "MA2", "1L", "oil_total_hiperf_4t_700_20w40")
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
        imageResourceName: String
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
        wetClutchCompatible = true,
        oilMaxKm = if (baseOil.startsWith("Full Synthetic")) 3_000 else 2_500
    )
}

object M8SeedCatalog {
    const val VIXION_MODEL = "3C1 V-IXION 150"
    const val VIXION_NAME = "Vixion Merah (3C1)"
    const val MANUAL_REFERENCE =
        "Yamaha V-IXION Owner Manual 3C1-F8199-B3 (p.6-2..6-4, 8-1..8-3)"

    fun initialVixion(nowEpochMillis: Long) = MotorcycleEntity(
        name = VIXION_NAME,
        brand = "Yamaha",
        model = VIXION_MODEL,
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
        frontTireSize = "90/80-17",
        rearTireBrand = "Pirelli Diablo Rosso Sport",
        rearTireSize = "130/70-17",
        createdAtEpochMillis = nowEpochMillis,
        updatedAtEpochMillis = nowEpochMillis
    )

    fun manufacturerRules(motorcycleId: Long): List<MaintenanceRuleEntity> {
        fun rule(
            component: String,
            activity: ActivityType,
            type: IntervalType,
            km: Int? = null,
            days: Int? = null
        ) = MaintenanceRuleEntity(
            motorcycleId = motorcycleId,
            componentName = component,
            activityType = activity,
            intervalType = type,
            intervalKm = km,
            intervalDays = days,
            source = ScheduleSource.MANUFACTURER,
            sourceReference = MANUAL_REFERENCE,
            baselineOdometerKm = null,
            baselineDateEpochMillis = null
        )

        return listOf(
            rule("Engine Oil", ActivityType.REPLACEMENT, IntervalType.HYBRID, 3_000, 365),
            rule("Oil Filter Cleaning", ActivityType.INSPECTION, IntervalType.DISTANCE, 3_000),
            rule("Oil Filter Element", ActivityType.REPLACEMENT, IntervalType.DISTANCE, 10_000),
            rule("Spark Plug", ActivityType.REPLACEMENT, IntervalType.DISTANCE, 6_000),
            rule("Air Filter", ActivityType.REPLACEMENT, IntervalType.DISTANCE, 10_000),
            rule("Drive Chain", ActivityType.INSPECTION, IntervalType.DISTANCE, 500),
            rule("Valve Clearance", ActivityType.INSPECTION, IntervalType.DISTANCE, 10_000),
            rule("Throttle Body & Injector", ActivityType.INSPECTION, IntervalType.HYBRID, 3_000, 365),
            rule("Brake System", ActivityType.INSPECTION, IntervalType.HYBRID, 3_000, 365),
            rule("Brake Fluid", ActivityType.REPLACEMENT, IntervalType.TIME, days = 730),
            rule("Brake Hoses", ActivityType.REPLACEMENT, IntervalType.TIME, days = 1_460),
            rule("Coolant", ActivityType.REPLACEMENT, IntervalType.TIME, days = 1_095),
            rule("Steering & Swingarm Bearings", ActivityType.INSPECTION, IntervalType.DISTANCE, 24_000),
            rule("Tires & Tire Pressure", ActivityType.INSPECTION, IntervalType.HYBRID, 3_000, 365)
        )
    }
}

package com.motorcycletracker.data.repository

import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.MotorcycleTireDao
import com.motorcycletracker.data.local.dao.TireCatalogDao
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.model.TIRE_PRESSURE_COMPONENT_NAME
import com.motorcycletracker.domain.tire.TireDotCode
import com.motorcycletracker.domain.tire.TireDotCodeParser
import com.motorcycletracker.data.seed.TireCatalog
import com.motorcycletracker.data.seed.TireCatalogProduct
import com.motorcycletracker.data.seed.TireCompound
import com.motorcycletracker.data.seed.TireCompoundScheduleDefaults
import com.motorcycletracker.data.seed.tireCatalogProductsForModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.Flow

data class TireInstallationInput(
    val position: TirePosition,
    val brand: String,
    val model: String,
    val tireSize: String?,
    val dotCode: TireDotCode
)

sealed interface TireRecordOutcome {
    data class Recorded(val recordId: Long) : TireRecordOutcome
    data object MotorcycleNotFound : TireRecordOutcome
}

interface TireRepository {
    fun observeTires(motorcycleId: Long): Flow<List<MotorcycleTireEntity>>
    fun observeAllTires(): Flow<List<MotorcycleTireEntity>>
    fun observeCompatibleCatalog(modelId: String?): Flow<List<TireCatalogProduct>> =
        flowOf(emptyList())
    suspend fun recordTireChange(
        motorcycleId: Long,
        installations: List<TireInstallationInput>,
        odometerKm: Int,
        performedAtEpochMillis: Long
    ): TireRecordOutcome
    suspend fun recordTirePressure(
        motorcycleId: Long,
        frontPressurePsi: Double,
        rearPressurePsi: Double,
        odometerKm: Int,
        performedAtEpochMillis: Long
    ): TireRecordOutcome
    suspend fun updateDotCode(
        motorcycleId: Long,
        position: TirePosition,
        dotCode: TireDotCode?,
        updatedAtEpochMillis: Long
    ): Boolean
    suspend fun correctInstalledTire(
        motorcycleId: Long,
        position: TirePosition,
        brand: String,
        model: String,
        tireSize: String?,
        updatedAtEpochMillis: Long
    ): Boolean
}

class LocalTireRepository(
    private val motorcycleDao: MotorcycleDao,
    private val motorcycleTireDao: MotorcycleTireDao,
    private val maintenanceDao: MaintenanceDao,
    private val transactionRunner: TransactionRunner,
    private val tireCatalogDao: TireCatalogDao? = null
) : TireRepository {
    override fun observeTires(motorcycleId: Long): Flow<List<MotorcycleTireEntity>> =
        motorcycleTireDao.observeForMotorcycle(motorcycleId)

    override fun observeAllTires(): Flow<List<MotorcycleTireEntity>> =
        motorcycleTireDao.observeAll()

    override fun observeCompatibleCatalog(
        modelId: String?
    ): Flow<List<TireCatalogProduct>> {
        val dao = tireCatalogDao ?: return flowOf(emptyList())
        return combine(
            dao.observeAllProducts(),
            dao.observeAllFitments(),
            dao.observeAllCompatibility()
        ) { products, fitments, compatibility ->
            tireCatalogProductsForModel(products, fitments, compatibility, modelId)
        }
    }

    override suspend fun recordTireChange(
        motorcycleId: Long,
        installations: List<TireInstallationInput>,
        odometerKm: Int,
        performedAtEpochMillis: Long
    ): TireRecordOutcome {
        require(installations.isNotEmpty())
        require(installations.map { it.position }.distinct().size == installations.size)
        require(odometerKm >= 0)
        require(installations.all {
            it.brand.isNotBlank() && it.model.isNotBlank() &&
                TireDotCodeParser.parse("${it.dotCode.week}/${it.dotCode.year}") != null
        })

        return transactionRunner.runInTransaction {
            val bike = motorcycleDao.getById(motorcycleId)
                ?: return@runInTransaction TireRecordOutcome.MotorcycleNotFound
            val priorTires = motorcycleTireDao.getForMotorcycle(motorcycleId)
                .associateBy { it.position }
            val changedTires = installations.map { installation ->
                MotorcycleTireEntity(
                    id = priorTires[installation.position]?.id ?: 0L,
                    motorcycleId = motorcycleId,
                    position = installation.position,
                    brand = installation.brand.trim(),
                    model = installation.model.trim(),
                    tireSize = installation.tireSize?.trim()?.ifEmpty { null },
                    dotWeek = installation.dotCode.week,
                    dotYear = installation.dotCode.year,
                    installedAtOdometerKm = odometerKm,
                    installedAtEpochMillis = performedAtEpochMillis
                )
            }
            val rules = maintenanceDao.getRulesForMotorcycle(motorcycleId)
            val tireRule = rules.firstOrNull {
                it.isActive &&
                    it.activityType == ActivityType.REPLACEMENT &&
                    it.componentName.equals(TIRES_COMPONENT_NAME, ignoreCase = true)
            }
            val notes = changedTires.joinToString("; ") { tire ->
                "${tire.position.displayName()}: ${tire.brand} ${tire.model}" +
                    (tire.tireSize?.let { ", $it" } ?: "") +
                    ", DOT ${tire.dotWeek}/${tire.dotYear}"
            }
            val recordId = maintenanceDao.insertRecord(
                MaintenanceRecordEntity(
                    motorcycleId = motorcycleId,
                    ruleId = tireRule?.id,
                    componentName = TIRES_COMPONENT_NAME,
                    activityType = ActivityType.REPLACEMENT,
                    performedAtEpochMillis = performedAtEpochMillis,
                    odometerKm = odometerKm,
                    notes = notes
                )
            )
            motorcycleTireDao.insertAll(changedTires)
            tireRule?.let { rule ->
                val compoundIntervalKm = compoundIntervalForInstalledTires(
                    modelId = bike.modelId,
                    priorTires = priorTires,
                    changedTires = changedTires
                )
                val compoundUpdate = TireCompoundScheduleDefaults.updateIfStillDefault(
                    rule = rule,
                    previousDefaultKm = rule.intervalKm,
                    newDefaultKm = compoundIntervalKm
                )
                if (compoundUpdate == null) {
                    maintenanceDao.updateRuleBaseline(rule.id, odometerKm, performedAtEpochMillis)
                } else {
                    maintenanceDao.updateRule(
                        compoundUpdate.copy(
                            baselineOdometerKm = odometerKm,
                            baselineDateEpochMillis = performedAtEpochMillis
                        )
                    )
                }
            }
            val frontTire = changedTires.firstOrNull { it.position == TirePosition.FRONT }
                ?: priorTires[TirePosition.FRONT]
            val rearTire = changedTires.firstOrNull { it.position == TirePosition.REAR }
                ?: priorTires[TirePosition.REAR]
            motorcycleDao.update(
                bike.copy(
                    currentOdometerKm = maxOf(bike.currentOdometerKm, odometerKm),
                    frontTireBrand = frontTire?.brand ?: bike.frontTireBrand,
                    frontTireSize = frontTire?.tireSize ?: bike.frontTireSize,
                    frontTireProductionYear = frontTire?.dotYear ?: bike.frontTireProductionYear,
                    rearTireBrand = rearTire?.brand ?: bike.rearTireBrand,
                    rearTireSize = rearTire?.tireSize ?: bike.rearTireSize,
                    rearTireProductionYear = rearTire?.dotYear ?: bike.rearTireProductionYear,
                    updatedAtEpochMillis = maxOf(bike.updatedAtEpochMillis, performedAtEpochMillis)
                )
            )
            TireRecordOutcome.Recorded(recordId)
        }
    }

    override suspend fun recordTirePressure(
        motorcycleId: Long,
        frontPressurePsi: Double,
        rearPressurePsi: Double,
        odometerKm: Int,
        performedAtEpochMillis: Long
    ): TireRecordOutcome {
        require(frontPressurePsi in 1.0..100.0)
        require(rearPressurePsi in 1.0..100.0)
        require(odometerKm >= 0)

        return transactionRunner.runInTransaction {
            val bike = motorcycleDao.getById(motorcycleId)
                ?: return@runInTransaction TireRecordOutcome.MotorcycleNotFound
            val pressureRule = maintenanceDao.getRulesForMotorcycle(motorcycleId).firstOrNull {
                it.isActive &&
                    it.activityType == ActivityType.INSPECTION &&
                    it.componentName.equals(TIRE_PRESSURE_COMPONENT_NAME, ignoreCase = true)
            }
            val recordId = maintenanceDao.insertRecord(
                MaintenanceRecordEntity(
                    motorcycleId = motorcycleId,
                    ruleId = pressureRule?.id,
                    componentName = TIRE_PRESSURE_COMPONENT_NAME,
                    activityType = ActivityType.INSPECTION,
                    performedAtEpochMillis = performedAtEpochMillis,
                    odometerKm = odometerKm,
                    inspectionOutcome = InspectionOutcome.GOOD,
                    notes = "Front: ${frontPressurePsi.formatPsi()} psi; Rear: ${rearPressurePsi.formatPsi()} psi"
                )
            )
            pressureRule?.let {
                maintenanceDao.updateRuleBaseline(it.id, odometerKm, performedAtEpochMillis)
            }
            if (odometerKm > bike.currentOdometerKm) {
                motorcycleDao.updateCurrentOdometer(
                    id = motorcycleId,
                    newOdometerKm = odometerKm,
                    updatedAtEpochMillis = performedAtEpochMillis
                )
            }
            TireRecordOutcome.Recorded(recordId)
        }
    }

    override suspend fun updateDotCode(
        motorcycleId: Long,
        position: TirePosition,
        dotCode: TireDotCode?,
        updatedAtEpochMillis: Long
    ): Boolean {
        require(dotCode == null || TireDotCodeParser.parse("${dotCode.week}/${dotCode.year}") != null) {
            "DOT code is invalid"
        }
        return transactionRunner.runInTransaction {
            val bike = motorcycleDao.getById(motorcycleId) ?: return@runInTransaction false
            val existing = motorcycleTireDao.getForMotorcycle(motorcycleId)
                .firstOrNull { it.position == position }
            val tire = existing ?: MotorcycleTireEntity(
                motorcycleId = motorcycleId,
                position = position,
                brand = if (position == TirePosition.FRONT) bike.frontTireBrand else bike.rearTireBrand,
                model = null,
                tireSize = if (position == TirePosition.FRONT) bike.frontTireSize else bike.rearTireSize,
                dotWeek = null,
                dotYear = if (position == TirePosition.FRONT) {
                    bike.frontTireProductionYear
                } else {
                    bike.rearTireProductionYear
                },
                installedAtOdometerKm = null,
                installedAtEpochMillis = null
            )
            val updatedTire = tire.copy(dotWeek = dotCode?.week, dotYear = dotCode?.year)
            motorcycleTireDao.insertAll(listOf(updatedTire))
            motorcycleDao.update(
                bike.copy(
                    frontTireProductionYear = if (position == TirePosition.FRONT) dotCode?.year
                        else bike.frontTireProductionYear,
                    rearTireProductionYear = if (position == TirePosition.REAR) dotCode?.year
                        else bike.rearTireProductionYear,
                    updatedAtEpochMillis = updatedAtEpochMillis
                )
            )
            true
        }
    }

    override suspend fun correctInstalledTire(
        motorcycleId: Long,
        position: TirePosition,
        brand: String,
        model: String,
        tireSize: String?,
        updatedAtEpochMillis: Long
    ): Boolean {
        require(brand.isNotBlank()) { "Tire brand must not be blank" }
        require(model.isNotBlank()) { "Tire model must not be blank" }

        return transactionRunner.runInTransaction {
            val bike = motorcycleDao.getById(motorcycleId)
                ?: return@runInTransaction false
            val existing = motorcycleTireDao.getForMotorcycle(motorcycleId)
                .singleOrNull { it.position == position }
            val recordedSize = existing?.tireSize?.takeIf { it.isNotBlank() }
                ?: if (position == TirePosition.FRONT) bike.frontTireSize else bike.rearTireSize
            val resolvedSize = recordedSize?.trim()?.takeIf(String::isNotEmpty)
                ?: tireSize?.trim()?.takeIf(String::isNotEmpty)
            val correctedTire = existing?.copy(
                brand = brand.trim(),
                model = model.trim(),
                tireSize = resolvedSize
            ) ?: MotorcycleTireEntity(
                motorcycleId = motorcycleId,
                position = position,
                brand = brand.trim(),
                model = model.trim(),
                tireSize = resolvedSize,
                dotWeek = null,
                dotYear = if (position == TirePosition.FRONT) {
                    bike.frontTireProductionYear
                } else {
                    bike.rearTireProductionYear
                },
                installedAtOdometerKm = null,
                installedAtEpochMillis = null
            )
            motorcycleTireDao.insertAll(listOf(correctedTire))
            motorcycleDao.update(
                bike.copy(
                    frontTireBrand = if (position == TirePosition.FRONT) {
                        correctedTire.brand
                    } else {
                        bike.frontTireBrand
                    },
                    frontTireSize = if (position == TirePosition.FRONT) {
                        correctedTire.tireSize
                    } else {
                        bike.frontTireSize
                    },
                    rearTireBrand = if (position == TirePosition.REAR) {
                        correctedTire.brand
                    } else {
                        bike.rearTireBrand
                    },
                    rearTireSize = if (position == TirePosition.REAR) {
                        correctedTire.tireSize
                    } else {
                        bike.rearTireSize
                    },
                    updatedAtEpochMillis = updatedAtEpochMillis
                )
            )
            true
        }
    }

    private fun TirePosition.displayName(): String = when (this) {
        TirePosition.FRONT -> "Front"
        TirePosition.REAR -> "Rear"
    }

    private fun compoundIntervalForInstalledTires(
        modelId: String?,
        priorTires: Map<TirePosition, MotorcycleTireEntity>,
        changedTires: List<MotorcycleTireEntity>
    ): Int? {
        val catalog = TireCatalog.forModel(modelId)
        if (catalog.isEmpty()) return null
        val changedByPosition = changedTires.associateBy { it.position }
        val compounds = TirePosition.entries.map { position ->
            val tire = changedByPosition[position] ?: priorTires[position]
            if (tire == null) {
                catalog.singleOrNull()?.compound ?: TireCompound.UNKNOWN
            } else {
                val fullName = "${tire.brand.orEmpty()} ${tire.model.orEmpty()}"
                catalog.firstOrNull { product ->
                    fullName.contains(product.brand, ignoreCase = true) &&
                        fullName.contains(product.model, ignoreCase = true)
                }?.compound ?: TireCompound.UNKNOWN
            }
        }
        return TireCompoundScheduleDefaults.intervalForCompounds(compounds)
    }

    private fun Double.formatPsi(): String =
        if (this % 1.0 == 0.0) toInt().toString() else toString()
}

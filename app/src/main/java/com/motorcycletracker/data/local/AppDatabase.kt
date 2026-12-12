package com.motorcycletracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.LicenseDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.MotorcycleModelDao
import com.motorcycletracker.data.local.dao.MotorcycleTireDao
import com.motorcycletracker.data.local.dao.OdometerDao
import com.motorcycletracker.data.local.dao.OilProductDao
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceComponentTemplateEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.LicenseEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelTirePressureEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.local.entity.OilProductEntity

@Database(
    entities = [
        MotorcycleEntity::class,
        OdometerEntryEntity::class,
        MaintenanceRuleEntity::class,
        MaintenanceRecordEntity::class,
        ExpenseEntity::class,
        OilProductEntity::class,
        MotorcycleModelEntity::class,
        MaintenanceComponentTemplateEntity::class,
        MotorcycleTireEntity::class,
        MotorcycleModelTirePressureEntity::class,
        MotorcycleModelOilCompatibilityEntity::class,
        LicenseEntity::class
    ],
    version = 6,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun motorcycleDao(): MotorcycleDao
    abstract fun licenseDao(): LicenseDao
    abstract fun motorcycleModelDao(): MotorcycleModelDao
    abstract fun motorcycleTireDao(): MotorcycleTireDao
    abstract fun odometerDao(): OdometerDao
    abstract fun maintenanceDao(): MaintenanceDao
    abstract fun oilProductDao(): OilProductDao

    companion object {
        private const val DATABASE_NAME = "motorcycle_maintenance_tracker.db"

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            ).addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6
            ).build()

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE motorcycles ADD COLUMN registrationNumber TEXT")
                db.execSQL("ALTER TABLE motorcycles ADD COLUMN registrationExpiryDate TEXT")
                db.execSQL("ALTER TABLE motorcycles ADD COLUMN annualTaxIdr INTEGER")
                db.execSQL("ALTER TABLE motorcycles ADD COLUMN frontTireBrand TEXT")
                db.execSQL("ALTER TABLE motorcycles ADD COLUMN frontTireSize TEXT")
                db.execSQL("ALTER TABLE motorcycles ADD COLUMN frontTireProductionYear INTEGER")
                db.execSQL("ALTER TABLE motorcycles ADD COLUMN rearTireBrand TEXT")
                db.execSQL("ALTER TABLE motorcycles ADD COLUMN rearTireSize TEXT")
                db.execSQL("ALTER TABLE motorcycles ADD COLUMN rearTireProductionYear INTEGER")
                db.execSQL("ALTER TABLE motorcycles ADD COLUMN selectedOilProductId TEXT")
                db.execSQL(
                    "ALTER TABLE motorcycles ADD COLUMN personalOilTargetKm INTEGER NOT NULL DEFAULT 2000"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS oil_products (
                        id TEXT NOT NULL,
                        brand TEXT NOT NULL,
                        productName TEXT NOT NULL,
                        sae TEXT NOT NULL,
                        baseOil TEXT NOT NULL,
                        api TEXT NOT NULL,
                        jaso TEXT NOT NULL,
                        packaging TEXT NOT NULL,
                        imageResourceName TEXT NOT NULL,
                        wetClutchCompatible INTEGER NOT NULL,
                        oilMaxKm INTEGER,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE maintenance_records ADD COLUMN oilProductId TEXT")
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS motorcycle_models (
                        id TEXT NOT NULL,
                        manufacturer TEXT NOT NULL,
                        modelName TEXT NOT NULL,
                        modelCode TEXT,
                        vehicleType TEXT NOT NULL,
                        manufacturerEngineOilIntervalKm INTEGER,
                        manufacturerEngineOilIntervalDays INTEGER,
                        defaultPersonalOilTargetKm INTEGER,
                        engineOilChangeCapacityMl INTEGER,
                        engineOilCapacityWithFilterChangeMl INTEGER,
                        engineOilCapacityAfterDisassemblyMl INTEGER,
                        engineOilSae TEXT,
                        engineOilJaso TEXT,
                        engineOilApiMinimum TEXT,
                        finalDriveOilChangeIntervalKm INTEGER,
                        finalDriveOilChangeIntervalDays INTEGER,
                        finalDriveOilChangeCapacityMl INTEGER,
                        frontTireSize TEXT,
                        rearTireSize TEXT,
                        specificationReference TEXT,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS maintenance_component_templates (
                        modelId TEXT NOT NULL,
                        componentKey TEXT NOT NULL,
                        componentName TEXT NOT NULL,
                        activityType TEXT NOT NULL,
                        intervalType TEXT NOT NULL,
                        intervalKm INTEGER,
                        intervalDays INTEGER,
                        source TEXT NOT NULL,
                        sourceReference TEXT,
                        specificationText TEXT,
                        PRIMARY KEY(modelId, componentKey),
                        FOREIGN KEY(modelId) REFERENCES motorcycle_models(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS index_maintenance_component_templates_modelId
                    ON maintenance_component_templates(modelId)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS motorcycle_model_tire_pressures (
                        id TEXT NOT NULL,
                        modelId TEXT NOT NULL,
                        loadMinKg INTEGER,
                        loadMaxKg INTEGER,
                        sameForSoloAndPassenger INTEGER NOT NULL,
                        frontPressureKpa INTEGER NOT NULL,
                        rearPressureKpa INTEGER NOT NULL,
                        source TEXT NOT NULL,
                        sourceReference TEXT NOT NULL,
                        PRIMARY KEY(id),
                        FOREIGN KEY(modelId) REFERENCES motorcycle_models(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS index_motorcycle_model_tire_pressures_modelId
                    ON motorcycle_model_tire_pressures(modelId)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS motorcycle_tires (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        motorcycleId INTEGER NOT NULL,
                        position TEXT NOT NULL,
                        brand TEXT,
                        model TEXT,
                        tireSize TEXT,
                        dotWeek INTEGER,
                        dotYear INTEGER,
                        installedAtOdometerKm INTEGER,
                        installedAtEpochMillis INTEGER,
                        FOREIGN KEY(motorcycleId) REFERENCES motorcycles(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS index_motorcycle_tires_motorcycleId_position
                    ON motorcycle_tires(motorcycleId, position)
                    """.trimIndent()
                )
                db.execSQL(
                    "ALTER TABLE oil_products ADD COLUMN category TEXT NOT NULL DEFAULT 'ENGINE'"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS motorcycle_model_oil_compatibility (
                        modelId TEXT NOT NULL,
                        oilProductId TEXT NOT NULL,
                        category TEXT NOT NULL,
                        isVerified INTEGER NOT NULL,
                        verificationNote TEXT,
                        PRIMARY KEY(modelId, oilProductId, category),
                        FOREIGN KEY(modelId) REFERENCES motorcycle_models(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(oilProductId) REFERENCES oil_products(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS index_motorcycle_model_oil_compatibility_oilProductId
                    ON motorcycle_model_oil_compatibility(oilProductId)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS index_motorcycle_model_oil_compatibility_modelId
                    ON motorcycle_model_oil_compatibility(modelId)
                    """.trimIndent()
                )
                db.execSQL("ALTER TABLE motorcycles ADD COLUMN modelId TEXT")
                db.execSQL("ALTER TABLE motorcycles ADD COLUMN plateExpiryDate TEXT")
                db.execSQL(
                    """
                    INSERT INTO motorcycle_tires (
                        motorcycleId, position, brand, tireSize, dotYear
                    )
                    SELECT id, 'FRONT', frontTireBrand, frontTireSize, frontTireProductionYear
                    FROM motorcycles
                    WHERE frontTireBrand IS NOT NULL
                       OR frontTireSize IS NOT NULL
                       OR frontTireProductionYear IS NOT NULL
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO motorcycle_tires (
                        motorcycleId, position, brand, tireSize, dotYear
                    )
                    SELECT id, 'REAR', rearTireBrand, rearTireSize, rearTireProductionYear
                    FROM motorcycles
                    WHERE rearTireBrand IS NOT NULL
                       OR rearTireSize IS NOT NULL
                       OR rearTireProductionYear IS NOT NULL
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE motorcycles ADD COLUMN selectedFinalDriveOilProductId TEXT"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS licenses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        holderName TEXT NOT NULL,
                        licenseType TEXT NOT NULL,
                        expiryDate TEXT NOT NULL,
                        notes TEXT,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE maintenance_rules ADD COLUMN personalTargetKm INTEGER")
                db.execSQL("ALTER TABLE maintenance_rules ADD COLUMN personalTargetDays INTEGER")
                db.execSQL("ALTER TABLE maintenance_rules ADD COLUMN limitKm INTEGER")
                db.execSQL("ALTER TABLE maintenance_rules ADD COLUMN limitDays INTEGER")
                db.execSQL("ALTER TABLE maintenance_rules ADD COLUMN limitSource TEXT")
                db.execSQL("ALTER TABLE maintenance_rules ADD COLUMN limitReference TEXT")
            }
        }
    }
}

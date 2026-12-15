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
import com.motorcycletracker.data.local.dao.PersonalPreferencesDao
import com.motorcycletracker.data.local.dao.TireCatalogDao
import com.motorcycletracker.data.local.dao.CustomCatalogDao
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
import com.motorcycletracker.data.local.entity.MotorcyclePreferencesEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.local.entity.RulePreferencesEntity
import com.motorcycletracker.data.local.entity.TireFitmentEntity
import com.motorcycletracker.data.local.entity.TireProductEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelTireCompatibilityEntity
import com.motorcycletracker.data.local.entity.CustomOilProductEntity
import com.motorcycletracker.data.local.entity.CustomTireProductEntity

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
        LicenseEntity::class,
        TireProductEntity::class,
        TireFitmentEntity::class,
        MotorcycleModelTireCompatibilityEntity::class,
        MotorcyclePreferencesEntity::class,
        RulePreferencesEntity::class,
        CustomOilProductEntity::class,
        CustomTireProductEntity::class
    ],
    version = 10,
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
    abstract fun tireCatalogDao(): TireCatalogDao
    abstract fun personalPreferencesDao(): PersonalPreferencesDao
    abstract fun customCatalogDao(): CustomCatalogDao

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
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10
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

        val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tire_products (
                        id TEXT NOT NULL,
                        brand TEXT NOT NULL,
                        model TEXT NOT NULL,
                        imageResourceName TEXT NOT NULL,
                        descriptionResourceName TEXT NOT NULL,
                        fitmentNoteResourceName TEXT NOT NULL,
                        sourceReference TEXT NOT NULL,
                        confidence TEXT NOT NULL,
                        compound TEXT NOT NULL,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tire_fitments (
                        id TEXT NOT NULL,
                        tireProductId TEXT NOT NULL,
                        position TEXT NOT NULL,
                        sizeWithRating TEXT NOT NULL,
                        ratingSource TEXT NOT NULL,
                        noteResourceName TEXT,
                        PRIMARY KEY(id),
                        FOREIGN KEY(tireProductId) REFERENCES tire_products(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_tire_fitments_tireProductId " +
                        "ON tire_fitments(tireProductId)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS motorcycle_model_tire_compatibility (
                        modelId TEXT NOT NULL,
                        fitmentId TEXT NOT NULL,
                        isVerified INTEGER NOT NULL,
                        verificationNote TEXT,
                        PRIMARY KEY(modelId, fitmentId),
                        FOREIGN KEY(modelId) REFERENCES motorcycle_models(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(fitmentId) REFERENCES tire_fitments(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS " +
                        "index_motorcycle_model_tire_compatibility_fitmentId " +
                        "ON motorcycle_model_tire_compatibility(fitmentId)"
                )
                db.execSQL(
                    """
                    CREATE TABLE motorcycle_tires_new (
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
                        tireProductId TEXT,
                        FOREIGN KEY(motorcycleId) REFERENCES motorcycles(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(tireProductId) REFERENCES tire_products(id)
                            ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO motorcycle_tires_new (
                        id, motorcycleId, position, brand, model, tireSize,
                        dotWeek, dotYear, installedAtOdometerKm, installedAtEpochMillis
                    )
                    SELECT id, motorcycleId, position, brand, model, tireSize,
                           dotWeek, dotYear, installedAtOdometerKm, installedAtEpochMillis
                    FROM motorcycle_tires
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE motorcycle_tires")
                db.execSQL("ALTER TABLE motorcycle_tires_new RENAME TO motorcycle_tires")
                db.execSQL(
                    "CREATE UNIQUE INDEX index_motorcycle_tires_motorcycleId_position " +
                        "ON motorcycle_tires(motorcycleId, position)"
                )
                db.execSQL(
                    "CREATE INDEX index_motorcycle_tires_tireProductId " +
                        "ON motorcycle_tires(tireProductId)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS motorcycle_preferences (
                        motorcycleId INTEGER NOT NULL,
                        preferredOilProductId TEXT,
                        preferredFinalDriveOilProductId TEXT,
                        personalOilTargetKm INTEGER,
                        PRIMARY KEY(motorcycleId),
                        FOREIGN KEY(motorcycleId) REFERENCES motorcycles(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO motorcycle_preferences (
                        motorcycleId, preferredOilProductId,
                        preferredFinalDriveOilProductId, personalOilTargetKm
                    )
                    SELECT id, selectedOilProductId, selectedFinalDriveOilProductId,
                           personalOilTargetKm
                    FROM motorcycles
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS rule_preferences (
                        ruleId INTEGER NOT NULL,
                        personalTargetKm INTEGER,
                        personalTargetDays INTEGER,
                        personalLimitKm INTEGER,
                        personalLimitDays INTEGER,
                        personalLimitSource TEXT,
                        personalLimitReference TEXT,
                        PRIMARY KEY(ruleId),
                        FOREIGN KEY(ruleId) REFERENCES maintenance_rules(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_rule_preferences_ruleId " +
                        "ON rule_preferences(ruleId)"
                )
                db.execSQL(
                    """
                    INSERT INTO rule_preferences (
                        ruleId, personalTargetKm, personalTargetDays, personalLimitKm,
                        personalLimitDays, personalLimitSource, personalLimitReference
                    )
                    SELECT id, personalTargetKm, personalTargetDays, limitKm, limitDays,
                           limitSource, limitReference
                    FROM maintenance_rules
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS sync_motorcycle_preferences_after_insert
                    AFTER INSERT ON motorcycles
                    BEGIN
                        INSERT OR REPLACE INTO motorcycle_preferences (
                            motorcycleId, preferredOilProductId,
                            preferredFinalDriveOilProductId, personalOilTargetKm
                        ) VALUES (
                            NEW.id, NEW.selectedOilProductId,
                            NEW.selectedFinalDriveOilProductId, NEW.personalOilTargetKm
                        );
                    END
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS sync_motorcycle_preferences_after_update
                    AFTER UPDATE OF selectedOilProductId, selectedFinalDriveOilProductId,
                        personalOilTargetKm ON motorcycles
                    BEGIN
                        INSERT OR REPLACE INTO motorcycle_preferences (
                            motorcycleId, preferredOilProductId,
                            preferredFinalDriveOilProductId, personalOilTargetKm
                        ) VALUES (
                            NEW.id, NEW.selectedOilProductId,
                            NEW.selectedFinalDriveOilProductId, NEW.personalOilTargetKm
                        );
                    END
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS sync_rule_preferences_after_insert
                    AFTER INSERT ON maintenance_rules
                    BEGIN
                        INSERT OR REPLACE INTO rule_preferences (
                            ruleId, personalTargetKm, personalTargetDays, personalLimitKm,
                            personalLimitDays, personalLimitSource, personalLimitReference
                        ) VALUES (
                            NEW.id, NEW.personalTargetKm, NEW.personalTargetDays, NEW.limitKm,
                            NEW.limitDays, NEW.limitSource, NEW.limitReference
                        );
                    END
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS sync_rule_preferences_after_update
                    AFTER UPDATE OF personalTargetKm, personalTargetDays, limitKm, limitDays,
                        limitSource, limitReference ON maintenance_rules
                    BEGIN
                        INSERT OR REPLACE INTO rule_preferences (
                            ruleId, personalTargetKm, personalTargetDays, personalLimitKm,
                            personalLimitDays, personalLimitSource, personalLimitReference
                        ) VALUES (
                            NEW.id, NEW.personalTargetKm, NEW.personalTargetDays, NEW.limitKm,
                            NEW.limitDays, NEW.limitSource, NEW.limitReference
                        );
                    END
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_7_8: Migration = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    INSERT INTO motorcycle_tires (
                        motorcycleId, position, brand, model, tireSize, dotWeek, dotYear,
                        installedAtOdometerKm, installedAtEpochMillis, tireProductId
                    )
                    SELECT bike.id, 'FRONT', bike.frontTireBrand, NULL, bike.frontTireSize,
                        NULL, bike.frontTireProductionYear, NULL, NULL, NULL
                    FROM motorcycles AS bike
                    WHERE (bike.frontTireBrand IS NOT NULL OR bike.frontTireSize IS NOT NULL
                        OR bike.frontTireProductionYear IS NOT NULL)
                      AND NOT EXISTS (
                        SELECT 1 FROM motorcycle_tires AS tire
                        WHERE tire.motorcycleId = bike.id AND tire.position = 'FRONT'
                      )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO motorcycle_tires (
                        motorcycleId, position, brand, model, tireSize, dotWeek, dotYear,
                        installedAtOdometerKm, installedAtEpochMillis, tireProductId
                    )
                    SELECT bike.id, 'REAR', bike.rearTireBrand, NULL, bike.rearTireSize,
                        NULL, bike.rearTireProductionYear, NULL, NULL, NULL
                    FROM motorcycles AS bike
                    WHERE (bike.rearTireBrand IS NOT NULL OR bike.rearTireSize IS NOT NULL
                        OR bike.rearTireProductionYear IS NOT NULL)
                      AND NOT EXISTS (
                        SELECT 1 FROM motorcycle_tires AS tire
                        WHERE tire.motorcycleId = bike.id AND tire.position = 'REAR'
                      )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE motorcycle_tires
                    SET brand = COALESCE(
                            NULLIF(brand, ''),
                            (SELECT NULLIF(frontTireBrand, '') FROM motorcycles
                             WHERE id = motorcycleId)
                        ),
                        tireSize = COALESCE(
                            NULLIF(tireSize, ''),
                            (SELECT NULLIF(frontTireSize, '') FROM motorcycles
                             WHERE id = motorcycleId)
                        ),
                        dotYear = COALESCE(
                            dotYear,
                            (SELECT frontTireProductionYear FROM motorcycles
                             WHERE id = motorcycleId)
                        )
                    WHERE position = 'FRONT'
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE motorcycle_tires
                    SET brand = COALESCE(
                            NULLIF(brand, ''),
                            (SELECT NULLIF(rearTireBrand, '') FROM motorcycles
                             WHERE id = motorcycleId)
                        ),
                        tireSize = COALESCE(
                            NULLIF(tireSize, ''),
                            (SELECT NULLIF(rearTireSize, '') FROM motorcycles
                             WHERE id = motorcycleId)
                        ),
                        dotYear = COALESCE(
                            dotYear,
                            (SELECT rearTireProductionYear FROM motorcycles
                             WHERE id = motorcycleId)
                        )
                    WHERE position = 'REAR'
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO motorcycle_preferences (
                        motorcycleId, preferredOilProductId,
                        preferredFinalDriveOilProductId, personalOilTargetKm
                    )
                    SELECT id, selectedOilProductId, selectedFinalDriveOilProductId,
                        CASE WHEN personalOilTargetKm > 0 THEN personalOilTargetKm ELSE NULL END
                    FROM motorcycles
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO rule_preferences (
                        ruleId, personalTargetKm, personalTargetDays, personalLimitKm,
                        personalLimitDays, personalLimitSource, personalLimitReference
                    )
                    SELECT id, personalTargetKm, personalTargetDays, limitKm, limitDays,
                        limitSource, limitReference
                    FROM maintenance_rules
                    """.trimIndent()
                )
                db.execSQL("DROP TRIGGER IF EXISTS sync_motorcycle_preferences_after_insert")
                db.execSQL("DROP TRIGGER IF EXISTS sync_motorcycle_preferences_after_update")
                db.execSQL("DROP TRIGGER IF EXISTS sync_rule_preferences_after_insert")
                db.execSQL("DROP TRIGGER IF EXISTS sync_rule_preferences_after_update")
                db.execSQL(
                    """
                    UPDATE motorcycles
                    SET frontTireBrand = NULL, frontTireSize = NULL,
                        frontTireProductionYear = NULL, rearTireBrand = NULL,
                        rearTireSize = NULL, rearTireProductionYear = NULL,
                        selectedOilProductId = NULL, selectedFinalDriveOilProductId = NULL,
                        personalOilTargetKm = 0
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE maintenance_rules
                    SET personalTargetKm = NULL, personalTargetDays = NULL,
                        limitKm = NULL, limitDays = NULL, limitSource = NULL,
                        limitReference = NULL
                    """.trimIndent()
                )
            }

        }

        val MIGRATION_8_9: Migration = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rule_preferences ADD COLUMN sortOrder INTEGER")
            }
        }

        val MIGRATION_9_10: Migration = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE motorcycles ADD COLUMN mediaRef TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_oil_products (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        brand TEXT NOT NULL,
                        sae TEXT NOT NULL,
                        api TEXT NOT NULL,
                        jaso TEXT NOT NULL,
                        description TEXT NOT NULL,
                        mediaRef TEXT,
                        updatedAtEpochMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_tire_products (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        brand TEXT NOT NULL,
                        size TEXT NOT NULL,
                        description TEXT NOT NULL,
                        mediaRef TEXT,
                        updatedAtEpochMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }
    }
}

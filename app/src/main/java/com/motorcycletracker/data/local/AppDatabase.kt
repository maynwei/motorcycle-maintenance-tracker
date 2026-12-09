package com.motorcycletracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.OdometerDao
import com.motorcycletracker.data.local.dao.OilProductDao
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.local.entity.OilProductEntity

@Database(
    entities = [
        MotorcycleEntity::class,
        OdometerEntryEntity::class,
        MaintenanceRuleEntity::class,
        MaintenanceRecordEntity::class,
        ExpenseEntity::class,
        OilProductEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun motorcycleDao(): MotorcycleDao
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
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()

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
    }
}

package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.migration.Migration
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AppConfigEntity::class,
        DriverEntity::class,
        RideRequestEntity::class,
        BidEntity::class,
        WalletTransactionEntity::class,
        RideMessageEntity::class
    ],
    version = 10,
    exportSchema = false
)
abstract class SafarDatabase : RoomDatabase() {
    abstract fun safarDao(): SafarDao

    companion object {
        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE app_config ADD COLUMN miniBaseFarePkr INTEGER NOT NULL DEFAULT 150"
                )
            }
        }

        @Volatile
        private var INSTANCE: SafarDatabase? = null

        fun getInstance(context: Context): SafarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SafarDatabase::class.java,
                    "safarpk.db"
                ).addMigrations(MIGRATION_9_10)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

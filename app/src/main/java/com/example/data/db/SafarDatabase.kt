package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AppConfigEntity::class,
        DriverEntity::class,
        RideRequestEntity::class,
        BidEntity::class,
        WalletTransactionEntity::class,
        RideMessageEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class SafarDatabase : RoomDatabase() {
    abstract fun safarDao(): SafarDao

    companion object {
        @Volatile
        private var INSTANCE: SafarDatabase? = null

        fun getInstance(context: Context): SafarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SafarDatabase::class.java,
                    "safarpk.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

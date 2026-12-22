package org.setu.scamdetector.models

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// defines the Room database contains a single table for scan results
@Database(entities = [ScanResultModel::class], version = 2)
abstract class ScanResultDatabase : RoomDatabase() {

    abstract fun scanResultDao(): ScanResultDao

    // only one database instance is ever created for the whole app
    companion object {
        @Volatile
        private var instance: ScanResultDatabase? = null

        fun getInstance(context: Context): ScanResultDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ScanResultDatabase::class.java,
                    "scam_detector_db"
                ).allowMainThreadQueries()         // kept simple no background threading needed
                 .fallbackToDestructiveMigration() // wipes and rebuilds the DB if the schema changes
                 .build().also { instance = it }
            }
        }
    }
}

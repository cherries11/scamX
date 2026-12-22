package org.setu.scamdetector.models

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface ScanResultDao {

    // get all scans in the database sorted by newest first
    @Query("SELECT * FROM scans ORDER BY id DESC")
    fun getAll(): List<ScanResultModel>

    // save a new scan and return the generated row ID
    @Insert
    fun insert(scan: ScanResultModel): Long

    // update an existing scan record
    @Update
    fun update(scan: ScanResultModel)

    // delete a single scan matched by its ID
    @Delete
    fun delete(scan: ScanResultModel)

    // wipe every row from the scans table
    @Query("DELETE FROM scans")
    fun deleteAll()
}

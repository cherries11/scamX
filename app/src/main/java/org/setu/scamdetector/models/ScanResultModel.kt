package org.setu.scamdetector.models

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

//tells Room to create a table for this class
@Entity(tableName = "scans")
@Parcelize
data class ScanResultModel(@PrimaryKey(autoGenerate = true) var id: Long = 0,
                           var title: String? = "",       // the scanned message text
                           var score: Int = 0,            // confidence score 0–100
                           var isScam: Boolean = false,   // true if flagged as a scam
                           var description: String? = "", // reasons / URL check results
                           var timestamp: Long = System.currentTimeMillis() // time of scan
) : Parcelable
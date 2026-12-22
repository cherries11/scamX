package org.setu.scamdetector.models

// defines the operations any scan storage implementation must support
interface ScanResultStore {
    fun findAll(): List<ScanResultModel>  // return all saved scans
    fun create(scam: ScanResultModel)     // save a new scan
    fun update(scam: ScanResultModel)     // update an existing scan
    fun delete(scam: ScanResultModel)     // remove a single scan
    fun deleteAll()                       // remove all scans
}
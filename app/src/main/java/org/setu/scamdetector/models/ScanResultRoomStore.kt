package org.setu.scamdetector.models

import android.content.Context

// Room backed implementation of ScanResultStore talks to the local database
class ScanResultRoomStore(context: Context) : ScanResultStore {

    // get the DAO from the database singleton to run queries
    private val dao = ScanResultDatabase.getInstance(context).scanResultDao()

    // returns every scan stored in the database
    override fun findAll(): List<ScanResultModel> {
        return dao.getAll()
    }

    // inserts a new scan into the database
    override fun create(scam: ScanResultModel) {
        dao.insert(scam)
    }

    // updates an existing scan record
    override fun update(scam: ScanResultModel) {
        dao.update(scam)
    }

    // removes a single scan from the database
    override fun delete(scam: ScanResultModel) {
        dao.delete(scam)
    }

    // wipes all scans from the database
    override fun deleteAll() {
        dao.deleteAll()
    }
}

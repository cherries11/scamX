package org.setu.scamdetector.main

import android.app.Application
import org.setu.scamdetector.activities.SettingsActivity
import org.setu.scamdetector.models.ScanResultRoomStore
import timber.log.Timber

class ScamDetectorApp : Application() {

    lateinit var scams: ScanResultRoomStore

    override fun onCreate() {
        super.onCreate()
        SettingsActivity.applyDarkMode(this)    // apply dark/light mode before any activity opens
        scams = ScanResultRoomStore(applicationContext) // set up the Room database connection
        Timber.plant(Timber.DebugTree())        // enable logging in debug builds
        Timber.i("ScamSnap started")
    }
}
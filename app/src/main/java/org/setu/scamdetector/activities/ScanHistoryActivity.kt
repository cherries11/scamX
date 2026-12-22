package org.setu.scamdetector.activities

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.navigation.NavigationView
import org.setu.scamdetector.R
import org.setu.scamdetector.adapters.ScanHistoryAdapter
import org.setu.scamdetector.adapters.ScamListener
import org.setu.scamdetector.databinding.ActivityScanHistoryBinding
import org.setu.scamdetector.main.ScamDetectorApp
import org.setu.scamdetector.models.ScanResultModel

class ScanHistoryActivity : AppCompatActivity(), ScamListener,
    NavigationView.OnNavigationItemSelectedListener {

    lateinit var app: ScamDetectorApp
    private lateinit var binding: ActivityScanHistoryBinding
    private var wasAccessibleMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        wasAccessibleMode = SettingsActivity.isAccessibleMode(this)
        if (wasAccessibleMode) {
            setTheme(R.style.Theme_ScamDetector_Accessible)
        }
        super.onCreate(savedInstanceState)
        binding = ActivityScanHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.title = "ScamSnap"
        setSupportActionBar(binding.toolbar)

        // set up the side navigation drawer with the hamburger toggle
        val toggle = ActionBarDrawerToggle(
            this, binding.drawerLayout, binding.toolbar,
            R.string.navigation_drawer_open,
            R.string.navigation_drawer_close
        )
        binding.drawerLayout.addDrawerListener(toggle)
        toggle.syncState()
        toggle.drawerArrowDrawable.color = getColor(android.R.color.white)

        binding.navigationView.setNavigationItemSelectedListener(this)

        app = application as ScamDetectorApp

        // load all saved scans into the RecyclerView list
        val layoutManager = LinearLayoutManager(this)
        binding.recyclerView.layoutManager = layoutManager
        binding.recyclerView.adapter = ScanHistoryAdapter(app.scams.findAll().toMutableList(), this)

        //confirmation before wiping all saved scans
        binding.deleteAllButton.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete All Scans")
                .setMessage("Are you sure you want to delete all saved scans?")
                .setPositiveButton("Delete All") { _, _ ->
                    app.scams.deleteAll()
                    binding.recyclerView.adapter = ScanHistoryAdapter(mutableListOf(), this)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        // if accessible mode was toggled
        if (SettingsActivity.isAccessibleMode(this) != wasAccessibleMode) {
            recreate()
            return
        }
        // refresh the list in case a new scan was added
        binding.recyclerView.adapter = ScanHistoryAdapter(app.scams.findAll().toMutableList(), this)
    }

    // handles which screen to open when a nav drawer item is tapped
    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_home -> {
                startActivity(Intent(this, HomeActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            }
            R.id.nav_scan -> {
                val launcherIntent = Intent(this, ScanMessageActivity::class.java)
                getResult.launch(launcherIntent)
            }
            R.id.nav_check_url -> {
                startActivity(Intent(this, CheckUrlActivity::class.java))
            }
            R.id.nav_check_phone -> {
                startActivity(Intent(this, CheckPhoneActivity::class.java))
            }
            R.id.nav_history -> { /* already here */ }
            R.id.nav_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
            }
        }
        binding.drawerLayout.closeDrawers()
        return true
    }

    // refreshes the list from the scan screen after a new scan
    private val getResult =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            if (it.resultCode == RESULT_OK) {
                binding.recyclerView.adapter = ScanHistoryAdapter(app.scams.findAll().toMutableList(), this)
            }
        }

    // tapping a scan card opens it in view mode in ScanMessageActivity
    override fun onScamClick(scam: ScanResultModel) {
        val launcherIntent = Intent(this, ScanMessageActivity::class.java)
        launcherIntent.putExtra("scam_edit", scam)
        getClickResult.launch(launcherIntent)
    }

    // confirms before deleting a single scan from the list
    override fun onScamDelete(scam: ScanResultModel) {
        AlertDialog.Builder(this)
            .setTitle("Delete Scan")
            .setMessage("Delete this saved scan?")
            .setPositiveButton("Delete") { _, _ ->
                app.scams.delete(scam)
                binding.recyclerView.adapter = ScanHistoryAdapter(app.scams.findAll().toMutableList(), this)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // refreshes the list when returning from a scan card
    private val getClickResult =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            if (it.resultCode == RESULT_OK) {
                binding.recyclerView.adapter = ScanHistoryAdapter(app.scams.findAll().toMutableList(), this)
            }
        }
}

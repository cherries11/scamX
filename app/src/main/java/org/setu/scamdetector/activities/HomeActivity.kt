package org.setu.scamdetector.activities

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.navigation.NavigationView
import org.setu.scamdetector.R
import org.setu.scamdetector.adapters.ScanHistoryAdapter
import org.setu.scamdetector.adapters.ScamListener
import org.setu.scamdetector.databinding.ActivityHomeBinding
import org.setu.scamdetector.main.ScamDetectorApp
import org.setu.scamdetector.models.ScanResultModel

class HomeActivity : AppCompatActivity(), ScamListener,
    NavigationView.OnNavigationItemSelectedListener {

    private lateinit var app: ScamDetectorApp
    private lateinit var binding: ActivityHomeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = ""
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

        // main buttons on the home screen
        binding.btnScanMessage.setOnClickListener {
            startActivity(Intent(this, ScanMessageActivity::class.java))
        }

        binding.btnCheckUrl.setOnClickListener {
            startActivity(Intent(this, CheckUrlActivity::class.java))
        }

        binding.viewAllLink.setOnClickListener {
            startActivity(Intent(this, ScanHistoryActivity::class.java))
        }

        binding.recentScansRecycler.layoutManager = LinearLayoutManager(this)
        binding.recentScansRecycler.isNestedScrollingEnabled = false

        loadRecentScans()
    }

    // reload scans each time the user comes back to the home screen
    override fun onResume() {
        super.onResume()
        loadRecentScans()
    }

    // handles which screen to open when a nav drawer item is tapped
    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_home -> { /* already here */ }
            R.id.nav_scan -> {
                startActivity(Intent(this, ScanMessageActivity::class.java))
            }
            R.id.nav_check_url -> {
                startActivity(Intent(this, CheckUrlActivity::class.java))
            }
            R.id.nav_check_phone -> {
                startActivity(Intent(this, CheckPhoneActivity::class.java))
            }
            R.id.nav_history -> {
                startActivity(Intent(this, ScanHistoryActivity::class.java))
            }
            R.id.nav_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
            }
        }
        binding.drawerLayout.closeDrawers()
        return true
    }

    // gets saved scans and updates the home screen and list
    private fun loadRecentScans() {
        val allScans = app.scams.findAll()
        val scamCount = allScans.count { it.isScam }
        binding.statsLabel.text = "$scamCount scam${if (scamCount == 1) "" else "s"} detected"

        // show only the 3 most recent
        val recent = allScans.takeLast(3).reversed()

        if (recent.isEmpty()) {
            binding.emptyLabel.visibility = android.view.View.VISIBLE
            binding.recentScansRecycler.visibility = android.view.View.GONE
        } else {
            binding.emptyLabel.visibility = android.view.View.GONE
            binding.recentScansRecycler.visibility = android.view.View.VISIBLE
            binding.recentScansRecycler.adapter = ScanHistoryAdapter(recent.toMutableList(), this)
        }
    }

    // tapping a scan card from the home screen opens it in view mode
    override fun onScamClick(scam: ScanResultModel) {
        val intent = Intent(this, ScanMessageActivity::class.java)
        intent.putExtra("scam_edit", scam)
        startActivity(intent)
    }
    override fun onScamDelete(scam: ScanResultModel) {
    }
}

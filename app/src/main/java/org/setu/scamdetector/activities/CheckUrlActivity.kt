package org.setu.scamdetector.activities

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.navigation.NavigationView
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import org.setu.scamdetector.R
import org.setu.scamdetector.databinding.ActivityCheckUrlBinding
import org.setu.scamdetector.models.VirusTotalChecker

class CheckUrlActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var binding: ActivityCheckUrlBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        if (SettingsActivity.isAccessibleMode(this)) {
            setTheme(R.style.Theme_ScamDetector_Accessible)
        }
        super.onCreate(savedInstanceState)
        binding = ActivityCheckUrlBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = "Check URL"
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

        binding.checkButton.setOnClickListener {
            var url = binding.urlInput.text.toString().trim()
            if (url.isEmpty()) {
                Snackbar.make(binding.root, "Please enter a URL", Snackbar.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // add https:// if the user didn't include a protocol
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                url = "https://$url"
            }

            // show the spinner while waiting for the VirusTotal result
            binding.checkProgress.visibility = View.VISIBLE
            binding.resultCard.visibility = View.GONE

            lifecycleScope.launch {
                // send the URL to VirusTotal and wait for the verdict
                val result = VirusTotalChecker.checkUrl(url)

                binding.checkProgress.visibility = View.GONE
                binding.resultCard.visibility = View.VISIBLE

                // colour the label red for malicious, green for clean
                if (result.isMalicious) {
                    binding.resultLabel.text = "Malicious URL"
                    binding.resultLabel.setTextColor(getColor(android.R.color.holo_red_dark))
                } else {
                    binding.resultLabel.text = "URL looks clean"
                    binding.resultLabel.setTextColor(getColor(android.R.color.holo_green_dark))
                }
                binding.resultDetail.text = result.message
            }
        }
    }

    // handles which screen to open when a nav drawer item is tapped
    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        val intent = when (item.itemId) {
            R.id.nav_home -> Intent(this, HomeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            R.id.nav_scan -> Intent(this, ScanMessageActivity::class.java)
            R.id.nav_check_url -> null // already here
            R.id.nav_check_phone -> Intent(this, CheckPhoneActivity::class.java)
            R.id.nav_history -> Intent(this, ScanHistoryActivity::class.java)
            R.id.nav_settings -> Intent(this, SettingsActivity::class.java)
            else -> null
        }
        intent?.let { startActivity(it) }
        binding.drawerLayout.closeDrawers()
        return true
    }
}

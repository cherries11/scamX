package org.setu.scamdetector.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.telephony.TelephonyManager
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.navigation.NavigationView
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import org.setu.scamdetector.R
import org.setu.scamdetector.databinding.ActivityCheckPhoneBinding
import org.setu.scamdetector.models.PhoneChecker
import java.util.Locale

class CheckPhoneActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var binding: ActivityCheckPhoneBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        if (SettingsActivity.isAccessibleMode(this)) {
            setTheme(R.style.Theme_ScamDetector_Accessible)
        }
        super.onCreate(savedInstanceState)
        binding = ActivityCheckPhoneBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = "Check Phone Number"
        setSupportActionBar(binding.toolbar)

        // set up the side navigation drawer with the toggle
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
            val raw = binding.phoneInput.text.toString().trim()
            if (raw.isEmpty()) {
                Snackbar.make(binding.root, "Please enter a phone number", Snackbar.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            // convert local format to international before sending to the API
            val number = formatNumber(raw)
            if (!number.startsWith("+")) {
                Snackbar.make(binding.root, "Please include your country code e.g. +353", Snackbar.LENGTH_LONG).show()
                return@setOnClickListener
            }

            binding.checkProgress.visibility = View.VISIBLE
            binding.resultCard.visibility = View.GONE

            lifecycleScope.launch {
                // call the NumVerify API on a background thread
                val result = PhoneChecker.checkPhone(number)

                binding.checkProgress.visibility = View.GONE
                binding.resultCard.visibility = View.VISIBLE

                // colour the result label based on the verdict
                when {
                    result.isError -> {
                        binding.resultLabel.text = "Could not check number"
                        binding.resultLabel.setTextColor(getColor(android.R.color.darker_gray))
                    }
                    result.isSuspicious -> {
                        binding.resultLabel.text = "⚠ Suspicious Number"
                        binding.resultLabel.setTextColor(getColor(android.R.color.holo_red_dark))
                    }
                    else -> {
                        binding.resultLabel.text = "✓ Looks Legitimate"
                        binding.resultLabel.setTextColor(getColor(android.R.color.holo_green_dark))
                    }
                }
                binding.resultDetail.text = result.message
            }
        }
    }

    // converts local format (e.g. 0872586882) to international (e.g. +353872586882)
    private fun formatNumber(input: String): String {
        val cleaned = input.replace(" ", "").replace("-", "").replace("(", "").replace(")", "")
        if (cleaned.startsWith("+")) return cleaned
        if (cleaned.startsWith("00")) return "+" + cleaned.substring(2)
        if (cleaned.startsWith("0")) {
            val tm = getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            val iso = (tm?.networkCountryIso?.uppercase()?.ifBlank { null }
                ?: Locale.getDefault().country.uppercase())
            val dialCode = countryDialCode(iso)
            return "+$dialCode${cleaned.substring(1)}"
        }
        return cleaned
    }

    // maps a country ISO code to its international dialling prefix
    private fun countryDialCode(iso: String): String = when (iso) {
        "IE" -> "353"; "GB" -> "44"; "US", "CA" -> "1"
        "AU" -> "61";  "DE" -> "49"; "FR" -> "33"
        "IT" -> "39";  "ES" -> "34"; "NL" -> "31"
        "PL" -> "48";  "PT" -> "351"; "IN" -> "91"
        else -> "1"
    }

    // handles which screen to open when a nav drawer item is tapped
    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        val intent = when (item.itemId) {
            R.id.nav_home -> Intent(this, HomeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            R.id.nav_scan -> Intent(this, ScanMessageActivity::class.java)
            R.id.nav_check_url -> Intent(this, CheckUrlActivity::class.java)
            R.id.nav_check_phone -> null // already here
            R.id.nav_history -> Intent(this, ScanHistoryActivity::class.java)
            R.id.nav_settings -> Intent(this, SettingsActivity::class.java)
            else -> null
        }
        intent?.let { startActivity(it) }
        binding.drawerLayout.closeDrawers()
        return true
    }
}

package org.setu.scamdetector.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.material.navigation.NavigationView
import org.setu.scamdetector.R
import org.setu.scamdetector.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var binding: ActivitySettingsBinding

    companion object {
        // shared preference used across all activities
        const val PREFS_NAME = "scamdetector_prefs"
        const val KEY_ACCESSIBLE_MODE = "accessible_mode"
        const val KEY_DARK_MODE = "dark_mode"

        // returns true if the user has accessible mode turned on
        fun isAccessibleMode(context: Context): Boolean {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getBoolean(KEY_ACCESSIBLE_MODE, false)
        }

        // returns true if the user has dark mode turned on
        fun isDarkMode(context: Context): Boolean {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getBoolean(KEY_DARK_MODE, false)
        }

        // applies the saved dark/light mode setting system-wide
        fun applyDarkMode(context: Context) {
            val mode = if (isDarkMode(context))
                AppCompatDelegate.MODE_NIGHT_YES
            else
                AppCompatDelegate.MODE_NIGHT_NO
            AppCompatDelegate.setDefaultNightMode(mode)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = "Settings"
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

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // set the switches to show the current saved preferences
        binding.accessibleModeSwitch.isChecked = prefs.getBoolean(KEY_ACCESSIBLE_MODE, false)
        binding.accessibleModeSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_ACCESSIBLE_MODE, isChecked).apply()
        }

        binding.darkModeSwitch.isChecked = prefs.getBoolean(KEY_DARK_MODE, false)
        binding.darkModeSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_DARK_MODE, isChecked).apply()
            applyDarkMode(this) // apply the change immediately
        }
    }

    // handles which screen to open when a nav drawer item is tapped
    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        val intent = when (item.itemId) {
            R.id.nav_home -> Intent(this, HomeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            R.id.nav_scan -> Intent(this, ScanMessageActivity::class.java)
            R.id.nav_check_url -> Intent(this, CheckUrlActivity::class.java)
            R.id.nav_check_phone -> Intent(this, CheckPhoneActivity::class.java)
            R.id.nav_history -> Intent(this, ScanHistoryActivity::class.java)
            R.id.nav_settings -> null // already here
            else -> null
        }
        intent?.let { startActivity(it) }
        binding.drawerLayout.closeDrawers()
        return true
    }
}

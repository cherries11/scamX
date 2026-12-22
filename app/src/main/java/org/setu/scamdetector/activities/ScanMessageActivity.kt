package org.setu.scamdetector.activities

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.navigation.NavigationView
import com.google.android.material.snackbar.Snackbar
import org.setu.scamdetector.R
import org.setu.scamdetector.databinding.ActivityScanMessageBinding
import org.setu.scamdetector.main.ScamDetectorApp
import org.setu.scamdetector.models.NaiveBayesScamModel
import org.setu.scamdetector.models.ScanResultModel
import timber.log.Timber
import android.net.Uri
import android.text.SpannableString
import android.text.style.BackgroundColorSpan
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.setu.scamdetector.models.VirusTotalChecker
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class ScanMessageActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var binding: ActivityScanMessageBinding
    private lateinit var app: ScamDetectorApp
    private lateinit var nbModel: NaiveBayesScamModel

    private var isViewMode = false  // true when viewing a previously saved scan
    private var scan = ScanResultModel()

    private var selectedImageUri: Uri? = null

    // opens the image picker and runs OCR on the chosen screenshot
    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                selectedImageUri = uri
                binding.screenshotPreview.setImageURI(uri)
                binding.screenshotChip.visibility = View.VISIBLE

                Snackbar.make(binding.root, "Screenshot selected", Snackbar.LENGTH_SHORT).show()
                runOcrFromUri(uri)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        if (SettingsActivity.isAccessibleMode(this)) {
            setTheme(R.style.Theme_ScamDetector_Accessible)
        }
        super.onCreate(savedInstanceState)
        binding = ActivityScanMessageBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbarAdd.title = "Scan Message"
        setSupportActionBar(binding.toolbarAdd)

        // set up the side navigation drawer with the toggle
        val toggle = ActionBarDrawerToggle(
            this, binding.drawerLayout, binding.toolbarAdd,
            R.string.navigation_drawer_open,
            R.string.navigation_drawer_close
        )
        binding.drawerLayout.addDrawerListener(toggle)
        toggle.syncState()
        toggle.drawerArrowDrawable.color = getColor(android.R.color.white)

        binding.navigationView.setNavigationItemSelectedListener(this)

        // open the image picker when the user wants to scan a screenshot
        binding.uploadScreenshotButton.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        // clear the selected screenshot and reset the input field
        binding.removeScreenshotButton.setOnClickListener {
            selectedImageUri = null
            binding.screenshotPreview.setImageURI(null)
            binding.screenshotChip.visibility = View.GONE
            binding.messageInput.setText("")
        }

        app = application as ScamDetectorApp
        nbModel = NaiveBayesScamModel(this)

        // increase text sizes if accessible mode is enabled
        if (SettingsActivity.isAccessibleMode(this)) {
            binding.verdictLabel.textSize = 28f
            binding.verdictLabel.setTypeface(null, android.graphics.Typeface.BOLD)
            binding.resultLabel.textSize = 22f
            binding.resultLabel.setTypeface(null, android.graphics.Typeface.BOLD)
            binding.reasonsLabel.textSize = 18f
            binding.messageInput.textSize = 18f
        }

        Timber.i("ScanMessageActivity started")

        // if a saved scan was passed in display it in read only view mode
        val editScam = intent.getParcelableExtra<ScanResultModel>("scam_edit")

        if (editScam != null) {
            isViewMode = true
            scan = editScam

            binding.messageInput.setText(scan.title)
            binding.messageInput.isEnabled = false
            binding.analyzeButton.isEnabled = false
            binding.analyzeButton.text = "Already Analysed"

            if (scan.isScam) {
                binding.verdictLabel.text = "Possible Scam Detected"
                binding.verdictLabel.setTextColor(getColor(android.R.color.holo_red_dark))
            } else {
                binding.verdictLabel.text = "Appears Safe"
                binding.verdictLabel.setTextColor(getColor(android.R.color.holo_green_dark))
            }
            binding.resultLabel.text = "Confidence: ${scan.score}%"
            binding.reasonsLabel.text = scan.description ?: ""
            binding.resultCard.visibility = View.VISIBLE
        }

        binding.analyzeButton.setOnClickListener {
            if (isViewMode) return@setOnClickListener
            val message = binding.messageInput.text.toString()

            if (message.isNotEmpty()) {
                lifecycleScope.launch {
                    // run the Naive Bayes classifier on the message
                    val result = nbModel.predict(message)

                    // check any URLs found in the message against VirusTotal
                    val urls = VirusTotalChecker.extractUrls(message)
                    Timber.i("Found ${urls.size} URLs in message: $urls")

                    val urlResults = urls.map { VirusTotalChecker.checkUrl(it) }
                    val urlSummary = if (urlResults.isEmpty()) ""
                    else "\n\nURLs found:\n" + urlResults.joinToString("\n") { "• ${it.url}: ${it.message}" }

                    if (result.isScam) {
                        binding.verdictLabel.text = "⚠ Possible Scam Detected"
                        binding.verdictLabel.setTextColor(getColor(android.R.color.holo_red_dark))
                    } else {
                        binding.verdictLabel.text = "✓ Appears Safe"
                        binding.verdictLabel.setTextColor(getColor(android.R.color.holo_green_dark))
                    }
                    binding.resultLabel.text = "Confidence: ${result.score}%"
                    binding.reasonsLabel.text = result.reasons.joinToString(
                        separator = "\n• ", prefix = ""
                    ) + urlSummary

                    scan = ScanResultModel(
                        title = message,
                        score = result.score,
                        isScam = result.isScam,
                        description = binding.reasonsLabel.text.toString()
                    )

                    app.scams.create(scan)
                    setResult(RESULT_OK)

                    binding.resultCard.visibility = View.VISIBLE
                    isViewMode = true
                    binding.analyzeButton.isEnabled = false
                    binding.analyzeButton.text = "Analysed"

                    if (result.isScam && result.flaggedWords.isNotEmpty()) {
                        highlightFlaggedWords(message, result.flaggedWords)
                    }
                }
            } else {
                Snackbar.make(it, "Please enter a message to scan", Snackbar.LENGTH_LONG).show()
            }
        }
    }

    // handles which screen to open when a nav drawer item is tapped
    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        val intent = when (item.itemId) {
            R.id.nav_home -> Intent(this, HomeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            R.id.nav_scan -> null // already here
            R.id.nav_check_url -> Intent(this, CheckUrlActivity::class.java)
            R.id.nav_check_phone -> Intent(this, CheckPhoneActivity::class.java)
            R.id.nav_history -> Intent(this, ScanHistoryActivity::class.java)
            R.id.nav_settings -> Intent(this, SettingsActivity::class.java)
            else -> null
        }
        intent?.let { startActivity(it) }
        binding.drawerLayout.closeDrawers()
        return true
    }

    // applies a translucent red highlight over each flagged word in the input box
    private fun highlightFlaggedWords(message: String, flaggedWords: List<String>) {
        val spannable = SpannableString(message)
        val highlightColor = 0x44FF5252.toInt()

        // sort longest first so bigrams get matched before their component words
        val sortedWords = flaggedWords.sortedByDescending { it.length }

        val lowerMessage = message.lowercase()
        for (word in sortedWords) {
            val lowerWord = word.lowercase()
            var start = lowerMessage.indexOf(lowerWord)
            while (start >= 0) {
                spannable.setSpan(
                    BackgroundColorSpan(highlightColor),
                    start,
                    start + word.length,
                    android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                start = lowerMessage.indexOf(lowerWord, start + 1)
            }
        }

        binding.messageInput.isEnabled = false
        binding.messageInput.setText(spannable)
    }

    // uses ML Kit to extract text from the selected screenshot
    private fun runOcrFromUri(uri: Uri) {
        showOcrLoading()
        try {
            val image = InputImage.fromFilePath(this, uri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    hideOcrLoading()
                    val extractedText = cleanOcrText(visionText.text)
                    if (extractedText.isNotEmpty()) {
                        binding.messageInput.setText(extractedText)
                        Snackbar.make(binding.root, "Text extracted from screenshot", Snackbar.LENGTH_SHORT).show()
                    } else {
                        Snackbar.make(binding.root, "No readable text found. Try a clearer screenshot or paste the message manually.", Snackbar.LENGTH_LONG).show()
                        binding.messageInput.requestFocus()
                    }
                }
                .addOnFailureListener { e ->
                    hideOcrLoading()
                    Snackbar.make(binding.root, "OCR failed: ${e.localizedMessage}", Snackbar.LENGTH_LONG).show()
                }
        } catch (e: Exception) {
            hideOcrLoading()
            Snackbar.make(binding.root, "Could not read image: ${e.localizedMessage}", Snackbar.LENGTH_LONG).show()
        }
    }

    // normalises line breaks and extra whitespace from the raw OCR output
    private fun cleanOcrText(raw: String): String {
        return raw
            .replace("\r", "\n")
            .replace(Regex("\n+"), "\n")
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex(" *\n *"), "\n")
            .trim()
    }

    private fun showOcrLoading() { binding.ocrLoadingContainer.visibility = View.VISIBLE }
    private fun hideOcrLoading() { binding.ocrLoadingContainer.visibility = View.GONE }

    // inflate the toolbar menu (contains the cancel/back option)
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_add_scam, menu)
        return true
    }

    // handle toolbar menu item taps
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.item_cancel -> { finish(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }
}

package org.setu.scamdetector.models

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.setu.scamdetector.BuildConfig
import kotlinx.serialization.json.int

/*
 * Checks URLs against the VirusTotal API v3
 * - API overview: https://developers.virustotal.com/reference/overview
 * - URL scan endpoint: https://developers.virustotal.com/reference/scan-url
 *
 * Free tier limits: 4 requests/min, 500 requests/day
 * API key is stored in local.properties
 */

object VirusTotalChecker {

    private val API_KEY get() = BuildConfig.VT_API_KEY

    private val urlRegex = Regex("https?://[^\\s]+")

    data class UrlCheckResult(
        val url: String,
        val isMalicious: Boolean,
        val positives: Int,
        val total: Int,
        val message: String
    )

    fun extractUrls(text: String): List<String> {
        return urlRegex.findAll(input = text).map { it.value }.toList()
    }

    fun hasApiKey(): Boolean = API_KEY.isNotBlank()

    suspend fun checkUrl(url: String): UrlCheckResult = withContext(Dispatchers.IO) {
        try {
            val client = OkHttpClient()

            // submit the URL to VirusTotal for scanning
            val body = FormBody.Builder().add("url", url).build()
            val submitRequest = Request.Builder()
                .url("https://www.virustotal.com/api/v3/urls")
                .addHeader("x-apikey", API_KEY)
                .post(body)
                .build()

            val submitBody = client.newCall(submitRequest).execute().body?.string() ?: ""
            android.util.Log.d("VirusTotal", "Submit response: $submitBody")

            val submitJson = Json.parseToJsonElement(submitBody)
            val analysisId = submitJson.jsonObject["data"]
                ?.jsonObject?.get("id")?.jsonPrimitive?.content
                ?: return@withContext UrlCheckResult(url, false, 0, 0, "Failed to submit URL")

            android.util.Log.d("VirusTotal", "Analysis ID: $analysisId")

            // que up to 4 times 5s when waiting for status
            var lastStatus = "queued"
            repeat(4) { attempt ->
                delay(5000)

                val resultRequest = Request.Builder()
                    .url("https://www.virustotal.com/api/v3/analyses/$analysisId")
                    .addHeader("x-apikey", API_KEY)
                    .build()

                val resultBody = client.newCall(resultRequest).execute().body?.string() ?: ""
                android.util.Log.d("VirusTotal", "Poll $attempt response: $resultBody")

                val resultJson = Json.parseToJsonElement(resultBody)
                val attributes = resultJson.jsonObject["data"]
                    ?.jsonObject?.get("attributes")?.jsonObject

                val status = attributes?.get("status")?.jsonPrimitive?.content ?: "unknown"
                lastStatus = status
                android.util.Log.d("VirusTotal", "Analysis status: $status")

                if (status == "completed") {
                    val stats = attributes?.get("stats")?.jsonObject

                    val malicious = stats?.get("malicious")?.jsonPrimitive?.int ?: 0
                    val suspicious = stats?.get("suspicious")?.jsonPrimitive?.int ?: 0
                    val harmless = stats?.get("harmless")?.jsonPrimitive?.int ?: 0
                    val undetected = stats?.get("undetected")?.jsonPrimitive?.int ?: 0
                    val total = malicious + suspicious + harmless + undetected
                    val positives = malicious + suspicious

                    val isMalicious = positives > 0
                    val message = if (isMalicious)
                        "$positives/$total scanners flagged this URL as malicious"
                    else
                        "URL looks clean ($positives/$total scanners flagged)"

                    return@withContext UrlCheckResult(url, isMalicious, positives, total, message)
                }
            }

            // analysis still not done after all retries
            UrlCheckResult(url, false, 0, 0, "VirusTotal is still scanning this URL (status: $lastStatus) — try again")

        } catch (e: Exception) {
            android.util.Log.e("VirusTotal", "Error: ${e.message}")
            UrlCheckResult(url, false, 0, 0, "Error: ${e.message}")
        }
    }
}

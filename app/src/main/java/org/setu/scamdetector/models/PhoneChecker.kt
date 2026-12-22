package org.setu.scamdetector.models

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import org.setu.scamdetector.BuildConfig

/*
 * Checks phone numbers against the APILayer Number Verification API
 * - Docs: https://apilayer.com/marketplace/number_verification-api
 * - Free tier: 100 requests/month
 *
 */

object PhoneChecker {

    private val API_KEY get() = BuildConfig.NUMVERIFY_API_KEY

    // holds all the information returned from the API for a given number
    data class PhoneCheckResult(
        val number: String,
        val isValid: Boolean,
        val isSuspicious: Boolean,
        val lineType: String,  // mobile or voip or toll_free
        val carrier: String,
        val country: String,
        val message: String,
        val isError: Boolean = false
    )

    // returns false if no API key has been set in local.properties
    fun hasApiKey(): Boolean = API_KEY.isNotBlank()

    suspend fun checkPhone(number: String): PhoneCheckResult = withContext(Dispatchers.IO) {
        try {
            // build the HTTP client with a 30 second timeout
            val client = OkHttpClient.Builder()
                .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .build()

            // send the number to the NumVerify API for validation
            val request = Request.Builder()
                .url("http://apilayer.net/api/validate?access_key=$API_KEY&number=$number&format=1")
                .build()

            val responseBody = client.newCall(request).execute().body?.string() ?: ""
            android.util.Log.d("PhoneChecker", "Response: $responseBody")

            val json = Json.parseToJsonElement(responseBody).jsonObject

            // detect API level errors bad key rate limit,
            val success = json["success"]?.jsonPrimitive?.boolean
            if (success == false) {
                val errType = json["error"]?.jsonObject?.get("type")?.jsonPrimitive?.content ?: "api_error"
                val errInfo = json["error"]?.jsonObject?.get("info")?.jsonPrimitive?.content ?: "API error"
                android.util.Log.e("PhoneChecker", "API error: $errType — $errInfo")
                return@withContext PhoneCheckResult(
                    number, false, false, "unknown", "Unknown", "Unknown",
                    "API error: $errInfo", isError = true
                )
            }

            // extract the fields we need from the JSON response
            val valid = json["valid"]?.jsonPrimitive?.boolean ?: false
            val lineType = json["line_type"]?.jsonPrimitive?.content ?: "unknown"
            val carrier = json["carrier"]?.jsonPrimitive?.content?.ifBlank { "Unknown" } ?: "Unknown"
            val country = json["country_name"]?.jsonPrimitive?.content?.ifBlank { "Unknown" } ?: "Unknown"

            val lineTypeLower = lineType.lowercase()
            val isVoip = lineTypeLower == "voip"
            // toll free or special_services with unknown carrier are common scammer patterns
            val isSuspiciousTollFree = lineTypeLower == "toll_free" && carrier == "Unknown"
            val isSuspiciousSpecial = lineTypeLower == "special_services" && carrier == "Unknown"

            // mark as suspicious if any of the above conditions are true
            val isSuspicious = !valid || isVoip || isSuspiciousTollFree || isSuspiciousSpecial

            // build a readable verdict message for the user
            val message = when {
                !valid -> "This number appears invalid or does not exist"
                isVoip -> "VoIP number — commonly used by scammers\nCarrier: $carrier | Country: $country"
                isSuspiciousTollFree -> "Suspicious toll-free number with unknown carrier\nType: $lineType | Country: $country"
                isSuspiciousSpecial -> "Suspicious number — not a real contactable number\nType: $lineType | Country: $country"
                else -> "Looks legitimate\nType: $lineType | Carrier: $carrier | Country: $country"
            }

            PhoneCheckResult(number, valid, isSuspicious, lineType, carrier, country, message)
        } catch (e: Exception) {
            PhoneCheckResult(number, false, false, "unknown", "Unknown", "Unknown", "Error: ${e.message}", isError = true)
        }
    }
}

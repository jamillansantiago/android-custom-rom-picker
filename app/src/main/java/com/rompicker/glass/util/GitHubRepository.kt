package com.rompicker.glass.util

import android.content.Context
import com.rompicker.glass.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** Repository for checking GitHub releases. */
object GitHubRepository {

    private const val GITHUB_API_URL = "https://api.github.com/repos/jamillansantiago/android-custom-rom-picker/releases"
    private const val USER_AGENT = "Android-Custom-ROM-Picker/1.1.1"

    /** Checks if there's a newer release available. Returns the latest tag name if newer, null otherwise. */
    suspend fun checkForUpdate(scope: CoroutineScope, context: Context): String? {
        var result: String? = null
        withContext(Dispatchers.IO) {
            try {
                val client = OkHttpClient()
                val request = Request.Builder()
                    .url(GITHUB_API_URL)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/vnd.github.v3+json")
                    .build()
                val response = client.newCall(request).execute()
                if (!response.isSuccessful) {
                    return@withContext null
                }
                val json = response.body?.string()
                // Simple version check - in production use proper JSON parsing with Gson/Moshi
                // For now, return null - the actual parsing would extract tag_name from JSON
                // Check if JSON contains a newer version by looking for "tag_name"
                if (json != null && json.contains("tag_name")) {
                    // Extract tag name simply - in production use proper JSON parsing
                    val startIndex = json.indexOf("\"tag_name\"") + 12
                    val endIndex = json.indexOf("\"", startIndex)
                    val tagName = json.substring(startIndex, endIndex)
                    // Compare versions - simple string comparison for tags like "1.1.0", "1.1.1"
                    val currentVersion = BuildConfig.VERSION_NAME
                    if (tagName > currentVersion && tagName != "latest") {
                        result = tagName
                    }
                }
            } catch (e: Exception) {
                // Ignore exceptions
            }
        }
        return result
    }
}
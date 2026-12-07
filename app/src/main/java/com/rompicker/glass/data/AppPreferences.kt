package com.rompicker.glass.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class AppPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("rom_picker_prefs", Context.MODE_PRIVATE)

    var favorites: Set<String>
        get() = prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_FAVORITES, value).apply()

    var enabledChannels: Set<String>
        get() = prefs.getStringSet(KEY_CHANNELS, Channels.defaultEnabled)?.toSet()
            ?: Channels.defaultEnabled
        set(value) = prefs.edit().putStringSet(KEY_CHANNELS, value).apply()

    /** Channels added by the user, persisted as JSON. */
    var customChannels: List<Channel>
        get() = runCatching {
            val raw = prefs.getString(KEY_CUSTOM_CHANNELS, null) ?: return emptyList()
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    array.optJSONObject(i)?.toChannel()?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
        set(value) {
            val array = JSONArray()
            value.forEach { array.put(it.toJson()) }
            prefs.edit().putString(KEY_CUSTOM_CHANNELS, array.toString()).apply()
        }

    var refreshOnOpen: Boolean
        get() = prefs.getBoolean(KEY_REFRESH_ON_OPEN, true)
        set(value) = prefs.edit().putBoolean(KEY_REFRESH_ON_OPEN, value).apply()

    var downloadIds: Set<String>
        get() = prefs.getStringSet(KEY_DOWNLOADS, emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_DOWNLOADS, value).apply()

    fun addDownload(id: Long) {
        downloadIds = downloadIds + id.toString()
    }

    fun removeDownload(id: Long) {
        downloadIds = downloadIds - id.toString()
    }

    private companion object {
        const val KEY_FAVORITES = "favorites"
        const val KEY_CHANNELS = "enabled_channels"
        const val KEY_CUSTOM_CHANNELS = "custom_channels"
        const val KEY_REFRESH_ON_OPEN = "refresh_on_open"
        const val KEY_DOWNLOADS = "download_ids"
    }
}

private fun Channel.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("handle", handle)
    put("shortName", shortName)
    put("device", device ?: "")
    put("codename", codename ?: "")
    put("accent", accent)
    put("description", description)
    put("avatarUrl", avatarUrl ?: "")
    put("isBuiltIn", isBuiltIn)
}

private fun JSONObject.toChannel(): Channel = Channel(
    id = optString("id"),
    handle = optString("handle"),
    shortName = optString("shortName").ifBlank { optString("handle") },
    device = optString("device").takeIf { it.isNotBlank() },
    codename = optString("codename").takeIf { it.isNotBlank() },
    accent = optLong("accent", 0xFF0A84FFL),
    description = optString("description"),
    avatarUrl = optString("avatarUrl").takeIf { it.isNotBlank() },
    isBuiltIn = false
)

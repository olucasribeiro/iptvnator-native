package com.lucas.iptvnator.core.database.prefs

import android.content.Context
import android.content.SharedPreferences

class AppSettings(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("iptvnator_settings", Context.MODE_PRIVATE)

    var userAgent: String
        get() = prefs.getString(KEY_USER_AGENT, DEFAULT_USER_AGENT) ?: DEFAULT_USER_AGENT
        set(value) = prefs.edit().putString(KEY_USER_AGENT, value.trim().ifBlank { DEFAULT_USER_AGENT }).apply()

    var streamFormat: String
        get() = prefs.getString(KEY_STREAM_FORMAT, "ts") ?: "ts" // "ts" ou "m3u8"
        set(value) = prefs.edit().putString(KEY_STREAM_FORMAT, if (value == "m3u8") "m3u8" else "ts").apply()

    var autoLoadLastPlaylist: Boolean
        get() = prefs.getBoolean(KEY_AUTO_LOAD, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_LOAD, value).apply()

    var epgUrl: String
        get() = prefs.getString(KEY_EPG_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_EPG_URL, value.trim()).apply()

    companion object {
        const val DEFAULT_USER_AGENT = "Iptvnator-Android/1.0"
        private const val KEY_USER_AGENT = "user_agent"
        private const val KEY_STREAM_FORMAT = "stream_format"
        private const val KEY_AUTO_LOAD = "auto_load_last_playlist"
        private const val KEY_EPG_URL = "epg_url"
    }
}

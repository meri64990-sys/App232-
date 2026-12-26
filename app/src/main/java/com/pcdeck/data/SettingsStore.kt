package com.pcdeck.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("pcdeck_settings", Context.MODE_PRIVATE)

    var rootUri: String?
        get() = prefs.getString("root_uri", null)
        set(v) { prefs.edit().putString("root_uri", v).apply() }

    var accent: String
        get() = prefs.getString("accent", "cyan") ?: "cyan"
        set(v) { prefs.edit().putString("accent", v).apply() }

    var language: String
        get() = prefs.getString("language", "ru") ?: "ru"
        set(v) { prefs.edit().putString("language", v).apply() }

    var hapticEnabled: Boolean
        get() = prefs.getBoolean("haptic", true)
        set(v) { prefs.edit().putBoolean("haptic", v).apply() }

    var reduceAnimations: Boolean
        get() = prefs.getBoolean("reduce_anim", false)
        set(v) { prefs.edit().putBoolean("reduce_anim", v).apply() }

    var autoBackupSaves: Boolean
        get() = prefs.getBoolean("auto_backup", true)
        set(v) { prefs.edit().putBoolean("auto_backup", v).apply() }

    var backupLimit: Int
        get() = prefs.getInt("backup_limit", 5)
        set(v) { prefs.edit().putInt("backup_limit", v).apply() }

    var fullscreen: Boolean
        get() = prefs.getBoolean("fullscreen", true)
        set(v) { prefs.edit().putBoolean("fullscreen", v).apply() }

    var deviceTier: String
        get() = prefs.getString("device_tier", "") ?: ""
        set(v) { prefs.edit().putString("device_tier", v).apply() }

    var autoOptimized: Boolean
        get() = prefs.getBoolean("auto_optimized", false)
        set(v) { prefs.edit().putBoolean("auto_optimized", v).apply() }

    var lastGame: String
        get() = prefs.getString("last_game", "") ?: ""
        set(v) { prefs.edit().putString("last_game", v).apply() }

    fun getFavorites(): List<String> {
        val raw = prefs.getString("favorites", "[]") ?: "[]"
        val arr = JSONArray(raw)
        return List(arr.length()) { arr.optString(it) }
    }

    fun toggleFavorite(uri: String) {
        val list = getFavorites().toMutableList()
        if (list.contains(uri)) list.remove(uri) else list.add(uri)
        prefs.edit().putString("favorites", JSONArray(list).toString()).apply()
    }

    fun isFavorite(uri: String): Boolean = getFavorites().contains(uri)

    fun getRecent(): List<String> {
        val raw = prefs.getString("recent", "[]") ?: "[]"
        val arr = JSONArray(raw)
        return List(arr.length()) { arr.optString(it) }
    }

    fun pushRecent(uri: String) {
        val list = getRecent().toMutableList()
        list.remove(uri)
        list.add(0, uri)
        val trimmed = list.take(30)
        prefs.edit().putString("recent", JSONArray(trimmed).toString()).apply()
    }

    fun getSessions(): List<SessionRecord> {
        val raw = prefs.getString("sessions", "[]") ?: "[]"
        val arr = JSONArray(raw)
        val out = mutableListOf<SessionRecord>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                SessionRecord(
                    gameName = o.optString("game"),
                    startedMs = o.optLong("started"),
                    durationMs = o.optLong("duration"),
                    avgFps = o.optDouble("avg"),
                    minFps = o.optDouble("min"),
                    peakTempC = o.optDouble("temp")
                )
            )
        }
        return out
    }

    fun addSession(r: SessionRecord) {
        val list = getSessions().toMutableList()
        list.add(0, r)
        val trimmed = list.take(50)
        val arr = JSONArray()
        for (s in trimmed) {
            val o = JSONObject()
            o.put("game", s.gameName)
            o.put("started", s.startedMs)
            o.put("duration", s.durationMs)
            o.put("avg", s.avgFps)
            o.put("min", s.minFps)
            o.put("temp", s.peakTempC)
            arr.put(o)
        }
        prefs.edit().putString("sessions", arr.toString()).apply()
    }

    fun boostJson(game: String): JSONObject {
        val raw = prefs.getString("boost_$game", null) ?: return JSONObject()
        return try { JSONObject(raw) } catch (_: Exception) { JSONObject() }
    }

    fun setBoostJson(game: String, json: JSONObject) {
        prefs.edit().putString("boost_$game", json.toString()).apply()
    }

    fun profileJson(name: String): JSONObject? {
        val raw = prefs.getString("profile_$name", null) ?: return null
        return try { JSONObject(raw) } catch (_: Exception) { null }
    }

    fun setProfileJson(name: String, json: JSONObject) {
        prefs.edit().putString("profile_$name", json.toString()).apply()
    }

    fun profileNames(): List<String> {
        return prefs.all.keys.filter { it.startsWith("profile_") }.map { it.removePrefix("profile_") }
    }
}

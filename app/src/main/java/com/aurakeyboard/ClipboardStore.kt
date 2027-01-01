package com.aurakeyboard

import android.content.Context
import org.json.JSONArray

/**
 * Local clipboard history + pinned snippets.
 *
 * Stored in its own SharedPreferences file as JSON arrays. Sensitive entries
 * (password-manager clips flagged with ClipDescription.EXTRA_IS_SENSITIVE, or
 * clips copied while a password field is focused) are filtered out by the IME
 * service *before* they ever reach this store — see AuraInputMethodService.
 *
 * All methods may allocate; they are only called on clipboard changes and on
 * panel open — never in the touch/draw hot path.
 */
object ClipboardStore {
    private const val FILE = "clipboard_store"
    private const val KEY_HISTORY = "history_json"
    private const val KEY_PINNED = "pinned_json"
    private const val MAX_HISTORY = 20
    private const val MAX_PINNED = 12
    private const val MAX_LEN = 1000

    @Synchronized
    fun addHistory(context: Context, text: String) {
        if (text.isBlank() || text.length > MAX_LEN) return
        val list = load(context, KEY_HISTORY).toMutableList()
        if (list.firstOrNull() == text) return // duplicate of the newest entry
        list.remove(text)
        list.add(0, text)
        while (list.size > MAX_HISTORY) list.removeAt(list.size - 1)
        save(context, KEY_HISTORY, list)
    }

    @Synchronized
    fun history(context: Context): List<String> = load(context, KEY_HISTORY)

    @Synchronized
    fun pinned(context: Context): List<String> = load(context, KEY_PINNED)

    @Synchronized
    fun togglePinned(context: Context, text: String): Boolean {
        if (text.isBlank()) return false
        val list = load(context, KEY_PINNED).toMutableList()
        val nowPinned: Boolean
        if (list.remove(text)) {
            nowPinned = false
        } else {
            list.add(0, text)
            while (list.size > MAX_PINNED) list.removeAt(list.size - 1)
            nowPinned = true
        }
        save(context, KEY_PINNED, list)
        return nowPinned
    }

    @Synchronized
    fun addPinned(context: Context, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_LEN) return
        val list = load(context, KEY_PINNED).toMutableList()
        list.remove(trimmed)
        list.add(0, trimmed)
        while (list.size > MAX_PINNED) list.removeAt(list.size - 1)
        save(context, KEY_PINNED, list)
    }

    @Synchronized
    fun clearHistory(context: Context) {
        save(context, KEY_HISTORY, emptyList())
    }

    private fun load(context: Context, key: String): List<String> {
        val raw = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<String>(arr.length())
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "")
                if (s.isNotEmpty()) out.add(s)
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun save(context: Context, key: String, items: List<String>) {
        val arr = JSONArray()
        for (s in items) arr.put(s)
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().putString(key, arr.toString()).apply()
    }
}

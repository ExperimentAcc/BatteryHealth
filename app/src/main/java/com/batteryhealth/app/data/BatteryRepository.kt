package com.batteryhealth.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local cache backed by SharedPreferences. Everything the UI shows comes from here, so the user can
 * stop Shizuku right after a sync and still browse stats + history (0 MB of background RAM).
 */
class BatteryRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun latest(): BatterySnapshot? =
        prefs.getString(KEY_LATEST, null)?.let { runCatching { fromJson(JSONObject(it)) }.getOrNull() }

    fun history(): List<BatterySnapshot> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { fromJson(arr.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }

    /** Saves the snapshot as "latest" and appends it to the timestamped history log. */
    fun save(snapshot: BatterySnapshot): List<BatterySnapshot> {
        val updated = (history() + snapshot).takeLast(MAX_HISTORY)
        val arr = JSONArray().apply { updated.forEach { put(toJson(it)) } }
        prefs.edit()
            .putString(KEY_LATEST, toJson(snapshot).toString())
            .putString(KEY_HISTORY, arr.toString())
            .apply()
        return updated
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    private fun toJson(s: BatterySnapshot) = JSONObject().apply {
        put("ts", s.timestamp)
        s.designMah?.let { put("design", it) }
        s.learnedMah?.let { put("learned", it) }
        s.healthPercent?.let { put("pct", it.toDouble()) }
        s.cycleCount?.let { put("cycles", it) }
        s.technology?.let { put("tech", it) }
        put("source", s.source)
    }

    private fun fromJson(o: JSONObject) = BatterySnapshot(
        timestamp = o.getLong("ts"),
        designMah = o.optIntOrNull("design"),
        learnedMah = o.optIntOrNull("learned"),
        healthPercent = if (o.has("pct") && !o.isNull("pct")) o.getDouble("pct").toFloat() else null,
        cycleCount = o.optIntOrNull("cycles"),
        technology = if (o.has("tech") && !o.isNull("tech")) o.getString("tech") else null,
        source = o.optString("source", "")
    )

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (has(key) && !isNull(key)) getInt(key) else null

    private companion object {
        const val PREFS = "battery_health_cache"
        const val KEY_LATEST = "latest"
        const val KEY_HISTORY = "history"
        const val MAX_HISTORY = 365
    }
}

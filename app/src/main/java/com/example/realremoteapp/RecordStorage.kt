package com.example.realremoteapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ActivityRecord(
    val time: String,
    val event: String,
    val info: String
)

object RecordStorage {
    private const val PREF_NAME = "real_remote_records_pref"
    private const val KEY_DATA = "saved_records_json"

    fun saveEvent(context: Context, event: String, info: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val array = JSONArray(prefs.getString(KEY_DATA, "[]"))
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        val item = JSONObject().apply {
            put("time", now)
            put("event", event)
            put("info", info)
        }
        array.put(item)
        prefs.edit().putString(KEY_DATA, array.toString()).apply()
    }

    fun getAllEvents(context: Context): List<ActivityRecord> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val array = JSONArray(prefs.getString(KEY_DATA, "[]"))
        val output = mutableListOf<ActivityRecord>()

        for (i in array.length() - 1 downTo 0) {
            val obj = array.optJSONObject(i) ?: continue
            output.add(
                ActivityRecord(
                    time = obj.optString("time", ""),
                    event = obj.optString("event", ""),
                    info = obj.optString("info", "")
                )
            )
        }
        return output
    }

    fun clearAllEvents(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DATA, "[]")
            .apply()
    }
}


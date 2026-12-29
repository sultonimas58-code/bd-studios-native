// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

package app.bdstudios.editor.token

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** A token the app has accepted, for the history list. */
data class TokenRecord(val license: License, val activatedAt: Long, val renews: License?)

/**
 * The license and its history, kept on the phone only - no server, no
 * account. In the app's private preferences, which no other app can read.
 */
class TokenStore(context: Context) {
    private val prefs = context.getSharedPreferences("bd_license", Context.MODE_PRIVATE)

    var current: License?
        get() = prefs.getString(KEY_CURRENT, null)?.let { text ->
            try {
                License.fromJson(JSONObject(text))
            } catch (_: Exception) {
                null
            }
        }
        set(value) {
            prefs.edit().apply { if (value == null) remove(KEY_CURRENT) else putString(KEY_CURRENT, value.toJson().toString()) }.apply()
        }

    /** The newest time the app saw, in epoch seconds: a clock set back does not add time. */
    var lastSeen: Long
        get() = prefs.getLong(KEY_SEEN, 0L)
        set(value) {
            if (value > lastSeen) prefs.edit().putLong(KEY_SEEN, value).apply()
        }

    fun history(): List<TokenRecord> = try {
        val array = JSONArray(prefs.getString(KEY_HISTORY, "[]"))
        (0 until array.length()).mapNotNull { i ->
            try {
                val o = array.getJSONObject(i)
                TokenRecord(
                    License.fromJson(o.getJSONObject("lic")),
                    o.optLong("at", 0L),
                    if (o.has("renews")) License.fromJson(o.getJSONObject("renews")) else null,
                )
            } catch (_: Exception) {
                null
            }
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun addHistory(record: TokenRecord) {
        val list = (listOf(record) + history()).take(MAX_HISTORY)
        val array = JSONArray()
        list.forEach { r ->
            array.put(JSONObject().put("lic", r.license.toJson()).put("at", r.activatedAt).apply {
                if (r.renews != null) put("renews", r.renews.toJson())
            })
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    fun clearAll() = prefs.edit().clear().apply()

    private companion object {
        const val KEY_CURRENT = "current"
        const val KEY_HISTORY = "history"
        const val KEY_SEEN = "lastSeen"
        const val MAX_HISTORY = 50
    }
}

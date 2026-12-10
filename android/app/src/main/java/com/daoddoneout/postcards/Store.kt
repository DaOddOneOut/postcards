package com.daoddoneout.postcards

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import org.json.JSONObject
import java.io.File

/** What the widget shows. The web app pushes this through the bridge; the inbox worker adds to it. */
object Store {
    private const val PREFS = "postcards"
    const val BASE = "https://daoddoneout.github.io/postcards/"

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun save(c: Context, json: String) {
        val o = try { JSONObject(json) } catch (e: Exception) { return }
        val e = prefs(c).edit()
        e.putInt("newCount", o.optInt("newCount"))
        e.putString("newFrom", o.optString("newFrom"))
        e.putString("newId", o.optString("newId"))
        e.putLong("lockAt", o.optLong("lockAt"))
        e.putString("lockFrom", o.optString("lockFrom"))
        e.putString("lockId", o.optString("lockId"))
        e.putString("lastFrom", o.optString("lastFrom"))
        e.putString("lastId", o.optString("lastId"))
        // The app just looked at the inbox, so anything waiting there is now in the mailbox.
        e.putInt("pending", 0)
        o.optJSONObject("auth")?.let { a ->
            e.putString("uid", a.optString("uid"))
            e.putString("refresh", a.optString("refresh"))
            e.putString("apiKey", a.optString("apiKey"))
            e.putString("project", a.optString("project"))
        }
        e.apply()
        writeThumb(c, "new", o.optString("newThumb"))
        writeThumb(c, "lock", o.optString("lockThumb"))
        writeThumb(c, "last", o.optString("lastThumb"))
    }

    private fun writeThumb(c: Context, name: String, dataUrl: String) {
        val f = File(c.filesDir, "thumb_$name.jpg")
        if (dataUrl.isBlank()) { f.delete(); return }
        try {
            val b64 = dataUrl.substringAfter("base64,", "")
            if (b64.isEmpty()) return
            f.writeBytes(Base64.decode(b64, Base64.DEFAULT))
        } catch (e: Exception) { /* keep the old one */ }
    }

    fun thumb(c: Context, name: String): Bitmap? {
        val f = File(c.filesDir, "thumb_$name.jpg")
        if (!f.exists()) return null
        return try {
            val o = BitmapFactory.Options().apply { inSampleSize = 1 }
            BitmapFactory.decodeFile(f.path, o)
        } catch (e: Exception) { null }
    }

    fun str(c: Context, k: String) = prefs(c).getString(k, "") ?: ""
    fun int(c: Context, k: String) = prefs(c).getInt(k, 0)
    fun long(c: Context, k: String) = prefs(c).getLong(k, 0L)
    fun setPending(c: Context, n: Int, from: String, ids: Set<String>) {
        prefs(c).edit().putInt("pending", n).putString("pendingFrom", from).putStringSet("notified", ids).apply()
    }
    fun notified(c: Context): Set<String> = prefs(c).getStringSet("notified", emptySet()) ?: emptySet()
}

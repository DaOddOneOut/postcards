package com.daoddoneout.postcards

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/** Every ~30 minutes: peek at the inbox in Firestore, update the widget, and notify about new cards. */
class InboxWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {

    companion object {
        fun schedule(c: Context) {
            val req = PeriodicWorkRequestBuilder<InboxWorker>(30, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(c).enqueueUniquePeriodicWork("inbox", ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }

    override fun doWork(): Result {
        val c = applicationContext
        val uid = Store.str(c, "uid"); val refresh = Store.str(c, "refresh")
        val key = Store.str(c, "apiKey"); val project = Store.str(c, "project")
        if (uid.isBlank() || refresh.isBlank() || key.isBlank() || project.isBlank()) { PostcardsWidget.refreshAll(c); return Result.success() }
        return try {
            val token = idToken(key, refresh)
            val url = "https://firestore.googleapis.com/v1/projects/$project/databases/(default)/documents/inbox/$uid/cards?pageSize=50"
            val con = (URL(url).openConnection() as HttpURLConnection).apply {
                setRequestProperty("Authorization", "Bearer $token"); connectTimeout = 15000; readTimeout = 15000
            }
            val body = con.inputStream.bufferedReader().readText()
            val docs = JSONObject(body).optJSONArray("documents")
            val ids = mutableSetOf<String>(); var from = ""
            if (docs != null) for (i in 0 until docs.length()) {
                val d = docs.getJSONObject(i)
                ids.add(d.optString("name").substringAfterLast('/'))
                if (from.isEmpty()) from = d.optJSONObject("fields")?.optJSONObject("from")?.optString("stringValue") ?: ""
            }
            val fresh = ids - Store.notified(c)
            Store.setPending(c, ids.size, from, ids)
            if (fresh.isNotEmpty()) notifyNew(c, fresh.size, from)
            PostcardsWidget.refreshAll(c)
            Result.success()
        } catch (e: Exception) {
            PostcardsWidget.refreshAll(c)
            Result.retry()
        }
    }

    private fun idToken(key: String, refresh: String): String {
        val con = (URL("https://securetoken.googleapis.com/v1/token?key=$key").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true; connectTimeout = 15000; readTimeout = 15000
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        }
        con.outputStream.use { it.write(("grant_type=refresh_token&refresh_token=" + URLEncoder.encode(refresh, "UTF-8")).toByteArray()) }
        return JSONObject(con.inputStream.bufferedReader().readText()).getString("id_token")
    }

    private fun notifyNew(c: Context, n: Int, from: String) {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("cards", "New postcards", NotificationManager.IMPORTANCE_DEFAULT))
        val pi = PendingIntent.getActivity(c, 7, MainActivity.intentFor(c, "#mailbox"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val who = from.ifBlank { "someone" }
        val n2 = NotificationCompat.Builder(c, "cards")
            .setSmallIcon(R.drawable.ic_stat_card)
            .setContentTitle(if (n > 1) "$n new postcards ✉️" else "New postcard from $who ✉️")
            .setContentText("Tap to open your mailbox")
            .setContentIntent(pi).setAutoCancel(true).build()
        NotificationManagerCompat.from(c).notify(11, n2)
    }
}

package com.daoddoneout.postcards

import android.app.Activity
import android.content.Intent
import android.util.Base64
import android.webkit.JavascriptInterface
import androidx.core.content.FileProvider
import java.io.File

/** Exposed to the web app as window.PostcardsAndroid */
class Bridge(private val act: Activity) {

    @JavascriptInterface
    fun update(json: String) {
        val app = act.applicationContext
        if (Store.save(app, json)) PostcardsWidget.refreshAll(app)
    }

    @JavascriptInterface
    fun share(text: String, url: String) {
        act.runOnUiThread {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "$text\n$url")
            }
            act.startActivity(Intent.createChooser(send, "Send your postcard"))
        }
    }

    @JavascriptInterface
    fun shareImage(dataUrl: String, name: String) {
        try {
            val dir = File(act.cacheDir, "shared").apply { mkdirs() }
            val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "").ifBlank { "postcard.png" }
            val f = File(dir, safe)
            f.writeBytes(Base64.decode(dataUrl.substringAfter("base64,"), Base64.DEFAULT))
            val uri = FileProvider.getUriForFile(act, "com.daoddoneout.postcards.files", f)
            act.runOnUiThread {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                act.startActivity(Intent.createChooser(send, "Save or share your postcard"))
            }
        } catch (e: Exception) { /* ignore */ }
    }

    @JavascriptInterface
    fun close() { act.runOnUiThread { act.finish() } }

    @JavascriptInterface
    fun openApp(hash: String) {
        act.runOnUiThread {
            act.startActivity(MainActivity.intentFor(act, hash).putExtra("reload", true))
            act.finish()
        }
    }

    /** Opens the Google sign-in page in the phone's browser (only that page). */
    @JavascriptInterface
    fun openSignIn(url: String) {
        if (!url.startsWith("https://daoddoneout.github.io/pc-signin/")) return
        act.runOnUiThread {
            try {
                act.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE))
            } catch (e: Exception) { }
        }
    }

    /** Hands the waiting Google sign-in result to the web app once. */
    @JavascriptInterface
    fun takeAuth(): String { val v = MainActivity.pendingAuth ?: ""; MainActivity.pendingAuth = null; return v }

    @JavascriptInterface
    fun isApp(): Boolean = true
}

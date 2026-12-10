package com.daoddoneout.postcards

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient

object Web {
    @SuppressLint("SetJavaScriptEnabled")
    fun setup(act: Activity, wv: WebView, transparent: Boolean) {
        val s = wv.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.databaseEnabled = true
        s.mediaPlaybackRequiresUserGesture = false
        s.cacheMode = WebSettings.LOAD_DEFAULT
        s.userAgentString = s.userAgentString + " PostcardsAndroid/1"
        if (transparent) wv.setBackgroundColor(Color.TRANSPARENT)
        wv.addJavascriptInterface(Bridge(act), "PostcardsAndroid")
        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean {
                val u = req.url
                val ours = u.host == "daoddoneout.github.io" && (u.path ?: "").startsWith("/postcards")
                val fb = (u.host ?: "").let { it.endsWith("firebaseapp.com") || it.endsWith("gstatic.com") || it.endsWith("googleapis.com") }
                if (ours || fb) return false
                try { act.startActivity(Intent(Intent.ACTION_VIEW, u)) } catch (e: Exception) {}
                return true
            }
        }
    }

    fun urlFor(hash: String?, data: Uri?): String {
        if (data != null && data.host == "daoddoneout.github.io") return data.toString()
        val h = hash?.takeIf { it.startsWith("#") } ?: "#write"
        return Store.BASE + h
    }
}

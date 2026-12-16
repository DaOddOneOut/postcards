package com.daoddoneout.postcards

import android.app.Activity
import android.os.Bundle
import android.webkit.WebView

/** Floats a small "quick card" sheet over the home screen. */
class QuickWriteActivity : Activity() {
    private lateinit var web: WebView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        setContentView(padForBars(this, web))
        Web.setup(this, web, true)
        val to = intent.getStringExtra("to").orEmpty()
        web.loadUrl(Store.BASE + "#quick" + (if (to.isNotBlank()) "/" + android.net.Uri.encode(to) else ""))
    }
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { finish() }
    override fun onDestroy() { web.destroy(); super.onDestroy() }
}

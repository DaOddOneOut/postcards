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
        setContentView(web)
        Web.setup(this, web, true)
        web.loadUrl(Store.BASE + "#quick")
    }
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { finish() }
    override fun onDestroy() { web.destroy(); super.onDestroy() }
}

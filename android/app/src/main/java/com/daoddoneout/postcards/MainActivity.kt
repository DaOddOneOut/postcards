package com.daoddoneout.postcards

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var fileCb: ValueCallback<Array<Uri>>? = null
    private var pendingMic: PermissionRequest? = null

    companion object {
        private const val PICK = 41
        private const val MIC = 42
        private const val NOTIF = 43
        /** Google sign-in result waiting for the web app to pick up (JSON or null). */
        @Volatile var pendingAuth: String? = null
        private val SAFE = Regex("^[A-Za-z0-9._%-]{1,4096}$")

        /** True if this intent was the Google sign-in hand-back; stores it for the web app. */
        fun takeAuthIntent(i: Intent?): Boolean {
            val d = i?.data ?: return false
            if (d.scheme != "postcards" || d.host != "gauth") return false
            val t = d.getQueryParameter("t") ?: return true
            val st = d.getQueryParameter("s") ?: return true
            if (!SAFE.matches(t) || !SAFE.matches(st)) return true
            pendingAuth = org.json.JSONObject().put("t", t).put("s", st).toString()
            return true
        }

        fun intentFor(c: Context, hash: String) = Intent(c, MainActivity::class.java)
            .putExtra("hash", hash)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        setContentView(padForBars(this, web))
        Web.setup(this, web, false)
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(v: WebView, cb: ValueCallback<Array<Uri>>, p: FileChooserParams): Boolean {
                fileCb?.onReceiveValue(null)
                fileCb = cb
                return try { startActivityForResult(p.createIntent(), PICK); true } catch (e: Exception) { fileCb = null; false }
            }
            override fun onPermissionRequest(req: PermissionRequest) {
                runOnUiThread {
                    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) req.grant(req.resources)
                    else { pendingMic = req; requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), MIC) }
                }
            }
        }
        if (savedInstanceState != null) web.restoreState(savedInstanceState)
        else if (takeAuthIntent(intent)) web.loadUrl(Web.urlFor("#mailbox", null))
        else web.loadUrl(Web.urlFor(intent.getStringExtra("hash"), intent.data))
        InboxWorker.schedule(this)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), NOTIF)
        }
    }

    override fun onNewIntent(i: Intent) {
        super.onNewIntent(i)
        setIntent(i)
        if (takeAuthIntent(i)) { web.evaluateJavascript("window.takeAppAuth&&takeAppAuth()", null); return }
        val data = i.data
        val hash = i.getStringExtra("hash")
        if (data != null) web.loadUrl(Web.urlFor(null, data))
        else if (hash != null) {
            val reload = if (i.getBooleanExtra("reload", false)) "window.reloadState&&reloadState(true);" else ""
            web.evaluateJavascript(reload + "location.hash=" + org.json.JSONObject.quote(hash), null)
        }
    }

    override fun onResume() {
        super.onResume()
        web.evaluateJavascript("window.reloadState&&reloadState(false);window.checkInbox&&checkInbox(true)", null)
    }

    override fun onSaveInstanceState(out: Bundle) { super.onSaveInstanceState(out); web.saveState(out) }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Let the page close a sheet or card first; only then go back / leave.
        web.evaluateJavascript("window.handleBack?handleBack():false") { r ->
            if (r != "true") { if (web.canGoBack()) web.goBack() else finish() }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        if (req == PICK) {
            fileCb?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data))
            fileCb = null
            return
        }
        super.onActivityResult(req, res, data)
    }

    override fun onRequestPermissionsResult(req: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(req, perms, res)
        if (req == MIC) {
            val ok = res.isNotEmpty() && res[0] == PackageManager.PERMISSION_GRANTED
            pendingMic?.let { if (ok) it.grant(it.resources) else it.deny() }
            pendingMic = null
        }
    }
}

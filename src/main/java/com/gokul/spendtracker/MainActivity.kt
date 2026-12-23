package com.gokul.spendtracker
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.os.Bundle
import org.json.JSONArray
import org.json.JSONObject
import android.provider.Settings
import android.webkit.*
import androidx.webkit.WebViewAssetLoader

class MainActivity : Activity() {
    private lateinit var wv: WebView
    inner class Bridge {
        @JavascriptInterface fun getAll(): String = Store.all(this@MainActivity)
        @JavascriptInterface fun scan(): String = Store.scan(this@MainActivity)
        @JavascriptInterface fun status(): String = JSONObject()
            .put("sms", checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED)
            .put("recv", checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED)
            .put("listener", enabled("enabled_notification_listeners"))
            .put("access", enabled("enabled_accessibility_services"))
            .put("count", JSONArray(Store.all(this@MainActivity)).length()).toString()
        @JavascriptInterface fun openSettings(w: String) = runOnUiThread {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        wv = WebView(this); setContentView(wv)
        val loader = WebViewAssetLoader.Builder().addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        wv.settings.javaScriptEnabled = true; wv.settings.domStorageEnabled = true
        wv.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest) = loader.shouldInterceptRequest(r.url)
        }
        wv.addJavascriptInterface(Bridge(), "Android")
        wv.loadUrl("https://appassets.androidplatform.net/assets/index.html")
        val p = mutableListOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
        if (Build.VERSION.SDK_INT >= 33) p.add(Manifest.permission.POST_NOTIFICATIONS)
        requestPermissions(p.toTypedArray(), 1)
    }

    private var askedL = false
    private var askedA = false
    private fun enabled(key: String) = Settings.Secure.getString(contentResolver, key)?.contains(packageName) == true

    // 1) Notification access (payment alerts)  2) Accessibility (reads the Note on the payment details screen)
    private fun nextSetup() {
        if (!enabled("enabled_notification_listeners")) {
            if (!askedL) { askedL = true; startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
            return
        }
        if (!enabled("enabled_accessibility_services") && !askedA) { askedA = true; startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
    }

    override fun onRequestPermissionsResult(c: Int, p: Array<out String>, r: IntArray) {
        if (checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) Thread { Store.backfill(this) }.start()
        nextSetup()
    }

    override fun onResume() { super.onResume(); wv.evaluateJavascript("window.syncNative&&syncNative()", null); nextSetup() }
}

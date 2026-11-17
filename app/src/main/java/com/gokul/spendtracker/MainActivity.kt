package com.gokul.spendtracker
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.webkit.*
import androidx.webkit.WebViewAssetLoader

class MainActivity : Activity() {
    private lateinit var wv: WebView
    inner class Bridge { @JavascriptInterface fun getAll(): String = Store.all(this@MainActivity) }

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

    override fun onRequestPermissionsResult(c: Int, p: Array<out String>, r: IntArray) {
        if (checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) Thread { Store.backfill(this) }.start()
        val on = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")?.contains(packageName) == true
        if (!on) startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) // enable "Spend Tracker" here
    }

    override fun onResume() { super.onResume(); wv.evaluateJavascript("window.syncNative&&syncNative()", null) }
}

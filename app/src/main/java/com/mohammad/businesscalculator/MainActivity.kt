package com.mohammad.businesscalculator

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.widget.Toast
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient

class MainActivity : Activity() {

    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val url = request.url.toString()
                if (url.startsWith("mailto:")) {
                    return try {
                        startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(url)))
                        true
                    } catch (e: Exception) {
                        try {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, url)
                            }
                            startActivity(Intent.createChooser(share, "হিসাব পাঠান"))
                            true
                        } catch (e2: Exception) {
                            false
                        }
                    }
                }
                return false
            }
        }

        val settings: WebSettings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.setSupportZoom(false)
        settings.builtInZoomControls = false
        settings.displayZoomControls = false

        webView.addJavascriptInterface(PopupBridge(), "Android")
        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")
    }

    inner class PopupBridge {
        @JavascriptInterface
        fun startSplit() {
            runOnUiThread {
                val packages = listOf("com.whatsapp.w4b", "com.whatsapp")
                var launched = false
                for (pkg in packages) {
                    val intent = packageManager.getLaunchIntentForPackage(pkg)
                    if (intent != null) {
                        intent.addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                                Intent.FLAG_ACTIVITY_MULTIPLE_TASK
                        )
                        try {
                            startActivity(intent)
                            launched = true
                            break
                        } catch (e: Exception) {
                        }
                    }
                }
                Toast.makeText(
                    this@MainActivity,
                    if (launched)
                        "WhatsApp পাশে খুলেছে — calculator-ও চলবে"
                    else
                        "WhatsApp পাওয়া যায়নি",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        @JavascriptInterface
        fun startPopup() {
            runOnUiThread {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(
                        this@MainActivity,
                        "Pop-up-এর জন্য অনুমতি দিন, তারপর আবার Pop-up চাপুন",
                        Toast.LENGTH_LONG
                    ).show()
                    try {
                        startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + packageName)
                            )
                        )
                    } catch (e: Exception) {
                    }
                } else {
                    startService(Intent(this@MainActivity, PopupService::class.java))
                    Toast.makeText(
                        this@MainActivity,
                        "Pop-up calculator চালু হয়েছে",
                        Toast.LENGTH_SHORT
                    ).show()
                    moveTaskToBack(true)
                }
            }
        }
    }

    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}

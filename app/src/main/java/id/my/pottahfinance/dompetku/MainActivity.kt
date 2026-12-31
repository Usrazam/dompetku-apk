package id.my.pottahfinance.dompetku

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowInsetsControllerCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : AppCompatActivity() {

    companion object {
        private const val APP_URL = "https://pottahfinance.my.id/"
        private const val UPDATE_API_URL = "https://api.github.com/repos/Usrazam/dompetku-apk/releases/latest"
        private const val EXIT_WINDOW_MS = 2500L
    }

    private lateinit var webView: WebView
    private lateinit var exitPill: TextView
    private val uiHandler = Handler(Looper.getMainLooper())
    private var lastBackAt: Long = 0L
    @Volatile
    private var appCanGoBack: Boolean = false
    private var updateChecked: Boolean = false
    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    private inner class AndroidBridge {
        @JavascriptInterface
        fun setCanGoBack(canBack: Boolean) {
            appCanGoBack = canBack
            if (canBack) {
                lastBackAt = 0L
            }
        }
    }

    private val hidePillRunnable = Runnable {
        exitPill.animate()
            .alpha(0f)
            .translationY(-16f)
            .setDuration(180L)
            .withEndAction { exitPill.visibility = View.GONE }
            .start()
    }

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = filePathCallback
        filePathCallback = null
        if (callback == null) return@registerForActivityResult

        var uris: Array<Uri>? = null
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val data = result.data!!
            val clipData = data.clipData
            if (clipData != null && clipData.itemCount > 0) {
                uris = Array(clipData.itemCount) { i -> clipData.getItemAt(i).uri }
            } else if (data.data != null) {
                uris = arrayOf(data.data!!)
            }
        }
        callback.onReceiveValue(uris)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        window.statusBarColor = Color.parseColor("#0B283E")
        window.navigationBarColor = Color.parseColor("#0B283E")
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        webView = findViewById(R.id.web_view)
        exitPill = findViewById(R.id.exit_pill)

        setupWebView()
        setupBackPress()

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState)
        } else {
            webView.loadUrl(APP_URL)
        }

        if (!updateChecked) {
            updateChecked = true
            uiHandler.postDelayed({ checkForApkUpdate() }, 2500L)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        webView.setBackgroundColor(Color.parseColor("#0B283E"))
        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.allowFileAccess = true
        settings.allowContentAccess = true
        settings.loadsImagesAutomatically = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.setSupportZoom(false)
        settings.builtInZoomControls = false
        settings.displayZoomControls = false
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        // Hilangkan penanda "; wv" agar Google Apps Script & Google Drive berjalan mulus
        settings.userAgentString = settings.userAgentString.replace("; wv", "")

        webView.addJavascriptInterface(AndroidBridge(), "DompetKuAndroid")

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false
                val host = request.url?.host?.lowercase() ?: ""
                val isInternal = host.endsWith("pottahfinance.my.id") ||
                    host.endsWith("script.google.com") ||
                    host.endsWith("googleusercontent.com") ||
                    host.endsWith("accounts.google.com")
                if (isInternal) return false
                return try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    true
                } catch (_: Exception) {
                    false
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback
                return try {
                    val intent = fileChooserParams?.createIntent()
                        ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "image/*"
                        }
                    fileChooserLauncher.launch(intent)
                    true
                } catch (_: Exception) {
                    filePathCallback = null
                    false
                }
            }
        }
    }

    private fun setupBackPress() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (appCanGoBack) {
                    lastBackAt = 0L
                    webView.requestFocus()
                    webView.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ESCAPE))
                    webView.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ESCAPE))
                    return
                }
                val now = System.currentTimeMillis()
                if (lastBackAt > 0L && (now - lastBackAt) < EXIT_WINDOW_MS) {
                    uiHandler.removeCallbacks(hidePillRunnable)
                    finish()
                } else {
                    lastBackAt = now
                    showExitPill()
                }
            }
        })
    }

    private fun showExitPill() {
        uiHandler.removeCallbacks(hidePillRunnable)
        exitPill.animate().cancel()
        exitPill.visibility = View.VISIBLE
        exitPill.alpha = 0f
        exitPill.translationY = -16f
        exitPill.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(180L)
            .start()
        uiHandler.postDelayed(hidePillRunnable, EXIT_WINDOW_MS - 100L)
    }

    private fun checkForApkUpdate() {
        Thread {
            try {
                val currentVer = packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
                val conn = (URL(UPDATE_API_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6000
                    readTimeout = 6000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "DompetKu-Android")
                }
                if (conn.responseCode != 200) {
                    conn.disconnect()
                    return@Thread
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()

                val json = JSONObject(body)
                val latestTag = json.optString("tag_name", "").trim()
                val latestVer = latestTag.removePrefix("v").removePrefix("V")
                if (latestVer.isEmpty() || !isNewerVersion(latestVer, currentVer)) return@Thread

                var apkUrl = json.optString("html_url", "")
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            val dl = asset.optString("browser_download_url", "")
                            if (dl.isNotEmpty()) {
                                apkUrl = dl
                                break
                            }
                        }
                    }
                }
                if (apkUrl.isEmpty()) return@Thread

                uiHandler.post {
                    if (isFinishing || isDestroyed) return@post
                    AlertDialog.Builder(this)
                        .setTitle("Update DompetKu Tersedia")
                        .setMessage("Versi baru v$latestVer sudah tersedia (terpasang v$currentVer). Unduh dan pasang sekarang?")
                        .setPositiveButton("Update Sekarang") { _, _ ->
                            try {
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl)))
                            } catch (_: Exception) {}
                        }
                        .setNegativeButton("Nanti", null)
                        .show()
                }
            } catch (_: Exception) {
                // Abaikan diam-diam jika offline / gagal cek update
            }
        }.start()
    }

    private fun isNewerVersion(latest: String, current: String): Boolean {
        val lParts = latest.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val cParts = current.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(lParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val l = if (i < lParts.size) lParts[i] else 0
            val c = if (i < cParts.size) cParts[i] else 0
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    override fun onDestroy() {
        uiHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}

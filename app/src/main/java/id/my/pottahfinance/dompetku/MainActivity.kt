package id.my.pottahfinance.dompetku

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.CookieManager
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

class MainActivity : AppCompatActivity() {

    companion object {
        private const val APP_URL = "https://pottahfinance.my.id/"
        private const val EXIT_WINDOW_MS = 2500L
    }

    private lateinit var webView: WebView
    private lateinit var exitPill: TextView
    private val uiHandler = Handler(Looper.getMainLooper())
    private var lastBackAt: Long = 0L
    private var filePathCallback: ValueCallback<Array<Uri>>? = null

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

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    override fun onDestroy() {
        uiHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}

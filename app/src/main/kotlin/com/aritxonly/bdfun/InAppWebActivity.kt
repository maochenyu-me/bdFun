package com.aritxonly.bdfun

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

internal fun openInAppWebPage(context: Context, url: String) {
    val uri = Uri.parse(url)
    if (!uri.isWebPage()) return
    val intent = Intent(context, InAppWebActivity::class.java).setData(uri)
    if (context !is android.app.Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

private fun Uri.isWebPage(): Boolean = when (scheme?.lowercase()) {
    "http", "https" -> !host.isNullOrBlank()
    else -> false
}

class InAppWebActivity : ComponentActivity() {
    private var page: WebView? = null

    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent.data
        if (uri == null || !uri.isWebPage()) {
            finish()
            return
        }
        val webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                    request.isForMainFrame && !request.url.isWebPage()
            }
        }
        page = webView
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(Button(context).apply {
                text = "返回"
                setOnClickListener { onBackPressedDispatcher.onBackPressed() }
            })
            addView(webView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        }
        ViewCompat.setOnApplyWindowInsetsListener(layout) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        setContentView(layout)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack() else finish()
            }
        })
        if (savedInstanceState == null || webView.restoreState(savedInstanceState) == null) webView.loadUrl(uri.toString())
    }

    override fun onSaveInstanceState(outState: Bundle) {
        page?.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        page?.let {
            (it.parent as? ViewGroup)?.removeView(it)
            it.destroy()
        }
        page = null
        super.onDestroy()
    }
}

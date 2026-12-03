package com.aritxonly.bdfun

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.aritxonly.bdfun.ui.ActivityDiscOptions
import com.aritxonly.bdfun.ui.ActivityPageOptions
import com.aritxonly.bdfun.ui.ActivityPageSlots
import com.aritxonly.bdfun.ui.TeakActivityScaffold
import com.aritxonly.bdfun.ui.syncSystemBarIcons
import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import com.aritxonly.teak.common.chrome.isWideFoldTopBar
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults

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
    private var pageTitle by mutableStateOf("")

    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent.data
        if (uri == null || !uri.isWebPage()) {
            finish()
            return
        }
        enableEdgeToEdge()
        AppGraph.ensure(applicationContext)
        pageTitle = uri.host.orEmpty()
        val webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                    request.isForMainFrame && !request.url.isWebPage()

                override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                    pageTitle = Uri.parse(url).host.orEmpty()
                }

                override fun onPageFinished(view: WebView, url: String) {
                    if (url == view.url) updatePageTitle(view, view.title)
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onReceivedTitle(view: WebView, title: String?) = updatePageTitle(view, title)
            }
        }
        page = webView
        setContent {
            val dark = when (AppGraph.settings.darkMode) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }
            SideEffect { syncSystemBarIcons(dark) }
            InAppWebPage(webView, pageTitle, onBackPressedDispatcher::onBackPressed)
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack() else finish()
            }
        })
        val restored = savedInstanceState?.let(webView::restoreState)?.currentItem
        if (restored == null) {
            webView.loadUrl(uri.toString())
        } else {
            updatePageTitle(webView, restored.title)
        }
    }

    private fun updatePageTitle(view: WebView, title: String?) {
        pageTitle = title?.trim()?.takeIf { it.isNotEmpty() }
            ?: view.url?.let { Uri.parse(it).host }.orEmpty()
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

@Composable
private fun InAppWebPage(webView: WebView, title: String, onBack: () -> Unit) {
    TeakActivityScaffold(
        settings = AppGraph.settings,
        onBack = onBack,
        options = ActivityPageOptions(
            title = title,
            backRevealed = true,
            titleAlwaysVisible = true,
            topBarMaterialProgress = 1f,
            showScrollTop = false,
            limitContentWidth = false,
        ),
        disc = ActivityDiscOptions(showBackgroundDisc = false),
        // WebView 自己负责硬件合成，放到页面录制层外，避免重录 Chromium 帧时闪烁。
        slots = ActivityPageSlots(overlay = { InAppWebContent(webView) }),
    ) {}
}

@Composable
private fun InAppWebContent(webView: WebView) {
    val barHeight = if (isWideFoldTopBar()) TopAppBarDefaults.CollapsedHeight
        else TeakChromeDefaults.TopOverlayHeight
    AndroidView(
        factory = { webView },
        modifier = Modifier.fillMaxSize()
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(top = barHeight),
    )
}

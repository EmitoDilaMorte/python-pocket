package dev.pythonbook.pocket.book

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.webkit.WebViewAssetLoader
import dev.pythonbook.pocket.BuildConfig
import dev.pythonbook.pocket.runner.ExecResult
import dev.pythonbook.pocket.runner.SnippetRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * The reading surface: mdBook's generated site served from the APK's assets.
 *
 * Using [WebViewAssetLoader] instead of `loadDataWithBaseURL` or `file://`
 * gives the book a real HTTPS origin, which it needs for `localStorage`
 * (quiz answers, theme, search history) and for same-origin fetches.
 */
@SuppressLint("SetJavaScriptEnabled")
class BookWebView(
    context: Context,
    execute: suspend (SnippetRequest) -> ExecResult,
    onOpenSettings: () -> Unit,
    onOpenPlayground: (String) -> Unit,
    onRecordProgress: (String, Float) -> Unit,
) : WebView(context) {

    private val scope = CoroutineScope(SupervisorJob())

    private var pendingPath: String? = null
    private var pendingProgress: Float = 0f

    /** Set by the caller to show a native error surface when a page fails. */
    var onPageError: ((String) -> Unit)? = null

    init {
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            mediaPlaybackRequiresUserGesture = true
            cacheMode = WebSettings.LOAD_DEFAULT
            textZoom = 100
        }

        overScrollMode = OVER_SCROLL_NEVER

        if (BuildConfig.DEBUG) {
            setWebContentsDebuggingEnabled(true)
        }

        webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                if (BuildConfig.DEBUG) {
                    Log.d(
                        TAG,
                        "${message.messageLevel()} ${message.sourceId()}:${message.lineNumber()} ${message.message()}",
                    )
                }
                return true
            }
        }

        val assetLoader = WebViewAssetLoader.Builder()
            .setDomain(ASSET_DOMAIN)
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .build()

        webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest,
            ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)

            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest,
            ): Boolean {
                val url = request.url
                if (url.host == ASSET_DOMAIN) {
                    return false
                }
                openExternally(url)
                return true
            }

            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                restoreProgressIfNeeded(url)
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError,
            ) {
                if (request.isForMainFrame) {
                    onPageError?.invoke(error.description?.toString().orEmpty())
                }
            }
        }

        addJavascriptInterface(
            SnippetBridge(
                context = context,
                scope = scope,
                execute = execute,
                webView = { this },
                onOpenSettings = onOpenSettings,
                onOpenPlayground = onOpenPlayground,
                onRecordProgress = onRecordProgress,
            ),
            SnippetBridge.NAME,
        )
    }

    fun load(path: String, progress: Float = 0f) {
        pendingPath = path
        pendingProgress = progress
        loadUrl(BookUris.absolute(path))
    }

    fun applyTextZoom(percent: Int) {
        settings.textZoom = percent
    }

    fun destroyBook() {
        scope.cancel()
        removeJavascriptInterface(SnippetBridge.NAME)
        stopLoading()
        destroy()
    }

    private fun restoreProgressIfNeeded(url: String) {
        val path = BookUris.relative(url)
        if (path != pendingPath) {
            return
        }

        val progress = pendingProgress
        pendingPath = null
        pendingProgress = 0f

        if (progress > 0.01f) {
            evaluateJavascript(
                "window.__pocketRestore && window.__pocketRestore($progress)",
                null,
            )
        }
    }

    private fun openExternally(uri: Uri) {
        val scheme = uri.scheme.orEmpty()
        if (scheme != "http" && scheme != "https" && scheme != "mailto") {
            return
        }

        val openedInTab = runCatching {
            CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
                .launchUrl(context, uri)
        }.isSuccess

        if (!openedInTab) {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    private companion object {
        const val ASSET_DOMAIN = "appassets.androidplatform.net"
        const val TAG = "PythonPocket"
    }
}

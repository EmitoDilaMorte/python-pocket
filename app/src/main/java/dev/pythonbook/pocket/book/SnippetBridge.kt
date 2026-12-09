package dev.pythonbook.pocket.book

import android.content.Context
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebView
import dev.pythonbook.pocket.BuildConfig
import dev.pythonbook.pocket.R
import dev.pythonbook.pocket.runner.ExecFailure
import dev.pythonbook.pocket.runner.ExecResult
import dev.pythonbook.pocket.runner.SnippetRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * The only surface exposed to the book's JavaScript.
 *
 * Everything is asynchronous: `runSnippet` returns immediately and the result
 * is delivered back through `window.__pocketResolve`, which resolves the
 * promise that `pocket.js` created for that block.
 */
class SnippetBridge(
    private val context: Context,
    private val scope: CoroutineScope,
    private val execute: suspend (SnippetRequest) -> ExecResult,
    private val webView: () -> WebView?,
    private val onOpenSettings: () -> Unit,
    private val onOpenPlayground: (String) -> Unit,
    private val onRecordProgress: (String, Float) -> Unit,
) {

    @JavascriptInterface
    fun runSnippet(id: String, body: String) {
        scope.launch(Dispatchers.IO) {
            val request = SnippetRequest.fromBridgePayload(body)
            val raw = if (request == null) {
                ExecResult.failed(ExecFailure.INVALID_RESPONSE, "Unsupported code payload")
            } else {
                // Never leave the page waiting on an unexpected crash.
                runCatching { execute(request) }.getOrElse { error ->
                    ExecResult.failed(ExecFailure.PROCESS_ERROR, error.message.orEmpty())
                }
            }

            deliver(id, localize(raw))
        }
    }

    @JavascriptInterface
    fun openPlayground(code: String) {
        onOpenPlayground(code)
    }

    @JavascriptInterface
    fun saveProgress(url: String, progress: Float) {
        onRecordProgress(BookUris.relative(url), progress)
    }

    /** Diagnostics for debug builds; release builds ignore these. */
    @JavascriptInterface
    fun log(level: String, message: String) {
        if (BuildConfig.DEBUG) {
            Log.d("PythonPocket", "[js:$level] $message")
        }
    }

    @JavascriptInterface
    fun openSettings() {
        onOpenSettings()
    }

    private fun deliver(id: String, result: ExecResult) {
        val view = webView() ?: return
        val payload = JSONObject.quote(result.toJson().toString())
        val script = "window.__pocketResolve && window.__pocketResolve(${JSONObject.quote(id)}, $payload)"
        view.post { view.evaluateJavascript(script, null) }
    }

    /**
     * Turns a typed failure into the text the reader sees under the block.
     * Successful output is passed through untouched.
     */
    private fun localize(result: ExecResult): ExecResult {
        val reason = result.failure ?: return result
        val message = when (reason) {
            ExecFailure.TIMEOUT -> context.getString(R.string.execution_timeout)
            ExecFailure.INVALID_RESPONSE -> context.getString(R.string.execution_invalid_response)
            ExecFailure.TOO_LARGE -> context.getString(R.string.execution_too_large)
            ExecFailure.LOCAL_UNAVAILABLE -> context.getString(R.string.execution_local_unavailable)
            ExecFailure.PROCESS_ERROR -> context.getString(R.string.execution_process_error)
        }

        val detail = result.stderr.takeIf { it.isNotBlank() }
        return result.copy(stderr = listOfNotNull(detail, message).joinToString("\n"))
    }

    companion object {
        const val NAME = "PythonPocket"
    }
}

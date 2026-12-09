package dev.pythonbook.pocket.runner

import org.json.JSONObject

/**
 * One code block sent from the book (or the editor) to the on-device runtime.
 *
 * mdBook's own playground posts a richer payload; this app only needs the
 * source because the language is fixed by the app.
 */
data class SnippetRequest(val code: String) {

    fun codeSizeBytes(): Int = code.toByteArray(Charsets.UTF_8).size

    companion object {
        const val MAX_CODE_BYTES = 64 * 1024

        fun fromBridgePayload(payload: String): SnippetRequest? {
            val json = runCatching { JSONObject(payload) }.getOrNull() ?: return null
            val code = json.opt("code") as? String ?: return null
            if (code.isBlank()) return null
            return SnippetRequest(code)
        }
    }
}

/** Why a run could not produce a usable result. */
enum class ExecFailure {
    TIMEOUT,
    INVALID_RESPONSE,
    TOO_LARGE,
    LOCAL_UNAVAILABLE,
    PROCESS_ERROR,
}

/**
 * The response shape mdBook's playground uses. Keeping it identical means the
 * JavaScript that renders a snippet's output does not need to know whether the
 * code ran on the device or somewhere else.
 */
data class ExecResult(
    val success: Boolean,
    val stdout: String = "",
    val stderr: String = "",
    val exitDetail: String = "",
    val failure: ExecFailure? = null,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("success", success)
        put("stdout", stdout)
        put("stderr", stderr)
        put("exitDetail", exitDetail)
    }

    companion object {
        fun success(stdout: String = "", stderr: String = "") = ExecResult(
            success = true,
            stdout = stdout,
            stderr = stderr,
            exitDetail = "success",
        )

        fun failed(reason: ExecFailure, detail: String = "") = ExecResult(
            success = false,
            stderr = detail,
            exitDetail = reason.name,
            failure = reason,
        )
    }
}

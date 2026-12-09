package dev.pythonbook.pocket.playground

import java.io.File

/** One line of terminal output. */
data class TerminalLine(val text: String, val kind: Kind) {
    enum class Kind { INPUT, OUTPUT, ERROR, INFO }
}

/** A command the registry refuses, with the reason shown to the reader. */
data class Refusal(val message: String)

/**
 * What a command handler may do with its arguments.
 *
 * Handlers return an [CommandOutcome]; the session decides how to render it.
 * Nothing here touches Android APIs, so the whole sandbox is unit-testable on
 * the JVM.
 */
sealed interface CommandOutcome {
    data class Output(val lines: List<String>) : CommandOutcome
    data object Done : CommandOutcome
    data object Clear : CommandOutcome
    data class ChangeDirectory(val directory: File) : CommandOutcome
    data class Error(val message: String) : CommandOutcome
    data class Unsafe(val refusal: Refusal) : CommandOutcome

    /** Run a real process; the session streams its output and handles stdin. */
    data class Spawn(
        val command: List<String>,
        val workingDirectory: File,
        val environment: Map<String, String>,
        val timeoutMs: Long,
        val redirectTo: File? = null,
        val append: Boolean = false,
    ) : CommandOutcome

    /** Open the code editor for a file inside the playground. */
    data class Edit(val file: File) : CommandOutcome
}

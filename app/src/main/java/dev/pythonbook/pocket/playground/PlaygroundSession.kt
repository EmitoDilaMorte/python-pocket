package dev.pythonbook.pocket.playground

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * Drives one terminal. Holds the cwd, the scrollback, the history and the
 * running process, and turns text into [CommandOutcome]s.
 *
 * All the policy lives in [CommandRegistry]; this class only routes outcomes to
 * output, the editor, or a process.
 */
class PlaygroundSession(
    private val paths: PlaygroundPaths,
    private val registry: CommandRegistry,
    private val tools: CommandRegistry.ToolchainCommands,
    private val scope: CoroutineScope,
    private val limits: PlaygroundLimits = PlaygroundLimits.Default,
) {

    data class UiState(
        val cwd: File,
        val displayPath: String,
        val lines: List<TerminalLine>,
        val running: Boolean,
        val acceptsStdin: Boolean,
        val pendingEdit: File? = null,
        val history: List<String> = emptyList(),
        val editorFile: File? = null,
        val editorTitle: String = "",
        val editorText: String = "",
        val editorDirty: Boolean = false,
        val editorNotice: String? = null,
    ) {
        /** Prompt text for the current directory, e.g. `~ $` or `~/hello $`. */
        val prompt: String get() = "$displayPath $"
    }

    private val _state = MutableStateFlow(
        UiState(
            cwd = paths.root,
            displayPath = paths.display(paths.root),
            lines = listOf(
                TerminalLine("Python Pocket playground", TerminalLine.Kind.INFO),
                TerminalLine("Type `help` for the command list.", TerminalLine.Kind.INFO),
                TerminalLine("", TerminalLine.Kind.INFO),
            ),
            running = false,
            acceptsStdin = false,
        ),
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val runner = ProcessRunner()
    private var job: Job? = null
    private var history = mutableListOf<String>()
    private var historyCursor = -1

    /** Caps the scrollback so a long build cannot grow memory without bound. */
    private val maxLines = 5_000

    fun submit(input: String) {
        val line = input.trimEnd()
        if (line.isBlank()) {
            append(TerminalLine("", TerminalLine.Kind.INFO))
            return
        }

        history = history.toMutableList().apply {
            if (lastOrNull() != line) add(line)
        }
        historyCursor = -1

        append(TerminalLine("${paths.display(_state.value.cwd)} $ $line", TerminalLine.Kind.INPUT))

        when (val parsed = CommandParser.parse(line)) {
            is CommandParser.Result.Error -> {
                if (parsed.message.isNotBlank()) {
                    appendError(parsed.message)
                }
            }

            is CommandParser.Result.Ok -> dispatch(parsed.command)
        }
    }

    private fun dispatch(command: CommandParser.Parsed) {
        if (_state.value.running) {
            appendError("A command is still running. Cancel it first.")
            return
        }

        when (val reply = registry.execute(_state.value.cwd, command)) {
            is CommandRegistry.Reply.Refused -> appendError(reply.message)
            is CommandRegistry.Reply.Ok -> handle(reply.outcome, command)
        }
    }

    private fun handle(outcome: CommandOutcome, command: CommandParser.Parsed) {
        when (outcome) {
            is CommandOutcome.Output -> {
                outcome.lines.forEach { append(TerminalLine(it, TerminalLine.Kind.OUTPUT)) }
                trimScrollback()
            }

            CommandOutcome.Done -> Unit

            CommandOutcome.Clear -> _state.value = _state.value.copy(lines = emptyList())

            is CommandOutcome.ChangeDirectory -> _state.value = _state.value.copy(
                cwd = outcome.directory,
                displayPath = paths.display(outcome.directory),
            )

            is CommandOutcome.Error -> appendError(outcome.message)

            is CommandOutcome.Unsafe -> appendError(outcome.refusal.message)

            is CommandOutcome.Edit -> openEditor(outcome.file)

            is CommandOutcome.Spawn -> spawn(outcome, command)
        }
    }

    private fun spawn(outcome: CommandOutcome.Spawn, command: CommandParser.Parsed) {
        val environment = LinkedHashMap(outcome.environment).apply {
            // NAME=VALUE prefixes win over the defaults, so IGNORE_CASE=1 works.
            putAll(command.env)
        }

        _state.value = _state.value.copy(running = true, acceptsStdin = false)

        job = scope.launch(Dispatchers.IO) {
            val result = runner.run(
                command = ProcessRunner.Command(
                    argv = outcome.command,
                    workingDirectory = outcome.workingDirectory,
                    environment = environment,
                    timeoutMs = outcome.timeoutMs,
                    redirectTo = outcome.redirectTo,
                    append = outcome.append,
                ),
                maxOutputBytes = limits.maxOutputBytes,
                listener = object : ProcessRunner.Listener {
                    override fun onStdout(line: String) {
                        append(TerminalLine(line, TerminalLine.Kind.OUTPUT))
                    }

                    override fun onStderr(line: String) {
                        append(TerminalLine(line, TerminalLine.Kind.ERROR))
                    }

                    override fun onStarted() {
                        // Only offer stdin to programs that read it; showing an
                        // input box during a build would be noise.
                        val interactive = inputHint(outcome.command)
                        _state.value = _state.value.copy(running = true, acceptsStdin = interactive)
                    }
                },
            )

            when {
                result.timedOut -> appendError("Timed out. Press Cancel or run a shorter command.")
                result.cancelled -> appendError("Cancelled.")
                result.outputTruncated -> appendError("Output truncated to ${limits.maxOutputBytes / 1024} KB.")
            }

            if (result.exitCode != 0 && !result.timedOut && !result.cancelled) {
                appendError("Exited with status ${result.exitCode}.")
            }

            _state.value = _state.value.copy(running = false, acceptsStdin = false)
            trimScrollback()
        }
    }

    /**
     * A Python program may call `input()` at any point and there is no way to
     * know before it asks, so every interpreter run accepts stdin.
     */
    private fun inputHint(argv: List<String>): Boolean =
        argv.any { it.endsWith("python3") || it.endsWith("python3.14") || it.endsWith("python") }

    fun sendStdin(text: String) {
        if (!runner.writeStdin(text)) {
            appendError("The program is not reading input.")
        }
    }

    fun cancel() {
        runner.cancel()
        job?.cancel()
    }

    fun onEditFinished(file: File) {
        _state.value = _state.value.copy(pendingEdit = null)
        append(TerminalLine("Saved ${paths.display(file)}", TerminalLine.Kind.INFO))
    }

    // ------------------------------------------------------------------ editor

    /** Files offered by the editor's picker, relative to the project root. */
    data class FileEntry(val label: String, val file: File)

    /**
     * Opens [file] in the built-in editor.
     *
     * The editor is a text field, not a language server: it reads the file, lets
     * the reader type, saves on demand, and can run the project.
     */
    fun openEditor(file: File) {
        if (file.isDirectory) return

        val current = _state.value
        val previous = current.editorFile
        // Re-opening the file already in the buffer would discard the reader's
        // edits by re-reading the disk, so stay put.
        if (previous != null && previous.absolutePath == file.absolutePath) return
        // Switching files with unsaved edits used to drop them silently; with a
        // single Save button, saving on the way out is the least surprising.
        if (current.editorDirty) saveEditor()

        if (file.length() > limits.maxFileBytes) {
            appendError("${paths.display(file)} is too large to edit.")
            return
        }

        val text = runCatching { file.readText() }.getOrElse { error ->
            appendError("Could not read ${paths.display(file)}: ${error.message}")
            return
        }

        _state.value = _state.value.copy(
            editorFile = file,
            editorTitle = paths.display(file),
            editorText = text,
            editorDirty = false,
            editorNotice = null,
            pendingEdit = null,
        )
    }

    fun updateEditorText(text: String) {
        if (_state.value.editorFile == null) return
        _state.value = _state.value.copy(editorText = text, editorDirty = true, editorNotice = null)
    }

    /** Writes the buffer back to disk. Returns `true` when something was saved. */
    fun saveEditor(): Boolean {
        val file = _state.value.editorFile ?: return false
        if (!_state.value.editorDirty) return false

        val saved = runCatching { file.writeText(_state.value.editorText) }
        _state.value = if (saved.isSuccess) {
            _state.value.copy(editorDirty = false, editorNotice = "Saved")
        } else {
            _state.value.copy(editorNotice = "Could not save")
        }
        return saved.isSuccess
    }

    fun closeEditor() {
        saveEditor()
        _state.value = _state.value.copy(editorFile = null, editorTitle = "", editorText = "")
    }

    /** Saves the editor and runs the file with the on-device interpreter. */
    fun runEditor() {
        val file = _state.value.editorFile ?: return
        saveEditor()

        val relative = paths.display(file).removePrefix("~/")
        submit("python3 $relative")
    }

    /**
     * Source files under [dir], for the editor's picker.
     *
     * `target/` and hidden directories are skipped: a build produces thousands
     * of files nobody wants to open in a 13 pt text field.
     */
    fun filesForPicker(dir: File = _state.value.cwd, limit: Int = 300): List<FileEntry> {
        val results = mutableListOf<FileEntry>()
        val base = dir.canonicalFile

        fun walk(current: File, depth: Int) {
            if (depth > 6 || results.size >= limit) return
            val children = current.listFiles()?.sortedWith(
                compareBy({ !it.isDirectory }, { it.name }),
            ) ?: return

            for (child in children) {
                if (results.size >= limit) return
                if (child.isDirectory) {
                    if (child.name in ignoredDirectories || child.name.startsWith(".")) continue
                    walk(child, depth + 1)
                } else {
                    val relative = child.relativeTo(base).path.replace('\\', '/')
                    results += FileEntry(relative, child)
                }
            }
        }

        walk(base, 0)
        return results
    }

    fun openEntry(entry: FileEntry) {
        openEditor(entry.file)
    }

    /** Opens a book block in the editor as a throwaway script at the root. */
    fun openScratch(code: String) {
        val file = File(paths.root, "book-snippet.py")
        runCatching { file.writeText(code) }
        openEditor(file)
    }

    fun historyUp(): String? {
        if (history.isEmpty()) return null
        historyCursor = if (historyCursor == -1) history.lastIndex else maxOf(0, historyCursor - 1)
        return history[historyCursor]
    }

    fun historyDown(): String? {
        if (history.isEmpty() || historyCursor == -1) return null
        historyCursor = if (historyCursor >= history.lastIndex) -1 else historyCursor + 1
        return if (historyCursor == -1) "" else history[historyCursor]
    }

    fun resetToRoot() {
        _state.value = _state.value.copy(
            cwd = paths.root,
            displayPath = paths.display(paths.root),
        )
    }

    private fun append(line: TerminalLine) {
        _state.value = _state.value.copy(lines = _state.value.lines + line)
    }

    private fun appendError(message: String) {
        append(TerminalLine(message, TerminalLine.Kind.ERROR))
    }

    private fun trimScrollback() {
        val lines = _state.value.lines
        if (lines.size > maxLines) {
            _state.value = _state.value.copy(lines = lines.takeLast(maxLines))
        }
    }

    val isToolchainReady: Boolean get() = tools.isComplete

    private companion object {
        val ignoredDirectories = setOf("__pycache__", ".venv", "venv", "node_modules", "target")
    }
}

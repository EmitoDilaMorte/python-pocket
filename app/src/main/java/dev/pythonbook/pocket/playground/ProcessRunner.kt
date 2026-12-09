package dev.pythonbook.pocket.playground

import android.os.Build
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Streams a process's output and lets the reader answer prompts.
 *
 * `LocalExecutor` (the book's Run button) never writes to stdin, which is fine
 * for snippets but fatal for chapter 2's guessing game. This runner keeps
 * stdin open so `read_line()` can be answered, and reports lines as they arrive
 * instead of waiting for exit.
 */
class ProcessRunner {

    data class Command(
        val argv: List<String>,
        val workingDirectory: File,
        val environment: Map<String, String>,
        val timeoutMs: Long,
        val redirectTo: File? = null,
        val append: Boolean = false,
    )

    data class Result(
        val exitCode: Int,
        val timedOut: Boolean,
        val cancelled: Boolean,
        val outputTruncated: Boolean,
    )

    interface Listener {
        fun onStdout(line: String)
        fun onStderr(line: String)

        /** Called once the process is alive, so stdin can be enabled. */
        fun onStarted() = Unit
    }

    private var process: Process? = null
    private var cancelled = false

    /** Feeds a line to the running process's stdin. */
    fun writeStdin(line: String): Boolean {
        val process = this.process ?: return false
        return runCatching {
            process.outputStream.write((line + "\n").toByteArray())
            process.outputStream.flush()
            true
        }.getOrDefault(false)
    }

    fun closeStdin() {
        runCatching { process?.outputStream?.close() }
    }

    /** Stops the direct child and, best effort, anything it spawned. */
    @Synchronized
    fun cancel() {
        cancelled = true
        val process = process ?: return
        destroyDescendants(process)
        process.destroy()
        if (!process.waitFor(500, TimeUnit.MILLISECONDS)) {
            destroyDescendants(process, forcibly = true)
            process.destroyForcibly()
        }
    }

    /**
     * Kills children first so a wrapper process cannot leave a child behind.
     *
     * `ProcessHandle.descendants()` is Java 9 and only landed on Android in API
     * 33, while this app supports 26, so it is reached through reflection and a
     * version guard. When it is unavailable only the direct child dies.
     */
    private fun destroyDescendants(process: Process, forcibly: Boolean = false) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return
        }
        runCatching {
            val handle = Process::class.java.getMethod("toHandle").invoke(process)
            val descendants = handle.javaClass.getMethod("descendants").invoke(handle) as? java.util.stream.Stream<*>
            descendants?.forEach { child ->
                runCatching {
                    val method = child!!.javaClass.getMethod(if (forcibly) "destroyForcibly" else "destroy")
                    method.invoke(child)
                }
            }
        }
    }

    fun run(
        command: Command,
        maxOutputBytes: Int,
        listener: Listener,
    ): Result {
        cancelled = false

        val builder = ProcessBuilder(command.argv)
            .directory(command.workingDirectory)
            .redirectErrorStream(false)

        builder.environment().apply {
            clear()
            putAll(command.environment)
            put("HOME", command.workingDirectory.absolutePath)
            put("TMPDIR", command.workingDirectory.absolutePath)
        }

        val started = runCatching { builder.start() }.getOrElse { error ->
            listener.onStderr(error.message ?: "Could not start the command.")
            return Result(exitCode = -1, timedOut = false, cancelled = false, outputTruncated = false)
        }

        process = started
        listener.onStarted()

        val counter = OutputCounter(maxOutputBytes)
        val redirect = command.redirectTo
        val writer = redirect?.let { file ->
            runCatching {
                file.parentFile?.mkdirs()
                file.outputStream().buffered()
            }.getOrNull()
        }

        val outThread = Thread {
            started.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    val accepted = counter.accept(line.length + 1)
                    if (accepted) {
                        if (writer != null) {
                            runCatching {
                                writer.write(line.toByteArray())
                                writer.write('\n'.code)
                            }
                        } else {
                            listener.onStdout(line)
                        }
                    }
                }
            }
        }.apply { isDaemon = true }

        val errThread = Thread {
            started.errorStream.bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    if (counter.accept(line.length + 1)) {
                        listener.onStderr(line)
                    }
                }
            }
        }.apply { isDaemon = true }

        outThread.start()
        errThread.start()

        val finished = runCatching {
            started.waitFor(command.timeoutMs, TimeUnit.MILLISECONDS)
        }.getOrDefault(false)

        val timedOut = !finished && !cancelled
        if (!finished) {
            cancel()
        }

        runCatching { started.outputStream.close() }
        runCatching { outThread.join(2_000) }
        runCatching { errThread.join(2_000) }
        runCatching { writer?.close() }

        val exit = runCatching { started.exitValue() }.getOrDefault(-1)
        process = null

        return Result(
            exitCode = exit,
            timedOut = timedOut,
            cancelled = cancelled && !timedOut,
            outputTruncated = counter.exceeded,
        )
    }

    /** Caps total output so a runaway build cannot exhaust memory. */
    private class OutputCounter(private val limit: Int) {
        private var written = 0
        var exceeded = false
            private set

        fun accept(bytes: Int): Boolean {
            if (written + bytes > limit) {
                exceeded = true
                return false
            }
            written += bytes
            return true
        }
    }
}

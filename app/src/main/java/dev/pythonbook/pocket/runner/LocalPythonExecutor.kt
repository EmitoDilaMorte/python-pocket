package dev.pythonbook.pocket.runner

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Runs a snippet with the CPython toolchain unpacked from the APK.
 *
 * Snippets are whole programs: they are written to `main.py` in a throwaway
 * directory and executed with `python3 -B`. There is no stdin, so a snippet
 * that calls `input()` sees EOF; the playground terminal is the place for
 * interactive programs.
 */
class LocalPythonExecutor(
    private val toolchain: PythonToolchain,
    private val timeoutSeconds: Long = 30,
) {

    suspend fun execute(request: SnippetRequest): ExecResult = withContext(Dispatchers.IO) {
        toolchain.unavailableReason()?.let { reason ->
            return@withContext ExecResult.failed(ExecFailure.LOCAL_UNAVAILABLE, reason)
        }

        if (request.codeSizeBytes() > SnippetRequest.MAX_CODE_BYTES) {
            return@withContext ExecResult.failed(ExecFailure.TOO_LARGE)
        }

        toolchain.prepareDirectories()

        val job = File(toolchain.workDir, "job-${System.nanoTime()}").apply { mkdirs() }
        val source = File(job, "main.py").apply { writeText(request.code) }

        try {
            val execution = run(listOf(toolchain.python.absolutePath, "-B", source.absolutePath), job)

            when {
                execution.timedOut -> ExecResult.failed(ExecFailure.TIMEOUT)

                execution.exitCode == 0 -> ExecResult(
                    success = true,
                    stdout = execution.stdout,
                    stderr = execution.stderr.replace("${job.absolutePath}/", ""),
                    exitDetail = "Exited with status 0",
                )

                else -> ExecResult(
                    success = false,
                    stdout = execution.stdout.replace("${job.absolutePath}/", ""),
                    stderr = execution.stderr.replace("${job.absolutePath}/", ""),
                    exitDetail = "Exited with status ${execution.exitCode}",
                )
            }
        } finally {
            job.deleteRecursively()
        }
    }

    private data class ProcessOutput(
        val exitCode: Int,
        val stdout: String,
        val stderr: String,
        val timedOut: Boolean,
    )

    private fun run(command: List<String>, workingDir: File): ProcessOutput {
        val builder = ProcessBuilder(command)
            .directory(workingDir)
            .redirectErrorStream(false)

        builder.environment().apply {
            put("PATH", "${toolchain.binDir.absolutePath}:/system/bin")
            put("LD_LIBRARY_PATH", toolchain.libDir.absolutePath)
            // CPython's compiled-in prefix points at Termux's data directory;
            // PYTHONHOME relocates the standard library to the unpacked tree.
            put("PYTHONHOME", toolchain.root.absolutePath)
            put("PYTHONPATH", toolchain.stdlib.absolutePath)
            put("PYTHONDONTWRITEBYTECODE", "1")
            put("PYTHONUNBUFFERED", "1")
            put("TERM", "dumb")
            put("TMPDIR", workingDir.absolutePath)
            put("HOME", workingDir.absolutePath)
        }

        val process = builder.start()

        // Drain both pipes while the process runs so a chatty program cannot
        // fill the OS buffer and block.
        val stdout = StringBuilder()
        val stderr = StringBuilder()
        val stdoutThread = Thread { process.inputStream.bufferedReader().copyTo(StringBuilderWriter(stdout)) }
        val stderrThread = Thread { process.errorStream.bufferedReader().copyTo(StringBuilderWriter(stderr)) }
        stdoutThread.start()
        stderrThread.start()

        val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)

        if (!finished) {
            process.destroyForcibly()
            process.waitFor(2, TimeUnit.SECONDS)
            stdoutThread.join(1000)
            stderrThread.join(1000)
            return ProcessOutput(-1, stdout.toString(), stderr.toString(), timedOut = true)
        }

        stdoutThread.join(2000)
        stderrThread.join(2000)

        return ProcessOutput(
            exitCode = process.exitValue(),
            stdout = stdout.toString(),
            stderr = stderr.toString(),
            timedOut = false,
        )
    }

    /** Minimal `Writer` adapter so buffers can be filled from a thread. */
    private class StringBuilderWriter(private val builder: StringBuilder) : java.io.Writer() {
        override fun write(cbuf: CharArray, off: Int, len: Int) {
            builder.appendRange(cbuf, off, off + len)
        }

        override fun flush() = Unit
        override fun close() = Unit
    }
}

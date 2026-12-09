package dev.pythonbook.pocket.runner

import android.content.Context
import java.io.File

/**
 * Layout of the on-device CPython toolchain.
 *
 * The app targets SDK 28, which keeps the legacy behaviour that allows
 * `execve` on files the app itself wrote. That lets the Termux-built
 * interpreter be unpacked from the APK into an ordinary directory and executed
 * with its original file names and SONAMEs. See `docs/local-execution.md`.
 */
class PythonToolchain(context: Context) {

    /** Root of the unpacked toolchain. */
    val root: File = File(context.filesDir, "toolchain")

    val python: File = File(root, "bin/python3")
    val binDir: File = File(root, "bin")
    val libDir: File = File(root, "lib")

    /** The directory passed to the interpreter as `PYTHONHOME`. */
    val stdlib: File = File(root, "lib/python3.14")

    /** Where compile jobs and their outputs are written. */
    val workDir: File = File(context.cacheDir, "python-snippets")

    private val marker: File = File(root, ".version")

    /** Version recorded by the packaging script, or `null` when absent. */
    val installedVersion: String?
        get() = runCatching { marker.readText().trim() }.getOrNull()?.ifBlank { null }

    val isComplete: Boolean
        get() = python.canExecute() && stdlib.isDirectory

    fun needsInstall(expectedVersion: String): Boolean =
        installedVersion != expectedVersion || !isComplete

    fun unavailableReason(): String? = when {
        !python.exists() -> "The Python toolchain has not been installed yet."
        !stdlib.isDirectory -> "The Python standard library is missing."
        !python.canExecute() -> "The toolchain files are not executable."
        else -> null
    }

    fun prepareDirectories() {
        workDir.mkdirs()
    }

    /** Records the version after a successful unpack. */
    fun markInstalled(version: String) {
        runCatching { marker.writeText("$version\n") }
    }
}

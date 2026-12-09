package dev.pythonbook.pocket.execprobe

import android.content.Context
import android.util.Log
import dev.pythonbook.pocket.runner.LocalPythonExecutor
import dev.pythonbook.pocket.runner.PythonToolchain
import dev.pythonbook.pocket.runner.SnippetRequest
import dev.pythonbook.pocket.runner.ToolchainInstaller
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Debug-only device check for the on-device runtime.
 *
 *   adb shell am start -n dev.pythonbook.pocket/.MainActivity --ez probe true
 *   adb logcat -s PythonPocket
 */
object PythonProbe {

    private const val TAG = "PythonPocket"

    fun run(context: Context) {
        val toolchain = PythonToolchain(context)
        val installer = ToolchainInstaller(context, toolchain)

        Log.i(TAG, "probe: root=${toolchain.root}")
        Log.i(TAG, "probe: packaged=${installer.packagedVersion()} installed=${toolchain.installedVersion}")

        val installed = runBlocking { installer.ensureInstalled() }
        Log.i(
            TAG,
            "probe: install=$installed complete=${toolchain.isComplete} reason=${toolchain.unavailableReason()}",
        )

        if (!toolchain.isComplete) {
            Log.e(TAG, "probe: toolchain not usable; stopping")
            return
        }

        runProcess(
            listOf(toolchain.python.absolutePath, "--version"),
            toolchain,
            "version",
        )

        runProcess(
            listOf(
                toolchain.python.absolutePath,
                "-c",
                "import sys, collections, heapq, bisect, itertools, functools, json, typing; " +
                    "print(sys.prefix); print(sys.version)",
            ),
            toolchain,
            "stdlib",
        )

        val executor = LocalPythonExecutor(toolchain)
        val result = runBlocking {
            executor.execute(
                SnippetRequest(
                    "from collections import Counter\n" +
                        "print(Counter('amazon').most_common(2))\n" +
                        "print(sum(range(10)))",
                ),
            )
        }
        Log.i(
            TAG,
            "probe: executor success=${result.success} stdout=${result.stdout.trim()} stderr=${result.stderr.trim()}",
        )

        val project = File(context.filesDir, "projects/probe").apply { mkdirs() }
        File(project, "main.py").writeText("print('playground file ok')\n")
        runProcess(
            listOf(toolchain.python.absolutePath, "-B", File(project, "main.py").absolutePath),
            toolchain,
            "file",
        )
    }

    private fun runProcess(command: List<String>, toolchain: PythonToolchain, label: String) {
        val builder = ProcessBuilder(command).directory(toolchain.workDir.apply { mkdirs() })
        builder.environment().apply {
            put("PATH", "${toolchain.binDir.absolutePath}:/system/bin")
            put("LD_LIBRARY_PATH", toolchain.libDir.absolutePath)
            put("PYTHONHOME", toolchain.root.absolutePath)
            put("PYTHONPATH", toolchain.stdlib.absolutePath)
            put("PYTHONDONTWRITEBYTECODE", "1")
            put("PYTHONUNBUFFERED", "1")
            put("TERM", "dumb")
        }

        runCatching {
            val process = builder.start()
            val output = process.inputStream.bufferedReader().readText()
            val error = process.errorStream.bufferedReader().readText()
            val finished = process.waitFor(30, TimeUnit.SECONDS)
            if (!finished) process.destroyForcibly()
            Log.i(
                TAG,
                "probe: $label exit=${if (finished) process.exitValue() else -1} " +
                    "stdout=${output.trim()} stderr=${error.trim()}",
            )
        }.onFailure { error ->
            Log.e(TAG, "probe: $label failed: ${error.message}")
        }
    }
}

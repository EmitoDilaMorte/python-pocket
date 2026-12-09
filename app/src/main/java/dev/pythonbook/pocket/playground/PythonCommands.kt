package dev.pythonbook.pocket.playground

import dev.pythonbook.pocket.runner.PythonToolchain
import java.io.File

/** Adapts [PythonToolchain] to what the playground needs. */
class PythonCommands(private val toolchain: PythonToolchain) :
    CommandRegistry.ToolchainCommands {

    override val python: File get() = toolchain.python
    override val binDir: File get() = toolchain.binDir
    override val libDir: File get() = toolchain.libDir
    override val home: File get() = toolchain.root
    override val isComplete: Boolean get() = toolchain.isComplete
}

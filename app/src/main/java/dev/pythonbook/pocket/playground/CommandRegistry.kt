package dev.pythonbook.pocket.playground

import java.io.File

/**
 * The command set, and the argument shapes each command accepts.
 *
 * Two rules keep the terminal honest:
 *
 *  - a command declares the *shapes* of arguments it allows, so `rm -rf /` is
 *    rejected because absolute paths are not a valid shape, not because of a
 *    string match;
 *  - `pip` is refused with an explanation: the playground is offline and ships
 *    only the standard library.
 *
 * There is no shell behind this. Every command is implemented here or handed to
 * [CommandOutcome.Spawn] with an explicit argv.
 */
class CommandRegistry(
    private val paths: PlaygroundPaths,
    private val toolchain: ToolchainCommands,
    private val limits: PlaygroundLimits = PlaygroundLimits.Default,
) {

    /** Commands a process may be launched for, mapped to their binary. */
    interface ToolchainCommands {
        val python: File
        val binDir: File
        val libDir: File
        val home: File
        val isComplete: Boolean
    }

    sealed interface Reply {
        data class Ok(val outcome: CommandOutcome) : Reply
        data class Refused(val message: String) : Reply
    }

    fun execute(cwd: File, command: CommandParser.Parsed): Reply {
        if (command.args.size > limits.maxArguments) {
            return Reply.Refused("Too many arguments (limit ${limits.maxArguments}).")
        }
        if (command.args.any { it.length > limits.maxArgumentLength }) {
            return Reply.Refused("An argument is too long (limit ${limits.maxArgumentLength} characters).")
        }

        return when (command.name) {
            "help" -> Reply.Ok(help())
            "clear" -> Reply.Ok(CommandOutcome.Clear)
            "pwd" -> Reply.Ok(CommandOutcome.Output(listOf(paths.display(cwd))))
            "ls" -> Reply.Ok(list(cwd, command.args))
            "cd" -> Reply.Ok(cd(cwd, command.args))
            "cat" -> Reply.Ok(cat(cwd, command.args))
            "mkdir" -> Reply.Ok(mkdir(cwd, command.args))
            "touch" -> Reply.Ok(touch(cwd, command.args))
            "rm" -> Reply.Ok(rm(cwd, command.args))
            "cp" -> Reply.Ok(copy(cwd, command.args))
            "mv" -> Reply.Ok(move(cwd, command.args))
            "code" -> Reply.Ok(code(cwd, command.args))
            "python", "python3" -> python(cwd, command)
            "pip", "pip3" -> Reply.Refused(
                "This playground is offline and ships only the Python standard library. " +
                    "Third-party packages are not available.",
            )
            else -> Reply.Refused(
                "`${command.name}` is not available in this playground. Type `help` for the list.",
            )
        }
    }

    // ---------------------------------------------------------------- builtins

    private fun help(): CommandOutcome {
        val lines = mutableListOf(
            "Python Pocket playground",
            "",
            "Files      ls  cd  pwd  cat  mkdir  touch  rm  cp  mv",
            "Python     python  python3  code",
            "Terminal   help  clear",
            "",
            "Run a file with `python3 main.py`, a one-liner with `python3 -c \"...\"`,",
            "or bare `python3` for an interactive session. Programs that call",
            "`input()` can be answered in the prompt below the terminal.",
            "",
            "Every path is relative to ~ (the playground root). Absolute paths,",
            "pipes, globbing, variables and `;` are refused on purpose: this is a",
            "small sandbox, not a shell.",
        )
        if (!toolchain.isComplete) {
            lines += ""
            lines += "The Python toolchain is not installed in this build."
        }
        return CommandOutcome.Output(lines)
    }

    private fun list(cwd: File, args: List<String>): CommandOutcome {
        val target = when (args.size) {
            0 -> cwd
            1 -> when (val resolution = paths.resolve(cwd, args[0])) {
                is PlaygroundPaths.Resolution.Inside -> resolution.file
                PlaygroundPaths.Resolution.Escapes -> return CommandOutcome.Unsafe(refuseEscape(args[0]))
                PlaygroundPaths.Resolution.Invalid -> return CommandOutcome.Error("Not a valid path: ${args[0]}")
            }

            else -> return CommandOutcome.Error("Usage: ls [path]")
        }

        val children = target.listFiles()
            ?: return CommandOutcome.Error("Not a directory: ${paths.display(target)}")

        if (children.isEmpty()) {
            return CommandOutcome.Output(emptyList())
        }

        val lines = children.sortedWith(compareBy({ !it.isDirectory }, { it.name })).map { child ->
            val suffix = if (child.isDirectory) "/" else ""
            val size = if (child.isDirectory) "" else "  ${humanSize(child.length())}"
            child.name + suffix + size
        }
        return CommandOutcome.Output(lines)
    }

    private fun cd(cwd: File, args: List<String>): CommandOutcome {
        if (args.size > 1) {
            return CommandOutcome.Error("Usage: cd [path]")
        }
        val token = args.firstOrNull() ?: return CommandOutcome.ChangeDirectory(paths.root)

        return when (val resolution = paths.resolve(cwd, token)) {
            is PlaygroundPaths.Resolution.Inside -> {
                val target = resolution.file
                when {
                    !target.exists() -> CommandOutcome.Error("No such directory: ${paths.display(target)}")
                    !target.isDirectory -> CommandOutcome.Error("Not a directory: ${paths.display(target)}")
                    else -> CommandOutcome.ChangeDirectory(target)
                }
            }

            PlaygroundPaths.Resolution.Escapes -> CommandOutcome.Unsafe(refuseEscape(token))
            PlaygroundPaths.Resolution.Invalid -> CommandOutcome.Error("Not a valid path: $token")
        }
    }

    private fun cat(cwd: File, args: List<String>): CommandOutcome {
        if (args.isEmpty()) {
            return CommandOutcome.Error("Usage: cat <file>")
        }
        val builder = StringBuilder()
        for (arg in args) {
            val file = when (val resolution = paths.resolve(cwd, arg)) {
                is PlaygroundPaths.Resolution.Inside -> resolution.file
                PlaygroundPaths.Resolution.Escapes -> return CommandOutcome.Unsafe(refuseEscape(arg))
                PlaygroundPaths.Resolution.Invalid -> return CommandOutcome.Error("Not a valid path: $arg")
            }

            if (!file.exists()) return CommandOutcome.Error("No such file: ${paths.display(file)}")
            if (file.isDirectory) return CommandOutcome.Error("Is a directory: ${paths.display(file)}")
            if (file.length() > limits.maxFileBytes) {
                return CommandOutcome.Error("${paths.display(file)} is too large to show.")
            }

            builder.append(file.readText())
            if (!builder.endsWith("\n")) builder.append('\n')
        }
        return CommandOutcome.Output(builder.trimEnd('\n').lines())
    }

    private fun mkdir(cwd: File, args: List<String>): CommandOutcome {
        if (args.isEmpty()) return CommandOutcome.Error("Usage: mkdir <directory>...")

        for (arg in args) {
            val file = when (val resolution = paths.resolve(cwd, arg)) {
                is PlaygroundPaths.Resolution.Inside -> resolution.file
                PlaygroundPaths.Resolution.Escapes -> return CommandOutcome.Unsafe(refuseEscape(arg))
                PlaygroundPaths.Resolution.Invalid -> return CommandOutcome.Error("Not a valid path: $arg")
            }

            if (!file.mkdirs() && !file.isDirectory) {
                return CommandOutcome.Error("Could not create ${paths.display(file)}")
            }
        }
        return CommandOutcome.Done
    }

    private fun touch(cwd: File, args: List<String>): CommandOutcome {
        if (args.isEmpty()) return CommandOutcome.Error("Usage: touch <file>...")

        for (arg in args) {
            val file = when (val resolution = paths.resolve(cwd, arg)) {
                is PlaygroundPaths.Resolution.Inside -> resolution.file
                PlaygroundPaths.Resolution.Escapes -> return CommandOutcome.Unsafe(refuseEscape(arg))
                PlaygroundPaths.Resolution.Invalid -> return CommandOutcome.Error("Not a valid path: $arg")
            }

            runCatching {
                file.parentFile?.mkdirs()
                if (file.exists()) file.setLastModified(System.currentTimeMillis()) else file.createNewFile()
            }.onFailure { return CommandOutcome.Error("Could not touch ${paths.display(file)}") }
        }
        return CommandOutcome.Done
    }

    private fun rm(cwd: File, args: List<String>): CommandOutcome {
        if (args.isEmpty()) return CommandOutcome.Error("Usage: rm [-r] <path>...")

        var recursive = false
        val targets = mutableListOf<String>()
        for (arg in args) {
            when {
                arg == "-r" || arg == "-rf" || arg == "-fr" -> recursive = true
                arg.startsWith("-") -> return CommandOutcome.Error("Unknown option: $arg")
                else -> targets += arg
            }
        }

        if (targets.isEmpty()) return CommandOutcome.Error("Usage: rm [-r] <path>...")

        for (target in targets) {
            val file = when (val resolution = paths.resolve(cwd, target)) {
                is PlaygroundPaths.Resolution.Inside -> resolution.file
                PlaygroundPaths.Resolution.Escapes -> return CommandOutcome.Unsafe(refuseEscape(target))
                PlaygroundPaths.Resolution.Invalid -> return CommandOutcome.Error("Not a valid path: $target")
            }

            if (paths.isRoot(file)) {
                return CommandOutcome.Unsafe(
                    Refusal("Refusing to delete the playground root. Delete individual projects instead."),
                )
            }
            if (!file.exists()) {
                return CommandOutcome.Error("No such file or directory: ${paths.display(file)}")
            }
            if (file.isDirectory && !recursive) {
                return CommandOutcome.Error("${paths.display(file)} is a directory. Use rm -r.")
            }

            if (!file.deleteRecursively()) {
                return CommandOutcome.Error("Could not delete ${paths.display(file)}")
            }
        }
        return CommandOutcome.Done
    }

    private fun copy(cwd: File, args: List<String>): CommandOutcome {
        if (args.size != 2) return CommandOutcome.Error("Usage: cp <source> <destination>")

        val source = when (val resolution = paths.resolve(cwd, args[0])) {
            is PlaygroundPaths.Resolution.Inside -> resolution.file
            PlaygroundPaths.Resolution.Escapes -> return CommandOutcome.Unsafe(refuseEscape(args[0]))
            PlaygroundPaths.Resolution.Invalid -> return CommandOutcome.Error("Not a valid path: ${args[0]}")
        }
        val destination = when (val resolution = paths.resolve(cwd, args[1])) {
            is PlaygroundPaths.Resolution.Inside -> resolution.file
            PlaygroundPaths.Resolution.Escapes -> return CommandOutcome.Unsafe(refuseEscape(args[1]))
            PlaygroundPaths.Resolution.Invalid -> return CommandOutcome.Error("Not a valid path: ${args[1]}")
        }

        if (!source.exists()) return CommandOutcome.Error("No such file: ${paths.display(source)}")
        if (source.isDirectory) return CommandOutcome.Error("Copying directories is not supported yet.")

        return runCatching {
            destination.parentFile?.mkdirs()
            source.copyTo(destination, overwrite = true)
            CommandOutcome.Done
        }.getOrElse { CommandOutcome.Error("Could not copy: ${it.message}") }
    }

    private fun move(cwd: File, args: List<String>): CommandOutcome {
        if (args.size != 2) return CommandOutcome.Error("Usage: mv <source> <destination>")

        val source = when (val resolution = paths.resolve(cwd, args[0])) {
            is PlaygroundPaths.Resolution.Inside -> resolution.file
            PlaygroundPaths.Resolution.Escapes -> return CommandOutcome.Unsafe(refuseEscape(args[0]))
            PlaygroundPaths.Resolution.Invalid -> return CommandOutcome.Error("Not a valid path: ${args[0]}")
        }
        val destination = when (val resolution = paths.resolve(cwd, args[1])) {
            is PlaygroundPaths.Resolution.Inside -> resolution.file
            PlaygroundPaths.Resolution.Escapes -> return CommandOutcome.Unsafe(refuseEscape(args[1]))
            PlaygroundPaths.Resolution.Invalid -> return CommandOutcome.Error("Not a valid path: ${args[1]}")
        }

        if (!source.exists()) return CommandOutcome.Error("No such file: ${paths.display(source)}")

        return runCatching {
            destination.parentFile?.mkdirs()
            if (source.renameTo(destination)) {
                CommandOutcome.Done
            } else {
                source.copyTo(destination, overwrite = true)
                source.deleteRecursively()
                CommandOutcome.Done
            }
        }.getOrElse { CommandOutcome.Error("Could not move: ${it.message}") }
    }

    private fun code(cwd: File, args: List<String>): CommandOutcome {
        val token = args.firstOrNull() ?: return CommandOutcome.Error("Usage: code <file>")
        if (args.size > 1) return CommandOutcome.Error("Usage: code <file>")

        val file = when (val resolution = paths.resolve(cwd, token)) {
            is PlaygroundPaths.Resolution.Inside -> resolution.file
            PlaygroundPaths.Resolution.Escapes -> return CommandOutcome.Unsafe(refuseEscape(token))
            PlaygroundPaths.Resolution.Invalid -> return CommandOutcome.Error("Not a valid path: $token")
        }

        if (file.isDirectory) return CommandOutcome.Error("${paths.display(file)} is a directory.")
        runCatching {
            file.parentFile?.mkdirs()
            if (!file.exists()) file.createNewFile()
        }.onFailure { return CommandOutcome.Error("Could not create ${paths.display(file)}") }

        return CommandOutcome.Edit(file)
    }

    // ----------------------------------------------------------------- python

    private fun python(cwd: File, command: CommandParser.Parsed): Reply {
        if (!toolchain.isComplete) {
            return Reply.Refused("The Python toolchain is not installed in this build.")
        }

        val args = command.args

        // Bare interpreter: an interactive session. The terminal keeps stdin
        // open so `input()` can be answered from the prompt below it.
        if (args.isEmpty()) {
            return Reply.Ok(
                CommandOutcome.Spawn(
                    command = listOf(toolchain.python.absolutePath, "-B"),
                    workingDirectory = cwd,
                    environment = baseEnvironment(),
                    timeoutMs = limits.runTimeoutMs,
                ),
            )
        }

        // `python3 -c "..."` runs a one-liner. The parser has already removed
        // the quotes, so the remaining words are joined back with spaces.
        if (args.first() == "-c") {
            if (args.size < 2) return Reply.Refused("Usage: python3 -c \"code\"")
            val code = args.drop(1).joinToString(" ")
            return Reply.Ok(
                CommandOutcome.Spawn(
                    command = listOf(toolchain.python.absolutePath, "-B", "-c", code),
                    workingDirectory = cwd,
                    environment = baseEnvironment(),
                    timeoutMs = limits.runTimeoutMs,
                ),
            )
        }

        if (args.first().startsWith("-")) {
            return Reply.Refused(
                "Only `python3 <file>`, `python3 -c <code>` and bare `python3` are available here.",
            )
        }

        val source = when (val resolution = paths.resolve(cwd, args.first())) {
            is PlaygroundPaths.Resolution.Inside -> resolution.file
            PlaygroundPaths.Resolution.Escapes -> return Reply.Refused(refuseEscape(args.first()).message)
            PlaygroundPaths.Resolution.Invalid -> return Reply.Refused("Not a valid path: ${args.first()}")
        }

        if (!source.exists()) return Reply.Refused("No such file: ${paths.display(source)}")
        if (source.isDirectory) return Reply.Refused("${paths.display(source)} is a directory.")

        return Reply.Ok(
            CommandOutcome.Spawn(
                command = listOf(toolchain.python.absolutePath, "-B", source.absolutePath) + args.drop(1),
                workingDirectory = cwd,
                environment = baseEnvironment(),
                timeoutMs = limits.runTimeoutMs,
            ),
        )
    }

    private fun baseEnvironment(): Map<String, String> = mapOf(
        "PATH" to "${toolchain.binDir.absolutePath}:/system/bin",
        "LD_LIBRARY_PATH" to toolchain.libDir.absolutePath,
        // CPython's compiled-in prefix points at Termux's data directory;
        // PYTHONHOME relocates the standard library to the unpacked tree.
        "PYTHONHOME" to toolchain.home.absolutePath,
        "PYTHONPATH" to File(toolchain.home, "lib/python3.14").absolutePath,
        "PYTHONDONTWRITEBYTECODE" to "1",
        "PYTHONUNBUFFERED" to "1",
        "TERM" to "dumb",
    )
    // ----------------------------------------------------------------- helpers

    private fun refuseEscape(token: String) = Refusal(
        "`$token` points outside the playground. Everything here lives under ~.",
    )

    private fun humanSize(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        bytes < 1024L * 1024 * 1024 -> String.format("%.1f MB", bytes / 1024.0 / 1024.0)
        else -> String.format("%.1f GB", bytes / 1024.0 / 1024.0 / 1024.0)
    }
}

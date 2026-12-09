package dev.pythonbook.pocket.playground

import java.io.File

/**
 * Projects under the playground root: listing, sizing and deleting.
 *
 * A "project" is simply a directory with a `Cargo.toml` at its top level, so
 * the workspace layout from chapter 14 also shows up correctly.
 */
class ProjectStore(private val paths: PlaygroundPaths) {

    data class Project(
        val name: String,
        val directory: File,
        val bytes: Long,
    )

    fun list(): List<Project> = paths.root.listFiles()
        ?.filter { it.isDirectory }
        ?.map { directory ->
            Project(
                name = directory.name,
                directory = directory,
                bytes = directory.walkTopDown().filter { it.isFile }.sumOf { it.length() },
            )
        }
        ?.sortedBy { it.name.lowercase() }
        ?: emptyList()

    fun delete(project: Project): Boolean {
        if (!project.directory.canonicalPath.startsWith(paths.root.canonicalPath + File.separator)) {
            return false
        }
        return project.directory.deleteRecursively()
    }

    fun totalBytes(): Long = paths.root.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun freeBytes(): Long = paths.root.usableSpace

    /** Creates a project directory, for the "New project" action. */
    fun scaffold(name: String, library: Boolean = false): Result<File> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Name is empty"))
        if (!trimmed.matches(Regex("^[A-Za-z0-9_-]{1,64}$"))) {
            return Result.failure(IllegalArgumentException("Use letters, digits, `-` and `_` only."))
        }

        val directory = when (val resolution = paths.resolve(paths.root, trimmed)) {
            is PlaygroundPaths.Resolution.Inside -> resolution.file
            else -> return Result.failure(IllegalArgumentException("Not a valid path"))
        }

        if (directory.exists()) {
            return Result.failure(IllegalStateException("A project called `$trimmed` already exists."))
        }

        directory.mkdirs()
        directory.resolve("src").mkdirs()

        val manifest = buildString {
            appendLine("[package]")
            appendLine("name = \"$trimmed\"")
            appendLine("version = \"0.1.0\"")
            appendLine("edition = \"2024\"")
            appendLine()
            appendLine("[dependencies]")
        }
        directory.resolve("Cargo.toml").writeText(manifest)

        if (library) {
            directory.resolve("src/lib.rs").writeText("pub fn add(left: u64, right: u64) -> u64 {\n    left + right\n}\n")
        } else {
            directory.resolve("src/main.rs").writeText("fn main() {\n    println!(\"Hello, world!\");\n}\n")
        }

        return Result.success(directory)
    }
}

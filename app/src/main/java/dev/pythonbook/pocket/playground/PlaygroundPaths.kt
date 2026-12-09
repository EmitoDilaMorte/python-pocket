package dev.pythonbook.pocket.playground

import java.io.File

/**
 * Confines every filesystem operation to a single directory tree.
 *
 * The playground never calls a shell, so path safety is this class's whole job:
 * a token is accepted only if it resolves inside [root] after canonicalisation.
 * Canonicalising follows symlinks, so a link planted inside the tree cannot be
 * used to walk out of it.
 */
class PlaygroundPaths(val root: File) {

    init {
        root.mkdirs()
    }

    /** Result of resolving a user-supplied path. */
    sealed interface Resolution {
        data class Inside(val file: File) : Resolution
        data object Escapes : Resolution
        data object Invalid : Resolution
    }

    /**
     * Resolves [token] relative to [cwd].
     *
     * Accepted forms: a bare name (`demo`), a relative path (`demo/src`),
     * `~` or empty (the root), and `~/demo`. Absolute paths and anything that
     * canonicalises outside the root are rejected.
     */
    fun resolve(cwd: File, token: String): Resolution {
        val trimmed = token.trim()
        if (trimmed.isEmpty() || trimmed == "~" || trimmed == ".") {
            return Resolution.Inside(if (trimmed == ".") cwd else root)
        }

        if (trimmed.startsWith("/")) {
            return Resolution.Invalid
        }

        // `~` only means "the playground root", never the process home.
        val relative = when {
            trimmed == "~/" -> ""
            trimmed.startsWith("~/") -> trimmed.removePrefix("~/")
            else -> trimmed
        }

        val target = if (relative.isEmpty()) root else File(cwd, relative)
        return classify(target)
    }

    /**
     * Canonicalises [candidate] and checks containment. Uses the parent for
     * paths that do not exist yet, so `mkdir demo` and `cd demo` agree about
     * where the result would land.
     */
    private fun classify(candidate: File): Resolution {
        val canonicalRoot = root.canonicalFile

        val resolved = runCatching {
            if (candidate.exists()) {
                candidate.canonicalFile
            } else {
                val parent = candidate.absoluteFile.parentFile
                    ?: return Resolution.Invalid
                File(parent.canonicalFile, candidate.name)
            }
        }.getOrElse { return Resolution.Invalid }

        val rootPath = canonicalRoot.path
        val path = resolved.path
        val inside = path == rootPath || path.startsWith(rootPath + File.separator)
        return if (inside) Resolution.Inside(resolved) else Resolution.Escapes
    }

    /** Turns an absolute path back into the form the prompt shows. */
    fun display(file: File): String {
        val rootPath = root.canonicalFile.path
        val path = runCatching { file.canonicalFile.path }.getOrDefault(file.absolutePath)
        if (path == rootPath) {
            return "~"
        }
        if (!path.startsWith(rootPath + File.separator)) {
            return path
        }
        return "~/" + path.removePrefix(rootPath + File.separator)
    }

    /** Relative path used as a project id, or `null` for the root itself. */
    fun relativeName(file: File): String? {
        val shown = display(file)
        return if (shown == "~") null else shown.removePrefix("~/")
    }

    fun isRoot(file: File): Boolean =
        runCatching { file.canonicalFile == root.canonicalFile }.getOrDefault(false)
}

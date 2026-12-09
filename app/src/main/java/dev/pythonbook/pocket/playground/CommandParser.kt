package dev.pythonbook.pocket.playground

/**
 * A parsed command line: no shell, no substitution, no globbing.
 *
 * Supported syntax is deliberately tiny:
 *  - words separated by whitespace,
 *  - single and double quotes to keep whitespace in one argument,
 *  - a backslash escape inside double quotes and outside quotes,
 *  - an optional leading `NAME=VALUE` (chapter 12 uses `IGNORE_CASE=1`),
 *  - a single trailing `> file` or `>> file` redirect.
 *
 * Everything else — pipes, `;`, `&&`, `$(...)`, backticks, `*`, `?`, `~user`
 * — is rejected with a reason, so the terminal never looks like more of a shell
 * than it is.
 */
object CommandParser {

    data class Redirect(val file: String, val append: Boolean)

    data class Parsed(
        val env: Map<String, String>,
        val words: List<String>,
        val redirect: Redirect?,
    ) {
        val name: String get() = words.firstOrNull().orEmpty()
        val args: List<String> get() = words.drop(1)
    }

    sealed interface Result {
        data class Ok(val command: Parsed) : Result
        data class Error(val message: String) : Result
    }

    private val envAssignment = Regex("^[A-Za-z_][A-Za-z0-9_]*=.*$")

    fun parse(line: String): Result {
        val words = mutableListOf<String>()
        val env = mutableMapOf<String, String>()
        var current = StringBuilder()
        var inWord = false
        var i = 0

        while (i < line.length) {
            val c = line[i]

            when {
                c == '\\' && i + 1 < line.length -> {
                    current.append(line[i + 1])
                    inWord = true
                    i += 2
                }

                c == '\'' -> {
                    val end = line.indexOf('\'', i + 1)
                    if (end == -1) {
                        return Result.Error("Unclosed single quote")
                    }
                    current.append(line, i + 1, end)
                    inWord = true
                    i = end + 1
                }

                c == '"' -> {
                    i++
                    var closed = false
                    while (i < line.length) {
                        val d = line[i]
                        if (d == '\\' && i + 1 < line.length) {
                            current.append(line[i + 1])
                            i += 2
                            continue
                        }
                        if (d == '"') {
                            i++
                            closed = true
                            break
                        }
                        current.append(d)
                        i++
                    }
                    if (!closed) {
                        return Result.Error("Unclosed double quote")
                    }
                    inWord = true
                }

                c == '|' -> return Result.Error("Pipes are not supported. Run the commands one at a time.")
                c == ';' -> return Result.Error("`;` is not supported. Run the commands one at a time.")
                c == '&' -> return Result.Error("`&&` is not supported. Run the commands one at a time.")
                c == '`' -> return Result.Error("Command substitution is not supported.")
                c == '$' -> return Result.Error("Variable expansion is not supported.")
                c == '*' || c == '?' -> return Result.Error("Globbing is not supported. Name the files you want.")

                c.isWhitespace() -> {
                    if (inWord) {
                        words += current.toString()
                        current = StringBuilder()
                        inWord = false
                    }
                    i++
                }

                else -> {
                    current.append(c)
                    inWord = true
                    i++
                }
            }
        }

        if (inWord) {
            words += current.toString()
        }

        if (words.isEmpty()) {
            return Result.Error("")
        }

        // Leading NAME=VALUE pairs are environment assignments, not arguments.
        while (words.isNotEmpty() && envAssignment.matches(words.first())) {
            val assignment = words.removeAt(0)
            env[assignment.substringBefore('=')] = assignment.substringAfter('=')
        }

        var redirect: Redirect? = null
        val redirectIndex = words.indexOfFirst { it == ">" || it == ">>" }
        if (redirectIndex >= 0) {
            val append = words[redirectIndex] == ">>"
            if (redirectIndex + 1 >= words.size) {
                return Result.Error("Expected a file name after `${words[redirectIndex]}`.")
            }
            if (redirectIndex + 2 < words.size) {
                return Result.Error("Only one redirect is supported, at the end of the command.")
            }
            redirect = Redirect(words[redirectIndex + 1], append)
            words.removeAt(redirectIndex + 1)
            words.removeAt(redirectIndex)
        }

        if (words.isEmpty()) {
            return Result.Error("")
        }

        return Result.Ok(Parsed(env, words, redirect))
    }
}

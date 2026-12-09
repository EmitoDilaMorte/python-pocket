package dev.pythonbook.pocket.playground

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class CommandRegistryTest {

    private lateinit var temp: File
    private lateinit var toolchain: FakeToolchain
    private lateinit var registry: CommandRegistry
    private lateinit var paths: PlaygroundPaths

    private class FakeToolchain(complete: Boolean = true) : CommandRegistry.ToolchainCommands {
        override val python = File("/toolchain/bin/python3")
        override val binDir = File("/toolchain/bin")
        override val libDir = File("/toolchain/lib")
        override val home = File("/toolchain")
        override val isComplete = complete
    }

    @Before
    fun setUp() {
        temp = File(System.getProperty("java.io.tmpdir"), "pocket-registry-${System.nanoTime()}")
        temp.mkdirs()
        paths = PlaygroundPaths(File(temp, "projects"))
        toolchain = FakeToolchain()
        registry = CommandRegistry(paths, toolchain)
        File(paths.root, "demo").mkdirs()
        File(paths.root, "demo/main.py").writeText("print('hello')\n")
    }

    @After
    fun tearDown() {
        temp.deleteRecursively()
    }

    private fun run(line: String, cwd: File = paths.root): CommandRegistry.Reply {
        val parsed = CommandParser.parse(line) as CommandParser.Result.Ok
        return registry.execute(cwd, parsed.command)
    }

    private fun outcome(line: String, cwd: File = paths.root): CommandOutcome {
        val reply = run(line, cwd)
        assertTrue("expected Ok for [$line], got $reply", reply is CommandRegistry.Reply.Ok)
        return (reply as CommandRegistry.Reply.Ok).outcome as CommandOutcome
    }

    private fun refused(line: String, cwd: File = paths.root): String {
        val reply = run(line, cwd)
        return when (reply) {
            is CommandRegistry.Reply.Refused -> reply.message
            is CommandRegistry.Reply.Ok -> when (val outcome = reply.outcome) {
                is CommandOutcome.Unsafe -> outcome.refusal.message
                is CommandOutcome.Error -> outcome.message
                else -> throw AssertionError("expected a refusal for [$line], got $outcome")
            }
        }
    }

    @Test
    fun `unknown commands are refused with a pointer to help`() {
        assertTrue(refused("bash").contains("help"))
        assertTrue(refused("sh -c ls").contains("help"))
        assertTrue(refused("git status").contains("help"))
    }

    @Test
    fun `cd into a project changes directory`() {
        val outcome = outcome("cd demo")

        assertEquals(File(paths.root, "demo").canonicalFile, (outcome as CommandOutcome.ChangeDirectory).directory)
    }

    @Test
    fun `cd refuses to leave the sandbox`() {
        val message = refused("cd ../../..")
        assertTrue(message.contains("outside the playground"))
    }

    @Test
    fun `cd refuses absolute paths`() {
        assertTrue(refused("cd /etc").contains("not a valid path", ignoreCase = true))
    }

    @Test
    fun `rm refuses the playground root`() {
        val message = refused("rm -r ~")
        assertTrue(message.contains("playground root"))
    }

    @Test
    fun `rm refuses a directory without -r`() {
        val outcome = outcome("rm demo") as CommandOutcome.Error
        assertTrue(outcome.message.contains("Use rm -r"))
    }

    @Test
    fun `rm deletes a file`() {
        File(paths.root, "demo/notes.txt").writeText("x")

        outcome("rm demo/notes.txt")

        assertTrue(!File(paths.root, "demo/notes.txt").exists())
    }

    @Test
    fun `cat refuses a directory and reports missing files`() {
        assertTrue((outcome("cat demo") as CommandOutcome.Error).message.contains("directory"))
        assertTrue((outcome("cat nope.txt") as CommandOutcome.Error).message.contains("No such file"))
    }

    @Test
    fun `ls lists project contents`() {
        val lines = (outcome("ls demo") as CommandOutcome.Output).lines

        assertTrue(lines.any { it.startsWith("main.py") })
    }

    @Test
    fun `python3 runs a script inside the sandbox`() {
        val spawn = outcome("python3 demo/main.py") as CommandOutcome.Spawn
        val expected = listOf(
            File("/toolchain/bin/python3").absolutePath,
            "-B",
            File(paths.root, "demo/main.py").absolutePath,
        )

        assertEquals(expected, spawn.command)
        assertEquals(paths.root, spawn.workingDirectory)
        assertEquals(File("/toolchain").absolutePath, spawn.environment["PYTHONHOME"])
        assertEquals(File("/toolchain/lib").absolutePath, spawn.environment["LD_LIBRARY_PATH"])
        assertEquals("1", spawn.environment["PYTHONDONTWRITEBYTECODE"])
    }

    @Test
    fun `python3 passes script arguments through`() {
        val spawn = outcome("python3 demo/main.py one two") as CommandOutcome.Spawn
        val python = File("/toolchain/bin/python3").absolutePath

        assertEquals(listOf(python, "-B", File(paths.root, "demo/main.py").absolutePath, "one", "two"), spawn.command)
    }

    @Test
    fun `python3 -c runs a one-liner`() {
        val spawn = outcome("""python3 -c "print(2 + 3)"""") as CommandOutcome.Spawn
        val python = File("/toolchain/bin/python3").absolutePath

        assertEquals(listOf(python, "-B", "-c", "print(2 + 3)"), spawn.command)
    }

    @Test
    fun `bare python3 starts an interactive session`() {
        val spawn = outcome("python3") as CommandOutcome.Spawn
        val python = File("/toolchain/bin/python3").absolutePath

        assertEquals(listOf(python, "-B"), spawn.command)
    }

    @Test
    fun `python3 refuses paths outside the sandbox`() {
        assertTrue(refused("python3 /sdcard/evil.py").contains("not a valid path", ignoreCase = true))
        assertTrue(refused("python3 ../../evil.py").contains("outside the playground"))
    }

    @Test
    fun `python3 reports missing files`() {
        assertTrue(refused("python3 nope.py").contains("No such file"))
    }

    @Test
    fun `python3 refuses interpreter flags it does not implement`() {
        assertTrue(refused("python3 -m http.server").contains("Only"))
    }

    @Test
    fun `pip is refused because the runtime is offline`() {
        assertTrue(refused("pip install requests").contains("offline"))
        assertTrue(refused("pip3 install requests").contains("offline"))
    }

    @Test
    fun `python3 is refused when the toolchain is missing`() {
        val bare = CommandRegistry(paths, FakeToolchain(complete = false))

        val reply = bare.execute(
            paths.root,
            (CommandParser.parse("python3 main.py") as CommandParser.Result.Ok).command,
        )

        assertTrue((reply as CommandRegistry.Reply.Refused).message.contains("not installed"))
    }

    @Test
    fun `code opens the editor for a new file`() {
        val edit = outcome("code demo/notes.py") as CommandOutcome.Edit

        assertEquals(File(paths.root, "demo/notes.py").canonicalFile, edit.file.canonicalFile)
        assertTrue(edit.file.exists())
    }

    @Test
    fun `too many arguments are refused`() {
        val line = "ls " + (1..40).joinToString(" ") { "a$it" }

        assertTrue(refused(line).contains("Too many arguments"))
    }

    @Test
    fun `help lists python and the sandbox limits`() {
        val text = (outcome("help") as CommandOutcome.Output).lines.joinToString("\n")

        assertTrue(text.contains("python3"))
        assertTrue(text.contains("sandbox"))
    }

    @Test
    fun `clear asks the session to reset`() {
        assertEquals(CommandOutcome.Clear, outcome("clear"))
    }

    @Test
    fun `pwd prints the display path`() {
        val demo = File(paths.root, "demo")

        assertEquals(listOf("~/demo"), (outcome("pwd", demo) as CommandOutcome.Output).lines)
    }

    @Test
    fun `cp copies a file inside the sandbox`() {
        File(paths.root, "a.txt").writeText("hello")

        outcome("cp a.txt b.txt")

        assertEquals("hello", File(paths.root, "b.txt").readText())
    }

    @Test
    fun `mv renames a file`() {
        File(paths.root, "a.txt").writeText("hello")

        outcome("mv a.txt c.txt")

        assertNull(File(paths.root, "a.txt").takeIf { it.exists() })
        assertEquals("hello", File(paths.root, "c.txt").readText())
    }
}

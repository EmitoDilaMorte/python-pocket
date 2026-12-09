package dev.pythonbook.pocket.playground

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandParserTest {

    private fun ok(line: String): CommandParser.Parsed {
        val result = CommandParser.parse(line)
        assertTrue("expected success for [$line], got $result", result is CommandParser.Result.Ok)
        return (result as CommandParser.Result.Ok).command
    }

    private fun error(line: String): String {
        val result = CommandParser.parse(line)
        assertTrue("expected rejection for [$line], got $result", result is CommandParser.Result.Error)
        return (result as CommandParser.Result.Error).message
    }

    @Test
    fun `splits on whitespace`() {
        val command = ok("cargo run -- to poem.txt")

        assertEquals("cargo", command.name)
        assertEquals(listOf("run", "--", "to", "poem.txt"), command.args)
    }

    @Test
    fun `keeps quoted text as one argument`() {
        assertEquals(listOf("hello world"), ok("""echo "hello world"""").args)
        assertEquals(listOf("hello world"), ok("echo 'hello world'").args)
    }

    @Test
    fun `supports an environment assignment prefix`() {
        val command = ok("IGNORE_CASE=1 cargo run -- to poem.txt")

        assertEquals("cargo", command.name)
        assertEquals(mapOf("IGNORE_CASE" to "1"), command.env)
        assertEquals(listOf("run", "--", "to", "poem.txt"), command.args)
    }

    @Test
    fun `supports several assignments`() {
        val command = ok("A=1 B=two cargo run")

        assertEquals(mapOf("A" to "1", "B" to "two"), command.env)
        assertEquals("cargo", command.name)
    }

    @Test
    fun `supports a trailing stdout redirect`() {
        val command = ok("cargo run > output.txt")

        assertEquals("output.txt", command.redirect?.file)
        assertEquals(false, command.redirect?.append)
        assertEquals(listOf("run"), command.args)
    }

    @Test
    fun `supports append`() {
        assertEquals(true, ok("cargo run >> out.txt").redirect?.append)
    }

    @Test
    fun `rejects a redirect without a target`() {
        assertEquals("Expected a file name after `>`.", error("cargo run >"))
    }

    @Test
    fun `rejects pipes`() {
        assertTrue(error("ls | grep src").contains("Pipes"))
    }

    @Test
    fun `rejects chained commands`() {
        assertTrue(error("cargo build; cargo run").contains("`;`"))
        assertTrue(error("cargo build && cargo run").contains("`&&`"))
    }

    @Test
    fun `rejects command substitution and variables`() {
        assertTrue(error("echo `whoami`").contains("substitution"))
        assertTrue(error("echo \$HOME").contains("Variable expansion"))
    }

    @Test
    fun `rejects globbing`() {
        assertTrue(error("ls *").contains("Globbing"))
        assertTrue(error("cat src/?.rs").contains("Globbing"))
    }

    @Test
    fun `rejects unclosed quotes`() {
        assertTrue(error("""cat "unterminated""").contains("Unclosed double quote"))
        assertTrue(error("cat 'unterminated").contains("Unclosed single quote"))
    }

    @Test
    fun `rejects an empty line without a message`() {
        assertEquals("", error("   "))
    }

    @Test
    fun `escapes characters outside quotes`() {
        assertEquals(listOf("a b"), ok("""echo a\ b""").args)
    }
}

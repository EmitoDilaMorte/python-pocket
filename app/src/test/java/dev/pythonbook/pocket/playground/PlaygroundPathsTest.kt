package dev.pythonbook.pocket.playground

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class PlaygroundPathsTest {

    private lateinit var root: File
    private lateinit var paths: PlaygroundPaths

    @Before
    fun setUp() {
        root = File(System.getProperty("java.io.tmpdir"), "pocket-paths-${System.nanoTime()}")
        root.mkdirs()
        paths = PlaygroundPaths(File(root, "projects"))
        File(paths.root, "demo/src").mkdirs()
    }

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    private fun inside(cwd: File, token: String): File? {
        val resolution = paths.resolve(cwd, token)
        return if (resolution is PlaygroundPaths.Resolution.Inside) resolution.file else null
    }

    private fun escapes(cwd: File, token: String) = paths.resolve(cwd, token) as? PlaygroundPaths.Resolution.Escapes

    private fun invalid(cwd: File, token: String) = paths.resolve(cwd, token) as? PlaygroundPaths.Resolution.Invalid

    @Test
    fun `accepts a nested relative path`() {
        val resolved = inside(paths.root, "demo/src")

        assertEquals(File(paths.root, "demo/src").canonicalFile, resolved)
    }

    @Test
    fun `accepts the tilde as the root`() {
        assertEquals(paths.root.canonicalFile, inside(paths.root, "~"))
        assertEquals(paths.root.canonicalFile, inside(File(paths.root, "demo"), "~/"))
    }

    @Test
    fun `accepts a path that does not exist yet`() {
        assertTrue(inside(paths.root, "new-project/src") != null)
    }

    @Test
    fun `rejects absolute paths`() {
        assertTrue(invalid(paths.root, "/etc/hosts") != null)
        assertTrue(invalid(paths.root, "/sdcard/Download") != null)
    }

    @Test
    fun `rejects parent traversal`() {
        val demo = File(paths.root, "demo")
        assertTrue(escapes(demo, "../..") != null)
        assertTrue(escapes(demo, "../../../etc/passwd") != null)
    }

    @Test
    fun `allows traversal that stays inside`() {
        val demo = File(paths.root, "demo")
        assertEquals(paths.root.canonicalFile, inside(demo, ".."))
    }

    @Test
    fun `rejects a symlink that escapes`() {
        val link = File(paths.root, "escape")
        val outside = File(root, "outside").apply { mkdirs() }
        val created = runCatching { java.nio.file.Files.createSymbolicLink(link.toPath(), outside.toPath()) }.isSuccess
        if (!created) {
            return // Filesystem without symlink support; nothing to assert.
        }

        assertNull(inside(paths.root, "escape"))
    }

    @Test
    fun `displays the root and nested paths`() {
        assertEquals("~", paths.display(paths.root))
        assertEquals("~/demo", paths.display(File(paths.root, "demo")))
    }

    @Test
    fun `reports the root itself`() {
        assertTrue(paths.isRoot(paths.root))
        assertTrue(!paths.isRoot(File(paths.root, "demo")))
    }
}

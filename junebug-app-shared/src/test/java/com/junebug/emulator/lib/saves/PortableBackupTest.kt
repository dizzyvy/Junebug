package com.junebug.emulator.lib.saves

import com.junebug.emulator.lib.library.db.entity.Game
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class PortableBackupTest {
    @Test
    fun exportedArchiveHasFinalizedJunebugManifestAndCanBeReopened() = runBlocking {
        val root = createTempDir(prefix = "junebug-backup-test-")
        try {
            val saves = File(root, "saves").apply { mkdirs() }
            val states = File(root, "states").apply { mkdirs() }
            File(saves, "Pokemon.srm").writeText("save-v1")
            val manager = PortableBackup(saves, states)
            var closed = false
            val sink = object : ByteArrayOutputStream() {
                override fun close() {
                    closed = true
                    super.close()
                }
            }
            manager.export(listOf(game()), sink)
            assertTrue("Export must close/finalize the selected output", closed)

            val archiveBytes = sink.toByteArray()
            val entries = linkedMapOf<String, ByteArray>()
            ZipInputStream(ByteArrayInputStream(archiveBytes)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    entries[entry.name] = zip.readBytes()
                }
            }
            val manifestBytes = entries["junebug/manifest.json"]
            assertTrue("Exported archive did not contain junebug/manifest.json", manifestBytes != null)
            val manifest = requireNotNull(manifestBytes).toString(Charsets.UTF_8)
            assertTrue(manifest.contains("\"version\":1"))
            assertTrue(manifest.contains("\"app\":\"Junebug\""))
            assertTrue(manifest.contains("\"path\":\"data/0\""))
            assertEquals(setOf("data/0", "junebug/manifest.json"), entries.keys)

            val reopened = manager.inspect(ByteArrayInputStream(archiveBytes), listOf(game()))
            reopened.close()
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun emptyExportContainsManifestAndManifestlessArchiveIsRejected() = runBlocking {
        val root = createTempDir(prefix = "junebug-backup-test-")
        try {
            val manager =
                PortableBackup(
                    File(root, "saves").apply { mkdirs() },
                    File(root, "states").apply { mkdirs() },
                )
            val output = ByteArrayOutputStream()
            manager.export(emptyList(), output)
            ZipInputStream(ByteArrayInputStream(output.toByteArray())).use { zip ->
                val manifest = requireNotNull(zip.nextEntry) { "Empty export did not contain a manifest" }
                assertEquals("junebug/manifest.json", manifest.name)
                assertTrue(zip.readBytes().toString(Charsets.UTF_8).contains("\"files\":[]"))
                assertEquals(null, zip.nextEntry)
            }

            val manifestless = ByteArrayOutputStream()
            ZipOutputStream(manifestless).use { zip ->
                zip.putNextEntry(ZipEntry("data/0"))
                zip.write("not a backup".toByteArray())
                zip.closeEntry()
            }
            try {
                manager.inspect(ByteArrayInputStream(manifestless.toByteArray()), emptyList())
                fail("Manifestless archive should be rejected")
            } catch (error: IllegalArgumentException) {
                assertEquals("Backup manifest is missing", error.message)
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun exportValidatesAndRestoresSaveAndStateFilesOnlyAfterConflictChoice() = runBlocking {
        val root = createTempDir(prefix = "junebug-backup-test-")
        try {
            val saves = File(root, "saves").apply { mkdirs() }
            val states = File(root, "states").apply { mkdirs() }
            val core = File(states, "gambatte").apply { mkdirs() }
            val game = game()
            File(saves, "Pokemon.srm").writeText("save-v1")
            File(core, "Pokemon.gbc.state").writeText("compressed-state")
            File(core, "Pokemon.gbc.state.metadata").writeText("{\"version\":1}")
            val manager = PortableBackup(saves, states)
            val archive = ByteArrayOutputStream()
            manager.export(listOf(game), archive)

            val destination = File(root, "restored").apply { mkdirs() }
            val restoreSaves = File(destination, "saves").apply { mkdirs() }
            val restoreStates = File(destination, "states").apply { mkdirs() }
            val restoreCore = File(restoreStates, "gambatte").apply { mkdirs() }
            File(restoreSaves, "Pokemon.srm").writeText("current-progress")
            val restoreManager = PortableBackup(restoreSaves, restoreStates)
            val validated = restoreManager.inspect(ByteArrayInputStream(archive.toByteArray()), listOf(game))
            try {
                val conflict = restoreManager.restore(validated, emptySet())
                assertEquals(PortableBackup.RestoreResult.Success(2, 1), conflict)
                assertEquals("current-progress", File(restoreSaves, "Pokemon.srm").readText())

                val result = restoreManager.restore(validated, validated.conflicts.toSet())
                assertEquals(PortableBackup.RestoreResult.Success(3, 0), result)
                assertEquals("save-v1", File(restoreSaves, "Pokemon.srm").readText())
                assertEquals("compressed-state", File(restoreCore, "Pokemon.gbc.state").readText())
                assertEquals("{\"version\":1}", File(restoreCore, "Pokemon.gbc.state.metadata").readText())
            } finally {
                validated.close()
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun inspectRejectsChecksumMismatchAndUnsupportedVersion() = runBlocking {
        val root = createTempDir(prefix = "junebug-backup-test-")
        try {
            val saves = File(root, "saves").apply { mkdirs() }
            val states = File(root, "states").apply { mkdirs() }
            File(saves, "Pokemon.srm").writeText("save-v1")
            val manager = PortableBackup(saves, states)
            val archive = ByteArrayOutputStream()
            manager.export(listOf(game()), archive)

            val changedPayload = rewriteArchive(archive.toByteArray()) { name, content ->
                if (name == "data/0") {
                    "tampered".toByteArray()
                } else {
                    content
                }
            }
            assertRejected { manager.inspect(ByteArrayInputStream(changedPayload), listOf(game())) }

            val changedVersion = rewriteArchive(archive.toByteArray()) { name, content ->
                if (name == "junebug/manifest.json") {
                    content.toString(Charsets.UTF_8)
                        .replace("\"version\":1", "\"version\":2")
                        .toByteArray()
                } else {
                    content
                }
            }
            assertRejected { manager.inspect(ByteArrayInputStream(changedVersion), listOf(game())) }

            val pathTraversal = rewriteArchive(archive.toByteArray()) { name, content ->
                if (name == "junebug/manifest.json") {
                    content.toString(Charsets.UTF_8)
                        .replace("data/0", "data/../escape")
                        .toByteArray()
                } else {
                    content
                }
            }
            assertRejected { manager.inspect(ByteArrayInputStream(pathTraversal), listOf(game())) }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun inspectRejectsAmbiguousGameMappingsAndStateFilenameMismatch() = runBlocking {
        val root = createTempDir(prefix = "junebug-backup-test-")
        try {
            val saves = File(root, "saves").apply { mkdirs() }
            val states = File(root, "states").apply { mkdirs() }
            val core = File(states, "gambatte").apply { mkdirs() }
            File(core, "Pokemon.gbc.state").writeText("state")
            val manager = PortableBackup(saves, states)
            val archive = ByteArrayOutputStream()
            manager.export(listOf(game()), archive)
            assertRejected {
                manager.inspect(
                    ByteArrayInputStream(archive.toByteArray()),
                    listOf(game(), game().copy(id = 2)),
                )
            }

            val mismatched = rewriteArchive(archive.toByteArray()) { name, content ->
                if (name == "junebug/manifest.json") {
                    content.toString(Charsets.UTF_8)
                        .replace("Pokemon.gbc.state", "Other.gbc.state")
                        .toByteArray()
                } else {
                    content
                }
            }
            assertRejected { manager.inspect(ByteArrayInputStream(mismatched), listOf(game())) }
        } finally {
            root.deleteRecursively()
        }
    }

    private fun rewriteArchive(archive: ByteArray, transform: (String, ByteArray) -> ByteArray): ByteArray {
        val output = ByteArrayOutputStream()
        ZipInputStream(ByteArrayInputStream(archive)).use { input ->
            ZipOutputStream(output).use { zip ->
                while (true) {
                    val entry = input.nextEntry ?: break
                    zip.putNextEntry(ZipEntry(entry.name))
                    zip.write(transform(entry.name, input.readBytes()))
                    zip.closeEntry()
                }
            }
        }
        return output.toByteArray()
    }

    private suspend fun assertRejected(block: suspend () -> Unit) {
        var rejected = false
        try {
            block()
        } catch (_: IllegalArgumentException) {
            rejected = true
        } catch (_: IllegalStateException) {
            rejected = true
        }
        assertTrue("Expected archive to be rejected", rejected)
    }

    private fun game() =
        Game(
            id = 1,
            fileName = "Pokemon.gbc",
            fileUri = "content://library/pokemon",
            title = "Pokémon",
            systemId = "GAME_BOY_COLOR",
            developer = null,
            coverFrontUrl = null,
            lastIndexedAt = 1L,
        )
}

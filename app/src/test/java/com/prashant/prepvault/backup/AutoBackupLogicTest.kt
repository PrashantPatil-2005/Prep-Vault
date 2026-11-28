package com.prashant.prepvault.backup

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.LocalDateTime
import java.time.ZoneId

class AutoBackupLogicTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    private fun millis(day: Int, hour: Int = 9, second: Int = 0) =
        LocalDateTime.of(2026, 11, day, hour, 0, second).atZone(zone).toInstant().toEpochMilli()

    /** In-memory folder; ids equal names. */
    private class FakeFolder(vararg initial: FolderEntry) : BackupFolder {
        val entries = initial.toMutableList()
        val content = mutableMapOf<String, String>()
        var failCreate = false
        var failWrite = false
        var failList = false
        var failDelete: Set<String> = emptySet()

        override fun create(name: String): String {
            if (failCreate) throw IOException("no space")
            entries += FolderEntry(name, name)
            return name
        }

        override fun write(id: String, text: String) {
            if (failWrite) throw IOException("write failed")
            content[id] = text
        }

        override fun list(): List<FolderEntry> {
            if (failList) throw IOException("list failed")
            return entries.toList()
        }

        override fun delete(id: String) {
            if (id in failDelete) throw IOException("delete failed")
            entries.removeAll { it.id == id }
        }

        fun names() = entries.map { it.name }.toSet()
    }

    private fun old(day: Int) = AutoBackupFiles.fileName(millis(day), zone).let { FolderEntry(it, it) }

    private val foreign = listOf(
        FolderEntry("a", "notes.txt"),
        FolderEntry("b", "prepvault-backup-2026-01-01.json"), // manual export name
        FolderEntry("c", "PrepVault-auto-20200101-000000.json"), // different case
        FolderEntry("d", "my-prepvault-auto-copy.json"),
        FolderEntry("e", "prepvault-auto-folder", isDirectory = true),
    )

    // ---- Naming ----

    @Test fun fileName_hasPrefixAndSortableTimestamp() {
        assertEquals("prepvault-auto-20261128-090005.json", AutoBackupFiles.fileName(millis(28, second = 5), zone))
        assertTrue(AutoBackupFiles.fileName(millis(9), zone) < AutoBackupFiles.fileName(millis(10), zone))
    }

    @Test fun folderLabel_dropsTheVolume() {
        assertEquals("Documents/Backups", AutoBackupFiles.folderLabel("primary:Documents/Backups"))
        assertEquals("Storage root", AutoBackupFiles.folderLabel("primary:"))
    }

    // ---- Retention ----

    @Test fun keepsNewestSeven() {
        val folder = FakeFolder(*(1..9).map(::old).toTypedArray())
        AutoBackupFiles.writeAndPrune(folder, AutoBackupFiles.fileName(millis(10), zone), "{}")
        assertEquals((4..10).map { AutoBackupFiles.fileName(millis(it), zone) }.toSet(), folder.names())
    }

    @Test fun fewerThanSeven_deletesNothing() {
        val folder = FakeFolder(old(1), old(2))
        AutoBackupFiles.writeAndPrune(folder, old(3).name, "{}")
        assertEquals(3, folder.entries.size)
    }

    @Test fun neverDeletesForeignFilesOrFolders() {
        val folder = FakeFolder(*(foreign + (1..12).map(::old)).toTypedArray())
        AutoBackupFiles.writeAndPrune(folder, old(13).name, "{}")
        assertTrue(folder.names().containsAll(foreign.map { it.name }))
        assertEquals(7, folder.entries.count(AutoBackupFiles::isOurs))
    }

    @Test fun justWrittenFileSurvivesEvenIfClockWentBackwards() {
        val folder = FakeFolder(*(10..20).map(::old).toTypedArray())
        AutoBackupFiles.writeAndPrune(folder, old(1).name, "{}")
        assertTrue(old(1).name in folder.names())
        assertEquals(7, folder.entries.size)
    }

    // ---- Failure handling ----

    @Test fun createFails_nothingIsDeleted() {
        val folder = FakeFolder(*(1..9).map(::old).toTypedArray()).apply { failCreate = true }
        assertTrue(runCatching { AutoBackupFiles.writeAndPrune(folder, old(10).name, "{}") }.isFailure)
        assertEquals(9, folder.entries.size)
    }

    @Test fun writeFails_partialFileRemovedAndOldOnesKept() {
        val folder = FakeFolder(*(1..9).map(::old).toTypedArray()).apply { failWrite = true }
        assertTrue(runCatching { AutoBackupFiles.writeAndPrune(folder, old(10).name, "{}") }.isFailure)
        assertEquals((1..9).map { old(it).name }.toSet(), folder.names())
    }

    @Test fun pruningProblems_doNotFailTheBackup() {
        val folder = FakeFolder(*(1..9).map(::old).toTypedArray()).apply { failDelete = setOf(old(1).name) }
        AutoBackupFiles.writeAndPrune(folder, old(10).name, "{\"ok\":1}")
        assertEquals("{\"ok\":1}", folder.content[old(10).name])
        assertTrue(old(1).name in folder.names()) // couldn't delete
        assertFalse(old(2).name in folder.names()) // the others still pruned
        folder.failList = true
        AutoBackupFiles.writeAndPrune(folder, old(11).name, "{}") // no throw
    }

    // ---- Status and notification ----

    @Test fun notifiesOnceUntilSuccess() {
        var s = AutoBackupStatus().failed("lost")
        assertTrue(s.needsNotification)
        s = s.copy(notified = true).failed("lost again")
        assertFalse(s.needsNotification)
        assertEquals("lost again", s.lastError)
        s = s.succeeded(5)
        assertNull(s.lastError)
        assertEquals(5L, s.lastSuccessAt)
        assertTrue(s.failed("new failure").needsNotification)
    }

    @Test fun failureKeepsLastSuccessTime() =
        assertEquals(7L, AutoBackupStatus().succeeded(7).failed("x").lastSuccessAt)

    // ---- Lock ----

    @Test fun backupWaitsForRunningImport() = runBlocking {
        val lock = BackupLock()
        val order = mutableListOf<String>()
        launch { lock.withLock { order += "import start"; delay(50); order += "import end" } }
        yield()
        launch { lock.withLock { order += "backup" } }.join()
        assertEquals(listOf("import start", "import end", "backup"), order)
    }
}

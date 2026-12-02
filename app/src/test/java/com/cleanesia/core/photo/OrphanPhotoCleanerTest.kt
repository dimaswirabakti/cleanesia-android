package com.cleanesia.core.photo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class OrphanPhotoCleanerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val now = 1_800_000_000_000L
    private val hour = 60L * 60 * 1000

    private fun photo(name: String, ageMs: Long, content: String = "jpg"): File =
        tmp.newFile(name).apply {
            writeText(content)
            setLastModified(now - ageMs)
        }

    @Test
    fun usedPhotoIsKeptEvenWhenOld() {
        val used = photo("1.jpg", 48 * hour)
        assertEquals(0, deleteOrphans(tmp.root, setOf("1.jpg"), now))
        assertTrue(used.exists())
    }

    @Test
    fun recentOrphanIsKept() {
        val orphan = photo("2.jpg", 2 * hour)
        assertEquals(0, deleteOrphans(tmp.root, emptySet(), now))
        assertTrue(orphan.exists())
    }

    @Test
    fun oldOrphanIsDeleted() {
        val orphan = photo("3.jpg", 48 * hour)
        assertEquals(1, deleteOrphans(tmp.root, emptySet(), now))
        assertFalse(orphan.exists())
    }

    @Test
    fun oldEmptyFileIsDeleted() {
        val empty = photo("4.jpg", 48 * hour, content = "")
        assertEquals(0L, empty.length())
        assertEquals(1, deleteOrphans(tmp.root, emptySet(), now))
        assertFalse(empty.exists())
    }

    @Test
    fun missingFolderDoesNotFail() {
        assertEquals(0, deleteOrphans(File(tmp.root, "tidak-ada"), emptySet(), now))
    }

    @Test
    fun exactlyAtLimitIsKept() {
        val orphan = photo("5.jpg", ORPHAN_MAX_AGE_MS)
        assertEquals(0, deleteOrphans(tmp.root, emptySet(), now))
        assertTrue(orphan.exists())
    }
}

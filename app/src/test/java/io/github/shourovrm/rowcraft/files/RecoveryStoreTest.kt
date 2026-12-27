package io.github.shourovrm.rowcraft.files

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RecoveryStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val store by lazy { RecoveryStore(folder.root.resolve("recovery")) }

    @Test
    fun `a copy is replaced and listed with its name`() {
        store.write(RecoveryEntry("1", "খসড়া.xlsx", "content://a"), byteArrayOf(1))
        store.write(RecoveryEntry("1", "খসড়া.xlsx", "content://a"), byteArrayOf(2, 3))
        val entry = store.entries().single()
        assertEquals("খসড়া.xlsx", entry.name)
        assertEquals("content://a", entry.uri)
        assertFalse(entry.losesPassword)
        assertArrayEquals(byteArrayOf(2, 3), store.contentFile("1").readBytes())
    }

    @Test
    fun `the copy of an xlsm file is an xlsm file`() {
        store.write(RecoveryEntry("1", "a.xls", null), byteArrayOf(1))
        store.write(RecoveryEntry("1", "a.xlsm", null, losesPassword = true), byteArrayOf(2))
        assertEquals("1.xlsm", store.contentFile("1").name)
        assertFalse(folder.root.resolve("recovery/1.xlsx").exists())
        assertTrue(store.entries().single().losesPassword)
    }

    @Test
    fun `an empty copy is not offered`() {
        for (id in listOf("1", "2")) {
            store.write(RecoveryEntry(id, "a.xlsx", null), byteArrayOf(1))
            folder.root.resolve("recovery/$id.properties").writeText("")
        }
        store.contentFile("1").writeText("")
        assertEquals(listOf("2.xlsx"), store.entries().map { it.name })
    }

    @Test
    fun `a half-written copy leaves the earlier one`() {
        store.write(RecoveryEntry("1", "a.xlsx", null), byteArrayOf(1, 2))
        folder.root.resolve("recovery/1.xlsx.new").writeBytes(byteArrayOf(9))
        assertNull(store.entries().single().uri)
        assertArrayEquals(byteArrayOf(1, 2), store.contentFile("1").readBytes())
    }

    @Test
    fun `discard removes both files`() {
        store.write(RecoveryEntry("1", "a.xlsx", null), byteArrayOf(1))
        store.discard("1")
        store.discard("never written")
        assertTrue(store.entries().isEmpty())
        assertFalse(store.contentFile("1").exists())
    }

    @Test
    fun `only copies newer than their file are offered`() {
        val entry = RecoveryEntry("1", "a.xlsx", "content://a", savedAt = 100)
        assertTrue(isNewerThanFile(entry, 99))
        assertTrue(isNewerThanFile(entry, null))
        assertFalse(isNewerThanFile(entry, 100))
    }
}

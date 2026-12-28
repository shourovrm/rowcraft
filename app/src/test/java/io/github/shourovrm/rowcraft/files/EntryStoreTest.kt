package io.github.shourovrm.rowcraft.files

import io.github.shourovrm.rowcraft.document.CellEntry
import io.github.shourovrm.rowcraft.document.Place
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EntryStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val entry = CellEntry(1, 4, 2, "=যোগ(\"a\tb\n\")", caret = 3)

    @Test
    fun `an entry is read back as it was, and the latest wins`() {
        val store = EntryStore(folder.root, FakeCipher)
        store.write("1", CellEntry(0, 0, 0, "old"))
        store.write("1", entry)
        assertEquals(entry, store.read("1"))
        assertFalse("যোগ" in folder.root.resolve("1.entry").readText())
        store.discard("1")
        assertNull(store.read("1"))
    }

    @Test
    fun `a file emptied by a power cut is no entry`() {
        folder.root.resolve("1.entry").writeText("")
        assertNull(EntryStore(folder.root, FakeCipher).read("1"))
    }

    @Test
    fun `the last open workbook is told once`() {
        val store = LastOpenStore(folder.root.resolve("last.open"))
        val place = Place(2, 10.5, 300.0, 1.5f, "B2:C9", editing = true)
        val last = LastOpen("1", "হিসাব.xlsx", "content://a", place)
        store.write(last)
        assertEquals(last, store.take())
        assertNull(store.take())
    }
}

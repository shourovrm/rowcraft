package io.github.shourovrm.rowcraft.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FileKindsTest {
    @Test
    fun `the name tells the kind, else the type does`() {
        assertEquals("xlsm", openExtension("হিসাব.XLSM", "application/octet-stream"))
        assertEquals("csv", openExtension("export", "text/comma-separated-values"))
        assertNull(openExtension("photo.jpg", "application/octet-stream"))
    }

    @Test
    fun `only xlsx and xlsm are written in place`() {
        assertTrue(savesInPlace("a.xlsx"))
        assertTrue(savesInPlace("a.xlsm"))
        for (name in listOf("a.xls", "a.xlsb", "a.ods", "a.csv", "a.tsv")) {
            assertFalse(savesInPlace(name))
        }
    }

    @Test
    fun `other kinds are saved as xlsx under the same name`() {
        assertEquals("মাস.1.xlsx", saveName("মাস.1.ods"))
        assertEquals("a.xlsm", saveName("a.xlsm"))
        assertEquals("plain.xlsx", saveName("plain"))
        assertEquals(XLSM_MIME, saveMime("a.xlsm"))
        assertEquals(XLSX_MIME, saveMime("a.csv"))
    }

    @Test
    fun `binary and open document files open as values`() {
        assertTrue(opensAsValues("a.xlsb"))
        assertTrue(opensAsValues("a.ods"))
        assertFalse(opensAsValues("a.xls"))
    }
}

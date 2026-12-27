package io.github.shourovrm.rowcraft.grid

import io.github.shourovrm.rowcraft.document.CellEntry
import io.github.shourovrm.rowcraft.engine.CellRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormulaTextTest {
    @Test
    fun `references are found, outside quotes and function names`() {
        val found = findReferences("=LOG10(B2)+SUM(\$C\$3:D4)&\"E5\"+'My Sheet'!A1")
        assertEquals(listOf(null, null, "My Sheet"), found.map { it.sheet })
        assertEquals(CellRange(1u, 1u, 1u, 1u), found[0].range)
        assertEquals(CellRange(2u, 2u, 3u, 3u), found[1].range)
        assertTrue(findReferences("B2").isEmpty())
    }

    @Test
    fun `a reference fits after a sign or an opening bracket only`() {
        assertTrue(referenceFits("=", 1))
        assertTrue(referenceFits("=SUM( ", 6))
        assertTrue(referenceFits("=A1+", 4))
        assertFalse(referenceFits("=5", 2))
        assertFalse(referenceFits("=\"a,", 4))
        assertFalse(referenceFits("a,", 2))
    }

    @Test
    fun `a pointed reference is written at the caret and replaced by the next`() {
        val entry = CellEntry(0, 0, 0, "=SUM()", caret = 5)
        val first = PointedReference(0, 0, CellId(1, 1), 0, CellRange(1u, 1u, 1u, 1u))
        val (written, pointed) = entry.pointing(first, "", null)
        assertEquals("=SUM(B2)", written.text)
        val wider = pointed.copy(range = CellRange(1u, 1u, 3u, 1u))
        val (again, _) = written.pointing(wider, "", written.replaceable(pointed))
        assertEquals("=SUM(B2:B4)", again.text)
        assertEquals(10, again.caret)
        assertNull(written.copy(caret = 1).replaceable(pointed))
    }

    @Test
    fun `sheet names are quoted when they need it`() {
        assertEquals("Sheet2!", sheetPrefix("Sheet2"))
        assertEquals("'Bob''s list'!", sheetPrefix("Bob's list"))
    }

    @Test
    fun `the word being typed and the function around the caret`() {
        assertEquals("SU", wordBeingTyped("=A1+SU", 6))
        assertNull(wordBeingTyped("SU", 2))
        assertNull(wordBeingTyped("=\"SU", 4))
        assertEquals("IF", functionAround("=IF(SUM(A1)>0,", 14))
        assertEquals("SUM", functionAround("=IF(SUM(", 8))
        assertNull(functionAround("=1+2", 4))
    }

    @Test
    fun `numbers typed in a dialog may use a comma or Bangla digits`() {
        assertEquals(12.5, parseDecimal(" ১২,৫ ")!!, 0.0)
        assertNull(parseDecimal("wide"))
    }

    @Test
    fun `Android's text is still the copy when only line ends differ`() {
        assertTrue(sameCopy("a\tb\n", "a\tb"))
        assertFalse(sameCopy("a", null))
    }
}

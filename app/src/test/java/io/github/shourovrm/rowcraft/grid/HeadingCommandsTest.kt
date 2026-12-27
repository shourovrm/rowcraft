package io.github.shourovrm.rowcraft.grid

import io.github.shourovrm.rowcraft.engine.FitText
import org.junit.Assert.assertEquals
import org.junit.Test

class HeadingCommandsTest {
    private fun text(column: UInt, text: String) =
        FitText(column, text, "Calibri", 11f, false, false, 6f)

    @Test
    fun `a column is as wide as its widest text and the room around it`() {
        val texts = listOf(text(0u, "ab"), text(0u, "abcd"), text(2u, "a"))
        val widths = fittedWidths(texts) { it.text.length * 10f }
        assertEquals(mapOf(0 to 46f, 2 to 16f), widths)
    }

    @Test
    fun `a heading's span names its rows or columns`() {
        assertEquals("rows" to "2:5", HeadingSpan(true, 1, 4).parameter)
        assertEquals("cols" to "B:D", HeadingSpan(false, 1, 3).parameter)
    }
}

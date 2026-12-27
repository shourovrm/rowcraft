package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.document.FakeSession
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatCommandsTest {
    @Test
    fun `a swatch is passed as the engine wrote it`() {
        val command = colorCommand(ColorTarget.FILL, """{"theme":4}""")
        assertEquals(Command("home.fillColor", """{"color":{"theme":4}}"""), command)
    }

    @Test
    fun `no swatch means automatic text and no fill`() {
        assertEquals("""{"color":"auto"}""", colorCommand(ColorTarget.TEXT, null).params)
        assertEquals("""{"color":"none"}""", colorCommand(ColorTarget.FILL, null).params)
    }

    @Test
    fun `borders carry their style, except when taken off`() {
        val line = BorderLine("dashed", "#000000")
        assertEquals(
            """{"preset":"outside","style":"dashed","color":"#000000"}""",
            borderCommand(BorderPreset.OUTER, line).params
        )
        assertEquals("""{"preset":"none"}""", borderCommand(BorderPreset.NONE, line).params)
    }

    @Test
    fun `there are ten border choices`() {
        assertEquals(10, BorderPreset.entries.size)
    }

    @Test
    fun `a currency code quotes its symbol`() {
        assertEquals("\"৳\"#,##0.00", currencyCode("৳"))
    }

    @Test
    fun `a merged cell is unmerged`() {
        val format = FakeSession().cellFormat()
        assertEquals("home.mergeCenter", mergeCommand(format).id)
        assertEquals("home.unmergeCells", mergeCommand(format.copy(merged = true)).id)
    }
}

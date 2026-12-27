package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.ChartInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartAndPageTest {
    private val data = CellRange(1u, 0u, 5u, 2u)
    private val info = ChartInfo("ColumnStacked", "Sales", "bottom", "", "", "")

    @Test
    fun `a new chart sits beside the data and fits a phone`() {
        assertEquals(CellRange(1u, 4u, 10u, 8u), chartCells(data))
        assertEquals(
            """{"range":"A2:C6","type":"pie","at":"E2","width":320,"height":200}""",
            newChartCommands(data, ChartType.PIE).first().params
        )
    }

    @Test
    fun `an unchanged type is not sent`() {
        val commands = chartCommands(7, info, chartDraft(info))
        assertEquals(1, commands.size)
        assertFalse("\"type\"" in commands.first().params)
    }

    @Test
    fun `a new type and palette are sent`() {
        val draft = chartDraft(info).copy(type = ChartType.LINE, palette = "accent1")
        val commands = chartCommands(7, info, draft)
        assertTrue(""""type":"line"""" in commands.first().params)
        assertEquals("chart.changeColors", commands.last().id)
    }

    @Test
    fun `page setup sends only what was chosen`() {
        assertNull(pageSetupCommand(PageDraft()))
        val draft = PageDraft(orientation = "landscape", headingRows = "১:২")
        assertEquals(
            """{"orientation":"landscape","titleRows":"1:2"}""",
            pageSetupCommand(draft)?.params
        )
    }

    @Test
    fun `heading rows must be a row span`() {
        assertTrue(headingRowsAreValid(""))
        assertFalse(headingRowsAreValid("A:B"))
    }
}

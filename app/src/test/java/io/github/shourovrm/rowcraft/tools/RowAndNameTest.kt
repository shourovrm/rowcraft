package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.engine.TableCard
import io.github.shourovrm.rowcraft.engine.TableCards
import org.junit.Assert.assertEquals
import org.junit.Test

class RowAndNameTest {
    @Test
    fun `only changed fields are written, as they were typed`() {
        val card = TableCard(3u, listOf("a", "1"))
        val table = TableCards("T", listOf("Name", "Qty"), 1u, listOf(card), false)
        assertEquals(
            listOf(Command("cell.set", """{"cell":"C4","input":"2,500"}""")),
            rowWrites(table, card, listOf("a", "2,500"))
        )
    }

    @Test
    fun `a new name without cells takes the selection`() {
        val form = NameForm(null, " Total ", "")
        assertEquals("""{"name":"Total"}""", defineNameCommand(form).params)
    }

    @Test
    fun `a sheet's own name is reached through its sheet`() {
        assertEquals("Sheet1!x", NamedRange("x", "=A1", "Sheet1").reference)
        assertEquals("x", NamedRange("x", "=A1", "Workbook").reference)
    }
}

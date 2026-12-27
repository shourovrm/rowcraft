package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.FilterValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DataCommandsTest {
    private val block = CellRange(0u, 0u, 4u, 2u)

    @Test
    fun `sorting names the block, the heading row and each column`() {
        val keys = listOf(SortKey(1, ascending = false, by = SortBy.FONT_COLOR))
        assertEquals(
            """{"range":"A1:C5","header":true,""" +
                """"keys":[{"column":"B","order":"desc","by":"fontColor"}]}""",
            sortCommand(block, true, keys).params
        )
    }

    @Test
    fun `words over the data are headings`() {
        assertTrue(looksLikeHeadings(listOf("Name", "মোট")))
        assertFalse(looksLikeHeadings(listOf("Name", "12")))
        assertFalse(looksLikeHeadings(listOf("Name", "")))
    }

    private val choices = filterChoices(
        listOf(FilterValue("apple", true), FilterValue("(Blanks)", true))
    )

    @Test
    fun `everything ticked clears the column's filter`() {
        assertEquals("""{"column":"A","clear":true}""", valuesCommand(0, choices).params)
    }

    @Test
    fun `blanks are sent apart from the values`() {
        assertEquals(
            """{"column":"A","values":[],"blanks":true}""",
            valuesCommand(0, choices.toggle("apple")).params
        )
    }

    @Test
    fun `select none only unticks what the search leaves`() {
        val searched = choices.copy(search = "APP").selectAll(false)
        assertEquals(setOf("(Blanks)"), searched.ticked)
    }

    @Test
    fun `a condition with a second value joins them`() {
        val conditions = Conditions(
            Condition(ConditionOp.GREATER, "১,৫"),
            Condition(ConditionOp.CONTAINS, "a"),
            both = false
        )
        assertEquals(
            """{"column":"C","custom":""" +
                """{"op":">","value":"1.5","op2":"=","value2":"*a*","and":false}}""",
            conditionCommand(2, conditions).params
        )
    }

    @Test
    fun `rows are inserted below the selection, as many as are selected`() {
        assertEquals("""{"rows":"6:10"}""", insertCommand(block, Side.BELOW).params)
        assertEquals("""{"cols":"D:F"}""", insertCommand(block, Side.RIGHT).params)
        assertEquals("""{"rows":"1:5"}""", insertCommand(block, Side.ABOVE).params)
    }

    @Test
    fun `grouping uses the selected rows or columns`() {
        assertEquals(Command("data.group", """{"rows":"1:5"}"""), groupRowsCommand(block, true))
        assertEquals("data.ungroup", groupColumnsCommand(block, false).id)
    }
}

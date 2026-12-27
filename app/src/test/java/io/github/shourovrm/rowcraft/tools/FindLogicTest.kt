package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.engine.SheetTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FindLogicTest {
    private val hits = listOf(Hit(0, 0, 0), Hit(0, 2, 1), Hit(1, 0, 0))

    @Test
    fun `cell names are read back`() {
        assertEquals(2 to 1, parseCellName("B3"))
        assertEquals(0 to 26, parseCellName("AA1"))
    }

    @Test
    fun `next and previous go round at the ends`() {
        assertEquals(hits[1], neighbourHit(hits, Hit(0, 0, 0), forward = true))
        assertEquals(hits[0], neighbourHit(hits, Hit(1, 0, 0), forward = true))
        assertEquals(hits[2], neighbourHit(hits, Hit(0, 0, 0), forward = false))
        assertNull(neighbourHit(emptyList(), Hit(0, 0, 0), forward = true))
    }

    @Test
    fun `hits on hidden sheets are left out`() {
        val sheets = listOf("A", "B").map { SheetTab(it, it == "B", false, false, null) }
        assertEquals(listOf(Hit(0, 0, 0)), hitsOf(listOf("B" to "A1", "A" to "A1"), sheets))
    }

    @Test
    fun `replace all and find carry the options`() {
        val query = FindQuery("a", "b", matchCase = true, everySheet = true)
        assertEquals(
            """{"what":"a","matchCase":true,"wholeCell":false,"within":"workbook",""" +
                """"with":"b","all":true}""",
            replaceCommand(query, all = true).params
        )
        assertEquals("edit.find", findCommand(query).id)
    }
}

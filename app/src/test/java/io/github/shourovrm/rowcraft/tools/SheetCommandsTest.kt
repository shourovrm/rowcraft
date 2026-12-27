package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.document.CellEntry
import io.github.shourovrm.rowcraft.engine.SheetTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetCommandsTest {
    private val sheets = listOf("One", "Two", "Three").map {
        SheetTab(it, it == "Two", false, false, null)
    }

    @Test
    fun `a formula stays open across sheets and other entries are committed`() {
        assertFalse(commitsEntry(null))
        assertFalse(commitsEntry(CellEntry(0, 0, 0, "=A1+")))
        assertTrue(commitsEntry(CellEntry(0, 0, 0, "hello")))
    }

    @Test
    fun `moving passes over hidden sheets`() {
        assertEquals(
            """{"sheet":"One","to":2}""",
            moveSheetCommand(sheets, 0, right = true)?.params
        )
        assertEquals(
            """{"sheet":"Three","to":0}""",
            moveSheetCommand(sheets, 2, right = false)?.params
        )
    }

    @Test
    fun `the first sheet cannot move left`() {
        assertNull(moveSheetCommand(sheets, 0, right = false))
    }

    @Test
    fun `a copy goes after its original`() {
        assertEquals(
            """{"sheet":"One","to":1,"copy":true}""",
            duplicateSheetCommand("One", 0).params
        )
    }

    @Test
    fun `no tab colour is sent as none`() {
        assertEquals("""{"sheet":"One","color":"none"}""", tabColorCommand("One", null).params)
    }
}

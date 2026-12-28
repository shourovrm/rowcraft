package io.github.shourovrm.rowcraft.tools

import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertAndColorTest {
    @Test
    fun `only spaces in a row count as one separator`() {
        assertEquals(
            """{"delimiters":[],"other":" ","treatConsecutive":true}""",
            splitCommand(" ").params
        )
        assertEquals(
            """{"delimiters":[],"other":",","treatConsecutive":false}""",
            splitCommand(",").params
        )
    }

    @Test
    fun `a colour filter names the colour or its absence`() {
        val red = 0xFFFF0000.toInt()
        assertEquals("""{"column":"B","fillColor":"#FF0000"}""", fillFilterCommand(1, red).params)
        assertEquals("""{"column":"B","fillColor":"none"}""", fillFilterCommand(1, null).params)
        assertEquals(
            """{"column":"B","fontColor":"automatic"}""",
            textFilterCommand(1, null).params
        )
    }
}

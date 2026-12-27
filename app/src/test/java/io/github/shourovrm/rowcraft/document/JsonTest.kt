package io.github.shourovrm.rowcraft.document

import io.github.shourovrm.rowcraft.engine.CellRange
import org.junit.Assert.assertEquals
import org.junit.Test

class JsonTest {
    @Test
    fun `quotes and backslashes are escaped and Bangla is left alone`() {
        assertEquals("{\"input\":\"\\\"হিসাব\\\"\\\\\"}", jsonObject("input" to "\"হিসাব\"\\"))
    }

    @Test
    fun `nested values are written and missing ones left out`() {
        val style = mapOf("font" to mapOf("bold" to true, "size" to 11))
        assertEquals(
            """{"style":{"font":{"bold":true,"size":11}},"rows":[1,2]}""",
            jsonObject("range" to null, "style" to style, "rows" to listOf(1, 2))
        )
    }

    @Test
    fun `columns past Z have two letters`() {
        val names = listOf(0, 25, 26, 701, 702).map(::columnName)
        assertEquals(listOf("A", "Z", "AA", "ZZ", "AAA"), names)
    }

    @Test
    fun `one cell has a single name`() {
        assertEquals("B3", CellRange(2u, 1u, 2u, 1u).name())
        assertEquals("B3:C9", CellRange(2u, 1u, 8u, 2u).name())
    }
}

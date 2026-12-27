package io.github.shourovrm.rowcraft.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumbersTest {
    @Test
    fun `a comma or Bangla digits make a number`() {
        assertEquals(1.5, parseDecimal("1,5")!!, 0.0)
        assertEquals(12.5, parseDecimal("১২.৫")!!, 0.0)
        assertNull(parseDecimal("twelve"))
    }

    @Test
    fun `a typed number is sent in the engine's form and other text is unchanged`() {
        assertEquals("3.5", typedValue("৩,৫"))
        assertEquals("10", typedValue("10"))
        assertEquals("=A1+1", typedValue("=A1+1"))
    }

    @Test
    fun `a colour is written without its alpha`() {
        assertEquals("#FF0080", hexColor(0xFFFF0080.toInt()))
    }
}

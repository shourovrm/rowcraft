package io.github.shourovrm.rowcraft.tools

import org.junit.Assert.assertEquals
import org.junit.Test

class NumbersTest {
    @Test
    fun `a typed number is sent in the engine's form and other text is unchanged`() {
        assertEquals("3.5", typedValue("৩,৫"))
        assertEquals("1000", typedValue("1,000"))
        assertEquals("=A1+1", typedValue("=A1+1"))
    }

    @Test
    fun `a colour is written without its alpha`() {
        assertEquals("#FF0080", hexColor(0xFFFF0080.toInt()))
    }
}

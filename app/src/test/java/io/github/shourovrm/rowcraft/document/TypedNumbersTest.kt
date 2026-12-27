package io.github.shourovrm.rowcraft.document

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TypedNumbersTest {
    @Test
    fun `a comma before the decimals and Bangla digits make a number`() {
        assertEquals(1.5, parseDecimal("1,5")!!, 0.0)
        assertEquals(12.5, parseDecimal(" ১২,৫ ")!!, 0.0)
        assertNull(parseDecimal("twelve"))
    }

    @Test
    fun `commas between thousands and lakhs are not decimals`() {
        assertEquals(1000.0, parseDecimal("1,000")!!, 0.0)
        assertEquals(100000.5, parseDecimal("1,00,000.5")!!, 0.0)
        assertEquals(-1234567.0, parseDecimal("-1,234,567")!!, 0.0)
    }
}

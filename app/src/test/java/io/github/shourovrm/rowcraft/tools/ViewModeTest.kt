package io.github.shourovrm.rowcraft.tools

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewModeTest {
    @Test
    fun `view mode shows no sheet that changes the workbook`() {
        assertTrue(ToolSheet.FullChart(1).opensInViewMode())
        assertTrue(ToolSheet.AllSheets.opensInViewMode())
        assertFalse(ToolSheet.Format.opensInViewMode())
        assertFalse(ToolSheet.Filter(0, 0).opensInViewMode())
    }
}

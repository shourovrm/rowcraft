package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.engine.ValidationRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationDraftTest {
    @Test
    fun `typed items become a comma list and a reference stays`() {
        val typed = ValidationDraft(ValidationKind.LIST, first = "Red\n Green \n")
        assertTrue(""""formula1":"Red,Green"""" in validationCommand(typed).params)
        val range = ValidationDraft(ValidationKind.LIST, first = "=A1:A5")
        assertTrue(""""formula1":"=A1:A5"""" in validationCommand(range).params)
    }

    @Test
    fun `numbers may be typed with a comma or Bangla digits`() {
        val draft = ValidationDraft(ValidationKind.DECIMAL, first = "১,৫", second = "9")
        assertTrue(""""formula1":"1.5","formula2":"9"""" in validationCommand(draft).params)
    }

    @Test
    fun `between needs both values`() {
        assertFalse(ValidationDraft(ValidationKind.WHOLE, first = "1").isComplete())
        assertTrue(ValidationDraft().isComplete())
    }

    @Test
    fun `an existing list is shown one item to a line`() {
        val rule = ValidationRule(
            "list", "between", "a,b", "", true, true, "", "", "warning", "", ""
        )
        val draft = validationDraft(rule)
        assertEquals("a\nb", draft.first)
        assertEquals("warning", draft.errorStyle)
    }
}

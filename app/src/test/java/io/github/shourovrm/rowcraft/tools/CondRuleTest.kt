package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.engine.RuleItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CondRuleTest {
    private fun item(rule: String) = RuleItem(rule, "A1:A5", null, null, emptyList(), "")

    @Test
    fun `a comparison sends its operator, value and style`() {
        val draft = CondDraft(CondKind.BETWEEN, "১", "5", fill = 0xFF00FF00.toInt())
        assertEquals(
            mapOf(
                "type" to "cellIs",
                "operator" to "between",
                "value" to "1",
                "value2" to "5",
                "style" to mapOf("fill" to "#00FF00")
            ),
            ruleParams(draft)
        )
    }

    @Test
    fun `bottom percent and colour scales have their own parameters`() {
        val bottom = ruleParams(CondDraft(CondKind.BOTTOM_PERCENT, "৫"))
        assertEquals(5, bottom["rank"])
        assertEquals(true, bottom["bottom"])
        assertEquals(true, bottom["percent"])
        assertNull(ruleParams(CondDraft(CondKind.COLOR_SCALE))["style"])
    }

    @Test
    fun `an edited rule replaces the one at its place`() {
        assertEquals("home.manageRules", ruleCommand(CondDraft(value = "1"), 2).id)
        assertEquals("home.conditionalFormat", ruleCommand(CondDraft(value = "1"), null).id)
    }

    @Test
    fun `a listed rule is read back into the editor`() {
        val between = draftOf(item("Cell Value between 2 and 9"))
        assertEquals(CondKind.BETWEEN, between?.kind)
        assertEquals("2" to "9", between?.value to between?.value2)
        assertEquals("done", draftOf(item("Cell Value contains \"done\""))?.value)
        assertEquals(CondKind.BOTTOM_PERCENT, draftOf(item("Bottom 10%"))?.kind)
        assertEquals(CondKind.NOT_BLANKS, draftOf(item("No Blanks"))?.kind)
    }

    @Test
    fun `a rule the editor cannot write is not offered for editing`() {
        assertNull(draftOf(item("Icon Set")))
    }
}

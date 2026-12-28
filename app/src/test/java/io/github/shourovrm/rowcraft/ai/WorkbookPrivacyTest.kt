package io.github.shourovrm.rowcraft.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkbookPrivacyTest {
    private val preferences = FakePreferences()
    private var names = setOf("id", "content://old")
    private val privacy = WorkbookPrivacy(preferences) { names }

    @Test
    fun privateColumnsAreKeptForEachSheet() {
        privacy.setPrivate("Sheet1", "Salary", true)
        privacy.setPrivate("Sheet1", "Home\naddress", true)
        privacy.setPrivate("Sheet2", "Name", true)
        assertEquals(setOf("Salary", "Home\naddress"), privacy.privateColumns("Sheet1"))
        privacy.setPrivate("Sheet1", "Salary", false)
        assertEquals(setOf("Home\naddress"), privacy.privateColumns("Sheet1"))
        names = setOf("another")
        assertEquals(emptySet<String>(), privacy.privateColumns("Sheet1"))
    }

    @Test
    fun choicesFollowAWorkbookSavedUnderANewName() {
        privacy.blocked = true
        privacy.setPrivate("Sheet1", "Salary", true)
        names = setOf("id", "content://new")
        privacy.followNames()
        // Opened again later: a new id, so only the new file is known.
        names = setOf("other id", "content://new")
        assertTrue(privacy.blocked)
        assertEquals(setOf("Salary"), privacy.privateColumns("Sheet1"))
    }

    @Test
    fun aBlockedWorkbookCanBeAllowedAgain() {
        assertFalse(privacy.blocked)
        privacy.blocked = true
        privacy.blocked = false
        assertFalse(privacy.blocked)
    }
}

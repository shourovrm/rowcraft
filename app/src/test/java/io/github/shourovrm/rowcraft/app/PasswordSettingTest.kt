package io.github.shourovrm.rowcraft.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordSettingTest {
    @Test
    fun `a new password is not empty and is typed the same twice`() {
        assertTrue(acceptsPassword("গোপন", "গোপন"))
        assertFalse(acceptsPassword("", ""))
        assertFalse(acceptsPassword("secret", "secre"))
    }
}

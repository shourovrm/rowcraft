package io.github.shourovrm.rowcraft.app

import android.content.Intent
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.files.OpenDocument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDecisionsTest {
    @Test
    fun `only content addresses of view, edit and send are taken`() {
        assertEquals("content://a", incomingUri(Intent.ACTION_VIEW, "content://a", null))
        assertEquals("content://a", incomingUri(Intent.ACTION_EDIT, "content://a", null))
        assertEquals("content://b", incomingUri(Intent.ACTION_SEND, null, "content://b"))
        assertNull(incomingUri(Intent.ACTION_VIEW, "file:///data/data/x", null))
        assertNull(incomingUri(Intent.ACTION_SEND, "content://a", null))
        assertNull(incomingUri(Intent.ACTION_MAIN, "content://a", null))
    }

    @Test
    fun `the save status follows the file`() {
        val saved = OpenDocument("1", "a.xlsx", "content://a", writable = true)
        assertEquals(R.string.app_status_saved, saveStatus(saved, dirty = false, saving = false))
        assertEquals(R.string.app_status_unsaved, saveStatus(saved, dirty = true, saving = false))
        assertEquals(R.string.app_status_saving, saveStatus(saved, dirty = true, saving = true))
        val failed = saved.copy(unwritten = true, writeFailed = true)
        assertEquals(
            R.string.app_status_not_saved,
            saveStatus(failed, dirty = false, saving = false)
        )
        val fresh = OpenDocument("2", "Untitled.xlsx")
        assertEquals(R.string.app_status_new, saveStatus(fresh, dirty = false, saving = false))
    }

    @Test
    fun `the top bar makes room for the keyboard only in a short window`() {
        assertFalse(showsTopBar(keyboardUp = true, windowHeight = 411.dp))
        assertTrue(showsTopBar(keyboardUp = false, windowHeight = 411.dp))
        assertTrue(showsTopBar(keyboardUp = true, windowHeight = 891.dp))
    }
}

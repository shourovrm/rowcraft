package io.github.shourovrm.rowcraft.files

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val DAY_MS = 24 * 60 * 60 * 1000L

class SharingTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `files older than a day are deleted`() {
        val now = 10 * DAY_MS
        folder.newFile("old.xlsx").setLastModified(now - DAY_MS - 1000)
        folder.newFile("new.pdf").setLastModified(now - DAY_MS + 1000)
        deleteOldFiles(folder.root, now)
        assertEquals(listOf("new.pdf"), folder.root.list()?.toList())
    }

    @Test
    fun `a folder that is not there is not a failure`() {
        deleteOldFiles(folder.root.resolve("share"), DAY_MS)
    }
}

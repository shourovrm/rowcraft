package io.github.shourovrm.rowcraft.files

import io.github.shourovrm.rowcraft.document.CellEntry
import io.github.shourovrm.rowcraft.document.EngineThreads
import io.github.shourovrm.rowcraft.document.FakeSession
import io.github.shourovrm.rowcraft.document.WorkbookController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class DocumentFilesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val session = FakeSession()
    private val files = FakeFiles()
    private val uri = "content://docs/হিসাব.xlsx"
    private val recovery by lazy { folder.root.resolve("recovery") }
    private val stores by lazy {
        RecoveryStores(
            RecoveryStore(recovery),
            EntryStore(recovery),
            LastOpenStore(recovery.resolve("last.open"))
        )
    }

    private class Parts(
        val controller: WorkbookController,
        val keeper: RecoveryKeeper,
        val documents: DocumentFiles
    )

    private fun TestScope.parts(): Parts {
        val engine = StandardTestDispatcher(testScheduler)
        val main = CoroutineScope(
            backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)
        )
        val controller = WorkbookController(session, EngineThreads(engine, engine), main)
        val keeper = RecoveryKeeper(controller, stores, engine)
        val loader = DocumentLoader(controller, files, folder.root.resolve("work"), engine)
        val documents = DocumentFiles(controller, files, loader, keeper, engine)
        return Parts(controller, keeper, documents)
    }

    private suspend fun Parts.openFile(password: String? = null) {
        files.contents[uri] = "old".toByteArray()
        documents.open(uri, password)
    }

    private suspend fun Parts.edit() {
        controller.change { execute("home.bold", "{}") }
    }

    private fun copyText(): String {
        val id = stores.copies.entries().single().id
        return stores.copies.contentFile(id).readText()
    }

    @Test
    fun `saving writes the file and drops the recovery copy`() = runTest {
        val parts = parts()
        parts.openFile()
        parts.edit()
        parts.keeper.update(parts.documents.document)
        parts.documents.saveTo(uri)
        assertArrayEquals("হিসাব.xlsx ${session.revision}".toByteArray(), files.contents[uri])
        assertTrue(stores.copies.entries().isEmpty())
        assertFalse(parts.documents.needsSaving())
    }

    @Test
    fun `the workbook counts as unwritten until the write is verified`() = runTest {
        val parts = parts()
        parts.openFile()
        parts.edit()
        var unwritten = false
        files.duringWrite = { unwritten = parts.documents.document.value?.unwritten == true }
        parts.documents.saveTo(uri)
        assertTrue(unwritten)
        assertFalse(parts.documents.document.value!!.unwritten)
    }

    @Test
    fun `a failed write keeps a recovery copy and stops autosave`() = runTest {
        val parts = parts()
        parts.openFile()
        parts.edit()
        files.writeFailure = SecurityException("revoked")
        val failure = runCatching { parts.documents.saveTo(uri) }.exceptionOrNull()
        assertTrue(failure is WriteFailedException)
        assertTrue(parts.documents.needsSaving())
        assertFalse(parts.documents.document.value!!.canAutosave(true))
        assertEquals("হিসাব.xlsx ${session.revision}", copyText())
        assertArrayEquals("old".toByteArray(), files.contents[uri])
    }

    @Test
    fun `an edit after saving is unsaved again and copied`() = runTest {
        val parts = parts()
        parts.openFile()
        parts.documents.saveTo(uri)
        parts.edit()
        parts.keeper.update(parts.documents.document)
        assertTrue(parts.documents.needsSaving())
        assertEquals("হিসাব.xlsx ${session.revision}", copyText())
    }

    @Test
    fun `a finished entry is dropped only once the next copy is written`() = runTest {
        val parts = parts()
        parts.documents.create("Untitled.xlsx", "new")
        val entry = CellEntry(0, 0, 0, "৫")
        parts.controller.entries.type(entry)
        parts.keeper.keepEntry("new", entry)
        parts.keeper.update(parts.documents.document)
        assertEquals(1, stores.copies.entries().size)

        parts.controller.entries.commit()
        runCurrent()
        assertEquals(entry, stores.entries.read("new"))
        parts.keeper.update(parts.documents.document)
        assertNull(stores.entries.read("new"))
        assertEquals("Untitled.xlsx ${session.revision}", copyText())
    }

    @Test
    fun `recovering brings the half-typed entry back`() = runTest {
        val parts = parts()
        val entry = CellEntry(0, 3, 1, "=SUM(")
        stores.copies.write(RecoveryEntry("kept", "a.xlsx", null), byteArrayOf(1))
        stores.entries.write("kept", entry)
        parts.documents.recover(stores.copies.entries().single(), stores.copies.contentFile("kept"))
        assertEquals(entry, parts.controller.entries.open.value)
        assertTrue(parts.documents.needsSaving())
    }

    @Test
    fun `a workbook opened with a password is not saved without asking`() = runTest {
        val parts = parts()
        parts.openFile(password = "secret")
        assertFalse(parts.documents.document.value!!.canAutosave(true))
        parts.documents.saveTo(uri)
        assertTrue(parts.documents.document.value!!.canAutosave(true))
    }

    @Test
    fun `closing forgets the copy and the place`() = runTest {
        val parts = parts()
        parts.documents.create("Untitled.xlsx")
        parts.edit()
        parts.keeper.update(parts.documents.document)
        parts.documents.close()
        assertTrue(stores.copies.entries().isEmpty())
        assertNull(stores.lastOpen.take())
        assertNull(parts.documents.document.value)
    }
}

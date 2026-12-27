package io.github.shourovrm.rowcraft.app

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class NoticeTest {
    /** Settings shows the copy in the app; the repository's NOTICE is the text to edit. */
    @Test
    fun theNoticeShownInTheAppIsTheRepositorysNotice() {
        // Unit tests run in app/.
        assertEquals(File("../NOTICE").readText(), File("src/main/res/raw/notice.txt").readText())
    }
}

package io.github.shourovrm.rowcraft.app

import androidx.annotation.StringRes
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.files.OpenDocument

/** The word or two under the workbook's name. */
@StringRes
fun saveStatus(document: OpenDocument, dirty: Boolean, saving: Boolean): Int = when {
    saving -> R.string.app_status_saving
    document.writeFailed -> R.string.app_status_not_saved
    document.unwritten || dirty -> R.string.app_status_unsaved
    document.uri == null -> R.string.app_status_new
    else -> R.string.app_status_saved
}

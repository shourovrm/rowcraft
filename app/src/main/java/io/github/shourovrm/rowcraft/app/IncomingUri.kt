package io.github.shourovrm.rowcraft.app

import android.content.Intent

/** The workbook another app asked for, when the intent carries one the app accepts. */
fun incomingUri(action: String?, data: String?, stream: String?): String? {
    val uri = when (action) {
        Intent.ACTION_VIEW, Intent.ACTION_EDIT -> data
        Intent.ACTION_SEND -> stream
        else -> null
    }
    // File paths from other apps could point into our private storage.
    return uri?.takeIf { it.startsWith("content://") }
}

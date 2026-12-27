package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.document.jsonObject
import kotlinx.coroutines.Job

/** An engine command and its parameters, as `execute` takes them. */
data class Command(val id: String, val params: String = "{}")

fun command(id: String, vararg params: Pair<String, Any?>) = Command(id, jsonObject(*params))

fun WorkbookController.send(command: Command): Job = edit { execute(command.id, command.params) }

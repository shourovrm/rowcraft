package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.document.jsonObject
import io.github.shourovrm.rowcraft.engine.CommandCall
import kotlinx.coroutines.Job

/** An engine command and its parameters, as `execute` takes them. */
data class Command(val id: String, val params: String = "{}")

fun command(id: String, vararg params: Pair<String, Any?>) = Command(id, jsonObject(*params))

fun WorkbookController.send(command: Command): Job = edit { execute(command.id, command.params) }

/** Runs [commands] as one undo step; when one fails, none of them has happened. */
fun WorkbookController.sendTogether(commands: List<Command>): Job =
    edit { executeTogether(commands.map { CommandCall(it.id, it.params) }) }

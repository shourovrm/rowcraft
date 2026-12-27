package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.document.cellName
import io.github.shourovrm.rowcraft.engine.TableCard
import io.github.shourovrm.rowcraft.engine.TableCards

/** The changed fields of a row form, as entries into their cells. */
fun rowWrites(table: TableCards, card: TableCard, fields: List<String>): List<Command> =
    fields.mapIndexedNotNull { index, text ->
        if (text == card.values[index]) return@mapIndexedNotNull null
        val cell = cellName(card.row.toInt(), table.firstCol.toInt() + index)
        command("cell.set", "cell" to cell, "input" to typedValue(text))
    }

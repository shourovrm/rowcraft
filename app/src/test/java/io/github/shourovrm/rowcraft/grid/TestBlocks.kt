package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.Line

/** Twenty columns of 64 and a hundred rows of 20 sheet units. */
fun testBlock(merges: List<CellRange> = emptyList()) = SheetBlock(
    sheet = 0,
    revision = 0uL,
    lines = BlockLines(
        rows = List(100) { Line(it.toUInt(), it * 20.0, 20f) },
        columns = List(20) { Line(it.toUInt(), it * 64.0, 64f) }
    ),
    content = BlockContent(merges = merges),
    bounds = BlockBounds(
        frozen = Offset.Zero,
        loaded = Area(0.0, 0.0, 1280.0, 2000.0),
        end = SheetPoint(1280.0, 2000.0)
    )
)

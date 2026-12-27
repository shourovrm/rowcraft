package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val CLOSE = 0.01

class ScrollingTest {
    private val view = GridViewport(screen = Size(448f, 824f))
    private val header = Offset(48f, 24f)
    private val end = SheetPoint(1000.0, 2000.0)

    @Test
    fun `a drag keeps to the direction it started in`() {
        val axis = ScrollAxis()
        assertEquals(Offset(20f, 0f), axis.along(Offset(20f, 5f)))
        assertEquals(Offset(1f, 0f), axis.along(Offset(1f, 30f)))
    }

    @Test
    fun `a drag that starts diagonally moves freely`() {
        val axis = ScrollAxis()
        assertEquals(Offset(20f, 15f), axis.along(Offset(20f, 15f)))
        assertEquals(Offset(0f, 30f), axis.along(Offset(0f, 30f)))
    }

    @Test
    fun `scrolling stops at both ends`() {
        assertEquals(0.0, view.scrolledBy(Offset(-50f, -50f), end).x, CLOSE)
        assertEquals(1000.0, view.scrolledBy(Offset(5000f, 0f), end).x, CLOSE)
    }

    @Test
    fun `zoom keeps the point under the fingers and stays in its limits`() {
        val zoomed = view.copy(x = 100.0).zoomedBy(2f, Offset(200f, 0f))
        assertEquals(2f, zoomed.zoom)
        assertEquals(200.0, zoomed.x, CLOSE)
        assertEquals(MAX_ZOOM, view.zoomedBy(100f, Offset.Zero).zoom)
    }

    @Test
    fun `a cell is shown with as little scrolling as it needs`() {
        val layout = GridLayout(view, header, Offset.Zero)
        val below = layout.revealing(Area(0.0, 1000.0, 64.0, 1020.0))
        assertEquals(220.0, below.y, CLOSE)
        assertEquals(0.0, layout.revealing(Area(0.0, 100.0, 64.0, 120.0)).y, CLOSE)
    }

    @Test
    fun `frozen lines stay while the rest scrolls`() {
        val layout = GridLayout(view.copy(y = 100.0), header, Offset(0f, 20f))
        assertEquals(10.0, layout.sheetPoint(Offset(60f, 34f)).y, CLOSE)
        assertEquals(130.0, layout.sheetPoint(Offset(60f, 54f)).y, CLOSE)
        assertEquals(2, layout.panes().size)
        val shown = layout.revealing(Area(0.0, 40.0, 64.0, 60.0))
        assertEquals(20.0, shown.y, CLOSE)
    }

    @Test
    fun `frozen lines that cover more than half the screen scroll`() {
        assertEquals(Offset(0f, 100f), usableFrozen(Offset(300f, 100f), view, header))
    }

    @Test
    fun `a merged block is one cell`() {
        val block = testBlock(listOf(rangeBetween(CellId(1, 1), CellId(2, 3))))
        assertEquals(CellId(1, 1), block.cellAt(SheetPoint(200.0, 50.0)))
        assertEquals(Area(64.0, 20.0, 256.0, 60.0), block.cellArea(CellId(2, 2)))
    }

    @Test
    fun `long text runs over empty neighbours only as far as it needs`() {
        val block = testBlock()
        val cell = CellId(0, 2)
        val area = block.cellArea(cell)!!
        val spilled = block.spillArea(cell, area, Overflow(0.0, 100.0))
        assertEquals(area.right + 128, spilled.right, CLOSE)
        assertTrue(spilled.left == area.left)
    }
}

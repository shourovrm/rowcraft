package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** A drag whose shorter side is at least this share of the longer one starts diagonally. */
private const val DIAGONAL = 0.5f

/** Keeps a scroll to the direction it started in, unless it started diagonally. */
class ScrollAxis {
    /** Ones for the directions that move, zeros for those that do not. */
    private var chosen: Offset? = null

    /** The part of [movement] that counts; the first movement chooses the directions. */
    fun along(movement: Offset): Offset {
        val mask = chosen ?: directions(movement)
        chosen = mask
        return Offset(movement.x * mask.x, movement.y * mask.y)
    }

    fun release() {
        chosen = null
    }

    private fun directions(movement: Offset): Offset {
        val across = abs(movement.x)
        val down = abs(movement.y)
        return when {
            min(across, down) >= max(across, down) * DIAGONAL -> Offset(1f, 1f)
            across > down -> Offset(1f, 0f)
            else -> Offset(0f, 1f)
        }
    }
}

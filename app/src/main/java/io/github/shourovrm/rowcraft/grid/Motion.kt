package io.github.shourovrm.rowcraft.grid

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.animateDecay
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** The fling: the sheet going on by itself. [scroll] moves it and answers whether it could. */
class Motion(
    private val scope: CoroutineScope,
    private val decay: DecayAnimationSpec<Float>,
    private val scroll: (Offset) -> Boolean
) {
    private var job: Job? = null
    private var flinging = false

    /** Stops what is moving; true when it was a fling. */
    fun stop(): Boolean {
        val stopped = flinging
        job?.cancel()
        flinging = false
        return stopped
    }

    /** [velocity] is the finger's speed in pixels a second; the content goes with it. */
    fun fling(velocity: Offset) {
        stop()
        if (velocity == Offset.Zero) return
        flinging = true
        job = scope.launch {
            coroutineScope {
                launch { decay(-velocity.x) { Offset(it, 0f) } }
                launch { decay(-velocity.y) { Offset(0f, it) } }
            }
            flinging = false
        }
    }

    private suspend fun decay(speed: Float, step: (Float) -> Offset) {
        var last = 0f
        AnimationState(0f, speed).animateDecay(decay) {
            val delta = value - last
            last = value
            // At the sheet's edge the fling is over: the next touch must not just stop it.
            if (delta != 0f && !scroll(step(delta))) cancelAnimation()
        }
    }
}

fun Velocity.asOffset() = Offset(x, y)

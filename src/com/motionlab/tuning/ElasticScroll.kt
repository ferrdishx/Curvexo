package com.motionlab.tuning

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

@Composable
internal fun Modifier.elasticEdges(): Modifier {
    if (!MotionOptions.current.elastic || MotionOptions.current.intensity != "full") return this
    val scope = rememberCoroutineScope()
    val limit = with(LocalDensity.current) { 76.dp.toPx() }
    val offset = remember { mutableFloatStateOf(0f) }
    val settle = remember { Animatable(0f) }
    val connection = remember(scope, limit) {
        object : NestedScrollConnection {
            private var returning: Job? = null

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val current = offset.floatValue
                if (source != NestedScrollSource.UserInput || current * available.y >= 0) return Offset.Zero
                returning?.cancel()
                val consumed = sign(available.y) * minOf(abs(available.y), abs(current))
                offset.floatValue = current + consumed
                return Offset(0f, consumed)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
                returning?.cancel()
                val current = offset.floatValue
                val resistance = .42f * (1f - (abs(current) / limit).coerceIn(0f, .9f))
                offset.floatValue = (current + available.y * resistance).coerceIn(-limit, limit)
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (offset.floatValue == 0f) return Velocity.Zero
                release(available.y)
                return Velocity(0f, available.y)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (available.y == 0f || returning?.isActive == true) return Velocity.Zero
                offset.floatValue = (available.y * .018f).coerceIn(-limit * .65f, limit * .65f)
                release(available.y)
                return Velocity(0f, available.y)
            }

            private fun release(velocity: Float) {
                returning?.cancel()
                returning = scope.launch {
                    settle.snapTo(offset.floatValue)
                    settle.animateTo(0f, spring(dampingRatio = .72f, stiffness = 320f),
                        initialVelocity = velocity.coerceIn(-limit * 5, limit * 5) * .3f) {
                        offset.floatValue = value
                    }
                }
            }
        }
    }
    return nestedScroll(connection).graphicsLayer { translationY = offset.floatValue }
}

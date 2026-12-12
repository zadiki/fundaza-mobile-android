package africa.fundaza.customer.ui.components

import kotlin.time.Clock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import kotlin.time.Instant

/** Seconds left until [deadline], ticking once a second; never negative. */
@Composable
fun rememberSecondsUntil(deadline: Instant?): State<Long?> = produceState<Long?>(initialValue = null, deadline) {
    if (deadline == null) {
        value = null
        return@produceState
    }
    while (true) {
        val left = (deadline - Clock.System.now()).inWholeSeconds.coerceAtLeast(0)
        value = left
        if (left == 0L) break
        delay(1_000)
    }
}

fun formatMinSec(seconds: Long): String = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"

package shkurko.lab.kit.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Свайп за край листалки: пейджер на первой или последней странице не может сдвинуться, и остаток жеста приходит
 * сюда (`Modifier.nestedScroll` над пейджером). Отпустили палец, протянув дальше [threshold] px, — [onEdge]:
 * `forward` — тянули влево (вперёд). Сам переход — тот же, что у тапа ([pageMove]).
 * Срабатывает сразу при отпускании (`onPreFling`), а не после броска: иначе соседняя тема ждала бы, пока пейджер
 * доиграет отскок края, — пауза между жестом и сдвигом выглядела как подвисание.
 */
class EdgeSwipe(private val threshold: Float, private val onEdge: (forward: Boolean) -> Unit) : NestedScrollConnection {
    private var pulled = 0f

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput) pulled += available.x
        return Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val distance = pulled
        pulled = 0f
        if (abs(distance) > threshold) onEdge(distance < 0)
        return Velocity.Zero
    }
}

/** [EdgeSwipe] с порогом в 56 dp; [onEdge] — свежий на каждый жест. */
@Composable
fun rememberEdgeSwipe(onEdge: (forward: Boolean) -> Unit): EdgeSwipe {
    val current by rememberUpdatedState(onEdge)
    val threshold = with(LocalDensity.current) { EDGE_SWIPE_THRESHOLD.toPx() }
    return remember(threshold) { EdgeSwipe(threshold) { current(it) } }
}

private val EDGE_SWIPE_THRESHOLD = 56.dp

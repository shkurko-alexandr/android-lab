package shkurko.lab.kit.designsystem.paging

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Сколько длится зелёная вспышка полосы в конце темы, прежде чем откроется следующая. */
const val FINISH_FLASH_MS = 600L

/**
 * Шаги темы: пройденные — зелёные, текущий — основным цветом, остальные — серые. Где ты — видно по текущему
 * шагу, сколько пройдено — по зелёным (у каверзных вопросов теории они могут расходиться с позицией).
 * Если шагов больше 20 — сплошная полоса: доля пройденного. [done] — тема закончена: всё зеленеет.
 * [isStarted] — шаг начат, но не пройден (опыт из нескольких действий): зелёный наполовину.
 */
@Composable
fun StepsBar(
    current: Int,
    total: Int,
    isDone: (Int) -> Boolean,
    done: Boolean,
    modifier: Modifier = Modifier,
    isStarted: (Int) -> Boolean = { false },
) {
    val doneColor = LabTheme.colors.done
    val currentColor by animateColorAsState(
        if (done) doneColor else MaterialTheme.colorScheme.primary,
        animationSpec = tween(FINISH_FLASH_MS.toInt() / 2),
        label = "steps",
    )
    if (total > MAX_SEGMENTS) {
        LinearProgressIndicator(
            progress = { doneShare(total, done, isDone) },
            color = doneColor,
            strokeCap = StrokeCap.Round,
            drawStopIndicator = {},
            modifier = modifier,
        )
        return
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(total) { i ->
            val state = stepState(i, current, done, isDone, isStarted)
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(
                        when (state) {
                            StepState.Current -> currentColor
                            StepState.Done -> doneColor
                            StepState.Started, StepState.Ahead -> MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                    ),
            ) {
                if (state == StepState.Started) {
                    Box(Modifier.fillMaxWidth(0.5f).fillMaxHeight().background(doneColor))
                }
            }
        }
    }
}

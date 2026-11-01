package shkurko.lab.kit.designsystem.component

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

// Листалка по шагам — общая для темы теории и темы опытов: полоса шагов, тап-зоны, вспышка в конце.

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
    val doneColor = LabTheme.colors.running
    val currentColor by animateColorAsState(
        if (done) doneColor else MaterialTheme.colorScheme.primary,
        animationSpec = tween(FINISH_FLASH_MS.toInt() / 2),
        label = "steps",
    )
    if (total > 20) {
        LinearProgressIndicator(
            progress = { if (done) 1f else (0 until total).count(isDone).toFloat() / total },
            color = doneColor,
            strokeCap = StrokeCap.Round,
            drawStopIndicator = {},
            modifier = modifier,
        )
        return
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(total) { i ->
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            done || i == current -> currentColor
                            isDone(i) -> doneColor
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                    ),
            ) {
                if (!done && i != current && isStarted(i)) {
                    Box(Modifier.fillMaxWidth(0.5f).fillMaxHeight().background(doneColor))
                }
            }
        }
    }
}

/** Куда ведёт жест по странице листалки (тап или свайп): на шаг, без оглядки на прогресс — кнопки решают иначе. */
enum class PageMove { PreviousPage, NextPage, PreviousTopic, NextTopic }

/** Зона «назад» у левого края — доля ширины страницы; правее — «вперёд». */
private const val BACK_ZONE = 1f / 3

/**
 * Тап по странице, [x] — доля ширины (0 — левый край, 1 — правый): вперёд ли. Как в читалке и сторис:
 * левая треть — назад, остальное — вперёд, без мёртвой зоны.
 */
fun isForwardTap(x: Float): Boolean = x >= BACK_ZONE

/**
 * Жест на странице [page] из `0..`[lastPage]: страница 0 — стартовый экран темы. Листает на соседнюю страницу,
 * а с краёв — в соседнюю тему: назад со стартового экрана — в прошлую, вперёд с последней страницы — в следующую.
 */
fun pageMove(forward: Boolean, page: Int, lastPage: Int): PageMove = when {
    !forward && page == 0 -> PageMove.PreviousTopic
    !forward -> PageMove.PreviousPage
    page == lastPage -> PageMove.NextTopic
    else -> PageMove.NextPage
}

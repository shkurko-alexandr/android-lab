package shkurko.lab.kit.theory

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import shkurko.lab.kit.designsystem.component.Crumb
import shkurko.lab.kit.designsystem.component.PathLine
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Надстрочка экрана темы. На стартовом экране — точки разделов: где мы среди разделов курса.
 * На карточках — раздел акцентной крошкой и точки тем. Сменяется плавно (crossfade), высота одна —
 * значки в строке названия не прыгают.
 */
@Composable
internal fun TopicOverline(
    intro: Boolean,
    theory: Theory,
    part: TheoryPart,
    topic: TheoryTopic,
    readIds: Set<String>,
    onOpenPart: () -> Unit,
) {
    AnimatedContent(intro, transitionSpec = { titleFade }, label = "overline") { onIntro ->
        if (onIntro) {
            PartDots(theory, part, readIds)
        } else {
            // «Раздел › Тема» без «Теории»: к ней ведёт крошка раздела, а с раздела — его заголовок
            PathLine(listOf(Crumb(part.title, onOpenPart))) {
                val number = part.topics.indexOf(topic)
                StepDots(
                    count = part.topics.size,
                    current = number,
                    isDone = { part.topics[it].isDone(readIds) },
                    description = "Тема " + (number + 1) + " из " + part.topics.size,
                    modifier = Modifier.padding(start = LabTheme.spacing.s),
                )
            }
        }
    }
}

/**
 * Название экрана темы: на стартовом экране — «Раздел Название» («Раздел» акцентом: отделён от названия
 * без лишних символов), на карточках — тема. Процент прочитанного — в строке шагов под шапкой.
 */
@Composable
internal fun TopicName(intro: Boolean, part: TheoryPart, topic: TheoryTopic) {
    AnimatedContent(intro, transitionSpec = { titleFade }, label = "title") { onIntro ->
        if (onIntro) {
            val accent = MaterialTheme.colorScheme.primary
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = accent)) { append("Раздел ") }
                    append(part.title)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Text(topic.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private val titleFade = fadeIn(tween(TITLE_FADE_MS)) togetherWith fadeOut(tween(TITLE_FADE_MS))

/** Смена заголовка между стартовым экраном и карточками. */
private const val TITLE_FADE_MS = 300

/** Сколько длится зелёная вспышка полосы в конце темы, прежде чем откроется следующая. */
internal const val FINISH_FLASH_MS = 600L

/**
 * Шаги темы: прочитанные карточки — зелёные, текущая — основным цветом, остальные — серые. Где ты — видно по
 * текущему шагу и «5 / 19», сколько прочитано — по зелёным (у каверзных вопросов они могут расходиться с позицией).
 * Если карточек больше 20 — сплошная полоса: доля прочитанного. [done] — тема закончена: всё зеленеет.
 */
@Composable
internal fun TopicSteps(
    current: Int,
    total: Int,
    isRead: (Int) -> Boolean,
    done: Boolean,
    modifier: Modifier = Modifier,
) {
    val read = LabTheme.colors.running
    val currentColor by animateColorAsState(
        if (done) read else MaterialTheme.colorScheme.primary,
        animationSpec = tween(FINISH_FLASH_MS.toInt() / 2),
        label = "steps",
    )
    if (total > 20) {
        LinearProgressIndicator(
            progress = { if (done) 1f else (0 until total).count(isRead).toFloat() / total },
            color = read,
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
                            isRead(i) -> read
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                    ),
            )
        }
    }
}

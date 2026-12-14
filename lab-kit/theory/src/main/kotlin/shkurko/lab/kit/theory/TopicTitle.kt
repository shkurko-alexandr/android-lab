package shkurko.lab.kit.theory

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
                val index = part.topics.indexOf(topic)
                StepDots(
                    count = part.topics.size,
                    current = index,
                    isDone = { part.topics[it].isDone(readIds) },
                    description =
                        "Тема " + theory.topicNumber(topic) + ", " + (index + 1) + "-я из " + part.topics.size +
                            " в разделе",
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

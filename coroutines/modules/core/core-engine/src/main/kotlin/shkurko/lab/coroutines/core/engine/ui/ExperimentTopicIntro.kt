package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.GOAL_LABEL
import shkurko.lab.coroutines.core.engine.model.StepLabel
import shkurko.lab.coroutines.core.engine.progress.TopicProgress
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.text.plural
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Стартовый экран темы — как у теории: номер темы, о чём она и список шагов ([steps] — вид и название) с ✓ у пройденных.
 * Блоки — раздел ([section], только у первой темы раздела), тема, шаги — сходятся краями, как одна карточка
 * с разрезами: части видны порознь, но вместе.
 */
@Composable
internal fun ExperimentTopicIntro(
    topic: ExperimentTopic,
    section: SectionIntro?,
    topicCount: Int,
    steps: List<StepLabel>,
    progress: TopicProgress,
) {
    val content = MaterialTheme.colorScheme.onPrimaryContainer
    val muted = content.copy(alpha = 0.72f)
    val colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = content,
    )
    val shape = MaterialTheme.shapes.medium
    val square = CornerSize(0.dp)
    // блоки сходятся прямыми краями через узкий разрыв: скруглены только верх первого и низ последнего
    val top = shape.copy(bottomStart = square, bottomEnd = square)
    val middle = RectangleShape
    val bottom = shape.copy(topStart = square, topEnd = square)
    val padding = LabTheme.spacing.l + LabTheme.spacing.xs
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs)) {
        if (section != null) {
            Card(colors = colors, shape = top, modifier = Modifier.fillMaxWidth()) {
                SectionIntroBlock(section, muted, Modifier.padding(padding))
            }
        }
        Card(colors = colors, shape = if (section == null) top else middle, modifier = Modifier.fillMaxWidth()) {
            TopicIntroBlock(topic, topicCount, Modifier.padding(padding))
        }
        Card(colors = colors, shape = bottom, modifier = Modifier.fillMaxWidth().weight(1f)) {
            StepsBlock(steps, progress, muted, Modifier.verticalScroll(rememberScrollState()).padding(padding))
        }
    }
}

@Composable
private fun SectionIntroBlock(section: SectionIntro, muted: Color, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs)) {
        Text(section.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(section.title, style = MaterialTheme.typography.titleLarge)
        Text(
            section.subtitle.replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.bodyMedium,
            color = muted,
        )
    }
}

@Composable
private fun TopicIntroBlock(topic: ExperimentTopic, topicCount: Int, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.m)) {
        Column {
            Text(
                "${LessonLabels.TOPIC_WORD} ${topic.number} из $topicCount",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(topic.title, style = MaterialTheme.typography.headlineSmall)
        }
        Text(topic.summary, style = MaterialTheme.typography.bodyLarge)
        topic.goal?.let { goal ->
            Text(
                buildAnnotatedString {
                    // цвет — как у «Уроков N из M»: цель урока видна сразу
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)) {
                        append("$GOAL_LABEL: ")
                    }
                    append(goal)
                },
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun StepsBlock(steps: List<StepLabel>, progress: TopicProgress, muted: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            plural(steps.size, LessonLabels.STEP, LessonLabels.STEPS_2_TO_4, LessonLabels.STEPS_MANY)
                .replaceFirstChar { it.uppercase() } + " · пройдено ${progress.ranCount}",
            style = MaterialTheme.typography.labelLarge,
            color = muted,
        )
        Spacer(Modifier.height(LabTheme.spacing.s))
        steps.forEachIndexed { i, step ->
            Row(
                Modifier.padding(vertical = LabTheme.spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // номер и галочка — в одной ячейке по центру: названия опытов стоят ровно, «10» влезает
                Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                    if (progress.isRan(i)) {
                        Icon(
                            LabIcons.CheckCircle,
                            contentDescription = "Пройден",
                            tint = LabTheme.colors.running,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = muted)
                    }
                }
                // номер, значок вида, название — три ровные колонки: теорию от опыта видно по значку
                StepKindIcon(
                    step.kind,
                    tint = muted,
                    modifier = Modifier.padding(start = LabTheme.spacing.s).size(16.dp),
                )
                Text(
                    step.title,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = LabTheme.spacing.s),
                )
            }
        }
    }
}

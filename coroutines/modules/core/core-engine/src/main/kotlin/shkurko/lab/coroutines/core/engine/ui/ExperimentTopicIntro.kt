package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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

/** Стартовый экран темы — как у теории: номер темы, о чём она и список шагов ([steps] — вид и название) с ✓ у пройденных. */
@Composable
internal fun ExperimentTopicIntro(
    topic: ExperimentTopic,
    topicCount: Int,
    steps: List<StepLabel>,
    progress: TopicProgress,
) {
    val content = MaterialTheme.colorScheme.onPrimaryContainer
    val muted = content.copy(alpha = 0.72f)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = content,
        ),
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(LabTheme.spacing.l + LabTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.m),
        ) {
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
            // у текста над и под полосой свой воздух в высоте строки, у полосы — нет: добавляем, чтобы на глаз
            // промежутки были как между вопросом и целью
            HorizontalDivider(
                Modifier.padding(vertical = LabTheme.spacing.xs),
                color = content.copy(alpha = 0.2f),
            )
            Column {
                Text(
                    plural(
                        steps.size,
                        LessonLabels.STEP,
                        LessonLabels.STEPS_2_TO_4,
                        LessonLabels.STEPS_MANY,
                    ).replaceFirstChar {
                        it.uppercase()
                    } +
                        " · пройдено ${progress.ranCount}",
                    style = MaterialTheme.typography.labelLarge,
                    color = muted,
                )
                // с отступом строки шага — те же 12 dp, что над и под полосой: заголовок не слипается со списком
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
    }
}

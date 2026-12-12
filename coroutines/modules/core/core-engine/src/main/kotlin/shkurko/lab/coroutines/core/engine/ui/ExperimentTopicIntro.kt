package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.GOAL_LABEL
import shkurko.lab.coroutines.core.engine.model.StepLabel
import shkurko.lab.coroutines.core.engine.progress.TopicProgress
import shkurko.lab.kit.designsystem.component.SectionIntro
import shkurko.lab.kit.designsystem.component.StartPage
import shkurko.lab.kit.designsystem.component.StartPageStep
import shkurko.lab.kit.designsystem.text.plural
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Стартовый экран темы — тот же, что у теории ([StartPage]): вопрос, цель и шаги ([steps]) со значками вида. */
@Composable
internal fun ExperimentTopicIntro(
    topic: ExperimentTopic,
    section: SectionIntro?,
    topicCount: Int,
    steps: List<StepLabel>,
    progress: TopicProgress,
) {
    val count = plural(steps.size, LessonLabels.STEP, LessonLabels.STEPS_2_TO_4, LessonLabels.STEPS_MANY)
    StartPage(
        label = "${LessonLabels.TOPIC_WORD} ${topic.number} из $topicCount",
        title = topic.title,
        stepsTitle = "$count · пройдено ${progress.ranCount}",
        steps = steps.mapIndexed { i, step ->
            StartPageStep(step.title, done = progress.isRan(i)) { tint -> StepKindIcon(step.kind, tint = tint) }
        },
        section = section,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.m)) {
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
}

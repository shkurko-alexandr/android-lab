package shkurko.lab.coroutines.lessons.content

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.experiments.experimentTopic
import shkurko.lab.coroutines.lessons.model.LessonStep

class LessonTopicTest {

    @Test
    fun lessonExperimentDiffersFromItsSourceOnlyByDescription() {
        // Урок подставляет своё описание опыта; остальное — как в теме опытов. Потерянный plainThreads вернул бы
        // кнопку опыта на обычных потоках сразу, до его конца.
        val env = ExperimentEnv(CoroutineScope(Job()), Tracer())
        val wrong = lessons.flatMap { lesson ->
            lesson.topic.experiments(env).mapNotNull { shown ->
                val step = lesson.steps.filterIsInstance<LessonStep.Experiment>().first { it.id == shown.id }
                val source = experimentTopic(step.topic).experiments(env).first { it.id == shown.id }
                "урок ${lesson.number}, ${shown.id}".takeIf { shown.flags() != source.flags() }
            }
        }
        assertTrue(wrong.isEmpty(), "опыт урока потерял настройки опыта:\n" + wrong.joinToString("\n"))
    }

    private fun Experiment.flags() = listOf(
        id,
        title,
        steps.map {
            it.label
        },
        timeline,
        logThreads,
        plainThreads,
        logGap,
    )
}

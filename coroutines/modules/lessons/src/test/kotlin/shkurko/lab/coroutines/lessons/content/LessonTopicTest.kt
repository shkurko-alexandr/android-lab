package shkurko.lab.coroutines.lessons.content

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.experiments.testing.testingExperiments
import shkurko.lab.coroutines.lessons.model.Lesson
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
                val source = step.topic.experiments(env).first { it.id == shown.id }
                "урок ${lesson.number}, ${shown.id}".takeIf { shown.flags() != source.flags() }
            }
        }
        assertTrue(wrong.isEmpty(), "опыт урока потерял настройки опыта:\n" + wrong.joinToString("\n"))
    }

    @Test
    fun ownDescriptionKeepsLabelOfLogTime() {
        val env = ExperimentEnv(CoroutineScope(Job()), Tracer())
        val lesson = Lesson(
            number = 1,
            id = "own-description",
            title = "",
            question = "",
            goal = "",
            introduces = emptyList(),
            steps = listOf(LessonStep.Experiment(testingExperiments, "virtual-time", description = "своё описание")),
        )
        val shown = lesson.topic.experiments(env).single()
        val source = testingExperiments.experiments(env).first { it.id == "virtual-time" }
        assertEquals("своё описание", shown.description)
        assertEquals(source.flags(), shown.flags())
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
        logTimeLabel,
    )
}

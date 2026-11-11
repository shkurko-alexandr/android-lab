package shkurko.lab.coroutines.lessons.content

import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonStep
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.theory.TheoryCard

/**
 * Уроки текстом, как их читает ученик, — для трёх чтений (skill `content-review`). Файлы пишутся, только если задана
 * папка: `LESSON_TEXT_DIR=<папка> ./gradlew :lessons:testDebugUnitTest --tests '*LessonTextTest*' --rerun`.
 */
class LessonTextTest {

    @Test
    fun everyStepOfEveryLessonIsRenderedInOrder() {
        val dir = System.getenv("LESSON_TEXT_DIR")?.let { File(it).apply { mkdirs() } }
        lessons.forEach { lesson ->
            val text = render(lesson)
            val headings = text.lines().filter { it.startsWith("## ") }.map { it.substringBefore(" · ") }
            assertEquals(
                lesson.steps.indices.map {
                    "## ${lesson.number}.${it + 1}"
                },
                headings,
                "урок ${lesson.number}",
            )
            dir?.resolve("%02d-%s.md".format(lesson.number, lesson.id))?.writeText(text)
        }
    }

    private fun render(lesson: Lesson): String = buildString {
        appendLine("# Урок ${lesson.number}. ${lesson.title}")
        appendLine("Модуль ${moduleOf(lesson).number}. ${moduleOf(lesson).title}")
        appendLine("Вопрос урока: ${lesson.question}")
        appendLine("После урока сможешь: ${lesson.goal}")
        val experiments = lesson.topic.experiments(ExperimentEnv(CoroutineScope(Job()), Tracer())).associateBy { it.id }
        lesson.steps.forEachIndexed { index, step ->
            appendLine()
            val number = "${lesson.number}.${index + 1}"
            when (step) {
                is LessonStep.CardStep -> append(card(number, step.shown(coroutinesTheory)))

                is LessonStep.Experiment -> {
                    val experiment = experiments.getValue(step.id)
                    appendLine("## $number · опыт «${experiment.title}» (${step.topic}/${step.id})")
                    appendLine(experiment.description)
                    appendLine("Кнопки: ${experiment.steps.joinToString(" → ") { it.label }}")
                    appendLine(fenced(experimentCode(step.topic, step.id)))
                }
            }
        }
    }

    private fun card(number: String, card: TheoryCard): String = buildString {
        val kind = if (card.question != null) "проверь себя" else "карточка"
        appendLine("## $number · $kind «${card.title}» — ${card.subtitle} (${card.id})")
        card.question?.let { appendLine("Вопрос: $it") }
        if (card.question != null) card.code?.let { appendLine(fenced(it)) }
        appendLine(if (card.question != null) "Ответ (по кнопке): ${card.definition}" else card.definition)
        if (card.analogy.isNotBlank()) appendLine("Аналогия: ${card.analogy}")
        if (card.question == null) card.code?.let { appendLine(fenced(it)) }
        card.bad?.let { appendLine("Плохо:\n${fenced(it)}") }
        card.good?.let { appendLine("Так лучше:\n${fenced(it)}") }
    }

    private fun fenced(code: String): String = "```kotlin\n$code\n```"
}

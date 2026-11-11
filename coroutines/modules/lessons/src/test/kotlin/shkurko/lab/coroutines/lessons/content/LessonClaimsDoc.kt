package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonStep
import shkurko.lab.coroutines.lessons.model.StepRole
import shkurko.lab.coroutines.lessons.model.role
import shkurko.lab.coroutines.theory.coroutinesTheory

/** docs/LESSON_CLAIMS.md — таблицы «утверждение × роль» из уроков; сверяет `LessonClaimsDocTest`. */
object LessonClaimsDoc {
    private val roles = listOf(StepRole.Explanation, StepRole.Show, StepRole.Transfer)
    private const val UNMARKED =
        "*Шаги ещё не размечены: утверждения — план, шаги — `LESSONS_PLAN.md`, «Каркас по методике».*"

    fun render(): String = buildString {
        appendLine("# Утверждения уроков Coroutines Lab")
        appendLine()
        appendLine("Генерирует `LessonClaimsDocTest` из уроков (`claims` урока, `serves` шага) — руками не править.")
        appendLine(
            "Обновить: `UPDATE_DOCS=1 ./gradlew :lessons:testDebugUnitTest --tests '*LessonClaimsDocTest*' --rerun`.",
        )
        appendLine("Правила таблицы — `docs/product/content/METHOD.md`, раздел 2; проверяет `LessonClaimsTest`.")
        appendLine("`N.M` — шаг M урока N; «—» — пусто.")
        appendLine()
        val planned = lessons.filter { it.claims.isNotEmpty() }
        appendLine("Без таблицы: уроки ${ranges((lessons - planned.toSet()).map { it.number })}.")
        appendLine()
        planned.groupBy { moduleOf(it) }.forEach { (module, inModule) ->
            appendLine("## Модуль ${module.number}. ${module.title}")
            appendLine()
            inModule.forEach { lessonSection(it) }
        }
    }

    private fun StringBuilder.lessonSection(lesson: Lesson) {
        appendLine("### У${lesson.number}. ${lesson.title}")
        appendLine()
        val notes = lesson.steps.withIndex().filter { it.value.role == StepRole.Question }
            .map { (index, step) -> "Вопрос — ${label(lesson, index, step)}." }
            .plus(UNMARKED.takeIf { lesson.steps.any { it.role != StepRole.Question && it.serves.isEmpty() } })
            .filterNotNull()
        if (notes.isNotEmpty()) {
            notes.forEach { appendLine(it) }
            appendLine()
        }
        appendLine("| Утверждение | Объяснение | Показ | Перенос |")
        appendLine("|---|---|---|---|")
        lesson.claims.forEach { claim ->
            val cells = roles.map { role -> stepsOf(claim, role).ifEmpty { listOf("—") }.joinToString("; ") }
            appendLine("| $claim | ${cells.joinToString(" | ")} |")
        }
        appendLine()
    }

    /** Шаги всего курса, которые служат утверждению в этой роли: объяснение может стоять в другом уроке. */
    private fun stepsOf(claim: Claim, role: StepRole): List<String> = lessons.flatMap { lesson ->
        lesson.steps.withIndex().filter { (_, step) -> claim in step.serves && step.role == role }
            .map { (index, step) -> label(lesson, index, step) }
    }

    /** 24, 28, 29, 30 → «24, 28–30». */
    private fun ranges(numbers: List<Int>): String = numbers.fold(mutableListOf<IntRange>()) { acc, n ->
        val last = acc.lastOrNull()
        if (last != null && last.last == n - 1) acc[acc.lastIndex] = last.first..n else acc.add(n..n)
        acc
    }.joinToString { if (it.first == it.last) "${it.first}" else "${it.first}–${it.last}" }

    private fun label(lesson: Lesson, index: Int, step: LessonStep): String {
        val what = when (step) {
            is LessonStep.CardStep -> "«${step.shown(coroutinesTheory).title}»"
            is LessonStep.Experiment -> "`${step.topic}/${step.id}`"
        }
        return "${lesson.number}.${index + 1} $what"
    }
}

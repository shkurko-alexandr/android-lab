package shkurko.lab.coroutines.lessons.content

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.StepRole
import shkurko.lab.coroutines.lessons.model.role

/**
 * Таблица урока «утверждение × роль» — docs/product/content/METHOD.md, раздел 2: шаг служит утверждению своего урока,
 * объяснено один раз на курс, показано и перенесено — не больше раза, объяснение — раньше показа и переноса.
 * Уроки без плана или с неразмеченными шагами — долг [ClaimsDebt].
 */
class LessonClaimsTest {

    @Test
    fun lessonAnswersTwoOrThreeClaims() {
        val wrong = lessons.associateWith { it.claims.size }.filterValues { it !in CLAIMS_RANGE }
        assertDebt(ClaimsDebt.unplanned, wrong, "утверждений в уроке — от 2 до 3")
    }

    @Test
    fun claimIsOneFact() {
        val compound = lessons.associateWith { lesson -> lesson.claims.filter { ';' in it.text } }
            .filterValues { it.isNotEmpty() }
        assertDebt(
            ClaimsDebt.compound,
            compound,
            "утверждение из двух фактов через «;»: разделить или оставить главное",
        )
    }

    @Test
    fun stepsAndClaimsOfLessonMatch() {
        val wrong = lessons.associateWith { lesson ->
            val unmarked = lesson.steps.withIndex()
                .filter { (_, step) -> step.role != StepRole.Question && step.serves.isEmpty() }
                .map { (index, _) -> "шаг ${lesson.number}.${index + 1} без утверждения" }
            val asked = lesson.steps.withIndex()
                .filter { (_, step) -> step.role == StepRole.Question && step.serves.isNotEmpty() }
                .map { (index, _) -> "ситуация ${lesson.number}.${index + 1} — вопрос урока, не утверждения" }
            val served = lesson.steps.flatMap { it.serves }.toSet()
            val foreign = (served - lesson.claims.toSet()).map { "«$it» — не из таблицы урока" }
            val idle = lesson.claims.filter { it !in served }.map { "«$it» — ни один шаг урока не служит" }
            unmarked + asked + foreign + idle
        }.filterValues { it.isNotEmpty() }
        assertDebt(ClaimsDebt.unmarked, wrong, "шаги урока и его утверждения не сходятся")
    }

    @Test
    fun claimIsExplainedOnceInCourse() {
        val twice = claimSteps.filter { (_, steps) -> steps.count { it.role == StepRole.Explanation } > 1 }
            .map { (claim, steps) -> "«$claim»: ${steps.filter { it.role == StepRole.Explanation }}" }
        assertEquals(emptyList<String>(), twice, "утверждение объяснено дважды: дальше — ссылка назад")
        val unexplained = lessons.associateWith { lesson ->
            lesson.claims.filter {
                firstLessonOf(it) == lesson && claimSteps[it].orEmpty().none { s -> s.isExplanation }
            }
        }.filterValues { it.isNotEmpty() }
        assertDebt(ClaimsDebt.unexplained, unexplained, "утверждение без объяснения — дыра")
    }

    @Test
    fun claimIsShownAndTransferredAtMostOnce() {
        val twice = claimSteps.flatMap { (claim, steps) ->
            listOf(StepRole.Show, StepRole.Transfer).mapNotNull { role ->
                steps.filter { it.role == role }.takeIf { it.size > 1 }?.let { "«$claim», $role: $it" }
            }
        }
        assertEquals(emptyList<String>(), twice, "утверждение показано или перенесено дважды — дубль")
    }

    @Test
    fun explanationGoesBeforeShowAndTransfer() {
        val early = claimSteps.flatMap { (claim, steps) ->
            val explained = steps.firstOrNull { it.isExplanation } ?: return@flatMap emptyList()
            steps.filter { !it.isExplanation && it < explained }.map { "«$claim»: $it раньше объяснения $explained" }
        }
        assertEquals(emptyList<String>(), early, "показ или перенос раньше объяснения")
    }

    /** Нарушители — ровно те, что в долге: новый не пройдёт, исправленный надо из долга вычеркнуть. */
    private fun assertDebt(debt: Set<Int>, found: Map<Lesson, Any>, rule: String) {
        val details = found.map { (lesson, what) -> "урок ${lesson.number}: $what" }
        assertEquals(debt.sorted(), found.keys.map { it.number }, "$rule; найдено: $details")
    }

    private companion object {
        val CLAIMS_RANGE = 2..3

        /** Шаг курса под утверждением: урок и номер шага с нуля; порядок — порядок курса. */
        data class Step(val lesson: Int, val index: Int, val role: StepRole) : Comparable<Step> {
            val isExplanation: Boolean get() = role == StepRole.Explanation

            override fun compareTo(other: Step): Int = compareValuesBy(this, other, { it.lesson }, { it.index })

            override fun toString(): String = "$lesson.${index + 1}"
        }

        val claimSteps: Map<Claim, List<Step>> = lessons.flatMap { lesson ->
            lesson.steps.withIndex().flatMap { (index, step) ->
                step.serves.map { it to Step(lesson.number, index, step.role) }
            }
        }.groupBy({ it.first }, { it.second })

        fun firstLessonOf(claim: Claim): Lesson = lessons.first { claim in it.claims }
    }
}

/** Уроки, ещё не размеченные по каркасу: номера убираются по мере прохода модулей (docs/LESSONS_PLAN.md). */
private object ClaimsDebt {
    /** Таблицы нет: уроки 27–46 ждут каркаса. */
    val unplanned: Set<Int> = (27..46).toSet()

    /** План есть, шаги ещё не переписаны под него. */
    val unmarked: Set<Int> = (27..46).toSet()

    /** Утверждения из плана, у которых ещё нет карточки-объяснения. */
    val unexplained: Set<Int> = emptySet()

    /** Составные утверждения каркаса: делятся при переделке модуля. */
    val compound: Set<Int> = setOf(1, 3, 4, 6, 8, 10, 11, 12, 13, 14, 15, 16, 18, 19, 20, 21, 23, 24, 25, 26)
}

package shkurko.lab.coroutines.lessons.content

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.definingStep

/**
 * Правила методики — docs/product/content/METHOD.md: введено — значит определено, не больше 3 новых понятий. Уроки проходят методику по модулям; ещё не пройденные записаны долгом ([MethodDebt]).
 */
class LessonMethodTest {

    @Test
    fun introducedConceptHasDefiningCardInItsLesson() {
        val undefined = lessons.associateWith { lesson -> lesson.introduces.filter { lesson.definingStep(it) == null } }
            .filterValues { it.isNotEmpty() }
        assertDebt(MethodDebt.undefined, undefined, "понятие введено, а карточки-определения в уроке нет")
    }

    @Test
    fun companionIsIntroducedTogetherWithItsMainConcept() {
        val apart = allConcepts.filter { it.companionOf != null }
            .filter { Course.lessonOf(it) != Course.lessonOf(it.companionOf!!) }
            .map { "«$it» (${Course.where(it)}) — спутник «${it.companionOf}» (${Course.where(it.companionOf!!)})" }
        assertEquals(emptyList<String>(), apart, "спутник вводится не в уроке главного понятия")
    }

    @Test
    fun lessonIntroducesAtMostThreeConcepts() {
        val overloaded = lessons.associateWith { lesson -> lesson.introduces.filter { it.companionOf == null } }
            .filterValues { it.size > CONCEPTS_MAX }
        assertDebt(MethodDebt.overloaded, overloaded, "больше $CONCEPTS_MAX новых понятий в уроке (спутники не в счёт)")
    }

    /** Нарушители — ровно те, что в долге: новый не пройдёт, исправленный надо из долга вычеркнуть. */
    private fun assertDebt(debt: Set<Int>, found: Map<Lesson, Any>, rule: String) {
        val details = found.map { (lesson, what) -> "урок ${lesson.number}: $what" }
        assertEquals(debt.sorted(), found.keys.map { it.number }, "$rule; найдено: $details")
    }

    private companion object {
        const val CONCEPTS_MAX = 3
    }
}

/** Уроки, которые ещё не приведены к методике: номера убираются по мере прохода модулей (docs/LESSONS_PLAN.md). */
private object MethodDebt {
    val undefined: Set<Int> = setOf(2, 3, 4, 6, 10, 11, 12, 19, 29, 46)
    val overloaded: Set<Int> = setOf(2, 4, 11)
}

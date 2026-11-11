package shkurko.lab.coroutines.lessons.content

import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.definingStep

/**
 * Правила методики — docs/product/content/METHOD.md: введено — значит определено, не больше 3 новых понятий, ссылки
 * на уроки — только назад, описание опыта просит прогноз. Уроки проходят методику по модулям; ещё не пройденные записаны долгом ([MethodDebt]).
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

    @Test
    fun lessonNumbersInTextPointOnlyBack() {
        val forward = lessons.flatMap { lesson ->
            val module = moduleOf(lesson).number
            pieces(lesson).flatMap { piece ->
                numberedLinks.findAll(piece.text)
                    .filter { link ->
                        val number = link.groupValues[2].toInt()
                        if (link.groupValues[1].startsWith("урок")) number > lesson.number else number > module
                    }
                    .map { "урок ${lesson.number} (модуль $module), ${piece.where}: «${it.value}» — вперёд" }
            }
        }
        assertEquals(emptyList<String>(), forward, "ссылка на урок или модуль дальше: вперёд — без номера, «позже»")
    }

    @Test
    fun experimentDescriptionEndsWithPrediction() {
        val telling = lessons.associateWith { lesson ->
            lesson.topic.experiments(ExperimentEnv(CoroutineScope(Job()), Tracer()))
                .filterNot { it.description.contains("предскаж", ignoreCase = true) }
                .map { it.id }
        }.filterValues { it.isNotEmpty() }
        assertDebt(
            MethodDebt.noPrediction,
            telling,
            "описание опыта не просит прогноз: предскажи → запусти → сверь",
        )
    }

    @Test
    fun backLinksAreBuiltFromLessonIdsNotDigits() {
        assertEquals(lessons.map { it.id }, lessonIdsInOrder, "порядок кодов уроков разошёлся с уроками")
        val sources = File("src/main/kotlin/shkurko/lab/coroutines/lessons/content").listFiles().orEmpty()
        assertTrue(sources.isNotEmpty(), "исходники уроков не нашлись")
        val digits = sources
            .flatMap { file ->
                file.readLines().filterNot { it.trimStart().startsWith("*") || it.trimStart().startsWith("/") }
                    .filter { lessonWithDigits.containsMatchIn(it) }
                    .map { "${file.name}: ${it.trim()}" }
            }
        assertEquals(emptyList<String>(), digits, "номер урока цифрой: писать \${lessonNumber(\"код-урока\")}")
    }

    /** Нарушители — ровно те, что в долге: новый не пройдёт, исправленный надо из долга вычеркнуть. */
    private fun assertDebt(debt: Set<Int>, found: Map<Lesson, Any>, rule: String) {
        val details = found.map { (lesson, what) -> "урок ${lesson.number}: $what" }
        assertEquals(debt.sorted(), found.keys.map { it.number }, "$rule; найдено: $details")
    }

    private companion object {
        const val CONCEPTS_MAX = 3
        val lessonWithDigits = Regex("""урок[а-яё]*\s+\d""", RegexOption.IGNORE_CASE)
        val numberedLinks = Regex("""(урок[а-яё]*|модул[а-яё]*)\s+(\d+)""", RegexOption.IGNORE_CASE)
    }
}

/** Уроки, которые ещё не приведены к методике: номера убираются по мере прохода модулей (docs/LESSONS_PLAN.md). */
private object MethodDebt {
    val undefined: Set<Int> = setOf(10, 11, 12, 19, 29, 46)
    val overloaded: Set<Int> = setOf(11)
    val noPrediction: Set<Int> = (10..47).toSet()
}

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
import shkurko.lab.coroutines.lessons.model.LessonStep
import shkurko.lab.coroutines.lessons.model.definingStep
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.theorytesting.OLD_TIME_UNIT

/**
 * Правила методики — docs/product/content/METHOD.md: введено — значит определено, не больше 3 новых понятий, ссылки
 * на уроки — только назад, описание опыта просит прогноз, шаги урока названы по-разному, видимый код опыта короткий. Уроки проходят методику по модулям; ещё не пройденные записаны долгом ([MethodDebt]).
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
    fun experimentDescriptionStartsWithGoal() {
        val sceneFirst = lessons.associateWith { lesson ->
            lesson.topic.experiments(ExperimentEnv(CoroutineScope(Job()), Tracer()))
                .filterNot { experiment -> goalWords.any { experiment.description.startsWith(it) } }
                .map { it.id }
        }.filterValues { it.isNotEmpty() }
        assertDebt(
            MethodDebt.sceneFirst,
            sceneFirst,
            "описание опыта начинается не с цели: первой фразой — что сравниваем или проверяем (AUTHOR.md, «Опыт»)",
        )
    }

    @Test
    fun stepTitlesOfLessonDiffer() {
        val same = lessons.associateWith { lesson ->
            val experiments = lesson.topic.experiments(ExperimentEnv(CoroutineScope(Job()), Tracer())).associateBy {
                it.id
            }
            lesson.steps.map { step ->
                when (step) {
                    is LessonStep.CardStep -> step.shown(coroutinesTheory).title
                    is LessonStep.Experiment -> experiments.getValue(step.id).title
                }
            }.groupingBy { it.lowercase() }.eachCount().filterValues { it > 1 }.keys
        }.filterValues { it.isNotEmpty() }
        assertDebt(
            MethodDebt.sameTitles,
            same,
            "два шага урока названы одинаково: опыт называется по сцене, а не как карточка",
        )
    }

    @Test
    fun visibleExperimentCodeFitsBudget() {
        val long = lessons.associateWith { lesson ->
            lesson.steps.filterIsInstance<LessonStep.Experiment>()
                .map { it.id to experimentCode(it.topic, it.id).lines().count(String::isNotBlank) }
                .filter { (_, lines) -> lines > CODE_LINES_MAX }
        }.filterValues { it.isNotEmpty() }
        assertDebt(
            MethodDebt.longCode,
            long,
            "видимого кода опыта (с функциями, которые он вызывает) больше $CODE_LINES_MAX строк",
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

    @Test
    fun timeInLessonsExperimentsAndTimelineIsWrittenWithLatinUnit() {
        val roots = listOf(
            "src/main/kotlin",
            "../experiments/src/main/kotlin",
            "../core/core-engine/src/main/kotlin",
        ).map(::File)
        assertTrue(roots.all { it.isDirectory }, "исходники уроков, опытов и движка не нашлись")
        val old = roots.flatMap { it.walk().filter { file -> file.extension == "kt" } }
            .flatMap { file ->
                file.readLines().filter { OLD_TIME_UNIT.containsMatchIn(it) }.map { "${file.name}: ${it.trim()}" }
            }
        assertEquals(emptyList<String>(), old, "время — «2s», «800ms», а не «2 с», «800 мс» (CARDS.md)")
    }

    @Test
    fun inlineCodeInCardTextIsShort() {
        val long = lessons.associateWith { lesson ->
            lesson.cardSteps.map { it.shown(coroutinesTheory) }.flatMap { card ->
                inlineCode.findAll(listOfNotNull(card.question, card.definition).joinToString("\n"))
                    .map { it.groupValues[1] }.filter { it.length > INLINE_CODE_MAX }.map { "${card.id}: `$it`" }
            }
        }.filterValues { it.isNotEmpty() }
        assertDebt(
            MethodDebt.longInlineCode,
            long,
            "`код` в тексте карточки длиннее $INLINE_CODE_MAX знаков: в тексте по ширине он не переносится и " +
                "растягивает строку дырами — в код карточки или короче",
        )
    }

    /** Нарушители — ровно те, что в долге: новый не пройдёт, исправленный надо из долга вычеркнуть. */
    private fun assertDebt(debt: Set<Int>, found: Map<Lesson, Any>, rule: String) {
        val details = found.map { (lesson, what) -> "урок ${lesson.number}: $what" }
        assertEquals(debt.sorted(), found.keys.map { it.number }, "$rule; найдено: $details")
    }

    private companion object {
        const val CONCEPTS_MAX = 3
        const val CODE_LINES_MAX = 30

        /** Две трети строки телефона моноширинным шрифтом (~31 знак, `TheoryContentRules.MAX_LIST_ITEM_WIDTH`). */
        const val INLINE_CODE_MAX = 21 // `limitedParallelism(1)` — проверено на телефоне
        val goalWords = listOf("Сравним", "Проверим", "Посмотрим", "Узнаем")
        val inlineCode = Regex("`([^`]+)`")
        val lessonWithDigits = Regex("""урок[а-яё]*\s+\d""", RegexOption.IGNORE_CASE)
        val numberedLinks = Regex("""(урок[а-яё]*|модул[а-яё]*)\s+(\d+)""", RegexOption.IGNORE_CASE)
    }
}

/** Уроки, которые ещё не приведены к методике: номера убираются по мере прохода модулей (docs/LESSONS_PLAN.md). */
private object MethodDebt {
    val undefined: Set<Int> = setOf(46)
    val overloaded: Set<Int> = emptySet()
    val noPrediction: Set<Int> = (41..47).toSet()

    /** Опыты с подставками и классами на вкладке «Код»: убираются при переделке модуля. */
    val longCode: Set<Int> = setOf(42, 43, 44)

    /** `Код` в тексте карточки длиннее предела (CARDS.md, «Код, `id`, оформление»): правится при проходе модуля. */
    val longInlineCode: Set<Int> =
        setOf(1, 29, 41, 42, 43, 44, 45, 46, 47)

    /** Опыт назван как карточка своего урока: переименовать по сцене при проходе модуля. */
    val sameTitles: Set<Int> = setOf(43, 44, 45, 46, 47)

    /** Описание опыта начинается со сцены, а не с цели: правило с модуля 11, старые модули — по решению владельца. */
    val sceneFirst: Set<Int> = (1..37).toSet() + (41..47)
}

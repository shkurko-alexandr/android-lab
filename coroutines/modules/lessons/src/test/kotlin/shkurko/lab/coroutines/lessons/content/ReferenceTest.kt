package shkurko.lab.coroutines.lessons.content

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.lessons.model.LessonStep
import shkurko.lab.coroutines.lessons.model.conceptIndex
import shkurko.lab.coroutines.lessons.model.experimentEntries
import shkurko.lab.coroutines.lessons.model.matching

/** Справочник из уроков — docs/product/specs/reference.md. */
class ReferenceTest {

    private val index = conceptIndex(lessons)

    @Test
    fun everyIntroducedConceptIsListedOnce() {
        val introduced = lessons.flatMap { it.introduces }
        assertEquals(introduced.size, index.size)
        assertEquals(introduced.toSet(), index.map { it.concept }.toSet())
    }

    @Test
    fun conceptOpensCardThatExplainsIt() {
        // «ошибка в await» — вопрос урока 19 целиком («почему try вокруг await не ловит»): хватит стартового экрана
        val startIsEnough = setOf(Concepts.asyncErrors)
        val atStart = index.filter { it.step == null && it.concept !in startIsEnough }
            .map { "${it.concept} (урок ${it.lesson.number})" }
        assertEquals(emptyList<String>(), atStart, "не нашлась карточка с понятием — откроется стартовый экран")
        index.forEach { entry ->
            entry.step?.let {
                assertTrue(entry.lesson.steps[it] is LessonStep.Card, "${entry.concept}: шаг — не карточка")
            }
        }
    }

    @Test
    fun conceptsAreSortedLatinFirst() {
        val titles = index.map { it.concept.title }
        assertEquals(titles.sortedWith(String.CASE_INSENSITIVE_ORDER), titles)
        assertTrue(titles.first().first() in 'A'..'z', "первым — термин латиницей: ${titles.first()}")
    }

    @Test
    fun apiNamesKeepTheirCaseAndTermsStartCapitalized() {
        val titles = index.associate { it.concept.title to it.title }
        assertEquals("async", titles["async"])
        assertEquals("callbackFlow", titles["callbackFlow"])
        assertEquals("Главный поток", titles["главный поток"])
    }

    @Test
    fun hintDoesNotRepeatConceptTitle() {
        val repeats = index.filter { it.hint.equals(it.concept.title, ignoreCase = true) }.map { it.concept.title }
        assertEquals(emptyList<String>(), repeats)
    }

    @Test
    fun queryFiltersByConceptOrLessonTitle() {
        assertTrue(index.matching("mutex").any { it.concept.title == "Mutex" })
        assertTrue(index.matching("Таймауты").all { it.lesson.title == "Таймауты" || "аймаут" in it.concept.title })
        assertEquals(index, index.matching("  "))
    }

    @Test
    fun experimentEntriesPointToExperimentStepsInLessonOrder() {
        lessons.forEach { lesson ->
            val entries = lesson.experimentEntries()
            val steps = lesson.steps.filterIsInstance<LessonStep.Experiment>()
            assertEquals(steps.size, entries.size, "урок ${lesson.number}")
            entries.zip(steps).forEach { (entry, step) -> assertEquals(step, lesson.steps[entry.step]) }
        }
    }

    @Test
    fun shortcutsListExactlyTheLessonsThatUseThem() {
        val wrong = shortcuts.mapNotNull { shortcut ->
            val used = lessonsUsing(shortcut.usage)
            val listed = shortcut.lessons
            when {
                used.isEmpty() -> "${shortcut.code}: ни в одном уроке — убрать из справочника"
                listed == null && used.size <= MANY -> "${shortcut.code}: «во многих», а уроки $used"
                listed != null && listed != used -> "${shortcut.code}: $listed, а на деле $used"
                else -> null
            }
        }
        assertEquals(emptyList<String>(), wrong)
    }

    @Test
    fun everyCourseHelperSeenInLessonsIsListed() {
        val listed = shortcuts.joinToString(" ") { it.usage.pattern }
        val missing = courseHelpers().filter { name ->
            name !in LOOKS_LIKE_REAL_CODE && name !in listed &&
                lessonsUsing(Regex("""(?<![\w.])$name(?=\s*[({.]| \+)""")).isNotEmpty()
        }
        assertEquals(emptyList<String>(), missing, "свой код курса в уроках, а в «Сокращениях курса» его нет")
    }

    /**
     * Свой код курса, который может попасть в код урока: объявления верхнего уровня в `*Support.kt` опытов и то, что
     * движок даёт коду опытов — `Tracer`, `name`, `ExperimentEnv`, `Screen`.
     */
    private fun courseHelpers(): Set<String> {
        val topLevel = Regex("""(?m)^(?:suspend |inline )*(?:fun|val) (?:<[^>]*> )?(?:[\w<>?]+\.)?(\w+)""")
        val member = Regex("""(?m)^    (?:suspend |inline )*(?:fun|val) (?:<[^>]*> )?(?:[\w<>?]+\.)?(\w+)(?!.*,$)""")
        val support = File("../experiments/src/main/kotlin").walk().filter { it.name.endsWith("Support.kt") }
            .flatMap { file -> topLevel.findAll(file.readText()).map { it.groupValues[1] } }
        val engine = File("../core/core-engine/src/main/kotlin/shkurko/lab/coroutines/core/engine")
        val engineFiles = listOf("trace/Tracer.kt", "trace/Name.kt", "model/ExperimentTopic.kt", "model/Screen.kt")
        val provided = engineFiles.flatMap { path ->
            val text = File(engine, path).readText()
            (topLevel.findAll(text) + member.findAll(text)).map { it.groupValues[1] }
        }
        return (support + provided).toSet()
    }

    private fun lessonsUsing(usage: Regex): List<Int> =
        lessons.filter { lesson -> pieces(lesson).any { usage.containsMatchIn(it.text) } }.map { it.number }

    private companion object {
        /** «Во многих уроках» — больше стольких; меньше — номера уроков перечислены. */
        const val MANY = 8

        /** Свой код курса с именем настоящего API или обычной переменной — в справочнике не нужен. */
        val LOOKS_LIKE_REAL_CODE = setOf("scope", "viewModelScope", "screenScope", "runOnUiThread", "tracer")
    }
}

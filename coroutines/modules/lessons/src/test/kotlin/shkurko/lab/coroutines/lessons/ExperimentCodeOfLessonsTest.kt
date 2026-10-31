package shkurko.lab.coroutines.lessons

import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.code.ExperimentCode
import shkurko.lab.coroutines.core.engine.model.ExperimentAction
import shkurko.lab.coroutines.core.engine.model.LessonEnv
import shkurko.lab.coroutines.core.engine.model.Scenario
import shkurko.lab.coroutines.core.engine.trace.Tracer

/** Опыты всех тем: код из исходника совпадает с экраном, заголовки влезают в шапку, id не повторяются. */
class ExperimentCodeOfLessonsTest {

    private fun scenarios(lesson: shkurko.lab.coroutines.core.engine.model.Lesson) =
        lesson.scenarios(LessonEnv(CoroutineScope(Job()), Tracer()))

    @Test
    fun everyActionHasCodeAndSourceMatchesScreen() {
        allLessons.forEach { lesson ->
            val source = File("src/main/kotlin/${lesson.experimentsAsset}")
            assertTrue(source.exists(), "нет файла опытов: $source")
            val codes = ExperimentCode.extract(source.readText())
            val scenarios = scenarios(lesson)
            assertEquals(scenarios.size, codes.size, "тема ${lesson.number}: опыты и код не совпадают")
            codes.forEachIndexed { i, bodies ->
                val where = "тема ${lesson.number}, опыт ${scenarios[i].id}"
                assertEquals(scenarios[i].actions.size, bodies.size, "$where: действия и код не совпадают")
                bodies.forEach { code ->
                    assertTrue(code.isNotBlank(), "$where: пустой код")
                    assertTrue("watch()" !in code, "$where: остался watch()")
                }
            }
        }
    }

    @Test
    fun codeLinesFitScreenWidth() {
        val tooLong = allLessons.flatMap { lesson ->
            val codes = ExperimentCode.forLesson(
                scenarios(lesson),
                File("src/main/kotlin/${lesson.experimentsAsset}").readText(),
                File("src/main/kotlin/${lesson.studiedAsset}").takeIf { it.exists() }?.readText().orEmpty(),
            )
            scenarios(lesson).zip(codes).flatMap { (scenario, code) ->
                code.orEmpty().lines().filter { it.length > ExperimentCode.WIDTH }
                    .map { "тема ${lesson.number}, ${scenario.id}: ${it.length} › $it" }
            }
        }
        assertTrue(tooLong.isEmpty(), "строки кода шире экрана:\n" + tooLong.joinToString("\n"))
    }

    @Test
    fun descriptionsAreShortEnoughToKeepCodeOnScreen() {
        val long = allLessons.flatMap { lesson ->
            scenarios(lesson).filter { it.description.length > Scenario.DESCRIPTION_MAX }
                .map { "тема ${lesson.number}, ${it.id}: ${it.description.length}" }
        }
        assertTrue(long.isEmpty(), "длинные описания:\n" + long.joinToString("\n"))
    }

    @Test
    fun experimentHasAtMostTwoActions() {
        val many = allLessons.flatMap { lesson ->
            scenarios(lesson).filter { it.actions.size > Scenario.ACTIONS_MAX }
                .map { "тема ${lesson.number}, ${it.id}: ${it.actions.joinToString { a -> a.label }}" }
        }
        assertTrue(many.isEmpty(), "больше ${Scenario.ACTIONS_MAX} действий:\n" + many.joinToString("\n"))
    }

    @Test
    fun actionLabelsFitButtonInOneLine() {
        val long = allLessons.flatMap { lesson ->
            scenarios(lesson).flatMap { it.actions }.filter { it.label.length > ExperimentAction.LABEL_MAX }
                .map { "тема ${lesson.number}: «${it.label}»" }
        }
        assertTrue(long.isEmpty(), "подпись кнопки в две строки:\n" + long.joinToString("\n"))
    }

    @Test
    fun titlesFitHeaderAndIdsAreUnique() {
        allLessons.forEach { lesson ->
            val scenarios = scenarios(lesson)
            scenarios.forEach {
                assertTrue(
                    it.title.length <= Scenario.TITLE_MAX,
                    "тема ${lesson.number}: длинный заголовок «${it.title}»",
                )
            }
            assertEquals(scenarios.size, scenarios.map { it.id }.toSet().size, "тема ${lesson.number}: id повторяются")
        }
    }

    @Test
    fun studiedFunctionsKeepBodyWrappedAfterEquals() {
        val cut = allLessons.flatMap { lesson ->
            val experiments = File("src/main/kotlin/${lesson.experimentsAsset}").readText()
            val studied = File("src/main/kotlin/${lesson.studiedAsset}").takeIf { it.exists() }?.readText().orEmpty()
            ExperimentCode.extract(experiments).flatMap { bodies ->
                ExperimentCode.studied(bodies.joinToString("\n"), listOf(studied, experiments))
            }.filter { decl -> listOf("=", ":", "(").any { decl.trimEnd().endsWith(it) } }
                .map { "тема ${lesson.number}: ${it.lines().first()}" }
        }
        assertTrue(cut.isEmpty(), "у функций обрезано тело:\n" + cut.distinct().joinToString("\n"))
    }

    @Test
    fun codeTabShowsStudiedFunctionsTheExperimentCalls() {
        val lesson = allLessons.first { it.number == 2 }
        val experiments = File("src/main/kotlin/${lesson.experimentsAsset}").readText()
        val studied = File("src/main/kotlin/${lesson.studiedAsset}").readText()
        val bodies = ExperimentCode.extract(experiments)[scenarios(lesson).indexOfFirst { it.id == "sequential" }]

        val calls = ExperimentCode.studied(bodies.joinToString("\n"), listOf(studied, experiments))

        assertEquals(
            listOf("suspend fun loadDashboardSequential(", "suspend fun loadDashboardParallel("),
            calls.map { it.lines().first() },
        )
    }
}

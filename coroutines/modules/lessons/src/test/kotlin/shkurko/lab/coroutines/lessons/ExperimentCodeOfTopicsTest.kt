package shkurko.lab.coroutines.lessons

import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.code.ExperimentCode
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.trace.Tracer

/** Опыты всех тем: код из исходника совпадает с экраном, заголовки влезают в шапку, id не повторяются. */
class ExperimentCodeOfTopicsTest {

    private fun experiments(topic: shkurko.lab.coroutines.core.engine.model.ExperimentTopic) =
        topic.experiments(ExperimentEnv(CoroutineScope(Job()), Tracer()))

    @Test
    fun everyStepHasCodeAndSourceMatchesScreen() {
        experimentTopics.forEach { topic ->
            val source = File("src/main/kotlin/${topic.experimentsAsset}")
            assertTrue(source.exists(), "нет файла опытов: $source")
            val codes = ExperimentCode.extract(source.readText())
            val experiments = experiments(topic)
            assertEquals(experiments.size, codes.size, "тема ${topic.number}: опыты и код не совпадают")
            codes.forEachIndexed { i, bodies ->
                val where = "тема ${topic.number}, опыт ${experiments[i].id}"
                assertEquals(experiments[i].steps.size, bodies.size, "$where: шаги и код не совпадают")
                bodies.forEach { code ->
                    assertTrue(code.isNotBlank(), "$where: пустой код")
                    assertTrue("watch()" !in code, "$where: остался watch()")
                }
            }
        }
    }

    @Test
    fun codeLinesFitScreenWidth() {
        val tooLong = experimentTopics.flatMap { topic ->
            val codes = ExperimentCode.forTopic(
                experiments(topic),
                File("src/main/kotlin/${topic.experimentsAsset}").readText(),
                File("src/main/kotlin/${topic.studiedAsset}").takeIf { it.exists() }?.readText().orEmpty(),
            )
            experiments(topic).zip(codes).flatMap { (experiment, code) ->
                code.orEmpty().lines().filter { it.length > ExperimentCode.WIDTH }
                    .map { "тема ${topic.number}, ${experiment.id}: ${it.length} › $it" }
            }
        }
        assertTrue(tooLong.isEmpty(), "строки кода шире экрана:\n" + tooLong.joinToString("\n"))
    }

    @Test
    fun descriptionsAreShortEnoughToKeepCodeOnScreen() {
        val long = experimentTopics.flatMap { topic ->
            experiments(topic).filter { it.description.length > Experiment.DESCRIPTION_MAX }
                .map { "тема ${topic.number}, ${it.id}: ${it.description.length}" }
        }
        assertTrue(long.isEmpty(), "длинные описания:\n" + long.joinToString("\n"))
    }

    @Test
    fun experimentHasAtMostTwoSteps() {
        val many = experimentTopics.flatMap { topic ->
            experiments(topic).filter { it.steps.size > Experiment.STEPS_MAX }
                .map { "тема ${topic.number}, ${it.id}: ${it.steps.joinToString { a -> a.label }}" }
        }
        assertTrue(many.isEmpty(), "больше ${Experiment.STEPS_MAX} шагов:\n" + many.joinToString("\n"))
    }

    @Test
    fun stepLabelsFitButtonInOneLine() {
        val long = experimentTopics.flatMap { topic ->
            experiments(topic).flatMap { it.steps }.filter { it.label.length > ExperimentStep.LABEL_MAX }
                .map { "тема ${topic.number}: «${it.label}»" }
        }
        assertTrue(long.isEmpty(), "подпись кнопки в две строки:\n" + long.joinToString("\n"))
    }

    @Test
    fun titlesFitHeaderAndIdsAreUnique() {
        experimentTopics.forEach { topic ->
            val experiments = experiments(topic)
            experiments.forEach {
                assertTrue(
                    it.title.length <= Experiment.TITLE_MAX,
                    "тема ${topic.number}: длинный заголовок «${it.title}»",
                )
            }
            assertEquals(
                experiments.size,
                experiments.map {
                    it.id
                }.toSet().size,
                "тема ${topic.number}: id повторяются",
            )
        }
    }

    @Test
    fun studiedFunctionsKeepBodyWrappedAfterEquals() {
        val cut = experimentTopics.flatMap { topic ->
            val experimentsSource = File("src/main/kotlin/${topic.experimentsAsset}").readText()
            val studied = File("src/main/kotlin/${topic.studiedAsset}").takeIf { it.exists() }?.readText().orEmpty()
            ExperimentCode.extract(experimentsSource).flatMap { bodies ->
                ExperimentCode.studied(bodies.joinToString("\n"), listOf(studied, experimentsSource))
            }.filter { decl -> listOf("=", ":", "(").any { decl.trimEnd().endsWith(it) } }
                .map { "тема ${topic.number}: ${it.lines().first()}" }
        }
        assertTrue(cut.isEmpty(), "у функций обрезано тело:\n" + cut.distinct().joinToString("\n"))
    }

    @Test
    fun codeTabShowsStudiedFunctionsTheExperimentCalls() {
        val topic = experimentTopics.first { it.number == 2 }
        val experimentsSource = File("src/main/kotlin/${topic.experimentsAsset}").readText()
        val studied = File("src/main/kotlin/${topic.studiedAsset}").readText()
        val bodies = ExperimentCode.extract(experimentsSource)[
            experiments(topic).indexOfFirst {
                it.id == "sequential"
            },
        ]

        val calls = ExperimentCode.studied(bodies.joinToString("\n"), listOf(studied, experimentsSource))

        assertEquals(
            listOf("suspend fun loadDashboardSequential(", "suspend fun loadDashboardParallel("),
            calls.map { it.lines().first() },
        )
    }
}

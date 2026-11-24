package shkurko.lab.coroutines.experiments

import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.codeextractor.ExperimentCode
import shkurko.lab.coroutines.core.codeextractor.assetPath
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.codeAsset
import shkurko.lab.coroutines.core.engine.trace.NAME_MAX
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.kit.designsystem.component.compactIndent

/** Опыты всех тем: код из исходника совпадает с экраном, заголовки влезают в шапку, id не повторяются. */
class ExperimentCodeOfTopicsTest {

    private fun experiments(topic: ExperimentTopic) = topic.experiments(ExperimentEnv(CoroutineScope(Job()), Tracer()))

    /** Исходник опытов темы — файл `*Experiments.kt`, где объявлен её номер; рядом — изучаемый код `Xxx.kt`. */
    private class Sources(val experiments: String, val studied: String)

    private val nameCall = Regex("""\bname\("([^"]*)"\)""")
    private val nameTemplate = Regex("""\$\{[^}]*}""")

    private val sources: Map<Int, Sources> = File("src/main/kotlin").walk()
        .filter { it.name.endsWith("Experiments.kt") }
        .associate { file ->
            val text = file.readText()
            val number = Regex("""\bnumber = (\d+)""").find(text)!!.groupValues[1].toInt()
            val studied = File(file.parentFile, file.name.removeSuffix("Experiments.kt") + ".kt")
            number to Sources(text, studied.takeIf { it.exists() }?.readText().orEmpty())
        }

    private fun sources(topic: ExperimentTopic) = checkNotNull(sources[topic.number]) {
        "нет файла опытов темы ${topic.number}"
    }

    private fun codes(topic: ExperimentTopic): Map<String, String> =
        sources(topic).let { ExperimentCode.forTopic(it.experiments, it.studied) }

    @Test
    fun everyExperimentHasCodeForEveryStep() {
        (experimentTopics + lessonOnlyTopics).forEach { topic ->
            val extracted = ExperimentCode.extract(sources(topic).experiments).associateBy { it.id }
            val experiments = experiments(topic)
            assertEquals(
                experiments.map {
                    it.id
                },
                extracted.keys.toList(),
                "тема ${topic.number}: опыты и код не совпадают",
            )
            experiments.forEach { experiment ->
                val where = "тема ${topic.number}, опыт ${experiment.id}"
                val bodies = extracted.getValue(experiment.id).bodies
                assertEquals(experiment.steps.size, bodies.size, "$where: шаги и код не совпадают")
                bodies.forEach { code ->
                    assertTrue(code.isNotBlank(), "$where: пустой код")
                    assertTrue("watch()" !in code, "$where: остался watch()")
                }
            }
        }
    }

    @Test
    fun appReadsCodeWhereBuildPutsIt() {
        (experimentTopics + lessonOnlyTopics).forEach { topic ->
            experiments(topic).forEach { assertEquals(assetPath(topic.number, it.id), topic.codeAsset(it)) }
        }
    }

    /**
     * Опыты, где строка кода ещё шире экрана (лимит снижен до 46 по замеру на телефоне, 2026-11-25): «тема.опыт».
     * Поправил опыт при проходе его модуля — вычеркни.
     */
    private val widthDebt = setOf(
        "6.blocking-cancel", "7.supervisor-job-trap", "11.two-collects", "13.flat-map-latest", "14.catch-upstream",
        "15.late-subscriber", "18.fast-typing", "18.search-state", "22.launched-effect", "22.remember-scope",
    )

    @Test
    fun codeLinesFitScreenWidth() {
        val tooLong = (experimentTopics + lessonOnlyTopics).flatMap { topic ->
            codes(topic).filterNot { (id, _) -> "${topic.number}.$id" in widthDebt }.flatMap { (id, code) ->
                compactIndent(code).lines().filter { it.length > ExperimentCode.WIDTH }
                    .map { "тема ${topic.number}, $id: ${it.length} › $it" }
            }
        }
        assertTrue(tooLong.isEmpty(), "строки кода шире экрана:\n" + tooLong.joinToString("\n"))
    }

    @Test
    fun coroutineNamesFitLogColumn() {
        val long = (experimentTopics + lessonOnlyTopics).flatMap { topic ->
            codes(topic).flatMap { (id, code) ->
                // `${i + 1}` в имени — одна цифра
                nameCall.findAll(code).map { it.groupValues[1].replace(nameTemplate, "1") }
                    .filter { it.length > NAME_MAX }
                    .map { "тема ${topic.number}, $id: $it" }
            }
        }
        assertTrue(long.isEmpty(), "имя в name(…) длиннее $NAME_MAX знаков:\n" + long.joinToString("\n"))
    }

    @Test
    fun descriptionsAreShortEnoughToKeepCodeOnScreen() {
        val long = (experimentTopics + lessonOnlyTopics).flatMap { topic ->
            experiments(topic).filter { it.description.length > Experiment.DESCRIPTION_MAX }
                .map { "тема ${topic.number}, ${it.id}: ${it.description.length}" }
        }
        assertTrue(long.isEmpty(), "длинные описания:\n" + long.joinToString("\n"))
    }

    @Test
    fun experimentHasAtMostTwoSteps() {
        val many = (experimentTopics + lessonOnlyTopics).flatMap { topic ->
            experiments(topic).filter { it.steps.size > Experiment.STEPS_MAX }
                .map { "тема ${topic.number}, ${it.id}: ${it.steps.joinToString { a -> a.label }}" }
        }
        assertTrue(many.isEmpty(), "больше ${Experiment.STEPS_MAX} шагов:\n" + many.joinToString("\n"))
    }

    @Test
    fun stepLabelsFitButtonInOneLine() {
        val long = (experimentTopics + lessonOnlyTopics).flatMap { topic ->
            experiments(topic).flatMap { it.steps }.filter { it.label.length > ExperimentStep.LABEL_MAX }
                .map { "тема ${topic.number}: «${it.label}»" }
        }
        assertTrue(long.isEmpty(), "подпись кнопки в две строки:\n" + long.joinToString("\n"))
    }

    @Test
    fun titlesFitHeaderAndIdsAreUnique() {
        (experimentTopics + lessonOnlyTopics).forEach { topic ->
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
        val cut = (experimentTopics + lessonOnlyTopics).flatMap { topic ->
            val source = sources(topic)
            ExperimentCode.extract(source.experiments).flatMap { experiment ->
                ExperimentCode.studied(experiment.bodies.joinToString("\n"), listOf(source.studied, source.experiments))
            }.filter { decl -> listOf("=", ":", "(").any { decl.trimEnd().endsWith(it) } }
                .map { "тема ${topic.number}: ${it.lines().first()}" }
        }
        assertTrue(cut.isEmpty(), "у функций обрезано тело:\n" + cut.distinct().joinToString("\n"))
    }

    @Test
    fun codeTabShowsStudiedFunctionsTheExperimentCalls() {
        val source = sources.getValue(8)
        val bodies = ExperimentCode.extract(source.experiments).first { it.id == "fan-out" }.bodies

        val calls = ExperimentCode.studied(bodies.joinToString("\n"), listOf(source.studied, source.experiments))

        assertEquals(
            listOf("suspend fun <T, R> List<T>.mapParallel(", "suspend fun download("),
            calls.map { it.lines().first() },
        )
    }
}

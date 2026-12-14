package shkurko.lab.coroutines.lessons.content

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.experiments.backpressure.backpressureExperiments
import shkurko.lab.coroutines.experiments.shared.sharedStateExperiments

/**
 * Опыт-починка повторяет опыт-проблему: та же сцена, те же корутины, те же вызовы и строки лога — меняется только
 * защита. Ученик сравнивает два запуска, и любое лишнее отличие сбивает. Правишь один опыт пары — правь второй.
 */
class ExperimentPairsTest {

    /** Тема опытов, опыт-проблема, опыт-починка. */
    private val pairs = listOf(
        Triple(sharedStateExperiments, "token-race", "mutex"),
        Triple(sharedStateExperiments, "race", "atomic"),
        Triple(sharedStateExperiments, "race", "one-thread"),
        Triple(backpressureExperiments, "slow-collector", "only-fresh"),
    )

    @Test
    fun fixRepeatsSceneOfProblem() {
        val wrong = pairs.flatMap { (topic, problem, fix) ->
            val a = experimentCode(topic, problem)
            val b = experimentCode(topic, fix)
            // Имена — не меньше, чем в проблеме: починка вправе добавить корутину (conflate уводит источник в свою).
            val lostNames = (found(names, a) - found(names, b)).map { "$problem → $fix: пропали имена корутин [$it]" }
            lostNames + listOf("вызовы api" to apiCalls, "строки лога" to logLines)
                .filter { (_, pattern) -> found(pattern, a) != found(pattern, b) }
                .map { (what, pattern) -> "$problem → $fix: $what ${found(pattern, a)} ≠ ${found(pattern, b)}" }
        }
        assertEquals(emptyList<String>(), wrong, "опыт-починка разошёлся с опытом-проблемой")
    }

    @Test
    fun fixDescriptionNamesProblem() {
        val env = ExperimentEnv(CoroutineScope(Job()), Tracer())
        val wrong = pairs.mapNotNull { (topic, problem, fix) ->
            val experiments = topic.experiments(env).associateBy { it.id }
            val title = experiments.getValue(problem).title
            "$fix: в описании не сказано, что это опыт «$title» с защитой"
                .takeUnless { "«$title»" in experiments.getValue(fix).description }
        }
        assertEquals(emptyList<String>(), wrong, "ученик должен узнать в починке опыт-проблему")
    }

    private fun found(pattern: Regex, code: String): Set<String> =
        pattern.findAll(code).map { it.groupValues[1] }.toSet()

    private companion object {
        val names = Regex("""name\("([^"$]+)""")
        val apiCalls = Regex("""api\.(\w+)\(""")
        val logLines = Regex("""log\("([^"$]+)""")
    }
}

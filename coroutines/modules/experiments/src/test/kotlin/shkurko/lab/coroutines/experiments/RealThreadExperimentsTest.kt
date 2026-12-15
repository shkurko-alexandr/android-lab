package shkurko.lab.coroutines.experiments

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.crashHandler
import shkurko.lab.coroutines.core.engine.trace.isBusy
import shkurko.lab.coroutines.experiments.testutil.MainThread
import shkurko.lab.coroutines.experiments.testutil.TEST_TIME_SCALE
import shkurko.lab.coroutines.experiments.testutil.fastTracer

/**
 * Опыты на настоящих потоках ([REAL_THREADS]) и `runTest` прямо на main — по настоящим часам, как на телефоне:
 * у каждого опыта свой поток main, шаги нажимаются с паузой, работа ускорена в 1 / [TEST_TIME_SCALE] раз
 * ([fastTracer]). Опыты идут разом: прогон — как самый долгий.
 */
@Timeout(5, unit = TimeUnit.SECONDS) // секунды в коде урока не ускоряются — прогон ~2,5s, выше общего предела 3 s
class RealThreadExperimentsTest : ExperimentRunChecks() {

    override val runs: List<RunResult> get() = allRuns

    override val endlessHint = "не кончились за ${ENDLESS_AFTER_MS}ms"

    @Test
    fun threadAndCoroutineRowsAlignAndEndMarkFitsWindowOnPhoneWidth() {
        val wrong = allRuns.flatMap { run ->
            run.experiment.timeline?.let { timelineGeometryProblems(run.name, run.snapshot, it) }.orEmpty()
        }
        assertTrue(wrong.isEmpty(), "геометрия дорожек:\n" + wrong.joinToString("\n"))
    }

    private companion object {
        val allRuns: List<RunResult> by lazy { runInRealTime { it !in SOLO } }
    }
}

/** Опыты, которые на телефоне идут одни и в тесте — тоже ([SOLO]): прогон отдельным классом, со своим таймаутом. */
@Timeout(5, unit = TimeUnit.SECONDS) // как у RealThreadExperimentsTest
class SoloExperimentsTest : ExperimentRunChecks() {

    override val runs: List<RunResult> get() = allRuns

    override val endlessHint = "не кончились за ${ENDLESS_AFTER_MS}ms"

    private companion object {
        val allRuns: List<RunResult> by lazy { runInRealTime { it in SOLO } }
    }
}

/**
 * Опыты с замером потоков всей JVM (threads-1000): рядом с другими опытами замер врёт и ждёт чужих потоков.
 * Ключ — «тема.опыт».
 */
private val SOLO = setOf("suspension.threads-1000")

/**
 * Сколько ждать прогон. Прогон идёт ~2,5s: секунды в коде урока (`Thread.sleep`, `delay` вне трейсера, IO в runTest)
 * не ускоряются. Меньше @Timeout классов (5 s): зависший опыт назван по имени.
 */
private const val ENDLESS_AFTER_MS = 4_000L

/** Пауза между шагами: человек нажимает следующий шаг через ~2s, ускорено как работа опыта. */
private val STEP_GAP_MS = (2_000 * TEST_TIME_SCALE).toLong()

private const val POLL_MS = 20L

private class Run(val name: String, val experiment: Experiment, val scopeJob: Job, val tracer: Tracer) {
    @Volatile
    var stepsDone = false

    val busy get() = !stepsDone || tracer.isBusy(scopeJob)
}

/** Опыты по настоящим часам ([runsInRealTime]), чей ключ «тема.опыт» проходит [include], — разом. */
@Suppress("ForbiddenMethodCall") // опыты на настоящих потоках: ждём, пока кончатся, по настоящим часам
private fun runInRealTime(include: (String) -> Boolean): List<RunResult> {
    val shared = MainThread()
    Dispatchers.setMain(shared) // Dispatchers.Main в коде опыта
    val mains = mutableListOf(shared)
    val runs = mutableListOf<Run>()
    try {
        experimentTopics.filterNot { it.needsDevice }.forEach { topic ->
            topic.experiments(ExperimentEnv(CoroutineScope(Job()), Tracer()))
                .filter { runsInRealTime(topic, it) && include("${topic.id}.${it.id}") }
                .forEach { experiment ->
                    stepOrders(experiment).forEach { order ->
                        val main = MainThread().also(mains::add)
                        val scopeJob = SupervisorJob()
                        val tracer = fastTracer()
                        // как на экране: scope на main.immediate, ошибку ловит его обработчик и пишет в лог
                        val scope = CoroutineScope(main.immediate + scopeJob + tracer.crashHandler())
                        val steps = topic.experiments(screenEnv(scope, tracer)).first { it.id == experiment.id }.steps
                        val run = Run(runName(topic, experiment, order), experiment, scopeJob, tracer)
                        runs += run
                        order.forEachIndexed { i, step ->
                            main.post(i * STEP_GAP_MS) {
                                steps[step].run()
                                if (i == order.lastIndex) run.stepsDone = true
                            }
                        }
                    }
                }
        }
        val deadline = System.currentTimeMillis() + ENDLESS_AFTER_MS
        while (runs.any { it.busy } && System.currentTimeMillis() < deadline) Thread.sleep(POLL_MS)
        return runs.map { RunResult(it.name, it.experiment, it.tracer.snapshot.value, !it.busy) }
    } finally {
        runs.forEach { it.scopeJob.cancel() }
        Dispatchers.resetMain()
        mains.forEach { it.close() }
    }
}

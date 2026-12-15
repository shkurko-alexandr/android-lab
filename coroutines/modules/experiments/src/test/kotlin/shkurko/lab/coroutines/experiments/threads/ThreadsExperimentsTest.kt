package shkurko.lab.coroutines.experiments.threads

import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.model.TimelineLanes
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.isThreadWorkBusy
import shkurko.lab.coroutines.experiments.testutil.fastTracer

/**
 * Опыты на обычных потоках: в виртуальном времени (`ExperimentRunOfTopicsTest`) их не прогнать — там корутины,
 * а здесь настоящие потоки и `Thread.sleep`. Прогон в реальном времени: опыты идут разом, прогон — как самый долгий.
 */
class ThreadsExperimentsTest {

    @Test
    @Timeout(5, unit = TimeUnit.SECONDS) // Thread.sleep опытов не ускоряется — прогон ~2,2s, выше общего предела 3 s
    @Suppress("ForbiddenMethodCall") // обычные потоки и Thread.sleep: ждём конца опыта по настоящим часам
    fun everyExperimentRunsOnPlainThreadsShowsThemAndEndsBySelf() {
        val previous = uiThread
        uiThread = Executor { it.run() } // в JVM нет главного Looper
        try {
            val runs = threadsExperiments.experimentTitles.keys.mapIndexed { index, id ->
                val tracer = fastTracer()
                val experiment = threadsExperiments.experiments(ExperimentEnv(CoroutineScope(Job()), tracer))[index]
                Run(id, experiment, tracer)
            }

            // sleep «на main» блокирует того, кто запустил опыт: каждому опыту — свой поток вместо main
            val started = runs.map { run -> thread(name = "main-${run.id}") { run.experiment.steps.single().run() } }

            started.forEach { it.join(MAX_MS) }
            runs.forEach { it.awaitEnd() }
            runs.forEach { it.assertShowsThreads() }
        } finally {
            uiThread = previous
        }
    }

    @Suppress("ForbiddenMethodCall") // ждём конца опыта по настоящим часам
    private class Run(val id: String, val experiment: Experiment, val tracer: Tracer) {
        private val start = System.currentTimeMillis()

        fun awaitEnd() {
            while (tracer.isThreadWorkBusy(System.currentTimeMillis() - start)) {
                assertTrue(System.currentTimeMillis() - start < MAX_MS, "$id: не кончился за ${MAX_MS}ms")
                Thread.sleep(POLL_MS)
            }
        }

        fun assertShowsThreads() {
            assertTrue(experiment.plainThreads, "$id: опыт без корутин должен быть plainThreads")
            assertEquals(TimelineLanes.THREADS, experiment.timeline?.lanes, "$id: дорожки — потоки")
            val snapshot = tracer.snapshot.value
            assertTrue(snapshot.threadWork.isNotEmpty(), "$id: на таймлайне нет работы потоков")
            assertTrue(snapshot.threadWork.all { it.endMs != null && it.endMs!! > it.startMs }, "$id: полоса без длины")
            assertTrue(snapshot.log.isNotEmpty(), "$id: пустой лог")
        }
    }

    private companion object {
        // Самый долгий — ANR, 8s сна на main, с fastTracer — 0,8s. Меньше общего таймаута JUnit (5 s): зависший опыт
        // назван по имени; ждём, только пока опыт идёт
        const val MAX_MS = 4_000L
        const val POLL_MS = 20L
    }
}

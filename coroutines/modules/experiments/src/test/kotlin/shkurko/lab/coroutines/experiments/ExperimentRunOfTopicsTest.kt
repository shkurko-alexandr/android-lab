package shkurko.lab.coroutines.experiments

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.extension.RegisterExtension
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.timeline.timelineWindowMs
import shkurko.lab.coroutines.core.engine.trace.Lane
import shkurko.lab.coroutines.core.engine.trace.LaneStatus
import shkurko.lab.coroutines.core.engine.trace.SegmentKind
import shkurko.lab.coroutines.core.engine.trace.TraceSnapshot
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.crashHandler
import shkurko.lab.coroutines.core.engine.trace.isBusy
import shkurko.lab.coroutines.experiments.backpressure.backpressureExperiments
import shkurko.lab.coroutines.experiments.builders.buildersExperiments
import shkurko.lab.coroutines.experiments.exceptions.exceptionsExperiments
import shkurko.lab.coroutines.experiments.flowerrors.flowErrorsExperiments
import shkurko.lab.coroutines.experiments.structured.structuredExperiments
import shkurko.lab.coroutines.experiments.testutil.MainDispatcherExtension
import shkurko.lab.coroutines.experiments.threads.threadsExperiments

/**
 * Опыты запускаются, как на экране, — в виртуальном времени; проверяем, чем кончились дорожки. Опыты на настоящих
 * потоках — в [RealThreadExperimentsTest].
 */
class ExperimentRunOfTopicsTest : ExperimentRunChecks() {

    override val runs: List<RunResult> get() = allRuns

    /** Dispatchers.Main в опытах на виртуальном времени — на том же планировщике, что и прогон. */
    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension(StandardTestDispatcher())

    override val endlessHint = "не кончаются в виртуальном времени — бесконечные или на настоящих потоках " +
        "(тогда — в REAL_THREADS)"

    /** [step] — номер шага опыта; null — все по очереди, как кнопкой. */
    private fun run(
        topic: ExperimentTopic,
        experimentId: String,
        step: Int? = null,
        betweenMs: Long = 0,
    ): Map<String, LaneStatus> =
        snapshot(topic, experimentId, step, betweenMs).lanes.associate { it.name to it.status }

    private fun lanes(topic: ExperimentTopic, experimentId: String, step: Int? = null): List<Lane> =
        snapshot(topic, experimentId, step).lanes

    private fun log(topic: ExperimentTopic, experimentId: String, step: Int? = null): List<String> =
        snapshot(topic, experimentId, step).log.map { it.text }

    private fun snapshot(
        topic: ExperimentTopic,
        experimentId: String,
        step: Int? = null,
        betweenMs: Long = 0,
    ): TraceSnapshot {
        val test = TestScope(StandardTestDispatcher())
        val scope = CoroutineScope(test.coroutineContext + SupervisorJob() + CoroutineExceptionHandler { _, _ -> })
        val tracer = Tracer()
        val steps = topic.experiments(screenEnv(scope, tracer)).first { it.id == experimentId }.steps
        (if (step == null) steps else listOf(steps[step])).forEach {
            it.run()
            test.advanceTimeBy(betweenMs) // второй шаг человек нажимает не сразу
        }
        // До предела, а не advanceUntilIdle: у горячих потоков бесконечные источники
        test.advanceTimeBy(30_000)
        test.runCurrent()
        val snapshot = tracer.snapshot.value
        scope.cancel()
        return snapshot
    }

    /** Прогоны по (тема, опыт, шаг): строки таблицы одного прогона его не повторяют. */
    private val snapshots = mutableMapOf<Triple<ExperimentTopic, String, Int?>, TraceSnapshot>()

    @TestFactory
    fun experimentsEndAsDescribed(): List<DynamicTest> = experimentOutcomes.map { row ->
        dynamicTest(row.name) {
            val snapshot = snapshots.getOrPut(Triple(row.topic, row.experimentId, row.step)) {
                snapshot(row.topic, row.experimentId, row.step)
            }
            when (val outcome = row.outcome) {
                is Outcome.Lane ->
                    assertEquals(outcome.status, snapshot.lanes.associate { it.name to it.status }[outcome.lane])

                is Outcome.Log -> {
                    val log = snapshot.log.map { it.text }
                    assertEquals(outcome.present, outcome.line in log, "лог: $log")
                }
            }
        }
    }

    @Test
    fun parallelAsyncParentIsSuspendedWhileAwaitingNotRunningOnMain() {
        // «По очереди и async»: второй шаг — параллельный
        val root = lanes(buildersExperiments, "sequential").last { it.name == "root" }

        // Время у Tracer настоящее, а тест — в виртуальном: проверяем вид отрезка, а не длительность
        assertTrue(
            root.segments.any { it.kind == SegmentKind.SUSPENDED },
            "root ждёт await() — должна быть приостановлена, а не работать: ${root.segments.map { it.kind }}",
        )
    }

    @Test
    fun jobStatesShowCompletingAndCancellingWithAllThreeFlags() {
        val all = "isActive=%s, isCompleted=%s, isCancelled=%s"
        assertEquals(
            listOf(
                "New: " + all.format(false, false, false),
                "Active: " + all.format(true, false, false),
                "Completing: " + all.format(true, false, false),
                "Completed: " + all.format(false, true, false),
            ),
            log(structuredExperiments, "job-states", step = 0),
        )
        assertEquals(
            listOf(
                "Active: " + all.format(true, false, false),
                "Cancelling: " + all.format(false, false, true),
                "Cancelled: " + all.format(false, true, true),
            ),
            log(structuredExperiments, "job-states", step = 1),
        )
    }

    @Test
    fun orphanOfBrokenTreeOutlivesCancelledParentAndGlobalOutlivesCancelAll() {
        val tree = run(structuredExperiments, "broken-tree")
        assertEquals(LaneStatus.CANCELLED, tree["editor"])
        assertEquals(LaneStatus.CANCELLED, tree["upload"])
        // GlobalScope идёт на настоящем Default: к концу прогона stats ещё жива или не успела появиться — но не отменена
        assertNotEquals(LaneStatus.CANCELLED, tree["stats"], "отмена экрана не трогает GlobalScope")
        val global = run(structuredExperiments, "global-scope", betweenMs = 1_500)
        assertEquals(LaneStatus.CANCELLED, global["local"])
        // GlobalScope идёт на настоящем Default: к концу прогона он ещё жив или даже не успел появиться — но не отменён
        assertNotEquals(LaneStatus.CANCELLED, global["global"], "«Отменить всё» не трогает GlobalScope")
    }

    @Test
    fun cancelOfChildStaysBelowAndCancelOfParentReachesAllChildren() {
        val child = virtualLanes(structuredExperiments, "cancel-down", step = 0).associate { it.name to it.endMs }
        // upload отменён в 1s, а брат filter и родитель editor доработали до 3s
        assertEquals(1_000L, child["upload"])
        assertEquals(3_000L, child["filter"])
        assertEquals(LaneStatus.COMPLETED, run(structuredExperiments, "cancel-down", step = 0)["editor"])
        val parent = run(structuredExperiments, "cancel-down", step = 1)
        // экран закрыли в 1s: отмена editor дошла до обоих детей
        assertEquals(LaneStatus.CANCELLED, parent["editor"])
        assertEquals(LaneStatus.CANCELLED, parent["upload"])
        assertEquals(LaneStatus.CANCELLED, parent["filter"])
    }

    @Test
    fun jobHandleLogsActiveBeforeJoinDoneAfterJoinAndInactiveAfterCancel() {
        assertEquals(
            listOf("orders active: true", "orders done: true", "avatar active: false"),
            log(buildersExperiments, "launch-job"),
        )
    }

    @Test
    fun childHandlerIsIgnoredAndErrorIsCaughtByRootHandler() {
        val handled = log(exceptionsExperiments, "handler-where")
        assertTrue("обработчик editor: сеть пропала" in handled, "ошибку ребёнка ловит корень: $handled")
        assertTrue(handled.none { it.startsWith("обработчик upload") }, "обработчик ребёнка не спрашивают: $handled")
    }

    @Test
    fun slowCollectorWithoutBufferRunsInOneCoroutine() {
        assertEquals(mapOf("ui" to LaneStatus.COMPLETED), run(backpressureExperiments, "slow-collector"))
    }

    @Test
    fun conflateDrawsEveryOtherValueAndCollectLatestOnlyTheLast() {
        val shown = { step: Int ->
            log(backpressureExperiments, "only-fresh", step).filter { it.startsWith("нарисовал") }
        }
        assertEquals(listOf("нарисовал 1", "нарисовал 3", "нарисовал 5", "нарисовал 6"), shown(0), "conflate")
        assertEquals(listOf("нарисовал 6"), shown(1), "collectLatest не дорисует, пока датчик работает")
    }

    @Test
    fun sampleMissesHundredPercentThatCameAfterFlowEnded() {
        assertEquals(
            listOf("показываю 50 %"),
            log(backpressureExperiments, "sample"),
            "100 % — после конца flow, до отметки sample",
        )
    }

    @Test
    fun catchUpstreamShowsStubAsLastLine() {
        assertEquals(
            "показываю: нет сети",
            log(flowErrorsExperiments, "catch-upstream", step = 0).last(),
            "ошибка до catch",
        )
    }

    @Test
    fun retryLogsTwoErrorsInBothSteps() {
        listOf(0, 1).forEach { step ->
            val errors = log(flowErrorsExperiments, "retry", step).count { it.startsWith("ошибка") }
            assertEquals(2, errors, "ошибки в логе, шаг $step")
        }
    }

    @Test
    fun startWindowFitsExperimentSoScaleDoesNotGrowAndHasNoBigEmptyTail() {
        val wrong = virtualTimeTopics.flatMap { topic ->
            topic.experiments(ExperimentEnv(CoroutineScope(Job()), Tracer())).filter { experiment ->
                val timeline = experiment.timeline
                // хронологию задаёт пользователь — её длину опыт не знает
                timeline != null && timeline.mode != TimelineMode.CHRONOLOGY &&
                    !runsInRealTime(topic, experiment)
            }.mapNotNull { experiment ->
                // одно окно на все шаги опыта: по самому длинному
                val runs = experiment.steps.indices.map { virtualLanes(topic, experiment.id, it) }
                val name = "${topic.id}.${experiment.id}"
                if (runs.any { lanes ->
                        lanes.any { it.endMs == null }
                    }
                ) {
                    return@mapNotNull "$name: не кончился в виртуальном времени"
                }
                val longest = runs.filter { it.isNotEmpty() }.maxByOrNull { lanes -> lanes.maxOf { it.endMs!! } }
                    ?: return@mapNotNull null
                // запуск корутин на телефоне добавляет десятки мс: конец впритык к 90 % окна растянул бы шкалу
                val end = longest.maxOf { it.endMs!! } + JITTER_MS
                val start = experiment.timeline!!.startWindow.inWholeMilliseconds
                // конец влезает без роста шкалы — и окно не шире ближайшей ступени (меньше 2s шкала не бывает)
                val fits = maxOf(windowAt(end, startMs = 1_000), MIN_WINDOW_MS)
                val grows = windowAt(end, start) != start
                if (grows || start > fits) "$name: конец ${end}ms, окно $start, по опыту $fits" else null
            }
        }
        assertTrue(wrong.isEmpty(), "стартовое окно не по опыту:\n" + wrong.joinToString("\n"))
    }

    @Test
    fun threadAndCoroutineRowsAlignAndEndMarkFitsWindowOnPhoneWidth() {
        val wrong = virtualTimeTopics.flatMap { topic ->
            topic.experiments(ExperimentEnv(CoroutineScope(Job()), Tracer()))
                .filter { it.timeline != null && !runsInRealTime(topic, it) }
                .flatMap { experiment ->
                    experiment.steps.indices.flatMap { step ->
                        timelineGeometryProblems(
                            "${topic.id}.${experiment.id} [$step]",
                            virtualSnapshot(topic, experiment.id, step),
                            experiment.timeline!!,
                        )
                    }
                }
        }
        assertTrue(wrong.isEmpty(), "геометрия дорожек:\n" + wrong.joinToString("\n"))
    }

    /** Окно таймлайна, когда идущий опыт дошёл до [endMs]. */
    private fun windowAt(endMs: Long, startMs: Long): Long =
        timelineWindowMs(
            listOf(Lane(id = 0, name = "", depth = 0, job = Job(), segments = emptyList())),
            endMs,
            startMs,
        )

    /** Опыт в виртуальном времени с часами Tracer по нему же: длительность — как на телефоне. */
    private fun virtualLanes(topic: ExperimentTopic, experimentId: String, step: Int): List<Lane> =
        virtualSnapshot(topic, experimentId, step).lanes

    /** Время трейсера — от его первого события: прогоны в одном тесте делят планировщик [main], но не время. */
    private fun virtualSnapshot(topic: ExperimentTopic, experimentId: String, step: Int): TraceSnapshot {
        val test = TestScope(main.dispatcher)
        val scope = CoroutineScope(test.coroutineContext + SupervisorJob() + CoroutineExceptionHandler { _, _ -> })
        val tracer = Tracer { test.testScheduler.currentTime }
        topic.experiments(screenEnv(scope, tracer)).first { it.id == experimentId }.steps[step].run()
        test.advanceTimeBy(60_000)
        test.runCurrent()
        val snapshot = tracer.snapshot.value
        scope.cancel()
        return snapshot
    }

    @Test
    fun onlyTestingExperimentsLabelTheRealTimeColumnOfTheLog() {
        fun ids(filter: (Experiment) -> Boolean) = experimentTopics.flatMap { topic ->
            topic.experiments(ExperimentEnv(CoroutineScope(Job()), Tracer())).filter(filter).map {
                "${topic.id}/${it.id}"
            }
        }
        val testing = ids { true }.filter { it.startsWith("testing/") }
        assertEquals(
            testing,
            ids {
                it.logTimeLabel != null
            },
            "в строках опытов runTest — часы теста, колонка — настоящие",
        )
    }

    private companion object {
        /** Темы, чьи опыты идут на виртуальном времени: без телефона и без опытов на обычных потоках. */
        private val virtualTimeTopics = experimentTopics.filterNot { it.needsDevice || it == threadsExperiments }

        /** Запас на запуск корутин на телефоне. */
        const val JITTER_MS = 150L

        /** Самое узкое окно таймлайна — как у опыта по умолчанию. */
        const val MIN_WINDOW_MS = 2_000L

        /** Хватит любому опыту: самый долгий идёт ~10s, а виртуальное время ничего не стоит. */
        const val VIRTUAL_END_MS = 60_000L

        /** Все опыты на виртуальном времени разом, как на экране; шаги нажимаются через 2s. */
        val allRuns: List<RunResult> by lazy { runAll() }

        private class Run(
            val name: String,
            val experiment: Experiment,
            val scopeJob: Job,
            val tracer: Tracer,
            val calls: List<() -> Unit>,
        )

        private fun runAll(): List<RunResult> {
            val scheduler = TestCoroutineScheduler()
            Dispatchers.setMain(StandardTestDispatcher(scheduler)) // опыты про Main.immediate
            val runs = virtualTimeTopics.flatMap { topic ->
                topic.experiments(ExperimentEnv(CoroutineScope(Job()), Tracer()))
                    .filterNot { runsInRealTime(topic, it) }
                    .flatMap { experiment ->
                        stepOrders(experiment).map { order ->
                            val scopeJob = SupervisorJob()
                            val tracer = Tracer()
                            // как на экране: ошибку ловит обработчик scope и пишет в лог
                            val dispatcher = StandardTestDispatcher(scheduler)
                            val scope = CoroutineScope(dispatcher + scopeJob + tracer.crashHandler())
                            val steps = topic.experiments(screenEnv(scope, tracer))
                                .first { it.id == experiment.id }.steps
                            val calls = order.map { steps[it].run }
                            Run(runName(topic, experiment, order), experiment, scopeJob, tracer, calls)
                        }
                    }
            }
            try {
                for (step in 0 until Experiment.STEPS_MAX) {
                    runs.forEach { it.calls.getOrNull(step)?.invoke() }
                    scheduler.advanceTimeBy(2_000)
                    scheduler.runCurrent()
                }
                // до предела, а не advanceUntilIdle: у горячих потоков бесконечные источники
                scheduler.advanceTimeBy(VIRTUAL_END_MS)
                scheduler.runCurrent()
                return runs.map {
                    RunResult(it.name, it.experiment, it.tracer.snapshot.value, ended = !it.tracer.isBusy(it.scopeJob))
                }
            } finally {
                runs.forEach { it.scopeJob.cancel() }
                Dispatchers.resetMain()
            }
        }
    }
}

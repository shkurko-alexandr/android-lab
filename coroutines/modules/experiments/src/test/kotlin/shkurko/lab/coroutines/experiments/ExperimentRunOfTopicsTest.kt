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
import org.junit.jupiter.api.Test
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
import shkurko.lab.coroutines.experiments.bridges.bridgesExperiments
import shkurko.lab.coroutines.experiments.builders.buildersExperiments
import shkurko.lab.coroutines.experiments.cancellation.cancellationExperiments
import shkurko.lab.coroutines.experiments.channels.channelsExperiments
import shkurko.lab.coroutines.experiments.coldflow.coldFlowExperiments
import shkurko.lab.coroutines.experiments.combining.combiningExperiments
import shkurko.lab.coroutines.experiments.exceptions.exceptionsExperiments
import shkurko.lab.coroutines.experiments.flowerrors.flowErrorsExperiments
import shkurko.lab.coroutines.experiments.hotflows.hotFlowsExperiments
import shkurko.lab.coroutines.experiments.parallel.parallelExperiments
import shkurko.lab.coroutines.experiments.structured.structuredExperiments
import shkurko.lab.coroutines.experiments.suspension.suspendExperiments
import shkurko.lab.coroutines.experiments.threads.threadsExperiments

/**
 * Опыты запускаются, как на экране, — в виртуальном времени; проверяем, чем кончились дорожки. Опыты на настоящих
 * потоках — в [RealThreadExperimentsTest].
 */
class ExperimentRunOfTopicsTest : ExperimentRunChecks() {

    override val runs: List<RunResult> get() = allRuns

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
    fun cancelSuspendCancellableBridgeEndsAtCancel() {
        // колбэк облака пришёл бы с настоящего потока через 3s, а мост отменён на 1s виртуального времени
        assertEquals(LaneStatus.CANCELLED, run(suspendExperiments, "cancel-suspend")["editor"])
    }

    @Test
    fun errorUpReallyThrowsSoChildFailsAndSiblingsAreCancelled() {
        val lanes = run(structuredExperiments, "error-up")

        assertEquals(LaneStatus.FAILED, lanes["upload"])
        assertEquals(LaneStatus.CANCELLED, lanes["draft"])
        assertEquals(LaneStatus.FAILED, lanes["editor"])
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
    fun closingScreenScopeCancelsAllItsLoadsAndJobHandleJoinsOneAndCancelsOther() {
        val screen = run(structuredExperiments, "close-screen")
        assertEquals(List(3) { LaneStatus.CANCELLED }, (1..3).map { screen["load-$it"] })
        assertEquals(LaneStatus.COMPLETED, screen["user"])
        val jobs = run(buildersExperiments, "launch-job")
        assertEquals(LaneStatus.COMPLETED, jobs["orders"])
        assertEquals(LaneStatus.CANCELLED, jobs["avatar"])
        assertEquals(
            listOf("orders active: true", "orders done: true", "avatar active: false"),
            log(buildersExperiments, "launch-job"),
        )
    }

    @Test
    fun supervisorJobChildReallyFailsAndNeighboursFinish() {
        val lanes = run(structuredExperiments, "supervisor-job")

        assertEquals(LaneStatus.FAILED, lanes["child B"])
        assertEquals(LaneStatus.COMPLETED, lanes["child A"])
        assertEquals(LaneStatus.COMPLETED, lanes["child C"])
    }

    @Test
    fun cancellationExperimentsEndAsDescribed() {
        // CPU-опыты идут на настоящих потоках — виртуальное время их не дожидается, их проверяет CancellationTest
        assertEquals(LaneStatus.CANCELLED, run(cancellationExperiments, "with-timeout", step = 0)["catalog"])
        assertEquals(LaneStatus.COMPLETED, run(cancellationExperiments, "with-timeout", step = 1)["catalog"])
        assertTrue(
            "показываю фильтры: встроенные" in log(cancellationExperiments, "with-timeout", step = 1),
            "null — запасной вариант",
        )
        assertTrue(
            "показываю ошибку" in log(cancellationExperiments, "catch-swallows-cancel", step = 0),
            "catch (e: Exception) ловит отмену",
        )
        assertTrue(
            "показываю ошибку" !in log(cancellationExperiments, "catch-swallows-cancel", step = 1),
            "rethrow пропускает отмену дальше",
        )
        assertTrue(
            "черновик сохранён" !in log(cancellationExperiments, "finally-non-cancellable", step = 0),
            "delay в finally отменённой корутины бросает",
        )
        assertTrue(
            "черновик сохранён" in log(cancellationExperiments, "finally-non-cancellable", step = 1),
            "NonCancellable доделывает уборку",
        )
        val children = run(cancellationExperiments, "cancel-children")
        assertEquals(LaneStatus.CANCELLED, children["child A"])
        assertEquals(LaneStatus.COMPLETED, children["new child"])
        assertEquals(LaneStatus.COMPLETED, children["parent"])
    }

    @Test
    fun exceptionExperimentsEndAsDescribed() {
        assertEquals(LaneStatus.FAILED, run(exceptionsExperiments, "try-around-launch", step = 0)["upload"])
        assertEquals(LaneStatus.COMPLETED, run(exceptionsExperiments, "try-around-launch", step = 1)["upload"])
        val parent = run(exceptionsExperiments, "async-fails-parent")
        assertEquals(LaneStatus.FAILED, parent["filters"])
        assertEquals(LaneStatus.FAILED, parent["editor"], "try вокруг await опоздал")
        val frame = run(exceptionsExperiments, "coroutine-scope-rethrows")
        assertEquals(LaneStatus.CANCELLED, frame["photo"])
        assertEquals(LaneStatus.COMPLETED, frame["editor"], "try вокруг coroutineScope поймал ошибку")
        assertTrue("показываю: не удалось открыть" in log(exceptionsExperiments, "coroutine-scope-rethrows"))
        assertEquals(LaneStatus.COMPLETED, run(exceptionsExperiments, "root-async-await")["caller"])
        val supervised = run(exceptionsExperiments, "supervisor-scope")
        assertEquals(LaneStatus.FAILED, supervised["upload-2"])
        assertEquals(LaneStatus.COMPLETED, supervised["upload-1"])
        assertEquals(LaneStatus.COMPLETED, supervised["upload-3"])
        assertEquals(LaneStatus.COMPLETED, supervised["editor"])
        val trap = run(exceptionsExperiments, "supervisor-job-trap")
        assertEquals(LaneStatus.CANCELLED, trap["B"])
        assertEquals(LaneStatus.FAILED, trap["parent"])
    }

    @Test
    fun childHandlerIsIgnoredAndErrorIsCaughtByRootHandler() {
        val handled = log(exceptionsExperiments, "handler-where")
        assertTrue("обработчик editor: сеть пропала" in handled, "ошибку ребёнка ловит корень: $handled")
        assertTrue(handled.none { it.startsWith("обработчик upload") }, "обработчик ребёнка не спрашивают: $handled")
    }

    @Test
    fun parallelExperimentsEndAsDescribed() {
        val first = run(parallelExperiments, "first-wins")
        assertEquals(LaneStatus.COMPLETED, first["mirror B"])
        assertEquals(LaneStatus.CANCELLED, first["mirror A"])
        assertEquals(LaneStatus.COMPLETED, first["loader"])
        val all = run(parallelExperiments, "one-error-cancels-all", step = 0)
        assertEquals(LaneStatus.FAILED, all["file 3"])
        assertEquals(LaneStatus.CANCELLED, all["file 1"])
        assertEquals(LaneStatus.FAILED, all["loader"])
        val partial = run(parallelExperiments, "one-error-cancels-all", step = 1)
        assertEquals(LaneStatus.FAILED, partial["file 3"])
        assertEquals(LaneStatus.COMPLETED, partial["file 1"])
        assertEquals(LaneStatus.COMPLETED, partial["loader"])
    }

    @Test
    fun channelExperimentsFinish() {
        listOf("conflated", "unlimited").forEach { id ->
            val lanes = run(channelsExperiments, id)
            assertEquals(LaneStatus.COMPLETED, lanes["sender"], id)
            assertEquals(LaneStatus.COMPLETED, lanes["receiver"], id)
        }
        assertTrue(
            "потеряно" in log(channelsExperiments, "no-screen", step = 0),
            "без буфера trySend не нашёл получателя",
        )
        assertEquals(
            LaneStatus.CANCELLED,
            run(channelsExperiments, "no-screen", step = 0)["screen"],
            "экран так и не дождался",
        )
        assertTrue(
            "Snackbar: удалено" in log(channelsExperiments, "no-screen", step = 1),
            "с буфером событие дождалось",
        )
        listOf(0, 1).forEach { step ->
            assertEquals(
                LaneStatus.COMPLETED,
                run(channelsExperiments, "pipeline", step = step)[
                    if (step ==
                        0
                    ) {
                        "album"
                    } else {
                        "upload"
                    },
                ],
            )
        }
        assertEquals(LaneStatus.CANCELLED, run(channelsExperiments, "after-rotation", step = 1)["screen-2"])
        assertEquals(LaneStatus.COMPLETED, run(channelsExperiments, "fan-out")["upload-3"])
        val select = run(channelsExperiments, "select")
        assertEquals(LaneStatus.COMPLETED, select["screen"])
        assertEquals(LaneStatus.CANCELLED, select["mirror-1"], "медленное зеркало отменено вручную")
    }

    @Test
    fun coldFlowExperimentsEndAsDescribed() {
        assertEquals(LaneStatus.COMPLETED, run(coldFlowExperiments, "cold-start")["collector"])
        assertEquals(LaneStatus.COMPLETED, run(coldFlowExperiments, "terminal")["collector"])
        // emit-wrong-context и flow-on уходят на настоящий IO — их проверяет ColdFlowTest
    }

    @Test
    fun backpressureExperimentsFinish() {
        assertEquals(
            mapOf("ui" to LaneStatus.COMPLETED),
            run(backpressureExperiments, "slow-collector"),
            "без буфера — одна корутина",
        )
        listOf(0, 1).forEach { step ->
            val fresh = run(backpressureExperiments, "only-fresh", step)
            assertEquals(LaneStatus.COMPLETED, fresh["ui"], "шаг $step")
            assertEquals(LaneStatus.COMPLETED, fresh["sensor"], "датчик — своя дорожка, шаг $step")
        }
        val shown = { step: Int ->
            log(backpressureExperiments, "only-fresh", step).filter { it.startsWith("нарисовал") }
        }
        assertEquals(listOf("нарисовал 1", "нарисовал 3", "нарисовал 5", "нарисовал 6"), shown(0), "conflate")
        assertEquals(listOf("нарисовал 6"), shown(1), "collectLatest не дорисует, пока датчик работает")
        assertEquals(LaneStatus.COMPLETED, run(backpressureExperiments, "debounce")["search"])
        assertEquals(LaneStatus.COMPLETED, run(backpressureExperiments, "sample")["progress"])
        assertEquals(
            listOf("показываю 50 %"),
            log(backpressureExperiments, "sample"),
            "100 % — после конца flow, до отметки sample",
        )
    }

    @Test
    fun combiningExperimentsEndAsDescribed() {
        assertEquals(
            null,
            run(combiningExperiments, "flat-map-concat", step = 0)["user 1"],
            "concat — в корутине коллектора",
        )
        assertEquals(LaneStatus.COMPLETED, run(combiningExperiments, "flat-map-concat", step = 1)["user 3"])
        val latest = run(combiningExperiments, "flat-map-latest")
        assertEquals(LaneStatus.CANCELLED, latest["ko"])
        assertEquals(LaneStatus.COMPLETED, latest["kotlin"])
        assertEquals(LaneStatus.COMPLETED, run(combiningExperiments, "combine", step = 0)["chat"])
        assertEquals(LaneStatus.COMPLETED, run(combiningExperiments, "combine", step = 1)["chat"])
    }

    @Test
    fun flowErrorExperimentsEndAsDescribed() {
        assertEquals(LaneStatus.COMPLETED, run(flowErrorsExperiments, "catch-upstream", step = 0)["screen"])
        assertEquals(LaneStatus.FAILED, run(flowErrorsExperiments, "catch-upstream", step = 1)["screen"])
        assertEquals(
            "показываю: нет сети",
            log(flowErrorsExperiments, "catch-upstream", step = 0).last(),
            "ошибка до catch",
        )
        assertEquals(LaneStatus.FAILED, run(flowErrorsExperiments, "transparency")["collector"])
        val completion = run(flowErrorsExperiments, "on-completion")
        assertEquals(LaneStatus.COMPLETED, completion["normal"])
        assertEquals(LaneStatus.COMPLETED, completion["error"])
        assertEquals(LaneStatus.CANCELLED, completion["cancelled"])
        assertEquals(LaneStatus.COMPLETED, run(flowErrorsExperiments, "retry", step = 0)["screen"])
        assertEquals(LaneStatus.COMPLETED, run(flowErrorsExperiments, "retry", step = 1)["screen"])
        listOf(0, 1).forEach { step ->
            assertEquals(
                2,
                log(flowErrorsExperiments, "retry", step).count {
                    it.startsWith("ошибка")
                },
                "ошибки в логе, шаг $step",
            )
        }
    }

    @Test
    fun hotFlowExperimentsEndAsDescribed() {
        val afterCollect = run(hotFlowsExperiments, "code-after-collect")
        assertEquals(LaneStatus.COMPLETED, afterCollect["cold"], "холодный collect кончился сам")
        assertEquals(LaneStatus.CANCELLED, afterCollect["hot"], "горячий collect отменили")
        val hot = run(hotFlowsExperiments, "cold-vs-hot")
        assertEquals(LaneStatus.CANCELLED, hot["hot-2"])
        assertEquals(LaneStatus.CANCELLED, hot["socket"], "сокет замолчал после ухода экранов")
    }

    @Test
    fun bridgeExperimentsEndAsDescribed() {
        // callback-flow и unsubscribe идут от настоящего потока «gps» — их проверяет BridgesTest
        assertEquals(LaneStatus.FAILED, run(bridgesExperiments, "no-await-close")["map"])
        assertEquals(LaneStatus.COMPLETED, run(bridgesExperiments, "channel-flow", step = 0)["refresh"], "сервер успел")
        assertTrue("показываю 5 чатов с сервера" in log(bridgesExperiments, "channel-flow", step = 0))
        assertEquals(
            LaneStatus.CANCELLED,
            run(bridgesExperiments, "channel-flow", step = 1)["refresh"],
            "ушёл экран — ушёл refresh",
        )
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

    private fun virtualSnapshot(topic: ExperimentTopic, experimentId: String, step: Int): TraceSnapshot {
        val test = TestScope(StandardTestDispatcher())
        Dispatchers.setMain(StandardTestDispatcher(test.testScheduler))
        try {
            val scope = CoroutineScope(test.coroutineContext + SupervisorJob() + CoroutineExceptionHandler { _, _ -> })
            val tracer = Tracer { test.testScheduler.currentTime }
            topic.experiments(screenEnv(scope, tracer)).first { it.id == experimentId }.steps[step].run()
            test.advanceTimeBy(60_000)
            test.runCurrent()
            val snapshot = tracer.snapshot.value
            scope.cancel()
            return snapshot
        } finally {
            Dispatchers.resetMain()
        }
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

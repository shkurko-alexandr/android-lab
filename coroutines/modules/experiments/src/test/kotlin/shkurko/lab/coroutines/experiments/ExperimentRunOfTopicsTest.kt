package shkurko.lab.coroutines.experiments

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import java.util.concurrent.TimeUnit
import kotlin.math.abs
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
import org.junit.jupiter.api.Timeout
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Screen
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.timeline.TimelineAxis
import shkurko.lab.coroutines.core.engine.timeline.TimelineModel
import shkurko.lab.coroutines.core.engine.timeline.TimelineRow
import shkurko.lab.coroutines.core.engine.timeline.TrackGeometry
import shkurko.lab.coroutines.core.engine.timeline.TrackMetrics
import shkurko.lab.coroutines.core.engine.timeline.timelineWindowMs
import shkurko.lab.coroutines.core.engine.trace.Lane
import shkurko.lab.coroutines.core.engine.trace.LaneStatus
import shkurko.lab.coroutines.core.engine.trace.SegmentKind
import shkurko.lab.coroutines.core.engine.trace.TraceSnapshot
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.crashHandler
import shkurko.lab.coroutines.core.engine.trace.isBusy
import shkurko.lab.coroutines.core.engine.ui.LOG_WIDTH
import shkurko.lab.coroutines.core.engine.ui.shownLogLines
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
 * Опыты запускаются, как на экране, — в виртуальном времени; проверяем, чем кончились дорожки.
 * Таймаут больше общего: первый тест класса ждёт прогон всех опытов ([allRuns]) до [ENDLESS_AFTER_MS] настоящего времени.
 */
@Timeout(120, unit = TimeUnit.SECONDS)
class ExperimentRunOfTopicsTest {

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
    fun everyExperimentEndsBySelfSoStepButtonComesBack() {
        // Кнопка выключена, пока опыт идёт: бесконечный опыт оставил бы её «Идёт…» навсегда
        val endless = allRuns.filterNot { it.ended }.map { it.name }
        assertTrue(endless.isEmpty(), "не кончаются сами:\n" + endless.joinToString("\n"))
    }

    @Test
    fun laneNamesFitLabelColumnOfTimeline() {
        val long = allRuns.flatMap { run ->
            run.laneNames.filter { it.length > LANE_NAME_MAX }.map { "${run.name}: «$it»" }
        }
            .distinct()
        assertTrue(long.isEmpty(), "имя дорожки обрежется (колонка 124 dp):\n" + long.joinToString("\n"))
    }

    @Test
    fun parentWhoseBodyEndedBeforeChildrenWaitsInCompletingNotSolid() {
        // опыт context/inheritance: тело parent кончилось сразу, а дорожка сплошная до конца детей — будто он работает.
        // Опыт должен вызвать bodyFinished(): ожидание детей — точками.
        val solid = allRuns.filter { it.hasTimeline }.flatMap { run ->
            run.lanes.mapNotNull { parent ->
                val children = run.lanes.filter { it.parentId == parent.id }
                val lastChild = children.maxByOrNull { it.endMs ?: Long.MAX_VALUE } ?: return@mapNotNull null
                val last = parent.segments.lastOrNull() ?: return@mapNotNull null
                val parentEnd = parent.endMs ?: return@mapNotNull null
                val childEnd = lastChild.endMs ?: return@mapNotNull null
                // сплошной отрезок открыт ещё до старта детей, а родитель кончился вместе с последним — ждал, а не работал
                val waitedSolid = last.kind == SegmentKind.RUNNING &&
                    last.seq < children.minOf { it.segments.first().seq } &&
                    parentEnd - childEnd <= SAME_MOMENT_MS
                "${run.name}: ${parent.name}".takeIf { waitedSolid }
            }
        }.distinct()
        assertTrue(solid.isEmpty(), "родитель ждёт детей сплошной — нет bodyFinished():\n" + solid.joinToString("\n"))
    }

    @Test
    fun logLinesFitScreenWidth() {
        // строка шире экрана переносится, и колонка текста лога рвётся посреди фразы
        val long = allRuns.filterNot { run -> LOG_WIDTH_DEBT.any { run.name.startsWith(it) } }.flatMap { run ->
            run.shownLog.filter { it.length > LOG_WIDTH }.map { "${run.name}: ${it.length} › $it" }
        }
            .distinct()
        assertTrue(long.isEmpty(), "строки лога шире экрана ($LOG_WIDTH):\n" + long.joinToString("\n"))
    }

    @Test
    fun everyExperimentWritesItsOwnLogLine() {
        // «▶ шаг» пишет экран; у опыта, где больше ничего, вкладка «Лог» пустая — смотреть нечего
        val silent = allRuns.filter { it.logLines == 0 }.map { it.name }
        assertTrue(silent.isEmpty(), "лог пуст:\n" + silent.joinToString("\n"))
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
                    "${topic.id}.${experiment.id}" !in REAL_THREADS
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
        // Ширина полос на телефоне 393 dp: минус колонка подписей 124 dp и поля страницы. Значок 14 dp, зазор 2,
        // засечка 3 dp — геометрия в dp, как рисует TrackRow.
        val metrics = TrackMetrics(minBarPx = 3f, markPx = 14f, gapPx = 2f)
        val widthPx = 393f - 124f - 32f
        val wrong = virtualTimeTopics.flatMap { topic ->
            topic.experiments(ExperimentEnv(CoroutineScope(Job()), Tracer())).filter { it.timeline != null }
                .flatMap { experiment ->
                    val timeline = experiment.timeline!!
                    experiment.steps.indices.flatMap { step ->
                        val model = TimelineModel.of(
                            virtualSnapshot(topic, experiment.id, step),
                            timeline.lanes,
                            timeline.mode,
                        )
                        val tracks = model.rows.filterIsInstance<TimelineRow.Track>()
                        val end = tracks.maxOfOrNull { it.endMs ?: 0 } ?: 0
                        val windowMs = model.windowMs(end, timeline.startWindow.inWholeMilliseconds)
                        val axis = TimelineAxis.of(tracks, widthPx, windowMs, metrics.minBarPx)
                        val geometries = tracks.associateWith { TrackGeometry.of(it, axis, end, metrics) }
                        // один момент — один x: блок потока стоит там же, где отрезок корутины из того же события
                        val coroutineSpans = geometries.filterKeys { !it.key.startsWith("thread-") }.values
                            .flatMap { it.spans }.associateBy { it.bar.seq to it.bar.endSeq }
                        val misaligned = geometries.filterKeys { it.key.startsWith("thread-") }.flatMap { (track, g) ->
                            g.spans.mapNotNull { span ->
                                val twin = coroutineSpans[span.bar.seq to span.bar.endSeq] ?: return@mapNotNull null
                                val same = abs(twin.startPx - span.startPx) < 0.01f &&
                                    abs(twin.endPx - span.endPx) < 0.01f
                                if (same) {
                                    null
                                } else {
                                    "${topic.id}.${experiment.id} [$step] ${track.label.title}: блок " +
                                        "${span.startPx}..${span.endPx} ≠ корутина ${twin.startPx}..${twin.endPx}"
                                }
                            }
                        }
                        misaligned + tracks.mapNotNull { track ->
                            val g = geometries.getValue(track)
                            val name = "${topic.id}.${experiment.id} [$step] ${track.label.title}"
                            // короткий отрезок рисуется шире своей длительности — следующий идёт за ним, не поверх
                            val overlap = g.spans.zipWithNext().firstOrNull { (a, b) -> b.startPx < a.endPx - 0.01f }
                            if (overlap != null) return@mapNotNull "$name: отрезок поверх предыдущего"
                            val wide = g.spans.firstOrNull {
                                axis.isTick(it.bar) &&
                                    it.endPx - it.startPx > axis.tickPx + 0.01f
                            }
                            if (wide != null) return@mapNotNull "$name: засечка шире одной: $wide"
                            val x = g.endMarkX ?: return@mapNotNull null
                            val barEnd = g.spans.maxOf { it.endPx }
                            val left = x - metrics.markPx / 2
                            val right = x + metrics.markPx / 2
                            when {
                                left < barEnd + metrics.gapPx - 0.01f -> "$name: значок налезает на полосу"
                                right > widthPx + 0.01f -> "$name: значок за краем окна ($right > $widthPx)"
                                else -> null
                            }
                        }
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

    /** Итог прогона опыта: кончился ли сам, какие дорожки, сколько строк лога написал. */
    private class RunResult(
        val name: String,
        val ended: Boolean,
        val lanes: List<Lane>,
        val logLines: Int,
        val hasTimeline: Boolean,
        val shownLog: List<String>,
    ) {
        val laneNames: Set<String> get() = lanes.map { it.name }.toSet()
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

        /** Окружение опыта с экраном, который открыт и виден (RESUMED), — как на телефоне. */
        fun screenEnv(scope: CoroutineScope, tracer: Tracer): ExperimentEnv {
            val owner = object : LifecycleOwner {
                override val lifecycle = LifecycleRegistry.createUnsafe(this)
            }
            owner.lifecycle.currentState = Lifecycle.State.RESUMED
            val screen = Screen()
            screen.attach(scope, owner.lifecycle)
            return ExperimentEnv(scope, tracer, screen)
        }

        /**
         * Опыты на настоящих потоках (Default, IO, GlobalScope, свой пул, Thread.sleep, колбэк-API): их длительность
         * виртуальное время не показывает — окно подбирать на эмуляторе. Без опыта в списке тест ловит его на полпути,
         * и тем чаще, чем занятее процессор. Ключ — «тема.опыт»: id в разных темах повторяются.
         */
        val REAL_THREADS = setOf(
            "suspension.sleep-freezes-main", "suspension.suspend-not-background", "suspension.callback-to-suspend",
            "suspension.cancel-suspend", "suspension.callback-error", "suspension.delay-not-blocking",
            "suspension.thread-sleep-blocks",
            "builders.run-blocking",
            "context.with-context-temporary",
            "dispatchers.default-busy", "dispatchers.reads-on-io", "dispatchers.unconfined",
            "dispatchers.immediate-compare", "dispatchers.limited-parallelism", "dispatchers.pipeline",
            "structured.broken-tree",
            "cancellation.cpu-loop-ignores-cancel", "cancellation.loop-checks-cancel",
            "cancellation.yield-shares-thread", "cancellation.blocking-cancel", "cancellation.timeout-deaf-loop",
            "shared.race", "shared.token-race", "shared.atomic", "shared.one-thread", "shared.mutex",
            "shared.immutable-snapshot",
            "coldflow.flow-on",
            "bridges.callback-flow",
        )

        /**
         * Сколько настоящего времени ждать, прежде чем назвать опыт бесконечным. Без нагрузки все кончаются за ~7s
         * (дольше всех GlobalScope на настоящем delay), но при занятом эмуляторе — дольше. Ждём, пока заняты, поэтому
         * большой предел замедляет только падающий прогон.
         */
        const val ENDLESS_AFTER_MS = 60_000L

        /** Запас на запуск корутин на телефоне. */
        const val JITTER_MS = 150L

        /** Самое узкое окно таймлайна — как у опыта по умолчанию. */
        const val MIN_WINDOW_MS = 2_000L

        /** Колонка подписей 124 dp: столько символов `labelLarge` влезает рядом со значком. */
        const val LANE_NAME_MAX = 12

        /** Конец родителя и ребёнка ближе этого — одно событие: Job родителя завершил ребёнок. */
        const val SAME_MOMENT_MS = 5L

        /**
         * Все опыты разом, как на экране: хронология — оба шага (её первый шаг ждёт второго), остальные — каждый шаг
         * отдельно. Часть опытов — на настоящих потоках, поэтому ждём и настоящее время, на общем виртуальном.
         */
        val allRuns: List<RunResult> by lazy { runAll() }

        /**
         * Опыты, где строка лога ещё шире экрана (тест появился 2026-11-25). Темы от suspension до dispatchers — модули 0–4, их не трогаем без
         * владельца; остальные — поправить при проходе модуля и вычеркнуть.
         */
        val LOG_WIDTH_DEBT = listOf(
            "тема suspension, sleep-freezes-main,",
            "тема suspension, callback-to-suspend,",
            "тема suspension, callback-error,",
            "тема context, thread-local,",
            "тема context, thread-local-element,",
            "тема dispatchers, unconfined,",
            "тема dispatchers, pipeline,",
            "тема structured, job-states,",
            "тема flowerrors, on-completion,",
            "тема bridges, callback-flow,",
        )

        /** Поток теста под именем, как на телефоне: главный поток JUnit — «main». */
        private fun phoneThread(name: String) = if (name.startsWith("junit") ||
            name.startsWith("Test worker")
        ) {
            "main"
        } else {
            name
        }

        private class Run(
            val name: String,
            val scopeJob: Job,
            val tracer: Tracer,
            val calls: List<() -> Unit>,
            val hasTimeline: Boolean,
            val logThreads: Boolean,
        )

        @Suppress("ForbiddenMethodCall") // опыты на настоящих потоках: ждём, пока кончатся, по настоящим часам
        private fun runAll(): List<RunResult> {
            val scheduler = TestCoroutineScheduler()
            Dispatchers.setMain(StandardTestDispatcher(scheduler)) // опыты про Main.immediate
            val runs = virtualTimeTopics.flatMap { topic ->
                topic.experiments(ExperimentEnv(CoroutineScope(Job()), Tracer())).flatMap { experiment ->
                    val orders = if (experiment.timeline?.mode == TimelineMode.CHRONOLOGY) {
                        listOf(experiment.steps.indices.toList())
                    } else {
                        experiment.steps.indices.map { listOf(it) }
                    }
                    orders.map { order ->
                        val scopeJob = SupervisorJob()
                        val tracer = Tracer()
                        // как на экране: ошибку ловит обработчик scope и пишет в лог
                        val scope = CoroutineScope(StandardTestDispatcher(scheduler) + scopeJob + tracer.crashHandler())
                        val steps = topic.experiments(screenEnv(scope, tracer)).first { it.id == experiment.id }.steps
                        val name = "тема ${topic.id}, ${experiment.id}, шаги $order"
                        Run(
                            name,
                            scopeJob,
                            tracer,
                            order.map { steps[it].run },
                            experiment.timeline != null,
                            experiment.logThreads,
                        )
                    }
                }
            }
            try {
                for (step in 0 until Experiment.STEPS_MAX) {
                    runs.forEach { it.calls.getOrNull(step)?.invoke() }
                    scheduler.advanceTimeBy(2_000)
                    scheduler.runCurrent()
                }
                val deadline = System.currentTimeMillis() + ENDLESS_AFTER_MS
                while (runs.any { it.tracer.isBusy(it.scopeJob) } && System.currentTimeMillis() < deadline) {
                    scheduler.advanceTimeBy(1_000)
                    scheduler.runCurrent()
                    Thread.sleep(20)
                }
                return runs.map { run ->
                    val snapshot = run.tracer.snapshot.value
                    RunResult(
                        run.name,
                        !run.tracer.isBusy(run.scopeJob),
                        snapshot.lanes,
                        snapshot.log.size,
                        run.hasTimeline,
                        shownLogLines(snapshot.log.map { it.copy(thread = phoneThread(it.thread)) }, run.logThreads)
                            .zip(snapshot.log)
                            .filterNot { (_, line) -> line.isError || line.isEvent }
                            .map { it.first },
                    )
                }
            } finally {
                runs.forEach { it.scopeJob.cancel() }
                Dispatchers.resetMain()
            }
        }
    }
}

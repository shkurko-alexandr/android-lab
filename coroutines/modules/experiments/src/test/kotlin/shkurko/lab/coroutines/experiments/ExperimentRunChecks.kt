package shkurko.lab.coroutines.experiments

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Screen
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.timeline.TimelineAxis
import shkurko.lab.coroutines.core.engine.timeline.TimelineModel
import shkurko.lab.coroutines.core.engine.timeline.TimelineRow
import shkurko.lab.coroutines.core.engine.timeline.TrackGeometry
import shkurko.lab.coroutines.core.engine.timeline.TrackMetrics
import shkurko.lab.coroutines.core.engine.trace.SegmentKind
import shkurko.lab.coroutines.core.engine.trace.TraceSnapshot
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.ui.LOG_WIDTH
import shkurko.lab.coroutines.core.engine.ui.logRows
import shkurko.lab.coroutines.experiments.testing.testingExperiments

/**
 * Проверки прогона опытов разом, как на экране. Прогонов два: в виртуальном времени ([ExperimentRunOfTopicsTest])
 * и по настоящим часам — опыты на настоящих потоках ([RealThreadExperimentsTest]).
 */
abstract class ExperimentRunChecks {

    /** Все прогоны класса; считаются один раз на класс. */
    protected abstract val runs: List<RunResult>

    @Test
    fun everyExperimentEndsBySelfSoStepButtonComesBack() {
        // Кнопка выключена, пока опыт идёт: бесконечный опыт оставил бы её «Идёт…» навсегда
        val endless = runs.filterNot { it.ended }.map { it.name }
        assertTrue(endless.isEmpty(), "$endlessHint:\n" + endless.joinToString("\n"))
    }

    /** Что сказать про опыт, который не кончился сам. */
    protected abstract val endlessHint: String

    @Test
    fun laneNamesFitLabelColumnOfTimeline() {
        val long = runs.flatMap { run ->
            run.lanes.map { it.name }.toSet().filter { it.length > LANE_NAME_MAX }.map { "${run.name}: «$it»" }
        }
        assertTrue(long.isEmpty(), "имя дорожки обрежется (колонка 124 dp):\n" + long.joinToString("\n"))
    }

    @Test
    fun parentWhoseBodyEndedBeforeChildrenWaitsInCompletingNotSolid() {
        // опыт context/inheritance: тело parent кончилось сразу, а дорожка сплошная до конца детей — будто он работает.
        // Опыт должен вызвать bodyFinished(): ожидание детей — точками.
        val solid = runs.filter { it.experiment.timeline != null }.flatMap { run ->
            run.lanes.mapNotNull { parent ->
                val children = run.lanes.filter { it.parentId == parent.id }
                val lastChild = children.maxByOrNull { it.endMs ?: Long.MAX_VALUE } ?: return@mapNotNull null
                val last = parent.segments.lastOrNull() ?: return@mapNotNull null
                val parentEnd = parent.endMs ?: return@mapNotNull null
                val childEnd = lastChild.endMs ?: return@mapNotNull null
                // сплошной отрезок открыт ещё до старта детей, а родитель кончился вместе с последним —
                // ждал, а не работал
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
        val long = runs.filterNot { run -> LOG_WIDTH_DEBT.any { run.name.startsWith(it) } }.flatMap { run ->
            run.shownLog.filter { it.length > LOG_WIDTH }.map { "${run.name}: ${it.length} › $it" }
        }
            .distinct()
        assertTrue(long.isEmpty(), "строки лога шире экрана ($LOG_WIDTH):\n" + long.joinToString("\n"))
    }

    @Test
    fun everyExperimentWritesItsOwnLogLine() {
        // «▶ шаг» пишет экран; у опыта, где больше ничего, вкладка «Лог» пустая — смотреть нечего
        val silent = runs.filter { it.snapshot.log.isEmpty() }.map { it.name }
        assertTrue(silent.isEmpty(), "лог пуст:\n" + silent.joinToString("\n"))
    }

    companion object {
        /** Колонка подписей 124 dp: столько символов `labelLarge` влезает рядом со значком. */
        const val LANE_NAME_MAX = 12

        /** Конец родителя и ребёнка ближе этого — одно событие: Job родителя завершил ребёнок. */
        const val SAME_MOMENT_MS = 5L

        /**
         * Опыты, где строка лога ещё шире экрана (тест появился 2026-11-25). Темы от suspension до dispatchers —
         * модули 0–4, их не трогаем без владельца; остальные — поправить при проходе модуля и вычеркнуть.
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
    }
}

/** Итог прогона опыта [experiment] с шагами по порядку в [name]: что записал трейсер и кончился ли опыт сам. */
class RunResult(val name: String, val experiment: Experiment, val snapshot: TraceSnapshot, val ended: Boolean) {
    val lanes get() = snapshot.lanes

    /** Строки лога, как их видно на экране, без ошибок и событий движка. */
    val shownLog: List<String>
        get() = logRows(snapshot.log.map { it.copy(thread = phoneThread(it.thread)) }, experiment.logThreads)
            .zip(snapshot.log)
            .filterNot { (_, line) -> line.isError || line.isEvent }
            .map { (row, _) -> row.prefix + row.text }

    /** Поток теста под именем, как на телефоне: главный поток JUnit — «main». */
    private fun phoneThread(name: String) =
        if (name.startsWith("junit") || name.startsWith("Test worker")) "main" else name
}

/** Имя прогона опыта для сообщений: «тема cancellation, timeout-deaf-loop, шаги [0]». */
fun runName(topic: ExperimentTopic, experiment: Experiment, order: List<Int>) =
    "тема ${topic.id}, ${experiment.id}, шаги $order"

/** Шаги опыта по прогонам: хронология — все подряд (её первый шаг ждёт второго), остальные — каждый отдельно. */
fun stepOrders(experiment: Experiment): List<List<Int>> = if (experiment.timeline?.mode == TimelineMode.CHRONOLOGY) {
    listOf(experiment.steps.indices.toList())
} else {
    experiment.steps.indices.map { listOf(it) }
}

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
 * виртуальное время не показывает — они идут по настоящим часам ([RealThreadExperimentsTest]), окно подбирать на
 * эмуляторе. Ключ — «тема.опыт»: id в разных темах повторяются.
 */
val REAL_THREADS = setOf(
    "suspension.sleep-freezes-main", "suspension.suspend-not-background", "suspension.callback-to-suspend",
    "suspension.cancel-suspend", "suspension.callback-error", "suspension.delay-not-blocking",
    "suspension.thread-sleep-blocks", "suspension.threads-1000",
    "builders.run-blocking",
    "context.with-context-temporary",
    "dispatchers.default-busy", "dispatchers.reads-on-io", "dispatchers.unconfined",
    "dispatchers.immediate-compare", "dispatchers.limited-parallelism", "dispatchers.pipeline",
    "structured.broken-tree", "structured.global-scope",
    "cancellation.cpu-loop-ignores-cancel", "cancellation.loop-checks-cancel",
    "cancellation.yield-shares-thread", "cancellation.blocking-cancel", "cancellation.timeout-deaf-loop",
    "shared.race", "shared.token-race", "shared.atomic", "shared.one-thread", "shared.mutex",
    "shared.immutable-snapshot",
    "coldflow.flow-on",
    "bridges.callback-flow",
)

/** Опыт идёт по настоящим часам: на настоящих потоках или `runTest` прямо на main — у него свой планировщик. */
fun runsInRealTime(topic: ExperimentTopic, experiment: Experiment): Boolean =
    "${topic.id}.${experiment.id}" in REAL_THREADS || topic == testingExperiments

/**
 * Геометрия таймлайна шага [name] на телефоне: блок потока стоит там же, где отрезок корутины из того же события;
 * отрезки не налезают друг на друга; значок конца — за полосой и в окне.
 */
fun timelineGeometryProblems(name: String, snapshot: TraceSnapshot, timeline: Timeline): List<String> {
    // Ширина полос на телефоне 393 dp: минус колонка подписей 124 dp и поля страницы. Значок 14 dp, зазор 2,
    // засечка 3 dp — геометрия в dp, как рисует TrackRow.
    val metrics = TrackMetrics(minBarPx = 3f, markPx = 14f, gapPx = 2f)
    val widthPx = 393f - 124f - 32f
    val model = TimelineModel.of(snapshot, timeline.lanes, timeline.mode)
    val tracks = model.rows.filterIsInstance<TimelineRow.Track>()
    val end = tracks.maxOfOrNull { it.endMs ?: 0 } ?: 0
    val windowMs = model.windowMs(end, timeline.startWindow.inWholeMilliseconds)
    val axis = TimelineAxis.of(tracks, widthPx, windowMs, metrics.minBarPx)
    val geometries = tracks.associateWith { TrackGeometry.of(it, axis, end, metrics) }
    val coroutineSpans = geometries.filterKeys { !it.key.startsWith("thread-") }.values
        .flatMap { it.spans }.associateBy { it.bar.seq to it.bar.endSeq }
    val misaligned = geometries.filterKeys { it.key.startsWith("thread-") }.flatMap { (track, g) ->
        g.spans.mapNotNull { span ->
            val twin = coroutineSpans[span.bar.seq to span.bar.endSeq] ?: return@mapNotNull null
            val same = abs(twin.startPx - span.startPx) < 0.01f && abs(twin.endPx - span.endPx) < 0.01f
            if (same) {
                null
            } else {
                "$name ${track.label.title}: блок ${span.startPx}..${span.endPx} ≠ " +
                    "корутина ${twin.startPx}..${twin.endPx}"
            }
        }
    }
    return misaligned + tracks.mapNotNull { track ->
        val g = geometries.getValue(track)
        val where = "$name ${track.label.title}"
        // короткий отрезок рисуется шире своей длительности — следующий идёт за ним, не поверх
        val overlap = g.spans.zipWithNext().firstOrNull { (a, b) -> b.startPx < a.endPx - 0.01f }
        if (overlap != null) return@mapNotNull "$where: отрезок поверх предыдущего"
        val wide = g.spans.firstOrNull { axis.isTick(it.bar) && it.endPx - it.startPx > axis.tickPx + 0.01f }
        if (wide != null) return@mapNotNull "$where: засечка шире одной: $wide"
        val x = g.endMarkX ?: return@mapNotNull null
        val barEnd = g.spans.maxOf { it.endPx }
        when {
            x - metrics.markPx / 2 < barEnd + metrics.gapPx - 0.01f -> "$where: значок налезает на полосу"
            x + metrics.markPx / 2 > widthPx + 0.01f -> "$where: значок за краем окна"
            else -> null
        }
    }
}

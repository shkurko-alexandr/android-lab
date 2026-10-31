package shkurko.lab.coroutines.core.engine.run

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.progress.ExperimentTopicReader

/** Где идут опыты темы: готовит таймлайн, запускает шаг, знает, идёт ли ещё опыт, останавливает его. */
interface ExperimentHost {
    fun prepare(experiment: Experiment, step: Int)

    fun run(experiment: Experiment, step: Int)

    fun isBusy(): Boolean

    fun stop()
}

/**
 * Кнопка опыта — правило 6 `docs/specs/experiments.md`: что она предлагает на странице, идёт ли опыт, какой запускали
 * последним. Живёт в [ExperimentRunner] и переживает поворот; экран только читает состояние и сообщает о нажатии,
 * уходе со страницы и сбросе. Состояние — Compose state: экран перерисовывается, когда оно меняется.
 */
class ExperimentControl(private val host: ExperimentHost, private val reader: ExperimentTopicReader) {
    private val nextSteps = mutableStateMapOf<Int, Int>()

    /** Страница опыта, который запускали последним: его таймлайн и лог показываются только на ней. */
    var lastRun by mutableStateOf<Int?>(null)
        private set

    /** Опыт страницы [lastRun] ещё идёт — кнопка ждёт его конца. */
    var running by mutableStateOf(false)
        private set

    private var watch: Job? = null

    /** Какой шаг опыта предложит кнопка: у «звонка» — «Ждать звонка», потом «Позвонить». */
    fun step(page: Int): Int = nextSteps[page] ?: 0

    /** Кнопку можно нажать: опыт не идёт или это второй шаг хронологии — он нужен, пока первый ещё идёт. */
    fun enabled(page: Int, experiment: Experiment): Boolean =
        reader.stepEnabled(running && page == lastRun, step(page), experiment.timeline?.mode ?: TimelineMode.SEPARATE)

    /**
     * Нажали кнопку на странице [page]: отметить в прогрессе ([markRan]), подготовить таймлайн сразу, а запустить —
     * в [scope] после [beforeRun] (экран ждёт два кадра: опыт, блокирующий main, иначе кончился бы до пульса).
     * Пока опыт идёт, его проверяет [poll] — между проверками ждём кадр. Возвращает вкладку, где смотреть результат.
     */
    fun press(
        page: Int,
        experiment: Experiment,
        scope: CoroutineScope,
        markRan: (id: String, step: Int, steps: Int) -> Unit,
        beforeRun: suspend () -> Unit = {},
        poll: suspend () -> Unit,
    ): ExperimentTopicReader.Tab {
        val run = reader.run(page, step(page), experiment.steps.size)
        markRan(run.id, run.step, experiment.steps.size)
        nextSteps[page] = run.next
        host.prepare(experiment, run.step)
        lastRun = page
        running = true
        watch?.cancel()
        watch = scope.launch {
            beforeRun()
            host.run(experiment, run.step)
            awaitEnd(poll)
        }
        return run.tab
    }

    /** Экран пересоздали (поворот) посреди опыта — следить за концом заново, уже в новом [scope]. */
    fun resume(scope: CoroutineScope, poll: suspend () -> Unit) {
        if (running) watch = scope.launch { awaitEnd(poll) }
    }

    /** Открыта страница [page]: ушли со страницы идущего опыта — он останавливается, запуски не смешиваются. */
    fun onPage(page: Int) {
        if (running && page != lastRun) {
            watch?.cancel()
            host.stop()
            running = false
        }
    }

    /** Прогресс темы сброшен: кнопки снова предлагают первые шаги. */
    fun reset() {
        nextSteps.clear()
        lastRun = null
    }

    private suspend fun awaitEnd(poll: suspend () -> Unit) {
        while (host.isBusy()) poll()
        running = false
    }
}

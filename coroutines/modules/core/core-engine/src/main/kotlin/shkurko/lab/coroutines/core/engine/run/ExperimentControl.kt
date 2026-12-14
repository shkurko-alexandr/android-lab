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
import shkurko.lab.coroutines.core.engine.model.TopicPage

/** Где идут опыты темы: готовит таймлайн, запускает шаг, знает, идёт ли ещё опыт, останавливает его. */
interface ExperimentHost {
    fun prepare(experiment: Experiment, step: Int)

    fun run(experiment: Experiment, step: Int)

    fun isBusy(): Boolean

    fun stop()
}

/**
 * Кнопка опыта — правило 6 `docs/product/specs/experiments.md`: какой шаг она предлагает, можно ли нажать, идёт ли опыт, какой
 * запускали последним. Живёт в [ExperimentRunner] и переживает поворот; экран только читает состояние и сообщает
 * о нажатии, смене страницы и сбросе. Опыт — по индексу в теме. Состояние — Compose state: экран перерисовывается сам.
 */
internal class ExperimentControl(private val host: ExperimentHost) {
    private val nextSteps = mutableStateMapOf<Int, Int>()

    /** Опыт, который запускали последним: его таймлайн и лог показываются только на его странице. */
    var lastRun by mutableStateOf<Int?>(null)
        private set

    /** Опыт [lastRun] ещё идёт — кнопка ждёт его конца. */
    var running by mutableStateOf(false)
        private set

    private var watch: Job? = null

    /** Какой шаг опыта [index] предложит кнопка: у «звонка» — «Ждать звонка», потом «Позвонить». */
    fun step(index: Int): Int = nextSteps[index] ?: 0

    /** Таймлайн на странице [page] — только если это опыт, который его записал: чужой сбивал бы с толку. */
    fun showsTrace(page: TopicPage): Boolean = page is TopicPage.Experiment && page.index == lastRun

    /**
     * Кнопку можно нажать, пока опыт не идёт: учимся, а не протыкиваем бегом. Кроме второго шага хронологии:
     * «Позвонить» или «Отменить всё» и нужны, пока первый шаг ещё идёт.
     */
    fun enabled(index: Int, experiment: Experiment): Boolean =
        !(running && index == lastRun) || (experiment.mode == TimelineMode.CHRONOLOGY && step(index) > 0)

    /**
     * Нажали кнопку опыта [index]: отметить шаг ([markRan]), подготовить таймлайн сразу, а запустить — в [scope] после
     * [beforeRun] (экран ждёт два кадра: опыт, блокирующий main, иначе кончился бы до пульса).
     * Пока опыт идёт, его проверяет [poll] — между проверками ждём кадр.
     */
    fun press(
        index: Int,
        experiment: Experiment,
        scope: CoroutineScope,
        markRan: (step: Int) -> Unit,
        beforeRun: suspend () -> Unit = {},
        poll: suspend () -> Unit,
    ) {
        val step = step(index)
        markRan(step)
        nextSteps[index] = (step + 1) % experiment.steps.size
        host.prepare(experiment, step)
        lastRun = index
        running = true
        watch?.cancel()
        watch = scope.launch {
            beforeRun()
            host.run(experiment, step)
            awaitEnd(poll)
        }
    }

    /** Экран пересоздали (поворот) посреди опыта — следить за концом заново, уже в новом [scope]. */
    fun resume(scope: CoroutineScope, poll: suspend () -> Unit) {
        if (running) watch = scope.launch { awaitEnd(poll) }
    }

    /** Открыта страница [page]: ушли со страницы идущего опыта — он останавливается, запуски не смешиваются. */
    fun onPage(page: TopicPage) {
        if (running && !showsTrace(page)) {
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

    // Опрос, а не ожидание StateFlow: «идёт» — это и дорожки таймлайна, и живые дети scope у опыта без watch(),
    // а у детей Job нет потока изменений. Раз в кадр — столько же, сколько перерисовывается экран.
    private suspend fun awaitEnd(poll: suspend () -> Unit) {
        while (host.isBusy()) poll()
        running = false
    }
}

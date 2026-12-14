package shkurko.lab.coroutines.core.engine.run

import android.content.Context
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.job
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Screen
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.isBusy
import shkurko.lab.coroutines.core.engine.trace.isThreadWorkBusy
import shkurko.lab.coroutines.core.engine.trace.uiScope

/**
 * Окружение темы опытов: свой CoroutineScope + Tracer, опыты и что кнопка предложит дальше.
 *
 * Это пример «самодельного» scope с жизненным циклом:
 * - создаётся при открытии темы и хранится в [ExperimentsViewModel] (ViewModel) — переживает поворот экрана;
 * - [close] вызывается при уходе с темы → все её корутины отменяются.
 * На Android обычно вместо этого используют готовые viewModelScope / lifecycleScope (тема lifecycle).
 */
class ExperimentRunner(topic: ExperimentTopic, appContext: Context? = null) : ExperimentHost {

    val tracer = Tracer()

    /** Экран темы: пересоздаётся при повороте, а опыт и таймлайн — нет; поворот виден в логе. */
    val screen = Screen { tracer.logPlain("↻ поворот: новый экран") }

    /**
     * SupervisorJob — падение одного опыта не отменяет scope целиком.
     * Main.immediate — стандарт для UI-кода (так устроен viewModelScope).
     */
    val scope = tracer.uiScope()

    val experiments: List<Experiment> = topic.experiments(ExperimentEnv(scope, tracer, screen, appContext))

    /** Кнопка опыта: шаг, «идёт», последний запуск — переживает поворот вместе с темой. */
    internal val control = ExperimentControl(this)

    /**
     * Перед шагом [step] опыта [experiment] — таймлайн по его [TimelineMode]. Вызывается сразу по нажатию, до [run]:
     * опыт, блокирующий main (`Thread.sleep`), иначе показал бы на время фриза таймлайн прошлого опыта.
     */
    override fun prepare(
        experiment: Experiment,
        step: Int,
    ) {
        if (step == 0) screen.clear()
        tracer.prepareFor(experiment.mode, step, experiment.steps[step].label)
        tracer.logEnds = experiment.timeline?.logEnds == true
    }

    /** Когда запустили опыт на обычных потоках ([Experiment.plainThreads]); null — опыт на корутинах. */
    private var plainThreadsSince: Long? = null

    /** Шаг [step] опыта; таймлайн к нему готовит [prepare]. */
    override fun run(experiment: Experiment, step: Int) {
        val current = experiment.steps[step]
        tracer.logRun(if (experiment.steps.size == 1) experiment.title else current.label)
        plainThreadsSince = if (experiment.plainThreads) System.currentTimeMillis() else null
        // в опыте тестов колонка лога подписана «реальное время» — она должна идти с нажатия
        if (experiment.logTimeLabel != null) tracer.startAxis()
        current.run()
    }

    /** Опыт ещё идёт — кнопка ждёт его конца (`docs/product/specs/experiments.md`, правило 6). */
    override fun isBusy(): Boolean = tracer.isBusy(scope.coroutineContext.job) ||
        plainThreadsSince?.let { tracer.isThreadWorkBusy(System.currentTimeMillis() - it) } == true

    /** Ушли со страницы идущего опыта: его корутины больше не нужны, scope остаётся рабочим. */
    override fun stop() {
        plainThreadsSince = null
        screen.clear()
        scope.coroutineContext.cancelChildren()
    }

    /** Экран закрыт — scope больше не нужен. После cancel() запустить в нём ничего нельзя. */
    fun close(): Unit = scope.cancel()
}

/** Таймлайн и лог перед шагом [step] опыта в режиме [mode]. */
internal fun Tracer.prepareFor(mode: TimelineMode, step: Int, label: String = "") {
    // Лог копит шаги опыта при любом режиме: «1000 потоков» и «1000 корутин» сравнивают по строкам лога
    when {
        step == 0 -> reset()
        mode == TimelineMode.SEPARATE -> reset(keepLog = true)
        mode == TimelineMode.COMPARE -> restartAxis()
        else -> Unit
    }
    startRun(label)
}

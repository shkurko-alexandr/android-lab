package shkurko.lab.coroutines.core.engine.run

import android.content.Context
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.job
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Screen
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.progress.ExperimentTopicReader
import shkurko.lab.coroutines.core.engine.trace.LaneStatus
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.shortError

/**
 * Окружение темы опытов: свой CoroutineScope + Tracer, опыты и что кнопка предложит дальше.
 *
 * Это пример «самодельного» scope с жизненным циклом:
 * - создаётся при открытии темы и хранится в [ExperimentsViewModel] (ViewModel) — переживает поворот экрана;
 * - [close] вызывается при уходе с темы → все её корутины отменяются.
 * На Android обычно вместо этого используют готовые viewModelScope / lifecycleScope (урок 17).
 */
class ExperimentRunner(topic: ExperimentTopic, appContext: Context? = null) : ExperimentHost {

    val tracer = Tracer()

    /** Экран темы: пересоздаётся при повороте, а опыт и таймлайн — нет; поворот виден в логе. */
    val screen = Screen { tracer.logPlain("↻ поворот: новый экран") }

    private val crashHandler = tracer.crashHandler()

    /**
     * SupervisorJob — падение одного опыта не отменяет scope целиком.
     * Main.immediate — стандарт для UI-кода (так устроен viewModelScope).
     */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + crashHandler)

    val experiments: List<Experiment> = topic.experiments(ExperimentEnv(scope, tracer, screen, appContext))

    /** Страницы темы: стартовый экран и опыты, вкладки, прогресс по опытам. */
    val reader = ExperimentTopicReader(
        topic = topic.number,
        ids = experiments.map { it.id },
        withoutTimeline = experiments.filter { it.timeline == null }.map { it.id }.toSet(),
    )

    /** Кнопка опыта: шаг, «идёт», последний запуск — переживает поворот вместе с темой. */
    val control = ExperimentControl(this, reader)

    /**
     * Перед шагом [step] опыта [experiment] — таймлайн по его [TimelineMode]. Вызывается сразу по нажатию, до [run]:
     * опыт, блокирующий main (`Thread.sleep`), иначе показал бы на время фриза таймлайн прошлого опыта.
     */
    override fun prepare(
        experiment: Experiment,
        step: Int,
    ) {
        if (step == 0) screen.clear()
        tracer.prepareFor(experiment.timeline?.mode ?: TimelineMode.SEPARATE, step, experiment.steps[step].label)
        tracer.logEnds = experiment.timeline?.logEnds == true
    }

    /** Шаг [step] опыта; таймлайн к нему готовит [prepare]. */
    override fun run(experiment: Experiment, step: Int) {
        val current = experiment.steps[step]
        tracer.logRun(if (experiment.steps.size == 1) experiment.title else current.label)
        current.run()
    }

    /** Опыт ещё идёт — кнопка ждёт его конца (`docs/specs/experiments.md`, правило 6). */
    override fun isBusy(): Boolean = tracer.isBusy(scope.coroutineContext.job)

    /** Ушли со страницы идущего опыта: его корутины больше не нужны, scope остаётся рабочим. */
    override fun stop() {
        screen.clear()
        scope.coroutineContext.cancelChildren()
    }

    /** Экран закрыт — scope больше не нужен. После cancel() запустить в нём ничего нельзя. */
    fun close() = scope.cancel()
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

/**
 * Идёт ли опыт. Есть дорожки — по ним: они ловят и корутины вне scope (GlobalScope, `Job()`), а служебные Job
 * в scope (SupervisorJob-родитель, корутина `shareIn`) живут дольше опыта. Дорожек ещё нет (до первого `watch()`,
 * опыт без них) — по живым детям scope экрана [scopeJob].
 */
fun Tracer.isBusy(scopeJob: Job): Boolean {
    val lanes = snapshot.value.lanes
    return if (lanes.isEmpty()) scopeJob.children.any { it.isActive } else lanes.any { it.status == LaneStatus.ACTIVE }
}

/**
 * Обработчик «необработанных» исключений scope экрана: пишет ошибку в лог. Без него упавшая корутина уронила бы
 * приложение (в уроке 7 разберём, когда он срабатывает, а когда — нет).
 */
fun Tracer.crashHandler(): CoroutineExceptionHandler = CoroutineExceptionHandler { context, error ->
    logPlain(
        "💥 CoroutineExceptionHandler поймал в \"${context[CoroutineName]?.name}\": ${shortError(error)}",
        isError = true,
    )
}

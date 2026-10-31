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
import shkurko.lab.coroutines.core.engine.model.Lesson
import shkurko.lab.coroutines.core.engine.model.LessonEnv
import shkurko.lab.coroutines.core.engine.model.Scenario
import shkurko.lab.coroutines.core.engine.model.Screen
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.progress.PracticeReader
import shkurko.lab.coroutines.core.engine.trace.LaneStatus
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.shortError

/**
 * Окружение темы опытов: свой CoroutineScope + Tracer, опыты и что кнопка предложит дальше.
 *
 * Это пример «самодельного» scope с жизненным циклом:
 * - создаётся при открытии темы и хранится в [LessonRunners] (ViewModel) — переживает поворот экрана;
 * - [close] вызывается при уходе с темы → все её корутины отменяются.
 * На Android обычно вместо этого используют готовые viewModelScope / lifecycleScope (урок 17).
 */
class LessonRunner(lesson: Lesson, appContext: Context? = null) : ExperimentHost {

    val tracer = Tracer()

    /** Экран темы: пересоздаётся при повороте, а опыт и таймлайн — нет; поворот виден в логе. */
    val screen = Screen { tracer.logPlain("↻ поворот: новый экран") }

    private val crashHandler = tracer.crashHandler()

    /**
     * SupervisorJob — падение одного опыта не отменяет scope целиком.
     * Main.immediate — стандарт для UI-кода (так устроен viewModelScope).
     */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + crashHandler)

    val scenarios: List<Scenario> = lesson.scenarios(LessonEnv(scope, tracer, screen, appContext))

    /** Страницы темы: стартовый экран и опыты, вкладки, прогресс по опытам. */
    val reader = PracticeReader(
        lesson = lesson.number,
        ids = scenarios.map { it.id },
        withoutTimeline = scenarios.filter { it.timeline == null }.map { it.id }.toSet(),
    )

    /** Кнопка опыта: шаг, «идёт», последний запуск — переживает поворот вместе с темой. */
    val control = ExperimentControl(this, reader)

    /**
     * Перед действием [action] опыта [scenario] — таймлайн по его [TimelineMode]. Вызывается сразу по нажатию, до [run]:
     * опыт, блокирующий main (`Thread.sleep`), иначе показал бы на время фриза таймлайн прошлого опыта.
     */
    override fun prepare(
        scenario: Scenario,
        action: Int,
    ) {
        if (action == 0) screen.clear()
        tracer.prepareFor(scenario.timeline?.mode ?: TimelineMode.SEPARATE, action, scenario.actions[action].label)
        tracer.logEnds = scenario.timeline?.logEnds == true
    }

    /** Действие [action] опыта; таймлайн к нему готовит [prepare]. */
    override fun run(scenario: Scenario, action: Int) {
        val step = scenario.actions[action]
        tracer.logRun(if (scenario.actions.size == 1) scenario.title else step.label)
        step.run()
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

/** Таймлайн и лог перед действием [action] опыта в режиме [mode]. */
internal fun Tracer.prepareFor(mode: TimelineMode, action: Int, label: String = "") {
    // Лог копит шаги опыта при любом режиме: «1000 потоков» и «1000 корутин» сравнивают по строкам лога
    when {
        action == 0 -> reset()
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

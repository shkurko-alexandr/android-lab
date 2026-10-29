package shkurko.lab.coroutines.core.lesson

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.job
import shkurko.lab.coroutines.core.trace.LaneStatus
import shkurko.lab.coroutines.core.trace.Tracer
import shkurko.lab.coroutines.core.trace.shortError

/**
 * Окружение экрана урока: свой CoroutineScope + Tracer.
 *
 * Это пример «самодельного» scope с жизненным циклом:
 * - создаётся при открытии экрана;
 * - [close] вызывается при уходе с экрана → все корутины урока отменяются.
 * На Android обычно вместо этого используют готовые viewModelScope / lifecycleScope (урок 17).
 */
class LessonRunner {

    val tracer = Tracer()

    private val crashHandler = tracer.crashHandler()

    /**
     * SupervisorJob — падение одного опыта не отменяет scope целиком.
     * Main.immediate — стандарт для UI-кода (так устроен viewModelScope).
     */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + crashHandler)

    /**
     * Перед действием [action] опыта [scenario] — таймлайн по его [TimelineMode]. Вызывается сразу по нажатию, до [run]:
     * опыт, блокирующий main (`Thread.sleep`), иначе показал бы на время фриза таймлайн прошлого опыта.
     */
    fun prepare(
        scenario: Scenario,
        action: Int,
    ) = tracer.prepareFor(scenario.timeline?.mode ?: TimelineMode.SEPARATE, action, scenario.actions[action].label)

    /** Действие [action] опыта; таймлайн к нему готовит [prepare]. */
    fun run(scenario: Scenario, action: Int = 0) {
        val step = scenario.actions[action]
        tracer.logPlain("▶ " + if (scenario.actions.size == 1) scenario.title else step.label)
        step.run()
    }

    /** Опыт ещё идёт — кнопка ждёт его конца (`docs/specs/practice.md`, правило 6). */
    fun isBusy(): Boolean = tracer.isBusy(scope.coroutineContext.job)

    /** Ушли со страницы идущего опыта: его корутины больше не нужны, scope остаётся рабочим. */
    fun stop() = scope.coroutineContext.cancelChildren()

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

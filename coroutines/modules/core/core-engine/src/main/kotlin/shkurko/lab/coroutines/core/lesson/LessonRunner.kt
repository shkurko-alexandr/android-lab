package shkurko.lab.coroutines.core.lesson

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import shkurko.lab.coroutines.core.trace.Tracer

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

    /**
     * Обработчик «необработанных» исключений. Без него упавшая корутина уронила бы приложение
     * (в уроке 7 разберём, когда он срабатывает, а когда — нет).
     */
    private val crashHandler = CoroutineExceptionHandler { context, error ->
        tracer.logPlain(
            "💥 CoroutineExceptionHandler поймал в \"${context[CoroutineName]?.name}\": $error",
            isError = true,
        )
    }

    /**
     * SupervisorJob — падение одного опыта не отменяет scope целиком.
     * Main.immediate — стандарт для UI-кода (так устроен viewModelScope).
     */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + crashHandler)

    /**
     * Перед действием [action] опыта [scenario] — таймлайн по его [TimelineMode]. Вызывается сразу по нажатию, до [run]:
     * опыт, блокирующий main (`Thread.sleep`), иначе показал бы на время фриза таймлайн прошлого опыта.
     */
    fun prepare(scenario: Scenario, action: Int) = tracer.prepareFor(scenario.timelineMode, action)

    /** Действие [action] опыта; таймлайн к нему готовит [prepare]. */
    fun run(scenario: Scenario, action: Int = 0) {
        val step = scenario.actions[action]
        tracer.logPlain("▶ " + if (scenario.actions.size == 1) scenario.title else step.label)
        step.run()
    }

    /** Отменить все запущенные корутины, но оставить scope живым — можно запускать снова. */
    fun cancelAll() {
        tracer.logPlain("■ scope.coroutineContext.cancelChildren()")
        scope.coroutineContext.cancelChildren()
    }

    /** Экран закрыт — scope больше не нужен. После cancel() запустить в нём ничего нельзя. */
    fun close() = scope.cancel()
}

/** Таймлайн перед действием [action] опыта в режиме [mode]. */
internal fun Tracer.prepareFor(mode: TimelineMode, action: Int) {
    when {
        action == 0 || mode == TimelineMode.SEPARATE -> reset()
        mode == TimelineMode.COMPARE -> restartAxis()
        else -> Unit
    }
}

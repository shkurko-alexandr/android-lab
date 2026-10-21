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
     * SupervisorJob — падение одного сценария не отменяет scope целиком.
     * Main.immediate — стандарт для UI-кода (так устроен viewModelScope).
     */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + crashHandler)

    fun run(scenario: Scenario) {
        if (scenario.clearTrace) tracer.reset()
        tracer.logPlain("▶ ${scenario.title}")
        scenario.action()
    }

    /** Отменить все запущенные корутины, но оставить scope живым — можно запускать снова. */
    fun cancelAll() {
        tracer.logPlain("■ scope.coroutineContext.cancelChildren()")
        scope.coroutineContext.cancelChildren()
    }

    /** Экран закрыт — scope больше не нужен. После cancel() запустить в нём ничего нельзя. */
    fun close() = scope.cancel()
}

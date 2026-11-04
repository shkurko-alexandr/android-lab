package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Concept

/**
 * Уроки 14–43 — ещё не сделаны, есть только составом в docs/LESSONS_PLAN.md («Модули 5–11»). Здесь — что каждый
 * вводит, чтобы граф проверял порядок разделов целиком. Понятия — в [PlannedConcepts].
 */
class PlannedLesson(val number: Int, val module: Int, val title: String, val introduces: List<Concept>)

/** План модулей 5–11: номер урока, модуль, название, что вводит. */
val plannedLessons: List<PlannedLesson> = with(PlannedConcepts) {
    listOf(
        PlannedLesson(14, 5, "Отмена — просьба", listOf(cooperativeCancellation, ensureActive)),
        PlannedLesson(
            15,
            5,
            "CancellationException и чистка",
            listOf(cancellationException, finallyCleanup, nonCancellable),
        ),
        PlannedLesson(16, 5, "Таймауты", listOf(timeout)),
        PlannedLesson(17, 5, "Дерево корутин", listOf(coroutineTree)),
        PlannedLesson(18, 6, "Ошибка идёт вверх", listOf(errorPropagation)),
        PlannedLesson(19, 6, "async и ошибки", listOf(asyncErrors)),
        PlannedLesson(20, 6, "SupervisorJob и CoroutineExceptionHandler", listOf(supervisorJob, exceptionHandler)),
        PlannedLesson(21, 7, "Точка приостановки и Continuation", listOf(continuation)),
        PlannedLesson(22, 7, "Колбэк → suspend изнутри", listOf(suspendCancellable)),
        PlannedLesson(23, 7, "Как корутина возвращается в поток", listOf(interceptor, immediate)),
        PlannedLesson(24, 7, "ThreadLocal и невидимые переключения", listOf(threadLocal)),
        PlannedLesson(25, 8, "Общее изменяемое состояние", listOf(sharedState)),
        PlannedLesson(26, 8, "Mutex и atomic", listOf(mutex, atomic)),
        PlannedLesson(27, 8, "Один поток и неизменяемые данные", listOf(confinement)),
        PlannedLesson(28, 9, "Холодный Flow", listOf(flow)),
        PlannedLesson(29, 9, "Операторы", listOf(flowOperators)),
        PlannedLesson(30, 9, "flowOn", listOf(flowOn)),
        PlannedLesson(31, 9, "Медленный коллектор", listOf(backpressure)),
        PlannedLesson(32, 9, "debounce и sample", listOf(debounce)),
        PlannedLesson(33, 9, "Комбинирование", listOf(combining)),
        PlannedLesson(34, 9, "Ошибки и retry", listOf(flowErrors)),
        PlannedLesson(35, 9, "StateFlow", listOf(stateFlow)),
        PlannedLesson(36, 9, "SharedFlow, stateIn и shareIn", listOf(sharedFlow)),
        PlannedLesson(37, 9, "callbackFlow", listOf(callbackFlow)),
        PlannedLesson(38, 10, "Жизненный цикл", listOf(repeatOnLifecycle)),
        PlannedLesson(39, 10, "Мини-фича «поиск»", emptyList()),
        PlannedLesson(40, 10, "WorkManager", listOf(workManager)),
        PlannedLesson(41, 11, "runTest и виртуальное время", listOf(runTest)),
        PlannedLesson(42, 11, "Диспетчеры в тестах", listOf(testDispatchers)),
        PlannedLesson(43, 11, "Turbine", listOf(turbine)),
    )
}

/** Названия модулей плана — для графа курса. */
val plannedModuleTitles: Map<Int, String> = mapOf(
    5 to "Отмена",
    6 to "Ошибки",
    7 to "Под капотом",
    8 to "Общие данные",
    9 to "Flow",
    10 to "Android",
    11 to "Тестирование",
)

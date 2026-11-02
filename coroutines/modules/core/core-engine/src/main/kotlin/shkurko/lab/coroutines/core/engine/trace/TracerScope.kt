package shkurko.lab.coroutines.core.engine.trace

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob

/**
 * Scope, в котором идут опыты, — как lifecycleScope: SupervisorJob (падение одного опыта не отменяет остальные),
 * Main.immediate и обработчик, который пишет необработанную ошибку в лог.
 */
fun Tracer.uiScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + crashHandler())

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
 * Идёт ли опыт на обычных потоках (`Experiment.plainThreads`): их не видно ни в дорожках, ни в scope. Идёт, пока
 * какой-то поток занят ([Tracer.threadBusy], [Tracer.threadComputes]), и ещё [THREAD_GAP_MS] после — пауза между
 * задачами одного потока;
 * а первые [THREAD_START_MS] после запуска ([sinceRunMs] — сколько прошло) — пока потоки стартуют.
 */
fun Tracer.isThreadWorkBusy(sinceRunMs: Long): Boolean {
    if (sinceRunMs < THREAD_START_MS) return true
    val work = snapshot.value.threadWork
    val lastEnd = work.maxOfOrNull { it.endMs ?: return true } ?: return false
    return now() - lastEnd < THREAD_GAP_MS
}

const val THREAD_START_MS = 300L
const val THREAD_GAP_MS = 100L

/**
 * Обработчик «необработанных» исключений scope экрана: пишет ошибку в лог. Без него упавшая корутина уронила бы
 * приложение (в уроке 7 разберём, когда он срабатывает, а когда — нет).
 */
fun Tracer.crashHandler(): CoroutineExceptionHandler = CoroutineExceptionHandler { context, error ->
    logPlain(
        "💥 CoroutineExceptionHandler поймал в \"${context[CoroutineName]?.name ?: "без имени"}\": ${shortError(
            error,
        )}",
        isError = true,
    )
}

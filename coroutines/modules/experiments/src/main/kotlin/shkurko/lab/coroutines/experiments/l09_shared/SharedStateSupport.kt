package shkurko.lab.coroutines.experiments.l09_shared

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 9: подставки для опытов. Смотреть не обязательно.

/** Сервер токенов для опытов: `api.token()` в коде опыта. Отвечает через [TOKEN_MS]. */
val Tracer.api: TokenApi get() = TokenApi(this)

/** Сколько сервер выдаёт токен. */
const val TOKEN_MS = 500L

/** Запрос токена — на таймлайне приостановка с подписью «api.token()». */
class TokenApi(private val tracer: Tracer) {
    suspend fun token(): String {
        tracer.pause(TOKEN_MS, "api.token()")
        return "token"
    }
}

/** 4 корутины «filter-1…4» на Default с одной и той же работой — по 10 фото каждая. */
fun Tracer.workers(
    scope: CoroutineScope,
    work: suspend () -> Unit,
): List<Job> = List(4) { i ->
    scope.launch(Dispatchers.Default + name("filter-${i + 1}")) {
        watch()
        work()
    }
}

/** Когда все закончат — итог в лог. */
fun Tracer.report(
    scope: CoroutineScope,
    jobs: List<Job>,
    value: () -> Int,
) = scope.launch {
    jobs.joinAll()
    logPlain("ожидали 40, получили ${value()}")
}

/** Писатель ленты на своём потоке: три поста по одному раз в 150ms, пока читатель обходит ленту. */
fun Tracer.writer(
    scope: CoroutineScope,
    add: (String) -> Unit,
) = scope.launch(Dispatchers.Default + name("writer")) {
    watch()
    repeat(3) { i ->
        pause(150)
        add("новый $i")
        log("добавил пост")
    }
}

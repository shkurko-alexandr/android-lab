package shkurko.lab.coroutines.experiments.l09_shared

import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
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

/** 4 корутины «filter-1…4» на [dispatcher] с одной и той же работой. */
fun Tracer.workers(
    scope: CoroutineScope,
    dispatcher: CoroutineDispatcher,
    work: suspend () -> Unit,
): List<Job> = List(4) { i ->
    scope.launch(dispatcher + name("filter-${i + 1}")) {
        watch()
        work()
    }
}

/** Когда все закончат — итог в лог: ждали [expected]. */
fun Tracer.logTotal(
    scope: CoroutineScope,
    jobs: List<Job>,
    expected: Int = 40,
    value: () -> Int,
) = scope.launch {
    jobs.joinAll()
    logPlain("ожидали ${spaced(expected)}, получили ${spaced(value())}")
}

/** Загрузка ленты на IO: три поста по одному раз в 150ms, пока экран рисует ленту. */
fun Tracer.loader(
    scope: CoroutineScope,
    add: (String) -> Unit,
) = scope.launch(Dispatchers.IO + name("loader")) {
    watch()
    repeat(3) { i ->
        pause(150)
        add("новый $i")
        log("добавил пост")
    }
}

/** Отрисовка поста: 100ms работы на главном потоке. */
suspend fun Tracer.draw(post: String) {
    check(post.isNotEmpty())
    cpuWork(DRAW_MS)
}

private const val DRAW_MS = 100L

/** 4000000 → «4 000 000»: так большое число читается с телефона. Пробел неразрывный — число не рвётся. */
private fun spaced(number: Int): String = "%,d".format(Locale.ROOT, number).replace(',', '\u00A0')

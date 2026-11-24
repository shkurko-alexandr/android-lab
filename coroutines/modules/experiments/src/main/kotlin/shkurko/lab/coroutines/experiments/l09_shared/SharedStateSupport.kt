package shkurko.lab.coroutines.experiments.l09_shared

import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 9: подставки для опытов. Смотреть не обязательно.

/** Сервер токенов для опытов: `api.token()` в коде опыта. Отвечает через [TOKEN_MS]. */
val Tracer.api: TokenApi get() = TokenApi(this)

/** Сколько сервер выдаёт токен. */
const val TOKEN_MS = 500L

/** Сервер для опытов: токен, отправка фото и курс валюты — на таймлайне приостановки «api.token()» и т. п. */
class TokenApi(private val tracer: Tracer) {
    suspend fun token(): String {
        tracer.pause(TOKEN_MS, "api.token()")
        return "token"
    }

    suspend fun upload() {
        tracer.pause(UPLOAD_MS, "api.upload()")
    }

    /** Сколько рублей за доллар: 90. */
    suspend fun rate(): Int {
        tracer.pause(RATE_MS, "api.rate()")
        return 90
    }

    private companion object {
        const val UPLOAD_MS = 1_000L
        const val RATE_MS = 1_000L
    }
}

/**
 * `mutex.withLock` в опытах темы: ожидание замка видно на таймлайне пунктиром «lock». Сам `Mutex` трассировке
 * не сообщает, что корутина ждёт, и ждущая рисовалась бы сплошной полосой «работает». Опыты открывают этот
 * класс через `with`, и его `withLock` выигрывает у библиотечного — код на вкладке «Код» тот же.
 */
class LockTrace(private val tracer: Tracer) {
    suspend fun <T> Mutex.withLock(action: suspend () -> T): T {
        tracer.suspended("lock") { lock() }
        try {
            return action()
        } finally {
            unlock()
        }
    }
}

/** 4 корутины «test-1…4» стресс-теста на [dispatcher] с одной и той же работой. */
fun ExperimentEnv.workers(
    dispatcher: CoroutineDispatcher,
    work: suspend () -> Unit,
): List<Job> = List(4) { i ->
    scope.launch(dispatcher + name("test", i)) {
        tracer.watch()
        work()
    }
}

/** Когда все закончат — итог в лог: сколько дошло из [expected]. */
fun ExperimentEnv.logTotal(
    jobs: List<Job>,
    expected: Int,
    value: () -> Int,
) = scope.launch {
    jobs.joinAll()
    tracer.logPlain("получили ${spaced(value())} из ${spaced(expected)}")
}

/** Экран корзины: корутина «screen» на главном потоке пять раз через 300ms пишет в лог сумму из [show]. */
fun ExperimentEnv.screen(show: () -> String) = scope.launch(name("screen")) {
    tracer.watch()
    repeat(SCREEN_FRAMES) {
        tracer.log("сумма ${show()}")
        tracer.pause(SCREEN_MS)
    }
}

private const val SCREEN_FRAMES = 5
private const val SCREEN_MS = 300L

/** 4000000 → «4 000 000»: так большое число читается с телефона. Пробел неразрывный — число не рвётся. */
private fun spaced(number: Int): String = "%,d".format(Locale.ROOT, number).replace(',', '\u00A0')

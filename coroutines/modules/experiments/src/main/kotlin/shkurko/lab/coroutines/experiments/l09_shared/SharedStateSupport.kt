package shkurko.lab.coroutines.experiments.l09_shared

import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 9: подставки для опытов. Смотреть не обязательно.

/** Сервер токенов для опытов: `api.token()` в коде опыта. Отвечает через [TOKEN_MS]. */
val Tracer.api: TokenApi get() = TokenApi(this)

/** Сколько сервер выдаёт токен. */
const val TOKEN_MS = 500L

/** Сервер отправки фото: токен и сама отправка — на таймлайне приостановки «api.token()», «api.upload()». */
class TokenApi(private val tracer: Tracer) {
    suspend fun token(): String {
        tracer.pause(TOKEN_MS, "api.token()")
        return "token"
    }

    suspend fun upload() {
        tracer.pause(UPLOAD_MS, "api.upload()")
    }

    private companion object {
        const val UPLOAD_MS = 1_000L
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
fun Tracer.workers(
    scope: CoroutineScope,
    dispatcher: CoroutineDispatcher,
    work: suspend () -> Unit,
): List<Job> = List(4) { i ->
    scope.launch(dispatcher + name("test-${i + 1}")) {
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

/** Настройки с сервера: два размера сжатия, обновление переключает их без остановки. */
val HD = PhotoSize(1920, 1080)
val SD = PhotoSize(1280, 720)

/**
 * Обновления настроек с сервера: корутина «server» на Default раз за разом кладёт то [HD], то [SD], пока её
 * не остановит [uploads]. Вплотную, как стресс-тест: смесь, редкая у пользователя, видна за секунду.
 */
fun Tracer.serverUpdates(
    scope: CoroutineScope,
    apply: (PhotoSize) -> Unit,
): Job = scope.launch(Dispatchers.Default + name("server")) {
    watch()
    while (isActive) {
        apply(HD)
        apply(SD)
    }
}

/**
 * Отправки «test-1…4» на Default: каждая миллион раз читает размер через [read] и считает смеси — ширину от одного
 * размера, высоту от другого (1920×720). Когда закончат — остановить [updates] и записать итог в лог.
 */
fun Tracer.uploads(
    scope: CoroutineScope,
    updates: Job,
    read: () -> PhotoSize,
) = scope.launch {
    val mixed = AtomicInteger()
    workers(scope, Dispatchers.Default) {
        repeat(READS / 4) {
            val size = read()
            if (size != HD && size != SD) mixed.incrementAndGet()
        }
    }.joinAll()
    updates.cancel()
    logPlain("смесей: ${spaced(mixed.get())} из ${spaced(READS)}")
}

/** Сколько раз все четыре отправки читают настройки. */
private const val READS = 4_000_000

/** 4000000 → «4 000 000»: так большое число читается с телефона. Пробел неразрывный — число не рвётся. */
private fun spaced(number: Int): String = "%,d".format(Locale.ROOT, number).replace(',', '\u00A0')

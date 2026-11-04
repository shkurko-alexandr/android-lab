package shkurko.lab.coroutines.experiments.l01_suspend

import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import kotlinx.coroutines.suspendCancellableCoroutine

// Урок 1: что изучаем. Эту логику проверяют тесты (src/test/.../l01_suspend), опыты экрана — в SuspendExperiments.kt.

/**
 * «Дверной звонок» — самый простой способ «потрогать» Continuation руками.
 *
 * awaitGuest() приостанавливает корутину и СОХРАНЯЕТ её продолжение (Continuation) в поле.
 * ring() вызывает continuation.resume(...) — и корутина продолжается с того же места.
 *
 * Важно: suspendCoroutine НЕ реагирует на отмену (опыт «Отмена и suspend»). Используется только на main-потоке.
 */
class Doorbell {
    private var waiting: Continuation<String>? = null

    suspend fun awaitGuest(): String =
        suspendCoroutine { continuation ->
            // уснула; продолжение — у нас
            waiting = continuation
        }

    /** @return false, если никто не ждёт */
    fun ring(guest: String): Boolean {
        val next = waiting ?: return false
        waiting = null
        // разбудить корутину, отдать значение
        next.resume(guest)
        return true
    }
}

/**
 * Мост «колбэк → suspend». Это главный приём для интеграции с любым callback-API.
 *
 * suspendCancellableCoroutine (а не suspendCoroutine!):
 *  - корутина отменяется сразу, не дожидаясь колбэка;
 *  - через invokeOnCancellation можно отменить сам запрос.
 */
suspend fun LegacyWeatherApi.loadAwait(
    city: String,
): String =
    suspendCancellableCoroutine { cont ->
        val call = load(
            city = city,
            onSuccess = { cont.resume(it) },
            onError = cont::resumeWithException,
        )
        cont.invokeOnCancellation {
            call.cancel()
        }
    }

/**
 * Плохо: тот же мост на suspendCoroutine. Отмену не слышит — корутина ждёт колбэк до конца,
 * а запрос не прерывается: отменить его некому.
 */
suspend fun LegacyWeatherApi.loadPlain(
    city: String,
): String =
    suspendCoroutine { cont ->
        load(
            city = city,
            onSuccess = { cont.resume(it) },
            onError = cont::resumeWithException,
        )
    }

/** Отменяемый запрос из «старого» API. */
fun interface Call {
    fun cancel()
}

/** Типичный «старый» API на колбэках — так устроены многие SDK. */
interface LegacyWeatherApi {
    fun load(
        city: String,
        onSuccess: (String) -> Unit,
        onError: (Throwable) -> Unit,
    ): Call
}

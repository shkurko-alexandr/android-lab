package shkurko.lab.coroutines.lessons.l01_suspend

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
 * Важно: suspendCoroutine НЕ реагирует на отмену (опыт «Звонок: Continuation»). Используется только на main-потоке.
 */
class Doorbell {
    private var waiting: Continuation<String>? = null

    suspend fun awaitGuest(): String = suspendCoroutine { continuation ->
        waiting = continuation // корутина «уснула», а её продолжение лежит у нас в руках
    }

    /** @return false, если никто не ждёт */
    fun ring(guest: String): Boolean {
        val continuation = waiting ?: return false
        waiting = null
        continuation.resume(guest) // «разбудить» корутину и отдать ей значение
        return true
    }
}

/** Отменяемый запрос из «старого» API. */
fun interface Call {
    fun cancel()
}

/** Типичный «старый» API на колбэках — так устроены многие SDK. */
interface LegacyWeatherApi {
    fun load(city: String, onSuccess: (String) -> Unit, onError: (Throwable) -> Unit): Call
}

/**
 * Мост «колбэк → suspend». Это главный приём для интеграции с любым callback-API.
 *
 * suspendCancellableCoroutine (а не suspendCoroutine!):
 *  - корутина отменяется сразу, не дожидаясь колбэка;
 *  - через invokeOnCancellation можно отменить сам запрос.
 */
suspend fun LegacyWeatherApi.loadAwait(city: String): String = suspendCancellableCoroutine { continuation ->
    val call = load(
        city = city,
        onSuccess = { weather -> continuation.resume(weather) },
        onError = { error -> continuation.resumeWithException(error) },
    )
    continuation.invokeOnCancellation { call.cancel() }
}

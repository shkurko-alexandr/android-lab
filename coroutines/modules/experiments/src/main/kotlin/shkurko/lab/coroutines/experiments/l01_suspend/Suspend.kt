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
 * Важно: suspendCoroutine НЕ реагирует на отмену (это умеет suspendCancellableCoroutine). Используется только на
 * main-потоке.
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
 * Диалог «Сохранить черновик?» как suspend-функция: [ask] приостанавливает корутину и кладёт её Continuation в поле,
 * [answer] будит её ответом. Как и [Doorbell], на suspendCoroutine: отмену не слышит (урок о мосте это чинит).
 */
class SaveDialog {
    private var waiting: Continuation<Boolean>? = null

    suspend fun ask(): Boolean =
        suspendCoroutine { cont ->
            waiting = cont // корутина спит
        }

    fun answer(yes: Boolean) {
        waiting?.resume(yes)
        waiting = null
    }
}

/**
 * Мост «колбэк → suspend» к старому SDK облака. Главный приём для любого API на колбэках.
 *
 * suspendCancellableCoroutine (а не suspendCoroutine):
 *  - отменённая корутина выходит сразу, не дожидаясь колбэка;
 *  - invokeOnCancellation прерывает сам запрос.
 */
suspend fun loadPhoto(
    cloud: Cloud,
    id: String,
): String =
    suspendCancellableCoroutine { c ->
        val call = cloud.load(
            id,
            onDone = { c.resume(it) },
            onError = {
                c.resumeWithException(it)
            },
        )
        c.invokeOnCancellation { call.cancel() }
    }

/**
 * Плохо: тот же мост на suspendCoroutine. Отмену не слышит — корутина ждёт колбэк до конца,
 * а запрос не прерывается: отменить его некому.
 */
suspend fun Cloud.loadPhotoPlain(
    id: String,
): String =
    suspendCoroutine { c ->
        load(
            id,
            { c.resume(it) },
            { c.resumeWithException(it) },
        )
    }

/** Отменяемый запрос старого SDK. */
fun interface Call {
    fun cancel()
}

/** Старый SDK облака на колбэках — так устроены многие SDK: ответ или ошибка приходят на его потоке. */
interface Cloud {
    fun load(
        id: String,
        onDone: (String) -> Unit,
        onError: (Throwable) -> Unit,
    ): Call
}

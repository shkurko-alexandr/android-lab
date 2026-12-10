package shkurko.lab.coroutines.experiments.l20_testing

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Урок 20: код, который тестируем. Тесты — src/test/.../l20_testing, опыты экрана — в TestingExperiments.kt.

/** Долгая операция: 10s ожидания — в тесте с виртуальным временем она мгновенная. */
suspend fun slowSum(a: Int, b: Int): Int {
    delay(10_000)
    return a + b
}

/** Два напоминания: через 1 и через 2s. */
fun CoroutineScope.reminders(
    show: (String) -> Unit,
) {
    launch {
        show("1s ждёт")
        delay(1_000)
        show("напоминание 1s")
    }
    launch {
        show("2s ждёт")
        delay(2_000)
        show("напоминание 2s")
    }
}

/** Бесконечный тикер — без backgroundScope тест ждал бы его вечно. */
fun ticker(): Flow<Int> =
    flow {
        var i = 0
        while (true) {
            delay(1_000)
            emit(++i)
        }
    }

/** Счётчик со StateFlow — как простая ViewModel. */
class Counter {
    val count: StateFlow<Int>
        field = MutableStateFlow(0)

    fun increment() {
        count.value++
    }
}

/**
 * Репозиторий с диспетчером-параметром: в приложении — IO, в тесте — тестовый на планировщике runTest, и тогда
 * его delay тоже виртуальный.
 */
class ProfileRepository(
    private val dispatcher: CoroutineDispatcher =
        Dispatchers.IO,
) {
    suspend fun load(): String =
        withContext(dispatcher) {
            delay(1_000) // сеть
            "профиль"
        }
}

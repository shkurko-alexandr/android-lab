package shkurko.lab.coroutines.experiments.l20_testing

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Урок 20: код, который тестируем. Тесты — src/test/.../l20_testing, опыты экрана — в TestingExperiments.kt.

/** Долгая операция: 10 с ожидания — в тесте с виртуальным временем она мгновенная. */
suspend fun slowSum(a: Int, b: Int): Int {
    delay(10_000)
    return a + b
}

/** Два напоминания: через 1 и через 2 с. */
fun CoroutineScope.reminders(
    show: (String) -> Unit,
) {
    launch {
        delay(1_000)
        show("напоминание 1 с")
    }
    launch {
        delay(2_000)
        show("напоминание 2 с")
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
    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> =
        _count.asStateFlow()

    fun increment() {
        _count.value++
    }
}

/**
 * Репозиторий с диспетчером-параметром: в приложении — IO, в тесте — тестовый на планировщике runTest, и тогда
 * его delay тоже виртуальный.
 */
class ProfileRepository(
    private val io: CoroutineDispatcher =
        Dispatchers.IO,
) {
    suspend fun load(): String =
        withContext(io) {
            delay(1_000) // сеть
            "профиль"
        }
}

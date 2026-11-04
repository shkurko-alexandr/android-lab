package shkurko.lab.coroutines.experiments.l04_dispatchers

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Урок 4: что изучаем. Эту логику проверяют тесты (src/test/.../l04_dispatchers), опыты экрана — в DispatchersExperiments.kt.

/**
 * Диспетчеры передаём параметром, а не пишем Dispatchers.IO внутри классов.
 * Зачем: в тестах можно подставить тестовый диспетчер и управлять временем (см. урок 4 и тесты).
 */
interface DispatcherProvider {
    val main: CoroutineDispatcher
    val default: CoroutineDispatcher
    val io: CoroutineDispatcher
}

object DefaultDispatchers : DispatcherProvider {
    override val main: CoroutineDispatcher = Dispatchers.Main
    override val default: CoroutineDispatcher = Dispatchers.Default
    override val io: CoroutineDispatcher = Dispatchers.IO
}

/**
 * Пример main-safe класса: сам решает, на каком диспетчере выполнять каждую часть работы.
 * Вызывающий код (например, ViewModel на main) просто пишет `generator.generate(path)`.
 *
 * Диспетчеры приходят снаружи (DispatcherProvider) → в тестах подставим тестовый.
 */
class ReportGenerator(private val dispatchers: DispatcherProvider) {

    suspend fun generate(fileContent: () -> String): String {
        val raw = withContext(dispatchers.io) { fileContent() } // блокирующее чтение — на IO
        return withContext(dispatchers.default) {
            // вычисления — на Default
            raw.lines().filter { it.isNotBlank() }.joinToString(" | ") { it.trim().uppercase() }
        }
    }
}

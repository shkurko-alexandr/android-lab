package shkurko.lab.coroutines.experiments.l02_builders

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

// Урок 2: что изучаем. Эту логику проверяют тесты (src/test/.../l02_builders), опыты экрана — в BuildersExperiments.kt.

data class Dashboard(val user: String, val orders: List<String>)

/** Два запроса по очереди: время = сумма (1 с + 1 с). */
suspend fun loadDashboardSequential(
    api: FakeShopApi,
): Dashboard {
    val user = api.user()
    val orders = api.orders()
    return Dashboard(user, orders)
}

/**
 * Два запроса параллельно: время = максимум (1 с).
 * coroutineScope создаёт «рамку»: функция не вернётся, пока не закончатся оба async,
 * а если один упадёт — второй будет отменён (structured concurrency, урок 5).
 */
suspend fun loadDashboardParallel(
    api: FakeShopApi,
): Dashboard = coroutineScope {
    val user = async(CoroutineName("user")) {
        api.user()
    }
    val list = async(CoroutineName("orders")) {
        api.orders()
    }
    Dashboard(user.await(), list.await())
}

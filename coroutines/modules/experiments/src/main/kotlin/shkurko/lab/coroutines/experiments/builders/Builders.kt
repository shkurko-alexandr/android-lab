package shkurko.lab.coroutines.experiments.builders

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

// Что изучаем. Эту логику проверяют тесты (src/test/.../builders), опыты экрана — в BuildersExperiments.kt.

data class Dashboard(val user: String, val orders: List<String>)

/** Два запроса по очереди: время = сумма (1s + 1s). */
suspend fun loadDashboardSequential(
    api: FakeShopApi,
): Dashboard {
    val user = api.user()
    val orders = api.orders()
    return Dashboard(user, orders)
}

/**
 * Два запроса параллельно: время = максимум (1s).
 * coroutineScope создаёт «рамку»: функция не вернётся, пока не закончатся оба async,
 * а если один упадёт — второй будет отменён (structured concurrency, тема structured).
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

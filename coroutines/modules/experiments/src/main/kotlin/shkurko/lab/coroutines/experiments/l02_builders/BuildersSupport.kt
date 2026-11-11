package shkurko.lab.coroutines.experiments.l02_builders

import java.io.IOException
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 2: подставки для опытов (фейковые API, замеры). Смотреть не обязательно.

/**
 * Фейковый «сетевой» API с задержками. Вместо сети — delay, поэтому:
 *  - приложение работает без интернета;
 *  - в тестах (runTest) задержки проходят мгновенно, в виртуальном времени.
 *
 * Каждый вызов делает tracer.watch() — корутина, которая его вызвала, сразу появится на таймлайне.
 */
class FakeShopApi(private val tracer: Tracer, private val latencyMs: Long = 1000) {
    suspend fun user(): String = call("getUser", "Алиса")

    suspend fun orders(): List<String> = call("getOrders", listOf("#101", "#102"))

    /** Аватар и заказы по номеру пользователя — два запроса, которые не зависят друг от друга. */
    suspend fun avatar(userId: Int): String = call("getAvatar", "avatar-$userId.png")

    suspend fun orders(userId: Int): List<String> = call("getOrders", listOf("#${userId}01", "#${userId}02"))

    /** Заказы без сети: запрос падает на полпути с IOException. */
    suspend fun ordersOffline(): List<String> {
        tracer.watch()
        tracer.log("→ getOrders: запрос")
        tracer.pause(latencyMs / 2, "getOrders")
        throw IOException("нет сети")
    }

    suspend fun recommendations(): List<String> = call("getRecommendations", listOf("книга", "чай"), latencyMs * 3 / 2)

    private suspend fun <T> call(name: String, result: T, ms: Long = latencyMs): T {
        tracer.watch()
        tracer.log("→ $name: запрос")
        tracer.pause(ms, name)
        tracer.log("← $name: ответ")
        return result
    }
}

package shkurko.lab.coroutines.lessons.l02_builders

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

    suspend fun recommendations(): List<String> = call("getRecommendations", listOf("книга", "чай"), latencyMs * 3 / 2)

    private suspend fun <T> call(name: String, result: T, ms: Long = latencyMs): T {
        tracer.watch()
        tracer.log("→ $name: запрос")
        tracer.pause(ms, name)
        tracer.log("← $name: ответ")
        return result
    }
}

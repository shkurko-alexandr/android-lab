package shkurko.lab.coroutines.theory.content.deep

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Механика корутин без деталей реализации: как функция приостанавливается и продолжается.
 */
val coroutinesInsideTopic = TheoryTopic(
    title = "Как устроены корутины",
    subtitle = "точки приостановки, Continuation, конечный автомат",
    cards = listOf(
        TheoryCard(
            title = "Suspension point",
            subtitle = "точка приостановки",
            definition = "Вызов suspend-функции, на котором корутина может «уснуть»: delay, await, withContext…\n" +
                "В Android Studio такие строки отмечены значком слева. Только здесь корутина отпускает поток " +
                "и замечает отмену.",
            analogy = "Остановки автобуса: выйти можно только на них, а не на ходу.",
            code = """
                launch {
                    val user = api.user()   // ⤵ уснёт
                    val text = format(user) // обычный
                    delay(100)              // ⤵ уснёт
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "Тонкие серые полосы на таймлайне — корутина стоит в точке приостановки"),
                lesson(6, "Почему отмена срабатывает только в точках приостановки"),
            ),
        ),
        TheoryCard(
            title = "Continuation",
            subtitle = "продолжение",
            definition = "Объект «что делать дальше»: номер шага и локальные переменные.\n" +
                "При приостановке корутина отдаёт свою Continuation тому, кто её разбудит вызовом resume().",
            analogy = "Закладка плюс записка «на чём остановился и что было в руках».",
            code = """
                suspend fun awaitClick() =
                    suspendCancellableCoroutine { cont ->
                        button.setOnClickListener {
                            cont.resume(Unit)
                        }
                    }
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "«Continuation: ждём звонка», затем «Позвонить (resume)»: ты сам будишь корутину"),
            ),
        ),
        TheoryCard(
            title = "CPS / State machine",
            subtitle = "передача продолжений / конечный автомат",
            definition = "Компилятор добавляет каждой suspend-функции скрытый параметр Continuation " +
                "(continuation-passing style) и режет тело на шаги по точкам приостановки.\n" +
                "JVM ничего не знает о корутинах — всё делает компилятор Kotlin.",
            analogy = "Рецепт с пронумерованными шагами: вернулся на кухню, глянул номер и продолжил.",
            code = """
                // suspend fun f(): Int  превращается в
                fun f(cont: Continuation<Int>): Any?
                // Any? = результат или COROUTINE_SUSPENDED
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "Playground L01: машина состояний, написанная вручную, — то, что генерирует компилятор"),
            ),
        ),
    ),
)

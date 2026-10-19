package shkurko.lab.coroutines.theory.content.pitfalls

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Честно о минусах инструмента: что приходится принять, выбирая корутины и Flow.
 * Конкретные ошибки — в следующих темах раздела.
 */
val downsidesTopic = TheoryTopic(
    id = "downsides",
    title = "Минусы",
    subtitle = "что приходится принять, выбирая корутины и Flow",
    cards = listOf(
        TheoryCard(
            id = "suspend-zarazhaet-kod",
            title = "suspend \"заражает\" код",
            subtitle = "цветные функции",
            definition = "`suspend`-функцию можно вызвать только из корутины или другой `suspend`-функции.\n" +
                "Сделал `suspend` функцию внизу — менять приходится всю цепочку вызовов вверх. " +
                "Особенно больно при миграции старого кода.",
            analogy = "Новый формат розетки: менять приходится все вилки в доме.",
            code = """
                suspend fun load(): User
                fun onClick() {
                    load() // ✗ не компилируется
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "suspend vs обычная функция: кто кого может вызвать"),
            ),
        ),
        TheoryCard(
            id = "obrezannye-stack-traces",
            title = "Обрезанные stack traces",
            subtitle = "не видно, кто вызвал",
            definition = "После приостановки корутина продолжается из очереди диспетчера: " +
                "в стеке нет кода, который её запустил.\n" +
                "Помогают debug-режим, stacktrace recovery и CoroutineName — см. \"Отладку\".",
            analogy = "Записка без обратного адреса: что случилось — видно, кто прислал — нет.",
            code = """
                at Repo.load(Repo.kt:12)
                at DispatchedTask.run(...)
                // а кто вызвал load — не видно
            """.trimIndent(),
        ),
        TheoryCard(
            id = "otmena-tolko-kooperativnaya",
            title = "Отмена только кооперативная",
            subtitle = "корутину нельзя \"убить\"",
            definition = "Корутина остановится, только если сама проверит отмену: " +
                "в точке приостановки или через `ensureActive`.\n" +
                "Сторонний блокирующий код после `cancel()` может работать до конца.",
            analogy = "Гостя можно попросить уйти, но не вынести силой.",
            lessons = listOf(
                lesson(6, "CPU-цикл без проверок не останавливается"),
            ),
        ),
        TheoryCard(
            id = "nevidimye-pereklyucheniya-potokov",
            title = "Невидимые переключения потоков",
            subtitle = "код один, потоки разные",
            definition = "Код читается как последовательный, но после каждой точки приостановки " +
                "поток может смениться.\n" +
                "Всё, что привязано к потоку (ThreadLocal, `synchronized`, Looper), ломается незаметно.",
            analogy = "Эстафета: дистанция одна, а бегуны разные.",
            code = """
                log(threadName) // worker-1
                delay(10)
                log(threadName) // worker-4
            """.trimIndent(),
            lessons = listOf(
                lesson(3, "ThreadLocal теряется после смены потока"),
            ),
        ),
        TheoryCard(
            id = "holodnost-flow-ne-vidna",
            title = "Холодность Flow не видна",
            subtitle = "сколько раз выполнится источник?",
            definition = "По типу Flow<T> не понять, холодный он или горячий.\n" +
                "Холодный выполняется заново для каждого `collect`, горячий — один на всех. " +
                "Ошибёшься — получишь двойные запросы или потерянные события.",
            analogy = "Кино по запросу или прямой эфир: по афише не различить.",
            lessons = listOf(
                lesson(15, "Холодный и горячий источник с двумя подписчиками"),
            ),
        ),
        TheoryCard(
            id = "korutiny-ne-dayut-potokobezopasnosti",
            title = "Корутины не дают потокобезопасности",
            subtitle = "параллельность никуда не делась",
            definition = "Корутины на Default и IO выполняются в разных потоках одновременно.\n" +
                "Общие изменяемые данные по-прежнему требуют Mutex, атомиков или одного потока " +
                "(`limitedParallelism(1)`).",
            analogy = "Удобный календарь не мешает двум людям записаться на одно время.",
            lessons = listOf(
                lesson(9, "Гонка за общий счётчик и три способа её починить"),
            ),
        ),
    ),
)

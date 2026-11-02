package shkurko.lab.coroutines.theory.content.coroutines

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Главное ожидание, которое корутины не оправдывают, → цена для кода и отладки.
 */
val coroutinesDownsidesTopic = TheoryTopic(
    id = "coroutines-downsides",
    title = "Минусы",
    subtitle = "что приходится принять, выбирая корутины",
    about = "Чем приходится платить за корутины — честно о минусах.",
    cards = listOf(
        TheoryCard(
            id = "coroutines-not-thread-safe",
            title = "Корутины не дают потокобезопасности",
            subtitle = "параллельность никуда не делась",
            definition = "Корутины на Default и IO выполняются в разных потоках одновременно.\n" +
                "Общие изменяемые данные по-прежнему требуют Mutex, атомиков или одного потока " +
                "(`limitedParallelism(1)`).",
            analogy = "Удобный календарь не мешает двум людям записаться на одно время.",
            experiments = listOf(
                experimentTopic(9, "Гонка за общий счётчик и три способа её починить"),
            ),
        ),
        TheoryCard(
            id = "suspend-is-contagious",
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
            experiments = listOf(
                experimentTopic(1, "suspend vs обычная функция: кто кого может вызвать"),
            ),
        ),
        TheoryCard(
            id = "invisible-thread-switches",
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
            experiments = listOf(
                experimentTopic(3, "ThreadLocal теряется после смены потока"),
                experimentTopic(9, "\"Mutex против lock\": почему synchronized не дружит с suspend"),
            ),
        ),
        TheoryCard(
            id = "truncated-stack-traces",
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
    ),
)

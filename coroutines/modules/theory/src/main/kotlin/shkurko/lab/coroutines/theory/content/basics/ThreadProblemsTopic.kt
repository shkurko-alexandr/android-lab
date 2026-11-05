package shkurko.lab.coroutines.theory.content.basics

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Что ломается, когда потоков несколько → как защищаются → во что обходится защита.
 */
val threadProblemsTopic = TheoryTopic(
    id = "thread-problems",
    title = "Проблемы потоков",
    subtitle = "гонки, блокировки, голодание",
    about = "Что ломается, когда потоков несколько: гонки, взаимные блокировки, голодание.",
    cards = listOf(
        TheoryCard(
            id = "race-condition",
            title = "Race Condition",
            subtitle = "состояние гонки",
            definition = "Общие изменяемые данные (счётчик, список, кеш), которые меняют несколько потоков, — " +
                "главный источник багов.\n" +
                "Результат зависит от того, кто \"успел\" первым: count++ — это три шага (прочитать, прибавить, " +
                "записать), и одно прибавление может потеряться.\n" +
                "Лучше всего — вообще не делить изменяемые данные.",
            analogy = "Двое одновременно берут последний йогурт, и каждый уверен, что он его.",
            code = """
                // поток A: читает 5   поток B: читает 5
                // поток A: пишет 6    поток B: пишет 6
                // два раза ++, а итог +1
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(9, "Гонка на count++ и три способа её починить"),
            ),
        ),
        TheoryCard(
            id = "lock-critical-section",
            title = "Lock / Critical Section",
            subtitle = "блокировка / критическая секция",
            definition = "Критическая секция — участок кода, который в один момент выполняет только один поток.\n" +
                "Её защищают блокировкой: `synchronized` (в Kotlin это функция, а не ключевое слово) или " +
                "ReentrantLock. Остальные потоки ждут и при этом заблокированы.",
            analogy = "Туалет в самолёте с табличкой \"занято\": остальные ждут в проходе.",
            code = """
                synchronized(lock) {
                    balance -= amount // по одному
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(9, "Чем synchronized отличается от Mutex для корутин"),
            ),
        ),
        TheoryCard(
            id = "deadlock",
            title = "Deadlock",
            subtitle = "взаимная блокировка",
            definition = "Двое ждут друг друга вечно: A держит замок 1 и ждёт 2, B держит 2 и ждёт 1.\n" +
                "Лечится одинаковым порядком: все берут замки в одной и той же последовательности.\n" +
                "В корутинах так зависает `runBlocking` на главном потоке, если внутри ждут ответа с main.",
            analogy = "Двое в узком коридоре вежливо ждут, пока пройдёт другой.",
            code = """
                // поток A: держит a, ждёт b
                synchronized(a) { synchronized(b) { } }
                // поток B: держит b, ждёт a
                synchronized(b) { synchronized(a) { } }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(1, "\"Thread.sleep на main\": так же замирает экран от runBlocking на main"),
            ),
        ),
        TheoryCard(
            id = "starvation",
            title = "Starvation",
            subtitle = "голодание",
            definition = "Задача долго не получает ресурс, потому что его заняли другие.\n" +
                "Пример: блокирующие вызовы заняли все потоки пула, и вычисления стоят в очереди.",
            analogy = "В столовой все места заняли те, кто просто сидит в телефоне, а с подносами стоят в проходе.",
            code = """
                val pool = newFixedThreadPool(4)
                repeat(100) {
                    pool.submit { Thread.sleep(5_000) }
                } // остальные задачи ждут в очереди
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(4, "\"Блокировка в Default\": задачи ждут, пока освободится поток"),
            ),
        ),
        TheoryCard(
            id = "thread-safety",
            title = "Thread Safety",
            subtitle = "потокобезопасность",
            definition = "Класс потокобезопасен, если с ним можно работать из нескольких потоков без гонок. " +
                "Простые способы:\n" +
                "• неизменяемые данные (immutable): их не испортить, только заменить новыми;\n" +
                "• доступ только из одного потока (thread confinement);\n" +
                "• иначе — замки и атомарные операции.",
            analogy = "Книга в библиотеке: читать её могут все, а вносить правки — только библиотекарь.",
            code = """
                data class State(val items: List<Item>)
                // не меняем — создаём новое
                state = State(state.items + item)
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(9, "Сравнение способов: Mutex, atomic, один поток"),
            ),
        ),
    ),
)

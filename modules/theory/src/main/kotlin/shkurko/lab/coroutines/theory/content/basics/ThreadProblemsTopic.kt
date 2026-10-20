package shkurko.lab.coroutines.theory.content.basics

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Что ломается, когда потоков несколько → как защищаются → во что обходится защита.
 */
val threadProblemsTopic = TheoryTopic(
    id = "thread-problems",
    title = "Проблемы потоков",
    subtitle = "гонки, блокировки, голодание",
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
            lessons = listOf(
                lesson(9, "Гонка на count++ и три способа её починить"),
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
            lessons = listOf(
                lesson(9, "Чем synchronized отличается от Mutex для корутин"),
            ),
        ),
        TheoryCard(
            id = "deadlock",
            title = "Deadlock",
            subtitle = "взаимная блокировка",
            definition = "Двое ждут друг друга вечно: A держит замок 1 и ждёт 2, B держит 2 и ждёт 1.\n" +
                "В корутинах классика — `runBlocking` на главном потоке ждёт корутину, которой нужен главный поток.",
            analogy = "Двое в узком коридоре вежливо ждут, пока пройдёт другой.",
            code = """
                // вызвано на main-потоке:
                runBlocking {
                    withContext(Main) { } // ∞
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(2, "\"runBlocking на main — НЕ делай так\": почему этот билдер опасен на главном потоке"),
            ),
        ),
        TheoryCard(
            id = "starvation",
            title = "Starvation",
            subtitle = "голодание",
            definition = "Задача долго не получает ресурс, потому что его заняли другие.\n" +
                "Пример: блокирующие вызовы заняли все потоки `Dispatchers.Default`, и вычисления стоят в очереди.",
            analogy = "В столовой все места заняли те, кто просто сидит в телефоне, а с подносами стоят в проходе.",
            code = """
                repeat(100) {
                    launch(Dispatchers.Default) {
                        Thread.sleep(5_000) // занят
                    }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "\"Блокировка в Default — плохо\": задачи ждут, пока освободится поток"),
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
            lessons = listOf(
                lesson(9, "Сравнение способов: Mutex, atomic, один поток"),
            ),
        ),
    ),
)

package shkurko.lab.coroutines.theory.content.basics

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Из чего состоит программа → главный поток и его бюджет → как ждать → как задачи делят время и ядра.
 */
val threadsTopic = TheoryTopic(
    id = "threads",
    title = "Потоки",
    subtitle = "процесс, поток, главный поток, пул",
    about = "Процесс, поток и главный поток: на чём держится вся асинхронность и почему нельзя тормозить UI.",
    cards = listOf(
        TheoryCard(
            id = "process",
            title = "Process",
            subtitle = "процесс",
            definition = "Запущенная программа со своей изолированной памятью — другие процессы в неё не залезут.\n" +
                "Android-приложение обычно живёт в одном процессе, и в фоне система может его убить: пропадут все " +
                "переменные и корутины. Что должно пережить это — сохраняй или отдавай WorkManager.",
            analogy = "Квартира: при выселении пропадёт всё, что не убрал в кладовку (сохранил) " +
                "и не поручил консьержу (WorkManager).",
        ),
        TheoryCard(
            id = "thread",
            title = "Thread",
            subtitle = "поток",
            definition = "Исполнитель кода внутри процесса. Потоки одного процесса делят общую память.\n" +
                "Поток дорогой: около 1 МБ на стек, и переключение между потоками стоит времени. " +
                "Тысячи потоков не создашь — тысячи корутин можно.",
            analogy = "Жильцы одной квартиры: заняты каждый своим, но холодильник у них общий.",
            code = """
                thread {
                    println(Thread.currentThread().name)
                }  // Thread-1
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(4, "Цвет полосы — поток: видно, на каком потоке работает каждая корутина"),
            ),
        ),
        TheoryCard(
            id = "main-thread",
            title = "Main Thread",
            subtitle = "главный поток, UI-поток",
            definition = "Единственный поток, который рисует интерфейс и обрабатывает касания.\n" +
                "Он работает как очередь задач: кадр, касание, кадр… Менять UI можно только с него.",
            analogy = "Единственный кассир в магазине: пока он болтает по телефону, очередь стоит.",
            code = """
                // главный поток = очередь сообщений
                Handler(Looper.getMainLooper()).post {
                    label.text = "Готово" // на main
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(1, "Пульс \"main\" над таймлайном: бежит, пока главный поток свободен"),
                experimentTopic(4, "\"Main.immediate\": как задачи встают в очередь главного потока"),
            ),
        ),
        TheoryCard(
            id = "jank-anr",
            title = "Jank / ANR",
            subtitle = "подтормаживание / зависание",
            definition = "• Главный поток занят дольше ~16 мс — кадр пропущен, анимация дёргается (jank).\n" +
                "• Занят ~5 секунд — система показывает диалог ANR (Application Not Responding) и предлагает " +
                "закрыть приложение.",
            analogy = "Кассир ушёл на 5 минут: люди бросают корзины и уходят из магазина.",
            code = """
                button.setOnClickListener {
                    Thread.sleep(6_000) // ANR
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(1, "\"Thread.sleep на main\": интерфейс замирает на 2 с"),
                experimentTopic(1, "\"Thread.sleep на main\": тот же фриз, что от runBlocking"),
            ),
        ),
        TheoryCard(
            id = "sync-async-blocking",
            title = "Sync / Async и Blocking",
            subtitle = "два разных вопроса о вызове",
            definition = "• Синхронно или асинхронно — когда придёт результат: сразу или позже, в колбэке.\n" +
                "• Блокирующий или нет — что делает поток, пока ждёт: стоит или работает.\n" +
                "Корутины (раздел 2) совмещают оба плюса: код выглядит синхронным, а поток не блокируется.",
            analogy = "Стоять у микроволновки 3 минуты или поставить таймер и пока нарезать салат.",
            code = """
                val a = loadSync()  // ждём, поток занят
                loadAsync { b -> use(b) } // ответ потом
                println("идём дальше сразу")
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(1, "Сравни \"delay не блокирует\" и \"sleep держит поток\": пунктир против штриховки"),
            ),
        ),
        TheoryCard(
            id = "callback",
            title = "Callback",
            subtitle = "колбэк, обратный вызов",
            definition = "Функция, которую передают, чтобы её вызвали \"когда будет готово\". Классический способ " +
                "асинхронности.\n" +
                "Вложенные колбэки (callback hell) трудно читать, в них сложно обрабатывать ошибки и отмену.",
            analogy = "Оставить номер телефона: \"перезвоните, когда будет готово\".",
            code = """
                api.user { user ->
                    api.orders(user) { orders ->
                        api.prices(orders) { show(it) }
                    }
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(1, "\"Колбэк → suspend\" и \"Отмена и suspend\""),
            ),
        ),
        TheoryCard(
            id = "concurrency-parallelism",
            title = "Concurrency / Parallelism",
            subtitle = "конкурентность / параллелизм",
            definition = "• Конкурентность — задачи чередуются, даже на одном потоке.\n" +
                "• Параллелизм — задачи идут физически одновременно на разных ядрах.\n" +
                "Корутины умеют и то, и другое — об этом раздел «Корутины».",
            analogy = "Один повар варит суп и режет салат, переключаясь, — или три повара у трёх плит.",
            code = """
                // конкурентно: main по очереди
                handler.post { a() }
                handler.post { b() }
                // параллельно: 4 потока на 4 ядрах
                repeat(4) { thread { work() } }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(4, "\"Default: вычисления\": полосы разного цвета идут одновременно — разные потоки"),
            ),
        ),
        TheoryCard(
            id = "thread-pool",
            title = "Thread Pool",
            subtitle = "пул потоков",
            definition = "Набор заранее созданных потоков, которые берут задачи из общей очереди: дешевле, чем " +
                "создавать поток на каждую задачу.\n" +
                "На пуле построены `Dispatchers.Default` и `IO`. Диспетчер — это пул плюс очередь, куда корутины " +
                "ставят свои продолжения.",
            analogy = "Бригада рабочих и доска с заданиями: освободился — взял следующее.",
            code = """
                val pool =
                    Executors.newFixedThreadPool(4)
                pool.submit { work() }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(4, "\"Один пул Default/IO\": у обоих потоки с именами worker-N"),
            ),
        ),
    ),
)

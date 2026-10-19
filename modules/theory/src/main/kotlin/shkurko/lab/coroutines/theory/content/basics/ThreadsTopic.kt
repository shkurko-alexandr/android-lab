package shkurko.lab.coroutines.theory.content.basics

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Порядок: кто исполняет код (process → thread → main thread → jank/ANR) →
 * как ждать (sync/async, blocking, callback) → как совмещать задачи (concurrency, parallelism, pool, switch) →
 * что ломается при общих данных (shared state → race → atomicity → visibility) →
 * чем чинят и что ломается у починки (lock → deadlock, starvation) → итог: thread safety.
 */
val threadsTopic = TheoryTopic(
    id = "threads",
    title = "Многопоточность",
    subtitle = "Потоки, конкурентность и параллелизм, гонки и блокировки",
    cards = listOf(
        TheoryCard(
            id = "process",
            title = "Process",
            subtitle = "процесс",
            definition = "Запущенная программа со своей изолированной памятью — другие процессы в неё не залезут.\n" +
                "Android-приложение обычно живёт в одном процессе, и система может убить его, когда приложение в фоне.",
            analogy = "Отдельная квартира со своими вещами.",
        ),
        TheoryCard(
            id = "thread",
            title = "Thread",
            subtitle = "поток",
            definition = "Исполнитель кода внутри процесса. Потоки одного процесса делят общую память.\n" +
                "Поток дорогой: около 1 МБ памяти на стек, создание и переключение стоят времени. " +
                "Тысячи потоков не создашь.",
            analogy = "Жильцы одной квартиры: заняты каждый своим, но холодильник у них общий.",
            code = """
                thread {
                    println(Thread.currentThread().name)
                }  // Thread-1
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "Включи \"Цвет по потокам\": видно, на каком потоке работает каждая корутина"),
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
            lessons = listOf(
                lesson(1, "Индикатор \"main\" в углу каждого урока — это пульс главного потока"),
                lesson(4, "\"Main vs Main.immediate\": как задачи встают в очередь главного потока"),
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
            lessons = listOf(
                lesson(1, "\"Thread.sleep блокирует\": интерфейс замирает на 4.5 с"),
                lesson(2, "\"runBlocking на main\": тот же эффект из-за неверного билдера"),
            ),
        ),
        TheoryCard(
            id = "synchronous-asynchronous",
            title = "Synchronous / Asynchronous",
            subtitle = "синхронно / асинхронно",
            definition = "• Синхронно: вызвал и ждёшь результат на месте.\n" +
                "• Асинхронно: запустил, занялся другим, а результат придёт позже — в колбэке, Future " +
                "или после возобновления корутины.",
            analogy = "Звонок (ждёшь ответа в трубке) и сообщение в мессенджере (ответят, когда смогут).",
            code = """
                val a = loadSync()        // ждём здесь
                loadAsync { b -> use(b) } // ответ потом
                println("идём дальше сразу")
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "\"Колбэк → suspend\": асинхронный API, который читается как синхронный"),
            ),
        ),
        TheoryCard(
            id = "blocking-non-blocking",
            title = "Blocking / Non-Blocking",
            subtitle = "блокирующий / неблокирующий вызов",
            definition =
                "• Блокирующий вызов держит поток всё время ожидания: `Thread.sleep`, обычное чтение файла.\n" +
                    "• Неблокирующий отпускает поток, и тот успевает сделать другую работу: `delay` в корутине.",
            analogy = "Стоять у микроволновки 3 минуты или поставить таймер и пока нарезать салат.",
            code = """
                Thread.sleep(1000) // поток спит
                delay(1000)        // поток свободен
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "Сравни \"delay не блокирует\" и \"Thread.sleep блокирует\": серая полоса против оранжевой"),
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
            lessons = listOf(
                lesson(1, "\"Колбэк → suspend\" и \"Отмена во время ожидания колбэка\""),
            ),
        ),
        TheoryCard(
            id = "concurrency",
            title = "Concurrency",
            subtitle = "конкурентность",
            definition = "Несколько задач находятся \"в процессе\" одновременно и чередуются.\n" +
                "Это про устройство программы, а не про число ядер: конкурентность возможна даже на одном потоке.",
            analogy = "Один повар варит суп, жарит котлеты и режет салат, переключаясь между ними.",
            code = """
                // 3 корутины на ОДНОМ main-потоке
                repeat(3) { launch { delay(1000) } }
                // все три закончат через ~1 с
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "\"delay не блокирует\": три корутины на одном потоке ждут одновременно"),
            ),
        ),
        TheoryCard(
            id = "parallelism",
            title = "Parallelism",
            subtitle = "параллелизм",
            definition = "Задачи выполняются физически в один момент на разных ядрах процессора.\n" +
                "Это частный случай конкурентности: корутины конкурентны всегда, а параллельны — только " +
                "на многопоточном диспетчере.",
            analogy = "Три повара у трёх плит.",
            code = """
                repeat(4) {
                    launch(Default) { work() }
                } // 4 ядра → 4 задачи одновременно
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "\"Default: вычисления\": зелёные полосы идут одновременно на разных потоках"),
            ),
        ),
        TheoryCard(
            id = "thread-pool",
            title = "Thread Pool",
            subtitle = "пул потоков",
            definition = "Набор заранее созданных потоков, которые берут задачи из общей очереди. Это дешевле, " +
                "чем создавать поток на каждую задачу.\n" +
                "`Dispatchers.Default` и `Dispatchers.IO` — это пулы.",
            analogy = "Бригада рабочих и доска с заданиями: освободился — взял следующее.",
            code = """
                val pool =
                    Executors.newFixedThreadPool(4)
                pool.submit { work() }
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "\"Default и IO — общий пул\": у обоих потоки с именами worker-N"),
            ),
        ),
        TheoryCard(
            id = "context-switch",
            title = "Context Switch",
            subtitle = "переключение контекста",
            definition = "Операционная система переводит ядро с одного потока на другой: сохраняет состояние одного " +
                "и загружает другое.\n" +
                "Это микросекунды, но на тысячах потоков они складываются. Переключение корутин намного дешевле.",
            analogy = "Переключаться между книгами: найти закладку, вспомнить, кто есть кто, и только потом читать.",
            code = """
                repeat(100_000) {
                    launch { delay(1000) }
                }
                // 100 000 корутин — ок, потоков — нет
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "\"1000 потоков\" и \"1000 корутин\": сравни в логе число потоков и память"),
            ),
        ),
        TheoryCard(
            id = "shared-mutable-state",
            title = "Shared Mutable State",
            subtitle = "общее изменяемое состояние",
            definition = "Данные, которые меняют несколько потоков: счётчик, список, кеш. Главный источник багов " +
                "в многопоточности.\n" +
                "Лучшее решение — не делить данные вовсе или сделать их неизменяемыми.",
            analogy = "Общий холодильник в коммуналке: никто точно не знает, чей это йогурт.",
            code = """
                val cache = mutableMapOf<String, User>()
                // ↑ опасно: пишут из разных потоков
                // безопаснее: val, List, copy()
            """.trimIndent(),
            lessons = listOf(
                lesson(9, "Счётчик, который портится при параллельной записи"),
            ),
        ),
        TheoryCard(
            id = "race-condition",
            title = "Race Condition",
            subtitle = "состояние гонки",
            definition = "Результат зависит от того, какой поток \"успел\" первым.\n" +
                "count++ — это три шага: прочитать, прибавить, записать. Два потока могут прочитать одно " +
                "и то же значение, и одно прибавление потеряется.",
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
            id = "atomicity",
            title = "Atomicity",
            subtitle = "атомарность",
            definition = "Операция атомарна, если её нельзя \"разрезать\" посередине: другие потоки видят либо " +
                "состояние \"до\", либо \"после\".\n" +
                "`AtomicInteger.incrementAndGet()` атомарен, а count++ — нет.",
            analogy = "Банковский перевод: деньги не могут списаться со счёта без зачисления на другой.",
            code = """
                val count = AtomicInteger()
                count.incrementAndGet() // неделимый шаг
            """.trimIndent(),
            lessons = listOf(
                lesson(9, "Atomic-переменные — самый простой способ починить счётчик"),
            ),
        ),
        TheoryCard(
            id = "visibility",
            title = "Visibility",
            subtitle = "видимость изменений",
            definition = "Поток может не увидеть запись другого потока: значения кешируются в ядрах процессора.\n" +
                "@Volatile, `synchronized`, Atomic* и Mutex гарантируют, что изменения станут видны.",
            analogy = "Коллега правит свою копию документа, а ты всё ещё смотришь в старую.",
            code = """
                @Volatile var running = true
                // без @Volatile цикл в другом потоке
                // может не заметить running = false
                while (running) { work() }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "lock-critical-section",
            title = "Lock / Critical Section",
            subtitle = "блокировка / критическая секция",
            definition = "Критическая секция — участок кода, который в один момент выполняет только один поток.\n" +
                "Её защищают блокировкой: `synchronized` или ReentrantLock. Остальные потоки ждут и при этом " +
                "заблокированы.",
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

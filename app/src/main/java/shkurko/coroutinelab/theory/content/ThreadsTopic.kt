package shkurko.coroutinelab.theory.content

import shkurko.coroutinelab.theory.TheoryCard
import shkurko.coroutinelab.theory.TheoryTopic

/*
 * Порядок: кто исполняет код (process → thread → main thread) →
 * как ждать (sync/async, blocking) → как совмещать задачи (concurrency, parallelism, pool) →
 * что ломается при общих данных (shared state → race → atomicity → visibility) →
 * чем чинят и что ломается у починки (lock → deadlock, starvation) → итог: thread safety.
 */
val threadsTopic = TheoryTopic(
    title = "Многопоточность",
    subtitle = "Потоки, конкурентность и параллелизм, гонки и блокировки",
    cards = listOf(
        TheoryCard(
            term = "Process",
            translation = "процесс",
            definition = "Запущенная программа со своей изолированной памятью: другие процессы в неё не залезут. " +
                "Android-приложение обычно работает в одном процессе, и система может убить его, " +
                "когда приложение в фоне.",
            analogy = "Отдельная квартира со своими вещами.",
        ),
        TheoryCard(
            term = "Thread",
            translation = "поток",
            definition = "Исполнитель кода внутри процесса. Потоки одного процесса делят общую память. " +
                "Поток дорогой: около 1 МБ памяти на стек, создание и переключение стоят времени — " +
                "тысячи потоков не создашь.",
            analogy = "Жильцы одной квартиры: заняты каждый своим, но холодильник у них общий.",
            code = """
                thread {
                    println(Thread.currentThread().name)
                }  // Thread-1
            """.trimIndent(),
            lessons = listOf(4),
        ),
        TheoryCard(
            term = "Main thread",
            translation = "главный поток, UI-поток",
            definition = "Единственный поток, который рисует интерфейс и обрабатывает касания. Он работает как " +
                "очередь задач: кадр, касание, кадр… Менять UI можно только с него.",
            analogy = "Единственный кассир в магазине: пока он болтает по телефону, очередь стоит.",
            code = """
                // главный поток = очередь сообщений
                Handler(Looper.getMainLooper()).post {
                    label.text = "Готово" // только на main
                }
            """.trimIndent(),
            lessons = listOf(1, 4),
        ),
        TheoryCard(
            term = "Jank / ANR",
            translation = "подтормаживание / «приложение не отвечает»",
            definition = "Занял главный поток дольше ~16 мс — кадр пропущен, анимация дёргается (jank). " +
                "Занял на ~5 секунд — система показывает диалог ANR (Application Not Responding) " +
                "и предлагает закрыть приложение.",
            analogy = "Кассир ушёл на 5 минут: люди бросают корзины и уходят из магазина.",
            code = """
                button.setOnClickListener {
                    Thread.sleep(6_000) // ANR
                }
            """.trimIndent(),
            lessons = listOf(1),
        ),
        TheoryCard(
            term = "Synchronous / Asynchronous",
            translation = "синхронно / асинхронно",
            definition = "Синхронно: вызвал и ждёшь результат на месте. Асинхронно: запустил, занялся другим, " +
                "а результат придёт позже — в колбэке, Future или после возобновления корутины.",
            analogy = "Звонок (ждёшь ответа в трубке) и сообщение в мессенджере (ответят, когда смогут).",
            code = """
                val a = loadSync()        // ждём здесь
                loadAsync { b -> use(b) } // ответ потом
                println("идём дальше сразу")
            """.trimIndent(),
            lessons = listOf(1),
        ),
        TheoryCard(
            term = "Blocking / Non-blocking",
            translation = "блокирующий / неблокирующий",
            definition = "Блокирующий вызов держит поток всё время ожидания: Thread.sleep, обычное чтение файла. " +
                "Неблокирующий отпускает поток, и тот успевает сделать другую работу: delay в корутине.",
            analogy = "Стоять у микроволновки 3 минуты или поставить таймер и пока нарезать салат.",
            code = """
                Thread.sleep(1000) // поток спит без дела
                delay(1000)        // поток свободен
            """.trimIndent(),
            lessons = listOf(1),
        ),
        TheoryCard(
            term = "Callback",
            translation = "колбэк, обратный вызов",
            definition = "Функция, которую передают, чтобы её вызвали «когда будет готово». Классический способ " +
                "асинхронности. Вложенные колбэки (callback hell) трудно читать, в них сложно обрабатывать " +
                "ошибки и отмену.",
            analogy = "Оставить номер телефона: «перезвоните, когда будет готово».",
            code = """
                api.user { user ->
                    api.orders(user) { orders ->
                        api.prices(orders) { show(it) }
                    }
                }
            """.trimIndent(),
            lessons = listOf(1),
        ),
        TheoryCard(
            term = "Concurrency",
            translation = "конкурентность",
            definition = "Несколько задач находятся «в процессе» одновременно и чередуются. Это про устройство " +
                "программы, а не про число ядер: конкурентность возможна даже на одном потоке.",
            analogy = "Один повар варит суп, жарит котлеты и режет салат, переключаясь между ними.",
            code = """
                // 3 корутины на ОДНОМ main-потоке
                repeat(3) { launch { delay(1000) } }
                // все три закончат через ~1 с
            """.trimIndent(),
            lessons = listOf(1),
        ),
        TheoryCard(
            term = "Parallelism",
            translation = "параллелизм",
            definition = "Задачи выполняются физически в один момент на разных ядрах процессора. Это частный случай " +
                "конкурентности. Корутины конкурентны всегда, а параллельны — только на многопоточном " +
                "диспетчере.",
            analogy = "Три повара у трёх плит.",
            code = """
                repeat(4) {
                    launch(Dispatchers.Default) { crunch() }
                } // 4 ядра → 4 задачи одновременно
            """.trimIndent(),
            lessons = listOf(4),
        ),
        TheoryCard(
            term = "Thread pool",
            translation = "пул потоков",
            definition = "Набор заранее созданных потоков, которые берут задачи из общей очереди. Это дешевле, " +
                "чем создавать поток на каждую задачу. Dispatchers.Default и Dispatchers.IO — это пулы.",
            analogy = "Бригада рабочих и доска с заданиями: освободился — взял следующее.",
            code = """
                val pool = Executors.newFixedThreadPool(4)
                pool.submit { work() }
            """.trimIndent(),
            lessons = listOf(4),
        ),
        TheoryCard(
            term = "Context switch",
            translation = "переключение контекста",
            definition = "Операционная система переводит ядро с одного потока на другой: сохраняет состояние " +
                "одного, загружает другое. Это микросекунды, но на тысячах потоков они складываются. " +
                "Переключение между корутинами намного дешевле.",
            analogy = "Переключаться между книгами: найти закладку, вспомнить, кто есть кто, и только потом читать.",
            code = """
                // playground L01:
                repeat(100_000) { launch { delay(1000) } }
                // 100 000 корутин — ок, потоков — нет
            """.trimIndent(),
            lessons = listOf(1),
        ),
        TheoryCard(
            term = "Shared mutable state",
            translation = "общее изменяемое состояние",
            definition = "Данные, которые меняют несколько потоков: счётчик, список, кеш. Главный источник багов " +
                "в многопоточности. Лучшее решение — не делить данные вовсе или сделать их неизменяемыми.",
            analogy = "Общий холодильник в коммуналке: никто точно не знает, чей это йогурт.",
            code = """
                val cache = mutableMapOf<String, User>()
                // ↑ опасно, если пишут из разных потоков
                // безопаснее: val, List, copy()
            """.trimIndent(),
            lessons = listOf(9),
        ),
        TheoryCard(
            term = "Race condition",
            translation = "состояние гонки",
            definition = "Результат зависит от того, какой поток «успел» первым. count++ — это три шага: прочитать, " +
                "прибавить, записать. Два потока могут прочитать одно и то же значение, и одно прибавление " +
                "потеряется.",
            analogy = "Двое одновременно берут последний йогурт, и каждый уверен, что он его.",
            code = """
                // поток A: читает 5   поток B: читает 5
                // поток A: пишет 6    поток B: пишет 6
                // два раза ++, а итог +1
            """.trimIndent(),
            lessons = listOf(9),
        ),
        TheoryCard(
            term = "Atomicity",
            translation = "атомарность",
            definition = "Операция атомарна, если её нельзя «разрезать» посередине: другие потоки видят либо " +
                "состояние «до», либо «после». AtomicInteger.incrementAndGet() атомарен, count++ — нет.",
            analogy = "Банковский перевод: деньги не могут списаться со счёта без зачисления на другой.",
            code = """
                val count = AtomicInteger()
                count.incrementAndGet() // неделимый шаг
            """.trimIndent(),
            lessons = listOf(9),
        ),
        TheoryCard(
            term = "Visibility",
            translation = "видимость изменений",
            definition = "Поток может не увидеть запись другого потока: значения кешируются в ядрах процессора. " +
                "@Volatile, synchronized, Atomic* и Mutex гарантируют, что изменения станут видны.",
            analogy = "Коллега правит свою копию документа, а ты всё ещё смотришь в старую.",
            code = """
                @Volatile var running = true
                // без @Volatile цикл в другом потоке
                // может не заметить running = false
                while (running) { work() }
            """.trimIndent(),
        ),
        TheoryCard(
            term = "Lock / Critical section",
            translation = "блокировка / критическая секция",
            definition = "Критическая секция — участок кода, который в один момент выполняет только один поток. " +
                "Её защищают блокировкой: synchronized или ReentrantLock. Остальные потоки ждут, " +
                "заблокированные.",
            analogy = "Туалет в самолёте с табличкой «занято»: остальные ждут в проходе.",
            code = """
                synchronized(lock) {
                    balance -= amount // один поток за раз
                }
            """.trimIndent(),
            lessons = listOf(9),
        ),
        TheoryCard(
            term = "Deadlock",
            translation = "взаимная блокировка",
            definition = "Двое ждут друг друга вечно: A держит замок 1 и ждёт 2, B держит 2 и ждёт 1. " +
                "В корутинах классика — runBlocking на главном потоке ждёт корутину, которой нужен " +
                "главный поток.",
            analogy = "Двое в узком коридоре вежливо ждут, пока пройдёт другой.",
            code = """
                // вызвано на main-потоке:
                runBlocking {
                    withContext(Dispatchers.Main) { } // ∞
                }
            """.trimIndent(),
            lessons = listOf(2),
        ),
        TheoryCard(
            term = "Starvation",
            translation = "голодание",
            definition = "Задача долго не получает ресурс, потому что его заняли другие. Пример: блокирующие вызовы " +
                "заняли все потоки Dispatchers.Default, и вычисления стоят в очереди.",
            analogy = "В столовой все места заняли те, кто просто сидит в телефоне, а с подносами стоят в проходе.",
            code = """
                repeat(100) {
                    launch(Dispatchers.Default) {
                        Thread.sleep(5_000) // занял поток
                    }
                }
            """.trimIndent(),
            lessons = listOf(4),
        ),
        TheoryCard(
            term = "Thread safety",
            translation = "потокобезопасность",
            definition = "Класс потокобезопасен, если с ним можно работать из нескольких потоков без гонок. " +
                "Самые простые способы: неизменяемые данные или доступ только из одного потока " +
                "(thread confinement).",
            analogy = "Книга в библиотеке: читать её могут все, а вносить правки — только библиотекарь.",
            code = """
                data class State(val items: List<Item>)
                // не меняем — создаём новое
                state = state.copy(
                    items = state.items + item,
                )
            """.trimIndent(),
            lessons = listOf(9),
        ),
    ),
)

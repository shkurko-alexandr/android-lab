package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Form
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.coroutines.lessons.model.byName
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 0 — до корутин: опыты на обычных потоках (тема 0, только для уроков). */
internal val asyncWhyModule: LessonModule by lazy {
    LessonModule(
        number = 0,
        title = "Зачем асинхронность",
        subtitle = "До корутин: главный поток, потоки, колбэки",
        lessons = listOf(whyScreenFreezes, waitOrCompute, beforeCoroutines),
    )
}

/*
 * Каркас — docs/LESSONS_PLAN.md, «Каркас по методике». Образ главного потока — «кассир»: его продолжает урок 3.
 */
private val whyScreenFreezes = Lesson(
    number = 1,
    id = "why-screen-freezes",
    title = "Почему экран зависает",
    question = "Отчего приложение замирает после нажатия кнопки?",
    goal = "найти в обработчике код, который подвесит экран, и объяснить почему.",
    introduces = listOf(Concepts.mainThread, Concepts.frame, Concepts.jank, Concepts.anr),
    magic = listOf(
        Form(
            "Thread.sleep — «запрос» на потоке",
            listOf(Concepts.thread, Concepts.blockingCall),
            Regex("""Thread\.sleep\("""),
        ),
    ),
    steps = listOf(
        Own(
            TheoryCard(
                id = "frozen-screen-situation",
                title = "Экран замер",
                subtitle = "ситуация",
                definition = "В редакторе фото нажал \"Загрузить\" — и на две секунды всё замерло: лента не " +
                    "листается, кнопки не нажимаются, анимация встала.\n" +
                    "А код обработчика простой: сходить на сервер за снимком и показать его. Что пошло не так?",
                code = """
                    button.setOnClickListener {
                        val photo = api.load() // 2 с
                        show(photo)
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "main-thread-first-look",
                title = "Main Thread",
                subtitle = "главный поток",
                definition = "У приложения один главный поток: он рисует кадры и обрабатывает касания — по " +
                    "очереди, одно за другим.\n" +
                    "Экран обновляется 60–120 раз в секунду, на кадр — около 16 мс. Пока главный поток занят " +
                    "долгой работой, новых кадров нет — экран стоит.",
                analogy = "Один кассир на весь магазин: ушёл на склад за товаром — очередь стоит.",
            ),
        ),
        Experiment(
            0,
            "main-freeze",
            description = "Нажали «Загрузить», а «запрос» — Thread.sleep(2000) — идёт прямо на главном потоке. " +
                "Пульс main — отметка каждого кадра. Что будет с пульсом эти 2 с? Запусти и попробуй коснуться " +
                "экрана. Таймлайн появится, только когда main освободится: рисовать его тоже некому.",
        ),
        Own(
            TheoryCard(
                id = "jank-anr-first-look",
                title = "Jank и ANR",
                subtitle = "что видит пользователь",
                definition = "• Jank — подтормаживание: кадр не успел за 16 мс, анимация дёргается. Заметно уже " +
                    "при задержке в 50–100 мс: это 3–6 пропущенных кадров.\n" +
                    "• ANR (Application Not Responding) — главный поток молчит ~5 с, и система предлагает " +
                    "закрыть приложение.\n" +
                    "Причина одна — долгая работа на главном потоке: сеть, диск, тяжёлые вычисления.",
                analogy = "Jank — заикание в разговоре, ANR — собеседник замолчал, и ты кладёшь трубку.",
            ),
        ),
        Experiment(0, "anr"),
        Own(
            TheoryCard(
                id = "freezing-handler-check",
                title = "Какой подвесит",
                subtitle = "проверь себя",
                question = "Какой из трёх обработчиков подвесит экран?",
                code = """
                    // 1
                    onClick { counter++ }
                    // 2
                    onClick { file.readBytes() } // 20 МБ
                    // 3
                    onClick { title.text = "Готово" }
                """.trimIndent(),
                definition = "Второй: чтение большого файла — долгая работа прямо на главном потоке.\n" +
                    "Первый и третий — мгновенные действия в памяти: в кадр они укладываются с запасом.",
            ),
        ),
    ),
)

/*
 * Каркас — docs/LESSONS_PLAN.md, «Каркас по методике». «Поток» ученик знает (docs/LEARNER.md): `thread { }` —
 * спутник блокирующего вызова, а не отдельное понятие.
 */
private val waitOrCompute = Lesson(
    number = 2,
    id = "wait-or-compute",
    title = "Ждать или считать",
    question = "Чем долгое ожидание отличается от долгих вычислений и что нужно каждому?",
    goal = "понять по задаче, что ей нужно: не держать поток ожиданием или раздать работу ядрам.",
    introduces = listOf(
        Concepts.blockingCall,
        Concepts.thread,
        Concepts.ioBound,
        Concepts.cpuBound,
        Concepts.threadPool,
    ),
    magic = listOf(Concepts.backgroundThread.byName()),
    steps = listOf(
        Own(
            TheoryCard(
                id = "two-long-tasks-situation",
                title = "Две долгие работы",
                subtitle = "ситуация",
                definition = "В редакторе фото две операции по 2 секунды:\n" +
                    "• загрузить снимок с сервера — почти всё время ждём ответа;\n" +
                    "• наложить фильтр — процессор считает без остановки.\n" +
                    "Со стороны обе \"долгие\", но устроены по-разному — и чинятся по-разному.",
            ),
        ),
        Own(
            TheoryCard(
                id = "blocking-call-first-look",
                title = "Blocking Call",
                subtitle = "блокирующий вызов",
                definition = "Поток выполняет код строка за строкой. Главный — один из них; `thread { … }` " +
                    "заводит ещё один, фоновый.\n" +
                    "Блокирующий вызов (`Thread.sleep`, чтение файла, старый сетевой клиент) держит поток всё " +
                    "ожидание: другую работу он в это время делать не может.",
                analogy = "Сотрудник висит на телефоне в ожидании ответа: звонок идёт, а работа стоит.",
                code = """
                    thread {
                        val photo = api.load() // поток ждёт
                        save(photo)
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            0,
            "one-thread-queue",
            description = "Три запроса по 1 с отдали одному фоновому потоку loader. «Запрос» здесь — " +
                "Thread.sleep, блокирующий вызов. Сколько займут все три и чем в это время занят процессор? " +
                "Предскажи и запусти.",
        ),
        Own(
            TheoryCard(
                id = "io-cpu-bound-first-look",
                title = "I/O-Bound и CPU-Bound",
                subtitle = "ждём или считаем",
                definition = "• I/O-bound — работа в основном ждёт: сеть, диск, база. Процессор простаивает: " +
                    "таких задач бывает много, каждая просто ждёт.\n" +
                    "• CPU-bound — работа считает: фильтры, сортировка, разбор JSON. Ускорить — только раздать " +
                    "её ядрам процессора.\n" +
                    "И то и другое — не на главном потоке.",
                analogy = "Стирка идёт сама, пока ты занят другим, а картошку быстрее почистить только с помощниками.",
            ),
        ),
        Own(
            TheoryCard(
                id = "thread-pool-first-look",
                title = "Thread Pool",
                subtitle = "пул потоков",
                definition = "Несколько потоков, заведённых заранее. Задачи встают в очередь, свободный поток " +
                    "берёт следующую.\n" +
                    "Для вычислений потоков в пуле столько, сколько ядер: одно ядро считает одну задачу. Больше " +
                    "потоков — не быстрее: ядер не прибавится.",
                code = """
                    val pool = Executors
                        .newFixedThreadPool(cores)
                    photos.forEach { photo ->
                        pool.execute { blur(photo) }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            0,
            "cpu-pool",
            description = "Фильтр для фото — секунда работы процессора. Пул потоков — по числу ядер, а фото на " +
                "два больше. Сколько фото будут считаться одновременно и что станет с двумя лишними? Предскажи " +
                "и запусти.",
        ),
        Own(
            TheoryCard(
                id = "io-or-cpu-check",
                title = "Ждёт или считает",
                subtitle = "проверь себя",
                question = "Что здесь ждёт, а что считает?\n" +
                    "• запрос к базе данных\n" +
                    "• сжатие фото перед отправкой\n" +
                    "• разбор большого JSON\n" +
                    "• скачивание файла",
                definition = "Ждут (I/O-bound): запрос к базе, скачивание файла.\n" +
                    "Считают (CPU-bound): сжатие фото, разбор JSON.\n" +
                    "Первые почти не тратят процессор — ждут ответа; вторым нужно реальное процессорное время.",
            ),
        ),
    ),
)

/*
 * Каркас — docs/LESSONS_PLAN.md, «Каркас по методике». Цена потока — утверждение урока 6, здесь её нет.
 */
private val beforeCoroutines = Lesson(
    number = 3,
    id = "before-coroutines",
    title = "Как жили без корутин",
    question = "Как долгую работу уводили с главного потока до корутин и где такой код течёт?",
    goal = "прочитать старый код на потоках и колбэках и увидеть, где он течёт.",
    introduces = listOf(Concepts.backgroundThread, Concepts.runOnUiThread, Concepts.callback),
    magic = listOf(Concepts.coroutine.byName()),
    steps = listOf(
        Own(
            TheoryCard(
                id = "background-thread-first-look",
                title = "Фоновый поток",
                subtitle = "и runOnUiThread — обратно на главный",
                definition = "Чтобы главный поток не ждал, долгую работу отдают фоновому потоку. Но менять экран " +
                    "можно только с главного.\n" +
                    "Поэтому результат возвращают: `runOnUiThread { … }` кладёт работу в очередь главного потока.",
                analogy = "Помощник сходил на склад, но к покупателю выходит только кассир.",
                code = """
                    thread {
                        val photo = api.load() // фон
                        runOnUiThread {
                            show(photo)        // main
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            0,
            "back-to-main",
            description = "Фоновый поток loader «загружает» снимок 1 с, потом результат надо показать. " +
                "Предскажи, на каком потоке окажется каждая строка лога, — и сверь: имя потока стоит в начале " +
                "строки.",
        ),
        Own(
            TheoryCard(
                id = "callback-first-look",
                title = "Callback",
                subtitle = "колбэк: \"закончишь — позови\"",
                definition = "Чтобы не заводить поток вручную, библиотеки дают колбэки: передаёшь функцию, её " +
                    "вызовут, когда ответ готов.\n" +
                    "Два запроса подряд — колбэк в колбэке; три — уже лесенка, где ошибку надо обрабатывать на " +
                    "каждой ступени. Здесь: загрузить снимок, наложить фильтр, отправить.",
                analogy = "Записка \"как закончишь — позвони\": удобно, пока записок не стало пять.",
                code = """
                    api.load { photo ->
                        blur(photo) { blurred ->
                            api.upload(blurred) { show(it) }
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "work-outlives-screen",
                title = "Работа переживает экран",
                subtitle = "утечка",
                definition = "Пользователь ушёл с экрана, а поток с запросом работает дальше, и колбэк всё ещё " +
                    "ждёт ответа. Оба держат ссылку на экран — он остаётся в памяти, пока работа не кончится. " +
                    "Это утечка.\n" +
                    "Остановить работу можно только вручную: запомнить каждый поток и каждый запрос и отменить " +
                    "их, когда экран закрывается.",
            ),
        ),
        Own(
            TheoryCard(
                id = "leaking-screen-check",
                title = "Ушёл с экрана",
                subtitle = "проверь себя",
                question = "Пользователь открыл экран и сразу ушёл назад. Что будет через 5 секунд?",
                code = """
                    thread {
                        Thread.sleep(5_000) // загрузка
                        runOnUiThread {
                            title.text = "Готово"
                        }
                    }
                """.trimIndent(),
                definition = "Поток доработает и выполнит `runOnUiThread` для экрана, который уже закрыт. Эти 5 " +
                    "секунд экран держится в памяти — утечка.\n" +
                    "Чтобы этого не было, поток пришлось бы запомнить и остановить при закрытии экрана — вручную.",
            ),
        ),
    ),
)

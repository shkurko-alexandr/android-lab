package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Form
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Card
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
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

private val mainThreadIsOne = Claim(
    "главный поток один: рисует кадры и принимает касания по очереди; занят — экран стоит",
)
private val longWorkJankAnr = Claim("долгая работа на главном потоке — сначала jank, через ~5s — ANR")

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
    claims = listOf(mainThreadIsOne, longWorkJankAnr),
    steps = listOf(
        Card(
            TheoryCard(
                id = "frozen-screen-situation",
                title = "Экран замер",
                subtitle = "ситуация",
                definition = "В редакторе фото нажал \"Открыть\" — и на 2s всё замерло: лента не листается, " +
                    "кнопки не нажимаются, анимация встала.\n" +
                    "А код обработчика простой: прочитать большой снимок из файла и показать его. Что пошло не так?",
                code = """
                    button.setOnClickListener {
                        val photo = file.readBytes() // 2s
                        show(photo)
                    }
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "main-thread-first-look",
                title = "Main Thread",
                subtitle = "главный поток",
                definition = "У приложения один главный поток: он рисует кадры и обрабатывает касания — по " +
                    "очереди, одно за другим.\n" +
                    "Экран обновляется 60 раз в секунду и чаще: на кадр — 16ms и меньше. Пока главный поток " +
                    "занят долгой работой, новых кадров нет — экран стоит.",
                analogy = "Один кассир на весь магазин: ушёл на склад за товаром — очередь стоит.",
            ),
            serves = listOf(mainThreadIsOne),
        ),
        Experiment(
            0,
            "main-freeze",
            description = "Проверим, что видит человек, когда долгая работа идёт на главном потоке. Нажали " +
                "\"Открыть\", и main читает файл — чтение изображает `Thread.sleep(2000)`. Пульс main отмечает " +
                "каждый кадр. Запусти и сразу коснись экрана.\n" +
                "Предскажи: что будет с пульсом и с касанием эти 2s?",
            serves = listOf(mainThreadIsOne),
        ),
        Card(
            TheoryCard(
                id = "jank-anr-first-look",
                title = "Jank и ANR",
                subtitle = "что видит пользователь",
                definition = "• Jank — подтормаживание: кадр не успел вовремя, анимация дёргается. Задержка в " +
                    "50–100ms — это 3–6 пропущенных кадров при 60 кадрах в секунду.\n" +
                    "• ANR (Application Not Responding) — главный поток ~5s не отвечает на касание, и система " +
                    "предлагает закрыть приложение.\n" +
                    "Причина — долгая работа на главном потоке: диск, тяжёлые вычисления, ожидание. Сеть на нём " +
                    "Android запрещает вовсе: бросит `NetworkOnMainThreadException`.",
                analogy = "Jank — заикание в разговоре, ANR — собеседник замолчал, и ты кладёшь трубку.",
            ),
            serves = listOf(longWorkJankAnr),
        ),
        Experiment(
            0,
            "anr",
            description = "Проверим, как система поступает с приложением, которое не отвечает. main уснёт на " +
                "12s. Запусти, сразу коснись заголовка и жди; появится диалог — выбери \"Подождать\".\n" +
                "Предскажи: через сколько секунд система вмешается и что предложит?",
            serves = listOf(longWorkJankAnr),
        ),
        Card(
            TheoryCard(
                id = "freezing-handler-check",
                title = "Какой подвесит",
                subtitle = "проверь себя",
                question = "Какой из трёх обработчиков подвесит экран?",
                code = """
                    // 1
                    onClick { counter++ }
                    // 2
                    onClick { blur(photo) } // фильтр, 1s
                    // 3
                    onClick { title.text = "Готово" }
                """.trimIndent(),
                definition = "Второй: секунда вычислений — долгая работа прямо на главном потоке.\n" +
                    "Первый и третий — мгновенные действия в памяти: в кадр они укладываются с запасом.",
            ),
            serves = listOf(mainThreadIsOne),
        ),
    ),
)

private val blockingHoldsThread = Claim(
    "блокирующий вызов держит поток всё ожидание: задачи на одном потоке идут по очереди",
)
private val workWaitsOrComputes = Claim("долгая работа либо ждёт (I/O-bound), либо считает (CPU-bound)")
private val poolSpeedsComputing = Claim("вычисления ускоряет только раздача ядрам — пул потоков по их числу")

/*
 * Каркас — docs/LESSONS_PLAN.md, «Каркас по методике». «Поток» ученик знает (docs/LEARNER.md): `thread { }` —
 * спутник блокирующего вызова, а не отдельное понятие.
 */
private val waitOrCompute = Lesson(
    number = 2,
    id = "wait-or-compute",
    title = "Ждать или считать",
    question = "Чем долгое ожидание отличается от долгих вычислений и что нужно каждому?",
    goal = "сказать по задаче, ждёт она или считает, и сколько потоков дать вычислениям.",
    introduces = listOf(
        Concepts.blockingCall,
        Concepts.thread,
        Concepts.ioBound,
        Concepts.cpuBound,
        Concepts.threadPool,
    ),
    magic = listOf(Concepts.backgroundThread.byName()),
    claims = listOf(blockingHoldsThread, workWaitsOrComputes, poolSpeedsComputing),
    steps = listOf(
        Card(
            TheoryCard(
                id = "two-long-tasks-situation",
                title = "Две долгие работы",
                subtitle = "ситуация",
                definition = "В редакторе фото две операции по секунде:\n" +
                    "• загрузить снимок с сервера — почти всё время ждём ответа;\n" +
                    "• наложить фильтр — процессор считает без остановки.\n" +
                    "Со стороны обе \"долгие\", но устроены по-разному — и нужно им разное.",
            ),
        ),
        Card(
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
            serves = listOf(blockingHoldsThread),
        ),
        Experiment(
            0,
            "one-thread-queue",
            description = "Проверим, может ли поток делать другую работу, пока блокирующий вызов ждёт. Три " +
                "запроса отдали одному фоновому потоку loader. Каждый ждёт ответа 1s — ожидание изображает " +
                "`Thread.sleep`.\n" +
                "Предскажи: сколько займут все три запроса?",
            serves = listOf(blockingHoldsThread),
        ),
        Card(
            TheoryCard(
                id = "io-cpu-bound-first-look",
                title = "I/O-Bound и CPU-Bound",
                subtitle = "ждём или считаем",
                definition = "• I/O-bound — работа в основном ждёт: сеть, диск, база. Процессор простаивает. " +
                    "Таких задач бывает много сразу, но каждая держит свой поток; как ждать, не держа поток, — " +
                    "дальше в курсе.\n" +
                    "• CPU-bound — работа считает: фильтры, сортировка, разбор JSON. Процессор занят всё время.\n" +
                    "И то и другое — не на главном потоке.",
                analogy = "Ждать лифт и подниматься по лестнице: в лифте ноги отдыхают, на лестнице работают " +
                    "всю дорогу.",
            ),
            serves = listOf(workWaitsOrComputes),
        ),
        Card(
            TheoryCard(
                id = "thread-pool-first-look",
                title = "Thread Pool",
                subtitle = "пул потоков",
                definition = "Несколько потоков, заведённых заранее. Задачи встают в очередь, свободный поток " +
                    "берёт следующую.\n" +
                    "Много вычислений ускоряет только раздача ядрам процессора: одно ядро считает одну задачу. " +
                    "Поэтому потоков в пуле столько, сколько ядер; больше — не быстрее.",
                analogy = "Картошку быстрее почистить с помощниками, но ножей — по числу ядер: лишний помощник " +
                    "стоит без ножа.",
                code = """
                    val pool = Executors
                        .newFixedThreadPool(cores)
                    photos.forEach { photo ->
                        pool.execute { blur(photo) }
                    }
                """.trimIndent(),
            ),
            serves = listOf(poolSpeedsComputing),
        ),
        Experiment(
            0,
            "cpu-pool",
            description = "Проверим, сколько вычислений пул потоков ведёт разом. Фильтр для фото — секунда " +
                "работы процессора. Потоков cpu в пуле столько, сколько ядер, а фото на два больше.\n" +
                "Предскажи: сколько фото считаются одновременно и что станет с двумя лишними?",
            serves = listOf(poolSpeedsComputing),
        ),
        Card(
            TheoryCard(
                id = "io-or-cpu-check",
                title = "Ждёт или считает",
                subtitle = "проверь себя",
                question = "Что здесь ждёт, а что считает?\n" +
                    "• отправка сообщения в чат\n" +
                    "• распознавание текста на фото\n" +
                    "• ответ Bluetooth-датчика\n" +
                    "• шифрование файла",
                definition = "Ждут (I/O-bound): отправка сообщения, ответ датчика.\n" +
                    "Считают (CPU-bound): распознавание текста, шифрование.\n" +
                    "Первые почти не тратят процессор — ждут ответа; вторым нужно реальное процессорное время.",
            ),
            serves = listOf(workWaitsOrComputes),
        ),
    ),
)

private val backgroundAndBack = Claim(
    "долгую работу уводят в фоновый поток; экран меняют только с главного — результат возвращает " +
        "`runOnUiThread`",
)
private val callbackLadder = Claim("колбэк — «закончишь — позови»; запросы подряд вкладываются лесенкой")
private val workOutlivesScreen = Claim("поток и колбэк переживают экран, если не отменить вручную, — утечка")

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
    claims = listOf(backgroundAndBack, callbackLadder, workOutlivesScreen),
    steps = listOf(
        Card(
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
            serves = listOf(backgroundAndBack),
        ),
        Experiment(
            0,
            "back-to-main",
            description = "Проверим, как результат фоновой работы попадает на экран. Фоновый поток loader " +
                "\"загружает\" снимок, а показать его можно только с main. Имя потока стоит в начале строки " +
                "лога.\n" +
                "Предскажи: на каком потоке окажется каждая строка?",
            serves = listOf(backgroundAndBack),
        ),
        Card(
            TheoryCard(
                id = "callback-first-look",
                title = "Callback",
                subtitle = "колбэк: \"закончишь — позови\"",
                definition = "Чтобы не заводить поток вручную, библиотеки дают колбэки: передаёшь функцию, её " +
                    "вызовут, когда ответ готов (здесь — уже на главном потоке).\n" +
                    "Два запроса подряд — колбэк в колбэке; три — уже лесенка. Здесь: загрузить снимок, получить " +
                    "к нему подпись, отправить её.",
                analogy = "Записка \"как закончишь — позвони\": удобно, пока записок не стало пять.",
                code = """
                    api.load { photo ->
                        api.caption(photo) { text ->
                            api.send(text) { show(it) }
                        }
                    }
                """.trimIndent(),
            ),
            serves = listOf(callbackLadder),
        ),
        Card(
            TheoryCard(
                id = "work-outlives-screen",
                title = "Работа переживает экран",
                subtitle = "утечка памяти (memory leak)",
                definition = "Пользователь ушёл с экрана, а поток с запросом работает дальше, и колбэк всё ещё " +
                    "ждёт ответа. Их код обращается к экрану (`show`), значит, держит на него ссылку — экран " +
                    "остаётся в памяти, пока работа не кончится. " +
                    "Это утечка.\n" +
                    "Остановить работу можно только вручную: запомнить каждый поток и каждый запрос и отменить " +
                    "их, когда экран закрывается.",
                analogy = "Ушёл из дома, а плита осталась включённой: тебя нет, а она работает.",
            ),
            serves = listOf(workOutlivesScreen),
        ),
        Card(
            TheoryCard(
                id = "leaking-screen-check",
                title = "Ушёл с экрана",
                subtitle = "проверь себя",
                question = "Пользователь нажал \"Загрузить\" и сразу закрыл экран. Запрос идёт 5s. Что " +
                    "произойдёт за это время и после?",
                code = """
                    api.load { photo ->
                        title.text = "Готово"
                    }
                """.trimIndent(),
                definition = "Колбэк ждёт ответа и держит закрытый экран в памяти все 5s — утечка. Потом он " +
                    "меняет заголовок экрана, которого никто не видит.\n" +
                    "Запрос надо было отменить при закрытии экрана — вручную.",
            ),
            serves = listOf(workOutlivesScreen),
        ),
    ),
)

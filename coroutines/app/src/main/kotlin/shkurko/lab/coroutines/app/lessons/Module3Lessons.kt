package shkurko.lab.coroutines.app.lessons

import shkurko.lab.coroutines.app.lessons.LessonStep.Experiment
import shkurko.lab.coroutines.app.lessons.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 3 — на каком потоке идёт корутина, сколько их идёт одновременно и что она несёт с собой. */
internal val dispatchersModule: LessonModule by lazy {
    LessonModule(
        number = 3,
        title = "Потоки и диспетчеры",
        subtitle = "Main, IO, Default, лимиты и контекст корутины",
        lessons = listOf(chooseDispatcher, howManyAtOnce, contextAndInheritance),
    )
}

/*
 * Ситуация «файл, расчёт, экран» → три диспетчера → опыт: Default по числу ядер → блокирующее — в IO → опыт:
 * сон на Default и на IO → проверь себя.
 */
private val chooseDispatcher = Lesson(
    number = 10,
    id = "choose-dispatcher",
    title = "Main, IO, Default",
    question = "На каком потоке выполнять чтение файла, расчёт и обновление экрана?",
    goal = "выбрать диспетчер под задачу: экран, вычисления или блокирующее ожидание.",
    introduces = listOf("диспетчер", "Dispatchers.Main"),
    requires = listOf(
        "главный поток",
        "пул потоков",
        "блокирующий вызов",
        "I/O-bound",
        "CPU-bound",
        "withContext",
        "Dispatchers.Default",
        "Dispatchers.IO",
    ),
    steps = listOf(
        Own(
            TheoryCard(
                id = "report-screen-situation",
                title = "Файл, расчёт, экран",
                subtitle = "ситуация",
                definition = "Экран отчёта: прочитать файл старой библиотекой (она блокирует поток), " +
                    "посчитать статистику (2 с работы процессора) и показать.\n" +
                    "Три куска работы — три разных нужды: ждать, считать, рисовать. Какой поток дать " +
                    "каждому?",
                analogy = "Курьер, бухгалтер и продавец за прилавком — каждому своё рабочее место.",
            ),
        ),
        Own(
            TheoryCard(
                id = "dispatchers-first-look",
                title = "Dispatcher",
                subtitle = "диспетчер",
                definition = "Диспетчер решает, на каком потоке идёт корутина:\n" +
                    "• `Dispatchers.Main` — один главный поток: экран.\n" +
                    "• `Dispatchers.Default` — потоков по числу ядер: вычисления.\n" +
                    "• `Dispatchers.IO` — до 64 потоков: блокирующее ожидание.",
                analogy = "Диспетчер такси: решает, какая машина повезёт заказ.",
                code = """
                    val text = withContext(Dispatchers.IO) {
                        file.readText()
                    }
                    val stats =
                        withContext(Dispatchers.Default) {
                            count(text)
                        }
                """.trimIndent(),
            ),
        ),
        Experiment(
            4,
            "default-cpu",
            description = "Задач на 2 больше, чем ядер, каждая считает 1 с на Default. Дорожки — потоки: " +
                "одновременно считают столько задач, сколько ядер, две ждут очереди. Больше потоков счёт " +
                "не ускорит. CoroutineName — подпись задачи.",
        ),
        Own(
            TheoryCard(
                id = "blocking-not-on-default",
                title = "Блокировка — в IO",
                subtitle = "почему не в Default",
                definition = "Потоков в Default мало — по числу ядер. Блокирующий вызов держит поток всё " +
                    "ожидание: несколько чтений файла — и считать уже некому.\n" +
                    "В IO потоков много: спящий поток не тратит процессор.\n" +
                    "suspend-запрос (Retrofit, Room) поток не держит — его не переключают.",
                analogy = "Бухгалтеров не сажают ждать звонка: для этого есть секретари.",
            ),
        ),
        Experiment(
            4,
            "default-blocking",
            description = "Те же задачи, но вместо счёта — Thread.sleep(1 с), как чтение файла. «На " +
                "Default»: потоков столько, сколько ядер, задачи идут пачками. «На IO»: все сразу, ~1 с.",
        ),
        Own(
            TheoryCard(
                id = "which-dispatcher-check",
                title = "Какой диспетчер",
                subtitle = "проверь себя",
                question = "Куда отправить:\n" +
                    "1. сжатие фото перед отправкой;\n" +
                    "2. запрос к базе старым блокирующим API;\n" +
                    "3. обновление списка на экране;\n" +
                    "4. `suspend`-вызов Retrofit?",
                definition = "1. `Default` — счёт.\n" +
                    "2. `IO` — блокирующее ожидание.\n" +
                    "3. `Main` — экран трогают только с главного потока.\n" +
                    "4. Никуда: suspend-вызов поток не держит, Retrofit сам main-safe.",
                analogy = "Не каждое письмо надо нести на почту: часть уходит сама.",
            ),
        ),
    ),
)

/*
 * Ситуация «30 загрузок разом» → limitedParallelism → опыт: окно в 2 потока → Semaphore для suspend-кода → опыт:
 * не больше 3 → проверь себя.
 */
private val howManyAtOnce = Lesson(
    number = 11,
    id = "how-many-at-once",
    title = "Сколько одновременно",
    question = "Как ограничить, сколько задач идёт одновременно?",
    goal = "поставить лимит: limitedParallelism — для блокирующих вызовов, Semaphore — для suspend.",
    introduces = listOf("limitedParallelism", "Semaphore"),
    requires = listOf("диспетчер", "Dispatchers.IO", "блокирующий вызов", "suspend-функция", "launch", "async"),
    steps = listOf(
        Own(
            TheoryCard(
                id = "thirty-uploads-situation",
                title = "30 загрузок",
                subtitle = "ситуация",
                definition = "Пользователь выбрал 30 фото, и приложение отправляет все разом. Слабый " +
                    "сервер отвечает ошибками, сеть забита, и даже первое фото грузится долго.\n" +
                    "Нужен лимит: не больше 3 загрузок одновременно, остальные ждут очереди.",
                analogy = "В примерочную пускают по трое, а не всю очередь сразу.",
            ),
        ),
        Own(
            TheoryCard(
                id = "limited-parallelism-first-look",
                title = "limitedParallelism",
                subtitle = "окно потоков",
                definition = "`Dispatchers.IO.limitedParallelism(3)` — диспетчер, у которого не больше 3 " +
                    "потоков из общего пула.\n" +
                    "Ограничивает потоки — значит, и блокирующие вызовы: старый SDK, соединения к базе. " +
                    "С окном в 1 поток запись в файл идёт строго по очереди.",
                analogy = "Три кассы из десяти открыты для этой очереди.",
                code = """
                    val three =
                        Dispatchers.IO.limitedParallelism(3)
                    photos.forEach { photo ->
                        scope.launch(three) {
                            sdk.upload(photo) // блокирует
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            4,
            "limited-parallelism",
            description = "Шесть задач с блокирующим Thread.sleep на окне в 2 потока. Дорожки — потоки: " +
                "задачи идут парами, остальные ждут. CoroutineName — подпись задачи.",
        ),
        Own(
            TheoryCard(
                id = "semaphore-first-look",
                title = "Semaphore",
                subtitle = "лимит для suspend-кода",
                definition = "suspend-запрос поток не держит: пока ждёт сеть, поток уходит к следующей " +
                    "корутине. Окно в 3 потока пропустит хоть 30 таких запросов.\n" +
                    "Лимит на сами запросы — `Semaphore(3)`.\n" +
                    "`withPermit` ждёт свободное разрешение, не занимая поток.",
                analogy = "Три ключа от примерочной: вошёл с ключом, вышел — отдал следующему.",
                code = """
                    val sem = Semaphore(3)
                    for (photo in photos) scope.launch {
                        sem.withPermit { api.upload(photo) }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            8,
            "semaphore-limit",
            description = "8 загрузок через mapLimited(3): внутри — async на каждую и Semaphore(3) с withPermit. " +
                "Полосы идут тройками, ждущие поток не занимают.",
        ),
        Own(
            TheoryCard(
                id = "window-for-suspend-check",
                title = "Окно для suspend",
                subtitle = "проверь себя",
                question = "`api.upload` — suspend-функция Retrofit. Сколько загрузок пойдёт одновременно?",
                code = """
                    val three =
                        Dispatchers.IO.limitedParallelism(3)
                    photos.forEach { photo ->
                        scope.launch(three) {
                            api.upload(photo)
                        }
                    }
                """.trimIndent(),
                definition = "Все 30. На ожидании ответа корутина отпускает поток, и окно в 3 потока " +
                    "успевает начать все загрузки.\n" +
                    "Для suspend-кода лимит ставят `Semaphore(3)` и `withPermit`.",
                analogy = "Три кассира могут принять хоть сто заказов, если еду готовят не они.",
            ),
        ),
    ),
)

/*
 * Ситуация «какая корутина упала» → CoroutineContext → опыт: элементы по ключам → наследование → опыт: дети
 * берут контекст родителя → проверь себя.
 */
private val contextAndInheritance = Lesson(
    number = 12,
    id = "coroutine-context",
    title = "Контекст корутины",
    question = "Что корутина несёт с собой и что передаёт детям?",
    goal = "собрать контекст корутины через + и предсказать, что получит дочерняя корутина.",
    introduces = listOf("CoroutineContext", "CoroutineName", "наследование контекста"),
    requires = listOf("Job", "диспетчер", "launch", "дочерняя корутина", "withContext", "cancel"),
    steps = listOf(
        Own(
            TheoryCard(
                id = "which-coroutine-situation",
                title = "Чья это корутина",
                subtitle = "ситуация",
                definition = "В логе: \"DefaultDispatcher-worker-3 @coroutine#17\". Какая из двадцати корутин " +
                    "экрана это написала — непонятно.\n" +
                    "Хочется подписать корутину и знать заранее, на каком потоке пойдёт `launch` внутри " +
                    "неё и отменится ли он вместе с ней.",
                analogy = "Посылка без накладной: что внутри и куда везти — не узнать.",
            ),
        ),
        Own(
            TheoryCard(
                id = "coroutine-context-first-look",
                title = "CoroutineContext",
                subtitle = "контекст корутины",
                definition = "Настройки корутины, по одному элементу на ключ:\n" +
                    "• `Job` — сама корутина: ждать, отменять;\n" +
                    "• диспетчер — на каком потоке;\n" +
                    "• `CoroutineName` — имя для логов и отладки.\n" +
                    "Элементы складывают через `+`, читают по ключу: `context[Job]`.",
                analogy = "Накладная посылки: номер, маршрут, получатель.",
                code = """
                    scope.launch(
                        Dispatchers.IO +
                            CoroutineName("sync"),
                    ) {
                        val job = coroutineContext[Job]
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            3,
            "context-elements",
            description = "Корутина A читает свой контекст по ключам. Диспетчер лежит под ключом " +
                "ContinuationInterceptor; обработчик ошибок добавил scope экрана — он из модуля «Ошибки». " +
                "+ заменяет имя A на B, minusKey убирает элемент.",
        ),
        Own(
            TheoryCard(
                id = "context-inheritance-first-look",
                title = "Наследование",
                subtitle = "что получает дочерняя корутина",
                definition = "`launch` внутри корутины берёт её контекст: диспетчер, имя, свои элементы.\n" +
                    "• Что передал в `launch` — заменяет элемент родителя.\n" +
                    "• `Job` всегда новый — дочерний: отменят родителя — отменят и его.",
                analogy = "Ребёнок живёт по адресу родителей, но паспорт у него свой.",
                code = """
                    scope.launch(CoroutineName("feed")) {
                        launch { } // имя feed
                        launch(CoroutineName("img")) { }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            3,
            "inheritance",
            description = "Родитель \"parent\" на Default. Первый ребёнок без своего имени — его дорожка и " +
                "строки лога тоже \"parent\", но Job свой. Второй задаёт имя child2, остальное — от родителя.",
        ),
        Own(
            TheoryCard(
                id = "child-context-check",
                title = "Что у ребёнка",
                subtitle = "проверь себя",
                question = "На каком диспетчере, с каким именем и с чьим Job идёт `save()`?",
                code = """
                    val ctx = Dispatchers.Main +
                        CoroutineName("feed")
                    scope.launch(ctx) {
                        launch(Dispatchers.IO) { save() }
                    }
                """.trimIndent(),
                definition = "• Диспетчер — `IO`: его передали в `launch`.\n" +
                    "• Имя — \"feed\": унаследовано.\n" +
                    "• `Job` — свой, дочерний от \"feed\": отменят \"feed\" — остановится и `save()`.",
                analogy = "Командировка: отдел и начальник прежние, а город — новый.",
            ),
        ),
    ),
)

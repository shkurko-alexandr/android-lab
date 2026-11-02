package shkurko.lab.coroutines.app.lessons

import shkurko.lab.coroutines.app.lessons.LessonStep.Experiment
import shkurko.lab.coroutines.app.lessons.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 3 — на каком потоке идёт корутина и сколько их идёт одновременно. */
internal val dispatchersModule: LessonModule by lazy {
    LessonModule(
        number = 3,
        title = "Потоки и диспетчеры",
        subtitle = "withContext, Main, IO, Default и лимиты",
        lessons = listOf(suspendIsNotBackground, chooseDispatcher, howManyAtOnce),
    )
}

/*
 * Ситуация «suspend не помог» → withContext и диспетчеры → опыт: фриз и его починка → опыт: IO и Default в одной
 * корутине → main-safe → проверь себя.
 */
private val suspendIsNotBackground = Lesson(
    number = 10,
    id = "suspend-not-background",
    title = "suspend — не фон",
    question = "Почему suspend-функция всё равно подвешивает экран и как увести работу с главного потока?",
    goal = "перенести тяжёлую работу в фон через withContext и сделать функцию безопасной для главного потока.",
    introduces = listOf("диспетчер", "withContext", "Dispatchers.Default", "Dispatchers.IO", "main-safe"),
    requires = listOf("корутина", "suspend-функция", "главный поток", "блокирующий вызов", "I/O-bound", "CPU-bound"),
    steps = listOf(
        Own(
            TheoryCard(
                id = "suspend-did-not-help-situation",
                title = "suspend не помог",
                subtitle = "ситуация",
                definition = "Фильтр для фото считается 2 секунды. Функцию пометили `suspend` и вызвали из " +
                    "корутины экрана — а экран всё равно замер.\n" +
                    "`suspend` говорит только, что функция **может** ждать. В другой поток он код не " +
                    "переносит: расчёт идёт там, где его вызвали, — на главном.",
                analogy = "Привычка прерываться — не навык делегировать: отложить задачу можешь, а делать её " +
                    "всё равно тебе.",
                code = """
                    suspend fun applyFilter(p: Photo) =
                        blur(p) // 2 с на главном
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "withcontext-first-look",
                title = "withContext",
                subtitle = "сходить в фон и вернуться",
                definition = "`withContext(диспетчер) { … }` выполняет блок на другом потоке; корутина ждёт " +
                    "результат и продолжает там, где была. Диспетчер — одна из настроек корутины (её " +
                    "контекста), весь контекст — в уроке 13.\n" +
                    "• `Dispatchers.Default` — вычисления (CPU-bound): фильтры, сортировка, JSON.\n" +
                    "• `Dispatchers.IO` — блокирующее ожидание (I/O-bound): файлы, база, старые клиенты.",
                analogy = "Сходить в соседний отдел за справкой и вернуться к своему столу.",
                code = """
                    suspend fun applyFilter(p: Photo) =
                        withContext(Dispatchers.Default) {
                            blur(p) // на фоне
                        }
                """.trimIndent(),
            ),
        ),
        Experiment(
            1,
            "suspend-not-background",
            description = "Шаг «На main»: suspend-функция считает 2 с прямо на главном потоке — пульс main " +
                "стоит, экран завис. Шаг «Через withContext»: тот же расчёт идёт на Default, main свободен, " +
                "результат показываем снова на main. CoroutineName — подпись дорожки.",
        ),
        Experiment(4, "pipeline"),
        Own(
            TheoryCard(
                id = "main-safe-first-look",
                title = "Main-Safe Function",
                subtitle = "можно звать с главного потока",
                definition = "Функция main-safe, если её можно вызвать с главного потока и он не замрёт: " +
                    "в фон она уходит сама.\n" +
                    "Переключает тот, кто делает долгую работу: репозиторий (сеть, база) или `PhotoFilters` " +
                    "(расчёт). " +
                    "Экран просто зовёт `applyFilter(photo)` в корутине и о потоках не думает.",
                analogy = "Курьер сам выбирает маршрут: тебе нужно только дождаться посылку.",
            ),
        ),
        Own(
            TheoryCard(
                id = "where-withcontext-check",
                title = "Где переключать",
                subtitle = "проверь себя",
                question = "`download` — блокирующий вызов. Где поставить `withContext` и с каким " +
                    "диспетчером?",
                code = """
                    // экран
                    scope.launch { show(repo.load()) }
                    // репозиторий
                    fun load() = api.download()
                """.trimIndent(),
                definition = "В репозитории, вокруг `api.download()`: `withContext(Dispatchers.IO)`. Тогда " +
                    "`load()` main-safe, и экран зовёт её прямо из корутины.\n" +
                    "Переключать на экране — значит повторять это в каждом месте вызова.",
                analogy = "Розетку меняют в стене один раз, а не носят переходник к каждому прибору.",
            ),
        ),
    ),
)

/*
 * Ситуация «фильтры затормозили» → сколько потоков у диспетчеров → опыт: Default по числу ядер → блокирующее — в IO
 * → опыт: сон на Default и на IO → проверь себя. Как выбирать между Default и IO, урок 10 уже сказал.
 */
private val chooseDispatcher = Lesson(
    number = 11,
    id = "choose-dispatcher",
    title = "Main, IO, Default",
    question = "Почему чтение файлов на Default тормозит вычисления и сколько потоков у каждого диспетчера?",
    goal = "выбрать диспетчер под задачу и не занять блокирующими вызовами потоки для вычислений.",
    introduces = listOf("Dispatchers.Main"),
    requires = listOf(
        "диспетчер",
        "главный поток",
        "пул потоков",
        "блокирующий вызов",
        "CPU-bound",
        "withContext",
        "Dispatchers.Default",
        "Dispatchers.IO",
    ),
    steps = listOf(
        Own(
            TheoryCard(
                id = "filters-slowed-down-situation",
                title = "Фильтры затормозили",
                subtitle = "ситуация",
                definition = "Фильтры фото шли на `Dispatchers.Default` и работали быстро. Потом туда же " +
                    "добавили чтение файлов старой библиотекой — она блокирует поток.\n" +
                    "Теперь фильтр иногда стартует с задержкой в секунды, хотя процессор почти не занят. Куда " +
                    "делись потоки?",
                analogy = "Бухгалтерам поручили ждать курьеров — считать стало некому.",
            ),
        ),
        Own(
            TheoryCard(
                id = "dispatchers-first-look",
                title = "Dispatcher",
                subtitle = "диспетчер",
                definition = "Диспетчер решает, на каком потоке идёт корутина. У каждого своё число потоков:\n" +
                    "• `Dispatchers.Main` — один, главный: экран.\n" +
                    "• `Dispatchers.Default` — по числу ядер: вычисления.\n" +
                    "• `Dispatchers.IO` — до 64: блокирующее ожидание.\n" +
                    "Как выбирать между Default и IO — урок 10; здесь — почему их не путают.",
                analogy = "Диспетчер такси: решает, какая машина повезёт заказ, а машин у него столько, сколько есть.",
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
    number = 12,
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

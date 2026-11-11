package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 4 — на каком потоке идёт корутина и сколько их идёт одновременно. */
internal val dispatchersModule: LessonModule by lazy {
    LessonModule(
        number = 4,
        title = "Потоки и диспетчеры",
        subtitle = "withContext, Main, IO, Default и лимиты",
        lessons = listOf(suspendIsNotBackground, chooseDispatcher, howManyAtOnce),
    )
}

private val dispatcherPicksThread = Claim(
    "`suspend` код в другой поток не переносит: корутина идёт на потоке, который выбрал диспетчер из её " +
        "контекста; Main — главный, Default — считать, IO — блокирующе ждать",
)
private val withContextSwitches = Claim(
    "`withContext(диспетчер)` выполняет блок на его потоках и возвращает результат туда, где корутина " +
        "была",
)
private val mainSafeFunction = Claim(
    "main-safe: в фон уходит та функция, что делает долгую работу, — её зовут с главного потока",
)

/*
 * Ситуация «suspend не помог» → диспетчер и три его вида → опыт: расчёт на main → withContext → опыт: IO и Default
 * в одной корутине → main-safe → проверь себя.
 */
private val suspendIsNotBackground = Lesson(
    number = 11,
    id = "suspend-not-background",
    title = "suspend — не фон",
    question = "Почему suspend-функция всё равно подвешивает экран и как увести работу с главного потока?",
    goal = "перенести тяжёлую работу в фон через withContext и сделать функцию безопасной для главного потока.",
    introduces = listOf(
        Concepts.dispatcher,
        Concepts.dispatchersMain,
        Concepts.dispatchersDefault,
        Concepts.dispatchersIo,
        Concepts.withContext,
        Concepts.mainSafe,
    ),
    claims = listOf(dispatcherPicksThread, withContextSwitches, mainSafeFunction),
    steps = listOf(
        Own(
            TheoryCard(
                id = "suspend-did-not-help-situation",
                title = "suspend не помог",
                subtitle = "ситуация",
                definition = "Редактор фото. Фильтр `blur` считает 2 с. Функцию пометили `suspend` и вызвали " +
                    "из корутины экрана — а экран всё равно замер на 2 с.\n" +
                    "Почему `suspend` не помог и куда девать расчёт?",
                code = """
                    suspend fun applyFilter(p: Photo) =
                        blur(p) // считает 2 с
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "dispatchers-first-look",
                title = "Dispatcher",
                subtitle = "диспетчер",
                definition = "`suspend` говорит только, что функция **может** приостановиться. Поток она не " +
                    "выбирает: это делает диспетчер — элемент контекста корутины (урок " +
                    "${lessonNumber("coroutine-context")}).\n" +
                    "• `Dispatchers.Main` — главный поток: экран.\n" +
                    "• `Dispatchers.Default` — фоновые потоки для вычислений (CPU-bound): фильтры, сортировка, " +
                    "JSON.\n" +
                    "• `Dispatchers.IO` — фоновые потоки для блокирующего ожидания (I/O-bound): файлы, база, " +
                    "старые SDK.",
                analogy = "Диспетчер такси: решает, какая машина повезёт заказ.",
            ),
            serves = listOf(dispatcherPicksThread),
        ),
        Experiment(
            1,
            "suspend-not-background",
            description = "Корутина экрана идёт на main и зовёт suspend-функцию applyFilter(), а та считает 2 с. " +
                "Уведёт ли пометка suspend расчёт с main и что будет с пульсом main на таймлайне? Предскажи и " +
                "запусти.",
            serves = listOf(dispatcherPicksThread),
        ),
        Own(
            TheoryCard(
                id = "withcontext-first-look",
                title = "withContext",
                subtitle = "сходить в фон и вернуться",
                definition = "`withContext(диспетчер) { … }` выполняет блок на потоках этого диспетчера. " +
                    "Корутина тем временем приостановлена и свой поток не держит.\n" +
                    "Блок вернул значение — корутина продолжает на прежнем диспетчере, уже с результатом. На " +
                    "время блока в контексте меняется только диспетчер, имя остаётся.",
                analogy = "Сходить в соседний отдел за справкой и вернуться к своему столу.",
                code = """
                    val done = withContext(
                        Dispatchers.Default,
                    ) {
                        blur(photo) // на фоне
                    }
                    show(done) // снова на Main
                """.trimIndent(),
            ),
            serves = listOf(withContextSwitches),
        ),
        Experiment(
            4,
            "pipeline",
            description = "Корутина \"editor\" стартует на main, читает фото в withContext(IO), накладывает " +
                "фильтр в withContext(Default) и показывает результат. [worker-N] в логе — фоновый поток. Какие " +
                "строки пойдут на main, а какие — на фоне? Предскажи и запусти.",
            serves = listOf(withContextSwitches),
        ),
        Own(
            TheoryCard(
                id = "main-safe-first-look",
                title = "Main-Safe Function",
                subtitle = "можно звать с главного потока",
                definition = "Функция main-safe, если её можно вызвать с главного потока и он не замрёт: " +
                    "`withContext` у неё внутри.\n" +
                    "Переключает тот, кто делает долгую работу: репозиторий (файлы, база) или класс фильтров " +
                    "`PhotoFilters` (расчёт). Экран просто зовёт `applyFilter(photo)` в корутине и о потоках не думает.",
                analogy = "Посудомойка сама греет воду: подключил к холодной — и не думаешь, где взять горячую.",
                code = """
                    // PhotoFilters
                    suspend fun applyFilter(p: Photo) =
                        withContext(Dispatchers.Default) {
                            blur(p)
                        }
                    // экран
                    scope.launch { show(applyFilter(p)) }
                """.trimIndent(),
            ),
            serves = listOf(mainSafeFunction),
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
                definition = "В репозитории, вокруг `api.download()`: `withContext(Dispatchers.IO)`, и " +
                    "`load()` становится `suspend`. Тогда она main-safe, и экран зовёт её прямо из корутины.\n" +
                    "Переключать на экране — значит повторять это в каждом месте вызова.",
            ),
            serves = listOf(withContextSwitches, mainSafeFunction),
        ),
    ),
)

private val dispatcherThreadCount = Claim(
    "у диспетчера свой запас потоков: Main — один, Default — по числу ядер, IO — до 64",
)
private val blockingGoesToIo = Claim(
    "блокирующий вызов на Default держит поток, нужный вычислениям, — блокировку уводят в IO; " +
        "suspend-вызов поток не держит, его не переключают",
)

/*
 * Ситуация «фильтры затормозили» → сколько потоков у диспетчеров → опыт: Default по числу ядер → блокирующее — в IO
 * → опыт: сон на Default и на IO → проверь себя: диспетчер для четырёх работ.
 */
private val chooseDispatcher = Lesson(
    number = 12,
    id = "choose-dispatcher",
    title = "Main, IO, Default",
    question = "Почему чтение файлов на Default тормозит вычисления и сколько потоков у каждого диспетчера?",
    goal = "выбрать диспетчер под задачу и не занять блокирующими вызовами потоки для вычислений.",
    introduces = emptyList(),
    claims = listOf(dispatcherThreadCount, blockingGoesToIo),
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
            ),
        ),
        Own(
            TheoryCard(
                id = "dispatcher-threads-first-look",
                title = "Сколько потоков",
                subtitle = "у каждого диспетчера",
                definition = "У диспетчера свой запас потоков:\n" +
                    "• `Main` — один, главный.\n" +
                    "• `Default` — по числу ядер, как пул из урока ${lessonNumber("wait-or-compute")}: больше " +
                    "потоков счёт не ускорит.\n" +
                    "• `IO` — до 64, даже на телефоне с 8 ядрами.\n" +
                    "Default и IO берут потоки из одного общего пула — поэтому в логе у них одни имена " +
                    "`worker-N`. Все потоки диспетчера заняты — новая корутина ждёт в его очереди.",
            ),
            serves = listOf(dispatcherThreadCount),
        ),
        Experiment(
            4,
            "default-cpu",
            description = "Фильтров на 2 больше, чем ядер, каждый считает 1 с на Default — как пул в опыте 2.6, " +
                "но теперь это диспетчер. Сколько фильтров начнут сразу и когда будут готовы остальные? " +
                "Предскажи и запусти.",
            serves = listOf(dispatcherThreadCount),
        ),
        Own(
            TheoryCard(
                id = "blocking-not-on-default",
                title = "Блокировка — в IO",
                subtitle = "почему не в Default",
                definition = "Блокирующий вызов держит поток всё ожидание. На Default потоков по числу ядер: " +
                    "несколько чтений файла — и считать уже некому.\n" +
                    "В IO потоков много: спящий поток процессор не тратит, пусть ждут там.\n" +
                    "suspend-запрос (`api.load()`) поток не держит — его никуда не переключают.",
                analogy = "Бухгалтеров не сажают ждать звонка: для этого есть секретари.",
            ),
            serves = listOf(blockingGoesToIo),
        ),
        Experiment(
            4,
            "default-blocking",
            description = "Теперь столько же фото не считаются, а читаются с диска: Thread.sleep(1000) держит " +
                "поток. За сколько прочитаются все фото в шаге «На Default» и в шаге «На IO»? Предскажи и " +
                "запусти.",
            serves = listOf(blockingGoesToIo),
        ),
        Own(
            TheoryCard(
                id = "busy-default-check",
                title = "Какой диспетчер",
                subtitle = "проверь себя",
                question = "Какой диспетчер нужен каждой работе?\n" +
                    "1. Сжать фото в JPEG.\n" +
                    "2. Прочитать запись старым блокирующим API базы.\n" +
                    "3. Обновить список на экране.\n" +
                    "4. Вызвать suspend-функцию `api.load()`.",
                definition = "1. `Default` — считает.\n" +
                    "2. `IO` — держит поток ожиданием.\n" +
                    "3. `Main` — экран трогают только с главного потока.\n" +
                    "4. Никакой: suspend-вызов поток не держит — его зовут прямо из корутины на `Main`.",
            ),
            serves = listOf(blockingGoesToIo),
        ),
    ),
)

private val limitedParallelismCapsThreads = Claim(
    "`limitedParallelism(n)` — не больше n потоков из пула: лимит для блокирующих вызовов",
)
private val semaphoreCapsRequests = Claim(
    "suspend-вызов поток не держит, окно потоков его не ограничит; лимит на сами запросы — `Semaphore(n)` " +
        "и `withPermit`",
)

/*
 * Ситуация «30 загрузок разом» → limitedParallelism → опыт: окно в 2 потока → Semaphore для suspend-кода → опыт:
 * не больше 3 → проверь себя.
 */
private val howManyAtOnce = Lesson(
    number = 13,
    id = "how-many-at-once",
    title = "Сколько одновременно",
    question = "Как ограничить, сколько задач идёт одновременно?",
    goal = "поставить лимит: limitedParallelism — для блокирующих вызовов, Semaphore — для suspend.",
    introduces = listOf(Concepts.limitedParallelism, Concepts.semaphore),
    claims = listOf(limitedParallelismCapsThreads, semaphoreCapsRequests),
    steps = listOf(
        Own(
            TheoryCard(
                id = "thirty-uploads-situation",
                title = "30 загрузок",
                subtitle = "ситуация",
                definition = "Пользователь выбрал 30 фото, и редактор отправляет все разом. Слабый " +
                    "сервер отвечает ошибками, сеть забита, и даже первое фото грузится долго.\n" +
                    "Нужен лимит: не больше 3 загрузок одновременно, остальные ждут очереди. Как его поставить?",
            ),
        ),
        Own(
            TheoryCard(
                id = "limited-parallelism-first-look",
                title = "limitedParallelism",
                subtitle = "окно потоков",
                definition = "`Dispatchers.IO.limitedParallelism(3)` — диспетчер, у которого не больше 3 " +
                    "потоков из общего пула.\n" +
                    "Ограничивает потоки — значит, и блокирующие вызовы: каждый держит поток, пока ждёт. " +
                    "Так ограничивают старый блокирующий SDK.",
                analogy = "На мойке открыты три поста: машины моют по три, остальные ждут в очереди.",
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
            serves = listOf(limitedParallelismCapsThreads),
        ),
        Experiment(
            4,
            "limited-parallelism",
            description = "Шесть фото отправляет блокирующий SDK — Thread.sleep(800) — на окне в 3 потока. " +
                "Сколько отправок пойдёт одновременно и за сколько уйдут все шесть? Предскажи и запусти.",
            serves = listOf(limitedParallelismCapsThreads),
        ),
        Own(
            TheoryCard(
                id = "semaphore-first-look",
                title = "Semaphore",
                subtitle = "лимит для suspend-кода",
                definition = "Окно потоков suspend-запросы не ограничит: ждущий запрос поток отпускает.\n" +
                    "`Semaphore(3)` из `kotlinx.coroutines.sync` — 3 разрешения. `withPermit { … }` берёт " +
                    "разрешение на время блока; свободных нет — корутина ждёт, не занимая поток.",
                analogy = "Три ключа от примерочной: вошёл с ключом, вышел — отдал следующему.",
                code = """
                    val sem = Semaphore(3)
                    for (photo in photos) scope.launch {
                        sem.withPermit { api.upload(photo) }
                    }
                """.trimIndent(),
            ),
            serves = listOf(semaphoreCapsRequests),
        ),
        Experiment(
            8,
            "semaphore-limit",
            description = "Восемь фото, у каждого своя корутина; suspend-отправка — внутри sem.withPermit, " +
                "разрешений 3. Как пойдут отправки и за сколько уйдут все восемь? Предскажи и запусти.",
            serves = listOf(semaphoreCapsRequests),
        ),
        Own(
            TheoryCard(
                id = "window-for-suspend-check",
                title = "Окно для suspend",
                subtitle = "проверь себя",
                question = "`api.upload` — suspend-функция. Сколько из 30 загрузок окно пропустит одновременно?",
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
                    "успевает начать все загрузки — лимита нет.\n" +
                    "Для suspend-кода лимит ставят `Semaphore(3)` и `withPermit`.",
            ),
            serves = listOf(semaphoreCapsRequests),
        ),
    ),
)

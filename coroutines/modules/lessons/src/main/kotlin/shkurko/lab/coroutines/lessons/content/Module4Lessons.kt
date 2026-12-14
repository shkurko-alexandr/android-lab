package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.experiments.dispatchers.dispatchersExperiments
import shkurko.lab.coroutines.experiments.parallel.parallelExperiments
import shkurko.lab.coroutines.experiments.suspension.suspendExperiments
import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Card
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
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
    "на каком потоке идёт корутина, решает диспетчер из её контекста, а не пометка `suspend`",
)
private val withContextSwitches = Claim(
    "`withContext(диспетчер)` выполняет блок на потоках этого диспетчера, а потом возвращает корутину на прежний",
)
private val mainSafeFunction = Claim(
    "main-safe функция сама уводит свою долгую работу в фон, поэтому её можно звать с главного потока",
)

/*
 * Ситуация «suspend не помог» → диспетчер и три его вида → опыт: расчёт на main → withContext → опыт: IO и Default
 * в одной корутине → main-safe → проверь себя.
 */
private val suspendIsNotBackground = Lesson(
    number = 11,
    id = "suspend-not-background",
    title = "suspend — не фон",
    question = "Как увести долгую работу с главного потока?",
    goal = "увести долгую работу функции в фон через withContext, чтобы её можно было звать с главного потока.",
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
        Card(
            TheoryCard(
                id = "suspend-did-not-help-situation",
                title = "suspend не помог",
                subtitle = "ситуация",
                definition = "Редактор фото. Фильтр `blur` считает 2s. Его обернули в suspend-функцию " +
                    "`applyFilter` и вызвали из корутины экрана — а экран всё равно замер на 2s.\n" +
                    "Почему пометка `suspend` не помогла?",
                code = """
                    suspend fun applyFilter(p: Photo) =
                        blur(p) // считает 2s
                    // экран
                    scope.launch { show(applyFilter(p)) }
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "dispatchers-first-look",
                title = "Dispatcher",
                subtitle = "диспетчер — выбирает поток",
                definition = "Пометка `suspend` разрешает функции приостанавливаться, но поток не меняет: " +
                    "`applyFilter` считает на том же потоке, что и вызвавшая её корутина.\n" +
                    "Поток корутине выбирает диспетчер — элемент её контекста (урок " +
                    "${lessonNumber("coroutine-context")}):\n" +
                    "• `Dispatchers.Main` — главный поток. Он в контексте scope экрана, поэтому фильтр и " +
                    "считался на главном;\n" +
                    "• `Dispatchers.Default` — фоновые потоки для вычислений: фильтры, сортировка, разбор JSON;\n" +
                    "• `Dispatchers.IO` — фоновые потоки для блокирующих вызовов: файлы, база, старые библиотеки.",
                analogy = "Диспетчер такси: решает, какая машина повезёт пассажира.",
            ),
            serves = listOf(dispatcherPicksThread),
        ),
        Experiment(suspendExperiments, "suspend-not-background", serves = listOf(dispatcherPicksThread)),
        Card(
            TheoryCard(
                id = "withcontext-first-look",
                title = "withContext",
                subtitle = "сменить контекст на время блока",
                definition = "`withContext` на время блока заменяет диспетчер в контексте корутины. В коде " +
                    "ниже блок идёт на потоках `Default`.\n" +
                    "Блок кончился — корутина возвращается на прежний диспетчер: `show(done)` идёт уже на " +
                    "главном потоке.\n" +
                    "`withContext` — suspend-функция: корутина ждёт блок, не держа главный поток.",
                analogy = "Сходить в соседний отдел за справкой и вернуться к своему столу.",
                code = """
                    val done = withContext(
                        Dispatchers.Default,
                    ) {
                        blur(p) // на Default
                    }
                    show(done) // снова на Main
                """.trimIndent(),
            ),
            serves = listOf(withContextSwitches),
        ),
        Experiment(dispatchersExperiments, "pipeline", serves = listOf(withContextSwitches)),
        Card(
            TheoryCard(
                id = "main-safe-first-look",
                title = "Main-Safe Function",
                subtitle = "можно звать с главного потока",
                definition = "Функция main-safe, если её можно звать с главного потока и экран не замрёт.\n" +
                    "Для этого она сама уводит свою долгую работу в фон: `withContext` стоит внутри функции, " +
                    "а не там, где её зовут. Экран вызывает `applyFilter(p)` из корутины и о потоках не думает.",
                analogy = "Посудомойка сама греет воду: подключил к холодной — и не думаешь, где взять горячую.",
                code = """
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
        Card(
            TheoryCard(
                id = "where-withcontext-check",
                title = "Где переключать",
                subtitle = "проверь себя",
                question = "`readBytes` — блокирующий вызов: читает файл 2s. Что изменить, чтобы `photo()` " +
                    "стала main-safe?",
                code = """
                    // экран
                    scope.launch { show(repo.photo()) }
                    // репозиторий
                    fun photo() = file.readBytes()
                """.trimIndent(),
                definition = "Внутри `photo()`: обернуть чтение в `withContext` с диспетчером `IO` и пометить " +
                    "функцию `suspend`.\n" +
                    "Экран менять не нужно: он уже зовёт её из корутины.",
            ),
            serves = listOf(withContextSwitches, mainSafeFunction),
        ),
    ),
)

private val dispatcherThreadCount = Claim(
    "у каждого диспетчера своё число потоков: Main — один, Default — по числу ядер, IO — до 64",
)
private val blockingGoesToIo = Claim(
    "блокирующий вызов занимает поток диспетчера на всё ожидание, поэтому его место — в IO, а не в Default",
)

/*
 * Ситуация «фильтры затормозили» → сколько потоков у диспетчеров → опыт: чтение заняло Default, фильтры ждут →
 * блокирующее — в IO → опыт: чтение на IO, фильтры не ждут → проверь себя: диспетчер для четырёх работ. Про suspend-вызов нового не
 * говорим: «не держит поток» объяснил урок 4, здесь — перенос.
 */
private val chooseDispatcher = Lesson(
    number = 12,
    id = "choose-dispatcher",
    title = "Main, IO, Default",
    question = "Чем Default отличается от IO, если оба — фоновые?",
    goal = "выбрать диспетчер для работы: вычислениям — Default, блокирующим вызовам — IO.",
    introduces = emptyList(),
    claims = listOf(dispatcherThreadCount, blockingGoesToIo, coroutineFreesThread),
    steps = listOf(
        Card(
            TheoryCard(
                id = "filters-slowed-down-situation",
                title = "Фильтры затормозили",
                subtitle = "ситуация",
                definition = "Редактор фото. Фильтры считались на `Dispatchers.Default` и работали быстро. " +
                    "Потом туда же добавили чтение файлов.\n" +
                    "Теперь фильтр иногда ждёт старта секунду и дольше, хотя процессор почти свободен. " +
                    "Чем чтение файлов помешало фильтрам?",
            ),
        ),
        Card(
            TheoryCard(
                id = "dispatcher-threads-first-look",
                title = "Сколько потоков",
                subtitle = "у каждого диспетчера",
                definition = "У каждого диспетчера своё число потоков:\n" +
                    "• `Main` — один, главный;\n" +
                    "• `Default` — столько, сколько ядер: больше потоков вычисления не ускорят " +
                    "(урок ${lessonNumber("wait-or-compute")});\n" +
                    "• `IO` — до 64.\n" +
                    "Все потоки диспетчера заняты — следующая корутина ждёт в его очереди, пока один не " +
                    "освободится.",
            ),
            serves = listOf(dispatcherThreadCount),
        ),
        Experiment(dispatchersExperiments, "default-busy", serves = listOf(dispatcherThreadCount)),
        Card(
            TheoryCard(
                id = "blocking-not-on-default",
                title = "Блокировка — в IO",
                subtitle = "почему не в Default",
                definition = "Блокирующий вызов держит поток всё ожидание (урок " +
                    "${lessonNumber("wait-or-compute")}). На `Default` потоков мало — по числу ядер: несколько " +
                    "чтений файла займут их все, и фильтрам считать не на чем.\n" +
                    "В `IO` потоков много, а ждущий поток процессор не занимает. Поэтому блокирующие вызовы " +
                    "ждут там и вычислениям не мешают.\n" +
                    "Считать на `IO` незачем: ядер столько же, лишние потоки фильтр не ускорят.",
                analogy = "Анализы ждут в коридоре, а не в кабинете врача: кабинетов мало, а в коридоре " +
                    "места хватит всем.",
                code = """
                    withContext(Dispatchers.IO) {
                        file.readBytes() // ждёт диск
                    }
                    withContext(Dispatchers.Default) {
                        blur(photo) // считает
                    }
                """.trimIndent(),
            ),
            serves = listOf(blockingGoesToIo),
        ),
        Experiment(dispatchersExperiments, "reads-on-io", serves = listOf(blockingGoesToIo)),
        Card(
            TheoryCard(
                id = "busy-default-check",
                title = "Какой диспетчер",
                subtitle = "проверь себя",
                question = "Корутина экрана идёт на `Main`. На какой диспетчер перейти для каждой работы?\n" +
                    "1. Сжать фото в JPEG.\n" +
                    "2. Прочитать запись старым блокирующим API базы.\n" +
                    "3. Обновить список на экране.\n" +
                    "4. Вызвать suspend-функцию `api.load()`: она ждёт ответа, не блокируя поток.",
                definition = "1. `Default` — считает.\n" +
                    "2. `IO` — держит поток ожиданием.\n" +
                    "3. Остаться на `Main` — экран меняют только с главного потока.\n" +
                    "4. Остаться на `Main`: на ожидании корутина поток не держит " +
                    "(урок ${lessonNumber("what-is-coroutine")}).",
            ),
            serves = listOf(blockingGoesToIo, coroutineFreesThread),
        ),
    ),
)

private val limitedParallelismCapsThreads = Claim(
    "`limitedParallelism(n)` ограничивает потоки, а не корутины: это лимит для блокирующих вызовов, но не для " +
        "suspend",
)
private val semaphoreCapsRequests = Claim(
    "`Semaphore(n)` пускает в блок `withPermit` не больше n корутин сразу — лимит для suspend-вызовов",
)

/*
 * Ситуация «Много фото разом» → limitedParallelism → опыт: окно в 2 потока, блокирующая и suspend-отправка →
 * Semaphore для suspend-кода → опыт: два разрешения → проверь себя: чем ограничить блокирующий вызов и чем — suspend. Что окно не держит suspend,
 * показывает второй шаг опыта с окном: владельцу и читателям это было неочевидно на словах.
 */
private val howManyAtOnce = Lesson(
    number = 13,
    id = "how-many-at-once",
    title = "Сколько одновременно",
    question = "Как ограничить, сколько задач идёт одновременно?",
    goal = "ограничить число одновременных задач: блокирующих — через limitedParallelism, suspend — через " +
        "Semaphore.",
    introduces = listOf(Concepts.limitedParallelism, Concepts.semaphore),
    claims = listOf(limitedParallelismCapsThreads, semaphoreCapsRequests),
    steps = listOf(
        Card(
            TheoryCard(
                id = "thirty-uploads-situation",
                title = "Много фото разом",
                subtitle = "ситуация",
                definition = "Редактор фото. Пользователь выбрал 30 фото, и старая блокирующая библиотека " +
                    "отправляет на сервер все разом. Слабый сервер отвечает ошибками, и даже первое фото " +
                    "уходит долго.\n" +
                    "Нужен лимит: не больше 2 отправок одновременно, остальные ждут очереди. Как его поставить?",
            ),
        ),
        Card(
            TheoryCard(
                id = "limited-parallelism-first-look",
                title = "limitedParallelism",
                subtitle = "окно потоков",
                definition = "Отправку запускают не прямо на `IO`, а на его окне: `limitedParallelism` с числом 2 " +
                    "даёт диспетчер, у которого не больше 2 потоков сразу.\n" +
                    "Окно считает потоки, а не корутины. Блокирующая отправка держит поток, пока ждёт ответа: " +
                    "2 потока — 2 отправки сразу, остальные ждут.",
                analogy = "В парикмахерской два кресла: стригут по двое, остальные ждут в очереди.",
                code = """
                    val twoThreads = Dispatchers.IO
                        .limitedParallelism(2)
                    photos.forEach { photo ->
                        scope.launch(twoThreads) {
                            sdk.upload(photo) // блокирует
                        }
                    }
                """.trimIndent(),
            ),
            serves = listOf(limitedParallelismCapsThreads),
        ),
        Experiment(dispatchersExperiments, "limited-parallelism", serves = listOf(limitedParallelismCapsThreads)),
        Card(
            TheoryCard(
                id = "semaphore-first-look",
                title = "Semaphore",
                subtitle = "лимит для suspend-кода",
                definition = "Suspend-отправку окно потоков не ограничило — её ограничивает `Semaphore(2)`: " +
                    "2 разрешения. Он из библиотеки корутин, а не из Java. " +
                    "`withPermit { … }` берёт разрешение на время блока. Свободных нет — корутина ждёт, не " +
                    "занимая поток.",
                analogy = "Два ключа от примерочной: вошёл с ключом, вышел — отдал следующему.",
                code = """
                    val sem = Semaphore(2)
                    for (photo in photos) scope.launch {
                        sem.withPermit { api.upload(photo) }
                    }
                """.trimIndent(),
            ),
            serves = listOf(semaphoreCapsRequests),
        ),
        Experiment(parallelExperiments, "semaphore-limit", serves = listOf(semaphoreCapsRequests)),
        Card(
            TheoryCard(
                id = "window-for-suspend-check",
                title = "Чем ограничить",
                subtitle = "проверь себя",
                question = "В каждом случае — не больше 2 вызовов одновременно. Чем ограничить?\n" +
                    "1. Чтение из старой базы — блокирующий вызов.\n" +
                    "2. Поиск на сервере — suspend-функция, поток не блокирует.",
                definition = "1. `limitedParallelism` у `IO`\n" +
                    "2. `Semaphore` и `withPermit`\n" +
                    "Окно ограничивает потоки, а suspend-вызов на ожидании поток не держит.",
            ),
            serves = listOf(limitedParallelismCapsThreads, semaphoreCapsRequests),
        ),
    ),
)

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
        Own(
            TheoryCard(
                id = "suspend-did-not-help-situation",
                title = "suspend не помог",
                subtitle = "ситуация",
                definition = "Редактор фото. Фильтр `blur` считает 2 с. Его обернули в suspend-функцию " +
                    "`applyFilter` и вызвали из корутины экрана — а экран всё равно замер на 2 с.\n" +
                    "Почему пометка `suspend` не помогла?",
                code = """
                    suspend fun applyFilter(p: Photo) =
                        blur(p) // считает 2 с
                    // экран
                    scope.launch { show(applyFilter(p)) }
                """.trimIndent(),
            ),
        ),
        Own(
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
                analogy = "Диспетчер такси: решает, какая машина повезёт заказ.",
            ),
            serves = listOf(dispatcherPicksThread),
        ),
        Experiment(1, "suspend-not-background", serves = listOf(dispatcherPicksThread)),
        Own(
            TheoryCard(
                id = "withcontext-first-look",
                title = "withContext",
                subtitle = "сходить в фон и вернуться",
                definition = "`withContext(Dispatchers.Default) { … }` на время блока заменяет диспетчер в " +
                    "контексте корутины: блок идёт на потоках `Default`.\n" +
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
        Experiment(4, "pipeline", serves = listOf(withContextSwitches)),
        Own(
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
        Own(
            TheoryCard(
                id = "where-withcontext-check",
                title = "Где переключать",
                subtitle = "проверь себя",
                question = "`readBytes` — блокирующий вызов: читает файл 2 с. Что изменить, чтобы `photo()` " +
                    "стала main-safe?",
                code = """
                    // экран
                    scope.launch { show(repo.photo()) }
                    // репозиторий
                    fun photo() = file.readBytes()
                """.trimIndent(),
                definition = "Внутри `photo()`: обернуть чтение в `withContext(Dispatchers.IO)` и пометить " +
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
        Own(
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
        Own(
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
        Experiment(4, "default-busy", serves = listOf(dispatcherThreadCount)),
        Own(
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
                analogy = "Помощнику, который висит на телефоне, нож не дают: ножей и так мало.",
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
        Experiment(4, "reads-on-io", serves = listOf(blockingGoesToIo)),
        Own(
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
    "`limitedParallelism(n)` даёт диспетчер не больше чем с n потоками — лимит для блокирующих вызовов",
)
private val semaphoreCapsRequests = Claim(
    "suspend-вызовы окно потоков не ограничит — их ограничивает `Semaphore(n)`: в блок `withPermit` входит не " +
        "больше n корутин сразу",
)

/*
 * Ситуация «30 фото разом» → limitedParallelism → опыт: окно в 3 потока → Semaphore для suspend-кода → опыт:
 * три разрешения → проверь себя: окно в один поток и suspend-отправка.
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
        Own(
            TheoryCard(
                id = "thirty-uploads-situation",
                title = "30 фото разом",
                subtitle = "ситуация",
                definition = "Редактор фото. Пользователь выбрал 30 фото, и старая блокирующая библиотека " +
                    "отправляет на сервер все разом. Слабый сервер отвечает ошибками, и даже первое фото " +
                    "уходит долго.\n" +
                    "Нужен лимит: не больше 3 отправок одновременно, остальные ждут очереди. Как его поставить?",
            ),
        ),
        Own(
            TheoryCard(
                id = "limited-parallelism-first-look",
                title = "limitedParallelism",
                subtitle = "окно потоков",
                definition = "`Dispatchers.IO.limitedParallelism(3)` возвращает диспетчер с лимитом — окно " +
                    "потоков: он занимает не больше 3 потоков `IO` одновременно.\n" +
                    "Блокирующая отправка держит поток, пока ждёт ответа. Поэтому 3 потока — это 3 отправки " +
                    "сразу, остальные корутины ждут в очереди окна.",
                analogy = "В парикмахерской три кресла: стригут по трое, остальные ждут в очереди.",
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
        Experiment(4, "limited-parallelism", serves = listOf(limitedParallelismCapsThreads)),
        Own(
            TheoryCard(
                id = "semaphore-first-look",
                title = "Semaphore",
                subtitle = "лимит для suspend-кода",
                definition = "Suspend-отправка на ожидании поток не держит (урок " +
                    "${lessonNumber("what-is-coroutine")}), поэтому окно потоков её не ограничит.\n" +
                    "Её ограничивает `Semaphore(3)` из `kotlinx.coroutines.sync` — 3 разрешения. " +
                    "`withPermit { … }` берёт разрешение на время блока. Свободных нет — корутина ждёт, не " +
                    "занимая поток.",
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
        Experiment(8, "semaphore-limit", serves = listOf(semaphoreCapsRequests)),
        Own(
            TheoryCard(
                id = "window-for-suspend-check",
                title = "Окно для suspend",
                subtitle = "проверь себя",
                question = "`api.upload` — suspend-функция: ждёт ответа 1 с, не блокируя поток. За сколько " +
                    "уйдут 5 фото?",
                code = """
                    val one =
                        Dispatchers.IO.limitedParallelism(1)
                    photos.forEach { photo ->
                        scope.launch(one) {
                            api.upload(photo)
                        }
                    }
                """.trimIndent(),
                definition = "~1 с: все пять идут вместе. На ожидании ответа корутина отпускает поток " +
                    "(урок ${lessonNumber("what-is-coroutine")}), и окно начинает следующую отправку.\n" +
                    "Лимит для suspend-вызовов — `Semaphore`.",
            ),
            serves = listOf(limitedParallelismCapsThreads, semaphoreCapsRequests),
        ),
    ),
)

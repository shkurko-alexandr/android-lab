package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Form
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 7 — как корутина приостанавливается, продолжается и на каком потоке оказывается после этого. */
internal val insideModule: LessonModule by lazy {
    LessonModule(
        number = 7,
        title = "Под капотом",
        subtitle = "Continuation, мост из колбэка, возврат в поток",
        lessons = listOf(suspensionPoint, callbackBridge, backToThread),
    )
}

private val compilerSplitsFunction = Claim(
    "компилятор режет suspend-функцию по точкам приостановки; между ними `Continuation` хранит, что " +
        "дальше, и переменные",
)
private val suspendHandsContinuation = Claim(
    "приостановиться — отдать `Continuation` тому, кого ждёшь; он зовёт `resume`, и корутина продолжается " +
        "прямо внутри него",
)

/*
 * Ситуация «где я остановился» → точка приостановки и Continuation → опыт: светофор — состояние в строке кода →
 * Continuation руками → опыт: звонок → проверь себя.
 */
private val suspensionPoint = Lesson(
    number = 21,
    id = "suspension-point",
    title = "Точка приостановки",
    question = "Как корутина отпускает поток и потом продолжает с той же строки?",
    goal = "найти в коде точки приостановки и понять, что корутина хранит между ними.",
    introduces = listOf(Concepts.continuation),
    magic = listOf(Form("мост из колбэка в suspend", listOf(Concepts.suspendCancellable))),
    claims = listOf(compilerSplitsFunction, suspendHandsContinuation),
    steps = listOf(
        Own(
            TheoryCard(
                id = "resume-same-line-situation",
                title = "Где я остановился",
                subtitle = "ситуация",
                definition = "Экран погоды. Пока `api.city()` ждёт сеть, главный поток рисует кадры и " +
                    "обрабатывает касания.\n" +
                    "Через секунду ответ пришёл — и функция продолжает со второй строки, с `city` в руках. " +
                    "Где всё это время лежали её место и переменные, если поток был занят другим?",
                code = """
                    suspend fun weather() {
                        val city = api.city()
                        val days = api.forecast(city.id)
                        show(city, days)
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "continuation-first-look",
                title = "Continuation",
                subtitle = "продолжение",
                definition = "Точка приостановки — вызов suspend-функции, которая может ждать. Компилятор " +
                    "режет функцию на куски по таким точкам.\n" +
                    "`Continuation` — объект \"что делать дальше\": какой кусок следующий и значения " +
                    "переменных. Пока корутина ждёт, поток свободен: всё нужное лежит в нём.",
                analogy = "Закладка, в которой записана страница и что ты успел выписать.",
            ),
            serves = listOf(compilerSplitsFunction),
        ),
        Experiment(
            21,
            "traffic-light",
            description = "Светофор — одна корутина: красный, зелёный, жёлтый по очереди, между ними — delay. " +
                "Ни enum, ни таймеров. Где корутина хранит, какой свет следующий? Предскажи и запусти.",
            serves = listOf(compilerSplitsFunction),
        ),
        Own(
            TheoryCard(
                id = "continuation-by-hand",
                title = "Continuation руками",
                subtitle = "suspendCoroutine",
                definition = "Приостановиться — отдать `Continuation` тому, кого ждёшь. " +
                    "`suspendCoroutine { cont -> … }` приостанавливает корутину и даёт её `Continuation` в " +
                    "руки: можно положить его в поле `waiting` и позвать `cont.resume(x)` позже, из любого места.\n" +
                    "Если диспетчер не ставит продолжение в очередь (здесь так), корутина продолжится прямо " +
                    "внутри `resume`; про очередь — позже.\n" +
                    "Так снизу устроены `delay`, `await` и любая suspend-функция библиотеки.",
                code = """
                    suspend fun awaitGuest() =
                        suspendCoroutine { cont ->
                            waiting = cont // уснула
                        }
                    // позже, по звонку:
                    waiting?.resume("Соседка")
                """.trimIndent(),
            ),
            serves = listOf(suspendHandsContinuation),
        ),
        Experiment(
            1,
            "doorbell",
            description = "«Ждать звонка»: suspendCoroutine кладёт Continuation в поле. «Позвонить»: ring() " +
                "зовёт resume и пишет строки до и после него. Что окажется в логе раньше — «пришёл» или " +
                "«ring(): после resume»? Предскажи и запусти.",
            serves = listOf(suspendHandsContinuation),
        ),
        Own(
            TheoryCard(
                id = "count-suspension-points-check",
                title = "Сколько точек",
                subtitle = "проверь себя",
                question = "`auth` и `load` — suspend-функции, `log` и `save` — обычные. Сколько в `sync` " +
                    "точек приостановки и что хранит `Continuation` между ними?",
                code = """
                    suspend fun sync() {
                        val token = auth()
                        log("токен есть")
                        val data = load(token)
                        save(data)
                    }
                """.trimIndent(),
                definition = "Две: `auth()` и `load(token)`. Функция разрезана на три куска.\n" +
                    "Между `auth` и `load` `Continuation` хранит, что дальше — `log` и `load`, — и значение " +
                    "`token`. `log` и `save` — обычные вызовы: поток они не отпускают.",
            ),
            serves = listOf(compilerSplitsFunction),
        ),
    ),
)

private val bridgeHearsCancel = Claim(
    "`suspendCancellableCoroutine` слышит отмену: корутина выходит сразу, `invokeOnCancellation` " +
        "прерывает сам запрос",
)
private val bridgePassesError = Claim(
    "ошибку колбэка передаёт `resumeWithException`: мост бросает её, как обычная функция",
)

/*
 * Ситуация «колбэк в закрытый экран» → suspendCancellableCoroutine → опыт: отмена и мост → ошибка через мост
 * → опыт: onError стал catch → проверь себя: мост без invokeOnCancellation. Урок 6 показал мост снаружи (одна строка
 * loadAwait); здесь — внутри.
 */
private val callbackBridge = Lesson(
    number = 22,
    id = "callback-bridge",
    title = "Колбэк → suspend изнутри",
    question = "Как самому сделать suspend-функцию из API на колбэках, чтобы она слышала отмену и ошибки?",
    goal = "написать мост на suspendCancellableCoroutine: результат, ошибка и отмена запроса.",
    introduces = listOf(Concepts.suspendCancellable),
    claims = listOf(bridgeHearsCancel, bridgePassesError),
    steps = listOf(
        Own(
            TheoryCard(
                id = "callback-after-close-situation",
                title = "Колбэк в закрытый экран",
                subtitle = "ситуация",
                definition = "Старый SDK погоды отвечает колбэком. Мост в suspend написали сами — и закрыли " +
                    "экран посреди запроса.\n" +
                    "Корутина экрана отменена, а запрос идёт дальше, тратит сеть и через 3 с зовёт колбэк. " +
                    "А при ошибке SDK корутина повисает навсегда. Что не так с мостом?",
                code = """
                    suspendCoroutine { c ->
                        sdk.load(city,
                            { c.resume(it) },
                            { log(it) }) // ошибка
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "suspend-cancellable-first-look",
                title = "suspendCancellableCoroutine",
                subtitle = "мост, который слышит отмену",
                definition = "Как `suspendCoroutine`, но отменяемый: корутину отменили — она выходит сразу, " +
                    "не дожидаясь колбэка.\n" +
                    "`invokeOnCancellation { … }` — что сделать при отмене: прервать сам запрос.\n" +
                    "Готовые мосты библиотек устроены так же.",
                analogy = "Отменил бронь столика — ресторан сам снимает её, а не держит стол весь вечер.",
                code = """
                    suspendCancellableCoroutine { c ->
                        val r = sdk.load(city) {
                            c.resume(it)
                        }
                        c.invokeOnCancellation { r.stop() }
                    }
                """.trimIndent(),
            ),
            serves = listOf(bridgeHearsCancel),
        ),
        Experiment(
            1,
            "cancel-suspend",
            description = "Запрос погоды идёт 3 с, через 1 с — cancel(). Шаг «suspendCoroutine» — мост на " +
                "нём, шаг «Cancellable» — на suspendCancellableCoroutine с invokeOnCancellation. Когда " +
                "закончится корутина в каждом шаге и что станет с запросом на потоке legacy-api? Предскажи и " +
                "запусти.",
            serves = listOf(bridgeHearsCancel),
        ),
        Own(
            TheoryCard(
                id = "bridge-error-and-once",
                title = "Ошибка через мост",
                subtitle = "onError становится исключением",
                definition = "`resumeWithException(e)` — продолжить корутину исключением: мост бросит его, " +
                    "как обычная функция, и его поймает обычный `try`.\n" +
                    "В мост — второй колбэк: `{ c.resumeWithException(it) }`.",
                code = """
                    try {
                        show(load("Томск"))
                    } catch (e: IOException) {
                        showError()
                    }
                """.trimIndent(),
            ),
            serves = listOf(bridgePassesError),
        ),
        Experiment(
            1,
            "callback-error",
            description = "Пустой город — SDK зовёт onError на своём потоке, мост передаёт ошибку через " +
                "resumeWithException. Что напишет корутина \"weather\": погоду, ошибку из catch или " +
                "ничего? Предскажи и запусти.",
            serves = listOf(bridgePassesError),
        ),
        Own(
            TheoryCard(
                id = "bridge-bugs-check",
                title = "Мост без отмены запроса",
                subtitle = "проверь себя",
                question = "Экран закрыли посреди запроса. Что станет с корутиной и с самим запросом?",
                code = """
                    suspendCancellableCoroutine { c ->
                        val r = sdk.load(city,
                            { c.resume(it) },
                            { c.resumeWithException(it) })
                    }
                """.trimIndent(),
                definition = "Корутина выйдет сразу: мост слышит отмену. А запрос SDK идёт дальше и тратит " +
                    "сеть — прервать его некому, колбэк потом позовут впустую.\n" +
                    "Нужен `c.invokeOnCancellation { r.stop() }`.",
            ),
            serves = listOf(bridgeHearsCancel),
        ),
    ),
)

private val dispatcherQueuesContinuation = Claim(
    "диспетчер перехватывает каждое продолжение и ставит его в очередь своего потока: `launch(Main)` с " +
        "главного потока выполнится после текущего кода",
)
private val mainImmediateSkipsQueue = Claim(
    "`Main.immediate` не ставит в очередь, если код уже на главном потоке; на нём `viewModelScope` и " +
        "`lifecycleScope`",
)

/*
 * Ситуация «launch(Main) выполнился не сразу» → диспетчер перехватывает продолжение → опыт: launch(Main) на main →
 * Main.immediate → опыт: сразу и после паузы → проверь себя: порядок строк с viewModelScope.
 */
private val backToThread = Lesson(
    number = 23,
    id = "back-to-thread",
    title = "Возврат в поток",
    question = "Как корутина после паузы попадает на свой поток и почему launch(Main) на main идёт не сразу?",
    goal = "предсказать порядок строк с Main, Main.immediate и viewModelScope.",
    introduces = listOf(Concepts.interceptor, Concepts.immediate),
    claims = listOf(dispatcherQueuesContinuation, mainImmediateSkipsQueue),
    steps = listOf(
        Own(
            TheoryCard(
                id = "main-launch-later-situation",
                title = "Не сразу",
                subtitle = "ситуация",
                definition = "Нажали «Обновить погоду». Обработчик уже идёт на главном потоке. Он запускает " +
                    "корутину на `Dispatchers.Main`, чтобы показать спиннер, и пишет аналитику.\n" +
                    "В логе аналитика — первой, спиннер — после. Мы же и так на main — почему корутина ждала?",
                code = """
                    fun onRefresh() {
                        scope.launch(Dispatchers.Main) {
                            showSpinner() // 2-м
                        }
                        analytics("refresh") // 1-м
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "interceptor-first-look",
                title = "ContinuationInterceptor",
                subtitle = "диспетчер перехватывает resume",
                definition = "Диспетчер — элемент контекста, который перехватывает каждое продолжение " +
                    "корутины. `resume` не продолжает её сам, а отдаёт кусок диспетчеру — тот ставит его в " +
                    "очередь своего потока.\n" +
                    "`Dispatchers.Main` ставит в очередь главного потока, даже если мы уже на нём: кусок " +
                    "выполнится, когда текущий код закончится.\n" +
                    "В контексте диспетчер лежит под ключом `ContinuationInterceptor`.",
                analogy = "Окно выдачи работает по талонам — даже для тех, кто уже стоит рядом.",
            ),
            serves = listOf(dispatcherQueuesContinuation),
        ),
        Experiment(
            4,
            "main-immediate",
            description = "Код уже идёт на main и запускает корутину на Dispatchers.Main. Что окажется в " +
                "логе раньше: строка из корутины или строка после launch? Предскажи и запусти.",
            serves = listOf(dispatcherQueuesContinuation),
        ),
        Own(
            TheoryCard(
                id = "immediate-and-undispatched",
                title = "Main.immediate",
                subtitle = "без очереди, если уже на main",
                definition = "`Dispatchers.Main.immediate` не ставит кусок в очередь, если код уже на главном " +
                    "потоке: UI обновится в том же кадре. Пришло продолжение с другого потока — встанет в " +
                    "очередь, как у `Main`.\n" +
                    "`viewModelScope` и `lifecycleScope` держат его в своём контексте — `launch` без " +
                    "диспетчера берёт его оттуда.",
                analogy = "Окно для своих: без талона, если ты уже у окна.",
            ),
            serves = listOf(mainImmediateSkipsQueue),
        ),
        Experiment(
            4,
            "immediate-after-pause",
            description = "Тот же код на main, но корутина — на Dispatchers.Main.immediate, а внутри — пауза. " +
                "В каком порядке выйдут четыре строки? Предскажи и запусти.",
            serves = listOf(mainImmediateSkipsQueue),
        ),
        Own(
            TheoryCard(
                id = "lines-order-check",
                title = "Порядок строк",
                subtitle = "проверь себя",
                question = "Код идёт на главном потоке, в обработчике нажатия. В каком порядке напечатаются " +
                    "строки?",
                code = """
                    log("A")
                    viewModelScope.launch {
                        log("B")
                        delay(100)
                        log("C")
                    }
                    log("D")
                """.trimIndent(),
                definition = "A, B, D, C.\n" +
                    "`viewModelScope` — на `Main.immediate`: мы уже на main, и \"B\" печатается сразу. " +
                    "На `delay` корутина отпускает поток — \"D\" идёт раньше, а \"C\" — через 100 мс.",
            ),
            serves = listOf(mainImmediateSkipsQueue),
        ),
    ),
)

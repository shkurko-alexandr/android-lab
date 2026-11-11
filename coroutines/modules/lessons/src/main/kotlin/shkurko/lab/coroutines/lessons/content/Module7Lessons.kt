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
        subtitle = "Continuation, мост из колбэка, возврат в поток, ThreadLocal",
        lessons = listOf(suspensionPoint, callbackBridge, backToThread, threadLocalLesson),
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
 * Ситуация «как функция помнит, где была» → точка приостановки и Continuation → опыт: светофор — состояние в строке
 * кода → Continuation руками → опыт: звонок → проверь себя.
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
                definition = "Пока `api.user()` ждёт сеть, главный поток рисует кадры и обрабатывает " +
                    "касания других экранов.\n" +
                    "Через секунду ответ пришёл — и функция продолжает со второй строки, с `user` в руках. " +
                    "Где всё это время лежали её место и переменные, если поток был занят другим?",
                analogy = "Закладка в книге: отложил, почитал другую, вернулся — на той же странице.",
                code = """
                    suspend fun profile() {
                        val user = api.user()
                        val posts = api.posts(user.id)
                        show(user, posts)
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
                    "переменных.\n" +
                    "Приостановиться — отдать `Continuation` тому, кого ждём, и вернуть поток. Ответ пришёл — " +
                    "он зовёт `resume(значение)`, и корутина идёт дальше.",
                analogy = "Закладка, в которой записана страница и что ты успел выписать.",
            ),
        ),
        Experiment(
            21,
            "traffic-light",
            description = "Светофор — корутина: состояние — строка кода. Каждая пауза — точка приостановки: " +
                "корутина запоминает, на какой строке стоит, и отпускает поток. Ни enum, ни таймеров. " +
                "CoroutineName — подпись дорожки.",
        ),
        Own(
            TheoryCard(
                id = "continuation-by-hand",
                title = "Continuation руками",
                subtitle = "suspendCoroutine",
                definition = "`suspendCoroutine { cont -> … }` приостанавливает корутину и даёт её " +
                    "`Continuation` в руки. Можно положить его в поле и позвать `cont.resume(x)` позже, " +
                    "из любого места — корутина продолжится прямо внутри `resume`.\n" +
                    "Так снизу устроены `delay`, `await` и любая suspend-функция библиотеки.",
                analogy = "Оставил номер телефона: перезвонят — продолжишь разговор.",
                code = """
                    suspend fun awaitGuest() =
                        suspendCoroutine { cont ->
                            waiting = cont // уснула
                        }
                    // позже, по звонку:
                    waiting?.resume("Курьер")
                """.trimIndent(),
            ),
        ),
        Experiment(
            1,
            "doorbell",
            description = "«Ждать звонка»: suspendCoroutine кладёт Continuation в поле — корутина " +
                "приостановлена, а пульс main бежит: поток свободен. «Позвонить»: resume, и корутина " +
                "продолжается прямо внутри него — смотри порядок строк в логе.",
        ),
        Own(
            TheoryCard(
                id = "count-suspension-points-check",
                title = "Сколько точек",
                subtitle = "проверь себя",
                question = "`auth` и `load` — suspend-функции. Сколько в `sync` точек приостановки и что " +
                    "хранит `Continuation` между ними?",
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
 * Ситуация «колбэк пришёл в закрытый экран» → suspendCancellableCoroutine → опыт: отмена и мост → ошибка через мост
 * → опыт: onError стал catch → проверь себя. Урок 6 показал мост снаружи (одна строка loadAwait); здесь — внутри.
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
                definition = "SDK карты ищет адрес и отвечает колбэком. Мост в suspend написали сами — и " +
                    "закрыли экран посреди поиска.\n" +
                    "Корутина экрана отменена, а поиск идёт дальше, тратит сеть и через 5 с зовёт колбэк. " +
                    "А при ошибке SDK корутина повисает навсегда.",
                analogy = "Отменил заказ на сайте, а курьер всё равно едет — ему никто не сказал.",
                code = """
                    suspend fun find(a: String) =
                        suspendCoroutine { c ->
                            sdk.find(a) { c.resume(it) }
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
                    "Готовые мосты библиотек (Retrofit, Firebase, Play Services) устроены так же.",
                analogy = "Отменил заказ — сайт сам звонит курьеру и разворачивает его.",
                code = """
                    suspendCancellableCoroutine { c ->
                        val r = sdk.find(a,
                            { c.resume(it) },
                            { c.resumeWithException(it) })
                        c.invokeOnCancellation { r.stop() }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            1,
            "cancel-suspend",
            description = "Запрос погоды идёт 3 с, через 1 с — cancel(). «suspendCoroutine»: отмену не " +
                "слышит — дорожка ждёт колбэк, код после него выполняется. «Cancellable»: корутина " +
                "отменена сразу, invokeOnCancellation прерывает запрос — смотри поток legacy-api.",
        ),
        Own(
            TheoryCard(
                id = "bridge-error-and-once",
                title = "Ошибка через мост",
                subtitle = "и resume один раз",
                definition = "`resumeWithException(e)` — продолжить корутину исключением: мост бросит его, " +
                    "как обычная функция, и его поймает обычный `try`.\n" +
                    "Продолжить можно ровно один раз: второй `resume` — `IllegalStateException`. Колбэку, " +
                    "который зовётся много раз (локация, датчики), нужен другой мост — о нём позже.",
                analogy = "На письмо отвечают один раз; на рассылку подписываются.",
            ),
        ),
        Experiment(1, "callback-error"),
        Own(
            TheoryCard(
                id = "bridge-bugs-check",
                title = "Две дыры в мосте",
                subtitle = "проверь себя",
                question = "Что пойдёт не так с этим мостом?",
                code = """
                    suspendCoroutine { c ->
                        sdk.find(a,
                            onResult = { c.resume(it) },
                            onError = { log(it) },
                        )
                    }
                """.trimIndent(),
                definition = "1. Ошибка SDK только пишется в лог, `resume` не зовётся — корутина повиснет " +
                    "навсегда. Нужен `c.resumeWithException(it)`.\n" +
                    "2. `suspendCoroutine` не слышит отмену, а запрос не прервать. Нужен " +
                    "`suspendCancellableCoroutine` и `invokeOnCancellation`.",
            ),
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
 * Ситуация «launch(Main) выполнился позже» → диспетчер перехватывает возобновление → опыт: Main и Main.immediate →
 * immediate и UNDISPATCHED → опыт: три «сразу» → проверь себя: порядок строк.
 */
private val backToThread = Lesson(
    number = 23,
    id = "back-to-thread",
    title = "Возврат в поток",
    question = "Как корутина после паузы попадает на свой поток и почему launch(Main) на main идёт не сразу?",
    goal = "предсказать порядок строк с Main, Main.immediate и UNDISPATCHED.",
    introduces = listOf(Concepts.interceptor, Concepts.immediate),
    claims = listOf(dispatcherQueuesContinuation, mainImmediateSkipsQueue),
    steps = listOf(
        Own(
            TheoryCard(
                id = "main-launch-later-situation",
                title = "Не сразу",
                subtitle = "ситуация",
                definition = "Обработчик нажатия уже идёт на главном потоке. Он запускает корутину на " +
                    "`Dispatchers.Main`, чтобы показать спиннер, и пишет аналитику.\n" +
                    "В логе аналитика — первой, спиннер — после. Мы же и так на main — почему корутина ждала?",
                analogy = "Сотрудник стоит у окна выдачи, но всё равно берёт талон и ждёт очереди.",
                code = """
                    fun onClick() {
                        scope.launch(Dispatchers.Main) {
                            showSpinner() // 2-м
                        }
                        analytics("click") // 1-м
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
                    "В контексте диспетчер лежит под ключом `ContinuationInterceptor`; с 1.11 — только под ним.",
                analogy = "Окно выдачи работает по талонам — даже для тех, кто уже стоит рядом.",
            ),
        ),
        Experiment(
            4,
            "main-immediate",
            description = "Числа в логе — порядок строк. launch(Main) ставит корутину в очередь main — " +
                "\"5\" последней. Main.immediate видит, что мы уже на main, и выполняет сразу — \"3\". " +
                "Так устроен viewModelScope. CoroutineName — подпись корутины.",
        ),
        Own(
            TheoryCard(
                id = "immediate-and-undispatched",
                title = "immediate и UNDISPATCHED",
                subtitle = "без очереди",
                definition = "• `Dispatchers.Main.immediate` — не ставит в очередь, если уже на main, и так " +
                    "при каждом продолжении: UI обновится в том же кадре. На нём `viewModelScope` и " +
                    "`lifecycleScope`.\n" +
                    "• `start = CoroutineStart.UNDISPATCHED` — только старт сразу, до первой приостановки; " +
                    "дальше — свой диспетчер. Нужен, чтобы успеть подписаться до первого события.",
                analogy = "Окно для своих: без талона, если ты уже у окна.",
            ),
        ),
        Experiment(
            4,
            "immediate-compare",
            description = "Все три начинают сразу, на main, а после паузы расходятся. UNDISPATCHED — дальше " +
                "на своём диспетчере worker. Main.immediate — снова main, без лишнего кадра. Unconfined — " +
                "где разбудили (DefaultExecutor); в обычном коде его не используют.",
        ),
        Own(
            TheoryCard(
                id = "lines-order-check",
                title = "Порядок строк",
                subtitle = "проверь себя",
                question = "Код идёт на главном потоке, `Main` — это `Dispatchers.Main`. В каком порядке " +
                    "напечатаются строки?",
                code = """
                    log("1")
                    scope.launch(Main) { log("2") }
                    scope.launch(Main.immediate) {
                        log("3")
                    }
                    log("4")
                """.trimIndent(),
                definition = "1, 3, 4, 2.\n" +
                    "`Main` ставит \"2\" в очередь главного потока — она выполнится после текущего кода. " +
                    "`Main.immediate` видит, что мы уже на main, и печатает \"3\" сразу.",
            ),
        ),
    ),
)

/*
 * Ситуация «пропал requestId в логах» → ThreadLocal и смена потоков → опыт: значение потерялось → asContextElement
 * → опыт: значение на месте → проверь себя.
 */
private val threadLocalLesson = Lesson(
    number = 24,
    id = "thread-local",
    title = "ThreadLocal в корутинах",
    question = "Почему значение ThreadLocal теряется в корутине и как его сохранить?",
    goal = "передать значение ThreadLocal через корутину с asContextElement.",
    introduces = listOf(Concepts.threadLocal),
    steps = listOf(
        Own(
            TheoryCard(
                id = "lost-request-id-situation",
                title = "Пропал requestId",
                subtitle = "ситуация",
                definition = "Логгер берёт `requestId` из `ThreadLocal`, чтобы строки одного запроса было " +
                    "видно вместе. С корутинами в логах после `withContext(Dispatchers.IO)` пусто — а иногда " +
                    "стоит чужой `requestId`.",
                analogy = "Бейдж повесили на стул, а сотрудник пересел за другой стол.",
                code = """
                    requestId.set("r-42")
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            log("читаю") // id = null
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "thread-local-first-look",
                title = "ThreadLocal",
                subtitle = "значение на поток",
                definition = "`ThreadLocal` хранит своё значение у каждого потока.\n" +
                    "Корутина меняет потоки: каждое продолжение диспетчер может отдать другому потоку " +
                    "(урок ${lessonNumber("back-to-thread")}). Значение остаётся на старом потоке, а на новом — " +
                    "пусто или осталось от " +
                    "другой корутины.\n" +
                    "Так теряются MDC в логах и \"текущий пользователь\" в старых библиотеках.",
                analogy = "Записка на столе: пересел — записки нет, а за твой стол сел другой и читает её.",
            ),
        ),
        Experiment(
            3,
            "thread-local",
            description = "Ставим значение на main, корутина уходит на Default — там значения нет (null): " +
                "оно осталось на потоке main. CoroutineName — подпись корутины.",
        ),
        Own(
            TheoryCard(
                id = "as-context-element-first-look",
                title = "asContextElement",
                subtitle = "ThreadLocal в контексте",
                definition = "`threadLocal.asContextElement(значение)` — элемент контекста: при каждом " +
                    "продолжении корутина ставит значение на свой поток, а уходя — возвращает старое. " +
                    "Дети наследуют его, как любой элемент (урок ${lessonNumber("coroutine-context")}).\n" +
                    "Менять значение внутри корутины через `set` нельзя — потеряется. Новое значение — " +
                    "новым `withContext(…asContextElement(…))`.",
                analogy = "Бейдж на сотруднике, а не на стуле: куда пересел — там и бейдж.",
                code = """
                    val id = requestId
                        .asContextElement("r-42")
                    scope.launch(id) {
                        withContext(Dispatchers.IO) {
                            log("читаю") // id = r-42
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            3,
            "thread-local-element",
            description = "currentUser.asContextElement(\"bob\") — в контексте корутины. На Default " +
                "значение на месте, и у ребёнка тоже: корутина ставит его на любой поток, где идёт. " +
                "Так работает MDCContext в логгерах.",
        ),
        Own(
            TheoryCard(
                id = "thread-local-after-delay-check",
                title = "После паузы",
                subtitle = "проверь себя",
                question = "Что прочитает `get()` после `delay`?",
                code = """
                    scope.launch(Dispatchers.Default) {
                        user.set("alice")
                        delay(100)
                        log(user.get())
                    }
                """.trimIndent(),
                definition = "Как повезёт: после `delay` корутина может продолжиться на другом потоке " +
                    "Default — там `null` или значение другой корутины. А `alice` осталась на старом потоке, " +
                    "и её прочтёт чужой код.\n" +
                    "Надёжно — `launch(Dispatchers.Default + user.asContextElement(\"alice\"))`.",
            ),
        ),
    ),
)

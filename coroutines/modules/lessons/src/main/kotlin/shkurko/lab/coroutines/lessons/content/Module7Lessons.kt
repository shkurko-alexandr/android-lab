package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.experiments.dispatchers.dispatchersExperiments
import shkurko.lab.coroutines.experiments.suspension.suspendExperiments
import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Card
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.kit.theory.TheoryCard

/**
 * Модуль 7 — как корутина приостанавливается, продолжается и на каком потоке оказывается после этого. Сквозной
 * пример — редактор фото из модулей 4–6: чтение фото `repo.photo()`, список фильтров, отправка `api.upload`, черновик,
 * старый SDK облака на колбэках `cloud.load`, кнопка «Отправить».
 */
internal val insideModule: LessonModule by lazy {
    LessonModule(
        number = 7,
        title = "Под капотом",
        subtitle = "Continuation, мост из колбэка, возврат в поток",
        lessons = listOf(suspensionPoint, callbackBridge, backToThread),
    )
}

private val continuationKeepsPlace = Claim(
    "пока корутина ждёт, место остановки и переменные лежат в объекте `Continuation`, а поток свободен",
)
private val compilerCutsPieces = Claim(
    "компилятор добавляет `Continuation` скрытым параметром в каждую suspend-функцию и режет её на куски по " +
        "точкам приостановки",
)
private val suspendHandsContinuation = Claim(
    "suspend-функция приостанавливает корутину, отдав её `Continuation` тому, кого ждёт: корутина продолжится, " +
        "когда он позовёт `resume`",
)

/*
 * Ситуация «где лежали место и переменные» → Continuation: зачем и что в нём → скрытый параметр и куски → опыт:
 * два альбома на одном потоке, у каждой корутины свой счёт → suspendCoroutine и resume → опыт: диалог «Сохранить
 * черновик?» → проверь себя: сколько точек в send().
 */
private val suspensionPoint = Lesson(
    number = 21,
    id = "suspension-point",
    title = "Точка приостановки",
    question = "Где корутина хранит своё место и переменные, пока ждёт?",
    goal = "найти в suspend-функции точки приостановки и сказать, что корутина хранит между ними.",
    introduces = listOf(Concepts.continuation, Concepts.suspendCoroutine),
    claims = listOf(continuationKeepsPlace, compilerCutsPieces, suspendHandsContinuation),
    steps = listOf(
        Card(
            TheoryCard(
                id = "resume-same-line-situation",
                title = "Где я остановился",
                subtitle = "ситуация",
                definition = "Редактор фото открывает снимок: функция читает фото, потом грузит список фильтров. " +
                    "Пока `api.filters()` ждёт сервер, главный поток рисует кадры и обрабатывает касания.\n" +
                    "Ответ пришёл — и функция продолжает с `show`, а `photo` у неё в руках. Где всё это время " +
                    "лежали её место и переменные, если поток был занят другим?",
                code = """
                    suspend fun openEditor() {
                        val photo = repo.photo()
                        val filters = api.filters()
                        show(photo, filters)
                    }
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "continuation-first-look",
                title = "Continuation",
                subtitle = "продолжение",
                definition = "Пока корутина ждёт сервер, поток занят другим и её переменные держать не может. " +
                    "Поэтому место остановки и переменные лежат в отдельном объекте — `Continuation`.\n" +
                    "В `openEditor`, пока идёт `api.filters()`, в `Continuation` лежат место, с которого " +
                    "продолжить, и `photo`. Ответ пришёл — корутина берёт `Continuation` и идёт дальше, к `show`, " +
                    "с тем же `photo`.",
                analogy = "Закладка с заметками: на ней страница, где остановился, и то, что успел выписать. " +
                    "Книгу можно отложить и потом продолжить с того же места.",
            ),
            serves = listOf(continuationKeepsPlace),
        ),
        Card(
            TheoryCard(
                id = "continuation-hidden-parameter",
                title = "Скрытый параметр",
                subtitle = "откуда берётся Continuation",
                definition = "`Continuation` руками не создают: компилятор добавляет его скрытым параметром в " +
                    "каждую suspend-функцию.\n" +
                    "Саму функцию компилятор режет на куски по точкам приостановки — вызовам других " +
                    "suspend-функций. Место остановки в `Continuation` — это номер следующего куска.\n" +
                    "Если функции надо ждать, она возвращает отметку «жду», и поток свободен. Следующий кусок " +
                    "запустят через `Continuation`, когда придёт ответ.",
                code = """
                    // пишем:
                    suspend fun openEditor()
                    // компилятор делает:
                    fun openEditor(
                        cont: Continuation<Unit>,
                    ): Any? // результат или «жду»
                """.trimIndent(),
            ),
            serves = listOf(compilerCutsPieces),
        ),
        Experiment(suspendExperiments, "two-albums", serves = listOf(continuationKeepsPlace)),
        Card(
            TheoryCard(
                id = "continuation-by-hand",
                title = "Continuation руками",
                subtitle = "suspendCoroutine и resume",
                definition = "Иногда ждать надо не сервер, а человека, и готовой suspend-функции для этого нет. " +
                    "Её пишут сами на `suspendCoroutine`.\n" +
                    "`suspendCoroutine` приостанавливает корутину и передаёт её `Continuation` в свой блок. Функция " +
                    "диалога «Сохранить черновик?» `ask()` кладёт `Continuation` в поле диалога `waiting` — и " +
                    "корутина спит без потока.\n" +
                    "Человек нажал «Да» — обработчик кнопки зовёт `resume(true)`. Корутина продолжится, и " +
                    "`ask()` вернёт `true`.",
                code = """
                    suspend fun ask(): Boolean =
                        suspendCoroutine { cont ->
                            waiting = cont // спит
                        }
                    // позже, по нажатию «Да»:
                    waiting?.resume(true)
                """.trimIndent(),
            ),
            serves = listOf(suspendHandsContinuation),
        ),
        Experiment(suspendExperiments, "save-dialog", serves = listOf(suspendHandsContinuation)),
        Card(
            TheoryCard(
                id = "count-suspension-points-check",
                title = "Сколько точек",
                subtitle = "проверь себя",
                question = "Сколько в `send` точек приостановки и что `Continuation` хранит между ними?\n" +
                    "• обычные функции: `blur`, `log`, `showDone`;\n" +
                    "• suspend-функции: `drafts.save`, `api.upload`.",
                code = """
                    suspend fun send(photo: Photo) {
                        val done = blur(photo)
                        drafts.save(done)
                        log("черновик есть")
                        api.upload(done)
                        showDone()
                    }
                """.trimIndent(),
                definition = "Две: `drafts.save` и `api.upload`. Функция разрезана на три куска.\n" +
                    "После каждой точки `Continuation` хранит номер следующего куска и значения, нужные дальше: " +
                    "`done`. `blur` — обычный вызов: точкой приостановки он не станет.",
            ),
            serves = listOf(compilerCutsPieces),
        ),
    ),
)

private val bridgePassesError = Claim(
    "колбэк ошибки продолжает корутину через `resumeWithException`: мост бросает исключение, и его ловит обычный " +
        "`try`",
)
private val bridgeHearsCancel = Claim(
    "мост на `suspendCancellableCoroutine` слышит отмену: отменённая корутина выходит из него сразу, не дожидаясь " +
        "колбэка",
)
private val bridgeStopsRequest = Claim(
    "сам запрос при отмене прерывает только `invokeOnCancellation`: без него запрос идёт дальше",
)

/*
 * Ситуация «мост к облаку: без сети вечный спиннер, после закрытия экрана загрузка идёт» → ошибка через
 * resumeWithException → опыт: фото удалили из облака → suspendCancellableCoroutine и invokeOnCancellation → опыт:
 * закрыли экран посреди загрузки → проверь себя: диалог урока 21 при закрытии экрана.
 */
private val callbackBridge = Lesson(
    number = 22,
    id = "callback-bridge",
    title = "Колбэк → suspend изнутри",
    question = "Как написать мост из колбэка в suspend-функцию, чтобы он не зависал ни на ошибке, ни на отмене?",
    goal = "написать мост из API на колбэках в suspend-функцию, который передаёт ошибку и слышит отмену.",
    introduces = listOf(Concepts.suspendCancellable),
    claims = listOf(bridgePassesError, bridgeHearsCancel, bridgeStopsRequest),
    steps = listOf(
        Card(
            TheoryCard(
                id = "callback-after-close-situation",
                title = "Мост к облаку",
                subtitle = "ситуация",
                definition = "Старый SDK облака скачивает фото и отвечает колбэками: `onDone` — с фото, " +
                    "`onError` — с ошибкой. Чтобы звать его из корутины, написали мост — suspend-функцию на " +
                    "`suspendCoroutine` из урока ${lessonNumber("suspension-point")}. У пользователей две беды:\n" +
                    "• SDK ответил ошибкой — экран вечно крутит спиннер;\n" +
                    "• экран закрыли посреди загрузки — она идёт дальше, тратит сеть, а через 3s фото " +
                    "показывается в закрытом экране.\n" +
                    "Что не так с мостом?",
                code = """
                    suspend fun loadPhoto(id: String) =
                        suspendCoroutine { c ->
                            cloud.load(id,
                                onDone = { c.resume(it) },
                                onError = { log(it) })
                        }
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "bridge-error-and-once",
                title = "Ошибка через мост",
                subtitle = "resumeWithException",
                definition = "Колбэк ошибки тоже должен разбудить корутину. Иначе она ждёт `resume`, которого не " +
                    "будет, — вечно.\n" +
                    "`resumeWithException` продолжает корутину исключением: мост бросает его, как обычная " +
                    "функция, и его ловит обычный `try`.",
                code = """
                    suspendCoroutine { c ->
                        cloud.load(id,
                            onDone = { c.resume(it) },
                            onError = {
                                c.resumeWithException(it)
                            })
                    }
                """.trimIndent(),
            ),
            serves = listOf(bridgePassesError),
        ),
        Experiment(suspendExperiments, "callback-error", serves = listOf(bridgePassesError)),
        Card(
            TheoryCard(
                id = "suspend-cancellable-first-look",
                title = "Отменяемый мост",
                subtitle = "suspendCancellableCoroutine",
                definition = "`suspendCoroutine` отмену не слышит: отменённая корутина так и ждёт `resume`. Поэтому " +
                    "мост пишут на suspendCancellableCoroutine. Устроен он так же, но при отмене корутина выходит " +
                    "из него сразу.\n" +
                    "Сам запрос SDK при этом не остановится, его прерывают отдельно: `load` возвращает запрос " +
                    "`call`, а блок `invokeOnCancellation` вызовут при отмене. В нём и зовут `call.cancel()`.",
                analogy = "Передумал печатать: мало уйти от принтера — задание снимают из очереди, иначе он " +
                    "напечатает в пустоту.",
                code = """
                    suspendCancellableCoroutine { c ->
                        val call = cloud.load(id, …)
                        c.invokeOnCancellation {
                            call.cancel()
                        }
                    }
                """.trimIndent(),
            ),
            serves = listOf(bridgeHearsCancel, bridgeStopsRequest),
        ),
        Experiment(suspendExperiments, "cancel-suspend", serves = listOf(bridgeHearsCancel, bridgeStopsRequest)),
        Card(
            TheoryCard(
                id = "bridge-bugs-check",
                title = "Диалог в закрытом экране",
                subtitle = "проверь себя",
                question = "Диалог «Сохранить черновик?» показывает окно `popup` и ждёт ответа в `ask()`. " +
                    "Экран закрыли, и корутину отменили с главного потока, а она висит — и окно осталось на " +
                    "экране. Что поменять в `ask()`?",
                code = """
                    suspend fun ask(): Boolean =
                        suspendCoroutine { cont ->
                            waiting = cont
                            popup.show()
                        }
                """.trimIndent(),
                definition = "Две правки:\n" +
                    "• suspendCancellableCoroutine вместо `suspendCoroutine`: отменённая корутина выйдет из " +
                    "ожидания сразу;\n" +
                    "• в `invokeOnCancellation` — `popup.hide()`: окно закроется вместе с отменой.",
            ),
            serves = listOf(bridgeHearsCancel, bridgeStopsRequest),
        ),
    ),
)

private val dispatcherQueuesPiece = Claim(
    "диспетчер ставит каждый кусок корутины в очередь своего потока — `Main` тоже, даже если код уже идёт на " +
        "главном",
)
private val mainImmediateSkipsQueue = Claim(
    "`Main.immediate` не ставит кусок в очередь, когда код уже идёт на главном потоке",
)
private val androidScopesUseImmediate = Claim(
    "`viewModelScope` и `lifecycleScope` запускают корутины на `Main.immediate`",
)

/*
 * Ситуация «спиннер после конца обработчика» → диспетчер перехватывает кусок → опыт: «Отправить» на Main →
 * Main.immediate, на нём viewModelScope → опыт: тот же обработчик на immediate → проверь себя: порядок строк A–D
 * при lifecycleScope.launch и launch(Main).
 */
private val backToThread = Lesson(
    number = 23,
    id = "back-to-thread",
    title = "Возврат в поток",
    question = "Когда выполнится корутина, запущенная с главного потока?",
    goal = "предсказать порядок строк, когда корутину запускают с главного потока.",
    introduces = listOf(Concepts.interceptor, Concepts.immediate),
    claims = listOf(dispatcherQueuesPiece, mainImmediateSkipsQueue, androidScopesUseImmediate),
    steps = listOf(
        Card(
            TheoryCard(
                id = "main-launch-later-situation",
                title = "Не сразу",
                subtitle = "ситуация",
                definition = "Редактор фото, кнопка «Отправить». Обработчик идёт на главном потоке: запускает " +
                    "корутину на `Dispatchers.Main`, чтобы показать спиннер, и пишет строку в лог.\n" +
                    "Что `launch` сразу возвращается, а корутина начинается позже, мы видели в уроке " +
                    "${lessonNumber("how-to-start-coroutine")}. Теперь разберём почему: мы и так на главном потоке, " +
                    "а спиннер появился только после строки «обработчик закончился».",
                code = """
                    fun onSend() {
                        scope.launch(Dispatchers.Main) {
                            showSpinner()
                        }
                        log("обработчик закончился")
                    }
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "interceptor-first-look",
                title = "ContinuationInterceptor",
                subtitle = "перехватчик продолжений",
                definition = "Корутину продолжает её диспетчер: кто бы ни разбудил корутину — `delay`, SDK или " +
                    "диалог, — следующий кусок встаёт в очередь потока диспетчера. Первый кусок после `launch` — " +
                    "тоже.\n" +
                    "`Dispatchers.Main` ставит кусок в очередь, даже если код уже на главном потоке. Поэтому кусок " +
                    "выполнится после текущей работы — здесь после обработчика.\n" +
                    "Диспетчер перехватывает каждое продолжение, поэтому его ключ в контексте корутины так и " +
                    "называется.",
                analogy = "Диспетчер такси: машина у подъезда, но заказ встаёт в очередь — сначала водитель " +
                    "довезёт того, кто уже едет.",
                code = """
                    val ctx = coroutineContext
                    ctx[ContinuationInterceptor] // Main
                """.trimIndent(),
            ),
            serves = listOf(dispatcherQueuesPiece),
        ),
        Experiment(dispatchersExperiments, "main-immediate", serves = listOf(dispatcherQueuesPiece)),
        Card(
            TheoryCard(
                id = "immediate-and-undispatched",
                title = "Main.immediate",
                subtitle = "без очереди, если уже на main",
                definition = "`Dispatchers.Main` ставит корутину в очередь, даже когда код уже на главном потоке, и " +
                    "спиннер ждёт конца обработчика. `Main.immediate` — тот же главный поток, но без лишней " +
                    "очереди: если код уже на главном потоке, корутина начинается сразу и идёт до первой точки " +
                    "приостановки.\n" +
                    "После `delay` продолжение приходит позже и встаёт в очередь главного потока, как у " +
                    "`Main`.\n" +
                    "`viewModelScope` и `lifecycleScope` держат в контексте именно `Main.immediate`. Поэтому " +
                    "`launch` в них без своего диспетчера начинает корутину сразу.",
            ),
            serves = listOf(mainImmediateSkipsQueue, androidScopesUseImmediate),
        ),
        Experiment(dispatchersExperiments, "immediate-after-pause", serves = listOf(mainImmediateSkipsQueue)),
        Card(
            TheoryCard(
                id = "lines-order-check",
                title = "Две корутины",
                subtitle = "проверь себя",
                question = "Обработчик нажатия идёт на главном потоке и запускает две корутины. В каком порядке " +
                    "выйдут строки?",
                code = """
                    log("A")
                    viewModelScope.launch(
                        Dispatchers.Main,
                    ) { log("B") }
                    lifecycleScope.launch { log("C") }
                    log("D")
                """.trimIndent(),
                definition = "A, C, D, B.\n" +
                    "`lifecycleScope` идёт на `Main.immediate`: мы уже на главном потоке, и \"C\" выходит сразу. " +
                    "Диспетчер, переданный в `launch`, важнее диспетчера scope. Поэтому первая корутина идёт на " +
                    "`Dispatchers.Main`, встаёт в очередь и начнётся после обработчика.",
            ),
            serves = listOf(dispatcherQueuesPiece, mainImmediateSkipsQueue, androidScopesUseImmediate),
        ),
    ),
)

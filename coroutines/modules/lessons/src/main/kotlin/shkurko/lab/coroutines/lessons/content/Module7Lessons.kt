package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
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
        Own(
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
        Own(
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
        Own(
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
        Experiment(1, "two-albums", serves = listOf(continuationKeepsPlace)),
        Own(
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
        Experiment(1, "save-dialog", serves = listOf(suspendHandsContinuation)),
        Own(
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
        Own(
            TheoryCard(
                id = "callback-after-close-situation",
                title = "Мост к облаку",
                subtitle = "ситуация",
                definition = "Старый SDK облака скачивает фото и отвечает колбэком, как в уроке " +
                    "${lessonNumber("before-coroutines")}. Мост — suspend-функцию, которая прячет колбэк, — написали " +
                    "сами, на " +
                    "`suspendCoroutine` из урока ${lessonNumber("suspension-point")}. У пользователей две беды:\n" +
                    "• SDK ответил ошибкой — экран вечно крутит спиннер;\n" +
                    "• экран закрыли посреди загрузки — она идёт дальше, тратит сеть, а через 3s фото " +
                    "показывается в закрытом экране.\n" +
                    "Что не так с мостом?",
                code = """
                    suspend fun loadPhoto(id: String) =
                        suspendCoroutine { c ->
                            cloud.load(id,
                                { c.resume(it) },
                                { log(it) }) // ошибка
                        }
                """.trimIndent(),
            ),
        ),
        Own(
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
                            { c.resume(it) },
                            { c.resumeWithException(it) })
                    }
                """.trimIndent(),
            ),
            serves = listOf(bridgePassesError),
        ),
        Experiment(1, "callback-error", serves = listOf(bridgePassesError)),
        Own(
            TheoryCard(
                id = "suspend-cancellable-first-look",
                title = "suspendCancellableCoroutine",
                subtitle = "мост, который слышит отмену",
                definition = "`suspendCoroutine` отмену не проверяет: он только ждёт `resume`. Отменяемый мост " +
                    "suspendCancellableCoroutine устроен так же, но при отмене корутина выходит из него сразу.\n" +
                    "Сам запрос — `call`, его возвращает `load`, — от этого не остановится. Его прерывают в " +
                    "`invokeOnCancellation`: блок вызовут при отмене. Колбэки — как на прошлой карточке.",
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
        Experiment(1, "cancel-suspend", serves = listOf(bridgeHearsCancel, bridgeStopsRequest)),
        Own(
            TheoryCard(
                id = "bridge-bugs-check",
                title = "Диалог в закрытом экране",
                subtitle = "проверь себя",
                question = "Диалог из урока ${lessonNumber("suspension-point")} теперь показывает окно `popup`. " +
                    "Экран закрыли — корутину отменили с главного потока, пока она ждала ответа. Корутина " +
                    "висит, окно осталось. Что поменять в `ask()`?",
                code = """
                    suspend fun ask(): Boolean =
                        suspendCoroutine { cont ->
                            waiting = cont
                            popup.show()
                        }
                """.trimIndent(),
                definition = "Две правки:\n" +
                    "• отменяемый мост этого урока вместо `suspendCoroutine` — корутина выйдет сразу;\n" +
                    "• в `invokeOnCancellation` — `popup.hide()`: окно закроется.",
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
 * Main.immediate, на нём viewModelScope → опыт: тот же обработчик на immediate → проверь себя: что в status сразу после
 * viewModelScope.launch и после launch(Main).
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
        Own(
            TheoryCard(
                id = "main-launch-later-situation",
                title = "Не сразу",
                subtitle = "ситуация",
                definition = "Редактор фото, кнопка «Отправить». Обработчик идёт на главном потоке: запускает " +
                    "корутину на `Dispatchers.Main`, чтобы показать спиннер, и пишет строку в лог.\n" +
                    "Спиннер появился только после строки «обработчик закончился», хотя `launch` выше. Мы же и " +
                    "так на main — почему корутина ждала?",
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
        Own(
            TheoryCard(
                id = "interceptor-first-look",
                title = "ContinuationInterceptor",
                subtitle = "диспетчер перехватывает продолжение",
                definition = "Кто бы ни позвал `resume` (`delay`, SDK или диалог), корутина не продолжается сама: " +
                    "каждый кусок, начиная с первого после `launch`, попадает к её диспетчеру, а тот ставит его в " +
                    "очередь своего потока.\n" +
                    "`Dispatchers.Main` ставит в очередь главного потока, даже если код уже на нём: кусок " +
                    "выполнится после текущей работы — здесь после обработчика.\n" +
                    "В контексте диспетчер лежит под ключом ContinuationInterceptor — «перехватчик продолжений».",
                analogy = "Тот же диспетчер такси из урока ${lessonNumber("suspend-not-background")}: машина у " +
                    "подъезда, а заказ в очереди — сначала водитель довезёт того, кто уже едет.",
                code = """
                    val ctx = coroutineContext
                    ctx[ContinuationInterceptor] // Main
                """.trimIndent(),
            ),
            serves = listOf(dispatcherQueuesPiece),
        ),
        Experiment(4, "main-immediate", serves = listOf(dispatcherQueuesPiece)),
        Own(
            TheoryCard(
                id = "immediate-and-undispatched",
                title = "Main.immediate",
                subtitle = "без очереди, если уже на main",
                definition = "`Main.immediate` — тоже главный поток, но без лишней очереди. Если код уже идёт на " +
                    "главном потоке, кусок выполняется сразу, до первой точки приостановки. Кусок пришёл с " +
                    "другого потока — встанет в очередь, как у `Main`.\n" +
                    "`viewModelScope` и `lifecycleScope` держат в контексте именно его, а не просто `Main` из урока " +
                    "${lessonNumber("suspend-not-background")}: `launch` без диспетчера берёт его оттуда.",
            ),
            serves = listOf(mainImmediateSkipsQueue, androidScopesUseImmediate),
        ),
        Experiment(4, "immediate-after-pause", serves = listOf(mainImmediateSkipsQueue)),
        Own(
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
                    "`lifecycleScope` идёт на `Main.immediate`: мы уже на main, и \"C\" выходит сразу. Для " +
                    "первой корутины `Dispatchers.Main` заменил диспетчер scope — она в очереди и начнётся после " +
                    "обработчика.",
            ),
            serves = listOf(dispatcherQueuesPiece, mainImmediateSkipsQueue, androidScopesUseImmediate),
        ),
    ),
)

package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.experiments.exceptions.exceptionsExperiments
import shkurko.lab.coroutines.experiments.structured.structuredExperiments
import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Card
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.kit.theory.TheoryCard

/**
 * Модуль 6 — куда идёт ошибка корутины, где её ловить и как не дать ей уронить соседей. Сквозной пример — редактор
 * фото из модулей 4 и 5: отправка фото `api.upload`, черновик, список фильтров `api.filters()`, статистика.
 */
internal val errorsModule: LessonModule by lazy {
    LessonModule(
        number = 6,
        title = "Ошибки",
        subtitle = "ошибка идёт вверх, async, SupervisorJob и обработчик",
        lessons = listOf(errorGoesUp, asyncErrors, supervisorAndHandler),
    )
}

private val childErrorGoesUp = Claim(
    "ошибка ребёнка идёт вверх до корня: каждый родитель отменяет остальных детей и падает сам, а у корня " +
        "непойманная ошибка роняет приложение",
)
private val catchInsideCoroutine = Claim(
    "ошибку корутины ловят внутри неё, вокруг падающего вызова: `try` вокруг `launch` её не видит — `launch` уже " +
        "вернулся",
)

/*
 * Ситуация «упала отправка — пропал черновик, закрылось приложение» → ошибка идёт вверх → опыт: отправка падает,
 * черновик отменён → try внутри корутины → опыт: try снаружи и внутри → проверь себя: try вокруг вложенного launch.
 * Отмена вверх не идёт — урок 17; здесь ошибка — идёт.
 */
private val errorGoesUp = Lesson(
    number = 18,
    id = "error-goes-up",
    title = "Ошибка идёт вверх",
    question = "Где ловить ошибку корутины?",
    goal = "поймать ошибку корутины там, где она случается, чтобы она не уронила соседей и приложение.",
    introduces = listOf(Concepts.errorPropagation),
    claims = listOf(childErrorGoesUp, catchInsideCoroutine),
    steps = listOf(
        Card(
            TheoryCard(
                id = "upload-crashed-all-situation",
                title = "Упала отправка",
                subtitle = "ситуация",
                definition = "Редактор фото. Корутина экрана отправляет фото и рядом сохраняет черновик — двумя " +
                    "дочерними корутинами.\n" +
                    "Сеть пропала, и `api.upload` бросил `IOException`. Черновик не сохранился, хотя базе сеть " +
                    "не нужна. А следом закрылось и приложение. Почему ошибка отправки остановила всё?",
                code = """
                    viewModelScope.launch {
                        launch { api.upload(photo) } // упал
                        launch { drafts.save(photo) }
                    }
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "error-propagation-first-look",
                title = "Ошибка идёт вверх",
                subtitle = "от ребёнка к родителю",
                definition = "Дети одной корутины обычно делают части общего дела: одна часть сорвалась — " +
                    "остальные теряют смысл. Поэтому ошибка ребёнка останавливает всё дело.\n" +
                    "Ребёнок упал с ошибкой — родитель отменяет остальных детей и падает с той же ошибкой сам. " +
                    "Его родитель делает то же самое. Так ошибка поднимается по дереву до корня — корутины, " +
                    "запущенной прямо в scope. Если ошибку не поймали и там, приложение падает.\n" +
                    "Этим ошибка отличается от отмены: отменили ребёнка — родитель работает дальше, ребёнок " +
                    "упал — падает и родитель.",
                analogy = "Печём торт: муки не нашлось — торт отменяется, крем не взбиваем, духовку выключаем.",
            ),
            serves = listOf(childErrorGoesUp),
        ),
        Experiment(structuredExperiments, "error-up", serves = listOf(childErrorGoesUp)),
        Card(
            TheoryCard(
                id = "try-inside-launch",
                title = "try внутри корутины",
                subtitle = "ловить там, где падает",
                definition = "`try` вокруг `launch` ошибку не поймает: `launch` только запускает корутину и сразу " +
                    "возвращается, а ошибка случится позже, внутри корутины.\n" +
                    "Поэтому ошибку ловят внутри корутины — вокруг вызова, который может упасть. Пойманная ошибка " +
                    "вверх не идёт: родитель и соседние корутины работают дальше.\n" +
                    "Ловим именно `IOException` — ошибку сети. `catch (e: Exception)` перехватил бы ещё и " +
                    "исключение отмены, и отменённая корутина работала бы дальше.",
                code = """
                    launch {
                        try {
                            api.upload(photo)
                        } catch (e: IOException) {
                            showError(e)
                        }
                    }
                """.trimIndent(),
            ),
            serves = listOf(catchInsideCoroutine),
        ),
        Experiment(exceptionsExperiments, "try-around-launch", serves = listOf(catchInsideCoroutine)),
        Card(
            TheoryCard(
                id = "where-to-catch-check",
                title = "Где ловить",
                subtitle = "проверь себя",
                question = "`try` стоит внутри корутины экрана. Поймает ли он ошибку отправки?",
                code = """
                    scope.launch {
                        try {
                            launch { api.upload(photo) }
                        } catch (e: IOException) {
                            showError(e)
                        }
                    }
                """.trimIndent(),
                definition = "Нет. `try` стоит вокруг вложенного `launch`, а `launch` и здесь сразу возвращается. " +
                    "Ошибка случится позже, в дочерней корутине, и пойдёт вверх: упадёт и корутина экрана.\n" +
                    "Чтобы поймать ошибку, `try` ставят внутри вложенного `launch`, вокруг `api.upload`.",
            ),
            serves = listOf(childErrorGoesUp, catchInsideCoroutine),
        ),
    ),
)

private val asyncErrorGoesUpAtOnce = Claim(
    "ошибка `async` внутри корутины идёт вверх сразу, не дожидаясь `await`, — `try` вокруг `await` опаздывает",
)
private val coroutineScopeRethrows = Claim(
    "`coroutineScope` бросает ошибку ребёнка из своего вызова — её ловит `try` вокруг него",
)

/*
 * Ситуация «try вокруг await не спас» → ошибка async идёт вверх сразу → опыт: родитель падает до await → coroutineScope
 * бросает ошибку из вызова → опыт: try вокруг рамки → проверь себя: где поставить try, чтобы фото открылось без
 * списка фильтров (try внутри async, правило урока 18) — код open() целиком на карточке.
 */
private val asyncErrors = Lesson(
    number = 19,
    id = "async-errors",
    title = "async и ошибки",
    question = "Где ловить ошибку async?",
    goal = "поймать ошибку async так, чтобы try не опоздал.",
    introduces = listOf(Concepts.asyncErrors),
    claims = listOf(asyncErrorGoesUpAtOnce, coroutineScopeRethrows),
    steps = listOf(
        Card(
            TheoryCard(
                id = "try-around-await-situation",
                title = "try вокруг await",
                subtitle = "ситуация",
                definition = "Редактор фото. Корутина экрана запрашивает список фильтров с сервера через `async`, " +
                    "а пока ответ идёт, читает фото. Если сервер не ответит, покажем встроенные фильтры — для " +
                    "этого вокруг `await()` стоит `try`.\n" +
                    "Сервер фильтров упал через полсекунды, когда фото ещё читалось. Встроенных фильтров никто " +
                    "не увидел: приложение закрылось. Почему `try` не помог?",
                code = """
                    val filters = async { api.filters() }
                    val photo = repo.photo() // 1.5s
                    val shown = try {
                        filters.await()
                    } catch (e: IOException) {
                        builtInFilters
                    }
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "async-fails-at-once",
                title = "Ошибка в async",
                subtitle = "идёт вверх сразу",
                definition = "`async` внутри корутины — такой же ребёнок, как `launch`. Поэтому ошибка в `async` " +
                    "идёт вверх сразу, в момент падения: родитель отменяет остальных детей и падает сам.\n" +
                    "`await()` тоже бросит эту ошибку — но только когда до него дойдёт выполнение. Родитель к " +
                    "этому времени уже упал, поэтому `try` вокруг `await()` опаздывает.",
                analogy = "Муки не нашлось — духовку выключают сразу, а не когда по рецепту дойдут до теста.",
            ),
            serves = listOf(asyncErrorGoesUpAtOnce),
        ),
        Experiment(exceptionsExperiments, "async-fails-parent", serves = listOf(asyncErrorGoesUpAtOnce)),
        Card(
            TheoryCard(
                id = "coroutine-scope-rethrows",
                title = "Ошибка из coroutineScope",
                subtitle = "ловить вокруг рамки",
                definition = "Чтобы ошибка `async` не уронила корутину экрана, параллельную работу заключают в " +
                    "рамку `coroutineScope`. Эта функция запускает детей и ждёт их всех, и родитель детей — сама " +
                    "рамка, а не корутина экрана.\n" +
                    "Упал ребёнок — `coroutineScope` отменяет остальных детей, а ошибку бросает как обычная " +
                    "функция: исключением из своего вызова. Корутина экрана в это время ждёт внутри вызова, " +
                    "поэтому `try` вокруг него ошибку поймает — и корутина экрана работает дальше.",
                code = """
                    suspend fun open() = coroutineScope {
                        val photo = async { repo.photo() }
                        val filters =
                            async { api.filters() }
                        photo.await() to filters.await()
                    }
                    val opened = try { open() } catch …
                """.trimIndent(),
            ),
            serves = listOf(coroutineScopeRethrows),
        ),
        Experiment(exceptionsExperiments, "coroutine-scope-rethrows", serves = listOf(coroutineScopeRethrows)),
        Card(
            TheoryCard(
                id = "parallel-with-fallback-check",
                title = "Где поставить try",
                subtitle = "проверь себя",
                question = "Редактор должен открыться и без списка фильтров — со встроенными. Поэтому `try` стоит " +
                    "внутри `async`, а его `catch` возвращает встроенные фильтры. Сервер фильтров упал. Что будет " +
                    "с чтением фото?",
                code = """
                    suspend fun open() = coroutineScope {
                        val photo = async { repo.photo() }
                        val filters = async {
                            try { api.filters() } catch …
                        }
                        photo.await() to filters.await()
                    }
                """.trimIndent(),
                definition = "Фото дочитается, и редактор откроется со встроенными фильтрами. Ошибка поймана " +
                    "внутри `async`: рамка о ней не узнала и чтение фото не отменила.\n" +
                    "`try` вокруг `open()` или вокруг `await()` не спас бы: рамка отменила бы чтение фото сразу, " +
                    "как упал `async`.",
            ),
            serves = listOf(asyncErrorGoesUpAtOnce, coroutineScopeRethrows),
        ),
    ),
)

private val supervisorKeepsSiblings = Claim(
    "у родителя с `SupervisorJob` ошибка остаётся у ребёнка: соседи и родитель работают, а для ошибки ребёнок — " +
        "корень",
)
private val handlerAtRoot = Claim(
    "`CoroutineExceptionHandler` получает непойманную ошибку вместо падения приложения только у корня — у верхнего " +
        "`launch` или у ребёнка `supervisorScope`, а он берёт обработчик из контекста scope",
)
private val ownScope = Claim(
    "работу дольше экрана запускают в своём scope — `CoroutineScope(…)` у объекта, который живёт так же долго",
)

/*
 * Ситуация «три фото: одно отклонили — отменились все» → SupervisorJob и supervisorScope → опыт: два фото дошли →
 * CoroutineExceptionHandler у корня → опыт: какой из двух обработчиков сработает → свой scope (решение владельца по
 * каркасу: продолжение 17.4) → проверь себя: launch(SupervisorJob()) и статистика в своём scope.
 */
private val supervisorAndHandler = Lesson(
    number = 20,
    id = "supervisor-and-handler",
    title = "SupervisorJob и обработчик",
    question = "Как запустить независимые задачи, чтобы ошибка одной не ломала остальное?",
    goal = "запустить независимые задачи так, чтобы ошибка одной не гасила остальные и не роняла приложение.",
    introduces = listOf(Concepts.supervisorJob, Concepts.exceptionHandler),
    claims = listOf(supervisorKeepsSiblings, handlerAtRoot, ownScope),
    steps = listOf(
        Card(
            TheoryCard(
                id = "independent-uploads-situation",
                title = "Три фото",
                subtitle = "ситуация",
                definition = "Редактор отправляет три фото сразу, каждое — своей дочерней корутиной. Сервер " +
                    "отклонил одно фото — и два других отменились, а приложение закрылось: ошибка ребёнка пошла " +
                    "вверх и уронила родителя.\n" +
                    "Но фото друг от друга не зависят: отклонили одно — два других всё равно надо отправить. Как " +
                    "запустить корутины, чтобы ошибка одной не отменяла остальные?",
                code = """
                    viewModelScope.launch {
                        for (photo in photos) {
                            launch { api.upload(photo) }
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "supervisor-first-look",
                title = "SupervisorJob",
                subtitle = "ошибка остаётся у ребёнка",
                definition = "`SupervisorJob` — `Job` для независимых задач: он не падает и не отменяет остальных " +
                    "детей, когда один ребёнок упал.\n" +
                    "Получают его через `supervisorScope`: функция работает как `coroutineScope`, но родитель " +
                    "детей в ней — `SupervisorJob`.\n" +
                    "Ошибка при этом не исчезает. Вверх она не идёт, поэтому упавший ребёнок сам поступает с ней " +
                    "как корень: не поймали — приложение падает.\n" +
                    "`viewModelScope` тоже построен на `SupervisorJob`. Но дети одной корутины в нём — обычные: " +
                    "их ошибка идёт вверх, как раньше.",
                code = """
                    supervisorScope {
                        for (photo in photos) {
                            launch { api.upload(photo) }
                        }
                    }
                """.trimIndent(),
            ),
            serves = listOf(supervisorKeepsSiblings),
        ),
        Experiment(exceptionsExperiments, "supervisor-scope", serves = listOf(supervisorKeepsSiblings)),
        Card(
            TheoryCard(
                id = "exception-handler-first-look",
                title = "CoroutineExceptionHandler",
                subtitle = "последний рубеж",
                definition = "Обработчик ошибок корутин получает непойманную ошибку вместо падения приложения: в " +
                    "нём пишут лог или отправляют отчёт. Корутину обработчик не спасает — она уже упала.\n" +
                    "Обработчик — элемент контекста: его передают в `launch` или в scope, а дети его наследуют. " +
                    "Срабатывает обработчик только там, где ошибка перестала идти вверх:\n" +
                    "• у корня — корутины, запущенной прямо в scope;\n" +
                    "• у ребёнка `supervisorScope`.\n" +
                    "У обычной дочерней корутины обработчик не сработает: её ошибка уходит к родителю.",
                code = """
                    val handler =
                        CoroutineExceptionHandler { _, e ->
                            logError("ошибка: ${'$'}{e.message}")
                        }
                    scope.launch(handler) { upload(photo) }
                """.trimIndent(),
            ),
            serves = listOf(handlerAtRoot),
        ),
        Experiment(exceptionsExperiments, "handler-where", serves = listOf(handlerAtRoot)),
        Card(
            TheoryCard(
                id = "own-scope-first-look",
                title = "Свой scope",
                subtitle = "для работы дольше экрана",
                definition = "Статистика должна дойти, даже если экран закрыли, поэтому в scope экрана её не " +
                    "запускают. В `GlobalScope` нет обработчика ошибок, поэтому заводят свой scope.\n" +
                    "`CoroutineScope(…)` создаёт scope из контекста в скобках. Живёт scope столько же, сколько " +
                    "объект, в котором он лежит: здесь это `object` — один на всё приложение. В контекст кладут:\n" +
                    "• `SupervisorJob()` — упавшая отправка не отменяет остальные;\n" +
                    "• `handler`, обработчик ошибок, — и не роняет приложение.",
                code = """
                    object Stats {
                        private val scope = CoroutineScope(
                            SupervisorJob() + handler,
                        )
                        fun send() =
                            scope.launch { api.stats() }
                    }
                """.trimIndent(),
            ),
            serves = listOf(ownScope),
        ),
        Card(
            TheoryCard(
                id = "supervisor-job-trap-check",
                title = "Какие дойдут",
                subtitle = "проверь себя",
                question = "Какие из трёх отправок дойдут?",
                code = """
                    launch(SupervisorJob() + handler) {
                        launch { upload(first) } // 2s
                        launch { upload(second) } // ошибка 1s
                        Stats.send() // свой scope внутри
                    }
                """.trimIndent(),
                definition = "Только статистика.\n" +
                    "• `first` отменится. `SupervisorJob()` стал родителем внешней корутины, а её дети — обычные: " +
                    "ошибка `second` отменила внешнюю, а с ней и `first`. Независимыми их делает " +
                    "`supervisorScope` внутри `launch`.\n" +
                    "• Статистика дойдёт: она в другом scope.",
            ),
            serves = listOf(supervisorKeepsSiblings, ownScope),
        ),
    ),
)

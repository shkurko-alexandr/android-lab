package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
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
        Own(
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
        Own(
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
        Experiment(5, "error-up", serves = listOf(childErrorGoesUp)),
        Own(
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
        Experiment(7, "try-around-launch", serves = listOf(catchInsideCoroutine)),
        Own(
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
 * списка фильтров (ответ — внутри async, правило урока 18).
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
        Own(
            TheoryCard(
                id = "try-around-await-situation",
                title = "try вокруг await",
                subtitle = "ситуация",
                definition = "Редактор фото. Корутина экрана грузит список фильтров через `async`, а тем временем " +
                    "читает фото. Не придёт список — покажем встроенные фильтры, как в уроке " +
                    "${lessonNumber("timeouts")}. Для этого `try` стоит вокруг `await()`.\n" +
                    "Через 0.5s, пока читалось фото, сервер фильтров упал. Но встроенных фильтров никто не " +
                    "увидел: приложение закрылось. Почему " +
                    "`try` не помог?",
                code = """
                    val list = async { api.filters() }
                    val photo = repo.photo() // 1.5s
                    val filters = try {
                        list.await()
                    } catch (e: IOException) {
                        builtInFilters
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "async-fails-at-once",
                title = "Ошибка в async",
                subtitle = "идёт вверх сразу",
                definition = "`async` внутри корутины — её ребёнок, как `launch`. Ошибку упавшего `async` " +
                    "бросает и `await()`, но она этого не ждёт: сразу идёт вверх, как в уроке " +
                    "${lessonNumber("error-goes-up")}. Родитель падает, не дойдя до `await()`.\n" +
                    "Поэтому `try` вокруг `await()` опаздывает.",
                analogy = "Бригадир останавливает объект, как только узнал о травме, — а не на вечерней " +
                    "планёрке.",
            ),
            serves = listOf(asyncErrorGoesUpAtOnce),
        ),
        Experiment(7, "async-fails-parent", serves = listOf(asyncErrorGoesUpAtOnce)),
        Own(
            TheoryCard(
                id = "coroutine-scope-rethrows",
                title = "Ошибка из coroutineScope",
                subtitle = "ловить вокруг рамки",
                definition = "Рамка `coroutineScope` (урок ${lessonNumber("async-and-await")}) — тоже родитель " +
                    "своих детей. Упал ребёнок — она отменяет остальных и падает сама, как в уроке " +
                    "${lessonNumber("error-goes-up")}.\n" +
                    "Но дальше ошибка идёт не по дереву, а из вызова. `coroutineScope` — suspend-функция, и, как " +
                    "любая функция, она возвращает результат или бросает исключение туда, где её позвали. Его " +
                    "ловит `try` вокруг рамки или вокруг функции, где она стоит, — и корутина экрана работает " +
                    "дальше.",
                code = """
                    suspend fun open() = coroutineScope {
                        val photo = async { repo.photo() }
                        val list = async { api.filters() }
                        photo.await() to list.await()
                    }
                    val opened = try { open() }
                        catch (e: IOException) { null }
                """.trimIndent(),
            ),
            serves = listOf(coroutineScopeRethrows),
        ),
        Experiment(7, "coroutine-scope-rethrows", serves = listOf(coroutineScopeRethrows)),
        Own(
            TheoryCard(
                id = "parallel-with-fallback-check",
                title = "Где поставить try",
                subtitle = "проверь себя",
                question = "Редактор должен открыть фото, даже если список фильтров не пришёл, — тогда со " +
                    "встроенными. Каждый `catch` ниже возвращает встроенные фильтры. Какой из трёх `try` это " +
                    "сделает?",
                code = """
                    // 1: на экране
                    try { open() } catch …
                    // 2: в open()
                    try { list.await() } catch …
                    // 3: в open()
                    async { try { api.filters() } catch … }
                """.trimIndent(),
                definition = "3: ошибка не выйдет из `async`, и рамка не отменит чтение фото — как в уроке " +
                    "${lessonNumber("error-goes-up")}, ловят там, где падает.\n" +
                    "• 1 — поймает, но рамка уже отменила чтение фото.\n" +
                    "• 2 — опоздает: ошибка ушла в рамку сразу.",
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
        Own(
            TheoryCard(
                id = "independent-uploads-situation",
                title = "Три фото",
                subtitle = "ситуация",
                definition = "Редактор отправляет три фото сразу, каждое — своей дочерней корутиной. Сервер " +
                    "отклонил одно — и отменились остальные два, а приложение закрылось: ошибка пошла вверх (урок " +
                    "${lessonNumber("error-goes-up")}).\n" +
                    "Фото друг от друга не зависят. Ловить ошибку в каждой корутине можно, но хочется правила: " +
                    "ошибка одной не трогает остальные и не роняет приложение. Как его задать?",
                code = """
                    viewModelScope.launch {
                        for (photo in photos) {
                            launch { api.upload(photo) }
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "supervisor-first-look",
                title = "SupervisorJob",
                subtitle = "ошибка остаётся у ребёнка",
                definition = "`SupervisorJob` — `Job`, который не отменяется из-за упавшего ребёнка. Ошибка его " +
                    "прямого ребёнка вверх не идёт: остальные дети и сам родитель работают дальше.\n" +
                    "Такого родителя даёт `supervisorScope` — рамка, как `coroutineScope`, но с `SupervisorJob`. " +
                    "Родитель здесь — сама рамка. Её прямые дети — каждый `launch` внутри.\n" +
                    "Ошибка при этом не пропадает: упавший ребёнок обходится с ней как корень (урок " +
                    "${lessonNumber("error-goes-up")}) — непойманная, она роняет приложение.",
                analogy = "Гирлянда, где одна лампа перегорела, а остальные горят.",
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
        Experiment(7, "supervisor-scope", serves = listOf(supervisorKeepsSiblings)),
        Own(
            TheoryCard(
                id = "exception-handler-first-look",
                title = "CoroutineExceptionHandler",
                subtitle = "последний рубеж",
                definition = "Обработчик ошибок корутин — элемент контекста: получает непойманную ошибку вместо " +
                    "падения приложения. Его зовут только у корня:\n" +
                    "• у верхнего `launch` — ставят в него или в scope;\n" +
                    "• у ребёнка `supervisorScope` — он берёт обработчик из контекста родителей, как из scope.\n" +
                    "У ребёнка обычного родителя его не позовут: ошибка уйдёт вверх.",
                analogy = "Подушка безопасности: аварию не предотвратит, но водитель цел.",
                code = """
                    val handler =
                        CoroutineExceptionHandler { _, e ->
                            log("ошибка: ${'$'}{e.message}")
                        }
                    scope.launch(handler) {
                        api.upload(photo)
                    }
                """.trimIndent(),
            ),
            serves = listOf(handlerAtRoot),
        ),
        Experiment(7, "handler-where", serves = listOf(handlerAtRoot)),
        Own(
            TheoryCard(
                id = "own-scope-first-look",
                title = "Свой scope",
                subtitle = "для работы дольше экрана",
                definition = "Статистика должна дойти и после закрытия экрана — как `sendStats` в уроке " +
                    "${lessonNumber("coroutine-tree")}. Вместо `launch(Job())` для такой работы заводят свой " +
                    "scope.\n" +
                    "`CoroutineScope(…)` создаёт scope с переданным контекстом. Хранят его там, где он проживёт " +
                    "столько же, сколько работа: здесь — в `object`, объекте Kotlin в одном экземпляре на всё " +
                    "приложение. В контексте scope:\n" +
                    "• `SupervisorJob` — упавшая отправка не гасит остальные;\n" +
                    "• `handler` из карточки «CoroutineExceptionHandler» — и не роняет приложение.",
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
        Own(
            TheoryCard(
                id = "supervisor-job-trap-check",
                title = "Какие дойдут",
                subtitle = "проверь себя",
                question = "Фото хотели отправлять независимо и написали так. В `scope` экрана стоит обработчик " +
                    "ошибок, приложение не упадёт. Какие из трёх отправок дойдут? Вспомни, кем становится `Job` " +
                    "из скобок `launch` (урок ${lessonNumber("coroutine-tree")}).",
                code = """
                    scope.launch(SupervisorJob()) {
                        launch { api.upload(first) } // 2s
                        // second сервер сразу отклонит
                        launch { api.upload(second) }
                        Stats.send()
                    }
                """.trimIndent(),
                definition = "Только статистика.\n" +
                    "• `first` отменится, не дойдя: `SupervisorJob()` стал родителем самой корутины, а не её " +
                    "детей. Её " +
                    "дети — обычные. Чтобы фото не зависели друг от друга, нужен `supervisorScope` внутри " +
                    "`launch`.\n" +
                    "• `Stats.send()` запускает корутину в своём scope: ошибка соседей до неё не дойдёт.",
            ),
            serves = listOf(supervisorKeepsSiblings, ownScope),
        ),
    ),
)

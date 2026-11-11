package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 6 — куда идёт ошибка корутины, где её ловить и как не дать ей уронить соседей. */
internal val errorsModule: LessonModule by lazy {
    LessonModule(
        number = 6,
        title = "Ошибки",
        subtitle = "ошибка идёт вверх, async, SupervisorJob и обработчик",
        lessons = listOf(errorGoesUp, asyncErrors, supervisorAndHandler),
    )
}

private val childErrorGoesUp = Claim(
    "ошибка ребёнка идёт вверх: родитель отменяет остальных детей и падает сам — до корня, там она роняет " +
        "приложение",
)
private val tryInsideLaunch = Claim(
    "`try` вокруг `launch` не ловит: `launch` уже вернулся; ловят внутри, вокруг падающего вызова",
)

/*
 * Ситуация «упала аватарка — пропал весь профиль» → ошибка идёт вверх → опыт: один ребёнок роняет всех → try внутри
 * launch → опыт: try снаружи и внутри → проверь себя. Отмена ребёнка вверх не идёт — урок 17; здесь — ошибка.
 */
private val errorGoesUp = Lesson(
    number = 18,
    id = "error-goes-up",
    title = "Ошибка идёт вверх",
    question = "Почему ошибка одной корутины останавливает соседние и где её ловить?",
    goal = "поймать ошибку там, где она случается, чтобы она не уронила соседей и приложение.",
    introduces = listOf(Concepts.errorPropagation),
    claims = listOf(childErrorGoesUp, tryInsideLaunch),
    steps = listOf(
        Own(
            TheoryCard(
                id = "avatar-failed-situation",
                title = "Упала аватарка",
                subtitle = "ситуация",
                definition = "Профиль грузится тремя корутинами: данные, посты, аватарка. Сервер картинок " +
                    "ответил ошибкой — и пропал весь профиль: посты и данные тоже не пришли.\n" +
                    "А в другой раз приложение просто закрылось.",
                analogy = "Один неисправный прибор выбил пробки во всей квартире.",
                code = """
                    scope.launch {
                        launch { loadUser() }
                        launch { loadPosts() }
                        launch { loadAvatar() } // упала
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "error-propagation-first-look",
                title = "Error Propagation",
                subtitle = "ошибка идёт вверх",
                definition = "Ребёнок упал — он сообщает родителю. Родитель отменяет остальных детей, " +
                    "падает сам и передаёт ошибку своему родителю — до корня дерева.\n" +
                    "У корня непойманная ошибка роняет приложение.\n" +
                    "Отмена ребёнка вверх не идёт (урок ${lessonNumber("coroutine-tree")}), **ошибка — идёт**: без " +
                    "одной части результат " +
                    "родителя считается сломанным.",
                analogy = "Бригадир узнал, что один рабочий сломал ногу, — и остановил весь объект.",
            ),
        ),
        Experiment(
            5,
            "error-up",
            description = "Через 1 с \"child B\" бросает исключение. Родитель отменяет \"child A\" и " +
                "\"child C\" и падает сам. Красная строка в логе — ошибка дошла до корня: в приложении она " +
                "бы его уронила, здесь её ловит экран опытов. CoroutineName — подпись дорожки.",
        ),
        Own(
            TheoryCard(
                id = "try-inside-launch",
                title = "try — внутри launch",
                subtitle = "ловить там, где падает",
                definition = "`try` вокруг `launch` не поймает ничего: `launch` возвращается сразу, а ошибка " +
                    "случится позже, внутри корутины.\n" +
                    "Ловить — внутри, вокруг вызова, который падает. Тогда ошибка до родителя не дойдёт, " +
                    "и соседи доработают.\n" +
                    "Ловить конкретные ошибки (`IOException`), а не `Exception`: иначе проглотишь отмену " +
                    "(урок ${lessonNumber("cancellation-cleanup")}).",
                analogy = "Предохранитель ставят у прибора, а не у подъезда.",
                code = """
                    launch {
                        try {
                            loadAvatar()
                        } catch (e: IOException) {
                            showPlaceholder()
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            7,
            "try-around-launch",
            description = "«Снаружи»: try вокруг launch ничего не ловит — launch вернулся сразу, ошибка " +
                "случилась через 1 с внутри корутины и ушла наверх (красная строка). «Внутри»: try вокруг " +
                "вызова — корутина обработала ошибку и завершилась ✓.",
        ),
        Own(
            TheoryCard(
                id = "where-to-catch-check",
                title = "Где ловить",
                subtitle = "проверь себя",
                question = "Аватарка иногда падает с `IOException`. Помогает ли этот `try`? Что будет с " +
                    "постами?",
                code = """
                    try {
                        scope.launch {
                            launch { loadPosts() }
                            launch { loadAvatar() }
                        }
                    } catch (e: IOException) { hide() }
                """.trimIndent(),
                definition = "Не помогает: `launch` вернулся сразу, `try` закончился раньше ошибки, " +
                    "`hide()` не вызовется. Ошибка " +
                    "аватарки пойдёт вверх, родитель отменит посты и упадёт.\n" +
                    "`try` — внутри `launch { … }` вокруг `loadAvatar()`: посты доработают.",
            ),
        ),
    ),
)

private val asyncFailsAtOnce = Claim(
    "`async` внутри корутины — ребёнок: его ошибка идёт вверх сразу, не дожидаясь `await`; `try` вокруг " +
        "`await` опаздывает",
)
private val catchAroundCoroutineScope = Claim(
    "ловят внутри `async` или вокруг `coroutineScope { }`: он дожидается детей и бросает ошибку наружу " +
        "обычным исключением",
)

/*
 * Ситуация «try вокруг await не спас» → ребёнок-async падает сразу → опыт: родитель падает до await → где ловить:
 * внутри async или вокруг coroutineScope → опыт: корневой async держит ошибку до await → проверь себя. «Всё или ничего»
 * у async — урок 8; здесь — почему try вокруг await опаздывает.
 */
private val asyncErrors = Lesson(
    number = 19,
    id = "async-errors",
    title = "async и ошибки",
    question = "Почему try вокруг await не ловит ошибку async?",
    goal = "поймать ошибку async: внутри него или вокруг coroutineScope.",
    introduces = listOf(Concepts.asyncErrors),
    claims = listOf(asyncFailsAtOnce, catchAroundCoroutineScope),
    steps = listOf(
        Own(
            TheoryCard(
                id = "try-around-await-situation",
                title = "try вокруг await",
                subtitle = "ситуация",
                definition = "Аватарку грузят через `async`, а ошибку ловят вокруг `await()` — и показывают " +
                    "заглушку.\n" +
                    "Но заглушка не появляется: при ошибке пропадает весь экран, как без всякого `try`.",
                analogy = "Ждёшь посылку с перчатками у двери, а пожар уже в подвале.",
                code = """
                    scope.launch {
                        val a = async { api.avatar() }
                        loadPosts() // 2 с
                        val avatar = try {
                            a.await()
                        } catch (e: IOException) { null }
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "async-fails-at-once",
                title = "async падает сразу",
                subtitle = "не дожидаясь await",
                definition = "`async` внутри корутины — её ребёнок. Упал — ошибка сразу идёт вверх (урок " +
                    "${lessonNumber("error-goes-up")}): " +
                    "родитель отменяется, не дойдя до `await()`.\n" +
                    "`await()` действительно бросает ошибку `async` — но звать его уже некому.",
                analogy = "Пожарная сигнализация срабатывает сразу, а не когда ты спустишься в подвал.",
            ),
        ),
        Experiment(
            7,
            "async-fails-parent",
            description = "async — ребёнок \"parent\". Он падает через 0,5 с, и родитель падает сразу, " +
                "хотя await только через 1,5 с: try вокруг await не выполнится. CoroutineName — подпись " +
                "дорожки.",
        ),
        Own(
            TheoryCard(
                id = "where-to-catch-async",
                title = "Ловить у async",
                subtitle = "внутри или вокруг рамки",
                definition = "• Внутри `async`: `async { runCatching { api.avatar() } }` — ошибка не выходит " +
                    "наружу, `await()` вернёт `Result`.\n" +
                    "• Вокруг `coroutineScope { … }` с `async` внутри: он дождётся детей и бросит ошибку " +
                    "наружу — её ловит обычный `try`.\n" +
                    "Корневой `async` (прямо в `scope`) держит ошибку до `await()` — его можно ловить там.",
                analogy = "Огнетушитель — в той же комнате, что и плита.",
                code = """
                    val avatar = try {
                        coroutineScope {
                            async { api.avatar() }.await()
                        }
                    } catch (e: IOException) { null }
                """.trimIndent(),
            ),
        ),
        Experiment(
            7,
            "root-async-await",
            description = "Тот же async, но корневой — прямо в scope. Он падает через 0,5 с и держит " +
                "ошибку у себя: наверх ничего не уходит. \"caller\" в 1,5 с вызывает await и ловит её в try.",
        ),
        Own(
            TheoryCard(
                id = "parallel-with-fallback-check",
                title = "Посты и аватарка",
                subtitle = "проверь себя",
                question = "Аватарка упала — нужны заглушка и посты. Почему не работает первый вариант?",
                definition = "`try` вокруг `await()` опоздает: родитель отменится раньше. Ловить внутри " +
                    "`async` — ошибка не пойдёт вверх.",
                bad = """
                    val a = async { api.avatar() }
                    val p = async { api.posts() }
                    val avatar = try { a.await() }
                        catch (e: IOException) { null }
                    show(p.await(), avatar)
                """.trimIndent(),
                good = """
                    val a = async {
                        runCatching { api.avatar() }
                    }
                    val p = async { api.posts() }
                    show(p.await(), a.await().getOrNull())
                """.trimIndent(),
            ),
        ),
    ),
)

private val supervisorStopsErrorUp = Claim(
    "у родителя с `SupervisorJob` ошибка ребёнка вверх не идёт: соседи и родитель работают; " +
        "`supervisorScope` — такая рамка; `viewModelScope` и `lifecycleScope` уже такие",
)
private val handlerAtRoot = Claim(
    "`CoroutineExceptionHandler` получает ошибку, которую никто не поймал; ставят у корня, корутину он не " +
        "спасает",
)
private val ownScope = Claim(
    "работе, которая переживает экран, нужен свой scope: `CoroutineScope(SupervisorJob() + диспетчер)`, " +
        "живёт, пока жив его владелец",
)

/*
 * Ситуация «один виджет роняет все» → supervisorScope и SupervisorJob → опыт: соседи живут → CoroutineExceptionHandler
 * — последний рубеж у корня → опыт: где срабатывает handler → проверь себя: ловушка launch(SupervisorJob()).
 */
private val supervisorAndHandler = Lesson(
    number = 20,
    id = "supervisor-and-handler",
    title = "SupervisorJob и обработчик",
    question = "Как сделать, чтобы ошибка одной корутины не трогала соседние, и куда деть непойманную ошибку?",
    goal = "запустить независимые задачи через supervisorScope и поставить обработчик у корня.",
    introduces = listOf(Concepts.supervisorJob, Concepts.exceptionHandler),
    claims = listOf(supervisorStopsErrorUp, handlerAtRoot, ownScope),
    steps = listOf(
        Own(
            TheoryCard(
                id = "widgets-situation",
                title = "Три виджета",
                subtitle = "ситуация",
                definition = "На главной три виджета: погода, курс валют, новости. Они друг от друга не " +
                    "зависят. Но стоит упасть погоде — пропадают и курс, и новости: ошибка пошла вверх и " +
                    "отменила соседей (урок ${lessonNumber("error-goes-up")}).\n" +
                    "Ловить в каждом — можно, но хочется правило \"ошибка одного не трогает остальных\".",
                analogy = "Перегорела одна гирлянда — а погасла вся ёлка.",
            ),
        ),
        Own(
            TheoryCard(
                id = "supervisor-first-look",
                title = "SupervisorJob",
                subtitle = "ошибка остаётся у ребёнка",
                definition = "У родителя с `SupervisorJob` ошибка ребёнка вверх не идёт: соседи и родитель " +
                    "работают дальше.\n" +
                    "• `supervisorScope { … }` — такая рамка внутри suspend-функции.\n" +
                    "• `viewModelScope` и `lifecycleScope` уже на `SupervisorJob`: упавший `launch` не " +
                    "отменяет другие.\n" +
                    "Упавший ребёнок своей ошибки не теряет — она идёт в обработчик.",
                analogy = "У каждой гирлянды свой предохранитель.",
                code = """
                    supervisorScope {
                        launch { weather() }
                        launch { rates() }
                        launch { news() }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            7,
            "supervisor-scope",
            description = "Дети \"A\" и \"B\" — в supervisorScope. \"A\" падает через 0,5 с, но \"B\" и " +
                "родитель работают дальше. Ошибку \"A\" получает обработчик экрана опытов — красная строка. " +
                "CoroutineName — подпись дорожки.",
        ),
        Own(
            TheoryCard(
                id = "exception-handler-first-look",
                title = "CoroutineExceptionHandler",
                subtitle = "последний рубеж",
                definition = "Обработчик ошибок получает то, что дошло до корня непойманным: записать в лог, " +
                    "показать сообщение — вместо падения приложения.\n" +
                    "Ставят его у корня: в `scope` или в корневой `launch`. У ребёнка он не сработает — " +
                    "ошибка уйдёт выше.\n" +
                    "Корутину он не спасает: она уже завершилась с ошибкой.",
                analogy = "Сетка под канатоходцем: падение не отменит, но разбиться не даст.",
                code = """
                    val handler =
                        CoroutineExceptionHandler { _, e ->
                            log(e)
                        }
                    scope.launch(handler) { sync() }
                """.trimIndent(),
            ),
        ),
        Experiment(
            7,
            "handler-where",
            description = "«У корня»: обработчик у корневого launch ловит его ошибку. «У ребёнка»: " +
                "обработчики и у parent, и у child, а срабатывает только у parent — ошибка ребёнка " +
                "дошла до корня. errorReporter — CoroutineExceptionHandler с записью в лог.",
        ),
        Own(
            TheoryCard(
                id = "supervisor-job-trap-check",
                title = "Ловушка",
                subtitle = "проверь себя",
                question = "Виджет \"A\" упал. Продолжит ли работать \"B\"?",
                code = """
                    scope.launch(SupervisorJob()) {
                        launch { weather() } // A
                        launch { rates() }   // B
                    }
                """.trimIndent(),
                definition = "Нет. `SupervisorJob()` стал родителем самой корутины, а её дети — обычные: " +
                    "ошибка A отменит B. Да ещё корутина выпала из дерева scope (урок " +
                    "${lessonNumber("coroutine-tree")}).\n" +
                    "Нужен `supervisorScope { … }` внутри `launch`.",
            ),
        ),
    ),
)

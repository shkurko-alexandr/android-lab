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
 * launch → опыт: try снаружи и внутри → проверь себя: try вокруг suspend-функции и вокруг функции с launch.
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
                definition = "Экран профиля грузится тремя корутинами: данные, посты, аватарка. Сервер " +
                    "картинок ответил ошибкой — и пропал весь профиль: посты и данные тоже не пришли.\n" +
                    "А в другой раз приложение просто закрылось. Как одна аватарка уронила всё?",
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
                    "Отмена ребёнка вверх не идёт (урок ${lessonNumber("coroutine-tree")}), **ошибка — идёт**: " +
                    "без одной части результат родителя считается сломанным.",
                analogy = "Бригадир узнал, что один рабочий сломал ногу, — и остановил весь объект.",
            ),
            serves = listOf(childErrorGoesUp),
        ),
        Experiment(
            5,
            "error-up",
            description = "Корутина \"profile\" запускает \"user\", \"posts\" и \"avatar\"; через 1 с " +
                "\"avatar\" бросает IOException. Что станет с \"user\", \"posts\" и самой \"profile\"? " +
                "Ошибку, дошедшую до корня, здесь ловит экран опытов — в приложении она бы его уронила. " +
                "Предскажи и запусти.",
            serves = listOf(childErrorGoesUp),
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
                    "Ловить `IOException`, а не `Exception` — как в уроке " +
                    "${lessonNumber("cancellation-cleanup")}.",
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
            serves = listOf(tryInsideLaunch),
        ),
        Experiment(
            7,
            "try-around-launch",
            description = "Аватарка падает через 1 с. Шаг «Снаружи»: try стоит вокруг launch. Шаг «Внутри»: " +
                "try — внутри корутины, вокруг loadAvatar(). Какой из двух catch сработает и чем кончится " +
                "каждая корутина? Предскажи и запусти.",
            serves = listOf(tryInsideLaunch),
        ),
        Own(
            TheoryCard(
                id = "where-to-catch-check",
                title = "Где ловить",
                subtitle = "проверь себя",
                question = "`loadAvatar` падает с `IOException`. Какой из двух `try` её поймает?",
                code = """
                    // 1: loadAvatar — suspend
                    try { loadAvatar() }
                    catch (e: IOException) { hide() }
                    // 2: refresh() внутри зовёт
                    //    scope.launch { loadAvatar() }
                    try { refresh() }
                    catch (e: IOException) { hide() }
                """.trimIndent(),
                definition = "1. Поймает: suspend-функция бросает ошибку, как обычная, в той же корутине.\n" +
                    "2. Не поймает: `refresh()` запустила корутину и вернулась. Ошибка случится внутри " +
                    "`launch` и пойдёт вверх по дереву, мимо `try`.",
            ),
            serves = listOf(tryInsideLaunch),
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
 * Ситуация «try вокруг await не спас» → ошибка в async идёт сразу → опыт: родитель падает до await → где ловить:
 * внутри async или вокруг coroutineScope → опыт: оба способа → проверь себя. «Всё или ничего» у async — урок 8;
 * здесь — почему try вокруг await опаздывает.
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
                definition = "Аватарку грузят через `async`, пока грузятся посты, а ошибку ловят вокруг " +
                    "`await()` — и показывают заглушку.\n" +
                    "Но заглушка не появляется: при ошибке пропадает весь профиль, как без всякого `try`. " +
                    "Почему?",
                code = """
                    scope.launch {
                        val a = async { api.avatar() }
                        loadPosts() // 1,5 с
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
                title = "Ошибка в async",
                subtitle = "идёт вверх, не дожидаясь await",
                definition = "`async` внутри обычной корутины — её ребёнок. Упал — ошибка сразу идёт вверх (урок " +
                    "${lessonNumber("error-goes-up")}): родитель отменяется, не дойдя до `await()`.\n" +
                    "`await()` действительно бросает ошибку `async` — но звать его уже некому.",
                analogy = "Бригадир останавливает объект, как только узнал о травме, — а не на вечерней " +
                    "планёрке.",
            ),
            serves = listOf(asyncFailsAtOnce),
        ),
        Experiment(
            7,
            "async-fails-parent",
            description = "Корутина \"profile\" запускает async \"avatar\" и 1,5 с грузит посты; аватарка " +
                "падает через 0,5 с. Вокруг await стоит try с заглушкой. Покажет ли \"profile\" заглушку? " +
                "Предскажи и запусти.",
            serves = listOf(asyncFailsAtOnce),
        ),
        Own(
            TheoryCard(
                id = "where-to-catch-async",
                title = "Ловить у async",
                subtitle = "внутри или вокруг рамки",
                definition = "• Внутри `async`: `try` вокруг запроса — ошибка не выходит наружу, `await()` " +
                    "вернёт запасное значение.\n" +
                    "• Вокруг `coroutineScope { … }` с `async` внутри: он дождётся детей и бросит ошибку " +
                    "наружу обычным исключением — её ловит обычный `try`. Соседние `async` в рамке при этом " +
                    "отменятся: всё или ничего.",
                code = """
                    val avatar = try {
                        coroutineScope {
                            async { api.avatar() }.await()
                        }
                    } catch (e: IOException) { null }
                """.trimIndent(),
            ),
            serves = listOf(catchAroundCoroutineScope),
        ),
        Experiment(
            2,
            "async-error",
            description = "Без сети аватарка падает через 0,5 с. \"whole\" ловит ошибку вокруг coroutineScope, " +
                "\"parts\" — внутри async аватарки. Что каждая корутина напишет про профиль и придут ли " +
                "данные пользователя? Предскажи и запусти.",
            serves = listOf(catchAroundCoroutineScope),
        ),
        Own(
            TheoryCard(
                id = "parallel-with-fallback-check",
                title = "Посты и аватарка",
                subtitle = "проверь себя",
                question = "Аватарка упала. Поймает ли ошибку этот `try` и придут ли посты?",
                code = """
                    val profile = try {
                        coroutineScope {
                            val a = async { api.avatar() }
                            val p = async { api.posts() }
                            a.await() to p.await()
                        }
                    } catch (e: IOException) { null }
                """.trimIndent(),
                definition = "`try` поймает: `coroutineScope` дождётся детей и бросит ошибку наружу. Но посты " +
                    "отменятся — всё или ничего, `profile` будет `null`.\n" +
                    "Нужны посты и без аватарки — `try` внутри `async` аватарки.",
            ),
            serves = listOf(asyncFailsAtOnce, catchAroundCoroutineScope),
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
 * Ситуация «три части профиля» → SupervisorJob и supervisorScope → опыт: соседи живут → CoroutineExceptionHandler у
 * корня → опыт: где срабатывает обработчик → свой scope → проверь себя: ловушка launch(SupervisorJob()) и аналитика.
 */
private val supervisorAndHandler = Lesson(
    number = 20,
    id = "supervisor-and-handler",
    title = "SupervisorJob и обработчик",
    question = "Как сделать, чтобы ошибка одной корутины не трогала соседние, и куда деть непойманную ошибку?",
    goal = "запустить независимые задачи через supervisorScope, поставить обработчик у корня и завести свой " +
        "scope для работы дольше экрана.",
    introduces = listOf(Concepts.supervisorJob, Concepts.exceptionHandler),
    claims = listOf(supervisorStopsErrorUp, handlerAtRoot, ownScope),
    steps = listOf(
        Own(
            TheoryCard(
                id = "widgets-situation",
                title = "Три части профиля",
                subtitle = "ситуация",
                definition = "Данные, посты и аватарка друг от друга не зависят. Но стоит упасть аватарке — " +
                    "пропадают и посты, и данные: ошибка пошла вверх и отменила соседей (урок " +
                    "${lessonNumber("error-goes-up")}).\n" +
                    "Ловить в каждой — можно, но хочется правило \"ошибка одной части не трогает " +
                    "остальные\". Как его задать?",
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
                    "• `viewModelScope` и `lifecycleScope` уже на `SupervisorJob`: упавший верхний `launch` " +
                    "не отменяет другие. Внутри одного `launch` дети — обычные.\n" +
                    "Ошибка упавшего ребёнка не пропадает: если ничто её не поймало, она роняет приложение.",
                analogy = "Гирлянда, где одна лампа перегорела, а остальные горят.",
                code = """
                    supervisorScope {
                        launch { loadUser() }
                        launch { loadPosts() }
                        launch { loadAvatar() }
                    }
                """.trimIndent(),
            ),
            serves = listOf(supervisorStopsErrorUp),
        ),
        Experiment(
            7,
            "supervisor-scope",
            description = "Внутри \"profile\" — supervisorScope с \"avatar\" и \"posts\". Аватарка " +
                "падает через 0,5 с. Дойдут ли посты и закончится ли supervisorScope? Ошибку аватарки " +
                "получит обработчик экрана опытов. Предскажи и запусти.",
            serves = listOf(supervisorStopsErrorUp),
        ),
        Own(
            TheoryCard(
                id = "exception-handler-first-look",
                title = "CoroutineExceptionHandler",
                subtitle = "последний рубеж",
                definition = "Обработчик ошибок получает то, что дошло до корня непойманным: записать в лог, " +
                    "показать сообщение — вместо падения приложения.\n" +
                    "Ставят его у корня: в `scope` или в корневой `launch`. Прямой ребёнок `supervisorScope` " +
                    "тоже сам себе корень — ошибка выше не идёт. У ребёнка обычного родителя обработчик не " +
                    "спросят — ошибка уйдёт выше.\n" +
                    "Корутину он не спасает: она уже завершилась с ошибкой.",
                analogy = "Сетка под канатоходцем: падение не отменит, но разбиться не даст.",
                code = """
                    val handler =
                        CoroutineExceptionHandler { _, e ->
                            log(e)
                        }
                    scope.launch(handler) { loadProfile() }
                """.trimIndent(),
            ),
            serves = listOf(handlerAtRoot),
        ),
        Experiment(
            7,
            "handler-where",
            description = "«У корня»: обработчик стоит у корневого launch. «У ребёнка»: обработчики и у " +
                "\"parent\", и у \"child\", падает \"child\". Какой обработчик сработает в каждом шаге? " +
                "Предскажи и запусти.",
            serves = listOf(handlerAtRoot),
        ),
        Own(
            TheoryCard(
                id = "own-scope-first-look",
                title = "Свой scope",
                subtitle = "для работы дольше экрана",
                definition = "Аналитику нельзя обрывать с закрытием экрана. Ей нужен scope, который живёт " +
                    "дольше, — вместо `launch(Job())` из урока ${lessonNumber("coroutine-tree")}.\n" +
                    "• Его держит тот, кто живёт так же долго, — например, объект на всё приложение.\n" +
                    "• `SupervisorJob` — чтобы одна упавшая задача не гасила остальные; ошибки — ловить в " +
                    "задаче или поставить обработчик в контекст scope.\n" +
                    "• Кончилась жизнь владельца — `scope.cancel()`.",
                code = """
                    // живёт, пока живёт приложение
                    val statsScope = CoroutineScope(
                        SupervisorJob() + Dispatchers.IO,
                    )
                    fun sendStats(e: Event) =
                        statsScope.launch { api.send(e) }
                """.trimIndent(),
            ),
            serves = listOf(ownScope),
        ),
        Own(
            TheoryCard(
                id = "supervisor-job-trap-check",
                title = "Ловушка",
                subtitle = "проверь себя",
                question = "Аватарка упала. Продолжат ли работать посты? И где запускать отправку " +
                    "аналитики, которая должна дойти и после закрытия экрана?",
                code = """
                    scope.launch(SupervisorJob()) {
                        launch { loadAvatar() }
                        launch { loadPosts() }
                    }
                """.trimIndent(),
                definition = "• Нет. `SupervisorJob()` стал родителем самой корутины, а её дети — обычные: " +
                    "ошибка аватарки отменит посты. Да ещё корутина выпала из дерева scope (урок " +
                    "${lessonNumber("coroutine-tree")}). Нужен `supervisorScope { … }` внутри `launch`.\n" +
                    "• Аналитику — в своём scope, как `statsScope`: `viewModelScope` отменится вместе с экраном.",
            ),
            serves = listOf(supervisorStopsErrorUp, ownScope),
        ),
    ),
)

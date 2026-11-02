package shkurko.lab.coroutines.app.lessons

import shkurko.lab.coroutines.app.lessons.LessonStep.Experiment
import shkurko.lab.coroutines.app.lessons.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 2 — запустить, дождаться и отменить корутину; где она живёт. */
internal val launchAndWaitModule: LessonModule by lazy {
    LessonModule(
        number = 2,
        title = "Запуск и ожидание",
        subtitle = "Job, async и await, scope экрана и ViewModel",
        lessons = listOf(launchAndJob, asyncAndAwait, whereCoroutinesLive),
    )
}

/*
 * Ситуация «двойное нажатие» → Job → опыт: join → дочерние корутины → опыт: родитель ждёт детей → проверь себя.
 */
private val launchAndJob = Lesson(
    number = 7,
    id = "launch-and-job",
    title = "launch и Job",
    question = "Как дождаться запущенной корутины или остановить её?",
    goal = "держать Job корутины, чтобы дождаться её (join) или отменить (cancel).",
    introduces = listOf("Job", "join", "cancel", "дочерняя корутина"),
    requires = listOf("корутина", "launch", "scope"),
    steps = listOf(
        Own(
            TheoryCard(
                id = "refresh-twice-situation",
                title = "Обновить дважды",
                subtitle = "ситуация",
                definition = "Нажал \"Обновить\" дважды — запустились две загрузки ленты. Обе пишут в " +
                    "список, и он мигает.\n" +
                    "Нужно остановить первую загрузку, прежде чем запускать вторую. Но как до неё " +
                    "дотянуться — `launch` ведь не возвращает результат?",
                analogy = "Сделал два одинаковых заказа и хочешь отменить первый, а номера заказа нет.",
                code = """
                    fun onRefresh() {
                        scope.launch { loadFeed() }
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "job-first-look",
                title = "Job",
                subtitle = "ручка запущенной корутины",
                definition = "Результата `launch` не даёт, зато возвращает `Job` — ручку корутины:\n" +
                    "• `join()` — дождаться, пока она закончится (suspend: поток не держит);\n" +
                    "• `cancel()` — попросить остановиться;\n" +
                    "• `isActive`, `isCompleted` — что с ней сейчас.",
                analogy = "Номер заказа: по нему спрашивают \"готово?\" и отменяют.",
                code = """
                    val job = scope.launch {
                        loadFeed()
                    }
                    job.join()   // дождаться
                    job.cancel() // или отменить
                """.trimIndent(),
            ),
        ),
        Experiment(
            2,
            "launch-job",
            description = "Внутри корутины \"parent\" — два launch, у каждого свой Job. join() ждёт A (0,8 с), " +
                "потом B (1,6 с); в логе — isActive и isCompleted. CoroutineName — подпись дорожки.",
        ),
        Own(
            TheoryCard(
                id = "child-coroutine-first-look",
                title = "Child Coroutine",
                subtitle = "дочерняя корутина",
                definition = "`launch` внутри корутины запускает дочернюю. Родитель не закончится, пока не " +
                    "закончатся все дети, — даже без `join()`.\n" +
                    "Поэтому дети не теряются: отменишь родителя — отменятся и они.",
                analogy = "Бригадир не сдаёт объект, пока каждый рабочий не закончил свою часть.",
                code = """
                    scope.launch {
                        launch { loadPosts() }
                        launch { loadStories() }
                    } // готов, когда готовы оба
                """.trimIndent(),
            ),
        ),
        Experiment(
            5,
            "parent-waits",
            description = "Родитель запускает трёх детей на 1, 2 и 3 с, и его тело кончается сразу. Смотри: " +
                "\"parent\" завершается только через 3 с, вместе с последним ребёнком; точки \"ждёт детей\" — " +
                "тело готово, дети ещё работают. join() нигде нет.",
        ),
        Own(
            TheoryCard(
                id = "refresh-job-check",
                title = "Одна загрузка",
                subtitle = "проверь себя",
                question = "`onRefresh` просто делает `scope.launch { loadFeed() }`. Как переписать, чтобы " +
                    "повторное нажатие останавливало старую загрузку?",
                definition = "Хранить `Job` последней загрузки полем класса и отменять перед новым `launch` — " +
                    "список не мигает.\n" +
                    "Фильтр быстрых кликов (throttle) спасёт от двойного тапа, но не от нажатия через 3 с.",
                bad = """
                    fun onRefresh() {
                        scope.launch { loadFeed() }
                    }
                """.trimIndent(),
                good = """
                    private var job: Job? = null
                    fun onRefresh() {
                        job?.cancel()
                        job = scope.launch { loadFeed() }
                    }
                """.trimIndent(),
            ),
        ),
    ),
)

/*
 * Ситуация «два запроса по очереди» → async и await → опыт: 2 с против 1 с → ошибка в одном async → опыт:
 * всё или ничего → проверь себя.
 */
private val asyncAndAwait = Lesson(
    number = 8,
    id = "async-and-await",
    title = "async и await",
    question = "Как выполнить два независимых запроса одновременно и получить оба результата?",
    goal = "запустить независимые запросы через async и собрать результаты через await.",
    introduces = listOf("async", "Deferred", "await"),
    requires = listOf("корутина", "launch", "suspend-функция", "Job", "cancel", "дочерняя корутина"),
    steps = listOf(
        Own(
            TheoryCard(
                id = "two-requests-situation",
                title = "Два запроса",
                subtitle = "ситуация",
                definition = "Главная магазина: пользователь и его заказы, по секунде на запрос. Код в " +
                    "корутине идёт по порядку — экран ждёт 2 с.\n" +
                    "Запросы друг от друга не зависят: можно отправить оба сразу и ждать 1 с. Но `launch` " +
                    "результата не возвращает.",
                analogy = "Стоишь в одной очереди, потом в другой — а мог отправить друга во вторую.",
                code = """
                    val user = api.user()     // 1 с
                    val orders = api.orders() // ещё 1 с
                    show(user, orders)
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "async-first-look",
                title = "async и await",
                subtitle = "запустить и забрать результат",
                definition = "`async` — как `launch`, но с результатом: возвращает `Deferred` — обещание " +
                    "значения (это тоже `Job`).\n" +
                    "`await()` ждёт значение, не держа поток. Оба `async` стартуют сразу, поэтому два " +
                    "запроса идут вместе — ~1 с.",
                analogy = "Сдал вещи в две химчистки и забираешь по квитанциям, когда готово.",
                code = """
                    val user = async { api.user() }
                    val orders = async { api.orders() }
                    show(user.await(), orders.await())
                """.trimIndent(),
            ),
        ),
        Experiment(
            2,
            "sequential",
            description = "«По очереди»: user(), потом orders() — ~2 с. «Вместе»: два async под " +
                "\"root\" — ~1 с. coroutineScope вокруг них — рамка, которая ждёт оба async (урок 9). " +
                "CoroutineName — подпись дорожки.",
        ),
        Own(
            TheoryCard(
                id = "async-error-first-look",
                title = "Ошибка в async",
                subtitle = "всё или ничего",
                definition = "Если один `async` упал, `await()` бросит его исключение, а соседние `async` " +
                    "отменятся: результат без одной части обычно не нужен.\n" +
                    "Нужны все части по отдельности — оберни каждую в `runCatching` и смотри, что удалось.",
                analogy = "Без одного ингредиента торт не пекут — остальное убирают обратно.",
                code = """
                    val a = async { api.user() }
                    val b = async { api.orders() } // упал
                    a.await() // отменён вместе с ним
                """.trimIndent(),
            ),
        ),
        Experiment(
            2,
            "async-error",
            description = "Два запуска рядом, orders без сети падает через 0,5 с. \"целиком\" — всё или ничего: " +
                "user отменён ✕, родитель упал 💥. \"по частям\": runCatching — у каждого свой Result, user ✓. " +
                "awaitAll — дождаться всех, CoroutineName — подпись дорожки.",
        ),
        Own(
            TheoryCard(
                id = "await-right-away-check",
                title = "await сразу",
                subtitle = "проверь себя",
                question = "Запросы по 1 с. Сколько займёт этот код и почему?",
                code = """
                    val user =
                        async { api.user() }.await()
                    val orders =
                        async { api.orders() }.await()
                """.trimIndent(),
                definition = "~2 с: `await()` сразу за `async` ждёт первый запрос, и только потом стартует " +
                    "второй.\n" +
                    "Чтобы шли вместе — сначала запусти оба `async`, потом зови `await()`.",
                analogy = "Сдал вещи в химчистку и стоишь у стойки, пока не отдадут, — во вторую не успел.",
            ),
        ),
    ),
)

/*
 * Ситуация «ушёл с экрана, а загрузка идёт» → viewModelScope и lifecycleScope → опыт: поворот →
 * coroutineScope → опыт: рамка ждёт детей → проверь себя.
 */
private val whereCoroutinesLive = Lesson(
    number = 9,
    id = "where-coroutines-live",
    title = "Где живут корутины",
    question = "В каком scope запускать корутину, чтобы она не пережила экран и не оборвалась при повороте?",
    goal = "выбрать между viewModelScope, lifecycleScope и coroutineScope по тому, сколько должна жить работа.",
    introduces = listOf("viewModelScope", "lifecycleScope", "coroutineScope"),
    requires = listOf("корутина", "scope", "launch", "async", "дочерняя корутина", "cancel"),
    steps = listOf(
        Own(
            TheoryCard(
                id = "screen-left-situation",
                title = "Экран закрыт",
                subtitle = "ситуация",
                definition = "Ушёл с экрана, а загрузка продолжается: тратит сеть и пишет в экран, которого " +
                    "уже нет.\n" +
                    "Повернул телефон — экран создаётся заново, и загрузка начинается с нуля.\n" +
                    "Сколько живёт корутина, решает scope: закрылся он — отменены все его корутины.",
                analogy = "Выключил рубильник в щитке — погасло всё в квартире, а не лампочка за лампочкой.",
            ),
        ),
        Own(
            TheoryCard(
                id = "android-scopes-first-look",
                title = "viewModelScope и lifecycleScope",
                subtitle = "scope ViewModel и экрана",
                definition = "• `lifecycleScope` живёт, как экран: закрыл или повернул — корутины отменены.\n" +
                    "• `viewModelScope` живёт, как ViewModel: поворот переживает, отменяется, когда экран " +
                    "закрыт насовсем.\n" +
                    "Загрузка данных — во `viewModelScope`.",
                analogy = "Экран — номер в гостинице на ночь, ViewModel — бронь на всю поездку.",
                code = """
                    class FeedViewModel : ViewModel() {
                        fun load() =
                            viewModelScope.launch {
                                feed = api.feed()
                            }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            17,
            "rotation",
            description = "Две загрузки по 6 с: \"vm\" — в scope, который живёт, как viewModelScope, " +
                "\"экран\" — в scope экрана (screen.onScreen), как lifecycleScope. Поверни телефон, пока " +
                "они идут: \"экран\" ✕ и начинается заново, \"vm\" идёт дальше.",
        ),
        Own(
            TheoryCard(
                id = "coroutinescope-first-look",
                title = "coroutineScope",
                subtitle = "рамка внутри suspend-функции",
                definition = "`coroutineScope { … }` — suspend-функция: внутри можно запускать `launch` и " +
                    "`async`, а вернётся она, только когда закончатся все.\n" +
                    "Так репозиторий запускает запросы параллельно, не зная, чей scope его вызвал: " +
                    "отменят вызывающего — отменятся и они.",
                analogy = "Папка с заданием: сдаёшь её, когда готовы все листы.",
                code = """
                    suspend fun load() = coroutineScope {
                        val u = async { api.user() }
                        val o = async { api.orders() }
                        Dashboard(u.await(), o.await())
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            2,
            "coroutine-scope-waits",
            description = "Тело coroutineScope запускает \"contacts\" (1,5 с) и \"photos\" (1 с) и кончается " +
                "сразу. Смотри: строка \"после coroutineScope\" — только через 1,5 с, когда готовы оба.",
        ),
        Own(
            TheoryCard(
                id = "which-scope-check",
                title = "Какой scope",
                subtitle = "проверь себя",
                question = "Где запустить:\n" +
                    "1. загрузку ленты, которая не должна начинаться заново при повороте;\n" +
                    "2. два запроса внутри `repo.dashboard()`;\n" +
                    "3. анимацию подсказки на экране?",
                definition = "1. `viewModelScope` — переживёт поворот.\n" +
                    "2. `coroutineScope` — рамка внутри suspend-функции, живёт, пока жив вызвавший.\n" +
                    "3. `lifecycleScope` — анимация нужна, только пока есть экран.",
                analogy = "Бронь на поездку, папка с заданием и номер на ночь — каждому свой срок.",
            ),
        ),
    ),
)

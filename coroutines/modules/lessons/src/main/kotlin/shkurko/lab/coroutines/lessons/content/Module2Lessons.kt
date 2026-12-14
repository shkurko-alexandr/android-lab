package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.experiments.builders.buildersExperiments
import shkurko.lab.coroutines.experiments.lifecycle.lifecycleExperiments
import shkurko.lab.coroutines.experiments.structured.structuredExperiments
import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Card
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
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

private val jobJoinsAndCancels = Claim("`launch` возвращает `Job`: `join` ждёт корутину, `cancel` просит остановиться")
private val childBelongsToParent = Claim(
    "`launch` внутри корутины — дочерняя: родитель не завершится раньше детей, отмена родителя отменяет " +
        "детей",
)

/*
 * Каркас — docs/LESSONS_PLAN.md, «Каркас по методике». Сквозной пример модуля — главный экран магазина: аватар
 * и заказы по userId. Образ Job — «номер заказа».
 */
private val launchAndJob = Lesson(
    number = 7,
    id = "launch-and-job",
    title = "launch и Job",
    question = "Как дождаться запущенной корутины или остановить её?",
    goal = "через Job отменить ненужную корутину, дождаться её окончания или проверить, идёт ли она ещё.",
    introduces = listOf(Concepts.job, Concepts.join, Concepts.cancel, Concepts.childCoroutine),
    claims = listOf(jobJoinsAndCancels, childBelongsToParent),
    steps = listOf(
        Card(
            TheoryCard(
                id = "refresh-twice-situation",
                title = "Обновить дважды",
                subtitle = "ситуация",
                definition = "Главный экран магазина. Нажал \"Обновить\" дважды — запустились две загрузки " +
                    "заказов. Обе пишут в список, и он мигает.\n" +
                    "Нужно остановить первую загрузку, прежде чем запускать вторую. Но как до неё " +
                    "дотянуться — `launch` ведь не возвращает результат?",
                code = """
                    fun onRefresh() {
                        scope.launch { loadOrders() }
                    }
                """.trimIndent(),
            ),
        ),
        Card(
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
                        loadOrders()
                    }
                    job.cancel() // отменить
                    job.join()   // дождаться: в корутине
                """.trimIndent(),
            ),
            serves = listOf(jobJoinsAndCancels),
        ),
        Experiment(
            buildersExperiments,
            "launch-job",
            serves = listOf(jobJoinsAndCancels),
        ),
        Card(
            TheoryCard(
                id = "child-coroutine-first-look",
                title = "Child Coroutine",
                subtitle = "дочерняя корутина",
                definition = "`launch` внутри корутины запускает дочернюю. Родитель не завершится, пока не " +
                    "закончатся все дети, — даже без `join()`.\n" +
                    "Поэтому дети не теряются: отменишь родителя — отменятся и они.",
                analogy = "Бригадир не сдаёт объект, пока каждый рабочий не закончил свою часть.",
                code = """
                    scope.launch {
                        launch { loadAvatar() }
                        launch { loadOrders() }
                    } // завершится после обоих
                """.trimIndent(),
            ),
            serves = listOf(childBelongsToParent),
        ),
        Experiment(
            structuredExperiments,
            "parent-waits",
            serves = listOf(childBelongsToParent),
        ),
        Card(
            TheoryCard(
                id = "search-job-check",
                title = "Поиск по буквам",
                subtitle = "проверь себя",
                question = "Поиск товаров: на каждую букву запускается запрос. Ответы приходят вразнобой, и " +
                    "старый затирает новый. Как переписать?",
                definition = "Хранить `Job` последнего поиска полем класса и отменять его перед новым `launch`: " +
                    "работает только запрос по последнему тексту.",
                bad = """
                    fun onQuery(text: String) {
                        scope.launch { search(text) }
                    }
                """.trimIndent(),
                good = """
                    private var job: Job? = null
                    fun onQuery(text: String) {
                        job?.cancel()
                        job = scope.launch { search(text) }
                    }
                """.trimIndent(),
            ),
            serves = listOf(jobJoinsAndCancels),
        ),
    ),
)

private val asyncRunsTogether = Claim(
    "`async` запускает корутину с результатом; запустить все, потом `await` — запросы идут вместе",
)
private val coroutineScopeWaitsAll = Claim(
    "`coroutineScope` — рамка в suspend-функции: вернётся, когда закончатся все корутины внутри",
)
private val coroutineScopeCancelsOwn = Claim(
    "корутины внутри `coroutineScope` — дети вызвавшей: её отмена остановит их, а остальной scope не тронет",
)

/*
 * Каркас — docs/LESSONS_PLAN.md, «Каркас по методике». Ошибка в async — в модуле 6, где ошибки объясняются
 * целиком; здесь вместо неё coroutineScope: без него async в suspend-функции не написать. Образ async —
 * «квитанции химчистки».
 */
private val asyncAndAwait = Lesson(
    number = 8,
    id = "async-and-await",
    title = "async и await",
    question = "Как выполнить два независимых запроса одновременно и получить оба результата?",
    goal = "запустить независимые запросы через async и собрать результаты через await — и в suspend-функции тоже.",
    introduces = listOf(Concepts.async, Concepts.deferred, Concepts.await, Concepts.coroutineScope),
    claims = listOf(asyncRunsTogether, coroutineScopeWaitsAll, coroutineScopeCancelsOwn),
    steps = listOf(
        Card(
            TheoryCard(
                id = "two-requests-situation",
                title = "Два запроса",
                subtitle = "ситуация",
                definition = "Главный экран магазина: аватар и заказы по `id` пользователя, по секунде на " +
                    "запрос. Код в корутине идёт по порядку — экран ждёт 2s.\n" +
                    "Запросы друг от друга не зависят: можно отправить оба сразу и ждать 1s. Но `launch` " +
                    "результата не возвращает.",
                code = """
                    val avatar = api.avatar(id) // 1s
                    val orders = api.orders(id) // ещё 1s
                    show(avatar, orders)
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "async-first-look",
                title = "async и await",
                subtitle = "запустить и забрать результат",
                definition = "`async` — как `launch`: его зовут на scope (`scope.async { }`) или внутри " +
                    "корутины. Но он с результатом: возвращает `Deferred` — обещание значения (это тоже `Job`).\n" +
                    "`await()` ждёт значение, не держа поток. Оба `async` стартуют сразу, поэтому два " +
                    "запроса идут вместе — ~1s.",
                analogy = "Сдал вещи в две химчистки и забираешь по квитанциям, когда готово.",
                code = """
                    val avatar = async { api.avatar(id) }
                    val orders = async { api.orders(id) }
                    show(avatar.await(), orders.await())
                """.trimIndent(),
            ),
            serves = listOf(asyncRunsTogether),
        ),
        Experiment(
            buildersExperiments,
            "sequential",
            serves = listOf(asyncRunsTogether),
        ),
        Card(
            TheoryCard(
                id = "coroutinescope-first-look",
                title = "coroutineScope",
                subtitle = "рамка внутри suspend-функции",
                definition = "`async` и `launch` запускают в scope, а suspend-функция репозитория не знает, из " +
                    "какой корутины её вызвали. `coroutineScope { … }` заводит scope внутри этой корутины:\n" +
                    "• запросы в нём идут вместе, а вернётся он, когда закончатся все;\n" +
                    "• отменят вызвавшую корутину — отменятся и они.",
                analogy = "Папка с заданием: сдаёшь её, когда готовы все листы.",
                code = """
                    suspend fun home(id: Int) =
                        coroutineScope {
                            val a = async { api.avatar(id) }
                            val o = async { api.orders(id) }
                            Home(a.await(), o.await())
                        }
                """.trimIndent(),
            ),
            serves = listOf(coroutineScopeWaitsAll),
        ),
        Card(
            TheoryCard(
                id = "why-coroutinescope",
                title = "Зачем coroutineScope",
                subtitle = "отменить только эти запросы",
                definition = "Корутина загрузки вызвала `home(id)`. Человек нажал \"Обновить\" — эту загрузку " +
                    "отменяют: `job.cancel()`. Остальная работа экрана идёт дальше.\n" +
                    "Запросы из `scope.async` — дети scope экрана, поэтому отмена загрузки их не остановит. " +
                    "Запросы внутри `coroutineScope` — дети загрузки: остановятся они, и только они.",
                bad = """
                    // в home(id), scope — scope экрана
                    val a = scope.async { api.avatar(id) }
                    val o = scope.async { api.orders(id) }
                    Home(a.await(), o.await())
                """.trimIndent(),
                good = """
                    coroutineScope {
                        val a = async { api.avatar(id) }
                        val o = async { api.orders(id) }
                        Home(a.await(), o.await())
                    }
                """.trimIndent(),
            ),
            serves = listOf(coroutineScopeCancelsOwn),
        ),
        Experiment(
            buildersExperiments,
            "coroutine-scope-waits",
            serves = listOf(coroutineScopeWaitsAll),
        ),
        Card(
            TheoryCard(
                id = "await-right-away-check",
                title = "await сразу",
                subtitle = "проверь себя",
                question = "Запросы по 1s. Сколько займёт этот код и почему?",
                code = """
                    val avatar =
                        async { api.avatar(id) }.await()
                    val orders =
                        async { api.orders(id) }.await()
                """.trimIndent(),
                definition = "~2s: `await()` сразу за `async` ждёт первый запрос, и только потом стартует " +
                    "второй.\n" +
                    "Чтобы шли вместе — сначала запусти оба `async`, потом зови `await()`.",
            ),
            serves = listOf(asyncRunsTogether),
        ),
    ),
)

private val androidScopesLifetime = Claim(
    "`lifecycleScope` живёт, как экран, `viewModelScope` — как ViewModel: поворот переживает",
)

/*
 * Каркас — docs/LESSONS_PLAN.md, «Каркас по методике». Scope объяснён в уроке 5 — здесь его показывает опыт
 * «Закрыть экран», новое — два scope Android.
 */
private val whereCoroutinesLive = Lesson(
    number = 9,
    id = "where-coroutines-live",
    title = "Где живут корутины",
    question = "В каком scope запускать корутину, чтобы она не пережила экран и не оборвалась при повороте?",
    goal = "выбрать между viewModelScope, lifecycleScope и coroutineScope по тому, сколько должна жить работа.",
    introduces = listOf(Concepts.viewModelScope, Concepts.lifecycleScope),
    claims = listOf(scopeEndCancels, androidScopesLifetime, coroutineScopeWaitsAll),
    steps = listOf(
        Card(
            TheoryCard(
                id = "screen-left-situation",
                title = "Закрыли или повернули",
                subtitle = "ситуация",
                definition = "Scope отменяет корутины вместе с экраном (урок " +
                    "${lessonNumber("how-to-start-coroutine")}) — работа его больше не переживает, как у потоков " +
                    "и колбэков.\n" +
                    "Но на Android экран исчезает двумя способами: его закрывают насовсем — и пересоздают при " +
                    "повороте. Загрузка в scope экрана при повороте оборвётся и начнётся с нуля.\n" +
                    "Какой scope взять, чтобы поворот её не трогал?",
            ),
        ),
        Experiment(structuredExperiments, "close-screen", serves = listOf(scopeEndCancels)),
        Card(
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
                    class HomeViewModel : ViewModel() {
                        fun load() =
                            viewModelScope.launch {
                                orders = api.orders(id)
                            }
                    }
                """.trimIndent(),
            ),
            serves = listOf(androidScopesLifetime),
        ),
        Experiment(
            lifecycleExperiments,
            "rotation",
            serves = listOf(androidScopesLifetime),
        ),
        Card(
            TheoryCard(
                id = "which-scope-check",
                title = "Какой scope",
                subtitle = "проверь себя",
                question = "Где запустить:\n" +
                    "1. отправку заказа, которая должна дойти, даже если телефон повернули;\n" +
                    "2. два запроса внутри `repo.home()`;\n" +
                    "3. анимацию подсказки на экране?",
                definition = "1. `viewModelScope` — переживёт поворот.\n" +
                    "2. `coroutineScope` — рамка внутри suspend-функции: запросы идут вместе, функция вернётся " +
                    "с обоими.\n" +
                    "3. `lifecycleScope` — анимация нужна, только пока есть экран.",
            ),
            serves = listOf(androidScopesLifetime, coroutineScopeWaitsAll),
        ),
    ),
)

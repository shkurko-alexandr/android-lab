package shkurko.lab.coroutines.theory.content.practices

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Порядок: как отдавать поток наружу → где менять контекст → как обрабатывать «только свежее» →
 * типовые сценарии (поиск, прогресс, состояние из нескольких источников) → один горячий поток на всех.
 */
val flowPracticesTopic = TheoryTopic(
    id = "practices-flow",
    title = "Flow",
    subtitle = "read-only наружу, flowOn, свежие данные, типовые сценарии",
    about = "Рецепты для Flow: что отдавать наружу, где переключать поток, типовые сценарии экрана.",
    cards = listOf(
        TheoryCard(
            id = "expose-read-only",
            title = "Наружу — read-only",
            subtitle = "менять состояние может только владелец",
            definition = "Внутри класса — MutableStateFlow, наружу — StateFlow.\n" +
                "Тогда никто снаружи не поменяет состояние в обход логики, " +
                "а все изменения видны в одном месте.",
            analogy = "Табло показывает расписание всем, но править его может только диспетчер.",
            code = """
                private val _state =
                    MutableStateFlow(UiState())
                val state: StateFlow<UiState> =
                    _state.asStateFlow()
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(15, "MutableStateFlow внутри, StateFlow наружу"),
            ),
        ),
        TheoryCard(
            id = "context-via-flowon",
            title = "Контекст — через flowOn",
            subtitle = "источник сам на IO, сбор — где вызвали",
            definition = "`flowOn(io)` переносит на IO всё, что выше него: чтение, парсинг.\n" +
                "Ниже `flowOn` и в `collect` код остаётся в контексте вызывающего — обычно Main.",
            bad = """
                flow {
                    withContext(IO) { emit(read()) }
                } // IllegalStateException
            """.trimIndent(),
            good = """
                flow { emit(read()) }
                    .map { parse(it) }
                    .flowOn(io) // read и parse — на IO
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(11, "emit из withContext падает, flowOn — работает"),
            ),
        ),
        TheoryCard(
            id = "process-only-latest",
            title = "Обрабатывать только свежее",
            subtitle = "collectLatest и conflate",
            definition = "Если новое значение делает старое ненужным (перерисовка, расчёт):\n" +
                "• `collectLatest` — отменит обработку старого, когда пришло новое;\n" +
                "• `conflate` — пропустит значения, пока коллектор занят.",
            analogy = "Читать только последний выпуск газеты, а не всю стопку подряд.",
            code = """
                location.collectLatest { point ->
                    val route = buildRoute(point)
                    show(route)
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(12, "collectLatest и conflate на медленном коллекторе"),
            ),
        ),
        TheoryCard(
            id = "search-as-you-type",
            title = "Поиск при вводе",
            subtitle = "debounce + distinctUntilChanged + flatMapLatest",
            definition = "1. `debounce(300)` — ждём паузу в наборе.\n" +
                "2. `distinctUntilChanged` — тот же запрос не повторяем.\n" +
                "3. `flatMapLatest` — новый запрос отменяет старый: старые ответы не перезапишут новые.",
            analogy = "Продавец дослушивает вопрос до конца и не отвечает на тот, что вы уже переспросили.",
            code = """
                query.debounce(300)
                    .distinctUntilChanged()
                    .flatMapLatest { repo.search(it) }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(18, "Мини-фича \"поиск\": отмена устаревшего запроса на таймлайне"),
            ),
        ),
        TheoryCard(
            id = "progress-via-flow",
            title = "Прогресс через Flow",
            subtitle = "долгая операция сообщает о ходе",
            definition = "Загрузка или импорт отдают Flow<Progress>: сначала проценты, в конце результат.\n" +
                "UI просто собирает поток, а отмена сбора отменяет и саму работу.",
            analogy = "Трекер посылки: \"принята\", \"в пути\", \"доставлена\".",
            code = """
                fun download(url: String) = flow {
                    emit(Progress(0))
                    // … emit(Progress(50)) …
                    emit(Done(file))
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(19, "Прогресс CoroutineWorker на экране"),
            ),
        ),
        TheoryCard(
            id = "state-from-many-sources",
            title = "Состояние из нескольких источников",
            subtitle = "combine + stateIn",
            definition = "Данные, фильтр и статус сети — три Flow. `combine` собирает из них один UiState, " +
                "`stateIn` делает его горячим StateFlow для экрана.\n" +
                "Состояние вычисляется, а не обновляется вручную в десяти местах.",
            analogy = "Итог в чеке пересчитывается сам, когда меняется любая строка.",
            code = """
                combine(items, filter) { list, f ->
                    UiState(list.filter(f::matches))
                }.stateIn(scope, WhileSubscribed(5_000),
                    UiState())
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(18, "UiState экрана поиска собирается через combine"),
            ),
        ),
        TheoryCard(
            id = "one-hot-flow-for-all",
            title = "Один горячий Flow на всех",
            subtitle = "shareIn / stateIn — в свойстве",
            definition = "`shareIn` и `stateIn` внутри функции создают новый горячий поток при каждом вызове: " +
                "лишние подключения и запросы.\n" +
                "Создай его один раз в свойстве — все подписчики получат один и тот же.",
            bad = """
                // fun — новый поток на каждый вызов
                fun prices() = source
                    .shareIn(scope, Lazily)
            """.trimIndent(),
            good = """
                // один поток на всех
                val prices = source
                    .shareIn(scope, Lazily)
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(15, "shareIn: один источник на несколько подписчиков"),
            ),
        ),
    ),
)

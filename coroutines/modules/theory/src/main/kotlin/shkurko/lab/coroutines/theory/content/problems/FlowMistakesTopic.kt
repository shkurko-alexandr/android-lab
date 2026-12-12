package shkurko.lab.coroutines.theory.content.problems

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.lessonLink

/*
 * Топ ошибок с Flow: бесконечный collect → StateFlow и изменяемые данные → холодность → обработка ошибок. Ошибки с контекстом (withContext внутри flow) и stateIn в функции уже показаны в «Лучших практиках».
 */
val flowMistakesTopic = TheoryTopic(
    id = "mistakes-flow",
    title = "Ошибки: Flow",
    subtitle = "бесконечный collect, StateFlow, холодность, ошибки",
    about = "Частые ошибки с Flow: вечный collect, лишние значения StateFlow, холодность там, где ждали горячего.",
    cards = listOf(
        TheoryCard(
            id = "code-after-collect",
            title = "Код после collect",
            subtitle = "никогда не выполнится",
            definition = "`collect` у StateFlow и SharedFlow не завершается: поток бесконечный. " +
                "Следующий `collect` в той же корутине не начнётся никогда.",
            bad = """
                launch {
                    state.collect { render(it) }
                    events.collect { show(it) } // ✗
                }
            """.trimIndent(),
            good = """
                launch { state.collect { render(it) } }
                launch { events.collect { show(it) } }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(34, "Горячий поток: collect не заканчивается"),
            ),
        ),
        TheoryCard(
            id = "mutated-object-in-stateflow",
            title = "Изменили объект внутри StateFlow",
            subtitle = "UI не обновляется",
            definition = "StateFlow сравнивает новое значение со старым через `equals`. Положили тот же объект, " +
                "изменённый на месте, — \"ничего не изменилось\", UI не обновится.",
            bad = """
                val s = _state.value
                s.items.add(item)  // тот же список
                _state.value = s   // равно — пропуск
            """.trimIndent(),
            good = """
                _state.update {
                    it.copy(items = it.items + item)
                }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(35, "StateFlow пропускает значение, равное текущему"),
            ),
        ),
        TheoryCard(
            id = "cold-flow-collected-twice",
            title = "Холодный Flow собран дважды",
            subtitle = "два запроса вместо одного",
            definition = "Каждый `collect` холодного Flow заново выполняет его блок: " +
                "два подписчика — два запроса в сеть. Один источник на всех — `shareIn` или `stateIn`.",
            bad = """
                val news = repo.news() // холодный
                launch { news.collect(::showList) }
                launch { news.collect(::showBadge) }
            """.trimIndent(),
            good = """
                val news = repo.news()
                    .shareIn(scope, WhileSubscribed())
                // один запрос на обоих подписчиков
            """.trimIndent(),
            experiments = listOf(
                lessonLink(34, "Холодный и горячий источник с двумя подписчиками"),
            ),
        ),
        TheoryCard(
            id = "catch-in-wrong-place",
            title = "catch стоит не там",
            subtitle = "ловит только то, что выше",
            definition = "`catch` перехватывает ошибки операторов выше себя. Ошибку внутри `collect` " +
                "он не увидит. Перенеси обработку в `onEach` перед `catch`.",
            bad = """
                flow.catch { showError(it) }
                    .collect { render(it) } // ✗ тут
            """.trimIndent(),
            good = """
                flow.onEach { render(it) }
                    .catch { showError(it) }
                    .launchIn(scope)
            """.trimIndent(),
            experiments = listOf(
                lessonLink(33, "catch ловит только то, что выше него"),
            ),
        ),
        TheoryCard(
            id = "try-catch-around-emit",
            title = "try/catch вокруг emit",
            subtitle = "нарушение прозрачности исключений",
            definition = "`try` вокруг `emit` ловит и ошибки коллектора — а Flow после этого " +
                "продолжает эмитить. Так нельзя: IllegalStateException. Используй оператор `catch`.",
            bad = """
                flow {
                    try { emit(load()) }
                    catch (e: Exception) { emit(Error) }
                }
            """.trimIndent(),
            good = """
                flow { emit(load()) }
                    .catch { emit(Error) }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(33, "Exception transparency: почему нельзя ловить вокруг emit"),
            ),
        ),
        TheoryCard(
            id = "error-completes-flow",
            title = "Ошибка завершает Flow",
            subtitle = "поиск перестаёт работать",
            definition = "После ошибки Flow завершён навсегда, даже если `catch` её обработал. " +
                "Если поток должен жить дальше (поиск), ловить ошибку нужно во внутреннем Flow.",
            bad = """
                query.flatMapLatest { repo.search(it) }
                    .catch { emit(Empty) } // и всё
            """.trimIndent(),
            good = """
                query.flatMapLatest { q ->
                    repo.search(q).catch { emit(Empty) }
                }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(33, "catch снаружи: ошибка завершает flow"),
            ),
        ),
        TheoryCard(
            id = "event-lost-without-screen",
            title = "Событие пропало",
            subtitle = "пока экрана не было",
            definition = "Во время поворота старый экран уже не слушает, а новый ещё не подписался. `SharedFlow` " +
                "без replay и канал без буфера событие не хранят: отправили в этот момент — оно пропало, " +
                "и ошибки не видно.\n" +
                "Канал с буфером держит событие, пока новый экран его не заберёт.",
            bad = """
                val events = MutableSharedFlow<Event>()
                // или Channel<Event>()
                events.tryEmit(Deleted) // пропало
            """.trimIndent(),
            good = """
                val events = Channel<Event>(BUFFERED)
                val eventsFlow = events.receiveAsFlow()
                events.trySend(Deleted) // ждёт экран
            """.trimIndent(),
            experiments = listOf(
                lessonLink(38, "Канал без буфера и с буфером: когда событие теряется"),
            ),
        ),
        TheoryCard(
            id = "consume-as-flow-after-rotation",
            title = "consumeAsFlow() для событий",
            subtitle = "экран падает после поворота",
            definition = "`consumeAsFlow()` можно собрать только один раз. Экран повернули — первый сбор отменился " +
                "и закрыл канал, а новый экран падает с IllegalStateException.\n" +
                "`receiveAsFlow()` собирают сколько угодно раз. Но одновременно слушать должен один " +
                "экран: два поделят события между собой.",
            bad = """
                // второй collect упадёт
                val events = channel.consumeAsFlow()
            """.trimIndent(),
            good = """
                // новый экран продолжит читать канал
                val events = channel.receiveAsFlow()
            """.trimIndent(),
            experiments = listOf(
                lessonLink(38, "События после поворота: receiveAsFlow"),
            ),
        ),
        TheoryCard(
            id = "empty-await-close",
            title = "Пустой awaitClose",
            subtitle = "слушатель не снят",
            definition = "`awaitClose { }` спасает от падения, но слушателя сам не снимает. Экран закрыли, а GPS " +
                "работает дальше: тратит батарею и держит в памяти всё, что захватил слушатель.\n" +
                "В `awaitClose` снимают тот же объект, который регистрировали.",
            bad = """
                callbackFlow {
                    gps.register { trySend(it) }
                    awaitClose { } // GPS работает дальше
                }
            """.trimIndent(),
            good = """
                callbackFlow {
                    val onPoint = Listener { trySend(it) }
                    gps.register(onPoint)
                    awaitClose { gps.unregister(onPoint) }
                }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(37, "callbackFlow и awaitClose: когда снимается слушатель"),
            ),
        ),
        TheoryCard(
            id = "side-effect-in-update",
            title = "Лишнее внутри update",
            subtitle = "блок может повториться",
            definition = "Если значение поменяли, пока блок `update` работал, он выполнится ещё раз. Вместе с ним " +
                "повторится всё, что внутри: запрос, запись в лог, событие аналитики.\n" +
                "В блоке только считают новое значение, остальное — до или после `update`.",
            bad = """
                _state.update {
                    // может выполниться дважды
                    analytics.track("like")
                    it.copy(likes = it.likes + 1)
                }
            """.trimIndent(),
            good = """
                _state.update {
                    it.copy(likes = it.likes + 1)
                }
                analytics.track("like")
            """.trimIndent(),
            experiments = listOf(
                lessonLink(35, "update: блок считается заново, если значение поменяли"),
            ),
        ),
        TheoryCard(
            id = "sample-drops-last-value",
            title = "sample теряет последнее",
            subtitle = "прогресс застрял на 90 %",
            definition = "`sample` отдаёт значение по часам. Если flow закончился между отметками, последнее " +
                "значение пропадёт: файл загружен, а полоска стоит на 90 %.\n" +
                "Конец загрузки показывают отдельно — после `collect`. Если загрузка упала, до этой " +
                "строки дело не дойдёт.",
            bad = """
                progress.sample(500)
                    .collect { bar.show(it) }
                // 100 % может не прийти
            """.trimIndent(),
            good = """
                progress.sample(500)
                    .collect { bar.show(it) }
                bar.show(100) // загрузка закончилась
            """.trimIndent(),
            experiments = listOf(
                lessonLink(31, "sample: прогресс загрузки раз в 500ms"),
            ),
        ),
        TheoryCard(
            id = "stale-cache-over-fresh",
            title = "Кэш затёр свежие данные",
            subtitle = "медленный источник пришёл последним",
            definition = "`merge` отдаёт значения в том порядке, в каком они пришли. Если кэш задержался, старый " +
                "список ляжет поверх нового.\n" +
                "Порядок задают явно: сначала кэш, потом сервер. Если есть база, экран слушает только её, " +
                "а ответ сервера пишут в базу.",
            bad = """
                merge(
                    flow { emit(cache.news()) },
                    flow { emit(api.news()) },
                ) // кэш может прийти вторым
            """.trimIndent(),
            good = """
                flow {
                    emit(cache.news())
                    emit(api.news()) // всегда последним
                }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(40, "Экран слушает базу, а обновление пишет в неё"),
            ),
        ),
    ),
)

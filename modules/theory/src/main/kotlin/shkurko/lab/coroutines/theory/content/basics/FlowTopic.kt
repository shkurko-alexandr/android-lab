package shkurko.lab.coroutines.theory.content.basics

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Порядок: что такое Flow и как он запускается (cold, операторы, flowOn) →
 * быстрый производитель и медленный потребитель (backpressure, conflation, debounce) →
 * комбинирование (flatMapLatest, combine) → ошибки (exception transparency, retry) →
 * горячие потоки (hot, StateFlow, SharedFlow, stateIn) → мост от колбэков (callbackFlow).
 */
val flowTopic = TheoryTopic(
    id = "flow",
    title = "Flow",
    subtitle = "Холодные и горячие потоки, операторы, ошибки, StateFlow",
    cards = listOf(
        TheoryCard(
            id = "flow",
            title = "Flow",
            subtitle = "асинхронный поток значений",
            definition = "Последовательность значений, которые приходят со временем: \"`suspend`-функция, которая " +
                "возвращает много значений\".\n" +
                "Производитель вызывает `emit`, потребитель — `collect`.",
            analogy = "Кран с водой: значения текут одно за другим.",
            code = """
                val ticks = flow {
                    repeat(3) { emit(it); delay(1000) }
                }
                ticks.collect { println(it) } // 0 1 2
            """.trimIndent(),
            lessons = listOf(
                lesson(11, "Первый flow { }: когда он стартует и когда заканчивается"),
            ),
        ),
        TheoryCard(
            id = "cold-flow",
            title = "Cold flow",
            subtitle = "холодный поток",
            definition = "Ничего не делает, пока его не собирают.\n" +
                "Каждый `collect` запускает код внутри `flow { }` заново, с самого начала. Обычный `flow { }` — холодный.",
            analogy = "Видео по запросу: каждый зритель смотрит с начала.",
            code = """
                val f = flow { log("старт"); emit(1) }
                f.collect { }  // старт
                f.collect { }  // старт — ещё раз
            """.trimIndent(),
            lessons = listOf(
                lesson(11, "Два collect одного Flow — два независимых запуска на таймлайне"),
            ),
        ),
        TheoryCard(
            id = "intermediate-terminal-operator",
            title = "Intermediate / Terminal operator",
            subtitle = "промежуточный / терминальный оператор",
            definition = "• Промежуточные (`map`, `filter`, `onEach`…) только описывают преобразование и возвращают " +
                "новый Flow — ничего не запускают.\n" +
                "• Терминальные (`collect`, `first`, `toList`…) — `suspend`-функции, которые запускают поток.",
            analogy = "Рецепт и готовка: пока не встал к плите, рецепт можно дописывать.",
            code = """
                val names = users // пока ничего
                    .filter { it.active }
                    .map { it.name }
                names.toList()    // а вот тут поехали
            """.trimIndent(),
            lessons = listOf(
                lesson(11, "Цепочка операторов: какой шаг и когда выполняется"),
            ),
        ),
        TheoryCard(
            id = "terminal-operators",
            title = "Terminal operators",
            subtitle = "чем запустить поток",
            definition = "• `collect { }` — обработать каждое значение;\n" +
                "• `first()` — взять первое и отменить поток;\n" +
                "• `toList()` — собрать всё (только для конечных Flow);\n" +
                "• `launchIn(scope)` — то же, что `scope.launch` { `collect()` }, вернёт Job.",
            analogy = "Кран с водой: можно пить, набрать стакан или поставить ведро.",
            code = """
                val first = prices.first()
                events
                    .onEach { log(it) }
                    .launchIn(viewModelScope)
            """.trimIndent(),
            lessons = listOf(
                lesson(11, "Терминальные операторы: что запускает поток и когда он останавливается"),
            ),
        ),
        TheoryCard(
            id = "flowon",
            title = "flowOn",
            subtitle = "сменить контекст источника",
            definition = "Flow выполняется в контексте того, кто вызвал `collect`.\n" +
                "Чтобы источник работал на другом диспетчере, ставят `flowOn` — он действует только на операторы " +
                "выше себя. `withContext` внутри `flow { }` запрещён.",
            analogy = "Заказ на заводе: детали до отметки делают в другом цехе, сборку — у тебя.",
            code = """
                flow { emit(readFile()) } // на IO
                    .map { parse(it) }    // на IO
                    .flowOn(Dispatchers.IO)
                    .collect { show(it) } // на Main
            """.trimIndent(),
            lessons = listOf(
                lesson(11, "\"Цвет по потокам\": источник на IO, сборщик на Main"),
            ),
        ),
        TheoryCard(
            id = "backpressure",
            title = "Backpressure",
            subtitle = "противодавление",
            definition = "Что делать, если производитель быстрее потребителя.\n" +
                "По умолчанию Flow последовательный: `emit` ждёт, пока `collect` обработает значение. Варианты: " +
                "`buffer`, `conflate`, `collectLatest`.",
            analogy = "Конвейер: если упаковщик не успевает, ленту притормаживают.",
            code = """
                fast.buffer(64)  // копить в очереди
                fast.conflate()  // брать последнее
                fast.collectLatest { } // бросать старое
            """.trimIndent(),
            lessons = listOf(
                lesson(12, "Один быстрый источник и четыре стратегии: сравни, сколько значений дошло"),
            ),
        ),
        TheoryCard(
            id = "conflation",
            title = "Conflation",
            subtitle = "слияние, \"только свежее\"",
            definition = "Медленный потребитель получает только самое свежее значение, промежуточные выбрасываются.\n" +
                "Подходит для состояния (прогресс, координаты), но не для событий. StateFlow работает так всегда.",
            analogy = "Читать только последнюю сводку погоды, а не все за день.",
            code = """
                progress // 1, 2, 3 … 100
                    .conflate()
                    .collect { delay(500); show(it) }
                // покажет, например: 1, 37, 82, 100
            """.trimIndent(),
            lessons = listOf(
                lesson(12, "conflate: какие значения пропали по дороге"),
                lesson(15, "StateFlow: почему он отдаёт не каждое значение"),
            ),
        ),
        TheoryCard(
            id = "debounce",
            title = "debounce",
            subtitle = "антидребезг",
            definition = "Пропускает значение, только если после него была пауза нужной длины.\n" +
                "Классический пример — поиск: запрос уходит, когда пользователь перестал печатать.",
            analogy = "Лифт ждёт пару секунд после последнего вошедшего и только потом закрывает двери.",
            code = """
                queries
                    .debounce(300)
                    .filter { it.length >= 2 }
                    .collect { search(it) }
            """.trimIndent(),
            lessons = listOf(
                lesson(12, "debounce и sample на потоке \"нажатий\""),
                lesson(18, "Поиск: сколько запросов уходит при быстром наборе"),
            ),
        ),
        TheoryCard(
            id = "flatmapconcat-flatmapmerge",
            title = "flatMapConcat / flatMapMerge",
            subtitle = "Flow из каждого значения",
            definition = "Когда на каждое значение нужен свой Flow (запрос, загрузка), есть три стратегии:\n" +
                "• Concat — по очереди, следующий ждёт предыдущий;\n" +
                "• Merge — все параллельно, результаты вперемешку;\n" +
                "• Latest — новый отменяет старый (следующая карточка).",
            analogy = "Очередь к одной кассе, все кассы сразу или \"следующий — без очереди\".",
            code = """
                ids.flatMapConcat { load(it) } // 1 2 3
                ids.flatMapMerge { load(it) }  // 2 1 3
            """.trimIndent(),
            lessons = listOf(
                lesson(13, "flatMapConcat, flatMapMerge и flatMapLatest на одном примере"),
            ),
        ),
        TheoryCard(
            id = "flatmaplatest",
            title = "flatMapLatest",
            subtitle = "переключиться на последний",
            definition = "Для каждого значения запускает новый Flow, а предыдущий отменяет.\n" +
                "Поиск: пришёл новый запрос — ответ на старый больше не нужен.",
            analogy = "Переключил канал ТВ — старый канал перестал показываться.",
            code = """
                queries
                    .debounce(300)
                    .flatMapLatest { repo.search(it) }
                    .collect { show(it) }
            """.trimIndent(),
            lessons = listOf(
                lesson(13, "flatMapConcat, flatMapMerge и flatMapLatest на одном примере"),
                lesson(18, "Отмена устаревшего запроса видна на таймлайне"),
            ),
        ),
        TheoryCard(
            id = "combine",
            title = "combine",
            subtitle = "объединить последние значения",
            definition = "Объединяет несколько Flow: когда меняется любой, берёт последние значения всех " +
                "и пересчитывает результат.\n" +
                "Так собирают состояние экрана из нескольких источников.",
            analogy = "Итог в чеке: изменилось число товаров или скидка — сумма пересчитывается.",
            code = """
                combine(cart, promo) { items, off ->
                    items.sumOf { it.price } - off
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(13, "combine и zip: в чём разница"),
                lesson(18, "UiState экрана поиска собирается через combine"),
            ),
        ),
        TheoryCard(
            id = "zip",
            title = "zip",
            subtitle = "собрать пары",
            definition = "Берёт по одному значению из каждого Flow и склеивает их в пару: первое с первым, " +
                "второе со вторым.\n" +
                "В отличие от `combine`, ждёт новое значение от обоих потоков.",
            analogy = "Танцы парами: каждый ждёт партнёра, без пары не выходит никто.",
            code = """
                names.zip(ages) { n, a -> n to a }
                // combine — пересчёт на любое
                // изменение; zip — строго пары
            """.trimIndent(),
            lessons = listOf(
                lesson(13, "combine и zip: в чём разница"),
            ),
        ),
        TheoryCard(
            id = "exception-transparency",
            title = "Exception transparency",
            subtitle = "прозрачность исключений",
            definition =
                "Правило Flow: внутри flow { } нельзя ловить и глотать ошибки, пришедшие снизу, из collect.\n" +
                    "Ошибки обрабатывают оператором catch — он ловит только то, что выше него по цепочке.",
            analogy = "Фильтр в водопроводе ловит грязь из труб до себя, а не из твоего стакана.",
            code = """
                repo.items()
                    .map { parse(it) }
                    .catch { emit(emptyList()) } // ↑ да
                    .collect { show(it) } // ↓ нет
            """.trimIndent(),
            lessons = listOf(
                lesson(14, "catch выше и ниже места ошибки"),
            ),
        ),
        TheoryCard(
            id = "retry-retrywhen",
            title = "retry / retryWhen",
            subtitle = "повтор при ошибке",
            definition = "Перезапускает Flow с начала, если он упал.\n" +
                "В условии решают, стоит ли повторять: по типу ошибки и номеру попытки. Между попытками " +
                "можно сделать паузу.",
            analogy = "Перезвонить, если звонок сорвался, — но не больше трёх раз.",
            code = """
                api.updates()
                    .retry(3) { e ->
                        delay(1000)
                        e is IOException // повторять?
                    }
            """.trimIndent(),
            lessons = listOf(
                lesson(14, "retry с паузой на \"нестабильной сети\""),
            ),
        ),
        TheoryCard(
            id = "hot-flow",
            title = "Hot flow",
            subtitle = "горячий поток",
            definition = "Существует и выдаёт значения независимо от подписчиков.\n" +
                "Подписчик \"подключается к эфиру\" и видит только то, что происходит сейчас. StateFlow " +
                "и SharedFlow — горячие.",
            analogy = "Прямой эфир: включил телевизор — смотришь с текущего момента.",
            code = """
                val bus = MutableSharedFlow<String>()
                bus.emit("A") // некому слушать: пропало
                launch { bus.collect { println(it) } }
            """.trimIndent(),
            lessons = listOf(
                lesson(15, "Подписчик, пришедший поздно: горячий поток против холодного"),
            ),
        ),
        TheoryCard(
            id = "stateflow",
            title = "StateFlow",
            subtitle = "поток состояния",
            definition = "Горячий Flow с одним текущим значением value.\n" +
                "• Новый подписчик сразу получает последнее значение.\n" +
                "• Одинаковые подряд значения пропускаются.\n" +
                "Идеален для состояния экрана.",
            analogy = "Табло со счётом матча: пришёл в любой момент — сразу видишь текущий счёт.",
            code = """
                val counter = MutableStateFlow(0)
                counter.value = 1
                counter.update { it + 1 } // атомарно
                counter.collect { println(it) } // 2 …
            """.trimIndent(),
            lessons = listOf(
                lesson(15, "Новый подписчик сразу получает значение, одинаковые значения не повторяются"),
            ),
        ),
        TheoryCard(
            id = "sharedflow",
            title = "SharedFlow",
            subtitle = "общий поток событий",
            definition = "Горячий Flow для рассылки значений многим подписчикам. Настраивается:\n" +
                "• replay — сколько последних значений получит новый подписчик;\n" +
                "• размер буфера и что делать при переполнении.",
            analogy = "Telegram-канал: новый подписчик видит только несколько последних постов.",
            code = """
                val events = MutableSharedFlow<Event>(
                    replay = 0,
                    extraBufferCapacity = 16,
                )
            """.trimIndent(),
            lessons = listOf(
                lesson(15, "replay и переполнение буфера"),
            ),
        ),
        TheoryCard(
            id = "statein-sharein",
            title = "stateIn / shareIn",
            subtitle = "сделать поток общим",
            definition = "Превращают холодный Flow в горячий, общий для всех подписчиков: источник запускается " +
                "один раз.\n" +
                "SharingStarted решает, когда его запускать и останавливать.",
            analogy = "Одна антенна на весь дом вместо антенны в каждой квартире.",
            code = """
                val items = repo.items().stateIn(
                    scope = viewModelScope,
                    started = WhileSubscribed(5_000),
                    initialValue = emptyList(),
                )
            """.trimIndent(),
            lessons = listOf(
                lesson(15, "WhileSubscribed: источник останавливается, когда подписчиков нет"),
                lesson(17, "stateIn во ViewModel переживает поворот экрана"),
            ),
        ),
        TheoryCard(
            id = "callbackflow",
            title = "callbackFlow",
            subtitle = "Flow из колбэков",
            definition = "Мост от API со слушателями (локация, сенсоры, BroadcastReceiver) к Flow.\n" +
                "Блок `awaitClose { }` обязателен: в нём отписываются, когда сборщик ушёл.",
            analogy = "Переходник между старой розеткой и новой вилкой.",
            code = """
                fun locations() = callbackFlow {
                    val l = Listener { trySend(it) }
                    client.register(l)
                    awaitClose { client.unregister(l) }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(16, "Подписка и отписка слушателя видны на таймлайне"),
            ),
        ),
    ),
)

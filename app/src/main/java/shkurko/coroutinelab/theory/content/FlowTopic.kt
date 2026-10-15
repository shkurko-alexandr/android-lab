package shkurko.coroutinelab.theory.content

import shkurko.coroutinelab.theory.TheoryCard
import shkurko.coroutinelab.theory.TheoryTopic

/*
 * Порядок: что такое Flow и как он запускается (cold, операторы, flowOn) →
 * быстрый производитель и медленный потребитель (backpressure, conflation, debounce) →
 * комбинирование (flatMapLatest, combine) → ошибки (exception transparency, retry) →
 * горячие потоки (hot, StateFlow, SharedFlow, stateIn) → мост от колбэков (callbackFlow).
 */
val flowTopic = TheoryTopic(
    title = "Flow",
    subtitle = "Холодные и горячие потоки, операторы, ошибки, StateFlow",
    cards = listOf(
        TheoryCard(
            term = "Flow",
            translation = "асинхронный поток значений",
            definition = "Последовательность значений, которые приходят со временем: «suspend-функция, которая " +
                "возвращает много значений». Производитель вызывает emit, потребитель — collect.",
            analogy = "Кран с водой: значения текут одно за другим.",
            code = """
                val ticks = flow {
                    repeat(3) { emit(it); delay(1000) }
                }
                ticks.collect { println(it) } // 0 1 2
            """.trimIndent(),
            lessons = listOf(11),
        ),
        TheoryCard(
            term = "Cold flow",
            translation = "холодный поток",
            definition = "Ничего не делает, пока его не собирают. Каждый collect запускает код внутри flow { } " +
                "заново, с самого начала. Обычный flow { } — холодный.",
            analogy = "Видео по запросу: каждый зритель смотрит с начала.",
            code = """
                val f = flow { println("старт"); emit(1) }
                f.collect { }  // старт
                f.collect { }  // старт — ещё раз
            """.trimIndent(),
            lessons = listOf(11),
        ),
        TheoryCard(
            term = "Intermediate / Terminal operator",
            translation = "промежуточный / терминальный оператор",
            definition = "Промежуточные операторы (map, filter, onEach…) только описывают преобразование и " +
                "возвращают новый Flow — ничего не запускают. Терминальные (collect, first, toList…) — " +
                "suspend-функции, которые запускают поток.",
            analogy = "Рецепт и готовка: пока не встал к плите, рецепт можно дописывать.",
            code = """
                val names = users // пока ничего
                    .filter { it.active }
                    .map { it.name }
                names.toList()    // а вот тут поехали
            """.trimIndent(),
            lessons = listOf(11),
        ),
        TheoryCard(
            term = "flowOn",
            translation = "сменить контекст источника",
            definition = "Flow выполняется в контексте того, кто вызвал collect. Чтобы источник работал на другом " +
                "диспетчере, ставят flowOn — он действует только на операторы выше себя. withContext внутри " +
                "flow { } запрещён.",
            analogy = "Заказ на заводе: детали до отметки делают в другом цехе, сборку — у тебя.",
            code = """
                flow { emit(readFile()) } // на IO
                    .map { parse(it) }    // на IO
                    .flowOn(Dispatchers.IO)
                    .collect { show(it) } // на Main
            """.trimIndent(),
            lessons = listOf(11),
        ),
        TheoryCard(
            term = "Backpressure",
            translation = "противодавление",
            definition = "Что делать, если производитель быстрее потребителя. По умолчанию Flow последовательный: " +
                "emit ждёт, пока collect обработает значение. Варианты: buffer, conflate, collectLatest.",
            analogy = "Конвейер: если упаковщик не успевает, ленту притормаживают.",
            code = """
                fast.buffer(64)        // копить в очереди
                fast.conflate()        // брать последнее
                fast.collectLatest { } // бросать старое
            """.trimIndent(),
            lessons = listOf(12),
        ),
        TheoryCard(
            term = "Conflation",
            translation = "слияние, «только свежее»",
            definition = "Медленный потребитель получает только самое свежее значение, промежуточные выбрасываются. " +
                "Подходит для состояния (прогресс, координаты), но не для событий. StateFlow работает так всегда.",
            analogy = "Читать только последнюю сводку погоды, а не все за день.",
            code = """
                progress                 // 1, 2, 3 … 100
                    .conflate()
                    .collect { delay(500); show(it) }
                // покажет, например: 1, 37, 82, 100
            """.trimIndent(),
            lessons = listOf(12, 15),
        ),
        TheoryCard(
            term = "debounce",
            translation = "антидребезг",
            definition = "Пропускает значение, только если после него была пауза нужной длины. Классический " +
                "пример — поиск: запрос уходит, когда пользователь перестал печатать.",
            analogy = "Лифт ждёт пару секунд после последнего вошедшего и только потом закрывает двери.",
            code = """
                queries
                    .debounce(300)
                    .filter { it.length >= 2 }
                    .collect { search(it) }
            """.trimIndent(),
            lessons = listOf(12, 18),
        ),
        TheoryCard(
            term = "flatMapLatest",
            translation = "переключиться на последний",
            definition = "Для каждого значения запускает новый Flow, а предыдущий отменяет. Поиск: пришёл новый " +
                "запрос — ответ на старый больше не нужен.",
            analogy = "Переключил канал ТВ — старый канал перестал показываться.",
            code = """
                queries
                    .debounce(300)
                    .flatMapLatest { q -> repo.search(q) }
                    .collect { show(it) }
            """.trimIndent(),
            lessons = listOf(13, 18),
        ),
        TheoryCard(
            term = "combine",
            translation = "объединить последние значения",
            definition = "Объединяет несколько Flow: когда меняется любой, берёт последние значения всех и " +
                "пересчитывает результат. Так собирают состояние экрана из нескольких источников.",
            analogy = "Итог в чеке: изменилось число товаров или скидка — сумма пересчитывается.",
            code = """
                combine(cart, promo) { items, discount ->
                    items.sumOf { it.price } - discount
                }
            """.trimIndent(),
            lessons = listOf(13),
        ),
        TheoryCard(
            term = "Exception transparency",
            translation = "прозрачность исключений",
            definition = "Правило Flow: внутри flow { } нельзя ловить и глотать ошибки, пришедшие снизу, из collect. " +
                "Ошибки обрабатывают оператором catch, и он ловит только то, что выше него по цепочке.",
            analogy = "Фильтр в водопроводе ловит грязь из труб до себя, а не из твоего стакана.",
            code = """
                repo.items()
                    .map { parse(it) }
                    .catch { emit(emptyList()) } // ↑ ловит
                    .collect { show(it) }        // ↓ нет
            """.trimIndent(),
            lessons = listOf(14),
        ),
        TheoryCard(
            term = "retry / retryWhen",
            translation = "повтор при ошибке",
            definition = "Перезапускает Flow с начала, если он упал. В условии решают, стоит ли повторять: по типу " +
                "ошибки и номеру попытки. Можно добавить паузу между попытками.",
            analogy = "Перезвонить, если звонок сорвался, — но не больше трёх раз.",
            code = """
                api.updates()
                    .retry(3) { e ->
                        delay(1000)
                        e is IOException // повторять?
                    }
            """.trimIndent(),
            lessons = listOf(14),
        ),
        TheoryCard(
            term = "Hot flow",
            translation = "горячий поток",
            definition = "Существует и выдаёт значения независимо от подписчиков. Подписчик «подключается к эфиру» " +
                "и видит только то, что происходит сейчас. StateFlow и SharedFlow — горячие.",
            analogy = "Прямой эфир: включил телевизор — смотришь с текущего момента.",
            code = """
                val bus = MutableSharedFlow<String>()
                bus.emit("A") // никто не слушает — пропало
                launch { bus.collect { println(it) } }
            """.trimIndent(),
            lessons = listOf(15),
        ),
        TheoryCard(
            term = "StateFlow",
            translation = "поток состояния",
            definition = "Горячий Flow с одним текущим значением value. Новый подписчик сразу получает последнее " +
                "значение, одинаковые подряд значения пропускаются. Идеален для состояния экрана.",
            analogy = "Табло со счётом матча: пришёл в любой момент — сразу видишь текущий счёт.",
            code = """
                val counter = MutableStateFlow(0)
                counter.value = 1
                counter.update { it + 1 } // атомарно
                counter.collect { println(it) } // 2 …
            """.trimIndent(),
            lessons = listOf(15),
        ),
        TheoryCard(
            term = "SharedFlow",
            translation = "общий поток событий",
            definition = "Горячий Flow для рассылки значений многим подписчикам. Настраивается: сколько последних " +
                "значений повторить новым подписчикам (replay), размер буфера и что делать при переполнении.",
            analogy = "Telegram-канал: новый подписчик видит только несколько последних постов.",
            code = """
                val events = MutableSharedFlow<Event>(
                    replay = 0,
                    extraBufferCapacity = 16,
                )
            """.trimIndent(),
            lessons = listOf(15),
        ),
        TheoryCard(
            term = "stateIn / shareIn",
            translation = "сделать поток общим",
            definition = "Превращают холодный Flow в горячий, общий для всех подписчиков: источник запускается " +
                "один раз. SharingStarted решает, когда его запускать и останавливать.",
            analogy = "Одна антенна на весь дом вместо антенны в каждой квартире.",
            code = """
                val items = repo.items().stateIn(
                    scope = viewModelScope,
                    started = WhileSubscribed(5_000),
                    initialValue = emptyList(),
                )
            """.trimIndent(),
            lessons = listOf(15, 17),
        ),
        TheoryCard(
            term = "callbackFlow",
            translation = "Flow из колбэков",
            definition = "Мост от API со слушателями (локация, сенсоры, BroadcastReceiver) к Flow. Блок awaitClose { } " +
                "обязателен: в нём отписываются, когда сборщик ушёл.",
            analogy = "Переходник между старой розеткой и новой вилкой.",
            code = """
                fun locations() = callbackFlow {
                    val l = Listener { trySend(it) }
                    client.register(l)
                    awaitClose { client.unregister(l) }
                }
            """.trimIndent(),
            lessons = listOf(16),
        ),
    ),
)

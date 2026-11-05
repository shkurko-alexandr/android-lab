package shkurko.lab.coroutines.theory.content.flow

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Медленный потребитель → частые значения → Flow из каждого значения → несколько источников.
 */
val flowOperatorsTopic = TheoryTopic(
    id = "flow-operators",
    title = "Операторы",
    subtitle = "скорость, вложенные потоки, объединение",
    about = "Операторы для реальных задач: поиск по вводу, вложенные запросы, объединение источников.",
    cards = listOf(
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
            experiments = listOf(
                experimentTopic(12, "Один быстрый источник и четыре стратегии: сравни, сколько значений дошло"),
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
            experiments = listOf(
                experimentTopic(12, "conflate: какие значения пропали по дороге"),
                experimentTopic(15, "StateFlow: почему он отдаёт не каждое значение"),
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
            experiments = listOf(
                experimentTopic(12, "debounce и sample на потоке \"нажатий\""),
                experimentTopic(18, "Поиск: сколько запросов уходит при быстром наборе"),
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
            experiments = listOf(
                experimentTopic(13, "flatMapConcat, flatMapMerge и flatMapLatest на одном примере"),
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
            experiments = listOf(
                experimentTopic(13, "flatMapConcat, flatMapMerge и flatMapLatest на одном примере"),
                experimentTopic(18, "Отмена устаревшего запроса видна на таймлайне"),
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
            experiments = listOf(
                experimentTopic(13, "combine и zip: в чём разница"),
                experimentTopic(18, "UiState экрана поиска собирается через combine"),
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
            experiments = listOf(
                experimentTopic(13, "combine и zip: в чём разница"),
            ),
        ),
    ),
)

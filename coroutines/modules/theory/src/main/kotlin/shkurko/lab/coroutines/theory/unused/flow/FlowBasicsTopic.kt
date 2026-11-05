package shkurko.lab.coroutines.theory.content.flow

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Зачем Flow → что это → как запустить и где выполняется → ошибки → мост от колбэков.
 */
val flowBasicsTopic = TheoryTopic(
    id = "flow-basics",
    title = "Основы Flow",
    subtitle = "Flow, холодный поток, операторы, ошибки",
    about = "Flow — поток значений во времени: как его создать, собрать, преобразовать и поймать ошибку.",
    cards = listOf(
        TheoryCard(
            id = "why-flow",
            title = "Сила Flow",
            subtitle = "много значений так же просто, как одно",
            definition = "Многое в приложении — поток значений: ввод в поиске, изменения в базе, состояние экрана.\n" +
                "• Операторы (`map`, `debounce`, `combine`) собирают логику как конструктор.\n" +
                "• Работа идёт, только пока кто-то слушает.",
            analogy = "Письмо приходит один раз, а подписка на журнал приносит выпуск за выпуском.",
            code = """
                dao.observeOrders() // Flow<List<Order>>
                    .map { it.filter(Order::isPaid) }
                    .collect { show(it) } // каждый раз
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(11, "Первая тема по Flow: когда поток значений стартует и когда заканчивается"),
            ),
        ),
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
            experiments = listOf(
                experimentTopic(11, "Первый flow { }: когда он стартует и когда заканчивается"),
            ),
        ),
        TheoryCard(
            id = "cold-flow",
            title = "Cold Flow",
            subtitle = "холодный поток",
            definition = "Ничего не делает, пока его не собирают.\n" +
                "Каждый `collect` запускает код внутри `flow { }` заново, с самого начала. Обычный `flow { }` — " +
                "холодный.",
            analogy = "Видео по запросу: каждый зритель смотрит с начала.",
            code = """
                val f = flow { log("старт"); emit(1) }
                f.collect { }  // старт
                f.collect { }  // старт — ещё раз
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(11, "Два collect одного Flow — два независимых запуска на таймлайне"),
            ),
        ),
        TheoryCard(
            id = "intermediate-terminal-operators",
            title = "Intermediate / Terminal Operators",
            subtitle = "промежуточные / терминальные операторы",
            definition = "• Промежуточные (`map`, `filter`, `onEach`) только описывают шаги и возвращают " +
                "новый Flow — ничего не запускают.\n" +
                "• Терминальные запускают поток: `collect`, `first()`, `toList()`, `launchIn(scope)`.",
            analogy = "Рецепт и готовка: пока не встал к плите, рецепт можно дописывать.",
            code = """
                val names = users // пока ничего
                    .filter { it.active }
                    .map { it.name }
                names.toList()    // а вот тут поехали
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(11, "Цепочка операторов: какой шаг и когда выполняется"),
            ),
        ),
        TheoryCard(
            id = "flowon",
            title = "flowOn",
            subtitle = "сменить контекст источника",
            definition = "Flow выполняется в контексте того, кто вызвал `collect`.\n" +
                "Чтобы источник работал на другом диспетчере, ставят `flowOn` — он действует только на операторы " +
                "выше себя. `emit` из `withContext` внутри `flow { }` запрещён.",
            analogy = "Конвейер через два цеха: всё, что до `flowOn`, делают в цехе IO, дальше — у тебя.",
            code = """
                flow { emit(readFile()) } // на IO
                    .map { parse(it) }    // на IO
                    .flowOn(Dispatchers.IO) // граница
                    .collect { show(it) } // на Main
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(11, "Цвет полосы — поток: источник на IO, сборщик на Main"),
            ),
        ),
        TheoryCard(
            id = "exception-transparency",
            title = "Exception Transparency",
            subtitle = "прозрачность исключений",
            definition = "Правило Flow: ошибки ловят оператором `catch`, а не `try` внутри `flow { }`.\n" +
                "`catch` ловит только то, что выше него по цепочке. Ошибка в `collect` до него не дойдёт.",
            analogy = "Фильтр в водопроводе ловит грязь из труб до себя, а не из твоего стакана.",
            code = """
                repo.items()
                    .map { parse(it) }
                    .catch { emit(emptyList()) } // ↑ да
                    .collect { show(it) } // ↓ нет
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(14, "catch выше и ниже места ошибки"),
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
                    .retryWhen { e, attempt ->
                        val again = e is IOException &&
                            attempt < 3
                        if (again) delay(1000)
                        again
                    }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(14, "retry с паузой на \"нестабильной сети\""),
            ),
        ),
        TheoryCard(
            id = "callbackflow",
            title = "callbackFlow",
            subtitle = "Flow из колбэков",
            definition = "Нужен, когда у API есть слушатель (локация, сенсоры, BroadcastReceiver), а хочется Flow:\n" +
                "1. колбэк отправляет значения через `trySend`;\n" +
                "2. подписываемся на API;\n" +
                "3. в `awaitClose { }` отписываемся — он сработает, когда сборщик ушёл.",
            analogy = "Переходник между старой розеткой и новой вилкой.",
            code = """
                fun locations() = callbackFlow {
                    val l = Listener { trySend(it) }
                    client.register(l)
                    awaitClose { client.unregister(l) }
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(16, "Подписка и отписка слушателя видны на таймлайне"),
            ),
        ),
    ),
)

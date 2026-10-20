package shkurko.lab.coroutines.theory.content.problems

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Топ ошибок с Flow: бесконечный collect → StateFlow и изменяемые данные → холодность → обработка ошибок. Ошибки с контекстом (withContext внутри flow) и stateIn в функции уже показаны в «Лучших практиках».
 */
val flowMistakesTopic = TheoryTopic(
    id = "mistakes-flow",
    title = "Ошибки: Flow",
    subtitle = "бесконечный collect, StateFlow, холодность, ошибки",
    cards = listOf(
        TheoryCard(
            id = "kod-posle-collect",
            title = "Код после collect",
            subtitle = "никогда не выполнится",
            definition = "`collect` у StateFlow и SharedFlow не завершается: поток бесконечный. " +
                "Следующий `collect` в той же корутине не начнётся никогда.",
            analogy = "Ждать конца радиоэфира, чтобы включить телевизор.",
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
            lessons = listOf(
                lesson(15, "Горячий поток: collect не заканчивается"),
            ),
        ),
        TheoryCard(
            id = "izmenili-obekt-vnutri-stateflow",
            title = "Изменили объект внутри StateFlow",
            subtitle = "UI не обновляется",
            definition = "Список поменяли на месте и положили тот же объект: equals говорит \"равно\", " +
                "подписчики ничего не получат.",
            analogy = "Исправить цифру в табло ручкой: система не знает, что расписание сменилось.",
            bad = """
                _state.value.items.add(item)
                _state.value = _state.value
            """.trimIndent(),
            good = """
                _state.update {
                    it.copy(items = it.items + item)
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(15, "StateFlow пропускает одинаковые и промежуточные значения"),
            ),
        ),
        TheoryCard(
            id = "holodnyy-flow-sobran-dvazhdy",
            title = "Холодный Flow собран дважды",
            subtitle = "два запроса вместо одного",
            definition = "Каждый `collect` холодного Flow заново выполняет его блок: " +
                "два подписчика — два запроса в сеть. Один источник на всех — `shareIn` или `stateIn`.",
            analogy = "Два гостя заказали одно блюдо — повар готовит дважды.",
            bad = """
                val news = repo.news() // холодный
                launch { news.collect(::showList) }
                launch { news.collect(::showBadge) }
            """.trimIndent(),
            good = """
                val news = repo.news()
                    .shareIn(scope, WhileSubscribed())
            """.trimIndent(),
            lessons = listOf(
                lesson(15, "Холодный и горячий источник с двумя подписчиками"),
            ),
        ),
        TheoryCard(
            id = "catch-stoit-ne-tam",
            title = "catch стоит не там",
            subtitle = "ловит только то, что выше",
            definition = "`catch` перехватывает ошибки операторов выше себя. Ошибку внутри `collect` " +
                "он не увидит. Перенеси обработку в `onEach` перед `catch`.",
            analogy = "Сетка натянута над ареной, а гимнаст падает за её краем.",
            bad = """
                flow.catch { showError(it) }
                    .collect { render(it) } // ✗ тут
            """.trimIndent(),
            good = """
                flow.onEach { render(it) }
                    .catch { showError(it) }
                    .launchIn(scope)
            """.trimIndent(),
            lessons = listOf(
                lesson(14, "catch ловит только то, что выше него"),
            ),
        ),
        TheoryCard(
            id = "try-catch-vokrug-emit",
            title = "try/catch вокруг emit",
            subtitle = "нарушение прозрачности исключений",
            definition = "`try` вокруг `emit` ловит и ошибки коллектора — а Flow после этого " +
                "продолжает эмитить. Так нельзя: IllegalStateException. Используй оператор `catch`.",
            analogy = "Курьер прячет жалобу клиента и несёт следующую посылку.",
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
            lessons = listOf(
                lesson(14, "Exception transparency: почему нельзя ловить вокруг emit"),
            ),
        ),
        TheoryCard(
            id = "oshibka-zavershaet-flow",
            title = "Ошибка завершает Flow",
            subtitle = "поиск перестаёт работать",
            definition = "После ошибки Flow завершён навсегда, даже если `catch` её обработал. " +
                "Если поток должен жить дальше (поиск), ловить ошибку нужно во внутреннем Flow.",
            analogy = "Один сбой — и весь конвейер остановлен, а не одна деталь отбракована.",
            bad = """
                query.flatMapLatest { repo.search(it) }
                    .catch { emit(Empty) } // и всё
            """.trimIndent(),
            good = """
                query.flatMapLatest { q ->
                    repo.search(q).catch { emit(Empty) }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(18, "Поиск переживает ошибку сети"),
            ),
        ),
    ),
)

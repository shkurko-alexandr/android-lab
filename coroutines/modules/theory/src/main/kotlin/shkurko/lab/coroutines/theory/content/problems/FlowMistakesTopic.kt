package shkurko.lab.coroutines.theory.content.problems

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.lesson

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
            id = "mutated-object-in-stateflow",
            title = "Изменили объект внутри StateFlow",
            subtitle = "UI не обновляется",
            definition = "StateFlow сравнивает новое значение со старым через `equals`. Положили тот же объект, " +
                "изменённый на месте, — \"ничего не изменилось\", UI не обновится.",
            analogy = "Исправить цифру в табло ручкой: система не знает, что расписание сменилось.",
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
            lessons = listOf(
                lesson(15, "StateFlow пропускает одинаковые и промежуточные значения"),
            ),
        ),
        TheoryCard(
            id = "cold-flow-collected-twice",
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
                // один запрос на обоих подписчиков
            """.trimIndent(),
            lessons = listOf(
                lesson(15, "Холодный и горячий источник с двумя подписчиками"),
            ),
        ),
        TheoryCard(
            id = "catch-in-wrong-place",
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
            id = "try-catch-around-emit",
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
            id = "error-completes-flow",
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

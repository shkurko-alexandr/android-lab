package shkurko.lab.coroutines.theory.content.testing

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Flow в тестах: проверка значений по одному (Turbine) → бесконечные потоки (backgroundScope) →
 * StateFlow во ViewModel.
 */
val testingFlowTopic = TheoryTopic(
    id = "testing-flow",
    title = "Flow в тестах",
    subtitle = "Turbine, backgroundScope, StateFlow",
    about = "Как проверить поток значений: Turbine, backgroundScope и StateFlow в тестах.",
    cards = listOf(
        TheoryCard(
            id = "turbine",
            title = "Turbine",
            subtitle = "библиотека для тестов Flow",
            definition = "Проверяет значения Flow по одному через `awaitItem()`.\n" +
                "Ругается на пропущенные и лишние события и ждёт с таймаутом — тест не зависнет навсегда.",
            analogy = "Контролёр на конвейере проверяет каждую деталь по порядку.",
            code = """
                vm.state.test { // test — из Turbine
                    assertEquals(Loading, awaitItem())
                    assertEquals(Data(xs), awaitItem())
                    cancelAndIgnoreRemainingEvents()
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(20, "Тесты StateFlow во ViewModel через Turbine"),
            ),
        ),
        TheoryCard(
            id = "backgroundscope",
            title = "backgroundScope",
            subtitle = "фоновые корутины теста",
            definition = "Бесконечный `collect` (StateFlow, SharedFlow) внутри `runTest` не даст тесту закончиться.\n" +
                "`backgroundScope` — scope теста, который сам отменяется в конце: в нём и собирают такие потоки.",
            analogy = "Фоновая музыка на репетиции: выключится сама, когда репетиция закончится.",
            code = """
                runTest {
                    val seen = mutableListOf<Int>()
                    backgroundScope.launch {
                        counter.collect { seen += it }
                    }
                    counter.value = 1; runCurrent()
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(20, "backgroundScope для бесконечных потоков"),
            ),
        ),
        TheoryCard(
            id = "test-stateflow",
            title = "Тест StateFlow",
            subtitle = "stateIn и WhileSubscribed в тесте",
            definition = "`stateIn(WhileSubscribed)` запускает источник, только пока у StateFlow есть подписчик: " +
                "без `collect` value так и останется начальным.\n" +
                "В тесте сначала подпишись (Turbine или `backgroundScope`), потом меняй данные и проверяй.",
            analogy = "Табло, которое включается, только когда на него смотрят.",
            code = """
                vm.state.test {
                    assertEquals(Loading, awaitItem())
                    repo.emit(xs)
                    assertEquals(Data(xs), awaitItem())
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(20, "Тесты StateFlow во ViewModel через Turbine"),
            ),
        ),
    ),
)

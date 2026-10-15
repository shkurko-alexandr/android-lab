package shkurko.coroutinelab.theory.content

import shkurko.coroutinelab.theory.TheoryCard
import shkurko.coroutinelab.theory.TheoryTopic

/*
 * Порядок: как запустить тест (runTest) → как управлять временем → как управлять очередью корутин →
 * как подменить диспетчеры (Main, внедрение) → как проверять Flow (Turbine).
 */
val testingTopic = TheoryTopic(
    title = "Тестирование",
    subtitle = "runTest, виртуальное время, тестовые диспетчеры, Turbine",
    cards = listOf(
        TheoryCard(
            term = "runTest",
            translation = "запуск теста с корутинами",
            definition = "Запускает тест с корутинами. Все delay пропускаются мгновенно (виртуальное время), а тест " +
                "падает, если после него остались незавершённые корутины. Тесты к урокам этого проекта " +
                "написаны так.",
            analogy = "Перемотка фильма: сюжет тот же, но смотришь его за секунды.",
            code = """
                @Test fun loadsUser() = runTest {
                    val user = repo.load() // delay(5_000)
                    assertEquals("Ann", user.name)
                }
            """.trimIndent(),
            lessons = listOf(1, 20),
        ),
        TheoryCard(
            term = "Virtual time",
            translation = "виртуальное время",
            definition = "В runTest delay(10_000) выполняется мгновенно, а часы currentTime показывают 10 000. " +
                "Временем управляют вручную: advanceTimeBy, runCurrent, advanceUntilIdle.",
            analogy = "Машина времени для теста: сказал «прошло 10 секунд» — и они прошли.",
            code = """
                launch { delay(1_000); done = true }
                advanceTimeBy(999); runCurrent()
                assertFalse(done)
                advanceTimeBy(1); runCurrent()
                assertTrue(done)
            """.trimIndent(),
            lessons = listOf(2, 20),
        ),
        TheoryCard(
            term = "StandardTestDispatcher / UnconfinedTestDispatcher",
            translation = "тестовые диспетчеры",
            definition = "Standard ставит новые корутины в очередь: они выполнятся, когда тест «продвинет» время " +
                "или вызовет runCurrent. Unconfined запускает их сразу — проще, но порядок менее похож " +
                "на настоящий.",
            analogy = "Очередь по талонам и «проходите сразу, без очереди».",
            code = """
                runTest {  // Standard по умолчанию
                    launch { log("A") } // в очереди
                    log("B")
                    runCurrent()         // теперь A
                }          // порядок: B, A
            """.trimIndent(),
            lessons = listOf(4, 20),
        ),
        TheoryCard(
            term = "Dispatchers.setMain",
            translation = "подмена главного диспетчера",
            definition = "В unit-тестах нет Android main-потока, и код с viewModelScope упадёт. " +
                "Dispatchers.setMain(testDispatcher) подменяет Main на тестовый. Удобно оформить это " +
                "JUnit-правилом MainDispatcherRule.",
            analogy = "Дублёр на репетиции вместо звезды.",
            code = """
                @get:Rule val main = MainDispatcherRule()

                @Test fun refresh() = runTest {
                    vm.refresh(); advanceUntilIdle()
                }
            """.trimIndent(),
            lessons = listOf(20),
        ),
        TheoryCard(
            term = "Dispatcher injection",
            translation = "внедрение диспетчеров",
            definition = "Не пиши Dispatchers.IO прямо внутри класса — передай диспетчер через конструктор. В тесте " +
                "подставишь StandardTestDispatcher, и код будет работать в виртуальном времени.",
            analogy = "Сменная насадка: в работе — сверло, на тренировке — заглушка.",
            code = """
                class Repo(
                    private val io: CoroutineDispatcher =
                        Dispatchers.IO,
                )
                // в тесте: Repo(io = testDispatcher)
            """.trimIndent(),
            lessons = listOf(4, 20),
        ),
        TheoryCard(
            term = "Turbine",
            translation = "библиотека для тестов Flow",
            definition = "Проверяет значения Flow по одному через awaitItem(). Ругается на пропущенные и лишние " +
                "события, ждёт с таймаутом — тест не зависнет навсегда.",
            analogy = "Контролёр на конвейере проверяет каждую деталь по порядку.",
            code = """
                vm.state.test {
                    assertEquals(Loading, awaitItem())
                    assertEquals(Data(items), awaitItem())
                    cancelAndIgnoreRemainingEvents()
                }
            """.trimIndent(),
            lessons = listOf(20),
        ),
    ),
)

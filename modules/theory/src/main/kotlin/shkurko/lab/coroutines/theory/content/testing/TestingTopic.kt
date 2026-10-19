package shkurko.lab.coroutines.theory.content.testing

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Порядок: как запустить тест (runTest) → как управлять временем → как управлять очередью корутин →
 * как подменить диспетчеры (Main, внедрение) → как проверять Flow (Turbine).
 */
val testingTopic = TheoryTopic(
    id = "testing",
    title = "Тестирование",
    subtitle = "runTest, виртуальное время, тестовые диспетчеры, Turbine",
    cards = listOf(
        TheoryCard(
            title = "runTest",
            subtitle = "запуск теста с корутинами",
            definition = "Запускает тест с корутинами:\n" +
                "• все delay пропускаются мгновенно — виртуальное время;\n" +
                "• тест падает, если после него остались незавершённые корутины.",
            analogy = "Перемотка фильма: сюжет тот же, но смотришь его за секунды.",
            code = """
                @Test fun loadsUser() = runTest {
                    val user = repo.load() // delay(5_000)
                    assertEquals("Ann", user.name)
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "SuspendLessonTest — самые простые примеры runTest"),
                lesson(20, "Сводный гайд по тестированию корутин и Flow"),
            ),
        ),
        TheoryCard(
            title = "Virtual time",
            subtitle = "виртуальное время",
            definition = "В runTest delay(10_000) выполняется мгновенно, а часы currentTime показывают 10 000.\n" +
                "Временем управляют вручную: advanceTimeBy, runCurrent, advanceUntilIdle.",
            analogy = "Машина времени для теста: сказал «прошло 10 секунд» — и они прошли.",
            code = """
                launch { delay(1_000); done = true }
                advanceTimeBy(999); runCurrent()
                assertFalse(done)
                advanceTimeBy(1); runCurrent()
                assertTrue(done)
            """.trimIndent(),
            lessons = listOf(
                lesson(2, "BuildersLessonTest: «параллельно = 1 с» проверяется через currentTime"),
                lesson(20, "advanceTimeBy, runCurrent и advanceUntilIdle на примерах"),
            ),
        ),
        TheoryCard(
            title = "StandardTestDispatcher / UnconfinedTestDispatcher",
            subtitle = "тестовые диспетчеры",
            definition = "• Standard ставит корутины в очередь: они выполнятся после runCurrent или " +
                "продвижения времени.\n" +
                "• Unconfined запускает их сразу — проще, но порядок не как в жизни.",
            analogy = "Очередь по талонам и «проходите сразу, без очереди».",
            code = """
                runTest {  // Standard по умолчанию
                    launch { log("A") } // в очереди
                    log("B")
                    runCurrent()         // теперь A
                }          // порядок: B, A
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "DispatchersLessonTest: подмена на StandardTestDispatcher"),
                lesson(20, "когда какой выбирать"),
            ),
        ),
        TheoryCard(
            title = "Dispatcher injection",
            subtitle = "внедрение диспетчеров",
            definition = "Не пиши Dispatchers.IO прямо внутри класса — передай диспетчер через конструктор.\n" +
                "В тесте подставишь StandardTestDispatcher, и код будет работать в виртуальном времени.",
            analogy = "Сменная насадка: в работе — сверло, на тренировке — заглушка.",
            code = """
                class Repo(
                    private val io: CoroutineDispatcher =
                        Dispatchers.IO,
                )
                // в тесте: Repo(io = testDispatcher)
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "ReportGenerator получает диспетчеры через DispatcherProvider"),
                lesson(20, "Тест репозитория с подменённым IO"),
            ),
        ),
        TheoryCard(
            title = "Turbine",
            subtitle = "библиотека для тестов Flow",
            definition = "Проверяет значения Flow по одному через awaitItem().\n" +
                "Ругается на пропущенные и лишние события и ждёт с таймаутом — тест не зависнет навсегда.",
            analogy = "Контролёр на конвейере проверяет каждую деталь по порядку.",
            code = """
                vm.state.test {
                    assertEquals(Loading, awaitItem())
                    assertEquals(Data(items), awaitItem())
                    cancelAndIgnoreRemainingEvents()
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(20, "Тесты StateFlow во ViewModel через Turbine"),
            ),
        ),
        TheoryCard(
            title = "Один TestScheduler на тест",
            subtitle = "общие виртуальные часы",
            definition = "runTest создаёт TestScheduler — виртуальные часы. Тестовые диспетчеры должны " +
                "делить их, иначе advanceTimeBy двигает не те часы.",
            analogy = "Все участники забега сверяют часы по одному судье.",
            bad = """
                runTest {
                    Repo(StandardTestDispatcher())
                        .load() // свои часы
                }
            """.trimIndent(),
            good = """
                runTest {
                    Repo(StandardTestDispatcher(
                        testScheduler)).load()
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(20, "Тест репозитория с подменённым IO"),
            ),
        ),
        TheoryCard(
            title = "Dispatchers.setMain",
            subtitle = "Android · подмена главного диспетчера",
            definition = "В unit-тестах нет Android main-потока, и код с viewModelScope упадёт.\n" +
                "Dispatchers.setMain(testDispatcher) подменяет Main на тестовый. Удобно оформить это " +
                "расширением JUnit 5 — MainDispatcherExtension.",
            analogy = "Дублёр на репетиции вместо звезды.",
            code = """
                @JvmField @RegisterExtension
                val main = MainDispatcherExtension()

                @Test fun refresh() = runTest {
                    vm.refresh(); advanceUntilIdle()
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(20, "MainDispatcherExtension из testutil и тест ViewModel"),
            ),
        ),
    ),
)

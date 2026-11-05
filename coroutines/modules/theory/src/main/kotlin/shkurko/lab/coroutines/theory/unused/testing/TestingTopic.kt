package shkurko.lab.coroutines.theory.content.testing

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Порядок: как запустить тест (runTest) → как управлять временем → как управлять очередью корутин →
 * как подменить диспетчеры (Main, внедрение) → как проверять Flow (Turbine).
 */
val testingTopic = TheoryTopic(
    id = "testing",
    title = "Основы тестов",
    subtitle = "runTest, виртуальное время, тестовые диспетчеры",
    about = "Тесты корутин без ожиданий: runTest, виртуальное время, тестовые диспетчеры.",
    cards = listOf(
        TheoryCard(
            id = "runtest",
            title = "runTest",
            subtitle = "запуск теста с корутинами",
            definition = "Запускает тест с корутинами:\n" +
                "• все `delay` пропускаются мгновенно — виртуальное время;\n" +
                "• ждёт все корутины, запущенные внутри; зависшая — тест упадёт по таймауту.",
            analogy = "Перемотка фильма: сюжет тот же, но смотришь его за секунды.",
            code = """
                @Test fun loadsUser() = runTest {
                    val user = repo.load() // delay 5 с
                    assertEquals("Ann", user.name)
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(1, "SuspendLessonTest — самые простые примеры runTest"),
                experimentTopic(20, "Сводный гайд по тестированию корутин и Flow"),
            ),
        ),
        TheoryCard(
            id = "virtual-time",
            title = "Virtual Time",
            subtitle = "виртуальное время",
            definition = "В `runTest` `delay(10_000)` выполняется мгновенно, а часы `currentTime` показывают 10 " +
                "000.\n" +
                "Время двигают вручную: `advanceTimeBy`, `runCurrent`, `advanceUntilIdle`.",
            analogy = "Машина времени для теста: сказал \"прошло 10 секунд\" — и они прошли.",
            code = """
                launch { delay(1_000); done = true }
                advanceTimeBy(999); runCurrent()
                assertFalse(done)
                advanceTimeBy(1); runCurrent()
                assertTrue(done)
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(2, "BuildersLessonTest: \"параллельно = 1 с\" проверяется через currentTime"),
                experimentTopic(20, "advanceTimeBy, runCurrent и advanceUntilIdle на примерах"),
            ),
        ),
        TheoryCard(
            id = "standardtestdispatcher-unconfinedtestdispatcher",
            title = "StandardTestDispatcher / UnconfinedTestDispatcher",
            subtitle = "тестовые диспетчеры",
            definition = "• Standard ставит корутины в очередь: они выполнятся после `runCurrent` или " +
                "продвижения времени.\n" +
                "• Unconfined запускает их сразу — проще, но порядок не как в жизни.",
            analogy = "Очередь по талонам и \"проходите сразу, без очереди\".",
            code = """
                runTest {  // Standard по умолчанию
                    launch { log("A") } // в очереди
                    log("B")
                    runCurrent()         // теперь A
                }          // порядок: B, A
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(4, "DispatchersLessonTest: подмена на StandardTestDispatcher"),
                experimentTopic(20, "когда какой выбирать"),
            ),
        ),
        TheoryCard(
            id = "one-testscheduler-per-test",
            title = "Один TestScheduler на тест",
            subtitle = "общие виртуальные часы",
            definition = "`StandardTestDispatcher()` без аргумента заводит свои часы: `advanceTimeBy` из " +
                "`runTest` их не двигает, и задержки в коде не пройдут. Передавай `testScheduler`.",
            bad = """
                // внутри runTest
                val io = StandardTestDispatcher()
                Repo(io).load() // свои часы
            """.trimIndent(),
            good = """
                val io = StandardTestDispatcher(
                    testScheduler,
                )
                Repo(io).load()
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(20, "Тест репозитория с подменённым IO"),
            ),
        ),
        TheoryCard(
            id = "dispatchers-setmain",
            title = "Dispatchers.setMain",
            subtitle = "Android · подмена главного диспетчера",
            definition = "В unit-тестах нет Android main-потока, и код с `viewModelScope` упадёт.\n" +
                "`Dispatchers.setMain(test)` подменяет Main на тестовый, `resetMain()` возвращает. " +
                "MainDispatcherExtension делает это сам до и после каждого теста.",
            analogy = "Дублёр на репетиции вместо звезды.",
            code = """
                // до теста: Dispatchers.setMain(test)
                // после: Dispatchers.resetMain()
                @JvmField @RegisterExtension
                val main = MainDispatcherExtension()
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(20, "MainDispatcherExtension из testutil и тест ViewModel"),
            ),
        ),
    ),
)

package shkurko.lab.coroutines.theory.content.problems

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.lessonLink

/*
 * Ошибки в тестах корутин: почему тест падает или висит, хотя проверяемый код работает.
 */
val testMistakesTopic = TheoryTopic(
    id = "mistakes-tests",
    title = "Ошибки: тесты",
    subtitle = "часы теста, бесконечный сбор, Turbine",
    about = "Почему тест корутин падает или висит, хотя сам код работает.",
    cards = listOf(
        TheoryCard(
            id = "test-dispatcher-own-clock",
            title = "Диспетчер со своими часами",
            subtitle = "Detected use of different schedulers",
            definition = "Диспетчер без аргумента заводит свои часы, а у `runTest` уже есть свои. На двух часах " +
                "тест падает.\n" +
                "Диспетчер создают внутри теста и отдают ему часы теста — `testScheduler`.",
            bad = """
                val io = StandardTestDispatcher()
                @Test fun loads() = runTest {
                    Repo(io).load() // упадёт
                }
            """.trimIndent(),
            good = """
                // внутри runTest
                val io = StandardTestDispatcher(
                    testScheduler,
                )
                Repo(io).load()
            """.trimIndent(),
            experiments = listOf(
                lessonLink(44, "Диспетчер передан параметром и идёт по часам теста"),
            ),
        ),
        TheoryCard(
            id = "endless-collect-in-run-test",
            title = "Бесконечный сбор в runTest",
            subtitle = "тест висит минуту и падает",
            definition = "`runTest` ждёт все корутины, запущенные внутри. `StateFlow` не кончается, поэтому с " +
                "обычным `launch` тест через минуту упадёт по таймауту.\n" +
                "Сбор запускают в `backgroundScope`: его корутины `runTest` не ждёт и в конце отменяет " +
                "сам.",
            bad = """
                runTest {
                    launch { state.collect { log(it) } }
                    vm.load()
                } // ждёт launch и падает
            """.trimIndent(),
            good = """
                // внутри runTest
                backgroundScope.launch {
                    state.collect { log(it) }
                }
                vm.load()
            """.trimIndent(),
            experiments = listOf(
                lessonLink(45, "backgroundScope: сбор бесконечного flow"),
            ),
        ),
        TheoryCard(
            id = "turbine-unconsumed-events",
            title = "Turbine: лишнее значение",
            subtitle = "Unconsumed events found",
            definition = "В конце `test { }` Turbine смотрит, все ли значения проверены. Осталось хоть одно — тест " +
                "падает, даже если остальные проверки прошли.\n" +
                "Это не каприз: flow выдал то, чего тест не ждал. Проверь и это значение, а если оно не " +
                "важно — скажи об этом явно.",
            bad = """
                vm.state.test {
                    awaitItem() shouldBe Loading
                } // Data не проверили — упал
            """.trimIndent(),
            good = """
                vm.state.test {
                    awaitItem() shouldBe Loading
                    // остальное не важно
                    cancelAndIgnoreRemainingEvents()
                }
            """.trimIndent(),
            experiments = listOf(
                lessonLink(45, "Turbine: значения flow по одному"),
            ),
        ),
    ),
)

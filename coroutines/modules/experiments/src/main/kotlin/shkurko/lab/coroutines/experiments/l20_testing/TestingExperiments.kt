package shkurko.lab.coroutines.experiments.l20_testing

import app.cash.turbine.test
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic

// Урок 20: опыты для экрана — те же тесты, что в src/test, только с логом вместо assert. runTest блокирует поток,
// поэтому опыты запускают его на Dispatchers.IO. Код, который тестируем, — в Testing.kt.

@OptIn(ExperimentalCoroutinesApi::class)
val testingExperiments = ExperimentTopic(
    number = 20,
    title = "Тестирование корутин и Flow",
    summary = "runTest и виртуальное время: delay мгновенный, время двигаешь сам. Standard и Unconfined, " +
        "backgroundScope для бесконечных потоков, Turbine для проверки Flow.",
) {
    with(tracer) {
        val test = Dispatchers.IO + CoroutineName("тест")

        listOf(
            Experiment(
                id = "virtual-time",
                title = "Виртуальное время",
                description = "slowSum ждёт 10 с. Внутри runTest delay не ждёт: планировщик сразу двигает " +
                    "виртуальное время. В логе — виртуальное время теста и сколько он шёл на самом деле.",
                timeline = null,
            ) {
                scope.launch(test) {
                    val clock = System::currentTimeMillis
                    val start = clock()
                    runTest {
                        val sum = slowSum(2, 3)
                        logPlain("slowSum = $sum")
                        logPlain("виртуально: $currentTime мс")
                    }
                    val real = clock() - start
                    logPlain("на самом деле: $real мс")
                }
            },

            Experiment(
                id = "advance-time",
                title = "Шаги времени",
                description = "Напоминания через 1 и 2 с. advanceTimeBy(1500) — сдвинуть время: сработало " +
                    "первое. advanceUntilIdle() — до конца всех задач: второе. runCurrent() — выполнить " +
                    "готовое, не двигая время.",
                timeline = null,
            ) {
                scope.launch(test) {
                    runTest {
                        reminders {
                            logPlain("$currentTime мс: $it")
                        }
                        runCurrent()
                        logPlain("runCurrent: ещё ничего")
                        advanceTimeBy(1_500)
                        logPlain("advanceTimeBy(1500)")
                        advanceUntilIdle()
                        logPlain("advanceUntilIdle: всё")
                    }
                }
            },

            Experiment(
                id = "standard-unconfined",
                title = "Порядок запуска",
                description = "launch внутри runTest. «Standard» (по умолчанию): корутина встаёт в очередь — " +
                    "«после launch» раньше «в launch». «Unconfined»: корутина стартует сразу, до первой " +
                    "приостановки — порядок обратный. Unconfined удобен для сбора StateFlow в тесте.",
                timeline = null,
                steps = listOf(
                    ExperimentStep("Standard") {
                        scope.launch(test) {
                            runTest(StandardTestDispatcher()) {
                                launch { logPlain("в launch") }
                                logPlain("после launch")
                            }
                        }
                    },
                    ExperimentStep("Unconfined") {
                        scope.launch(test) {
                            runTest(UnconfinedTestDispatcher()) {
                                launch { logPlain("в launch") }
                                logPlain("после launch")
                            }
                        }
                    },
                ),
            ),

            Experiment(
                id = "inject-dispatcher",
                title = "Диспетчер — параметр",
                description = "ProfileRepository ходит в «сеть» на 1 с внутри withContext(io). «Dispatchers.IO»: " +
                    "delay на настоящем IO ждёт по-настоящему — тест идёт 1 с, а виртуальные часы стоят на 0. " +
                    "«Тестовый»: StandardTestDispatcher(testScheduler) — та же 1 с виртуально и мгновенно.",
                timeline = null,
                steps = listOf(
                    ExperimentStep("Dispatchers.IO") {
                        timed(scope, test) {
                            runTest {
                                ProfileRepository().load()
                                logPlain("виртуально: $currentTime мс")
                            }
                        }
                    },
                    ExperimentStep("Тестовый") {
                        timed(scope, test) {
                            runTest {
                                val io = StandardTestDispatcher(
                                    testScheduler,
                                )
                                ProfileRepository(io).load()
                                logPlain("виртуально: $currentTime мс")
                            }
                        }
                    },
                ),
            ),

            Experiment(
                id = "background-scope",
                title = "backgroundScope",
                description = "ticker() бесконечный. runTest ждёт всех своих детей — обычный launch с ним " +
                    "не закончился бы никогда. backgroundScope отменяется сам в конце теста: собираем 3,5 с " +
                    "виртуального времени — три тика — и тест закончен.",
                timeline = null,
            ) {
                scope.launch(test) {
                    runTest {
                        backgroundScope.launch {
                            ticker().collect {
                                logPlain("тик $it")
                            }
                        }
                        advanceTimeBy(3_500)
                        logPlain("конец теста — тикер отменён")
                    }
                }
            },

            Experiment(
                id = "turbine",
                title = "Turbine",
                description = "Counter — StateFlow, как ViewModel. test { } из Turbine подписывается на поток: " +
                    "awaitItem() ждёт следующее значение. Сначала 0, после increment() — 1. Лишнее значение " +
                    "или его нехватка — тест падает.",
                timeline = null,
            ) {
                scope.launch(test) {
                    runTest {
                        val counter = Counter()
                        counter.count.test {
                            logPlain("awaitItem: ${awaitItem()}")
                            counter.increment()
                            logPlain("awaitItem: ${awaitItem()}")
                            cancelAndIgnoreRemainingEvents()
                        }
                    }
                }
            },
        )
    }
}

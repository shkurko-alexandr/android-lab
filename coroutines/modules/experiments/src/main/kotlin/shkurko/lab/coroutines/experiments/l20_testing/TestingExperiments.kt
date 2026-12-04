package shkurko.lab.coroutines.experiments.l20_testing

import app.cash.turbine.test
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
import shkurko.lab.coroutines.core.engine.trace.name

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
        val test = Dispatchers.IO + name("тест")

        listOf(
            Experiment(
                id = "virtual-time",
                title = "Виртуальное время",
                description = "Проверим, сколько на самом деле идёт тест, который ждёт 10s. `slowSum` складывает " +
                    "числа после delay(10_000), тест вызывает её внутри runTest. В логе — время на часах теста " +
                    "и сколько тест шёл на самом деле.\n" +
                    "Предскажи: что покажут часы теста и сколько пройдёт на самом деле?",
                timeline = null,
            ) {
                scope.launchTimed(test) {
                    runTest {
                        val sum = slowSum(2, 3)
                        logPlain("slowSum = $sum")
                        logPlain("виртуально: ${currentTime}ms")
                    }
                }
            },

            Experiment(
                id = "advance-time",
                title = "Два напоминания",
                description = "Проверим, что выполняет каждая команда времени. Код ставит два напоминания: " +
                    "через 1s и через 2s. Тест по очереди зовёт runCurrent(), advanceTimeBy(1_500) и " +
                    "advanceUntilIdle().\n" +
                    "Предскажи: после какой команды сработает каждое напоминание?",
                timeline = null,
            ) {
                scope.launch(test) {
                    runTest {
                        reminders {
                            logPlain("${currentTime}ms: $it")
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
                description = "Сравним, когда стартует корутина на каждом тестовом диспетчере. Тест запускает " +
                    "`launch` и сразу пишет строку после него.\n" +
                    "Предскажи: какая строка будет первой в каждом шаге?",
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
                title = "Тест репозитория",
                description = "Сравним, сколько идёт тест репозитория с настоящим IO и с тестовым диспетчером. " +
                    "`ProfileRepository` грузит профиль внутри withContext(io), «сеть» — delay на 1s. В логе — " +
                    "время на часах теста и сколько тест шёл на самом деле.\n" +
                    "Предскажи: что покажут часы теста в каждом шаге?",
                timeline = null,
                steps = listOf(
                    ExperimentStep("Dispatchers.IO") {
                        scope.launchTimed(test) {
                            runTest {
                                ProfileRepository().load()
                                logPlain("виртуально: ${currentTime}ms")
                            }
                        }
                    },
                    ExperimentStep("Тестовый") {
                        scope.launchTimed(test) {
                            runTest {
                                val io = StandardTestDispatcher(
                                    testScheduler,
                                )
                                ProfileRepository(io).load()
                                logPlain("виртуально: ${currentTime}ms")
                            }
                        }
                    },
                ),
            ),

            Experiment(
                id = "background-scope",
                title = "Бесконечный тикер",
                description = "Проверим, закончится ли тест, который собирает бесконечный flow. `ticker` выдаёт " +
                    "число раз в секунду и сам не кончается. Тест собирает его в backgroundScope и двигает часы " +
                    "на 3.5s.\n" +
                    "Предскажи: сколько тиков попадёт в лог и чем закончится тест?",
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
                        logPlain("конец теста: тикер отменят")
                    }
                }
            },

            Experiment(
                id = "turbine",
                title = "Счётчик по шагам",
                description = "Проверим, какие значения StateFlow Turbine отдаёт по шагам. `Counter` хранит число в " +
                    "StateFlow, как ViewModel хранит состояние. Тест ждёт значение, вызывает increment() и ждёт " +
                    "снова; cancelAndIgnoreRemainingEvents() в конце — остальное проверять не нужно.\n" +
                    "Предскажи: что вернёт каждый awaitItem()?",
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

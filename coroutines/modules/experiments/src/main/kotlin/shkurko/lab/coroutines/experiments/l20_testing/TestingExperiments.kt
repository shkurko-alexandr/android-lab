package shkurko.lab.coroutines.experiments.l20_testing

import app.cash.turbine.test
import kotlin.time.measureTime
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

// Урок 20: опыты для экрана — те же тесты, что в src/test, только с логом вместо проверок. Код опыта — тело теста:
// runTest прямо на main. В виртуальном времени он идёт миллисекунды, экран этого не замечает; дольше держит main
// только шаг с настоящим IO (секунда). Код, который тестируем, — в Testing.kt.

/** Колонка времени в логе — настоящие часы, а в строках опытов — часы теста. */
private const val REAL_TIME_LABEL = "слева — реальное время, мс"

@OptIn(ExperimentalCoroutinesApi::class)
val testingExperiments = ExperimentTopic(
    number = 20,
    title = "Тестирование корутин и Flow",
    summary = "runTest и виртуальное время: delay мгновенный, время двигаешь сам. Standard и Unconfined, " +
        "backgroundScope для бесконечных потоков, Turbine для проверки Flow.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "virtual-time",
                title = "Виртуальное время",
                description = "Проверим, сколько на самом деле идёт тест, который ждёт 10s. `slowSum` складывает " +
                    "числа после delay(10_000). Тест меряет её вызов настоящими часами (`measureTime`) и " +
                    "печатает часы теста.\n" +
                    "Предскажи: что покажут часы теста и сколько пройдёт на самом деле?",
                timeline = null,
                logTimeLabel = REAL_TIME_LABEL,
            ) {
                runTest {
                    val real = measureTime {
                        slowSum(2, 3)
                    }.inWholeMilliseconds
                    logPlain("часы теста: ${currentTime}ms")
                    logPlain("на самом деле: ${real}ms")
                }
            },

            Experiment(
                id = "advance-time",
                title = "Два напоминания",
                description = "Проверим, когда в runTest стартуют корутины и что выполняет каждая команда. " +
                    "`reminders` запускает два напоминания, через 1s и 2s; стартуя, каждое пишет «ждёт».\n" +
                    "Предскажи: после какой команды корутины стартуют и когда сработает каждое напоминание?",
                timeline = null,
                logTimeLabel = REAL_TIME_LABEL,
            ) {
                runTest {
                    reminders {
                        logPlain("${currentTime}ms: $it")
                    }
                    logPlain("после reminders")
                    runCurrent()
                    logPlain("после runCurrent")
                    advanceTimeBy(1_500)
                    logPlain("после advanceTimeBy")
                    advanceUntilIdle()
                    logPlain("после advanceUntilIdle")
                }
            },

            Experiment(
                id = "standard-unconfined",
                title = "Порядок запуска",
                description = "Сравним, когда стартует корутина на каждом тестовом диспетчере. Тест запускает " +
                    "`launch` и сразу пишет строку после него: сначала на Standard, который runTest берёт сам, " +
                    "потом на Unconfined.\n" +
                    "Предскажи: какая строка будет первой в каждом шаге?",
                timeline = null,
                logTimeLabel = REAL_TIME_LABEL,
                steps = listOf(
                    ExperimentStep("Standard") {
                        runTest {
                            launch { logPlain("в launch") }
                            logPlain("после launch")
                        }
                    },
                    ExperimentStep("Unconfined") {
                        runTest {
                            launch(
                                UnconfinedTestDispatcher(
                                    testScheduler,
                                ),
                            ) { logPlain("в launch") }
                            logPlain("после launch")
                        }
                    },
                ),
            ),

            Experiment(
                id = "inject-dispatcher",
                title = "Тест репозитория",
                description = "Сравним, сколько идёт тест репозитория с настоящим IO и с тестовым диспетчером. " +
                    "`ProfileRepository` грузит профиль внутри withContext(dispatcher), «сеть» — delay на 1s. Тест " +
                    "меряет загрузку настоящими часами и печатает часы теста.\n" +
                    "Предскажи: что покажут часы теста в каждом шаге?",
                timeline = null,
                logTimeLabel = REAL_TIME_LABEL,
                steps = listOf(
                    ExperimentStep("Dispatchers.IO") {
                        runTest {
                            val real = measureTime {
                                ProfileRepository().load()
                            }.inWholeMilliseconds
                            logPlain("часы теста: ${currentTime}ms")
                            logPlain("на самом деле: ${real}ms")
                        }
                    },
                    ExperimentStep("Тестовый") {
                        runTest {
                            val dispatcher = StandardTestDispatcher(
                                testScheduler,
                            )
                            val real = measureTime {
                                ProfileRepository(dispatcher).load()
                            }.inWholeMilliseconds
                            logPlain("часы теста: ${currentTime}ms")
                            logPlain("на самом деле: ${real}ms")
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
                logTimeLabel = REAL_TIME_LABEL,
            ) {
                runTest {
                    backgroundScope.launch {
                        ticker().collect {
                            logPlain("${currentTime}ms: тик $it")
                        }
                    }
                    advanceTimeBy(3_500)
                    logPlain("конец теста: тикер отменят")
                }
            },

            Experiment(
                id = "turbine",
                title = "Счётчик по шагам",
                description = "Проверим, какие значения StateFlow Turbine отдаёт по шагам. `Counter` хранит число в " +
                    "StateFlow, как ViewModel — состояние. Тест ждёт значение, вызывает increment() и ждёт " +
                    "снова. cancelAndIgnoreRemainingEvents() — отписаться, не проверяя остаток.\n" +
                    "Предскажи: что вернёт каждый awaitItem()?",
                timeline = null,
                logTimeLabel = REAL_TIME_LABEL,
            ) {
                runTest {
                    val counter = Counter()
                    counter.count.test {
                        logPlain("awaitItem: ${awaitItem()}")
                        counter.increment()
                        logPlain("awaitItem: ${awaitItem()}")
                        cancelAndIgnoreRemainingEvents()
                    }
                }
            },
        )
    }
}

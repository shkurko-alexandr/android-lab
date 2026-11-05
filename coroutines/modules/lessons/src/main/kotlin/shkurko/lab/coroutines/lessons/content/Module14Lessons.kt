package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 14 — тесты корутин и Flow: виртуальное время, диспетчеры, проверка потоков. */
internal val testingModule: LessonModule by lazy {
    LessonModule(
        number = 14,
        title = "Тестирование",
        subtitle = "runTest, диспетчеры в тестах, Turbine",
        lessons = listOf(runTestLesson, testDispatchersLesson, turbineLesson),
    )
}

/*
 * Ситуация «тест идёт 10 секунд» → runTest и виртуальное время → опыт → шаги времени → опыт → проверь себя.
 */
private val runTestLesson = Lesson(
    number = 45,
    id = "run-test",
    title = "runTest и виртуальное время",
    question = "Как тестировать код с delay и таймаутами быстро и без случайных падений?",
    goal = "писать тесты корутин на runTest и двигать виртуальное время самому.",
    introduces = listOf(Concepts.runTest),
    steps = listOf(
        Own(
            TheoryCard(
                id = "ten-second-test-situation",
                title = "Тест на 10 секунд",
                subtitle = "ситуация",
                definition = "Функция повторяет запрос через 5 с. Тест на `runBlocking` честно ждёт: 10 секунд " +
                    "на один тест, сотня таких — полчаса.\n" +
                    "А тест \"напоминание сработает через час\" так вообще не написать.",
                analogy = "Проверять будильник, дожидаясь утра.",
            ),
        ),
        Own(
            TheoryCard(
                id = "run-test-first-look",
                title = "runTest",
                subtitle = "виртуальное время",
                definition = "`runTest { … }` — тест в виртуальном времени: `delay(10_000)` не ждёт, а сразу " +
                    "двигает часы теста. `currentTime` — сколько виртуального времени прошло.\n" +
                    "`runTest` ждёт все корутины, запущенные внутри, и падает, если какая-то упала.\n" +
                    "`runBlockingTest` и `TestCoroutineDispatcher` устарели ещё с 1.6 — в новом коде только `runTest`.",
                analogy = "Перевести стрелки будильника, а не ждать до утра.",
                code = """
                    @Test
                    fun retryWaitsFiveSeconds() = runTest {
                        assertEquals(Data, loadWithRetry())
                        assertEquals(10_000, currentTime)
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(20, "virtual-time"),
        Own(
            TheoryCard(
                id = "advance-time",
                title = "Шаги времени",
                subtitle = "время двигаешь сам",
                definition = "• `runCurrent()` — выполнить то, что готово сейчас, не двигая часы;\n" +
                    "• `advanceTimeBy(1500)` — сдвинуть часы на 1,5 с и выполнить то, что подошло;\n" +
                    "• `advanceUntilIdle()` — до конца всех задач.\n" +
                    "Так проверяют промежуточное: \"через секунду — спиннер, через три — данные\".",
                analogy = "Перемотка фильма: можно на кадр, на минуту или до титров.",
            ),
        ),
        Experiment(20, "advance-time"),
        Own(
            TheoryCard(
                id = "virtual-time-check",
                title = "Сколько на часах",
                subtitle = "проверь себя",
                question = "Что покажет `currentTime` и сколько тест идёт на самом деле?",
                code = """
                    runTest {
                        launch { delay(1_000) }
                        launch { delay(3_000) }
                        advanceTimeBy(2_000)
                        println(currentTime)
                    }
                """.trimIndent(),
                definition = "`2000`: часы сдвинули ровно на 2 с, первая корутина уже закончилась, вторая ещё ждёт. " +
                    "После блока `runTest` дождётся второй — виртуально до 3000.\n" +
                    "На самом деле тест идёт миллисекунды.",
                analogy = "Перемотал на середину — и смотришь, что там.",
            ),
        ),
    ),
)

/*
 * Ситуация «delay на IO ждёт по-настоящему, Main нет в тесте» → тестовые диспетчеры → опыт: Standard и Unconfined →
 * диспетчер — параметр → опыт: IO против тестового → проверь себя.
 */
private val testDispatchersLesson = Lesson(
    number = 46,
    id = "test-dispatchers",
    title = "Диспетчеры в тестах",
    question = "Как заставить код с Dispatchers.IO и Dispatchers.Main жить в виртуальном времени теста?",
    goal = "передать тестовый диспетчер в класс и подменить Main в unit-тесте.",
    introduces = listOf(Concepts.testDispatchers),
    steps = listOf(
        Own(
            TheoryCard(
                id = "real-io-in-test-situation",
                title = "IO в тесте",
                subtitle = "ситуация",
                definition = "Репозиторий уходит в фон через `withContext(Dispatchers.IO)`. В `runTest` его " +
                    "`delay` вдруг ждёт по-настоящему: настоящий IO о часах теста не знает.\n" +
                    "А тест ViewModel падает с \"Module with the Main dispatcher is missing\": в unit-тесте нет " +
                    "главного потока Android.",
                analogy = "Перевёл стрелки своих часов, а у соседа — свои.",
            ),
        ),
        Own(
            TheoryCard(
                id = "test-dispatchers-first-look",
                title = "Test Dispatchers",
                subtitle = "диспетчеры на часах теста",
                definition = "• `StandardTestDispatcher` (по умолчанию в `runTest`) — новая корутина встаёт в " +
                    "очередь, порядок предсказуем.\n" +
                    "• `UnconfinedTestDispatcher` — корутина стартует сразу, до первой паузы: удобно собирать " +
                    "`StateFlow` в фоне теста.\n" +
                    "Оба работают на одном планировщике с `runTest` — на его часах.",
                analogy = "Все часы в комнате от одной кнопки перевода.",
            ),
        ),
        Experiment(20, "standard-unconfined"),
        Own(
            TheoryCard(
                id = "dispatcher-as-parameter",
                title = "Диспетчер — параметр",
                subtitle = "и Main в тесте",
                definition = "Класс принимает диспетчер: `class Repo(io: CoroutineDispatcher = " +
                    "Dispatchers.IO)`. Тест передаёт `StandardTestDispatcher(testScheduler)` — и IO тоже на " +
                    "часах теста.\n" +
                    "`Dispatchers.setMain(dispatcher)` подменяет Main на время теста, `resetMain()` — вернуть: " +
                    "тогда `viewModelScope` работает в unit-тесте.",
                analogy = "Розетка в стене, а не провод, припаянный к прибору: в тесте втыкаешь своё.",
                code = """
                    @BeforeEach
                    fun setUp() {
                        Dispatchers.setMain(
                            StandardTestDispatcher(),
                        )
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(20, "inject-dispatcher"),
        Own(
            TheoryCard(
                id = "test-dispatcher-check",
                title = "Почему тест долгий",
                subtitle = "проверь себя",
                question = "Тест идёт 3 секунды, хотя он на `runTest`. Почему и как исправить?",
                code = """
                    class Repo {
                        suspend fun load() =
                            withContext(Dispatchers.IO) {
                                delay(3_000)
                                api.get()
                            }
                    }
                """.trimIndent(),
                definition = "`Dispatchers.IO` зашит в класс: `delay` идёт на настоящем IO, мимо часов теста.\n" +
                    "Передать диспетчер параметром — `class Repo(io: CoroutineDispatcher = Dispatchers.IO)` — " +
                    "и в тесте дать `StandardTestDispatcher(testScheduler)`.",
                analogy = "Сосед живёт по своим часам, пока не дашь ему свои.",
            ),
        ),
    ),
)

/*
 * Ситуация «проверить, что ViewModel выдала 0, потом 1» → Turbine → опыт → backgroundScope для бесконечных потоков →
 * опыт → проверь себя.
 */
private val turbineLesson = Lesson(
    number = 47,
    id = "turbine",
    title = "Turbine",
    question = "Как проверить, какие значения и в каком порядке выдал Flow?",
    goal = "проверить поток по шагам через Turbine и собирать бесконечный поток в backgroundScope.",
    introduces = listOf(Concepts.turbine),
    steps = listOf(
        Own(
            TheoryCard(
                id = "check-flow-values-situation",
                title = "Что выдал поток",
                subtitle = "ситуация",
                definition = "Надо проверить, что ViewModel показала спиннер, потом данные — и ничего лишнего.\n" +
                    "`toList()` на `StateFlow` не вернётся никогда: горячий поток не кончается. А `first()` " +
                    "видит только первое значение.",
                analogy = "Проверить, как прошёл парад, по одной фотографии.",
            ),
        ),
        Own(
            TheoryCard(
                id = "turbine-first-look",
                title = "Turbine",
                subtitle = "проверка Flow по шагам",
                definition = "Turbine — библиотека для тестов: `flow.test { … }` подписывается на поток.\n" +
                    "`awaitItem()` ждёт следующее значение, `awaitComplete()` — конец, `awaitError()` — ошибку.\n" +
                    "Лишнее непроверенное значение или его нехватка — тест падает: поток проверен целиком.",
                analogy = "Принимать парад по одному: каждая колонна — отметка в списке.",
                code = """
                    vm.state.test {
                        assertEquals(Loading, awaitItem())
                        vm.load()
                        assertEquals(Data, awaitItem())
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(20, "turbine"),
        Own(
            TheoryCard(
                id = "background-scope",
                title = "backgroundScope",
                subtitle = "для бесконечных корутин",
                definition = "`runTest` ждёт все свои корутины. Бесконечный сбор потока в обычном `launch` не даст " +
                    "тесту закончиться.\n" +
                    "`backgroundScope.launch { … }` — корутина, которую `runTest` отменит сам в конце: так " +
                    "собирают горячий поток в фоне теста.",
                analogy = "Фоновая музыка на экзамене: выключат вместе со светом, ждать её конца не нужно.",
            ),
        ),
        Experiment(20, "background-scope"),
        Own(
            TheoryCard(
                id = "turbine-check",
                title = "Почему упал",
                subtitle = "проверь себя",
                question = "`increment()` вызывается дважды. Почему тест падает?",
                code = """
                    counter.count.test {
                        assertEquals(0, awaitItem())
                        counter.increment()
                        counter.increment()
                        assertEquals(1, awaitItem())
                    }
                """.trimIndent(),
                definition = "`awaitItem()` вернёт `2`, а не `1`: два `increment()` подряд без паузы, и " +
                    "`StateFlow` отдаёт коллектору последнее (урок 35) — `1` он не увидит.\n" +
                    "Проверять состояние после каждого шага: `increment()`, `awaitItem()`, снова `increment()`.",
                analogy = "Две колонны прошли, пока ты моргнул: на фото — только вторая.",
            ),
        ),
    ),
)

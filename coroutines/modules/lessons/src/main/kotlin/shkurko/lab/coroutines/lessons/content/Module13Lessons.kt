package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 13 — тесты корутин и Flow: виртуальное время, диспетчеры, проверка потоков. */
internal val testingModule: LessonModule by lazy {
    LessonModule(
        number = 13,
        title = "Тестирование",
        subtitle = "runTest, диспетчеры в тестах, Turbine",
        lessons = listOf(runTestLesson, testDispatchersLesson, turbineLesson),
    )
}

/*
 * Ситуация «тест идёт 5 секунд» → runTest и виртуальное время → опыт → шаги времени → опыт → проверь себя.
 */
private val runTestLesson = Lesson(
    number = 44,
    id = "run-test",
    title = "runTest и виртуальное время",
    question = "Как тестировать код с delay и таймаутами быстро и без случайных падений?",
    goal = "писать тесты корутин на runTest и двигать виртуальное время самому.",
    introduces = listOf(Concepts.runTest),
    steps = listOf(
        Own(
            TheoryCard(
                id = "ten-second-test-situation",
                title = "Тест на 5 секунд",
                subtitle = "ситуация",
                definition = "Приложение заметок при ошибке синхронизации повторяет запрос через 5s. Тест проверяет, " +
                    "что после ошибки уходит второй запрос. На `runBlocking` тест честно ждёт эти 5s. Сотня таких " +
                    "тестов — восемь минут на прогон, и их перестают запускать.\n" +
                    "А напоминание «через час» так не проверить вовсе: не ждать же час.",
                code = """
                    @Test
                    fun retriesAfterError() = runBlocking {
                        sync.start() // ошибка, 5s, повтор
                        assertEquals(2, api.calls)
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "run-test-first-look",
                title = "runTest { }",
                subtitle = "виртуальное время",
                definition = "Чтобы тест не ждал, `runTest` идёт в виртуальном времени. У теста свои часы: " +
                    "когда все корутины теста ждут, `runTest` сразу переводит часы к ближайшему `delay`. " +
                    "Порядок событий тот же, что в жизни, а прогон длится миллисекунды. `currentTime` " +
                    "показывает, сколько виртуального времени прошло.\n" +
                    "`runTest` дожидается всех корутин, запущенных внутри, и падает, если одна из них упала. " +
                    "`runBlockingTest` из старых примеров устарел — в новом коде только `runTest`.",
                analogy = "Перевести стрелки будильника, а не ждать до утра.",
                code = """
                    @Test
                    fun retriesAfterError() = runTest {
                        sync.start()
                        assertEquals(2, api.calls)
                        assertEquals(5_000, currentTime)
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(20, "virtual-time"),
        Own(
            TheoryCard(
                id = "advance-time",
                title = "advanceTimeBy(ms)",
                subtitle = "время двигаешь сам",
                definition = "Часто проверяют не только итог, но и середину: «через секунду — спиннер, через три — " +
                    "данные». Для этого часы теста двигают вручную:\n" +
                    "• `runCurrent()` — выполнить то, что готово сейчас, не двигая часы;\n" +
                    "• `advanceTimeBy(1_500)` — сдвинуть часы на 1.5s и выполнить всё, что подошло;\n" +
                    "• `advanceUntilIdle()` — двигать часы, пока не кончатся все задачи.",
                analogy = "Перемотка фильма: можно на кадр, на минуту или до титров.",
            ),
        ),
        Experiment(20, "advance-time"),
        Own(
            TheoryCard(
                id = "virtual-time-check",
                title = "Сколько на часах",
                subtitle = "проверь себя",
                question = "Что покажет `currentTime`?",
                code = """
                    runTest {
                        launch { delay(1_000) }
                        launch { delay(3_000) }
                        advanceTimeBy(2_000)
                        println(currentTime)
                    }
                """.trimIndent(),
                definition = "`2000`: часы сдвинули ровно на 2s. Первая корутина уже закончилась, вторая ещё ждёт. " +
                    "После блока `runTest` дождётся второй — виртуально до 3000.\n" +
                    "На самом деле тест идёт миллисекунды.",
            ),
        ),
    ),
)

/*
 * Ситуация «delay на IO ждёт по-настоящему, Main нет в тесте» → тестовые диспетчеры → опыт: Standard и Unconfined →
 * диспетчер — параметр → опыт: IO против тестового → проверь себя.
 */
private val testDispatchersLesson = Lesson(
    number = 45,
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
                definition = "Тест репозитория профиля написан на `runTest`, но идёт целую секунду. Внутри " +
                    "репозиторий уходит в фон на `Dispatchers.IO`. Настоящий IO о часах теста не знает, поэтому " +
                    "его `delay` ждёт по-настоящему.\n" +
                    "Тест ViewModel того же экрана вообще падает: «Module with the Main dispatcher had failed to " +
                    "initialize». " +
                    "`viewModelScope` работает на Main, а в unit-тесте главного потока Android нет.",
                analogy = "Перевёл стрелки своих часов, а у соседа — свои.",
            ),
        ),
        Own(
            TheoryCard(
                id = "test-dispatchers-first-look",
                title = "Тестовые диспетчеры",
                subtitle = "диспетчеры на часах теста",
                definition = "Чтобы код жил в виртуальном времени, его корутины должны идти на тестовом " +
                    "диспетчере. Он работает на планировщике `runTest` — его часах и очереди задач, поэтому в " +
                    "тесте его создают с `testScheduler`. Тестовых " +
                    "диспетчеров два, и разница в том, когда стартует новая корутина:\n" +
                    "• Standard — встаёт в очередь и стартует, когда тест отдаст поток. Его `runTest` берёт по " +
                    "умолчанию: порядок предсказуем.\n" +
                    "• Unconfined — стартует сразу и идёт до первой паузы. Так удобно собирать `StateFlow` в " +
                    "фоне теста: коллектор подписан уже на следующей строке.",
                code = """
                    // очередь, по умолчанию в runTest
                    StandardTestDispatcher(testScheduler)
                    // сразу, до первой паузы
                    UnconfinedTestDispatcher(testScheduler)
                """.trimIndent(),
            ),
        ),
        Experiment(20, "standard-unconfined"),
        Own(
            TheoryCard(
                id = "dispatcher-as-parameter",
                title = "Диспетчер — параметр",
                subtitle = "и Main в тесте",
                definition = "Если IO зашит в класс, тест его не заменит. Поэтому диспетчер передают в класс " +
                    "параметром: в приложении по умолчанию идёт IO, а тест передаёт тестовый диспетчер на " +
                    "планировщике `runTest` — `testScheduler`. Тогда `delay` в репозитории идёт по часам теста.\n" +
                    "Main параметром не передать: `viewModelScope` берёт его сам. Поэтому Main подменяют на " +
                    "время теста через `setMain` и возвращают через `resetMain`.",
                analogy = "Розетка в стене, а не провод, припаянный к прибору: в тесте втыкаешь своё.",
                code = """
                    // в тесте
                    val dispatcher = StandardTestDispatcher(
                        testScheduler,
                    )
                    val repo = Repo(dispatcher)
                    Dispatchers.setMain(dispatcher)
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
                definition = "`Dispatchers.IO` зашит в класс, поэтому `delay` идёт на настоящем IO, мимо часов " +
                    "теста.\n" +
                    "Исправить — передать диспетчер параметром: в приложении по умолчанию IO, а в тесте — " +
                    "тестовый диспетчер на `testScheduler`.",
            ),
        ),
    ),
)

/*
 * Ситуация «проверить, что ViewModel выдала спиннер, потом данные» → Turbine → опыт → backgroundScope для бесконечных
 * потоков → опыт → проверь себя.
 */
private val turbineLesson = Lesson(
    number = 46,
    id = "turbine",
    title = "Turbine",
    question = "Как проверить, какие значения и в каком порядке выдал flow?",
    goal = "проверить flow по шагам через Turbine и собирать бесконечный flow в backgroundScope.",
    introduces = listOf(Concepts.turbine),
    steps = listOf(
        Own(
            TheoryCard(
                id = "check-flow-values-situation",
                title = "Что выдал flow",
                subtitle = "ситуация",
                definition = "Экран профиля: ViewModel отдаёт `StateFlow` состояния. Тест должен проверить, что " +
                    "сначала был спиннер, потом данные — и ничего лишнего.\n" +
                    "`toList()` на `StateFlow` не вернётся никогда, потому что `StateFlow` не кончается. А " +
                    "`first()` видит только первое значение — спиннер.",
                analogy = "Проверить, как прошёл парад, по одной фотографии.",
            ),
        ),
        Own(
            TheoryCard(
                id = "turbine-first-look",
                title = "Turbine",
                subtitle = "проверка flow по шагам",
                definition = "Turbine — библиотека для тестов flow. Её `test { }` подписывается на flow, и " +
                    "значения копятся в очереди. Внутри блока их забирают по одному:\n" +
                    "• `awaitItem()` — ждёт следующее значение и возвращает его;\n" +
                    "• `awaitComplete()` — ждёт конца flow, `awaitError()` — ошибки.\n" +
                    "В конце блока очередь должна быть пуста: осталось непроверенное значение — тест падает. " +
                    "Так flow проверен целиком.",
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
                definition = "`runTest` ждёт все корутины, запущенные внутри. Сбор `StateFlow` или тикера сам не " +
                    "кончается, поэтому в обычном `launch` он не даст тесту закончиться: `runTest` упадёт по " +
                    "таймауту.\n" +
                    "Для такого сбора есть `backgroundScope`. Его корутины `runTest` не ждёт, а в конце теста " +
                    "отменяет сам.",
                analogy = "Фоновая музыка на экзамене: выключат вместе со светом, ждать её конца не нужно.",
            ),
        ),
        Experiment(20, "background-scope"),
        Own(
            TheoryCard(
                id = "turbine-check",
                title = "Почему упал",
                subtitle = "проверь себя",
                question = "`increment()` вызывают дважды, а значение ждут одно. Что вернёт второй `awaitItem()` " +
                    "и почему тест падает?",
                code = """
                    counter.count.test {
                        assertEquals(0, awaitItem())
                        counter.increment()
                        counter.increment()
                        assertEquals(1, awaitItem())
                    }
                """.trimIndent(),
                definition = "`awaitItem()` вернёт `1`, и проверка пройдёт: `test { }` подписан сразу и кладёт в " +
                    "очередь каждое значение.\n" +
                    "Тест падает в конце блока: `2` осталось в очереди непроверенным. Нужен ещё один " +
                    "`awaitItem()` для `2`.",
            ),
        ),
    ),
)

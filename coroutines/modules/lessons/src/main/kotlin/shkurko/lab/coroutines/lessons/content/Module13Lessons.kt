package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Card
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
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
    number = 43,
    id = "run-test",
    title = "runTest и виртуальное время",
    question = "Как тестировать код с delay и таймаутами быстро и без случайных падений?",
    goal = "писать тесты корутин на runTest и двигать виртуальное время самому.",
    introduces = listOf(Concepts.runTest),
    steps = listOf(
        Card(
            TheoryCard(
                id = "ten-second-test-situation",
                title = "Тест на 5 секунд",
                subtitle = "ситуация",
                definition = "Приложение заметок при ошибке синхронизации повторяет запрос через 5s. Тест проверяет, " +
                    "что после ошибки ушёл второй запрос. `FakeApi` — подставной сервер: роняет первый запрос и " +
                    "считает все. `shouldBe` — проверка из библиотеки Kotest.\n" +
                    "`sync()` — suspend-функция, поэтому тесту нужна корутина. `runBlocking` её даёт, но ждёт " +
                    "по-настоящему: тест идёт 5s. Таких тестов в проекте десятки, и сборка на CI тянется минутами " +
                    "просто на ожидании.\n" +
                    "Настоящее время ещё и ненадёжно. Сервер отвечает за 0.9s при таймауте 1s — на загруженном CI " +
                    "такой тест то проходит, то падает.",
                code = """
                    @Test
                    fun retriesAfterError() = runBlocking {
                        val api = FakeApi(failFirst = true)
                        NoteSync(api).sync() // 5s, повтор
                        api.calls shouldBe 2
                    }
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "run-test-first-look",
                title = "runTest { }",
                subtitle = "виртуальное время",
                definition = "Для тестов корутин есть свой билдер — `runTest`. Он:\n" +
                    "• дожидается всех корутин, запущенных внутри теста, и падает, если одна из них упала;\n" +
                    "• идёт в виртуальном времени: `delay` не ждёт, а сразу переводит часы теста вперёд.\n" +
                    "Ошибка, пауза и повтор идут в том же порядке, что в жизни, а тест длится миллисекунды. " +
                    "`currentTime` показывает, сколько прошло по часам теста: повтор ушёл ровно через 5s.",
                analogy = "Перевести стрелки будильника, а не ждать до утра.",
                code = """
                    @Test
                    fun retriesAfterError() = runTest {
                        val api = FakeApi(failFirst = true)
                        NoteSync(api).sync() // 5s, повтор
                        api.calls shouldBe 2
                        currentTime shouldBe 5_000
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(20, "virtual-time"),
        Card(
            TheoryCard(
                id = "advance-time",
                title = "advanceTimeBy(ms)",
                subtitle = "время двигаешь сам",
                definition = "Часто проверяют не только итог, но и середину: «через секунду — спиннер, через три — " +
                    "данные». Для этого корутинами теста управляют вручную.\n" +
                    "В `runTest` `launch` не запускает корутину сразу, а ставит её в очередь. Корутины из очереди " +
                    "стартуют, когда тест отдаёт поток: ждёт сам, заканчивается или зовёт команду:\n" +
                    "• `runCurrent()` — запустить всё, что стоит в очереди, не двигая часы;\n" +
                    "• `advanceTimeBy(1_500)` — сдвинуть часы на 1.5s и выполнить то, что назначено раньше;\n" +
                    "• `advanceUntilIdle()` — двигать часы, пока задачи не кончатся.",
                analogy = "Перемотка фильма: можно на кадр, на минуту или до титров.",
            ),
        ),
        Experiment(20, "advance-time"),
        Card(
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
 * диспетчер — параметр, Main — правилом → опыт: IO против тестового → проверь себя: двое часов.
 */
private val testDispatchersLesson = Lesson(
    number = 44,
    id = "test-dispatchers",
    title = "Диспетчеры в тестах",
    question = "Как заставить код с Dispatchers.IO и Dispatchers.Main жить в виртуальном времени теста?",
    goal = "передать тестовый диспетчер в класс и подменить Main в unit-тесте.",
    introduces = listOf(Concepts.testDispatchers),
    steps = listOf(
        Card(
            TheoryCard(
                id = "real-io-in-test-situation",
                title = "IO в тесте",
                subtitle = "ситуация",
                definition = "Тест репозитория профиля написан на `runTest`, но идёт целую секунду. Внутри " +
                    "репозиторий уходит в фон на `Dispatchers.IO`. Корутина на `Dispatchers.IO` идёт по " +
                    "настоящим часам, а не по часам теста, поэтому `delay` в ней ждёт по-настоящему.\n" +
                    "Тест ViewModel того же экрана вообще падает: «Module with the Main dispatcher had failed to " +
                    "initialize». `viewModelScope` работает на Main, а в unit-тесте главного потока Android нет.",
                analogy = "Перевёл свои часы на час вперёд — а поезд всё равно уйдёт по расписанию вокзала.",
            ),
        ),
        Card(
            TheoryCard(
                id = "test-dispatchers-first-look",
                title = "Тестовые диспетчеры",
                subtitle = "Standard и Unconfined",
                definition = "Чтобы `delay` в коде шёл по часам теста, корутины кода должны идти на тестовом " +
                    "диспетчере. Их два, и разница в том, когда стартует `launch`:\n" +
                    "• Standard ставит корутину в очередь, как в уроке ${lessonNumber("run-test")}. `runTest` " +
                    "берёт его сам, и почти всегда нужен именно он: порядок предсказуем.\n" +
                    "• Unconfined запускает корутину сразу. Его берут для сборщика flow, который " +
                    "должен подписаться раньше следующей строки теста.\n" +
                    "Свой диспетчер создают на `testScheduler` — это часы и очередь `runTest`. Тогда у теста " +
                    "одни часы на всех.",
                code = """
                    // в очередь — по умолчанию
                    launch { … }
                    // сразу, до первой паузы
                    launch(UnconfinedTestDispatcher(
                        testScheduler,
                    )) { … }
                """.trimIndent(),
            ),
        ),
        Experiment(20, "standard-unconfined"),
        Card(
            TheoryCard(
                id = "dispatcher-as-parameter",
                title = "Диспетчер — параметр",
                subtitle = "и Main в тесте",
                definition = "Если IO зашит в класс, тест его не заменит. Поэтому диспетчер передают в класс " +
                    "параметром: в приложении по умолчанию идёт IO, а тест передаёт тестовый диспетчер на " +
                    "`testScheduler`. Тогда `delay` в репозитории идёт по часам теста.\n" +
                    "Main так не передать: `viewModelScope` берёт его сам. Main подменяют правилом JUnit " +
                    "`MainDispatcherRule`: перед каждым тестом оно ставит тестовый диспетчер, после — " +
                    "возвращает настоящий. Код правила — десяток строк из документации Android, его кладут в " +
                    "проект один раз.",
                code = """
                    @get:Rule
                    val mainRule = MainDispatcherRule()

                    // в тесте
                    val repo = Repo(StandardTestDispatcher(
                        testScheduler,
                    ))
                """.trimIndent(),
            ),
        ),
        Experiment(20, "inject-dispatcher"),
        Card(
            TheoryCard(
                id = "test-dispatcher-check",
                title = "Тест падает сразу",
                subtitle = "проверь себя",
                question = "Диспетчер передан параметром, а тест падает сразу, до проверки. Почему?",
                code = """
                    class RepoTest {
                        val io = StandardTestDispatcher()
                        @Test
                        fun loads() = runTest {
                            Repo(io).load() shouldBe profile
                        }
                    }
                """.trimIndent(),
                definition = "Диспетчер, созданный без аргумента, заводит свои часы, а у `runTest` — свои. " +
                    "Смешать двое часов библиотека не даёт и падает: «Detected use of different schedulers».\n" +
                    "Исправить — создать диспетчер внутри теста и передать ему часы `runTest` — `testScheduler`.",
            ),
        ),
    ),
)

/*
 * Ситуация «проверить, что ViewModel выдала спиннер, потом данные» → Turbine → опыт → backgroundScope для бесконечных
 * потоков → опыт → проверь себя.
 */
private val turbineLesson = Lesson(
    number = 45,
    id = "turbine",
    title = "Turbine",
    question = "Как проверить, какие значения и в каком порядке выдал flow?",
    goal = "проверить flow по шагам через Turbine и собирать бесконечный flow в backgroundScope.",
    introduces = listOf(Concepts.turbine),
    steps = listOf(
        Card(
            TheoryCard(
                id = "check-flow-values-situation",
                title = "Что выдал flow",
                subtitle = "ситуация",
                definition = "Экран профиля: ViewModel отдаёт `StateFlow` состояния. Тест должен проверить, что " +
                    "сначала был спиннер, потом данные — и ничего лишнего.\n" +
                    "`toList()` на `StateFlow` не вернётся никогда, потому что `StateFlow` не кончается. А " +
                    "`first()` видит только первое значение — спиннер.",
                analogy = "Прямой эфир: записи целиком не дождёшься — эфир не кончается, а первый кадр — " +
                    "только заставка.",
            ),
        ),
        Card(
            TheoryCard(
                id = "turbine-first-look",
                title = "Turbine",
                subtitle = "проверка flow по шагам",
                definition = "Turbine — библиотека для тестов flow. Её `test { }` подписывается на flow, и " +
                    "значения копятся в очереди. Внутри блока их забирают по одному:\n" +
                    "• `awaitItem()` — ждёт следующее значение и возвращает его;\n" +
                    "• `awaitComplete()` — ждёт конца flow, `awaitError()` — ошибки.\n" +
                    "Блок кончается вместе с последней строкой: Turbine отписывается от flow и смотрит в очередь. " +
                    "Осталось непроверенное значение — тест падает. Так flow проверен целиком.",
                analogy = "Принимать парад по одному: каждая колонна — отметка в списке.",
                code = """
                    vm.state.test {
                        awaitItem() shouldBe Loading
                        vm.load()
                        awaitItem() shouldBe Data
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(20, "turbine"),
        Card(
            TheoryCard(
                id = "background-scope",
                title = "backgroundScope",
                subtitle = "для бесконечных корутин",
                definition = "`runTest` ждёт все корутины, запущенные внутри. Сбор `StateFlow` или тикера сам не " +
                    "кончается, поэтому в обычном `launch` он не даст тесту закончиться: `runTest` упадёт по " +
                    "таймауту.\n" +
                    "Для такого сбора есть `backgroundScope`. Его корутины `runTest` не ждёт, а в конце теста " +
                    "отменяет сам.",
                analogy = "Радио в машине: доехал, заглушил мотор — радио выключилось само, дослушивать песню " +
                    "не нужно.",
            ),
        ),
        Experiment(20, "background-scope"),
        Card(
            TheoryCard(
                id = "turbine-check",
                title = "Почему упал",
                subtitle = "проверь себя",
                question = "`Counter` хранит число в `StateFlow`, `increment()` прибавляет 1. `increment()` " +
                    "вызывают дважды, а значение ждут одно. Что вернёт второй `awaitItem()` и почему тест падает?",
                code = """
                    counter.count.test {
                        awaitItem() shouldBe 0
                        counter.increment()
                        counter.increment()
                        awaitItem() shouldBe 1
                    }
                """.trimIndent(),
                definition = "`awaitItem()` вернёт `1`, и проверка пройдёт. Turbine собирает flow на " +
                    "Unconfined-диспетчере: сборщик получает каждое значение сразу, и `StateFlow` не успевает " +
                    "их склеить.\n" +
                    "Тест падает в конце блока: `2` осталось в очереди непроверенным. Нужен ещё один " +
                    "`awaitItem()` для `2`.",
            ),
        ),
    ),
)

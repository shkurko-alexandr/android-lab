package shkurko.lab.coroutines.app.lessons

import shkurko.lab.coroutines.app.lessons.LessonStep.Experiment
import shkurko.lab.coroutines.app.lessons.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 1 — что такое корутина, suspend и withContext, чем это лучше потоков. */
internal val firstCoroutineModule: LessonModule by lazy {
    LessonModule(
        number = 1,
        title = "Первая корутина",
        subtitle = "launch, suspend, withContext — и чем это лучше потоков",
        lessons = listOf(whatIsCoroutine, suspendIsNotBackground, whyCoroutinesWin),
    )
}

/*
 * Ситуация → корутина (+ код launch) → опыт delay → suspend-функция → опыт sleep → проверь себя.
 */
private val whatIsCoroutine = Lesson(
    number = 4,
    id = "what-is-coroutine",
    title = "Что такое корутина",
    question = "Как загрузить данные с сервера и не подвесить экран?",
    goal = "запустить загрузку с экрана корутиной и объяснить, почему поток при этом свободен.",
    introduces = listOf("корутина", "launch", "scope", "suspend-функция", "delay"),
    requires = listOf("поток", "главный поток", "блокирующий вызов", "колбэк"),
    steps = listOf(
        Own(
            TheoryCard(
                id = "load-profile-situation",
                title = "Загрузить и не подвесить",
                subtitle = "ситуация",
                definition = "Экран профиля: сходить в сеть за данными и показать их. Запрос идёт секунду.\n" +
                    "• На главном потоке экран замрёт.\n" +
                    "• Поток и колбэк — громоздко, и легко забыть про уход с экрана.\n" +
                    "Нужен код, который ждёт ответа, не держа поток, и читается сверху вниз.",
                analogy = "Заказать пиццу и не стоять у двери: курьер позвонит, когда приедет.",
            ),
        ),
        Own(
            TheoryCard(
                id = "coroutine-first-look",
                title = "Coroutine",
                subtitle = "корутина",
                definition = "Код, который умеет остановиться на ожидании и продолжить с того же места.\n" +
                    "Пока корутина ждёт ответа сети, поток свободен: рисует кадры, выполняет другое. Для " +
                    "этого `api.user()` — suspend-функция (дальше в уроке); как это устроено внутри — модуль " +
                    "\"Под капотом\".\n" +
                    "Запускает корутину `launch` в scope — области, где она живёт: у экрана это " +
                    "`lifecycleScope` (урок 9).",
                analogy = "Закладка в книге: отложил на ожидании, вернулся на ту же страницу.",
                code = """
                    lifecycleScope.launch {
                        val user = api.user() // ждём
                        show(user)            // дальше
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            1,
            "delay-not-blocking",
            description = "Три корутины на одном потоке worker (его завели для опыта), каждая ждёт delay(1 с). " +
                "CoroutineName — только подпись дорожки. Смотри: всё заняло ~1 с, а не 3 — пока корутина " +
                "ждёт, поток берёт следующую.",
        ),
        Own(
            TheoryCard(
                id = "suspend-function-first-look",
                title = "suspend function",
                subtitle = "функция, которая умеет ждать",
                definition = "`api.user()` и `delay()` — suspend-функции: на ожидании они приостанавливают " +
                    "корутину и отпускают поток.\n" +
                    "• Вызвать её можно только из корутины или другой suspend-функции.\n" +
                    "• Блокирующая функция (`Thread.sleep`, старый сетевой клиент) держит поток всё ожидание.",
                analogy = "Повар поставил тесто подходить и занялся другими блюдами, а не смотрит на него час.",
                code = """
                    suspend fun user(): User {
                        delay(1_000) // поток свободен
                        return User("Аня")
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            1,
            "thread-sleep-blocks",
            description = "Те же три корутины на одном потоке worker, но вместо delay — блокирующий " +
                "Thread.sleep(1 с). Смотри: дорожки идут по очереди, всё заняло ~3 с — каждая держит поток, " +
                "пока спит.",
        ),
        Own(
            TheoryCard(
                id = "three-delays-check",
                title = "Три delay",
                subtitle = "проверь себя",
                question = "Корутины на одном потоке. Сколько займёт этот код? А с `Thread.sleep(1_000)` " +
                    "вместо `delay`?",
                code = """
                    repeat(3) {
                        scope.launch {
                            delay(1_000)
                        }
                    }
                """.trimIndent(),
                definition = "~1 с: на `delay` корутина отпускает поток, и три ожидания идут одновременно.\n" +
                    "С `Thread.sleep` — ~3 с: каждая держит единственный поток, остальные ждут очереди.",
                analogy = "Три пиццы в одной печи пекутся вместе, а три клиента у одной кассы — по очереди.",
            ),
        ),
    ),
)

/*
 * Ситуация «suspend не помог» → withContext и диспетчеры → опыт: фриз и его починка → опыт: IO и Default в одной
 * корутине → main-safe → проверь себя.
 */
private val suspendIsNotBackground = Lesson(
    number = 5,
    id = "suspend-not-background",
    title = "suspend — не фон",
    question = "Почему suspend-функция всё равно подвешивает экран и как увести работу с главного потока?",
    goal = "перенести тяжёлую работу в фон через withContext и сделать функцию безопасной для главного потока.",
    introduces = listOf("withContext", "Dispatchers.Default", "Dispatchers.IO", "main-safe"),
    requires = listOf("корутина", "suspend-функция", "главный поток", "блокирующий вызов", "I/O-bound", "CPU-bound"),
    steps = listOf(
        Own(
            TheoryCard(
                id = "suspend-did-not-help-situation",
                title = "suspend не помог",
                subtitle = "ситуация",
                definition = "Фильтр для фото считается 2 секунды. Функцию пометили `suspend` и вызвали из " +
                    "корутины экрана — а экран всё равно замер.\n" +
                    "`suspend` говорит только, что функция **может** ждать. В другой поток он код не " +
                    "переносит: расчёт идёт там, где его вызвали, — на главном.",
                analogy = "Привычка прерываться — не навык делегировать: отложить задачу можешь, а делать её " +
                    "всё равно тебе.",
                code = """
                    suspend fun applyFilter(p: Photo) =
                        blur(p) // 2 с на главном
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "withcontext-first-look",
                title = "withContext",
                subtitle = "сходить в фон и вернуться",
                definition = "`withContext(диспетчер) { … }` выполняет блок на другом потоке; корутина ждёт " +
                    "результат и продолжает там, где была. Диспетчер — одна из настроек корутины (её " +
                    "контекста), весь контекст — в уроке 12.\n" +
                    "• `Dispatchers.Default` — вычисления (CPU-bound): фильтры, сортировка, JSON.\n" +
                    "• `Dispatchers.IO` — блокирующее ожидание (I/O-bound): файлы, база, старые клиенты.",
                analogy = "Сходить в соседний отдел за справкой и вернуться к своему столу.",
                code = """
                    suspend fun applyFilter(p: Photo) =
                        withContext(Dispatchers.Default) {
                            blur(p) // на фоне
                        }
                """.trimIndent(),
            ),
        ),
        Experiment(
            1,
            "suspend-not-background",
            description = "Шаг «На main»: suspend-функция считает 2 с прямо на главном потоке — пульс main " +
                "стоит, экран завис. Шаг «Через withContext»: тот же расчёт идёт на Default, main свободен, " +
                "результат показываем снова на main. CoroutineName — подпись дорожки.",
        ),
        Experiment(4, "pipeline"),
        Own(
            TheoryCard(
                id = "main-safe-first-look",
                title = "Main-Safe Function",
                subtitle = "можно звать с главного потока",
                definition = "Функция main-safe, если её можно вызвать с главного потока и он не замрёт: " +
                    "в фон она уходит сама.\n" +
                    "Переключает тот, кто делает долгую работу: репозиторий (сеть, база) или `PhotoFilters` " +
                    "(расчёт). " +
                    "Экран просто зовёт `applyFilter(photo)` в корутине и о потоках не думает.",
                analogy = "Курьер сам выбирает маршрут: тебе нужно только дождаться посылку.",
            ),
        ),
        Own(
            TheoryCard(
                id = "where-withcontext-check",
                title = "Где переключать",
                subtitle = "проверь себя",
                question = "`download` — блокирующий вызов. Где поставить `withContext` и с каким " +
                    "диспетчером?",
                code = """
                    // экран
                    scope.launch { show(repo.load()) }
                    // репозиторий
                    fun load() = api.download()
                """.trimIndent(),
                definition = "В репозитории, вокруг `api.download()`: `withContext(Dispatchers.IO)`. Тогда " +
                    "`load()` main-safe, и экран зовёт её прямо из корутины.\n" +
                    "Переключать на экране — значит повторять это в каждом месте вызова.",
                analogy = "Розетку меняют в стене один раз, а не носят переходник к каждому прибору.",
            ),
        ),
    ),
)

/*
 * Сравнение только теперь, когда есть с чем сравнивать: колбэки и корутины рядом → цена потоков (опыт) → почему
 * корутина дешёвая → старое API в одну строку (опыт) → чего корутины не решают.
 */
private val whyCoroutinesWin = Lesson(
    number = 6,
    id = "why-coroutines-win",
    title = "Чем корутины лучше",
    question = "Что выигрываешь, переводя код с потоков и колбэков на корутины, — и чего это не решает?",
    goal = "объяснить, чем корутины лучше потоков и колбэков, и где по-прежнему нужна осторожность.",
    introduces = listOf("гонка"),
    requires = listOf(
        "корутина",
        "launch",
        "suspend-функция",
        "delay",
        "поток",
        "колбэк",
        "withContext",
        "Dispatchers.Default",
    ),
    steps = listOf(
        Own(
            TheoryCard(
                id = "callbacks-vs-coroutines",
                title = "Колбэки и корутины",
                subtitle = "один сценарий — два способа",
                definition = "Загрузить пользователя, потом его заказы, показать.\n" +
                    "• Колбэки: вложенность, ошибки ловятся в каждом колбэке, отмену при уходе с экрана " +
                    "пишешь сам.\n" +
                    "• Корутина: код сверху вниз, обычные `try`/`catch` и циклы.",
                analogy = "Колбэк — записка \"закончишь — сделай X\". " +
                    "Корутина — рецепт, где \"подожди\" не держит повара.",
                code = """
                    // колбэки
                    api.user { u ->
                        api.orders(u) { show(it) }
                    }
                    // корутина
                    val u = api.user()
                    show(api.orders(u))
                """.trimIndent(),
            ),
        ),
        Experiment(
            1,
            "threads-1000",
            description = "1000 задач, каждая ждёт 1 с. Шаг «1000 потоков»: в логе — сколько стало потоков и " +
                "памяти. Шаг «1000 корутин»: почти не прибавилось. Внизу кода — как их создают: thread и " +
                "launch; coroutineScope и joinAll («дождаться всех») разберём позже.",
        ),
        Own(
            TheoryCard(
                id = "why-coroutine-cheap-first-look",
                title = "Почему корутина дешёвая",
                subtitle = "ожидание не занимает поток",
                definition = "Поток — ресурс системы: память под стек (около мегабайта) и время на запуск.\n" +
                    "Корутина — обычный объект, сотни байт, если не держать в ней больших данных: что она " +
                    "помнит между ожиданиями, живёт вместе с ней.\n" +
                    "Пока корутина ждёт, поток ей не нужен, поэтому тысячи корутин делят несколько потоков.",
                analogy = "Поток — отдельный кабинет на сотрудника, корутина — место в опенспейсе на время работы.",
            ),
        ),
        Experiment(
            1,
            "callback-to-suspend",
            description = "Старое API погоды отвечает колбэком через 2 с. Сверху — как им пользуется корутина: " +
                "одна строка api.loadAwait(\"Томск\"), дальше код идёт как обычно. Как устроен мост внизу " +
                "(suspendCancellableCoroutine) — в модуле «Под капотом».",
        ),
        Own(
            TheoryCard(
                id = "coroutines-limits-check",
                title = "Чего не решают",
                subtitle = "проверь себя",
                question = "Две корутины на `Dispatchers.Default` делают `count++` по 1000 раз. " +
                    "Сколько будет в `count`?",
                code = """
                    var count = 0
                    repeat(2) {
                        scope.launch(Dispatchers.Default) {
                            repeat(1000) { count++ }
                        }
                    }
                """.trimIndent(),
                definition = "Скорее всего меньше 2000 — это гонка. На Default корутины идут на разных " +
                    "потоках одновременно, а `count++` — три действия: прочитать, прибавить, записать. Обе " +
                    "прочли 5, обе записали 6 — прибавление пропало.\n" +
                    "Корутины упрощают ожидание и отмену, а общие данные надо защищать.",
                analogy = "Удобный календарь не мешает двум людям записаться на одно время.",
            ),
        ),
    ),
)

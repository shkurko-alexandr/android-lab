package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 9 — холодный поток значений: Flow и операторы (здесь), темп, комбинирование и ошибки (`Module9OperatorsLessons`). */
internal val flowModule: LessonModule by lazy {
    LessonModule(
        number = 9,
        title = "Flow",
        subtitle = "холодный поток, операторы, темп, комбинирование, ошибки",
        lessons = listOf(
            coldFlow,
            flowOperators,
            flowOnLesson,
            slowCollector,
            debounceAndSample,
            combiningFlows,
            flowErrors,
        ),
    )
}

/*
 * Ситуация «курс доллара каждую секунду» → Flow, emit и collect → опыт: секунда до collect → холодный: каждый collect
 * заново → опыт: два экрана → проверь себя: порядок строк.
 */
private val coldFlow = Lesson(
    number = 27,
    id = "cold-flow",
    title = "Холодный Flow",
    question = "Как вернуть из функции не одно значение, а поток значений во времени?",
    goal = "написать flow\u00A0{\u00A0}, собрать его через collect и предсказать, когда запустится блок.",
    introduces = listOf(Concepts.flow),
    steps = listOf(
        Own(
            TheoryCard(
                id = "usd-rate-every-second-situation",
                title = "Курс каждую секунду",
                subtitle = "ситуация",
                definition = "Приложение-конвертер показывает курс доллара. Пока экран открыт, курс должен " +
                    "обновляться раз в секунду.\n" +
                    "В репозитории есть `usdRate()`, но suspend-функция возвращает одно значение. Вернуть " +
                    "список тоже не выйдет: список отдают, когда он готов целиком, а у курса конца нет.\n" +
                    "Нужна функция, которая отдаёт значения по одному, по мере появления: пришёл новый курс — " +
                    "экран его показал. Такое называют потоком значений — не путать с потоком (thread, дословно " +
                    "«нить») из прошлых модулей.",
                code = """
                    // одно значение, а нужно каждую секунду
                    suspend fun usdRate(): Double
                    // список целиком, а у курса нет конца
                    suspend fun rates(): List<Double>
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "flow-first-look",
                title = "Flow",
                subtitle = "поток значений",
                definition = "`Flow` — поток значений: отдаёт их по одному, во времени, и экран получает " +
                    "каждый новый курс.\n" +
                    "Значение отдаёт `emit(x)` внутри `flow { … }`. Получает его тот, кто вызвал " +
                    "`collect { … }`, — коллектор. `emit` вызывает лямбду коллектора и ждёт её: источник и " +
                    "коллектор идут в одной корутине. " +
                    "Поэтому следующий курс не запросят, пока экран не показал прошлый.\n" +
                    "`collect` — suspend-функция: строка после него выполнится, когда поток кончится. У " +
                    "потока курсов конца нет — только отмена корутины экрана.",
                code = """
                    fun rates(): Flow<Double> = flow {
                        while (true) {
                            emit(api.usdRate())
                            delay(1.seconds)
                        }
                    }
                    rates().collect { rate -> show(rate) }
                """.trimIndent(),
            ),
        ),
        Experiment(11, "cold-start"),
        Own(
            TheoryCard(
                id = "each-collect-again",
                title = "Cold Flow",
                subtitle = "холодный: блок запускает collect",
                definition = "Flow холодный: `flow { … }` только описывает работу, а выполняет её `collect`. " +
                    "Пока поток никто не собирает, запросов к серверу нет. Поэтому Flow можно создать заранее, " +
                    "и он ничего не потратит.\n" +
                    "Каждый `collect` запускает блок `flow { … }` с начала и получает все значения с первого. " +
                    "Два экрана " +
                    "собирают один `rates()` — и запросов к серверу вдвое больше. Как раздать один поток всем " +
                    "экранам, разберём позже.",
                analogy = "Рецепт, а не блюдо: готовят по заказу, и два заказа — это два блюда, а не одно на двоих.",
            ),
        ),
        Experiment(11, "two-collects"),
        Own(
            TheoryCard(
                id = "cold-flow-order-check",
                title = "Когда стартует блок",
                subtitle = "проверь себя",
                question = "В каком порядке напечатаются строки?",
                code = """
                    val numbers = flow {
                        log("старт")
                        emit(1)
                    }
                    log("создан")
                    numbers.collect { log(it) }
                    numbers.collect { log(it) }
                """.trimIndent(),
                definition = "создан, старт, 1, старт, 1.\n" +
                    "`flow { }` только описывает поток. Блок запускает каждый `collect` — и каждый заново.",
            ),
        ),
    ),
)

/*
 * Ситуация «всё в collect» → операторы → опыт: значения идут по одному → терминальные операторы → опыт: first()
 * останавливает источник → проверь себя.
 */
private val flowOperators = Lesson(
    number = 28,
    id = "flow-operators",
    title = "Операторы",
    question = "Как преобразовать поток значений, не складывая всё в collect?",
    goal = "собрать цепочку map, filter, onEach и понять, какой оператор запускает поток.",
    introduces = listOf(Concepts.flowOperators),
    steps = listOf(
        Own(
            TheoryCard(
                id = "all-in-collect-situation",
                title = "Всё в collect",
                subtitle = "ситуация",
                definition = "Конвертер получает с сервера поток курсов всех валют. Экрану нужен только доллар, " +
                    "округлённый до копеек, а каждое значение ещё и пишем в лог для отладки.\n" +
                    "Всё это написали внутри `collect`: проверка, округление и лог вперемешку с показом. А " +
                    "виджету на рабочем столе нужен тот же доллар, но без лога, — код придётся копировать.",
                code = """
                    rates().collect { rate ->
                        if (rate.code == "USD") {
                            val usd = rate.value.round(2)
                            log(usd)
                            show(usd)
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "flow-operators-first-look",
                title = "Operators",
                subtitle = "операторы Flow",
                definition = "Операторы разбирают работу `collect` на шаги, и общую часть можно вынести в функцию: " +
                    "экран и виджет возьмут один `usdRates()`. `filter` пропускает нужные значения, `map` превращает " +
                    "значение в другое, `onEach` что-то делает с каждым, не меняя его.\nОператор возвращает новый " +
                    "Flow и ничего не запускает. Значения идут по цепочке по одному: источник отдаёт следующее " +
                    "значение, только когда прошлое прошло всю цепочку.",
                analogy = "Горка в аквапарке: следующего пускают, только когда прошлый вылетел из трубы.",
                code = """
                    fun usdRates() = rates()
                        .filter { it.code == "USD" }
                        .map { it.value.round(2) }

                    usdRates()
                        .onEach { log(it) }
                        .collect { show(it) }
                """.trimIndent(),
            ),
        ),
        Experiment(11, "operator-chain"),
        Own(
            TheoryCard(
                id = "terminal-operators",
                title = "Терминальные операторы",
                subtitle = "запускают поток",
                definition = "Поток работает, только когда его собирают. Собирают терминальные операторы — " +
                    "suspend-функции, которые ждут значения: `collect`, `first()`, `toList()`. Курс нужен один раз, " +
                    "чтобы посчитать сумму, — `usdRates().first()`.\n`collect` и `toList()` ждут конца потока, а " +
                    "`first()` останавливает его раньше: взял одно значение и отменил источник, лишних запросов к " +
                    "серверу не будет. `take(n)` — не терминальный: он отдаст дальше первые n значений и закончит " +
                    "поток, а запустит поток всё равно `collect`.",
                analogy = "Без посетителей горка стоит. Пришёл один, скатился — и горку закрыли.",
            ),
        ),
        Experiment(11, "terminal"),
        Own(
            TheoryCard(
                id = "operators-print-check",
                title = "Что напечатается",
                subtitle = "проверь себя",
                question = "`flowOf(1, 2, 3)` — поток из готовых значений. Что попадёт в лог и в каком порядке?",
                code = """
                    val big = flowOf(1, 2, 3)
                        .map { log("map ${'$'}it"); it * 10 }
                        .filter { it > 10 }
                    log("цепочка готова")
                    log(big.first())
                """.trimIndent(),
                definition = "цепочка готова, map 1, map 2, 20.\n" +
                    "Цепочка без терминального оператора ничего не запускает. `first()` запустил поток: 10 не " +
                    "прошло `filter`, 20 прошло — `first()` взял его и остановил поток, `map 3` не будет.",
            ),
        ),
    ),
)

/*
 * Ситуация «история чата подвесила экран» → flowOn → опыт: чтение в фоне → emit — в контексте коллектора → опыт:
 * emit из withContext падает → проверь себя.
 */
private val flowOnLesson = Lesson(
    number = 29,
    id = "flow-on",
    title = "flowOn",
    question = "Как увести источник потока в фон, если collect идёт на главном?",
    goal = "перенести источник и операторы в фон через flowOn и не нарушить правило контекста.",
    introduces = listOf(Concepts.flowOn),
    steps = listOf(
        Own(
            TheoryCard(
                id = "file-lines-freeze-situation",
                title = "Файл подвесил экран",
                subtitle = "ситуация",
                definition = "Экран чата показывает историю переписки из большого файла — поток строк. Источник " +
                    "читает файл блокирующим вызовом, а экран собирает поток в корутине на main. Пока файл читается, " +
                    "экран не отвечает на касания.\nЧтение увели в фон так же, как в suspend-функции, — обернули в " +
                    "`withContext(Dispatchers.IO)`. Приложение упало с `IllegalStateException`.",
                code = """
                    fun lines() = flow {
                        withContext(Dispatchers.IO) {
                            for (line in readLines()) {
                                emit(line)
                            }
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "flow-on-first-look",
                title = "flowOn",
                subtitle = "источник — в фон",
                definition = "Источник уводят в фон оператором `flowOn`. `.flowOn(Dispatchers.IO)` выполняет на IO " +
                    "всё, что выше него по цепочке (upstream): источник и операторы. Всё, что ниже (downstream), и " +
                    "сам `collect` остаются в корутине экрана, на main.\n" +
                    "Без `flowOn` источник и коллектор шли в одной корутине. Теперь " +
                    "корутины две, и значения между ними передаёт очередь. Поэтому источник может читать следующую " +
                    "строку, пока экран показывает прошлую.",
                analogy = "Склад работает в подвале, витрина — наверху, а между ними лифт с коробками.",
                code = """
                    lines()                        // IO
                        .map { parse(it) }         // IO
                        .flowOn(Dispatchers.IO)
                        .collect { show(it) }    // main
                """.trimIndent(),
            ),
        ),
        Experiment(11, "flow-on"),
        Own(
            TheoryCard(
                id = "emit-in-collector-context",
                title = "Context Preservation",
                subtitle = "сохранение контекста",
                definition = "Коллектор получает значения там, где вызвал `collect`: экран — на main, где можно " +
                    "трогать View. Поэтому Flow запрещает `emit` из другого контекста: из `withContext` или из " +
                    "корутины, запущенной внутри `flow { }`. Такой `emit` падает с `IllegalStateException`: «Flow " +
                    "invariant is violated».\n`withContext` внутри `flow { }` можно, чтобы получить значение, а " +
                    "`emit` — уже после него. Увести в фон весь источник — `flowOn`.",
                analogy = "Посылку отдают в окне выдачи, а не в подвале склада.",
                code = """
                    flow {
                        val line = withContext(IO) {
                            reader.readLine()
                        }
                        emit(line)
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(11, "emit-wrong-context"),
        Own(
            TheoryCard(
                id = "flow-on-where-check",
                title = "Где выполняется",
                subtitle = "проверь себя",
                question = "`collect` идёт на main. Где выполнятся `a`, `b` и `c`?",
                code = """
                    source()
                        .map { a(it) }
                        .flowOn(Dispatchers.IO)
                        .map { b(it) }
                        .collect { c(it) }
                """.trimIndent(),
                definition = "`source` и `a` — на IO: они выше `flowOn`.\n" +
                    "`b` и `c` — на main: `flowOn` действует только вверх по цепочке.",
            ),
        ),
    ),
)

/*
 * Ситуация «редкие замеры пульса на часах» → emit ждёт коллектора → опыт: медленный экран → buffer, conflate,
 * collectLatest → опыт: только свежее (conflate и collectLatest) → проверь себя.
 */
private val slowCollector = Lesson(
    number = 30,
    id = "slow-collector",
    title = "Медленный коллектор",
    question = "Что делать, когда значения приходят быстрее, чем коллектор их обрабатывает?",
    goal = "выбрать buffer, conflate или collectLatest под задачу.",
    introduces = listOf(Concepts.backpressure),
    steps = listOf(
        Own(
            TheoryCard(
                id = "rare-pulse-situation",
                title = "Редкие замеры",
                subtitle = "ситуация",
                definition = "Фитнес-часы показывают пульс цифрой. Датчик может мерить 5 раз в секунду, а экран " +
                    "часов успевает перерисовать цифру 2 раза в секунду. Замеры идут потоком.\nЗамеров выходит " +
                    "меньше, чем успевает показать даже экран, и резкий скачок пульса между ними часы пропускают. " +
                    "Новый замер поток не берёт, пока экран не перерисовал прошлый, — датчик простаивает.",
            ),
        ),
        Own(
            TheoryCard(
                id = "emit-waits-collector",
                title = "emit ждёт коллектора",
                subtitle = "время складывается",
                definition = "Без буфера источник и коллектор идут в одной корутине: `emit` возвращается, только " +
                    "когда коллектор обработал значение.\nПоэтому их время складывается. 5 раз в секунду — это " +
                    "замер раз в 0.2s, 2 раза в секунду — перерисовка за 0.5s. Вместе замер уходит раз в 0.7s, " +
                    "меньше полутора раз в секунду. Цифра свежая, но обновляется редко: пока идёт перерисовка, " +
                    "датчик не опрашивают.",
            ),
        ),
        Experiment(12, "slow-collector"),
        Own(
            TheoryCard(
                id = "buffer-conflate-latest",
                title = "buffer, conflate, collectLatest",
                subtitle = "три ответа",
                definition = "Выбор — по тому, нужно ли каждое значение.\n• `buffer()` — очередь (по умолчанию на " +
                    "64): коллектор разберёт все по порядку, но с отставанием. Для событий.\n• `conflate()` — пока " +
                    "коллектор занят, хранит одно, последнее. Для состояния: пульс, позиция.\n• `collectLatest { }` " +
                    "— новое значение отменяет обработку старого. Для поиска. Обработка дольше паузы между " +
                    "значениями не закончится ни разу.",
                analogy = "Письма занятому человеку: копятся стопкой; на столе лежит только последнее; бросает " +
                    "недочитанное ради нового.",
            ),
        ),
        Experiment(12, "only-fresh"),
        Own(
            TheoryCard(
                id = "which-backpressure-check",
                title = "Что поставить",
                subtitle = "проверь себя",
                question = "Коллектор медленнее источника. Что поставить?\n" +
                    "1. позиция машины на карте;\n" +
                    "2. подсказки поиска по введённому тексту;\n" +
                    "3. события для аналитики — важно каждое.",
                definition = "1. `conflate()` — старая позиция не нужна, только последняя.\n" +
                    "2. `collectLatest` — новый текст отменяет поиск по старому.\n" +
                    "3. `buffer()` — все по очереди, ни одно не потеряется.",
            ),
        ),
    ),
)

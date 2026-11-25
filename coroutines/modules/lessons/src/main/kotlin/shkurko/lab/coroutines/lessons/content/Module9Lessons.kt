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
    goal = "написать flow { }, собрать его через collect и предсказать, когда запустится блок.",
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
                    "экран его показал. Такое называют потоком значений — не путать с потоком (thread) из " +
                    "прошлых модулей.",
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
                definition = "`Flow` — поток значений: отдаёт их по одному, во времени, и экран получает каждый новый " +
                    "курс.\n" +
                    "Значение отдаёт `emit(x)` внутри `flow { … }`. Получает его тот, кто вызвал `collect { … }`, — " +
                    "коллектор. " +
                    "`emit` вызывает лямбду коллектора и ждёт её: источник и коллектор идут в одной корутине. " +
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
                    "Каждый `collect` запускает блок `flow { … }` с начала и получает все значения с первого. Два экрана " +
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
                        println("старт")
                        emit(1)
                    }
                    println("создан")
                    numbers.collect { println(it) }
                    numbers.collect { println(it) }
                """.trimIndent(),
                definition = "создан, старт, 1, старт, 1.\n" +
                    "`flow { }` только описывает поток. Блок запускает каждый `collect` — и каждый заново.",
            ),
        ),
    ),
)

/*
 * Ситуация «всё в collect» → операторы → опыт: цепочка по одному значению → терминальные операторы → опыт: first()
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
                definition = "Из потока курсов нужен только доллар, округлённый до копеек, и запись каждого " +
                    "значения в лог. Всё это написали внутри `collect` — получилась каша из `if` и " +
                    "форматирования.\n" +
                    "А второму экрану нужно то же самое, но без лога.",
                analogy = "Сортировать почту прямо у почтового ящика, а не на конвейере.",
            ),
        ),
        Own(
            TheoryCard(
                id = "flow-operators-first-look",
                title = "Operators",
                subtitle = "операторы потока",
                definition = "`map`, `filter`, `onEach`, `take` возвращают новый flow и ничего не запускают. " +
                    "Значение проходит всю цепочку по одному: первое дошло до `collect` — только тогда " +
                    "источник делает второе.\n" +
                    "Цепочку можно вынести в функцию и переиспользовать.",
                analogy = "Конвейер: каждая деталь проходит все станки, прежде чем возьмут следующую.",
                code = """
                    rates()
                        .filter { it.code == "USD" }
                        .map { it.value.round(2) }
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
                definition = "Поток запускают только терминальные операторы — suspend-функции: `collect`, " +
                    "`first()`, `toList()`.\n" +
                    "Терминальный и останавливает: `first()` взял одно значение и отменил источник. " +
                    "`take(n)` — промежуточный: пропустит n значений, и поток кончится.",
                analogy = "Конвейер включает заказ, а не станки: пока заказа нет, станки стоят.",
            ),
        ),
        Experiment(11, "terminal"),
        Own(
            TheoryCard(
                id = "operators-print-check",
                title = "Что напечатается",
                subtitle = "проверь себя",
                question = "Что напечатает первая строка? А вторая?",
                code = """
                    val f = flowOf(1, 2, 3)
                        .map { println("map ${'$'}it"); it * 10 }
                        .filter { it > 10 }
                    // 1:
                    f
                    // 2:
                    println(f.first())
                """.trimIndent(),
                definition = "1. Ничего: терминального оператора нет — поток не запущен.\n" +
                    "2. map 1, map 2, 20. Первое значение 10 не прошло `filter`, второе прошло — `first()` " +
                    "взял его и остановил поток: `map 3` не будет.",
            ),
        ),
    ),
)

/*
 * Ситуация «чтение файла подвесило экран» → flowOn → опыт: источник на IO → emit — только в своём контексте → опыт:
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
                definition = "Поток строк из большого файла: источник читает их блокирующим вызовом. Экран " +
                    "собирает поток в корутине на main — и замирает.\n" +
                    "Обернули `emit` в `withContext(Dispatchers.IO)` — приложение упало с " +
                    "`IllegalStateException`.",
                analogy = "Склад перенесли в подвал, а грузчика заставили бегать с каждой коробкой наверх.",
            ),
        ),
        Own(
            TheoryCard(
                id = "flow-on-first-look",
                title = "flowOn",
                subtitle = "контекст для того, что выше",
                definition = "`.flowOn(Dispatchers.IO)` выполняет на IO всё, что выше него по цепочке: " +
                    "источник и операторы. Ниже — и `collect` — остаётся в контексте коллектора.\n" +
                    "Между частями появляется очередь: источник может идти на шаг впереди коллектора.",
                analogy = "Склад работает в подвале, а витрина — наверху; между ними лифт.",
                code = """
                    fileLines()           // IO
                        .map { parse(it) } // IO
                        .flowOn(Dispatchers.IO)
                        .collect { show(it) } // main
                """.trimIndent(),
            ),
        ),
        Experiment(11, "flow-on"),
        Own(
            TheoryCard(
                id = "emit-in-collector-context",
                title = "emit — в своём контексте",
                subtitle = "правило Flow",
                definition = "Flow отдаёт значения в контексте коллектора: `emit` нельзя звать из " +
                    "`withContext` или чужой корутины — Flow проверит и упадёт (\"Flow invariant is " +
                    "violated\").\n" +
                    "`withContext` внутри `flow { }` — можно, чтобы посчитать значение. А `emit` — снаружи " +
                    "него. Сменить поток источника — `flowOn`.",
                analogy = "Посылку отдают в окне выдачи, а не в подвале склада.",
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
 * Ситуация «график отстаёт» → emit ждёт коллектора → опыт: медленный коллектор → buffer, conflate, collectLatest →
 * опыты: buffer и collectLatest → проверь себя.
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
                id = "chart-lags-situation",
                title = "График отстаёт",
                subtitle = "ситуация",
                definition = "Датчик шлёт 5 значений в секунду, а отрисовка графика занимает 0.5s.\n" +
                    "Через минуту график показывает то, что было полминуты назад, а датчик ещё и " +
                    "тормозит: ждёт, пока экран дорисует.",
                analogy = "Кассир медленный, и очередь растёт до улицы — а новые всё идут.",
            ),
        ),
        Own(
            TheoryCard(
                id = "emit-waits-collector",
                title = "emit ждёт коллектора",
                subtitle = "темп — у медленного",
                definition = "Без буфера источник и коллектор — одна корутина: `emit` возвращается, только " +
                    "когда коллектор обработал значение.\n" +
                    "Поэтому поток идёт темпом самого медленного: значение раз в 0.2s, обработка 0.5s — " +
                    "получаем раз в 0.7s.",
                analogy = "Повар не начнёт новое блюдо, пока официант не отнёс прошлое.",
            ),
        ),
        Experiment(12, "slow-collector"),
        Own(
            TheoryCard(
                id = "buffer-conflate-latest",
                title = "buffer, conflate, collectLatest",
                subtitle = "три ответа",
                definition = "• `buffer()` — очередь: источник не ждёт, коллектор разбирает всё по порядку.\n" +
                    "• `conflate()` — только свежее: пока коллектор занят, новые значения затирают старые. " +
                    "Для состояния: позиция, курс.\n" +
                    "• `collectLatest { }` — новое значение отменяет обработку старого. Для поиска: " +
                    "устаревший ответ не нужен.",
                analogy = "Очередь у кассы, табло с последним счётом или \"стоп, я передумал\".",
            ),
        ),
        Experiment(12, "buffer"),
        Experiment(12, "collect-latest"),
        Own(
            TheoryCard(
                id = "which-backpressure-check",
                title = "Что поставить",
                subtitle = "проверь себя",
                question = "Коллектор медленнее источника. Что поставить?\n" +
                    "1. события для аналитики — важно каждое;\n" +
                    "2. позиция машины на карте;\n" +
                    "3. подсказки по введённому тексту.",
                definition = "1. `buffer()` — все по очереди, ни одно не потеряется.\n" +
                    "2. `conflate()` — старая позиция не нужна, только последняя.\n" +
                    "3. `collectLatest` — новый текст отменяет поиск по старому.",
            ),
        ),
    ),
)

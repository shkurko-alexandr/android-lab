package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Form
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Card
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.byName
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 1 — что такое корутина, как её запустить и чем это лучше потоков. */
internal val firstCoroutineModule: LessonModule by lazy {
    LessonModule(
        number = 1,
        title = "Первая корутина",
        subtitle = "launch, suspend, runBlocking — и чем это лучше потоков",
        lessons = listOf(whatIsCoroutine, howToStartCoroutine, whyCoroutinesWin),
    )
}

internal val coroutineFreesThread = Claim(
    "корутина останавливается на ожидании и продолжает с того же места, не держа поток",
)
private val suspendOnlyInCoroutine = Claim(
    "приостанавливает корутину suspend-функция; звать её можно только из корутины или другой " +
        "suspend-функции",
)

/*
 * Каркас — docs/LESSONS_PLAN.md, «Каркас по методике». `launch` здесь — «магия»: запускает корутину, а как и
 * откуда — урок 5. Образ корутины — «закладка».
 */
private val whatIsCoroutine = Lesson(
    number = 4,
    id = "what-is-coroutine",
    title = "Что такое корутина",
    question = "Как загрузить данные с сервера и не подвесить экран?",
    goal = "объяснить, почему корутина на ожидании не держит поток, и сказать, откуда можно звать suspend-функцию.",
    introduces = listOf(Concepts.coroutine, Concepts.suspendFunction, Concepts.delay),
    magic = listOf(
        Form(
            "launch { } — запустить корутину",
            listOf(Concepts.launch, Concepts.scope),
            Regex("""(scope\.)?launch"""),
        ),
    ),
    claims = listOf(coroutineFreesThread, suspendOnlyInCoroutine),
    steps = listOf(
        Card(
            TheoryCard(
                id = "load-profile-situation",
                title = "Загрузить и не подвесить",
                subtitle = "ситуация",
                definition = "Экран профиля: сходить в сеть за данными и показать их. Запрос идёт секунду.\n" +
                    "• На главном потоке нельзя: секунда ожидания — замерший экран, а сеть на нём Android и " +
                    "вовсе запрещает.\n" +
                    "• Поток и колбэк — лесенка и утечка, если забыть про уход с экрана.\n" +
                    "Нужен код, который ждёт ответа, не держа поток, и читается сверху вниз.",
            ),
        ),
        Card(
            TheoryCard(
                id = "coroutine-first-look",
                title = "Coroutine",
                subtitle = "корутина",
                definition = "Код, который умеет остановиться на ожидании и продолжить с того же места.\n" +
                    "`api.user()` выглядит обычным вызовом, но на ожидании ответа корутина приостанавливается и не " +
                    "держит " +
                    "поток: он рисует кадры, выполняет другое. Пришёл ответ — корутина продолжает со следующей " +
                    "строки.\n" +
                    "`launch { … }` запускает корутину; как и откуда её запускать — в следующем уроке.",
                analogy = "Закладка в книге: отложил на ожидании, вернулся на ту же страницу.",
                code = """
                    launch {
                        // ждём ответ, поток свободен
                        val user = api.user()
                        // ответ пришёл — дальше
                        show(user)
                    }
                """.trimIndent(),
            ),
            serves = listOf(coroutineFreesThread),
        ),
        Card(
            TheoryCard(
                id = "suspend-function-first-look",
                title = "suspend function",
                subtitle = "функция, которая умеет ждать",
                definition = "`api.user()` и `delay()` — suspend-функции: на ожидании они приостанавливают " +
                    "корутину и отпускают поток. `delay(1_000)` — просто подождать секунду.\n" +
                    "Вызвать suspend-функцию можно только из корутины или другой suspend-функции: обычной " +
                    "функции остановиться негде.",
                analogy = "Стоянки на карте маршрута: остановиться и продолжить путь можно только на них.",
                code = """
                    suspend fun user(): User {
                        delay(1_000) // поток свободен
                        return User("Аня")
                    }
                """.trimIndent(),
            ),
            serves = listOf(suspendOnlyInCoroutine),
        ),
        Experiment(
            1,
            "delay-not-blocking",
            description = "Три корутины на одном потоке worker (его завели для опыта), у каждой \"запрос\" — " +
                "delay(1s); name(…) — наша функция для опытов: подпись корутины на таймлайне. Три запроса с " +
                "Thread.sleep на одном потоке " +
                "заняли 3s (урок ${lessonNumber("wait-or-compute")}). Сколько займут эти? Предскажи и запусти.",
            serves = listOf(coroutineFreesThread),
        ),
        Card(
            TheoryCard(
                id = "suspend-call-check",
                title = "Откуда звать",
                subtitle = "проверь себя",
                question = "Какой из трёх вызовов `delay` не скомпилируется?",
                code = """
                    // 1
                    fun onClick() { delay(1_000) }
                    // 2
                    suspend fun load() { delay(1_000) }
                    // 3
                    launch { delay(1_000) }
                """.trimIndent(),
                definition = "Первый: `onClick` — обычная функция, а `delay` — suspend-функция.\n" +
                    "Второй и третий — можно: `load` сама suspend-функция, а код внутри `launch { }` — корутина.",
            ),
            serves = listOf(suspendOnlyInCoroutine),
        ),
    ),
)

private val launchReturnsAtOnce = Claim("`scope.launch` запускает корутину из обычного кода и сразу возвращается")
private val runBlockingHoldsThread = Claim(
    "`runBlocking` держит поток, пока блок не кончится: на главном потоке — фриз, уместен в `main()`",
)
internal val scopeEndCancels = Claim("scope — область, где живёт корутина: закончился — отменены все его корутины")

/*
 * Каркас — docs/LESSONS_PLAN.md, «Каркас по методике». Scope объясняется один раз — здесь; закрытие scope
 * показывает опыт урока 9. Образ scope — «рубильник».
 */
private val howToStartCoroutine = Lesson(
    number = 5,
    id = "how-to-start-coroutine",
    title = "Как запустить корутину",
    question = "Как вызвать suspend-функцию из обычного кода и не подвесить поток?",
    goal = "запустить корутину из обычной функции через launch и объяснить, почему runBlocking на экране — фриз.",
    introduces = listOf(Concepts.launch, Concepts.scope, Concepts.runBlocking),
    magic = listOf(Concepts.lifecycleScope.byName(), Concepts.viewModelScope.byName()),
    claims = listOf(launchReturnsAtOnce, runBlockingHoldsThread, scopeEndCancels),
    steps = listOf(
        Card(
            TheoryCard(
                id = "call-suspend-from-click-situation",
                title = "Из обычной функции",
                subtitle = "ситуация",
                definition = "`api.user()` — suspend-функция, а обработчик нажатия — обычная. Вызвать одну из " +
                    "другой напрямую компилятор не даст.\n" +
                    "Нужен мост: запустить корутину из обычного кода.",
                code = """
                    fun onClick() {
                        val user = api.user() // ошибка:
                        // suspend — только из корутины
                    }
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "launch-first-look",
                title = "launch",
                subtitle = "запустить и не ждать",
                definition = "`scope.launch { … }` запускает корутину из обычного кода и сразу возвращается: " +
                    "обработчик закончился, поток свободен, а корутина работает дальше.\n" +
                    "`scope` — область, где корутина живёт; о ней — ниже в этом уроке.",
                analogy = "Бросил письмо в ящик и пошёл дальше: стоять у ящика не нужно.",
                code = """
                    fun onClick() {
                        scope.launch {
                            show(api.user())
                        }
                        // уже здесь: ответа не ждём
                    }
                """.trimIndent(),
            ),
            serves = listOf(launchReturnsAtOnce),
        ),
        Card(
            TheoryCard(
                id = "runblocking-first-look",
                title = "runBlocking",
                subtitle = "запустить и ждать, держа поток",
                definition = "`runBlocking { … }` запускает корутину и держит поток, пока блок не кончится. " +
                    "`delay` внутри поток отпускает, а сам `runBlocking` — нет.\n" +
                    "• Уместен в `fun main()` консольной программы: без него она закончится, не дождавшись " +
                    "корутин.\n" +
                    "• На главном потоке Android — никогда: экран замрёт, как от `Thread.sleep`.",
                analogy = "Стоять у двери, пока посылку не привезут: дождёшься, но больше ничего не сделаешь.",
                code = """
                    fun main() = runBlocking {
                        println(api.user())
                    }
                """.trimIndent(),
            ),
            serves = listOf(runBlockingHoldsThread),
        ),
        Experiment(
            2,
            "run-blocking",
            description = "Корутина на main: сначала delay(1s), потом runBlocking { delay(1s) }. Пульс main — " +
                "отметка каждого кадра. На каком из двух участков пульс остановится? Предскажи и запусти.",
            serves = listOf(launchReturnsAtOnce, runBlockingHoldsThread),
        ),
        Card(
            TheoryCard(
                id = "coroutine-scope-first-look",
                title = "CoroutineScope",
                subtitle = "scope — где живёт корутина",
                definition = "Корутину запускают в scope — области, которая помнит все свои корутины. Закончился " +
                    "scope — отменены все они: то, что с потоками писали вручную, scope делает за тебя.\n" +
                    "На Android scope заводить не надо: у экрана есть `lifecycleScope`, у ViewModel — " +
                    "`viewModelScope` (чем они отличаются — позже). Их корутины идут на главном потоке.",
                analogy = "Рубильник в щитке: выключил — погасло всё, что к нему подключено.",
                code = """
                    // обе корутины — в scope экрана
                    scope.launch { show(api.user()) }
                    scope.launch { show(api.posts()) }
                    // экран закрыт — отменены обе
                """.trimIndent(),
            ),
            serves = listOf(scopeEndCancels),
        ),
        Card(
            TheoryCard(
                id = "which-start-freezes-check",
                title = "Что подвесит экран",
                subtitle = "проверь себя",
                question = "Обработчик нажатия на главном потоке, `scope` — scope экрана. Какой вариант подвесит " +
                    "экран на секунду?",
                code = """
                    // 1
                    scope.launch { delay(1_000) }
                    // 2
                    runBlocking { delay(1_000) }
                    // 3
                    scope.launch { Thread.sleep(1_000) }
                """.trimIndent(),
                definition = "2 и 3 — держат главный поток.\n" +
                    "• `runBlocking` держит главный поток, пока блок не кончится, хоть внутри и `delay`.\n" +
                    "• `Thread.sleep` — блокирующий вызов (урок ${lessonNumber("wait-or-compute")}): он держит " +
                    "поток и в корутине, а корутины scope экрана идут на главном.\n" +
                    "Не подвесит только 1: `launch` вернулся сразу, а `delay` отпускает поток.",
            ),
            serves = listOf(launchReturnsAtOnce, runBlockingHoldsThread),
        ),
    ),
)

private val coroutineCheaperThanThread = Claim(
    "корутина дешевле потока: объект в килобайты против стека до 1 МБ; тысячи корутин делят несколько " +
        "потоков",
)
private val codeTopToBottom = Claim("запросы подряд в корутине — код сверху вниз, без лесенки колбэков")

/*
 * Каркас — docs/LESSONS_PLAN.md, «Каркас по методике». Новых понятий нет: урок сводит модули 0–1. «Не держит
 * поток» и «отмена со scope» уже показаны — здесь ссылками; новое — цена и код сверху вниз.
 */
private val whyCoroutinesWin = Lesson(
    number = 6,
    id = "why-coroutines-win",
    title = "Чем корутины лучше",
    question = "Что выигрываешь, переводя код с потоков и колбэков на корутины?",
    goal = "объяснить, почему корутина дешевле потока и что она даёт коду, — и сказать, где поток всё равно нужен.",
    introduces = emptyList(),
    claims = listOf(coroutineCheaperThanThread, codeTopToBottom),
    steps = listOf(
        Card(
            TheoryCard(
                id = "why-coroutine-cheap-first-look",
                title = "Почему корутина дешёвая",
                subtitle = "объект вместо потока",
                definition = "Поток — ресурс системы: под его стек отводится до мегабайта, запуск стоит времени.\n" +
                    "Корутина — обычный объект в памяти: место остановки и локальные переменные, несколько " +
                    "килобайт.\n" +
                    "Своего потока у корутины нет, поэтому тысячи корутин делят несколько потоков.",
                analogy = "Поток — отдельный кабинет, корутина — место в опенспейсе на время работы.",
            ),
            serves = listOf(coroutineCheaperThanThread),
        ),
        Experiment(
            1,
            "threads-1000",
            description = "1000 задач ждут по 1s: сначала каждая в своём потоке, потом каждая в своей корутине. " +
                "measureCost — замер: пишет в лог, сколько прибавилось потоков и памяти. Сколько потоков понадобится " +
                "тысяче корутин? Предскажи и запусти.",
            serves = listOf(coroutineCheaperThanThread),
        ),
        Card(
            TheoryCard(
                id = "what-else-coroutines-give",
                title = "Что выигрываешь",
                subtitle = "три плюса корутин",
                definition = "• Ожидание не держит поток — опыт \"delay не блокирует\" " +
                    "(урок ${lessonNumber("what-is-coroutine")}).\n" +
                    "• Работа не переживает экран: закончился scope — корутины отменены " +
                    "(урок ${lessonNumber("how-to-start-coroutine")}).\n" +
                    "• Код читается сверху вниз. Те же три запроса, что лесенкой колбэков в уроке " +
                    "${lessonNumber("before-coroutines")}, — три строки подряд.",
                code = """
                    scope.launch {
                        val photo = api.load()
                        val text = api.caption(photo)
                        show(api.send(text))
                    }
                """.trimIndent(),
            ),
            serves = listOf(codeTopToBottom),
        ),
        Card(
            TheoryCard(
                id = "threads-or-coroutines-check",
                title = "5000 соединений",
                subtitle = "проверь себя",
                question = "Чат держит 5000 открытых соединений: каждое почти всё время ждёт сообщения. Что " +
                    "завести на каждое — поток или корутину? А если бы каждое без остановки считало?",
                definition = "Корутину: ожидание не держит поток, и 5000 корутин — десятки мегабайт. 5000 " +
                    "потоков — это 5000 стеков, до мегабайта каждый.\n" +
                    "Если считать — корутины не помогут: вычислениям нужно ядро, одновременно считают столько " +
                    "задач, сколько ядер (урок ${lessonNumber("wait-or-compute")}). Корутины делают дешёвым " +
                    "ожидание, а не вычисления.",
            ),
            serves = listOf(coroutineCheaperThanThread),
        ),
    ),
)

package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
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

/*
 * Ситуация → корутина (+ код launch) → опыт delay → suspend-функция → проверь себя.
 */
private val whatIsCoroutine = Lesson(
    number = 4,
    id = "what-is-coroutine",
    title = "Что такое корутина",
    question = "Как загрузить данные с сервера и не подвесить экран?",
    goal = "запустить загрузку с экрана корутиной и объяснить, почему поток при этом свободен.",
    introduces = listOf(Concepts.coroutine, Concepts.launch, Concepts.scope, Concepts.suspendFunction, Concepts.delay),
    magic = listOf(Concepts.coroutineName.byName()),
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
                    "`api.user()` выглядит обычным вызовом, но на ожидании ответа корутина засыпает и не держит " +
                    "поток: он рисует кадры, выполняет другое.\n" +
                    "Запускает корутину `launch` в scope — области, где она живёт. У экрана свой scope: в нём " +
                    "все задачи экрана.",
                analogy = "Закладка в книге: отложил на ожидании, вернулся на ту же страницу.",
                code = """
                    // scope экрана: все его задачи
                    screenScope.launch {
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
                    "Вызвать её можно только из корутины или другой suspend-функции.",
                analogy = "Повар поставил тесто подходить и занялся другими блюдами, а не смотрит на него час.",
                code = """
                    suspend fun user(): User {
                        delay(1_000) // поток свободен
                        return User("Аня")
                    }
                """.trimIndent(),
            ),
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
            ),
        ),
    ),
)

/*
 * Ситуация «suspend не вызвать из onClick» → два моста: launch и runBlocking → опыт: delay против runBlocking на
 * main → где runBlocking уместен → проверь себя.
 */
private val howToStartCoroutine = Lesson(
    number = 5,
    id = "how-to-start-coroutine",
    title = "Как запустить корутину",
    question = "Как вызвать suspend-функцию из обычного кода и не подвесить поток?",
    goal = "запустить корутину из обычной функции через launch и понять, почему runBlocking на экране — фриз.",
    introduces = listOf(Concepts.runBlocking),
    steps = listOf(
        Own(
            TheoryCard(
                id = "call-suspend-from-click-situation",
                title = "Из обычной функции",
                subtitle = "ситуация",
                definition = "`api.user()` — suspend-функция, а обработчик нажатия — обычная функция. Вызвать " +
                    "одну из другой напрямую компилятор не даст: suspend-функцию зовут только из корутины.\n" +
                    "Нужен мост: запустить корутину из обычного кода.",
                analogy = "В служебный лифт не войти с улицы — нужен пропуск на вахте.",
                code = """
                    fun onClick() {
                        val user = api.user() // ошибка:
                        // suspend — только из корутины
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "launch-vs-runblocking-first-look",
                title = "launch и runBlocking",
                subtitle = "два моста",
                definition = "• `scope.launch { … }` запускает корутину и сразу возвращается: поток свободен, " +
                    "корутина живёт в scope.\n" +
                    "• `runBlocking { … }` запускает и держит поток, пока корутина не закончится. `delay` " +
                    "внутри поток отпускает, а сам `runBlocking` — нет.",
                analogy = "Отдать посылку курьеру — или стоять у двери, пока её не доставят.",
                code = """
                    fun onClick() {
                        scope.launch { show(api.user()) }
                    }
                    fun main() = runBlocking {
                        println(api.user())
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            2,
            "run-blocking",
            description = "Корутина на main. Сначала delay(1 с) — пульс main идёт, поток свободен. Потом " +
                "runBlocking { delay(1 с) } — пульс стоит: runBlocking держит main, пока блок не кончится. " +
                "CoroutineName — подпись дорожки.",
        ),
        Own(
            TheoryCard(
                id = "where-runblocking-fits",
                title = "Где runBlocking уместен",
                subtitle = "мост в обычный код",
                definition = "• `fun main()` консольной программы: без него она закончится, не дождавшись " +
                    "корутин.\n" +
                    "• Старый код, который умеет только ждать, — и только на фоновом потоке.\n" +
                    "На главном потоке Android — никогда: экран замрёт так же, как от `Thread.sleep`.",
                analogy = "Ребёнок может ждать гостей у окна, а взрослым надо готовить и накрывать на стол: " +
                    "ждать может тот, у кого много времени, — у главного потока его нет.",
            ),
        ),
        Own(
            TheoryCard(
                id = "which-start-freezes-check",
                title = "Что подвесит экран",
                subtitle = "проверь себя",
                question = "Обработчик нажатия на главном потоке. Какой вариант подвесит экран на секунду?",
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
                    "• `Thread.sleep` — блокирующий вызов: корутина на главном потоке держит его всё ожидание.\n" +
                    "Не подвесит только 1: `launch` вернулся сразу, а `delay` отпускает поток.",
            ),
        ),
    ),
)

/*
 * Почему корутина дешёвая → цена потоков (опыт) → что ещё выигрываешь → чего корутины не решают.
 */
private val whyCoroutinesWin = Lesson(
    number = 6,
    id = "why-coroutines-win",
    title = "Чем корутины лучше",
    question = "Что выигрываешь, переводя код с потоков и колбэков на корутины, — и чего это не решает?",
    goal = "объяснить, чем корутины лучше потоков и колбэков, и где по-прежнему нужна осторожность.",
    introduces = listOf(Concepts.race),
    magic = listOf(Concepts.join.byName(), Concepts.coroutineScope.byName()),
    steps = listOf(
        Own(
            TheoryCard(
                id = "why-coroutine-cheap-first-look",
                title = "Почему корутина дешёвая",
                subtitle = "ожидание не занимает поток",
                definition = "Поток — ресурс системы: память под стек (около мегабайта) и время на запуск.\n" +
                    "Корутина — обычный объект: место остановки и локальные переменные, обычно сотни байт.\n" +
                    "Пока корутина ждёт, поток ей не нужен, поэтому тысячи корутин делят несколько потоков.",
                analogy = "Поток — отдельный кабинет на сотрудника, корутина — место в опенспейсе на время работы.",
            ),
        ),
        Experiment(
            1,
            "threads-1000",
            description = "1000 задач по 1 с: сначала потоками, потом корутинами — в одном запуске. measure — " +
                "замер: в логе, сколько прибавилось потоков и памяти. join — дождаться потока. coroutineScope — " +
                "\"дождаться всех корутин внутри\", разберём в уроке 9.",
        ),
        Own(
            TheoryCard(
                id = "what-else-coroutines-give",
                title = "Что ещё выигрываешь",
                subtitle = "кроме дешевизны",
                definition = "• Отмена вместе с экраном: ушёл с экрана — его scope отменяет все свои корутины, " +
                    "вручную ничего писать не надо.\n" +
                    "• Нет вложенности: запросы идут друг за другом сверху вниз, как обычный код, а не колбэк " +
                    "в колбэке.",
                analogy = "Закрыл вкладку браузера — все её загрузки остановились сами.",
                code = """
                    screenScope.launch {
                        val u = api.user()
                        show(api.orders(u))
                    } // ушёл с экрана — отмена
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "coroutines-limits-check",
                title = "Чего не решают",
                subtitle = "проверь себя",
                question = "Две корутины на главном потоке по 1000 раз прибавляют единицу к `count` (сначала 0). " +
                    "Сколько получится?",
                code = """
                    repeat(2) { scope.launch {
                        repeat(1000) {
                            val v = count
                            delay(1) // пауза
                            count = v + 1
                        }
                    } }
                """.trimIndent(),
                definition = "Около 1000, а не 2000 — это гонка, хотя поток один. На `delay` корутина отдаёт " +
                    "поток, вторая читает то же значение; обе записывают `v + 1` — прибавление пропало.\n" +
                    "Корутины упрощают ожидание и отмену, а общие данные по-прежнему надо защищать.",
                analogy = "Коробка-автомат снимает заботу о передачах, но от аварии на перекрёстке не спасает.",
            ),
        ),
    ),
)

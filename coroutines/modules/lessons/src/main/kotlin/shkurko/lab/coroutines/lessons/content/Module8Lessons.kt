package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 8 — общие данные корутин на разных потоках: где гонка и три способа её убрать. */
internal val sharedDataModule: LessonModule by lazy {
    LessonModule(
        number = 8,
        title = "Общие данные",
        subtitle = "гонки, Mutex и atomic, один поток и неизменяемые данные",
        lessons = listOf(sharedMutableState, mutexAndAtomic, confinement),
    )
}

private val raceNeedsThree = Claim(
    "`likes++` — три шага; гонке нужны данные общие, изменяемые и меняемые одновременно — убери любое, и " +
        "её нет",
)
private val checkThenActRaces = Claim(
    "«проверить и сделать» — тоже гонка: между проверкой и действием проходит чужой код",
)

/*
 * Ситуация «корзина потеряла товары» → общее изменяемое состояние → опыт: гонка на count++ → «проверить и сделать»
 * → опыт: токен четыре раза → проверь себя. Гонку на одном потоке через delay показал урок 6; здесь — между потоками.
 */
private val sharedMutableState = Lesson(
    number = 25,
    id = "shared-mutable-state",
    title = "Общее изменяемое состояние",
    question = "Когда корутины теряют обновления общих данных?",
    goal = "найти в коде гонку: общие данные, которые меняют одновременно.",
    introduces = listOf(Concepts.sharedState, Concepts.race),
    claims = listOf(raceNeedsThree, checkThenActRaces),
    steps = listOf(
        Own(
            TheoryCard(
                id = "lost-likes-situation",
                title = "Пропали лайки",
                subtitle = "ситуация",
                definition = "Лайки из ленты считаются в фоне: каждая корутина на `Dispatchers.Default` " +
                    "прибавляет к общему счётчику. Пользователь поставил 40 лайков, а счётчик показывает 31.\n" +
                    "Ошибок нет, каждая корутина отработала. Куда делись 9?",
                analogy = "Два кассира берут из одной тетради остаток, прибавляют свою выручку и записывают — " +
                    "одна выручка пропала.",
                code = """
                    var likes = 0
                    posts.forEach { post ->
                        scope.launch(Dispatchers.Default) {
                            likes++
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "shared-mutable-state-first-look",
                title = "Shared Mutable State",
                subtitle = "общее изменяемое состояние",
                definition = "`likes++` — три шага: прочитать, прибавить, записать. Две корутины на разных " +
                    "потоках читают одно и то же значение — и обе записывают `+1`.\n" +
                    "Гонка нужна тройка: данные **общие**, **изменяемые** и их меняют **одновременно** — с " +
                    "нескольких потоков или с паузой между чтением и записью. Убери любое — гонки нет.",
                analogy = "Одна тетрадь, два кассира и никакой очереди к ней.",
            ),
        ),
        Experiment(
            9,
            "race",
            description = "4 корутины на Default, каждая 10 раз прибавляет к общему счётчику. Между " +
                "\"прочитать\" и \"записать\" — 50 мс работы, соседи успевают прочитать то же значение. " +
                "Ожидаем 40, в логе — меньше. C1–C4 — подписи корутин.",
        ),
        Own(
            TheoryCard(
                id = "check-then-act",
                title = "Проверить и сделать",
                subtitle = "тоже гонка",
                definition = "Гонка — не только `++`. \"Нет токена — загрузить и сохранить\": пока первая " +
                    "корутина ждёт сеть, остальные тоже видят пустой кэш и идут за своим.\n" +
                    "Так же ломаются \"уже загружается?\", \"есть ли в списке — добавить\", \"хватает " +
                    "денег — списать\": между проверкой и действием успевает пройти чужой код.",
                analogy = "Два человека видят свободное место в кинозале и оба покупают на него билет.",
                code = """
                    suspend fun token() =
                        cached ?: load().also {
                            cached = it
                        }
                """.trimIndent(),
            ),
        ),
        Experiment(
            9,
            "token-race",
            description = "4 корутины на Default просят токен у ленивого кэша. Загрузка идёт 0,5 с, и все " +
                "четыре успевают увидеть пустой кэш — в логе 4 загрузки вместо одной. C1–C4 — подписи " +
                "корутин.",
        ),
        Own(
            TheoryCard(
                id = "is-it-race-check",
                title = "Гонка или нет",
                subtitle = "проверь себя",
                question = "Где гонка?\n" +
                    "1. Два `launch(Dispatchers.Default)` добавляют в один `mutableListOf()`.\n" +
                    "2. Две корутины на `Dispatchers.Main` делают `count++` без suspend-вызовов.\n" +
                    "3. 100 корутин на Default читают общий `val config`.",
                definition = "1. Гонка: список меняют с двух потоков — элементы теряются, бывает и падение.\n" +
                    "2. Нет: поток один, а между чтением и записью нет паузы — корутины идут по очереди.\n" +
                    "3. Нет: данные только читают, никто их не меняет.",
            ),
        ),
    ),
)

private val mutexLetsOneIn = Claim(
    "`mutex.withLock` пускает внутрь одну корутину, ждущие приостановлены и поток не держат; защищают все " +
        "шаги сразу",
)
private val atomicOneStep = Claim(
    "atomic меняет одно значение за один неделимый шаг, без ожидания; связанные поля — `Mutex`",
)

/*
 * Ситуация «synchronized не компилируется» → Mutex → опыт: Mutex против lock → atomic → опыт: AtomicInteger →
 * проверь себя: что выбрать.
 */
private val mutexAndAtomic = Lesson(
    number = 26,
    id = "mutex-and-atomic",
    title = "Mutex и atomic",
    question = "Как защитить общие данные, не блокируя поток?",
    goal = "выбрать между Mutex и atomic и поставить защиту вокруг всех шагов сразу.",
    introduces = listOf(Concepts.mutex, Concepts.atomic),
    claims = listOf(mutexLetsOneIn, atomicOneStep),
    steps = listOf(
        Own(
            TheoryCard(
                id = "synchronized-suspend-situation",
                title = "synchronized не подходит",
                subtitle = "ситуация",
                definition = "Кэш токена из урока ${lessonNumber("shared-mutable-state")} решили защитить " +
                    "`synchronized` — не компилируется: " +
                    "внутри suspend-вызов `load()`.\n" +
                    "А там, где компилируется, ждущие потоки стоят: 4 корутины на Default — и считать " +
                    "Default уже некому.",
                analogy = "Очередь в туалет поезда: стоять в проходе, пока занято, — и никуда не уйти.",
            ),
        ),
        Own(
            TheoryCard(
                id = "mutex-first-look",
                title = "Mutex",
                subtitle = "замок для корутин",
                definition = "`mutex.withLock { … }` пускает внутрь одну корутину. Остальные ждут " +
                    "приостановленными — поток свободен. Внутри можно звать suspend-функции.\n" +
                    "Защищают все шаги сразу: и проверку, и загрузку.\n" +
                    "Mutex не реентерабельный: `withLock` внутри `withLock` того же Mutex ждёт сам себя вечно.",
                analogy = "Электронная очередь: взял талон и сел — позовут, когда освободится.",
                code = """
                    val mutex = Mutex()
                    suspend fun token() = mutex.withLock {
                        cached ?: load().also {
                            cached = it
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            9,
            "mutex",
            description = "Счётчик из гонки под замком — ровно 40, но всё по очереди. «Mutex»: ждущие в " +
                "lock() приостановлены — пунктир, поток свободен. «ReentrantLock» (как synchronized): " +
                "ждущий поток стоит — штриховка. C1–C4 — подписи корутин.",
        ),
        Own(
            TheoryCard(
                id = "atomic-first-look",
                title = "Atomic",
                subtitle = "один неделимый шаг",
                definition = "`AtomicInteger.incrementAndGet()` читает, прибавляет и записывает за один шаг — " +
                    "без замка и без ожидания.\n" +
                    "`AtomicReference.updateAndGet { … }` — так же для ссылки на объект.\n" +
                    "Годится, когда состояние — одно значение. Два связанных поля (баланс и история) — уже " +
                    "Mutex: менять их надо вместе.",
                analogy = "Турникет: проход и подсчёт — одно движение, сбиться нельзя.",
                code = """
                    val likes = AtomicInteger()
                    scope.launch(Dispatchers.Default) {
                        likes.incrementAndGet()
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            9,
            "atomic",
            description = "Счётчик из гонки на AtomicInteger: incrementAndGet — один неделимый шаг. " +
                "Корутины идут параллельно, замка нет — в логе ровно 40. C1–C4 — подписи корутин.",
        ),
        Own(
            TheoryCard(
                id = "mutex-or-atomic-check",
                title = "Mutex или atomic",
                subtitle = "проверь себя",
                question = "Что поставить?\n" +
                    "1. счётчик просмотров;\n" +
                    "2. кэш токена с загрузкой из сети;\n" +
                    "3. баланс и список операций кошелька.",
                definition = "1. `AtomicInteger` — одно число.\n" +
                    "2. `Mutex`: внутри suspend-загрузка, ждущие не держат поток.\n" +
                    "3. `Mutex` вокруг обоих полей: по отдельности atomic разорвёт их — баланс уже новый, " +
                    "а операции ещё нет.",
            ),
        ),
    ),
)

private val oneThreadNoRace = Claim(
    "состояние меняют только на одном потоке — гонке неоткуда взяться: Main для экрана, " +
        "`limitedParallelism(1)` для фона",
)
private val immutableSnapshot = Claim(
    "неизменяемые данные читают с любых потоков; изменение — новая копия, читатель держит свой снимок",
)

/*
 * Ситуация «Mutex везде, а один забыли» → один поток → опыт: счётчик на своём потоке → неизменяемые данные → опыт:
 * снимок против изменяемого списка → проверь себя.
 */
private val confinement = Lesson(
    number = 27,
    id = "confinement",
    title = "Один поток и неизменяемые данные",
    question = "Как устроить данные, чтобы защищать их было не нужно?",
    goal = "менять состояние в одном месте, а наружу отдавать неизменяемые снимки.",
    introduces = listOf(Concepts.confinement),
    claims = listOf(oneThreadNoRace, immutableSnapshot),
    steps = listOf(
        Own(
            TheoryCard(
                id = "forgot-one-lock-situation",
                title = "Забыли один замок",
                subtitle = "ситуация",
                definition = "Сообщения чата лежат в `mutableListOf()`. Их добавляет сокет на IO, удаляет " +
                    "экран, перечитывает база. Каждое место обернули в Mutex — а в новом месте забыли.\n" +
                    "Экран иногда падает посреди прокрутки списка.",
                analogy = "Замки на всех дверях дома, а окно на кухне открыто.",
            ),
        ),
        Own(
            TheoryCard(
                id = "thread-confinement-first-look",
                title = "Thread Confinement",
                subtitle = "менять в одном месте",
                definition = "Состояние меняют только на одном потоке — гонке неоткуда взяться, замки не нужны.\n" +
                    "• Состояние экрана — на `Dispatchers.Main`: `withContext(Dispatchers.Main) { … }`.\n" +
                    "• Фоновое — на `Dispatchers.Default.limitedParallelism(1)` (урок " +
                    "${lessonNumber("how-many-at-once")}): по одной корутине " +
                    "за раз.\n" +
                    "Считать можно где угодно — на тот поток заходят только поменять.",
                analogy = "Тетрадь у одного бухгалтера: остальные несут ему цифры, а сами не пишут.",
            ),
        ),
        Experiment(
            9,
            "one-thread",
            description = "Счётчик меняют только на потоке \"counter\": корутины считают параллельно, а " +
                "прибавляют через withContext — короткие вставки другого цвета. В логе ровно 40. C1–C4 — " +
                "подписи корутин.",
        ),
        Own(
            TheoryCard(
                id = "immutable-data-first-look",
                title = "Immutable Data",
                subtitle = "неизменяемые данные",
                definition = "Неизменяемые данные — `List`, `data class` с `val` — можно читать с любых потоков: " +
                    "их никто не меняет.\n" +
                    "Изменение — новая копия: `messages + msg`, `state.copy(…)`. Ссылку на неё заменяют в одном " +
                    "месте, а кто читает — держит свой снимок, и посреди обхода он не поменяется.",
                analogy = "Распечатка расписания: новое повесят рядом, а твоя бумага не изменится в руках.",
                code = """
                    var messages: List<Msg> = emptyList()
                    // только на main:
                    messages = messages + msg
                """.trimIndent(),
            ),
        ),
        Experiment(
            9,
            "immutable-snapshot",
            description = "\"reader\" обходит ленту 0,6 с, \"writer\" тем временем добавляет посты. " +
                "«Изменяемый»: список меняют посреди обхода — ConcurrentModificationException 💥. " +
                "«Неизменяемый»: add кладёт новую копию, читатель дочитывает свой снимок ✓.",
        ),
        Own(
            TheoryCard(
                id = "chat-list-check",
                title = "Чат без замков",
                subtitle = "проверь себя",
                question = "Сокет на IO добавляет сообщения, экран рисует их на main. Как обойтись без Mutex?",
                code = """
                    val messages = mutableListOf<Msg>()
                    socket.onMessage { msg ->
                        messages += msg // на IO
                    }
                """.trimIndent(),
                definition = "Менять только на main и хранить неизменяемый список:\n" +
                    "`withContext(Dispatchers.Main) { messages = messages + msg }` с `var messages: List<Msg>`.\n" +
                    "Экран читает на том же потоке, где пишут, а снимок списка не поменяется у него в руках.",
            ),
        ),
    ),
)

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
 * Ситуация «пропали лайки» → общее изменяемое состояние → опыт: гонка на лайках → «проверить и сделать» → опыт: токен
 * четыре раза → проверь себя: гонка или нет, в том числе на одном потоке с паузой.
 */
private val sharedMutableState = Lesson(
    number = 24,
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
                    "прибавляет к общему счётчику. Пользователь поставил 40 лайков, а счётчик показывает 31, в " +
                    "другой раз — 27.\n" +
                    "Ошибок нет, каждая корутина отработала. Куда делись 9?",
                code = """
                    var likes = 0
                    repeat(40) {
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
                    "потоках читают одно и то же значение — и обе записывают `+1`. Это гонка (race " +
                    "condition).\n" +
                    "Гонке нужна тройка: данные **общие**, **изменяемые** и их меняют **одновременно** — с " +
                    "нескольких потоков или с паузой между чтением и записью. Убери любое — гонки нет.",
                analogy = "Два бухгалтера пишут в одну тетрадь без очереди: оба прочли 30, оба записали 31.",
            ),
            serves = listOf(raceNeedsThree),
        ),
        Experiment(
            9,
            "race",
            description = "Четыре корутины на Default, каждая 10 раз ставит лайк: читает likes, 50 мс " +
                "считает и записывает read + 1. Сколько лайков будет в итоге? Предскажи и запусти.",
            serves = listOf(raceNeedsThree),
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
                    if (token == null) { // проверить
                        token = load() // сделать
                    }
                """.trimIndent(),
            ),
            serves = listOf(checkThenActRaces),
        ),
        Experiment(
            9,
            "token-race",
            description = "Четыре корутины ленты просят токен: «нет — загрузить и сохранить». Загрузка идёт " +
                "0,5 с. Сколько раз токен загрузят? Предскажи и запусти.",
            serves = listOf(checkThenActRaces),
        ),
        Own(
            TheoryCard(
                id = "is-it-race-check",
                title = "Гонка или нет",
                subtitle = "проверь себя",
                question = "Где гонка?\n" +
                    "1. Две корутины на `Main` делают `count++`.\n" +
                    "2. Две корутины на `Main`: прочитать `count`, `delay(10)`, записать `+1`.\n" +
                    "3. 100 корутин на Default читают `val config`, его никто не меняет.\n" +
                    "4. Две корутины на Default: `if (!loading) { loading = true; load() }`.",
                definition = "1. Нет: поток один, между чтением и записью нет паузы — корутины идут по очереди.\n" +
                    "2. Гонка: на `delay` корутина отпускает поток — вторая читает то же значение.\n" +
                    "3. Нет: данные только читают.\n" +
                    "4. Гонка «проверить и сделать»: обе успевают увидеть `false` и обе грузят.",
            ),
            serves = listOf(raceNeedsThree, checkThenActRaces),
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
 * Ситуация «токен грузят четыре раза» → Mutex → опыт: Mutex против замка потоков → atomic → опыт: AtomicInteger →
 * проверь себя: что выбрать.
 */
private val mutexAndAtomic = Lesson(
    number = 25,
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
                title = "Токен грузят четыре раза",
                subtitle = "ситуация",
                definition = "Кэш токена из урока ${lessonNumber("shared-mutable-state")} грузит токен " +
                    "четыре раза. Нужен замок: пока одна корутина грузит, остальные ждут и берут готовый.\n" +
                    "Но внутри замка — suspend-вызов `load()`, и ждать будут четыре корутины на Default. " +
                    "Какой замок не займёт их потоки?",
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
                    "Замок потоков (`synchronized`, `ReentrantLock`) держит поток ждущего — с ним сравнивает " +
                    "опыт.",
                analogy = "Один ключ от примерочной: вошёл — остальные ждут на диване, а не в дверях.",
                code = """
                    val mutex = Mutex()
                    suspend fun token() = mutex.withLock {
                        token ?: load().also { token = it }
                    }
                """.trimIndent(),
            ),
            serves = listOf(mutexLetsOneIn),
        ),
        Experiment(
            9,
            "mutex",
            description = "Гонка с лайками, но чтение, счёт и запись — под замком. «Mutex»: mutex.withLock, " +
                "«ReentrantLock»: замок потоков. Сколько будет лайков? И чем на таймлайне потоков отличаются " +
                "ждущие корутины в двух шагах? Предскажи и запусти.",
            serves = listOf(mutexLetsOneIn),
        ),
        Own(
            TheoryCard(
                id = "atomic-first-look",
                title = "Atomic",
                subtitle = "один неделимый шаг",
                definition = "`AtomicInteger.incrementAndGet()` читает, прибавляет и записывает за один шаг — " +
                    "без замка и без ожидания.\n" +
                    "Годится, когда состояние — одно значение: быстрее `Mutex`, никто не ждёт. Два связанных " +
                    "поля (баланс и история) — уже Mutex: два atomic по отдельности вместе не неделимы.",
                analogy = "Турникет: проход и подсчёт — одно движение, сбиться нельзя.",
                code = """
                    val likes = AtomicInteger()
                    scope.launch(Dispatchers.Default) {
                        likes.incrementAndGet()
                    }
                """.trimIndent(),
            ),
            serves = listOf(atomicOneStep),
        ),
        Experiment(
            9,
            "atomic",
            description = "Те же четыре корутины по 10 лайков, но likes — AtomicInteger, а лайк — " +
                "incrementAndGet(). Сколько лайков будет и ждут ли корутины друг друга? Предскажи и запусти.",
            serves = listOf(atomicOneStep),
        ),
        Own(
            TheoryCard(
                id = "mutex-or-atomic-check",
                title = "Mutex или atomic",
                subtitle = "проверь себя",
                question = "Что поставить?\n" +
                    "1. счётчик просмотров поста;\n" +
                    "2. кэш токена с загрузкой из сети;\n" +
                    "3. счётчик лайков и список тех, кто лайкнул.",
                definition = "1. `AtomicInteger` — одно число.\n" +
                    "2. `Mutex`: внутри suspend-загрузка, ждущие не держат поток.\n" +
                    "3. `Mutex` вокруг обоих полей: по отдельности atomic разорвёт их — счётчик уже новый, " +
                    "а в списке ещё нет.",
            ),
            serves = listOf(mutexLetsOneIn, atomicOneStep),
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
 * Ситуация «забыли один замок» → один поток → опыт: лайки через окно в 1 поток → неизменяемые данные → опыт:
 * снимок против изменяемого списка → проверь себя: лента без замков.
 */
private val confinement = Lesson(
    number = 26,
    id = "confinement",
    title = "Один поток и неизменяемые данные",
    question = "Как устроить данные, чтобы защищать их было не нужно?",
    goal = "менять состояние в одном месте, а наружу отдавать неизменяемые снимки.",
    introduces = listOf(Concepts.confinement, Concepts.immutableData),
    claims = listOf(oneThreadNoRace, immutableSnapshot),
    steps = listOf(
        Own(
            TheoryCard(
                id = "forgot-one-lock-situation",
                title = "Забыли один замок",
                subtitle = "ситуация",
                definition = "Посты ленты лежат в `mutableListOf()`. Их добавляет загрузка на IO, удаляет " +
                    "экран, перечитывает база. Каждое место обернули в Mutex — а в новом месте забыли.\n" +
                    "Экран иногда падает посреди прокрутки ленты. Как обойтись без замков?",
            ),
        ),
        Own(
            TheoryCard(
                id = "thread-confinement-first-look",
                title = "Thread Confinement",
                subtitle = "один поток для изменений",
                definition = "Состояние меняют только на одном потоке — гонке неоткуда взяться, замки не нужны.\n" +
                    "• Состояние экрана — на `Dispatchers.Main`: `withContext(Dispatchers.Main) { … }`.\n" +
                    "• Фоновое — в окне `Dispatchers.Default.limitedParallelism(1)` (урок " +
                    "${lessonNumber("how-many-at-once")}): поток может смениться, но код идёт строго по " +
                    "одному. Внутри — без suspend-вызовов: на паузе в окно войдёт другая корутина.\n" +
                    "Считать можно где угодно — в окно заходят только поменять.",
                analogy = "Тетрадь у одного бухгалтера: остальные несут ему цифры, а сами не пишут.",
                code = """
                    val one = Dispatchers.Default
                        .limitedParallelism(1)
                    withContext(one) { likes++ }
                """.trimIndent(),
            ),
            serves = listOf(oneThreadNoRace),
        ),
        Experiment(
            9,
            "one-thread",
            description = "Корутины считают параллельно, а лайк ставят только через withContext(one) — окно " +
                "в 1 поток. Сколько лайков будет в итоге? Предскажи и запусти.",
            serves = listOf(oneThreadNoRace),
        ),
        Own(
            TheoryCard(
                id = "immutable-data-first-look",
                title = "Immutable Data",
                subtitle = "неизменяемые данные",
                definition = "Неизменяемые данные — `listOf(…)`, который никто не меняет, `data class` с `val` " +
                    "таких же полей — можно читать с любых потоков. `List` — только чтение: под ним не должен " +
                    "лежать `mutableListOf`.\n" +
                    "Изменение — новая копия: `posts + post`, `state.copy(…)`. Ссылку на неё заменяют в одном " +
                    "месте: два писателя потеряют добавление, как в уроке ${lessonNumber("shared-mutable-state")}. " +
                    "Кто читает — держит свой снимок, и посреди обхода он не поменяется.",
                analogy = "Распечатка расписания: новое повесят рядом, а твоя бумага не изменится в руках.",
                code = """
                    var posts: List<Post> = emptyList()
                    // только на main:
                    posts = posts + post
                """.trimIndent(),
            ),
            serves = listOf(immutableSnapshot),
        ),
        Experiment(
            9,
            "immutable-snapshot",
            description = "\"reader\" обходит ленту 0,6 с, \"writer\" тем временем добавляет посты. " +
                "«Изменяемый» — лента в mutableListOf, «Неизменяемый» — add кладёт новую копию списка. " +
                "Дочитает ли \"reader\" ленту в каждом шаге? Предскажи и запусти.",
            serves = listOf(immutableSnapshot),
        ),
        Own(
            TheoryCard(
                id = "feed-without-locks-check",
                title = "Лента без замков",
                subtitle = "проверь себя",
                question = "Загрузка на IO добавляет посты, экран рисует их на main. Как обойтись без Mutex?",
                code = """
                    val posts = mutableListOf<Post>()
                    loader.onPost { post ->
                        posts += post // на IO
                    }
                """.trimIndent(),
                definition = "Менять только на main и хранить неизменяемый список:\n" +
                    "`withContext(Dispatchers.Main) { posts = posts + post }` с `var posts: List<Post>`.\n" +
                    "Экран читает на том же потоке, где пишут, а снимок списка не поменяется у него в руках.",
            ),
            serves = listOf(oneThreadNoRace, immutableSnapshot),
        ),
    ),
)

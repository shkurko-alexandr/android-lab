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
    "гонка — общие изменяемые данные, которые меняют одновременно: с разных потоков или с паузой между " +
        "чтением и записью",
)
private val checkThenActRaces = Claim(
    "«проверить и сделать» — тоже гонка: между проверкой и действием проходит чужой код",
)

/*
 * Ситуация «готово 37 из 40» → гонка → опыт: гонка на счётчике → «проверить и сделать» → опыт: токен четыре раза,
 * на одном потоке → проверь себя: гонка или нет.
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
                id = "lost-updates-situation",
                title = "Готово 37 из 40",
                subtitle = "ситуация",
                definition = "Редактор фото применяет фильтр ко всем 40 снимкам альбома. Чтобы было быстрее, " +
                    "каждый снимок обрабатывает своя корутина на `Dispatchers.Default`. После фильтра корутина " +
                    "прибавляет единицу к общему счётчику `done`.\n" +
                    "Прогресс доходит до «готово 37 из 40» и дальше не двигается, в другой раз — до 38. Ошибок " +
                    "нет, все 40 корутин отработали. Куда пропали обновления счётчика?",
                code = """
                    var done = 0
                    photos.forEach { photo ->
                        scope.launch(Dispatchers.Default) {
                            applyFilter(photo)
                            done++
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
                definition = "Корутины на `Dispatchers.Default` идут на разных потоках одновременно, поэтому " +
                    "общий счётчик они могут испортить: `done++` — не одно действие, а три: прочитать, прибавить " +
                    "единицу, записать. Две корутины читают `done` в один момент, и обе видят 30. Обе " +
                    "записывают 31 — одна единица пропала. Это гонка (race condition).\n" +
                    "На одном потоке корутины идут по очереди, и `done++` никто не прервёт. Но пауза между " +
                    "чтением и записью, например запрос в сеть, отпускает поток к другой корутине — и гонка " +
                    "возвращается.\n" +
                    "Гонке нужны три условия: данные общие, их меняют, и меняют одновременно. Чтобы гонки не " +
                    "было, хватит убрать одно: свой счётчик у каждой корутины, только чтение или один поток без " +
                    "пауз. Как это сделать в коде — в следующих двух уроках.",
            ),
            serves = listOf(raceNeedsThree),
        ),
        Experiment(9, "race", serves = listOf(raceNeedsThree)),
        Own(
            TheoryCard(
                id = "check-then-act",
                title = "Проверить и сделать",
                subtitle = "гонка без счётчика",
                definition = "Гонка бывает и без `++`. Каждой отправке фото нужен токен сервера, и функция " +
                    "`token()` берёт его из кэша: токена нет — загрузить и сохранить. Пока первая корутина ждёт " +
                    "ответ сервера, токен ещё не сохранён. Остальные видят пустой кэш и тоже идут за токеном.\n" +
                    "Так же ломаются «нет в списке — добавить» и «хватает денег — списать». " +
                    "Между проверкой и действием успевает пройти чужой код.",
                analogy = "Два зрителя в разных кассах видят одно свободное место и оба покупают на него билет.",
                code = """
                    var saved: String? = null
                    suspend fun token(): String {
                        saved?.let { return it } // проверка
                        val fresh = api.token() // в сеть
                        saved = fresh // сохранить
                        return fresh
                    }
                """.trimIndent(),
            ),
            serves = listOf(checkThenActRaces),
        ),
        Experiment(9, "token-race", serves = listOf(checkThenActRaces)),
        Own(
            TheoryCard(
                id = "is-it-race-check",
                title = "Гонка или нет",
                subtitle = "проверь себя",
                question = "Где гонка?\n" +
                    "1. Две корутины на `Main` делают `count++`.\n" +
                    "2. Две корутины на `Main`: прочитать `count`, `delay(10)`, записать `+1`.\n" +
                    "3. 100 корутин на Default читают `val config`, его никто не меняет.\n" +
                    "4. Две корутины на Default: если `loading` ещё `false` — поставить `true` и грузить.",
                definition = "1. Нет: поток один, и между чтением и записью нет паузы — корутины идут по " +
                    "очереди.\n" +
                    "2. Гонка: на `delay` корутина отпускает поток, и вторая читает то же значение.\n" +
                    "3. Нет: данные только читают.\n" +
                    "4. Гонка «проверить и сделать»: обе успевают увидеть `false`, и обе грузят.",
            ),
            serves = listOf(raceNeedsThree, checkThenActRaces),
        ),
    ),
)

private val mutexLetsOneIn = Claim(
    "`mutex.withLock` пускает внутрь одну корутину, а ждущие приостановлены и поток не держат",
)
private val atomicOneStep = Claim(
    "atomic меняет одно значение одним неделимым шагом, без замка и без ожидания",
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
                definition = "Четыре отправки фото стартуют разом, и каждой нужен токен сервера. Пока первая " +
                    "корутина ждёт ответ, кэш токена пуст — и остальные три тоже идут на сервер.\n" +
                    "Нужно, чтобы за токеном сходила одна корутина, а остальные подождали и взяли готовый. Но " +
                    "ждать придётся, пока сервер отвечает, — полсекунды и дольше. Как ждать, не занимая поток?",
                code = """
                    suspend fun token(): String {
                        saved?.let { return it } // проверка
                        val fresh = api.token() // в сеть
                        saved = fresh // сохранить
                        return fresh
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "mutex-first-look",
                title = "Mutex",
                subtitle = "замок для корутин",
                definition = "Чтобы за токеном сходила одна корутина, нужен замок для корутин — `Mutex`. " +
                    "Внутрь `mutex.withLock { … }` проходит одна корутина. Остальные ждут у входа " +
                    "приостановленными, как на `delay`: поток свободен и делает другую работу.\n" +
                    "Замок ставят вокруг всех шагов сразу — и проверки, и загрузки. Тогда вторая корутина " +
                    "войдёт, когда токен уже сохранён, и возьмёт готовый.\n" +
                    "В Java есть и замки потоков — `synchronized` и `ReentrantLock`. На них ждущий поток стоит и " +
                    "ничего не делает: четыре ждущие корутины займут четыре потока `Default`.",
                code = """
                    val mutex = Mutex()
                    suspend fun token(): String =
                        mutex.withLock {
                            saved ?: api.token()
                                .also { saved = it }
                        }
                """.trimIndent(),
            ),
            serves = listOf(mutexLetsOneIn),
        ),
        Experiment(9, "mutex", serves = listOf(mutexLetsOneIn)),
        Own(
            TheoryCard(
                id = "atomic-first-look",
                title = "Atomic",
                subtitle = "один неделимый шаг",
                definition = "Для одного числа замок — лишнее. `AtomicInteger` прибавляет единицу одним " +
                    "неделимым шагом: чтение, прибавление и запись не разорвать. Никто никого не ждёт, поэтому " +
                    "atomic быстрее `Mutex`.\n" +
                    "Граница: atomic защищает одно значение. Два связанных поля — счётчик готовых фото и их " +
                    "список — двумя atomic не защитить: между двумя изменениями успеет пройти чужой код. Для " +
                    "них — `Mutex` вокруг обоих.",
                analogy = "Турникет: проход и подсчёт — одно движение, сбиться нельзя.",
                code = """
                    val done = AtomicInteger()
                    scope.launch(Dispatchers.Default) {
                        applyFilter(photo)
                        done.incrementAndGet()
                    }
                """.trimIndent(),
            ),
            serves = listOf(atomicOneStep),
        ),
        Experiment(9, "atomic", serves = listOf(atomicOneStep)),
        Own(
            TheoryCard(
                id = "mutex-or-atomic-check",
                title = "Mutex или atomic",
                subtitle = "проверь себя",
                question = "Что поставить?\n" +
                    "1. Счётчик просмотров поста.\n" +
                    "2. Кэш токена с загрузкой из сети.\n" +
                    "3. Счётчик лайков и список тех, кто лайкнул.",
                definition = "1. `AtomicInteger`: это одно число.\n" +
                    "2. `Mutex`: внутри suspend-загрузка, а ждущие не должны держать поток.\n" +
                    "3. `Mutex` вокруг обоих полей. Два atomic по отдельности разорвут их: счётчик уже новый, " +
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
    "неизменяемые данные читают с любых потоков: изменение кладёт новую копию, а читатель держит свой снимок",
)

/*
 * Ситуация «забыли один замок» → один поток → опыт: счётчик через диспетчер с одним местом → неизменяемые данные →
 * опыт: снимок против изменяемого списка → проверь себя: лента без замков.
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
                definition = "Лента новостей хранит посты в `mutableListOf()`. Посты добавляет загрузка на IO, " +
                    "удаляет экран, обновляет база. Каждое такое место обернули в `Mutex`, а в новом месте " +
                    "замок забыли.\n" +
                    "Теперь экран иногда падает посреди прокрутки: список поменяли, пока экран его обходил. " +
                    "Замок легко забыть в любом новом месте. Можно ли устроить данные так, чтобы замки были не " +
                    "нужны?",
            ),
        ),
        Own(
            TheoryCard(
                id = "thread-confinement-first-look",
                title = "Thread Confinement",
                subtitle = "все изменения на одном потоке",
                definition = "Вместо замка на каждое место договариваются: состояние меняют только в одном " +
                    "месте, по очереди. Тогда гонке неоткуда взяться.\n" +
                    "Состояние экрана меняют на главном потоке — он один. Для фона есть диспетчер, который " +
                    "пускает одну корутину за раз: `limitedParallelism` с числом 1 (урок " +
                    "${lessonNumber("how-many-at-once")}). Поток под ним может меняться, но для гонки важно " +
                    "другое: двух корутин внутри разом не будет.\n" +
                    "Граница: внутри — без пауз. На suspend-вызове корутина отпустит место, другая войдёт и " +
                    "поменяет данные посреди чужого изменения — гонка вернётся.",
                code = """
                    val single = Dispatchers.Default
                        .limitedParallelism(1)
                    applyFilter(photo) // где угодно
                    withContext(single) { done++ }
                """.trimIndent(),
            ),
            serves = listOf(oneThreadNoRace),
        ),
        Experiment(9, "one-thread", serves = listOf(oneThreadNoRace)),
        Own(
            TheoryCard(
                id = "immutable-data-first-look",
                title = "Immutable Data",
                subtitle = "неизменяемые данные",
                definition = "Неизменяемые данные читают с любых потоков без замков: их никто не поменяет " +
                    "посреди чтения. Это `listOf(…)` и `data class`, у которого все поля `val` и тоже неизменяемые. " +
                    "Тип `List` сам по себе не " +
                    "гарантия: за ним может лежать `mutableListOf`.\n" +
                    "Изменение — новая копия: `posts + post`, `state.copy(…)`. Старый список не меняется, и кто " +
                    "его читает, дочитает до конца.\n" +
                    "Граница: ссылку на копию меняют в одном месте. Два писателя разом потеряют добавление, как " +
                    "счётчик терял единицы.",
                analogy = "Распечатка расписания: новое повесят рядом, а твоя бумага не изменится в руках.",
                code = """
                    var posts: List<Post> = emptyList()
                    // только на главном потоке:
                    posts = posts + post
                """.trimIndent(),
            ),
            serves = listOf(immutableSnapshot),
        ),
        Experiment(9, "immutable-snapshot", serves = listOf(immutableSnapshot)),
        Own(
            TheoryCard(
                id = "feed-without-locks-check",
                title = "Лента без замков",
                subtitle = "проверь себя",
                question = "Загрузка на IO добавляет посты, экран рисует их на главном потоке. Как обойтись " +
                    "без `Mutex`?",
                code = """
                    val posts = mutableListOf<Post>()
                    loader.onPost { post ->
                        posts += post // на IO
                    }
                """.trimIndent(),
                definition = "Хранить неизменяемый список и менять его только на главном потоке. Колбэк " +
                    "загрузки сам список не трогает: он запускает `launch` на `Dispatchers.Main`, и там кладут " +
                    "новую копию `posts + post`.\n" +
                    "Экран читает на том же потоке, где пишут, а его снимок списка не поменяется посреди " +
                    "отрисовки.",
            ),
            serves = listOf(oneThreadNoRace, immutableSnapshot),
        ),
    ),
)

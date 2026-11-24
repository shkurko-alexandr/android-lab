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

private val raceLosesUpdates = Claim(
    "гонка — корутины одновременно меняют общие данные, и обновления пропадают без ошибок: `count++` — три шага",
)
private val readPauseWrite = Claim(
    "у гонки одна схема «прочитать → пауза → записать», даже на одном потоке, и «проверить и сделать» — её " +
        "частый случай",
)

/*
 * Ситуация «готово 37 из 40» → гонка → опыт: гонка на счётчике → схема гонки и «проверить и сделать» → опыт: токен
 * четыре раза, на одном потоке → проверь себя: гонка или нет.
 */
private val sharedMutableState = Lesson(
    number = 24,
    id = "shared-mutable-state",
    title = "Общее изменяемое состояние",
    question = "Когда корутины теряют обновления общих данных?",
    goal = "найти в коде гонку: общие данные, которые меняют одновременно.",
    introduces = listOf(Concepts.sharedState, Concepts.race),
    claims = listOf(raceLosesUpdates, readPauseWrite),
    steps = listOf(
        Own(
            TheoryCard(
                id = "lost-updates-situation",
                title = "Готово 37 из 40",
                subtitle = "ситуация",
                definition = "Редактор фото применяет фильтр ко всем 40 снимкам альбома. Чтобы было быстрее, " +
                    "каждый снимок обрабатывает своя корутина на `Dispatchers.Default`. После фильтра корутина " +
                    "прибавляет единицу к общему счётчику `count`.\n" +
                    "Прогресс доходит до «готово 37 из 40» и дальше не двигается, в другой раз — до 38. " +
                    "Приложение не падает, все 40 корутин отработали. Куда пропали обновления счётчика?",
                code = """
                    var count = 0
                    photos.forEach { photo ->
                        scope.launch(Dispatchers.Default) {
                            applyFilter(photo)
                            count++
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
                definition = "Гонка (race condition) — это когда корутины одновременно меняют общие данные, и " +
                    "часть изменений пропадает. Приложение не падает, каждая корутина отработала — а итог " +
                    "неверный.\n" +
                    "`count++` выглядит как одна операция, но на самом деле их " +
                    "три: чтение, вычисление суммы и запись. Корутины на `Dispatchers.Default` идут на разных " +
                    "потоках по-настоящему одновременно. Две из них читают `count` в один момент, и обе видят " +
                    "30. Обе записывают 31 — одна единица пропала.\n" +
                    "В этом уроке разбираем, откуда берётся гонка. Как от неё защититься — в следующих двух " +
                    "уроках.",
            ),
            serves = listOf(raceLosesUpdates),
        ),
        Experiment(9, "race", serves = listOf(raceLosesUpdates)),
        Own(
            TheoryCard(
                id = "check-then-act",
                title = "Схема гонки",
                subtitle = "прочитать → пауза → записать",
                definition = "У любой гонки одна схема: корутина прочитала общие данные, потом была пауза, " +
                    "потом она записала результат по прочитанному. За паузу другая корутина успевает поменять те " +
                    "же данные, и запись опирается на устаревшее. Пауза бывает и на одном потоке: на " +
                    "suspend-вызове поток уходит к другой корутине.\n" +
                    "`count++` — частный случай. Другой частый — «проверить и сделать». Например, кэш токена: " +
                    "токена нет — идём на сервер. Пока ждём ответ, другие корутины видят тот же пустой кэш и " +
                    "тоже идут на сервер.",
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
            serves = listOf(readPauseWrite),
        ),
        Experiment(9, "token-race", serves = listOf(readPauseWrite)),
        Own(
            TheoryCard(
                id = "is-it-race-check",
                title = "Гонка или нет",
                subtitle = "проверь себя",
                question = "Где гонка?\n" +
                    "1. Две корутины на `Main`: `count++`.\n" +
                    "2. Две корутины на `Main`: прочитать `count`, `delay(10)`, записать `+1`.\n" +
                    "3. Сто корутин на Default читают `config`. Его никто не меняет.\n" +
                    "4. Две корутины на Default: если `loading` ещё `false` — поставить `true` и грузить.",
                definition = "1. ✅ Нет гонки: поток один, и между чтением и записью нет паузы — корутины идут " +
                    "по очереди.\n" +
                    "2. ❌ Гонка: на `delay` корутина отпускает поток, и вторая читает то же значение.\n" +
                    "3. ✅ Нет гонки: данные только читают.\n" +
                    "4. ❌ Гонка «проверить и сделать»: обе успевают увидеть `false`, и обе грузят.",
            ),
            serves = listOf(raceLosesUpdates, readPauseWrite),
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
 * Ситуация «две гонки из урока 24» → atomic → опыт: стресс-тест на AtomicInteger → Mutex (atomic не покрывает
 * «проверить и загрузить») → опыт: токен под Mutex, тот же, что «Токен четыре раза» → проверь себя: что выбрать.
 * Порядок как в уроке 24: сначала счётчик, потом токен.
 */
private val mutexAndAtomic = Lesson(
    number = 25,
    id = "mutex-and-atomic",
    title = "Atomic и Mutex",
    question = "Как защитить общие данные, не блокируя поток?",
    goal = "выбрать между atomic и Mutex и поставить защиту вокруг всех шагов сразу.",
    introduces = listOf(Concepts.atomic, Concepts.mutex),
    claims = listOf(atomicOneStep, mutexLetsOneIn),
    steps = listOf(
        Own(
            TheoryCard(
                id = "synchronized-suspend-situation",
                title = "Две гонки",
                subtitle = "ситуация",
                definition = "В прошлом уроке сломались два места. Стресс-тест счётчика теряет прибавления: из " +
                    "4 000 000 доходит меньше. Кэш токена отправляет на сервер четыре запроса вместо одного.\n" +
                    "Нужна защита, при которой корутины не теряют чужие изменения. И пока одна корутина ждёт " +
                    "сервер, остальные не должны держать поток. Чем починить каждое место?",
                code = """
                    count++ // теряет прибавления
                    if (saved == null) { // 4 запроса
                        saved = api.token()
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "atomic-first-look",
                title = "Atomic",
                subtitle = "один неделимый шаг",
                definition = "Счётчику замок не нужен. `AtomicInteger` прибавляет единицу одним неделимым " +
                    "шагом: чтение, прибавление и запись не разорвать. Никто никого не ждёт.\n" +
                    "Граница: atomic защищает одно значение и одну короткую операцию. «Проверить и загрузить " +
                    "токен» так не сделать: между проверкой и сохранением идёт запрос в сеть. Два связанных поля " +
                    "двумя atomic тоже не защитить.",
                analogy = "Турникет: проход и подсчёт — одно движение, сбиться нельзя.",
                code = """
                    val count = AtomicInteger()
                    scope.launch(Dispatchers.Default) {
                        applyFilter(photo)
                        count.incrementAndGet()
                    }
                """.trimIndent(),
            ),
            serves = listOf(atomicOneStep),
        ),
        Experiment(9, "atomic", serves = listOf(atomicOneStep)),
        Own(
            TheoryCard(
                id = "mutex-first-look",
                title = "Mutex",
                subtitle = "замок для корутин",
                definition = "Для кэша токена нужен замок для корутин — `Mutex`. В `withLock { … }` корутины " +
                    "входят по одной. Остальные ждут у входа приостановленными, как на `delay`: поток свободен и " +
                    "делает другую работу.\n" +
                    "Замок ставят вокруг всех шагов сразу — и проверки, и загрузки. Тогда вторая корутина " +
                    "войдёт, когда токен уже сохранён, и возьмёт готовый.\n" +
                    "В Kotlin есть и `synchronized`, но это замок для потоков, а не для корутин. Ждущий поток " +
                    "на нём стоит без дела, а suspend-функцию внутри не вызвать — код не скомпилируется.",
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
                id = "mutex-or-atomic-check",
                title = "Atomic или Mutex",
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
            serves = listOf(atomicOneStep, mutexLetsOneIn),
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
 * опыт: настройки с сервера, изменяемые против неизменяемых → проверь себя: сессия без замков.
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
                title = "Ширина новая, высота старая",
                subtitle = "ситуация",
                definition = "Фото перед отправкой сжимают по настройкам с сервера: ширине и высоте. Отправки " +
                    "читают настройки на Default, а обновление меняет поля по одному. Замок поставили везде, где " +
                    "читают настройки, а в новом месте забыли.\n" +
                    "Теперь фото иногда уходит размером 1920×720: ширина новая, высота старая. Замок легко " +
                    "забыть в любом новом месте. Можно ли устроить данные так, чтобы замки были не нужны?",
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
                    "пускает одну корутину за раз: `limitedParallelism` с числом 1. Поток под ним может " +
                    "смениться, но двух корутин внутри разом не будет.\n" +
                    "Граница: внутри — без пауз. На suspend-вызове корутина отпустит место, и другая войдёт " +
                    "посреди её изменения.",
                code = """
                    val single = Dispatchers.Default
                        .limitedParallelism(1)
                    applyFilter(photo) // где угодно
                    withContext(single) { count++ }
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
                definition = "Неизменяемый объект никто не меняет, поэтому его читают с любых потоков без " +
                    "замков. Вместо правки полей кладут новый объект целиком, для списка — `list + item`. Кто " +
                    "взял старый объект, прочитает его целым.\n" +
                    "Новый объект кладут в одном месте, по очереди, как в прошлой карточке. Подробнее — «На " +
                    "практике», тема «Синхронизация».",
                analogy = "Распечатка расписания: новое повесят рядом, а твоя бумага не изменится в руках.",
                code = """
                    data class PhotoSize(
                        val width: Int,
                        val height: Int,
                    )
                    settings = PhotoSize(1280, 720)
                    val s = settings // свой снимок
                """.trimIndent(),
            ),
            serves = listOf(immutableSnapshot),
        ),
        Experiment(9, "immutable-snapshot", serves = listOf(immutableSnapshot)),
        Own(
            TheoryCard(
                id = "session-without-locks-check",
                title = "Сессия без замков",
                subtitle = "проверь себя",
                question = "Вход в аккаунт на IO меняет оба поля сессии, а запросы на Default читают их. Где " +
                    "здесь гонка и как её убрать без замков?",
                code = """
                    class Session {
                        var userId = ""
                        var token = ""
                    }
                    // вход на IO:
                    session.userId = user.id
                    session.token = user.token
                """.trimIndent(),
                definition = "Гонка: запрос может взять новый `userId` со старым токеном, и сервер ответит " +
                    "ошибкой.\n" +
                    "Убрать: сделать сессию неизменяемой, `data class` с полями `val`. Вход кладёт новую " +
                    "сессию целиком, а запрос один раз берёт `val s = session`: оба поля из одной сессии.",
            ),
            serves = listOf(immutableSnapshot),
        ),
    ),
)

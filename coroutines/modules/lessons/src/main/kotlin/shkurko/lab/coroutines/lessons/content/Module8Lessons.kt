package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.experiments.shared.sharedStateExperiments
import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Card
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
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
        Card(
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
        Card(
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
        Experiment(sharedStateExperiments, "race", serves = listOf(raceLosesUpdates)),
        Card(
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
        Experiment(sharedStateExperiments, "token-race", serves = listOf(readPauseWrite)),
        Card(
            TheoryCard(
                id = "is-it-race-check",
                title = "Где возникнет гонка?",
                subtitle = "проверь себя",
                question = "1. Две корутины на `Main`: `count++`.\n" +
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
        Card(
            TheoryCard(
                id = "synchronized-suspend-situation",
                title = "Две гонки",
                subtitle = "ситуация",
                definition = "В прошлом уроке сломались два места. Стресс-тест счётчика теряет прибавления: из " +
                    "4 000 000 доходит меньше. Кэш токена отправляет на сервер четыре запроса вместо одного.\n" +
                    "Нужна защита, при которой корутины не теряют чужие изменения. И пока одна корутина ждёт " +
                    "сервер, остальные не должны держать поток. Чем починить каждое место?",
            ),
        ),
        Card(
            TheoryCard(
                id = "atomic-first-look",
                title = "Atomic",
                subtitle = "одна команда процессора",
                definition = "Счётчику замок не нужен. У процессора есть команда «сравнить и заменить»: " +
                    "записать новое значение, только если там всё ещё старое.\n" +
                    "На ней устроен `incrementAndGet()`: не совпало — кто-то успел раньше, перечитать и повторить.\n" +
                    "Atomic годится для одного значения и короткой операции: запрос в сеть по кругу не повторяют.",
                analogy = "Бронь места в кино: касса разом проверяет, что место свободно, и бронирует. Заняли — " +
                    "выбираешь другое.",
                code = """
                    // так устроен incrementAndGet()
                    do {
                        val old = count.get()
                        val new = old + 1
                    } while (!count.compareAndSet(old, new))
                """.trimIndent(),
            ),
            serves = listOf(atomicOneStep),
        ),
        Experiment(sharedStateExperiments, "atomic", serves = listOf(atomicOneStep)),
        Card(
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
        Experiment(sharedStateExperiments, "mutex", serves = listOf(mutexLetsOneIn)),
        Card(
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
 * опыт: смена валюты, изменяемая цена против неизменяемой → проверь себя: корзина без замков.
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
        Card(
            TheoryCard(
                id = "forgot-one-lock-situation",
                title = "9000 долларов",
                subtitle = "ситуация",
                definition = "Корзина хранит цену двумя полями: суммой и валютой. Пользователь выбрал " +
                    "доллары. Валюта меняется сразу, а сумма — когда придёт курс.\n" +
                    "Пока курс грузится, на экране «9000\u00A0$» вместо «9000\u00A0₽». Можно закрыть замком и " +
                    "пересчёт, и каждое чтение цены. Но замок легко забыть в новом месте. Можно ли устроить " +
                    "данные так, чтобы замки были не нужны?",
            ),
        ),
        Card(
            TheoryCard(
                id = "thread-confinement-first-look",
                title = "Thread Confinement",
                subtitle = "все изменения на одном потоке",
                definition = "Вместо замка на каждое место договариваются: состояние меняют только в одном " +
                    "месте, по очереди. Тогда гонке неоткуда взяться.\n" +
                    "Состояние экрана меняют на главном потоке — он один. Для фона есть диспетчер " +
                    "`limitedParallelism(1)`: он пускает одну корутину за раз. Поток под ним может смениться, но " +
                    "двух корутин внутри разом не будет.\n" +
                    "Но внутри — без suspend-вызовов. На `api.token()` корутина освободит место, войдёт " +
                    "другая и увидит изменение наполовину. Если посреди изменения нужна сеть — это работа для " +
                    "`Mutex`.",
                code = """
                    val single = Dispatchers.Default
                        .limitedParallelism(1)
                    applyFilter(photo) // где угодно
                    withContext(single) { count++ }
                """.trimIndent(),
            ),
            serves = listOf(oneThreadNoRace),
        ),
        Experiment(sharedStateExperiments, "one-thread", serves = listOf(oneThreadNoRace)),
        Card(
            TheoryCard(
                id = "immutable-data-first-look",
                title = "Immutable Data",
                subtitle = "неизменяемые данные",
                definition = "Неизменяемый объект никто не меняет, поэтому его читают с любых потоков без " +
                    "замков. Поля не правят по одному: новый объект готовят целиком и кладут одним присваиванием, " +
                    "для списка — `list + item`. Кто взял старый объект, прочитает его целым.\n" +
                    "Кладут в одном месте, по очереди, как в прошлой карточке. Подробнее — «На практике», тема " +
                    "«Синхронизация».",
                analogy = "Распечатка расписания: новое повесят рядом, а твоя бумага не изменится в руках.",
                code = """
                    data class Price(
                        val amount: Int,
                        val currency: String,
                    )
                    val rate = api.rate() // сначала курс
                    price = Price(9_000 / rate, "$")
                """.trimIndent(),
            ),
            serves = listOf(immutableSnapshot),
        ),
        Experiment(sharedStateExperiments, "immutable-snapshot", serves = listOf(immutableSnapshot)),
        Card(
            TheoryCard(
                id = "cart-without-locks-check",
                title = "Корзина без замков",
                subtitle = "проверь себя",
                question = "Добавление товара на фоне меняет оба поля корзины по одному, а экран читает их. Что " +
                    "может показать экран и как это убрать без замков?",
                code = """
                    class Cart {
                        var count = 0
                        var total = 0
                    }
                    // добавить товар, на фоне:
                    cart.count += 1
                    cart.total += item.price
                """.trimIndent(),
                definition = "Экран может показать «3 товара на 200\u00A0₽»: количество уже новое, а сумма ещё " +
                    "старая.\n" +
                    "Убрать: сделать корзину неизменяемой, `data class` с полями `val`. Добавление готовит " +
                    "новую корзину и кладёт её одним присваиванием, а экран один раз берёт `val c = cart`.",
            ),
            serves = listOf(immutableSnapshot),
        ),
    ),
)

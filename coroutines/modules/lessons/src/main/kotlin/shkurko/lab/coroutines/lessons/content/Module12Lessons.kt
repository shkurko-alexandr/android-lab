package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 12 — корутины и Flow на экране Android: жизненный цикл и фича целиком. */
internal val androidModule: LessonModule by lazy {
    LessonModule(
        number = 12,
        title = "Android",
        subtitle = "жизненный цикл, поворот, мини-фича «поиск»",
        lessons = listOf(lifecycleLesson, searchFeature),
    )
}

/*
 * Ситуация «свернул, а сбор идёт» → repeatOnLifecycle → опыт: свернуть приложение → опыт: поворот и
 * WhileSubscribed(5000) → проверь себя. Механика WhileSubscribed — урок 36, здесь только опыт на настоящем повороте.
 */
private val lifecycleLesson = Lesson(
    number = 41,
    id = "lifecycle-collect",
    title = "Жизненный цикл",
    question = "Как собирать flow на экране, чтобы он не работал в фоне и не перезапускался при повороте?",
    goal = "собирать flow через repeatOnLifecycle и держать источник во ViewModel через stateIn с " +
        "WhileSubscribed(5000).",
    introduces = listOf(Concepts.repeatOnLifecycle),
    steps = listOf(
        Own(
            TheoryCard(
                id = "collects-in-background-situation",
                title = "Свернул, а сбор идёт",
                subtitle = "ситуация",
                definition = "Экран тренировки показывает пульс с часов по Bluetooth: он собирает flow замеров " +
                    "в `lifecycleScope`. Человек свернул приложение, чтобы ответить на сообщение. Экран никто не " +
                    "видит, а сбор идёт: Bluetooth работает, батарея тает.\n" +
                    "Причина в том, что `lifecycleScope` отменяется, только когда экран уничтожен. Свёрнутый " +
                    "экран ещё жив, поэтому живёт и корутина сбора.",
                analogy = "Ушёл из дома и оставил телевизор включённым: смотреть некому, а счёт идёт.",
                code = """
                    lifecycleScope.launch {
                        vm.pulse.collect {
                            show(it)
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "repeat-on-lifecycle-first-look",
                title = "repeatOnLifecycle(state) { }",
                subtitle = "собирать, пока экран виден",
                definition = "Чтобы сбор шёл, только пока экран видно, `collect` оборачивают в " +
                    "`repeatOnLifecycle`. Видимый экран — в состоянии `STARTED`. Свернули приложение или открыли " +
                    "сверху другой экран — он уходит в `STOPPED`, и блок отменяется. Вернулся — блок запускается " +
                    "заново.\n" +
                    "Отменить блок — значит отменить его корутину: `collect` прерывается, flow замеров " +
                    "закрывается, подключение к часам отключается.",
                analogy = "Лампочка в холодильнике: горит, только пока открыта дверь.",
                code = """
                    lifecycleScope.launch {
                        repeatOnLifecycle(STARTED) {
                            vm.pulse.collect {
                                show(it)
                            }
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(17, "repeat-on-lifecycle"),
        Experiment(17, "state-in-rotation"),
        Own(
            TheoryCard(
                id = "collect-in-on-start-check",
                title = "Сбор в onStart",
                subtitle = "проверь себя",
                question = "Что не так с этим кодом?",
                code = """
                    override fun onStart() {
                        super.onStart()
                        lifecycleScope.launch {
                            vm.pulse.collect { show(it) }
                        }
                    }
                """.trimIndent(),
                definition = "Каждый возврат в приложение вызывает `onStart` и запускает ещё один сбор, а " +
                    "старые корутины живы: `lifecycleScope` отменяется, только когда экран уничтожен. Свернул и " +
                    "вернулся три раза — пульс собирают четыре корутины, и все работают даже в свёрнутом " +
                    "приложении. Нужен один `repeatOnLifecycle` в `onCreate`.\n" +
                    "В старом коде встречается `launchWhenStarted`. Он приостанавливал сбор, но не отменял: flow " +
                    "не закрывался, и подключение работало в фоне. Поэтому его объявили устаревшим.",
            ),
        ),
    ),
)

/*
 * Ситуация «требования к поиску» → опыт: быстрый набор → состояние экрана через combine и stateIn → опыт → ошибка
 * одного запроса → опыт: catch снаружи и внутри → проверь себя: собрать цепочку. Новых понятий нет — урок собирает
 * модули 9–12 в одну фичу.
 */
private val searchFeature = Lesson(
    number = 42,
    id = "search-feature",
    title = "Мини-фича «поиск»",
    question = "Как собрать поиск из операторов Flow, чтобы он был быстрым, не путал ответы и переживал ошибки?",
    goal = "собрать цепочку поиска во ViewModel: debounce, flatMapLatest, catch внутри, stateIn.",
    introduces = emptyList(),
    steps = listOf(
        Own(
            TheoryCard(
                id = "search-requirements-situation",
                title = "Требования к поиску",
                subtitle = "ситуация",
                definition = "Приложение со статьями, экран поиска: человек набирает слово, под полем появляются " +
                    "статьи. Что нужно от поиска:\n" +
                    "1. не слать запрос на каждую букву;\n" +
                    "2. ответ на старый запрос не перетирает новый;\n" +
                    "3. экран рисует одно состояние: текст, спиннер, результаты;\n" +
                    "4. ошибка одного запроса не ломает следующий.\n" +
                    "Для каждого пункта есть оператор из прошлых уроков. Здесь соберём их в одну цепочку во " +
                    "ViewModel.",
            ),
        ),
        Experiment(18, "fast-typing"),
        Own(
            TheoryCard(
                id = "search-ui-state",
                title = "Одно состояние экрана",
                subtitle = "combine и stateIn",
                definition = "Экран поиска рисует текст, спиннер, статьи и ошибку. Если отдать их разными flow, " +
                    "они будут меняться вразнобой, и экран на миг покажет спиннер рядом со старыми статьями. " +
                    "Поэтому ViewModel отдаёт одно состояние — `SearchState`.\n" +
                    "Текст запроса лежит в `MutableStateFlow`, ответы — цепочка операторов по тексту " +
                    "запроса. `combine` собирает " +
                    "новое состояние при каждом изменении любого из них, а `stateIn` держит последнее для " +
                    "экрана. Экран только рисует состояние и передаёт ввод в ViewModel.",
                code = """
                    combine(query, answers) { q, a ->
                        SearchState(q, a)
                    }.stateIn(
                        viewModelScope,
                        WhileSubscribed(5000),
                        SearchState(),
                    )
                """.trimIndent(),
            ),
        ),
        Experiment(18, "search-state"),
        Own(
            TheoryCard(
                id = "search-error-inside",
                title = "Ошибка одного запроса",
                subtitle = "catch внутри flatMapLatest",
                definition = "`catch` после `flatMapLatest` ловит ошибку любого запроса, но источник после ошибки " +
                    "уже не продолжит: flow поиска закончен (урок ${lessonNumber("flow-errors")}). Человек " +
                    "наберёт новое слово, а искать его некому.\n" +
                    "Поэтому `catch` ставят внутри `flatMapLatest`, у каждого запроса. Упал один запрос — экран " +
                    "покажет ошибку, а следующий запрос пойдёт как обычно.",
                analogy = "Сгорела одна лампочка — меняют её, а не всю проводку.",
                code = """
                    query
                        .debounce(300)
                        .flatMapLatest { q ->
                            search(q)
                                .catch { emit(Error) }
                        }
                """.trimIndent(),
            ),
        ),
        Experiment(18, "network-error"),
        Own(
            TheoryCard(
                id = "search-chain-check",
                title = "Собери цепочку",
                subtitle = "проверь себя",
                question = "Требования к поиску: 1 — не слать запрос на каждую букву, 2 — старый ответ не " +
                    "перетирает новый, 3 — одно состояние для экрана, 4 — ошибка не ломает следующий запрос. " +
                    "Какой оператор закрывает каждый пункт?",
                code = """
                    query
                        .debounce(300)
                        .flatMapLatest { q ->
                            search(q).catch { emit(Error) }
                        }
                        .stateIn(viewModelScope,
                            WhileSubscribed(5000), Idle)
                """.trimIndent(),
                definition = "1. `debounce(300)` — запрос после паузы в наборе.\n" +
                    "2. `flatMapLatest` — новый запрос отменяет старый.\n" +
                    "3. `stateIn` — одно состояние для экрана (с `combine`, если частей несколько).\n" +
                    "4. `catch` внутри `flatMapLatest` — ошибка не убивает поиск.",
            ),
        ),
    ),
)

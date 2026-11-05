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
 * Ситуация «свернул, а сбор идёт» → repeatOnLifecycle → опыт: свернуть приложение → поворот и WhileSubscribed(5000)
 * → опыт: поворот → проверь себя. Механика WhileSubscribed — урок 36; здесь — зачем 5 с на настоящем повороте.
 */
private val lifecycleLesson = Lesson(
    number = 41,
    id = "lifecycle-collect",
    title = "Жизненный цикл",
    question = "Как собирать Flow на экране, чтобы он не работал в фоне и не перезапускался при повороте?",
    goal = "собирать поток через repeatOnLifecycle и держать источник во ViewModel через stateIn.",
    introduces = listOf(Concepts.repeatOnLifecycle),
    steps = listOf(
        Own(
            TheoryCard(
                id = "collects-in-background-situation",
                title = "Свернул, а сбор идёт",
                subtitle = "ситуация",
                definition = "Экран карты собирает поток локаций в `lifecycleScope.launch { … }`. Пользователь " +
                    "свернул приложение — а GPS работает, точки собираются, батарея тает.\n" +
                    "`lifecycleScope` отменяется только при уничтожении экрана, а свёрнутый экран ещё жив.",
                analogy = "Ушёл из дома и оставил телевизор включённым: смотреть некому, а счёт идёт.",
            ),
        ),
        Own(
            TheoryCard(
                id = "repeat-on-lifecycle-first-look",
                title = "repeatOnLifecycle",
                subtitle = "собирать, пока экран виден",
                definition = "`repeatOnLifecycle(STARTED) { … }` запускает блок, когда экран стал виден, и " +
                    "отменяет, когда скрылся. Вернулся — запускает заново.\n" +
                    "Вместе с `callbackFlow` (урок 37) это значит: свернул — слушатель GPS снят.\n" +
                    "В Compose то же делает `collectAsStateWithLifecycle()` (урок 44).",
                analogy = "Свет с датчиком движения: горит, пока ты в комнате.",
                code = """
                    lifecycleScope.launch {
                        repeatOnLifecycle(STARTED) {
                            vm.locations.collect {
                                show(it)
                            }
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            17,
            "repeat-on-lifecycle",
            description = "Экран собирает тикер двумя способами. Сверни приложение на пару секунд и вернись. " +
                "«launch» собирал и в фоне — тики шли. «repeat» (repeatOnLifecycle(STARTED)) остановился и " +
                "после возврата начал с «тик 1». Через 13 с экран «закрывается» — обе ✕.",
        ),
        Own(
            TheoryCard(
                id = "rotation-while-subscribed",
                title = "Поворот и 5 секунд",
                subtitle = "зачем WhileSubscribed(5000)",
                definition = "При повороте старый экран отписывается, а новый подписывается через доли секунды. " +
                    "`stateIn(viewModelScope, WhileSubscribed(5000), …)` (урок 36) переживает этот разрыв: " +
                    "источник не перезапускается.\n" +
                    "Свернули надолго — через 5 с источник уснёт и не будет тратить батарею.",
                analogy = "Официант не уносит тарелку, если ты на минутку отошёл, — но и не ждёт до закрытия.",
            ),
        ),
        Experiment(
            17,
            "state-in-rotation",
            description = "vm держит источник через stateIn, экран 8 с его собирает. Поверни телефон. «Подписка " +
                "5 с»: новый экран подписался быстрее 5 с — источник не заметил поворота. «Подписка 0 с»: " +
                "источник остановился ✕ и запустился заново.",
        ),
        Own(
            TheoryCard(
                id = "collect-in-on-create-check",
                title = "Сбор в onCreate",
                subtitle = "проверь себя",
                question = "Что не так с этим кодом в `onCreate`? И почему не помогает `launchWhenStarted`?",
                code = """
                    lifecycleScope.launch {
                        vm.locations.collect {
                            show(it)
                        }
                    }
                """.trimIndent(),
                definition = "Сбор идёт и в свёрнутом приложении — до уничтожения экрана. Нужен " +
                    "`repeatOnLifecycle(STARTED)` вокруг `collect`.\n" +
                    "`launchWhenStarted` только приостанавливал корутину, а источник продолжал работать; он " +
                    "устарел — в новом коде его не используют.",
                analogy = "Выключить звук у телевизора — не то же, что выключить телевизор.",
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
                definition = "Поиск по статьям. Что нужно:\n" +
                    "1. не слать запрос на каждую букву;\n" +
                    "2. ответ на старый запрос не должен перетереть новый;\n" +
                    "3. экран рисует одно состояние: текст, спиннер, результаты;\n" +
                    "4. ошибка одного запроса не ломает следующий.\n" +
                    "Каждый пункт — один оператор из прошлых уроков.",
                analogy = "Собрать шкаф из знакомых деталей: каждая уже в руках, осталось по схеме.",
            ),
        ),
        Experiment(
            18,
            "fast-typing",
            description = "Пользователь печатает «поток» по букве раз в 0,1 с, запрос идёт 0,3 с. «Без debounce»: " +
                "запрос на каждую букву, старые отменяет flatMapLatest ✕. «С debounce»: searchAs ждёт паузу — " +
                "один запрос по готовому слову. Пункты 1 и 2.",
        ),
        Own(
            TheoryCard(
                id = "search-ui-state",
                title = "Одно состояние экрана",
                subtitle = "combine и stateIn",
                definition = "Текст запроса — `MutableStateFlow` во ViewModel, ответы — цепочка по нему. " +
                    "`combine(query, answers)` собирает их в одно `SearchState`, `stateIn(viewModelScope, …)` " +
                    "держит его для экрана.\n" +
                    "Экран только рисует состояние и отдаёт ввод — логики в нём нет.",
                analogy = "Табло собирает рейсы и погоду в одну картинку — пассажир просто смотрит.",
            ),
        ),
        Experiment(
            18,
            "search-state",
            description = "Ввод — StateFlow, ответы — searchAs по нему. searchState() собирает их через combine в " +
                "одно состояние экрана: на каждую букву и каждый ответ — новая строка в логе. Пункт 3.",
        ),
        Own(
            TheoryCard(
                id = "search-error-inside",
                title = "Ошибка одного запроса",
                subtitle = "catch внутри flatMapLatest",
                definition = "`catch` после `flatMapLatest` ловит ошибку — и поток поиска кончается: следующий " +
                    "запрос уже никто не ищет (урок 34).\n" +
                    "`catch` внутри, у каждого запроса: `flatMapLatest { search(it).catch { emit(Error) } }` — " +
                    "упал один запрос, поиск живёт.",
                analogy = "Сгорела одна лампочка — меняют её, а не всю проводку.",
            ),
        ),
        Experiment(
            18,
            "network-error",
            description = "Запросы «кот» (сеть падает) и через 0,6 с «поток». «catch снаружи»: поток поиска " +
                "закончен, «поток» уже не ищется. «catch внутри»: orError ловит ошибку одного запроса — " +
                "следующий работает. Пункт 4.",
        ),
        Own(
            TheoryCard(
                id = "search-chain-check",
                title = "Собери цепочку",
                subtitle = "проверь себя",
                question = "Какой оператор закрывает каждый из 4 пунктов требований?",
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
                analogy = "Четыре детали шкафа — четыре строки кода.",
            ),
        ),
    ),
)

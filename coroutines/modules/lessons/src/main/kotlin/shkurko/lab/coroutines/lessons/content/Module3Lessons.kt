package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.experiments.context.contextExperiments
import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Form
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Card
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.kit.theory.TheoryCard

/**
 * Модуль 3 — контекст как настройки корутины: что в нём лежит и что из него получают дети. Стоит до диспетчеров: контекст — ключевое понятие, на него
 * опираются withContext, отмена, ошибки и flowOn; диспетчер здесь — ссылка вперёд с пояснением «зачем».
 */
internal val contextModule: LessonModule by lazy {
    LessonModule(
        number = 3,
        title = "Контекст корутины",
        subtitle = "настройки корутины, их сложение и наследование",
        lessons = listOf(contextAndInheritance),
    )
}

private val contextIsKeyedSet =
    Claim("контекст корутины — её настройки: набор элементов под ключами — `Job`, диспетчер, имя")
private val plusReplacesSameKey = Claim("`+` собирает новый контекст: элемент с тем же ключом заменяется правым")
private val childInheritsContext =
    Claim("дочерняя корутина получает копию контекста родителя, а `Job` у неё новый, связанный с `Job` родителя")

/*
 * Ситуация «где записано имя корутины» → CoroutineContext как настройки → опыт: Job до launch и в корутине → `+` →
 * наследование → опыт: что досталось детям → проверь себя.
 */
private val contextAndInheritance = Lesson(
    number = 10,
    id = "coroutine-context",
    title = "Контекст корутины",
    question = "Где корутина хранит свои настройки?",
    goal = "задать корутине диспетчер и имя и сказать, что из них получит её дочерняя корутина.",
    introduces = listOf(Concepts.coroutineContext, Concepts.coroutineName, Concepts.contextInheritance),
    magic = listOf(
        Form(
            "диспетчер — на каком потоке",
            listOf(Concepts.dispatcher, Concepts.dispatchersDefault, Concepts.dispatchersIo, Concepts.dispatchersMain),
        ),
    ),
    claims = listOf(contextIsKeyedSet, plusReplacesSameKey, childInheritsContext),
    steps = listOf(
        Card(
            TheoryCard(
                id = "which-coroutine-situation",
                title = "Чья это корутина",
                subtitle = "ситуация",
                definition = "Экран ленты. Корутина \"feed\" грузит ленту и внутри через `launch` запускает " +
                    "загрузку картинок.\n" +
                    "В логе строки картинок тоже подписаны \"feed\", хотя имя задавали только ленте. " +
                    "Где корутина хранит имя, раз оно досталось и картинкам?",
            ),
        ),
        Card(
            TheoryCard(
                id = "coroutine-context-first-look",
                title = "CoroutineContext",
                subtitle = "настройки корутины",
                definition = "Контекст корутины — её настройки: набор элементов, каждый под своим ключом.\n" +
                    "Слово знакомое: в Android `Context` — окружение кода, здесь — окружение корутины.\n" +
                    "• `Job` — ручка корутины;\n" +
                    "• диспетчер — на каком потоке идти: `Main` — главный, `Default` и `IO` — фоновые, " +
                    "подробнее — позже;\n" +
                    "• `CoroutineName` — имя для логов. `name(\"A\")` в опытах курса — наша короткая запись " +
                    "`CoroutineName(\"A\")`.\n" +
                    "Внутри корутины контекст доступен как `coroutineContext`. Ключ элемента — его тип: " +
                    "`coroutineContext[Job]`. Нет элемента — вернётся `null`.",
                code = """
                    scope.launch(CoroutineName("feed")) {
                        coroutineContext[CoroutineName]
                    }
                """.trimIndent(),
            ),
            serves = listOf(contextIsKeyedSet),
        ),
        Experiment(contextExperiments, "context-elements", serves = listOf(contextIsKeyedSet)),
        Card(
            TheoryCard(
                id = "context-plus-first-look",
                title = "Сложение контекстов",
                subtitle = "оператор +",
                definition = "`+` собирает из элементов новый контекст. Ключ совпал — остаётся правый элемент, " +
                    "остальные сохраняются.\n" +
                    "Так же `launch` собирает контекст дочерней корутины — об этом следующая карточка.",
                code = """
                    val feed = Dispatchers.Default +
                        CoroutineName("feed")
                    val img = feed + CoroutineName("img")
                    // img: Default и имя "img"
                """.trimIndent(),
            ),
            serves = listOf(plusReplacesSameKey),
        ),
        Card(
            TheoryCard(
                id = "context-inheritance-first-look",
                title = "Наследование",
                subtitle = "что получает дочерняя корутина",
                definition = "Scope — обёртка над контекстом: запущенная в нём корутина получает из него начальный " +
                    "контекст. Так же дочерняя корутина получает копию контекста родителя — например, имя и " +
                    "диспетчер.\n" +
                    "То, что передали в скобках `launch`, заменяет элемент из копии — как в `+`.\n" +
                    "Исключение — `Job`. Его `launch` каждый раз создаёт новый и связывает с `Job` родителя " +
                    "(урок ${lessonNumber("launch-and-job")}). Поэтому в первом опыте урока `Job` нашёлся, " +
                    "хотя его не передавали.",
                code = """
                    // feed: Default и имя "feed"
                    scope.launch(feed) {
                        launch { } // Default, "feed"
                        launch(CoroutineName("img")) { }
                        // Default, "img"
                    }
                """.trimIndent(),
            ),
            serves = listOf(childInheritsContext),
        ),
        Experiment(contextExperiments, "inheritance", serves = listOf(childInheritsContext)),
        Card(
            TheoryCard(
                id = "child-context-check",
                title = "Что у ребёнка",
                subtitle = "проверь себя",
                question = "На каком диспетчере и с каким именем пойдёт `loadImages()`?",
                code = """
                    val ui = Dispatchers.Main +
                        CoroutineName("feed")
                    val bg = ui + Dispatchers.IO
                    scope.launch(bg) {
                        launch { loadImages() }
                    }
                """.trimIndent(),
                definition = "• Диспетчер — `IO`: в сумме `ui + Dispatchers.IO` правый элемент заменил `Main`.\n" +
                    "• Имя — \"feed\": в сумме оно сохранилось, а ребёнок получил копию контекста родителя.",
            ),
            serves = listOf(plusReplacesSameKey, childInheritsContext),
        ),
    ),
)

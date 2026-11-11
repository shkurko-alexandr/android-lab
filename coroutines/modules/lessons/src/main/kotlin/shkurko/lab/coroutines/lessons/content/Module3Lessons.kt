package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Form
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/**
 * Модуль 3 — что корутина несёт с собой и передаёт детям. Стоит до диспетчеров: контекст — ключевое понятие, на него
 * опираются withContext, отмена, ошибки и flowOn; диспетчер здесь — ссылка вперёд с пояснением «зачем».
 */
internal val contextModule: LessonModule by lazy {
    LessonModule(
        number = 3,
        title = "Контекст корутины",
        subtitle = "Job, диспетчер, имя — и что получают дети",
        lessons = listOf(contextAndInheritance),
    )
}

private val contextIsKeyedSet = Claim(
    "контекст — набор элементов корутины по ключам: `Job`, диспетчер, имя; складывают через `+`, читают " +
        "`context[Ключ]`",
)
private val childInheritsContext = Claim(
    "дочерняя корутина берёт контекст родителя; переданное в `launch` заменяет элемент; `Job` всегда " +
        "свой, дочерний",
)

/*
 * Ситуация «какая корутина упала» → CoroutineContext → опыт: элементы по ключам → наследование → опыт: дети
 * берут контекст родителя → проверь себя.
 */
private val contextAndInheritance = Lesson(
    number = 10,
    id = "coroutine-context",
    title = "Контекст корутины",
    question = "Что корутина несёт с собой и что передаёт детям?",
    goal = "собрать контекст корутины через + и предсказать, что получит дочерняя корутина.",
    introduces = listOf(Concepts.coroutineContext, Concepts.coroutineName, Concepts.contextInheritance),
    magic = listOf(
        Form(
            "диспетчер — на каком потоке",
            listOf(Concepts.dispatcher, Concepts.dispatchersDefault, Concepts.dispatchersIo, Concepts.dispatchersMain),
        ),
    ),
    claims = listOf(contextIsKeyedSet, childInheritsContext),
    steps = listOf(
        Own(
            TheoryCard(
                id = "which-coroutine-situation",
                title = "Чья это корутина",
                subtitle = "ситуация",
                definition = "В логе: \"DefaultDispatcher-worker-3 @coroutine#17\". Какая из двадцати корутин " +
                    "экрана это написала — непонятно.\n" +
                    "Хочется подписать корутину и знать заранее, на каком потоке пойдёт `launch` внутри " +
                    "неё и отменится ли он вместе с ней.",
            ),
        ),
        Own(
            TheoryCard(
                id = "coroutine-context-first-look",
                title = "CoroutineContext",
                subtitle = "контекст корутины",
                definition = "`title(\"A\")` из прошлых опытов — это `CoroutineName(\"A\")`, элемент контекста. " +
                    "Контекст — настройки корутины, map «ключ → элемент»:\n" +
                    "• `Job` — ручка корутины;\n" +
                    "• диспетчер — поток: `Main` — главный, `Default` и `IO` — фоновые, подробнее — позже;\n" +
                    "• `CoroutineName` — имя для логов.\n" +
                    "`+` собирает новый контекст, старый не меняется; ключ совпал — берётся правый. Читают по " +
                    "ключу-типу: `context[Job]`, нет элемента — `null`.",
                analogy = "Накладная посылки: номер, маршрут, получатель.",
                code = """
                    scope.launch(
                        Dispatchers.IO +
                            CoroutineName("feed"),
                    ) {
                        val job = coroutineContext[Job]
                    }
                """.trimIndent(),
            ),
            serves = listOf(contextIsKeyedSet),
        ),
        Experiment(
            3,
            "context-elements",
            description = "Корутина \"feed\" достаёт по ключам свой Job и имя, потом складывает контекст с " +
                "CoroutineName(\"img\"). Какое имя будет в сумме, какое — в самом context? Предскажи и " +
                "запусти.",
            serves = listOf(contextIsKeyedSet),
        ),
        Own(
            TheoryCard(
                id = "context-inheritance-first-look",
                title = "Наследование",
                subtitle = "что получает дочерняя корутина",
                definition = "`launch` внутри корутины берёт весь её контекст: диспетчер, имя и остальное.\n" +
                    "• Что передал в `launch` — заменяет элемент родителя, прочее остаётся.\n" +
                    "• `Job` — новый, дочерний от `Job` родителя: так ребёнок привязан к родителю, как в уроке " +
                    "${lessonNumber("launch-and-job")}. Свой `Job` в `launch` не передают — это рвёт связь, " +
                    "позже разберём.",
                analogy = "Ребёнок живёт по адресу родителей, но паспорт у него свой.",
                code = """
                    scope.launch(CoroutineName("feed")) {
                        launch { } // имя feed
                        launch(CoroutineName("img")) { }
                    }
                """.trimIndent(),
            ),
            serves = listOf(childInheritsContext),
        ),
        Experiment(
            3,
            "inheritance",
            description = "Корутина \"feed\" на Default запускает двух детей: первый — без своего имени, " +
                "второй — с именем img. Какое имя и чей Job у первого, на каких потоках пойдут оба? " +
                "Предскажи и запусти.",
            serves = listOf(childInheritsContext),
        ),
        Own(
            TheoryCard(
                id = "child-context-check",
                title = "Что у ребёнка",
                subtitle = "проверь себя",
                question = "На каком диспетчере, с каким именем и с чьим Job идёт `save()`?",
                code = """
                    val ctx = Dispatchers.Main +
                        CoroutineName("feed")
                    scope.launch(ctx) {
                        launch(Dispatchers.IO) { save() }
                    }
                """.trimIndent(),
                definition = "• Диспетчер — `IO`: его передали в `launch`, он заменил `Main` родителя.\n" +
                    "• Имя — \"feed\": унаследовано.\n" +
                    "• `Job` — свой, дочерний от `Job` корутины \"feed\": отменят её — отменится и `save()`.",
            ),
            serves = listOf(childInheritsContext),
        ),
    ),
)

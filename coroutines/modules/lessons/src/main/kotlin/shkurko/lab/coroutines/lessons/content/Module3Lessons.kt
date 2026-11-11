package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Form
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.coroutines.lessons.model.byName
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
        Concepts.exceptionHandler.byName(),
        Concepts.interceptor.byName(),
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
                analogy = "Посылка без накладной: что внутри и куда везти — не узнать.",
            ),
        ),
        Own(
            TheoryCard(
                id = "coroutine-context-first-look",
                title = "CoroutineContext",
                subtitle = "контекст корутины",
                definition = "В `launch` передавали `title(\"A\")` — это `CoroutineName(\"A\")`; можно и " +
                    "диспетчер. Это элементы контекста — настроек корутины, как map «ключ → значение»:\n" +
                    "• `Job` — сама корутина: ждать, отменять;\n" +
                    "• диспетчер — на каком потоке: `Dispatchers.IO` уведёт в фон, подробнее — позже;\n" +
                    "• `CoroutineName` — имя для логов.\n" +
                    "Складывают через `+`, читают по ключу: `context[Job]`.",
                analogy = "Накладная посылки: номер, маршрут, получатель.",
                code = """
                    scope.launch(
                        Dispatchers.IO +
                            CoroutineName("sync"),
                    ) {
                        val job = coroutineContext[Job]
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            3,
            "context-elements",
            description = "Корутина A читает свой контекст по ключам. Диспетчер лежит под ключом " +
                "ContinuationInterceptor; обработчик ошибок добавил scope экрана — он из модуля «Ошибки». " +
                "+ заменяет имя A на B, minusKey убирает элемент.",
        ),
        Own(
            TheoryCard(
                id = "context-inheritance-first-look",
                title = "Наследование",
                subtitle = "что получает дочерняя корутина",
                definition = "`launch` внутри корутины берёт её контекст: диспетчер, имя, свои элементы.\n" +
                    "• Что передал в `launch` — заменяет элемент родителя.\n" +
                    "• `Job` всегда новый — дочерний: отменят родителя — отменят и его.",
                analogy = "Ребёнок живёт по адресу родителей, но паспорт у него свой.",
                code = """
                    scope.launch(CoroutineName("feed")) {
                        launch { } // имя feed
                        launch(CoroutineName("img")) { }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            3,
            "inheritance",
            description = "Родитель \"parent\" на Default. Первый ребёнок без своего имени — его дорожка и " +
                "строки лога тоже \"parent\", но Job свой. Второй задаёт имя child2, остальное — от родителя.",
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
                definition = "• Диспетчер — `IO`: его передали в `launch`.\n" +
                    "• Имя — \"feed\": унаследовано.\n" +
                    "• `Job` — свой, дочерний от \"feed\": отменят \"feed\" — остановится и `save()`.",
            ),
        ),
    ),
)

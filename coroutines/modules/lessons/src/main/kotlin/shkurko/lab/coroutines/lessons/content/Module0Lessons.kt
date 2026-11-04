package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Form
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.coroutines.lessons.model.byName
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 0 — до корутин: опыты на обычных потоках (тема 0, только для уроков). */
internal val asyncWhyModule: LessonModule by lazy {
    LessonModule(
        number = 0,
        title = "Зачем асинхронность",
        subtitle = "До корутин: главный поток, потоки, колбэки",
        lessons = listOf(whyScreenFreezes, waitOrCompute, beforeCoroutines),
    )
}

/*
 * Ситуация «экран замер» → главный поток → опыт: sleep на main → jank и ANR → проверь себя.
 */
private val whyScreenFreezes = Lesson(
    number = 1,
    id = "why-screen-freezes",
    title = "Почему экран зависает",
    question = "Отчего приложение замирает после нажатия кнопки?",
    goal = "найти в обработчике код, который подвесит экран, и объяснить почему.",
    introduces = listOf(Concepts.mainThread, Concepts.frame, Concepts.jank, Concepts.anr),
    magic = listOf(
        Form(
            "Thread.sleep — «запрос» на потоке",
            listOf(Concepts.thread, Concepts.blockingCall),
            Regex("""Thread\.sleep\("""),
        ),
    ),
    steps = listOf(
        Own(
            TheoryCard(
                id = "frozen-screen-situation",
                title = "Экран замер",
                subtitle = "ситуация",
                definition = "Нажал \"Загрузить\" — и на две секунды всё замерло: список не листается, кнопки " +
                    "не нажимаются, анимация встала.\n" +
                    "А код обработчика простой: сходить на сервер и показать ответ. Что пошло не так?",
                analogy = "Кассир ушёл на склад за товаром: очередь стоит, пока он не вернётся.",
                code = """
                    button.setOnClickListener {
                        val data = api.load() // 2 с
                        show(data)
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "main-thread-first-look",
                title = "Main Thread",
                subtitle = "главный поток",
                definition = "У приложения один главный поток: он рисует кадры и обрабатывает касания — по " +
                    "очереди, одно за другим.\n" +
                    "Экран обновляется 60–120 раз в секунду, на кадр — около 16 мс. Пока главный поток занят " +
                    "долгой работой, новых кадров нет — экран стоит.",
                analogy = "Один регулировщик на перекрёстке: пока он говорит с водителем, движение стоит.",
            ),
        ),
        Experiment(0, "main-freeze"),
        Own(
            TheoryCard(
                id = "jank-anr-first-look",
                title = "Jank и ANR",
                subtitle = "что видит пользователь",
                definition = "• Jank — подтормаживание: кадр не успел за 16 мс, анимация дёргается. Заметно уже " +
                    "при задержке в 50–100 мс: это 3–6 пропущенных кадров.\n" +
                    "• ANR (Application Not Responding) — главный поток молчит ~5 с, и система предлагает " +
                    "закрыть приложение.\n" +
                    "Причина одна — долгая работа на главном потоке: сеть, диск, тяжёлые вычисления.",
                analogy = "Jank — заикание в разговоре, ANR — собеседник замолчал, и ты кладёшь трубку.",
            ),
        ),
        Experiment(0, "anr"),
        Own(
            TheoryCard(
                id = "freezing-handler-check",
                title = "Какой подвесит",
                subtitle = "проверь себя",
                question = "Какой из трёх обработчиков подвесит экран?",
                code = """
                    // 1
                    onClick { counter++ }
                    // 2
                    onClick { file.readBytes() } // 20 МБ
                    // 3
                    onClick { title.text = "Готово" }
                """.trimIndent(),
                definition = "Второй: чтение большого файла — долгая работа прямо на главном потоке.\n" +
                    "Первый и третий — мгновенные действия в памяти. Менять экран, как в третьем, и вовсе " +
                    "можно только с главного потока.",
                analogy = "Регулировщик может махнуть жезлом, но не уйти заправлять машину.",
            ),
        ),
    ),
)

/*
 * Ситуация «две долгие работы» → поток и блокирующий вызов → опыт: очередь на один поток → ждём или считаем →
 * опыт: пул по числу ядер → проверь себя.
 */
private val waitOrCompute = Lesson(
    number = 2,
    id = "wait-or-compute",
    title = "Ждать или считать",
    question = "Чем долгое ожидание отличается от долгих вычислений и что нужно каждому?",
    goal = "понять по задаче, что ей нужно: не держать поток ожиданием или раздать работу ядрам.",
    introduces = listOf(
        Concepts.thread,
        Concepts.blockingCall,
        Concepts.ioBound,
        Concepts.cpuBound,
        Concepts.threadPool,
    ),
    magic = listOf(Concepts.backgroundThread.byName()),
    steps = listOf(
        Own(
            TheoryCard(
                id = "two-long-tasks-situation",
                title = "Две долгие работы",
                subtitle = "ситуация",
                definition = "В редакторе фото две операции по 2 секунды:\n" +
                    "• загрузить снимок с сервера — почти всё время ждём ответа;\n" +
                    "• наложить фильтр — процессор считает без остановки.\n" +
                    "Со стороны обе \"долгие\", но устроены по-разному — и чинятся по-разному.",
                analogy = "Ждать курьера и мыть посуду: оба занимают время, но только второе — твои руки.",
            ),
        ),
        Own(
            TheoryCard(
                id = "thread-first-look",
                title = "Thread",
                subtitle = "поток и блокирующий вызов",
                definition = "Поток — исполнитель, который выполняет код строка за строкой. Главный поток — один " +
                    "из них; можно завести и фоновые.\n" +
                    "Блокирующий вызов (`Thread.sleep`, чтение файла, старый сетевой клиент) держит поток всё " +
                    "ожидание: другую работу он в это время делать не может.",
                analogy = "Сотрудник висит на телефоне в ожидании ответа: звонок идёт, а работа стоит.",
                code = """
                    thread {
                        val data = api.load() // поток ждёт
                        save(data)
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(0, "one-thread-queue"),
        Own(
            TheoryCard(
                id = "io-cpu-bound-first-look",
                title = "I/O-Bound и CPU-Bound",
                subtitle = "ждём или считаем",
                definition = "• I/O-bound — работа в основном ждёт: сеть, диск, база. Процессор свободен, важно " +
                    "не занимать поток ожиданием.\n" +
                    "• CPU-bound — работа считает: фильтры, сортировка, разбор JSON. Ускорить — только раздать " +
                    "её ядрам: пул потоков по их числу.\n" +
                    "И то и другое — не на главном потоке.",
                analogy = "Стирка идёт сама, пока ты занят другим, а картошку быстрее почистить только с помощниками.",
            ),
        ),
        Experiment(0, "cpu-pool"),
        Own(
            TheoryCard(
                id = "io-or-cpu-check",
                title = "Ждёт или считает",
                subtitle = "проверь себя",
                question = "Что здесь ждёт, а что считает?\n" +
                    "• запрос к базе данных\n" +
                    "• сжатие фото перед отправкой\n" +
                    "• разбор большого JSON\n" +
                    "• скачивание файла",
                definition = "Ждут (I/O-bound): запрос к базе, скачивание файла.\n" +
                    "Считают (CPU-bound): сжатие фото, разбор JSON.\n" +
                    "Первым не нужно много ядер — нужно не держать поток ожиданием; вторым нужны ядра.",
                analogy = "Очередь в банке — ждёшь, пересчитать купюры — работаешь.",
            ),
        ),
    ),
)

/*
 * Фоновый поток и возврат на main (опыт) → колбэки → цена потоков (опыт) → что неудобно → проверь себя.
 */
private val beforeCoroutines = Lesson(
    number = 3,
    id = "before-coroutines",
    title = "Как жили без корутин",
    question = "Как асинхронность писали на потоках и колбэках и что в этом неудобно?",
    goal = "прочитать старый код на потоках и колбэках и увидеть, где он течёт.",
    introduces = listOf(Concepts.backgroundThread, Concepts.runOnUiThread, Concepts.callback),
    magic = listOf(Concepts.coroutine.byName()),
    steps = listOf(
        Own(
            TheoryCard(
                id = "background-thread-first-look",
                title = "Фоновый поток",
                subtitle = "решение в лоб",
                definition = "Чтобы главный поток не ждал, долгую работу отдают фоновому потоку. Но менять экран " +
                    "можно только с главного.\n" +
                    "Поэтому результат возвращают: `runOnUiThread { … }` кладёт работу в очередь главного потока.",
                analogy = "Помощник сходил на склад, но к покупателю выходит только кассир.",
                code = """
                    thread {
                        val user = api.load() // фон
                        runOnUiThread {
                            show(user)        // main
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(0, "back-to-main"),
        Own(
            TheoryCard(
                id = "callback-first-look",
                title = "Callback",
                subtitle = "колбэк: \"закончишь — позови\"",
                definition = "Чтобы не заводить поток вручную, библиотеки дают колбэки: передаёшь функцию, её " +
                    "вызовут, когда ответ готов.\n" +
                    "Два запроса подряд — колбэк в колбэке; три — уже лесенка, где ошибки и отмену надо " +
                    "обрабатывать на каждой ступени.",
                analogy = "Записка \"как закончишь — позвони\": удобно, пока записок не стало пять.",
                code = """
                    api.user { user ->
                        api.orders(user) { orders ->
                            api.prices(orders) { show(it) }
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "threads-and-callbacks-pain",
                title = "Что неудобно",
                subtitle = "потоки и колбэки",
                definition = "• Поток дорогой: память под стек и время на запуск — тысячу не заведёшь (замерим и " +
                    "сравним с корутинами в уроке 6).\n" +
                    "• Колбэки вкладываются, ошибку ловишь в каждом отдельно.\n" +
                    "• Ушёл с экрана — поток и колбэк живут дальше и держат экран в памяти, если не отменить " +
                    "вручную.",
                analogy = "Каждому поручению — свой курьер с запиской: дорого, и не отзовёшь, если передумал.",
            ),
        ),
        Own(
            TheoryCard(
                id = "leaking-screen-check",
                title = "Ушёл с экрана",
                subtitle = "проверь себя",
                question = "Пользователь открыл экран и сразу ушёл назад. Что будет через 5 секунд?",
                code = """
                    thread {
                        Thread.sleep(5_000) // запрос
                        runOnUiThread {
                            title.text = "Готово"
                        }
                    }
                """.trimIndent(),
                definition = "Поток доработает и выполнит `runOnUiThread` для экрана, который уже закрыт. Эти 5 " +
                    "секунд экран держится в памяти — утечка.\n" +
                    "Отмену при уходе с экрана тут пишут вручную; корутины сделают это сами (урок 9).",
                analogy = "Курьер привёз заказ по старому адресу: хозяин уже переехал.",
            ),
        ),
    ),
)

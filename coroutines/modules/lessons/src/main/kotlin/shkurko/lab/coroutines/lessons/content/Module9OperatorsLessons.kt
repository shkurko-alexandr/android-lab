package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.experiments.backpressure.backpressureExperiments
import shkurko.lab.coroutines.experiments.combining.combiningExperiments
import shkurko.lab.coroutines.experiments.flowerrors.flowErrorsExperiments
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonStep.Card
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.kit.theory.TheoryCard

/*
 * Модуль 9, уроки 31–33: темп flow, комбинирование и ошибки. Модуль — в Module9Lessons.kt.
 *
 * Урок 31. Ситуация «запрос на каждую букву» → debounce → опыт: набор текста → sample → опыт: прогресс → проверь
 * себя.
 */
internal val debounceAndSample = Lesson(
    number = 31,
    id = "debounce-sample",
    title = "debounce и sample",
    question = "Как не отвечать на каждое значение, когда их слишком много?",
    goal = "проредить flow: debounce — дождаться паузы, sample — брать последнее раз в период.",
    introduces = listOf(Concepts.debounce),
    steps = listOf(
        Card(
            TheoryCard(
                id = "request-per-letter-situation",
                title = "Запрос на каждую букву",
                subtitle = "ситуация",
                definition = "В мессенджере есть поиск по сообщениям, ищет сервер. Поле ввода отдаёт текст " +
                    "через flow — новое значение на каждую букву. Набрал \"kotlin\" — к серверу ушло шесть " +
                    "запросов, а нужен был один, последний. Остальные зря тратят трафик и нагружают сервер.\n" +
                    "Та же беда у отправки видео: загрузка сообщает прогресс десять раз в секунду, а полоске " +
                    "на экране хватит двух обновлений.",
                code = """
                    // запрос на каждую букву
                    queries.collect { search(it) }
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "debounce-first-look",
                title = "debounce(timeout)",
                subtitle = "дождаться паузы",
                definition = "`debounce` отдаёт значение, только когда новые перестали приходить. Поиску это " +
                    "и нужно: " +
                    "запрос уходит, когда человек перестал печатать, а не на каждую букву.\n" +
                    "`debounce(300)` после каждого значения ждёт 300ms. Пришло новое раньше — старое " +
                    "выброшено, и ожидание начинается заново.\n" +
                    "Если значения идут без пауз, `debounce` молчит. Кончился flow — отдаёт последнее значение " +
                    "сразу.",
                analogy = "Лифт ждёт, пока перестанут заходить люди, и только потом закрывает двери.",
                code = """
                    queries
                        .debounce(300)
                        .collect { search(it) }
                """.trimIndent(),
            ),
        ),
        Experiment(backpressureExperiments, "debounce"),
        Card(
            TheoryCard(
                id = "sample-first-look",
                title = "sample(period)",
                subtitle = "свежее раз в период",
                definition = "Полоске прогресса нужно не каждое значение, а свежее — пару раз в секунду. " +
                    "`debounce` тут не подойдёт: прогресс идёт без пауз, и `debounce` молчал бы до конца " +
                    "загрузки.\n" +
                    "`sample(500)` каждые 500ms отдаёт последнее значение, пришедшее за эти 500ms. `debounce` " +
                    "ждёт тишины, а `sample` смотрит по часам.\n" +
                    "Flow кончился между отметками — последнее значение `sample` выбросит. Поэтому " +
                    "«отправлено» показывают по концу загрузки, а не из `sample`.",
                analogy = "Веб-камера на трассе получает видео без остановки, а сохраняет кадр раз в минуту. " +
                    "Выключили камеру между снимками — последних кадров в архиве нет.",
                code = """
                    uploadProgress
                        .sample(500)
                        .collect { showProgress(it) }
                """.trimIndent(),
            ),
        ),
        Experiment(backpressureExperiments, "sample"),
        Card(
            TheoryCard(
                id = "debounce-or-sample-check",
                title = "debounce(…) или sample(…)?",
                subtitle = "проверь себя",
                question = "Что поставить?\n" +
                    "1. автосохранение черновика, когда перестал печатать;\n" +
                    "2. скорость скачивания на экране;\n" +
                    "3. поиск адреса по мере ввода.",
                definition = "1. `debounce` — сохранить после паузы.\n" +
                    "2. `sample` — значения идут без пауз, `debounce` молчал бы до конца.\n" +
                    "3. `debounce` — запрос по готовому слову, а не по букве.",
            ),
        ),
    ),
)

/*
 * Урок 32. Ситуация «экран чата из двух flow, старый ответ поиска перетёр новый» → combine и zip → опыт: экран
 * чата → flatMapLatest → опыт: старый поиск отменён → проверь себя.
 */
internal val combiningFlows = Lesson(
    number = 32,
    id = "combining-flows",
    title = "Комбинирование",
    question = "Как собрать один flow из нескольких и переключаться на новый flow по значению?",
    goal = "собрать состояние экрана через combine и отменять устаревшие запросы через flatMapLatest.",
    introduces = listOf(Concepts.combining),
    steps = listOf(
        Card(
            TheoryCard(
                id = "two-flows-one-screen-situation",
                title = "Два flow — один экран",
                subtitle = "ситуация",
                definition = "Экран чата в мессенджере рисуют из двух flow: статус собеседника («в сети», " +
                    "«печатает») и сообщения. Изменилось что-то одно — экран надо перерисовать, и ему нужны " +
                    "последние значения обоих.\n" +
                    "У поиска по сообщениям другая беда. На каждый запрос сервер отвечает своим flow, и " +
                    "ответ на старый запрос иногда приходит позже нового — и перетирает его на экране.",
            ),
        ),
        Card(
            TheoryCard(
                id = "combine-zip-first-look",
                title = "combine(…) и zip(…)",
                subtitle = "два flow в один",
                definition = "`combine` собирает из нескольких flow одно состояние экрана. Изменился любой " +
                    "flow — `combine` вызывает лямбду с последними значениями всех и отдаёт результат. " +
                    "Первый результат — когда каждый flow отдал хотя бы одно значение.\n" +
                    "`zip` соединяет строго парами: первое с первым, второе со вторым. Пока у значения нет " +
                    "пары, его flow стоит на `emit` и ждёт. Поэтому экран на `zip` отстаёт от данных, а " +
                    "кончился один flow — кончился и `zip`.",
                analogy = "combine — табло, где обновляется любая строка; zip — танцы парами.",
                code = """
                    combine(status, messages) { s, list ->
                        ChatUi(s, list)
                    }.collect { render(it) }
                """.trimIndent(),
            ),
        ),
        Experiment(combiningExperiments, "combine"),
        Card(
            TheoryCard(
                id = "flat-map-latest-first-look",
                title = "flatMapLatest { }",
                subtitle = "переключиться на новый flow",
                definition = "Поиск в мессенджере: на каждый запрос сервер отвечает своим flow. " +
                    "`flatMapLatest` на каждый новый запрос `q` запускает новый flow ответов, а прошлый " +
                    "отменяет. Поэтому старый ответ до экрана не дойдёт и новый не перетрёт.\n" +
                    "Есть ещё два оператора из той же семьи: `flatMapConcat` запускает flow по очереди, а " +
                    "`flatMapMerge` — все сразу.",
                analogy = "Навигатор: сменил адрес — старый маршрут брошен, новый строится сразу.",
                code = """
                    queries
                        .debounce(300)
                        .flatMapLatest { q -> search(q) }
                        .collect { show(it) }
                """.trimIndent(),
            ),
        ),
        Experiment(combiningExperiments, "flat-map-latest"),
        Card(
            TheoryCard(
                id = "combine-or-zip-check",
                title = "Какой оператор",
                subtitle = "проверь себя",
                question = "Что поставить?\n" +
                    "1. экран профиля: имя приходит одним flow, аватар — другим;\n" +
                    "2. подсказки адреса: новый текст — старые подсказки уже не нужны;\n" +
                    "3. отправить пять фото по одному, строго по очереди.",
                definition = "1. `combine` — на любое изменение экран получит оба последних значения.\n" +
                    "2. `flatMapLatest` — новый текст отменяет поиск по старому.\n" +
                    "3. `flatMapConcat` — следующая отправка начнётся, когда кончилась прошлая.",
            ),
        ),
    ),
)

/*
 * Урок 33. Ситуация «сеть пропала — экран упал» → catch → опыт: где стоит catch → retry → опыт: повтор с паузой →
 * проверь себя.
 */
internal val flowErrors = Lesson(
    number = 33,
    id = "flow-errors",
    title = "Ошибки и retry",
    question = "Как поймать ошибку во flow и повторить запрос?",
    goal = "поставить catch в нужное место цепочки и повторять с паузой через retryWhen.",
    introduces = listOf(Concepts.flowErrors),
    steps = listOf(
        Card(
            TheoryCard(
                id = "flow-network-failed-situation",
                title = "Сеть пропала — экран упал",
                subtitle = "ситуация",
                definition = "Мессенджер грузит список чатов с сервера через flow. В метро сеть пропала на " +
                    "секунду — flow бросил `IOException`. Исключение прошло через `collect`, и корутина " +
                    "экрана упала вместе с приложением (урок ${lessonNumber("error-goes-up")}).\n" +
                    "Нужно другое: показать «нет сети», а когда сеть вернётся — загрузить список снова.",
                code = """
                    // IOException уронит экран
                    chats().collect { show(it) }
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "flow-catch-first-look",
                title = "catch { }",
                subtitle = "ловит то, что выше",
                definition = "`catch` превращает ошибку flow в обычное значение: вместо падения экран " +
                    "покажет заглушку. Внутри `catch` можно вызвать `emit`.\n" +
                    "`catch` ловит только то, что выше по цепочке: ошибки источника и операторов перед ним. " +
                    "Ошибку в `collect` ниже он не видит.\n" +
                    "Заглушка — последнее значение flow: источник упал и уже не продолжит, поэтому " +
                    "`collect` после неё закончится.",
                code = """
                    chats()
                        .catch { emit(ChatsUi.Offline) }
                        .collect { show(it) }
                """.trimIndent(),
            ),
        ),
        Experiment(flowErrorsExperiments, "catch-upstream"),
        Card(
            TheoryCard(
                id = "retry-first-look",
                title = "retry(n) и retryWhen { }",
                subtitle = "запустить источник заново",
                definition = "`retry` спасает от короткого сбоя: при ошибке запускает источник заново, с " +
                    "начала. `retry(3)` повторит до трёх раз, потом ошибка пойдёт дальше.\n" +
                    "Повторять сразу плохо: сервер упал под нагрузкой, а приложение добавляет ему запросов. " +
                    "Повторять любую ошибку тоже плохо: баг в коде повтор не исправит.\n" +
                    "`retryWhen` получает ошибку `cause` и номер попытки `n` с нуля, ждёт сколько нужно и " +
                    "возвращает, повторять ли.",
                code = """
                    chats().retryWhen { cause, n ->
                        val again = n < 3 &&
                            cause is IOException
                        if (again) delay(500L * (n + 1))
                        again
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(flowErrorsExperiments, "retry"),
        Card(
            TheoryCard(
                id = "flow-catch-where-check",
                title = "Что поймает catch",
                subtitle = "проверь себя",
                question = "Падают иногда `parse`, иногда `show`. Какую ошибку поймает `catch`?",
                code = """
                    chats()
                        .map { parse(it) }
                        .catch { emit(ChatsUi.Offline) }
                        .collect { show(it) }
                """.trimIndent(),
                definition = "Только ошибку `parse`: `map` стоит выше `catch`. Ошибка `show` в `collect` " +
                    "ниже — уронит корутину, и экран упадёт, как без `catch`.",
            ),
        ),
    ),
)

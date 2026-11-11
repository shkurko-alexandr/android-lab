package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 5 — как корутина узнаёт об отмене, что успевает убрать и как отмена идёт по дереву. */
internal val cancellationModule: LessonModule by lazy {
    LessonModule(
        number = 5,
        title = "Отмена",
        subtitle = "отмена — просьба, чистка, таймауты, дерево корутин",
        lessons = listOf(cancelIsRequest, cancellationCleanup, timeouts, coroutineTree),
    )
}

private val cancelSetsFlag = Claim(
    "`cancel()` только ставит флаг; его замечают suspend-вызовы библиотеки, код без них идёт до конца",
)
private val loopChecksFlag = Claim("долгий цикл проверяет флаг сам: `ensureActive()` или `isActive`")

/*
 * Ситуация «отменил, а он считает» → кооперативная отмена → опыт: цикл с delay и цикл со счётом → ensureActive и
 * isActive → опыт: цикл с проверкой → проверь себя.
 */
private val cancelIsRequest = Lesson(
    number = 14,
    id = "cancel-is-request",
    title = "Отмена — просьба",
    question = "Почему после cancel() корутина иногда работает дальше?",
    goal = "написать долгий цикл так, чтобы он останавливался по cancel().",
    introduces = listOf(Concepts.cooperativeCancellation, Concepts.ensureActive),
    claims = listOf(cancelSetsFlag, loopChecksFlag),
    steps = listOf(
        Own(
            TheoryCard(
                id = "cancel-did-not-stop-situation",
                title = "Отменил, а он считает",
                subtitle = "ситуация",
                definition = "Лента строит превью картинок на Default — 3 с счёта. Пользователь ушёл с экрана, " +
                    "вызвали `job.cancel()`.\n" +
                    "А процессор ещё 2 с греется: цикл досчитал превью до конца, будто отмены не было. Почему?",
                code = """
                    job = scope.launch(
                        Dispatchers.Default,
                    ) {
                        for (img in images) preview(img)
                    }
                    // пользователь ушёл
                    job.cancel()
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "cooperative-cancellation-first-look",
                title = "Cooperative Cancellation",
                subtitle = "кооперативная отмена",
                definition = "`cancel()` корутину не обрывает, а только ставит ей флаг \"отменена\". " +
                    "Остановиться корутина должна сама.\n" +
                    "Флаг проверяют suspend-вызовы из библиотеки: `delay`, `join`, `withContext`. В отменённой " +
                    "корутине они не ждут, а сразу выходят — и корутина заканчивается.\n" +
                    "**Цикл без suspend-вызовов флаг не видит** и идёт до конца.",
                analogy = "Сказал повару \"не надо\", а он в наушниках и дожаривает заказ.",
            ),
            serves = listOf(cancelSetsFlag),
        ),
        Experiment(
            6,
            "cpu-loop-ignores-cancel",
            description = "Два цикла по 6 шагов на Default: \"download\" на каждом шаге ждёт delay(500), " +
                "\"previews\" считает 0,5 с. Через 1,2 с обоих отменяют. Что напишет лог каждого цикла после " +
                "отмены? Предскажи и запусти.",
            serves = listOf(cancelSetsFlag),
        ),
        Own(
            TheoryCard(
                id = "ensure-active-first-look",
                title = "ensureActive",
                subtitle = "проверить флаг самому",
                definition = "В долгом цикле без suspend-вызовов флаг проверяют сами, на каждом шаге:\n" +
                    "• `ensureActive()` — если отменили, корутина останавливается прямо здесь;\n" +
                    "• `isActive` — флаг как `Boolean`: выйти из цикла по-своему, `while (isActive)`.\n" +
                    "Блокирующий вызов (`Thread.sleep`, чтение файла) флаг тоже не видит: держит поток до конца.",
                analogy = "Повар снимает наушники после каждой котлеты — и слышит \"не надо\".",
                code = """
                    for (img in images) {
                        ensureActive()
                        preview(img)
                    }
                """.trimIndent(),
            ),
            serves = listOf(loopChecksFlag),
        ),
        Experiment(
            6,
            "loop-checks-cancel",
            description = "Тот же счёт превью, но в начале каждого шага — ensureActive(). Через 1,2 с " +
                "корутину отменяют. Сколько шагов успеет записать лог? Предскажи и запусти.",
            serves = listOf(loopChecksFlag),
        ),
        Own(
            TheoryCard(
                id = "which-loop-stops-check",
                title = "Какой остановится",
                subtitle = "проверь себя",
                question = "Корутину отменили на 1-й секунде. Какие циклы остановятся? `api.load` ждёт сеть " +
                    "suspend-вызовом библиотеки, `blur` считает 1 с.",
                code = "// 1\n" +
                    "repeat(5) { api.load(it) }\n" +
                    "// 2\n" +
                    "repeat(5) { Thread.sleep(1000) }\n" +
                    "// 3\n" +
                    "while (isActive) blur(next())",
                definition = "1. Да: suspend-вызов библиотеки внутри `api.load` видит флаг и выходит.\n" +
                    "2. Нет: `Thread.sleep` флаг не видит — проспит все 5 с.\n" +
                    "3. Да, после текущего `blur`: `isActive` станет `false`, и цикл выйдет.",
            ),
            serves = listOf(cancelSetsFlag, loopChecksFlag),
        ),
    ),
)

private val cancelIsException = Claim(
    "отмена доходит до кода исключением `CancellationException` из suspend-вызова; `catch (e: Exception)` " +
        "и `runCatching` ловят и его — корутина идёт дальше",
)
private val finallyNeedsNonCancellable = Claim(
    "`finally` выполняется и при отмене, но suspend-вызов в нём сразу бросит; уборке с ожиданием нужен " +
        "`withContext(NonCancellable)`",
)

/*
 * Ситуация «отменённая корутина затёрла ленту» → CancellationException → опыт: catch глотает отмену → finally и
 * NonCancellable → опыт: уборка в finally → проверь себя.
 */
private val cancellationCleanup = Lesson(
    number = 15,
    id = "cancellation-cleanup",
    title = "CancellationException и чистка",
    question = "Как отмена доходит до кода и что успеть убрать, когда корутину отменили?",
    goal = "не проглотить отмену в catch и довести уборку в finally до конца.",
    introduces = listOf(Concepts.cancellationException, Concepts.finallyCleanup, Concepts.nonCancellable),
    claims = listOf(cancelIsException, finallyNeedsNonCancellable),
    steps = listOf(
        Own(
            TheoryCard(
                id = "cancelled-but-alive-situation",
                title = "Отменили, а она жива",
                subtitle = "ситуация",
                definition = "Ушёл с экрана во время загрузки ленты — scope отменил корутину. А она записала " +
                    "в кэш пустой список и затёрла сохранённую ленту.\n" +
                    "Как отменённая корутина дошла до следующей строки?",
                code = """
                    scope.launch {
                        val feed = runCatching {
                            loadFeed()
                        }.getOrDefault(emptyList())
                        cache.write(feed) // не suspend
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "cancellation-exception-first-look",
                title = "CancellationException",
                subtitle = "отмена — исключение",
                definition = "Отменённая корутина останавливается исключением: suspend-вызов бросает " +
                    "`CancellationException`, оно летит наверх и завершает корутину. Это не ошибка — в лог " +
                    "его не пишут.\n" +
                    "Но это `Exception`: `catch (e: Exception)` и `runCatching { }` (тот же `try` одной " +
                    "строкой) ловят и его — и корутина работает дальше.\n" +
                    "Ловить конкретные ошибки (`IOException`) — или бросать отмену дальше, как в коде.",
                code = """
                    try {
                        loadFeed()
                    } catch (e: CancellationException) {
                        throw e // отмену — дальше
                    } catch (e: Exception) {
                        showError(e)
                    }
                """.trimIndent(),
                analogy = "Пожарная тревога — не авария в цеху: её не гасят, а выходят из здания.",
            ),
            serves = listOf(cancelIsException),
        ),
        Experiment(
            6,
            "catch-swallows-cancel",
            description = "Обе корутины грузят ленту 3 с, через 1 с их отменяют. \"swallow\" ловит Exception, " +
                "\"fixed\" — только IOException; после загрузки обе пишут ленту в кэш. Что напишет в лог " +
                "каждая? Предскажи и запусти.",
            serves = listOf(cancelIsException),
        ),
        Own(
            TheoryCard(
                id = "finally-non-cancellable-first-look",
                title = "finally и NonCancellable",
                subtitle = "уборка при отмене",
                definition = "`finally` выполняется и при отмене — место убрать спиннер или закрыть файл.\n" +
                    "Но корутина уже отменена: suspend-вызов в `finally` сразу бросит исключение. Уборке с " +
                    "ожиданием (записать в базу) нужен `withContext(NonCancellable)`: блок доработает до " +
                    "конца.\n" +
                    "Только для короткой уборки: отменить блок уже нельзя, и уход с экрана будет его ждать.",
                analogy = "Закрывая магазин, кассу досчитывают, даже если свет уже гасят.",
                code = """
                    try {
                        show(loadFeed())
                    } finally {
                        withContext(NonCancellable) {
                            db.saveSeen(seen) // suspend
                        }
                    }
                """.trimIndent(),
            ),
            serves = listOf(finallyNeedsNonCancellable),
        ),
        Experiment(
            6,
            "finally-non-cancellable",
            description = "Обе корутины ждут 3 с, через 1 с их отменяют; в finally каждая сохраняет данные — " +
                "delay(500) вместо записи в базу: \"plain\" — просто так, \"safe\" — в " +
                "withContext(NonCancellable). Что напишет в лог каждая? Предскажи и запусти.",
            serves = listOf(finallyNeedsNonCancellable),
        ),
        Own(
            TheoryCard(
                id = "two-cancel-bugs-check",
                title = "Две ошибки",
                subtitle = "проверь себя",
                question = "Корутину отменяют во время `loadFeed()`. Что пойдёт не так? `saveSeen` — " +
                    "suspend.",
                code = """
                    try {
                        show(loadFeed())
                    } catch (e: Exception) {
                        showError(e)
                    } finally {
                        db.saveSeen(seen)
                    }
                """.trimIndent(),
                definition = "1. `catch` поймает отмену: пользователь увидит ошибку, которой не было.\n" +
                    "2. `saveSeen` в `finally` сразу бросит исключение и ничего не запишет.",
            ),
            serves = listOf(cancelIsException, finallyNeedsNonCancellable),
        ),
    ),
)

private val timeoutCancelsBlock = Claim(
    "`withTimeout` отменяет блок, не успевший в срок, и бросает `TimeoutCancellationException` — это " +
        "отмена, в `launch` она тихая; `withTimeoutOrNull` возвращает `null`",
)
private val timeoutIsRequest = Claim(
    "таймаут — та же просьба: блок, который не проверяет отмену, досчитает, и `withTimeout` вернёт " +
        "результат позже срока",
)

/*
 * Ситуация «запрос висит» → withTimeout и withTimeoutOrNull → опыт: таймаут и OrNull → таймаут — та же отмена
 * → опыт: глухой цикл под таймаутом → проверь себя.
 */
private val timeouts = Lesson(
    number = 16,
    id = "timeouts",
    title = "Таймауты",
    question = "Как не ждать ответ дольше заданного времени?",
    goal = "ограничить ожидание через withTimeoutOrNull, показать запасной вариант и не ждать от " +
        "таймаута, что он оборвёт блок без проверок отмены.",
    introduces = listOf(Concepts.timeout),
    claims = listOf(timeoutCancelsBlock, timeoutIsRequest),
    steps = listOf(
        Own(
            TheoryCard(
                id = "request-hangs-situation",
                title = "Запрос висит",
                subtitle = "ситуация",
                definition = "Сервер под нагрузкой не отвечает, и спиннер ленты крутится 30 с — пока не " +
                    "сдастся сеть.\n" +
                    "Хочется ждать не больше 3 с, а дальше показать ленту из кэша. Как оборвать ожидание?",
            ),
        ),
        Own(
            TheoryCard(
                id = "with-timeout-first-look",
                title = "withTimeout",
                subtitle = "отмена по таймеру",
                definition = "`withTimeout(3000) { … }` отменяет блок, если он не успел за 3000 мс, и бросает " +
                    "`TimeoutCancellationException` — это тоже отмена.\n" +
                    "`withTimeoutOrNull` вместо исключения вернёт `null` — удобно для запасного варианта.\n" +
                    "Непойманный таймаут в `launch` тихо завершит корутину: отмена — не ошибка, в лог её не " +
                    "пишут. Спиннер останется.",
                analogy = "Будильник на ожидание: зазвонил — бросаешь ждать и идёшь к плану Б.",
                code = """
                    val feed = withTimeoutOrNull(3000) {
                        api.load()
                    } ?: cache.feed()
                """.trimIndent(),
            ),
            serves = listOf(timeoutCancelsBlock),
        ),
        Experiment(
            6,
            "with-timeout",
            description = "Обе корутины грузят ленту 3 с с лимитом 1 с (а не 3 — чтобы не ждать): " +
                "\"timeout\" — в withTimeout, \"orNull\" — в withTimeoutOrNull. Что каждая напишет в лог и " +
                "будет ли ошибка? Предскажи и запусти.",
            serves = listOf(timeoutCancelsBlock),
        ),
        Own(
            TheoryCard(
                id = "timeout-is-cancellation",
                title = "Таймаут — та же отмена",
                subtitle = "и тоже просьба",
                definition = "Таймер только ставит блоку флаг \"отменён\", как `cancel()` в уроке " +
                    "${lessonNumber("cancel-is-request")}.\n" +
                    "Блок с suspend-вызовами остановится вовремя. Цикл без проверок или блокирующий вызов " +
                    "досчитают до конца — и `withTimeout` может вернуть результат позже срока, будто таймаута не " +
                    "было.",
            ),
            serves = listOf(timeoutIsRequest),
        ),
        Experiment(
            6,
            "timeout-deaf-loop",
            description = "Цикл считает превью 3 с на Default без проверок отмены, вокруг — withTimeout(1000). " +
                "Когда завершится withTimeout и что будет в логе? Предскажи и запусти.",
            serves = listOf(timeoutIsRequest),
        ),
        Own(
            TheoryCard(
                id = "what-user-sees-check",
                title = "Что увидит пользователь",
                subtitle = "проверь себя",
                question = "Сервер не отвечает. Что будет на экране через 5 с?",
                code = """
                    scope.launch {
                        showSpinner()
                        val feed = withTimeout(3000) {
                            api.load()
                        }
                        show(feed)
                    }
                """.trimIndent(),
                definition = "Вечный спиннер. Через 3 с таймаут отменит корутину: `show` не выполнится, а " +
                    "ошибки не будет — отмена тихая.\n" +
                    "Нужен запасной вариант: `withTimeoutOrNull` и лента из кэша.",
            ),
            serves = listOf(timeoutCancelsBlock),
        ),
    ),
)

private val cancelGoesDown = Claim("корутины scope — дерево: отмена идёт вниз до внуков, отмена ребёнка вверх не идёт")
private val treeBreaks = Claim(
    "`launch(Job())` и `GlobalScope.launch` рвут дерево: отмена scope такую корутину не достанет",
)

/*
 * Ситуация «пережила экран» → structured concurrency → опыт: отмена родителя и отмена ребёнка → как дерево рвут
 * (Job(), GlobalScope) → опыт: сирота живёт → проверь себя. Что родитель ждёт детей — урок 7; здесь — всё дерево и
 * как его не порвать.
 */
private val coroutineTree = Lesson(
    number = 17,
    id = "coroutine-tree",
    title = "Дерево корутин",
    question = "Почему отмены scope хватает, чтобы остановить всю работу экрана, и когда — нет?",
    goal = "найти корутину, которая выпала из дерева и переживёт экран.",
    introduces = listOf(Concepts.coroutineTree),
    claims = listOf(cancelGoesDown, treeBreaks),
    steps = listOf(
        Own(
            TheoryCard(
                id = "upload-outlived-screen-situation",
                title = "Пережила экран",
                subtitle = "ситуация",
                definition = "Экран ленты закрыли, `viewModelScope` отменился — загрузка ленты остановилась. А " +
                    "отправка аналитики продолжает идти и через минуту пишет в уже закрытый экран.\n" +
                    "Её тоже запускали из ViewModel. Почему отмена её не достала?",
                code = """
                    viewModelScope.launch {
                        launch { loadFeed() }
                        launch(Job()) { sendStats() }
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "structured-concurrency-first-look",
                title = "Structured Concurrency",
                subtitle = "структурная конкурентность",
                definition = "Корутины scope — дерево: у каждой есть родитель.\n" +
                    "• Родитель ждёт всех потомков, даже внуков, — как в уроке " +
                    "${lessonNumber("launch-and-job")}.\n" +
                    "• Отмена идёт вниз по всему дереву.\n" +
                    "• Отмена ребёнка вверх не идёт: родитель и братья работают дальше.\n" +
                    "Поэтому, отменив scope экрана, отменяешь всю его работу — ничего не теряется.",
                analogy = "Рубильник щитка: опустил — погасло всё, что к нему подключено.",
            ),
            serves = listOf(cancelGoesDown),
        ),
        Experiment(
            5,
            "cancel-down",
            description = "Корутина \"feed\": ребёнок \"images\" с внуком \"preview\" и ребёнок \"posts\". " +
                "Шаг «Отменить родителя» отменяет \"feed\", шаг «Отменить ребёнка» — \"images\". " +
                "Кто остановится в каждом шаге? Предскажи и запусти.",
            serves = listOf(cancelGoesDown),
        ),
        Own(
            TheoryCard(
                id = "broken-tree-first-look",
                title = "Как рвут дерево",
                subtitle = "корутина без родителя",
                definition = "• `launch(Job())` — новый `Job` становится родителем вместо внешней корутины: " +
                    "она его не ждёт и не отменит.\n" +
                    "• `GlobalScope.launch` — родителя нет вовсе.\n" +
                    "Такую корутину отмена scope не достанет — утечка. Работе, которая должна пережить экран, " +
                    "нужен свой scope — позже разберём.",
                analogy = "Лампу подключили к своей батарейке — рубильник щитка до неё не дотянется.",
            ),
            serves = listOf(treeBreaks),
        ),
        Experiment(
            5,
            "broken-tree",
            description = "Корутина \"feed\" запускает \"posts\" обычным launch, а \"stats\" — через " +
                "launch(Job()). Через 1,5 с \"feed\" отменяют. Что станет с \"posts\" и \"stats\"? " +
                "Предскажи и запусти.",
            serves = listOf(treeBreaks),
        ),
        Own(
            TheoryCard(
                id = "what-cancels-check",
                title = "Что отменится",
                subtitle = "проверь себя",
                question = "Экран закрыли, `scope` отменён. Какие из трёх загрузок остановятся?",
                code = """
                    scope.launch {
                        launch { loadPosts() }
                        launch(Job()) {
                            launch { sendStats() }
                        }
                        GlobalScope.launch { sync() }
                    }
                """.trimIndent(),
                definition = "Только `loadPosts`.\n" +
                    "• `sendStats` доработает: его родитель запущен с новым `Job()` и выпал из дерева, а " +
                    "отмена идёт только вниз по дереву — до внука она не дойдёт.\n" +
                    "• `sync` в `GlobalScope` — без родителя вовсе.",
            ),
            serves = listOf(cancelGoesDown, treeBreaks),
        ),
    ),
)

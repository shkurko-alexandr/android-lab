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
 * Ситуация «отменил, а процессор занят» → кооперативная отмена → опыт: цикл с проверкой и без → ensureActive и isActive
 * → опыт: блокирующий вызов и отмена → проверь себя.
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
                definition = "Обработка фото идёт 3 с. Пользователь нажал \"Отмена\" — вызвали `job.cancel()`, " +
                    "экран закрылся.\n" +
                    "А процессор ещё 2 секунды греется: цикл досчитал фото до конца, будто отмены не было.",
                analogy = "Сказал повару \"не надо\", а он в наушниках и дожаривает заказ.",
                code = """
                    job = scope.launch(
                        Dispatchers.Default,
                    ) {
                        for (row in rows) blur(row)
                    }
                    // "Отмена"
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
                analogy = "Записка на столе \"остановись\": её прочтёт только тот, кто отрывается от работы.",
            ),
        ),
        Experiment(
            6,
            "cpu-loop-ignores-cancel",
            description = "Два цикла считают 3 с на Default, через 1 с их отменяют. \"crunch\" флаг не " +
                "проверяет: шаги идут и после отмены, уже с isActive=false. \"checked\" на каждом шаге " +
                "зовёт ensureActive() — обрывается сразу. CoroutineName — подпись дорожки.",
        ),
        Own(
            TheoryCard(
                id = "ensure-active-first-look",
                title = "ensureActive",
                subtitle = "проверить флаг самому",
                definition = "В долгом цикле флаг проверяют на каждом шаге:\n" +
                    "• `ensureActive()` — если отменили, корутина остановится прямо здесь;\n" +
                    "• `isActive` — флаг как `Boolean`: выйти из цикла по-своему.\n" +
                    "Блокирующий вызов (`Thread.sleep`, чтение файла) флаг тоже не видит: держит поток до конца.",
                analogy = "Повар снимает наушники после каждой котлеты — и слышит \"не надо\".",
                code = """
                    for (row in rows) {
                        ensureActive()
                        blur(row)
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            6,
            "blocking-cancel",
            description = "Две корутины на IO спят 3 с, через 1 с их отменяют. Thread.sleep отмену не " +
                "слышит — дорожка тянется до конца сна. runInterruptible прерывает поток, и корутина " +
                "останавливается сразу.",
        ),
        Own(
            TheoryCard(
                id = "which-loop-stops-check",
                title = "Какой остановится",
                subtitle = "проверь себя",
                question = "Корутину отменили на 1-й секунде. Какие циклы остановятся?",
                code = "// 1\n" +
                    "repeat(5) { delay(1000) }\n" +
                    "// 2: blur — счёт по 1 с\n" +
                    "repeat(5) { blur(row) }\n" +
                    "// 3\n" +
                    "repeat(5) { ensureActive(); blur(row) }",
                definition = "1. Да: `delay` видит флаг и выходит.\n" +
                    "2. Нет: досчитает все 5 с — suspend-вызовов и проверок нет.\n" +
                    "3. Да, после текущего шага: `ensureActive()` — в начале следующего.",
            ),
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
 * Ситуация «отменённая корутина пишет в лог ошибку» → CancellationException → опыт: catch глотает отмену → finally и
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
                definition = "Ушёл с экрана во время загрузки — scope отменил корутину. А она записала в " +
                    "базу пустой список и затёрла сохранённую ленту.\n" +
                    "Как отменённая корутина дошла до следующей строки?",
                analogy = "Сигнал \"стоп\" приняли за поломку, починили — и поехали дальше.",
                code = """
                    scope.launch {
                        val feed = runCatching {
                            api.load()
                        }.getOrDefault(emptyList())
                        db.save(feed)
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
                    "Но это `Exception`: `catch (e: Exception)` и `runCatching` ловят и его — и корутина " +
                    "работает дальше.\n" +
                    "Ловить конкретные ошибки (`IOException`) или бросать отмену дальше.",
                analogy = "Пожарная тревога — не авария в цеху: её не гасят, а выходят из здания.",
            ),
        ),
        Experiment(
            6,
            "catch-swallows-cancel",
            description = "Обе корутины ждут в try, через 1 с их отменяют. \"swallow\" ловит Exception — " +
                "отмена проглочена, корутина считает дальше. \"fixed\" ловит через catching(): ошибки " +
                "ловит, CancellationException бросает дальше. CoroutineName — подпись дорожки.",
        ),
        Own(
            TheoryCard(
                id = "finally-non-cancellable-first-look",
                title = "finally и NonCancellable",
                subtitle = "уборка при отмене",
                definition = "`finally` выполняется и при отмене — место убрать спиннер или закрыть файл.\n" +
                    "Но корутина уже отменена: suspend-вызов в `finally` сразу бросит исключение. Уборке с " +
                    "ожиданием (сохранить в базу) нужен `withContext(NonCancellable)`: блок доработает до " +
                    "конца.\n" +
                    "Только для короткой уборки: отменить блок уже нельзя.",
                analogy = "Закрывая магазин, кассу досчитывают, даже если свет уже гасят.",
                code = """
                    try {
                        upload(file)
                    } finally {
                        withContext(NonCancellable) {
                            db.markDone(file) // suspend
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            6,
            "finally-non-cancellable",
            description = "Через 1 с обе корутины отменяют, в finally они сохраняют данные 0,5 с. " +
                "\"plain\": пауза в отменённой корутине сразу бросает исключение — \"сохранено\" не " +
                "появится. \"safe\": withContext(NonCancellable) даёт уборке дойти до конца.",
        ),
        Own(
            TheoryCard(
                id = "two-cancel-bugs-check",
                title = "Две ошибки",
                subtitle = "проверь себя",
                question = "Корутину отменяют во время `upload`. Что пойдёт не так? `markDone` — suspend.",
                code = """
                    try {
                        upload(file)
                    } catch (e: Exception) {
                        showError(e)
                    } finally {
                        db.markDone(file)
                    }
                """.trimIndent(),
                definition = "1. `catch` поймает отмену: пользователь увидит ошибку, которой не было. " +
                    "Ловить `IOException` или бросать `CancellationException` дальше.\n" +
                    "2. `markDone` в `finally` сразу бросит исключение и ничего не запишет. Обернуть в " +
                    "`withContext(NonCancellable)`.",
            ),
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
 * Ситуация «запрос висит 30 с» → withTimeout и withTimeoutOrNull → опыт: таймаут и OrNull → таймаут — та же отмена
 * → опыт: глухой цикл под таймаутом → проверь себя.
 */
private val timeouts = Lesson(
    number = 16,
    id = "timeouts",
    title = "Таймауты",
    question = "Как не ждать ответ дольше заданного времени?",
    goal = "ограничить ожидание через withTimeoutOrNull и показать запасной вариант.",
    introduces = listOf(Concepts.timeout),
    claims = listOf(timeoutCancelsBlock, timeoutIsRequest),
    steps = listOf(
        Own(
            TheoryCard(
                id = "request-hangs-situation",
                title = "Запрос висит",
                subtitle = "ситуация",
                definition = "Сервер под нагрузкой не отвечает, и спиннер на экране крутится 30 секунд — пока " +
                    "не сдастся сеть.\n" +
                    "Хочется ждать не больше 3 секунд, а дальше показать данные из кэша.",
                analogy = "Ждёшь автобус 10 минут, потом вызываешь такси.",
            ),
        ),
        Own(
            TheoryCard(
                id = "with-timeout-first-look",
                title = "withTimeout",
                subtitle = "отмена по таймеру",
                definition = "`withTimeout(3000) { … }` отменяет блок, если он не успел за 3 с, и бросает " +
                    "`TimeoutCancellationException` — это тоже отмена.\n" +
                    "`withTimeoutOrNull` вместо исключения вернёт `null` — удобно для запасного варианта.\n" +
                    "Непойманный таймаут в `launch` тихо завершит корутину, без ошибки: спиннер останется.",
                analogy = "Будильник на ожидание: зазвонил — бросаешь ждать и идёшь к плану Б.",
                code = """
                    val feed = withTimeoutOrNull(3000) {
                        api.load()
                    } ?: cache.feed()
                """.trimIndent(),
            ),
        ),
        Experiment(
            6,
            "with-timeout",
            description = "Загрузка на 3 с с лимитом 1 с. \"timeout\": withTimeout бросает " +
                "TimeoutCancellationException — корутина ✕, ошибки в логе нет. \"orNull\": withTimeoutOrNull " +
                "возвращает null, и корутина идёт дальше. CoroutineName — подпись дорожки.",
        ),
        Own(
            TheoryCard(
                id = "timeout-is-cancellation",
                title = "Таймаут — та же отмена",
                subtitle = "и тоже просьба",
                definition = "Таймер только ставит блоку флаг \"отменён\", как `cancel()` (урок " +
                    "${lessonNumber("cancel-is-request")}).\n" +
                    "Блок с suspend-вызовами остановится вовремя. Цикл без проверок или блокирующий вызов " +
                    "досчитают до конца — и `withTimeout` вернёт результат, будто таймаута не было.",
                analogy = "Будильник не поможет тому, кто спит в берушах.",
            ),
        ),
        Experiment(6, "timeout-deaf-loop"),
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
                    "Лучше `withTimeoutOrNull(3000) { … } ?: cache.feed()` — или поймать таймаут и показать " +
                    "ошибку.",
            ),
        ),
    ),
)

private val cancelGoesDown = Claim("корутины scope — дерево: отмена идёт вниз до внуков, отмена ребёнка вверх не идёт")
private val treeBreaks = Claim(
    "`launch(Job())` и `GlobalScope.launch` рвут дерево: отмена scope такую корутину не достанет",
)

/*
 * Ситуация «ушёл с экрана, а загрузка идёт» → structured concurrency → опыт: отмена до внуков → как дерево рвут
 * (Job(), GlobalScope) → опыт: сирота живёт → проверь себя. Что родитель ждёт детей и отмена идёт к ним — урок 7;
 * здесь — всё дерево и как его не порвать.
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
                definition = "Экран закрыли, `viewModelScope` отменился — загрузка ленты остановилась. А " +
                    "отправка аналитики продолжает идти и через минуту пишет в уже закрытый экран.\n" +
                    "Её тоже запускали из ViewModel. Почему отмена её не достала?",
                analogy = "Свет во всём доме выключили рубильником, а одна лампа на батарейке горит.",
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
                    "• Родитель ждёт всех потомков, даже внуков.\n" +
                    "• Отмена идёт вниз по всему дереву.\n" +
                    "• Отмена ребёнка вверх не идёт: родитель и братья работают дальше.\n" +
                    "Поэтому, отменив scope экрана, отменяешь всю его работу — ничего не теряется.",
                analogy = "Рубильник щитка: опустил — погасло всё, что к нему подключено.",
            ),
        ),
        Experiment(
            5,
            "cancel-down",
            description = "Через 1 с отменяют \"parent\". Отмена доходит до детей и до внука — каждого " +
                "отменять не нужно. CoroutineName — подпись дорожки.",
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
                    "нужен свой scope с нужным сроком жизни (урок ${lessonNumber("where-coroutines-live")}). С " +
                    "kotlinx.coroutines 1.11 IDE подсвечивает " +
                    "`Job()` в `launch`.",
                analogy = "Лампу подключили к своей батарейке — рубильник щитка до неё не дотянется.",
            ),
        ),
        Experiment(
            5,
            "broken-tree",
            description = "С Job() в launch \"orphan\" больше не ребёнок — на таймлайне не вложен. Через 1 с " +
                "отменяют \"parent\": \"normal child\" отменён вместе с ним, а сирота все 5 с пишет «ещё " +
                "работаю». CoroutineName — подпись дорожки.",
        ),
        Own(
            TheoryCard(
                id = "what-cancels-check",
                title = "Что отменится",
                subtitle = "проверь себя",
                question = "`scope` экрана отменили. Какие из корутин A, B, C остановятся?",
                code = """
                    scope.launch {
                        launch { a() }
                        launch(Job()) { b() }
                        GlobalScope.launch { c() }
                    }
                """.trimIndent(),
                definition = "Только A: она ребёнок корутины из `scope`.\n" +
                    "B — ребёнок нового `Job()`, C — без родителя. Обе доработают сами, хоть экран и закрыт.",
            ),
        ),
    ),
)

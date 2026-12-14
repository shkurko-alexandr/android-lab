package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.experiments.cancellation.cancellationExperiments
import shkurko.lab.coroutines.experiments.structured.structuredExperiments
import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Card
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.kit.theory.TheoryCard

/**
 * Модуль 5 — как корутина узнаёт об отмене, что успевает убрать и как отмена идёт по дереву. Сквозной пример — редактор
 * фото из модулей 0 и 4: фильтр `blur`, отправка фото, черновик, статистика.
 */
internal val cancellationModule: LessonModule by lazy {
    LessonModule(
        number = 5,
        title = "Отмена",
        subtitle = "отмена — просьба, чистка, таймауты, дерево корутин",
        lessons = listOf(cancelIsRequest, cancellationCleanup, timeouts, coroutineTree),
    )
}

private val cancelStopsAtSuspend = Claim(
    "отменённая корутина останавливается только в suspend-вызове библиотеки корутин",
)
private val loopChecksItself =
    Claim("долгий цикл без suspend-вызовов проверяет отмену сам на каждом шаге: `ensureActive()` или `isActive`")

/*
 * Ситуация «отменил, а он считает» → кооперативная отмена → опыт: отправка и фильтр под одной отменой → ensureActive
 * и isActive → опыт: фильтр с проверкой → проверь себя: suspend, блокирующий вызов и isActive в цикле.
 */
private val cancelIsRequest = Lesson(
    number = 14,
    id = "cancel-is-request",
    title = "Отмена — просьба",
    question = "Почему после cancel() корутина иногда работает дальше?",
    goal = "написать долгий цикл так, чтобы он останавливался по cancel().",
    introduces = listOf(Concepts.cooperativeCancellation, Concepts.ensureActive),
    claims = listOf(cancelStopsAtSuspend, loopChecksItself),
    steps = listOf(
        Card(
            TheoryCard(
                id = "cancel-did-not-stop-situation",
                title = "Отменил, а он считает",
                subtitle = "ситуация",
                definition = "Редактор фото. Фильтр `blur` обрабатывает 6 фото на `Dispatchers.Default`, по " +
                    "0.5s счёта на каждое. Пользователь передумал и нажал «Отмена» — вызвали `job.cancel()`.\n" +
                    "А фильтр работает дальше: цикл обработал все 6 фото, будто отмены не было. Почему?",
                code = """
                    job = scope.launch(
                        Dispatchers.Default,
                    ) {
                        for (photo in photos) blur(photo)
                    }
                    // нажали «Отмена»
                    job.cancel()
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "cooperative-cancellation-first-look",
                title = "Cooperative Cancellation",
                subtitle = "кооперативная отмена",
                definition = "`cancel()` корутину не обрывает, а только помечает отменённой. Остановиться " +
                    "корутина должна сама — поэтому отмену называют кооперативной.\n" +
                    "Отмену проверяют suspend-функции библиотеки корутин. На них построены вызовы сети и базы, " +
                    "поэтому запрос к серверу отмена обрывает сразу. В опытах такой запрос изображает `delay`.\n" +
                    "**Код без suspend-вызовов отмену не замечает**: цикл с вычислениями идёт до конца.",
                analogy = "Заказ отменили, а повар в наушниках и дожаривает: узнает об отмене, только когда " +
                    "снимет наушники.",
            ),
            serves = listOf(cancelStopsAtSuspend),
        ),
        Experiment(cancellationExperiments, "cpu-loop-ignores-cancel", serves = listOf(cancelStopsAtSuspend)),
        Card(
            TheoryCard(
                id = "ensure-active-first-look",
                title = "ensureActive",
                subtitle = "проверить отмену самому",
                definition = "Долгий цикл без suspend-вызовов сам не остановится. Проверять в нём отмену — " +
                    "обязанность разработчика: проверку ставят в начале каждого шага цикла.\n" +
                    "• `ensureActive()` останавливает отменённую корутину на этой строке;\n" +
                    "• `isActive` после отмены возвращает `false` — можно выйти из цикла самому и перед этим " +
                    "сохранить сделанное.",
                analogy = "Повар снимает наушники после каждой котлеты — и слышит, что заказ отменили.",
                code = """
                    for (photo in photos) {
                        ensureActive()
                        blur(photo)
                    }
                """.trimIndent(),
            ),
            serves = listOf(loopChecksItself),
        ),
        Experiment(cancellationExperiments, "loop-checks-cancel", serves = listOf(loopChecksItself)),
        Card(
            TheoryCard(
                id = "which-loop-stops-check",
                title = "Какие остановятся",
                subtitle = "проверь себя",
                question = "Каждый цикл отменили посреди работы. Какие остановятся, не дойдя до конца? " +
                    "`api.upload` ждёт ответа suspend-вызовом библиотеки корутин, `sdk.upload` — блокирующим вызовом.",
                code = "// 1\n" +
                    "for (p in photos) api.upload(p)\n" +
                    "// 2\n" +
                    "for (p in photos) sdk.upload(p)\n" +
                    "// 3\n" +
                    "while (isActive) blur(nextPhoto())",
                definition = "1. Да: suspend-вызов внутри `api.upload` заметит отмену.\n" +
                    "2. Нет: блокирующий вызов отмену не проверяет — уйдут все фото.\n" +
                    "3. Да, после текущего `blur`: `isActive` станет `false`, и цикл выйдет.",
            ),
            serves = listOf(cancelStopsAtSuspend, loopChecksItself),
        ),
    ),
)

private val cancelIsException = Claim(
    "отмена доходит до кода исключением `CancellationException` из suspend-вызова и тихо завершает корутину",
)
private val catchSwallowsCancel = Claim(
    "`catch (e: Exception)` ловит и `CancellationException`, поэтому его ловят раньше и бросают дальше",
)
private val finallyNeedsNonCancellable = Claim(
    "в `finally` отменённой корутины suspend-вызов сразу бросает, поэтому уборку с ожиданием оборачивают в " +
        "`withContext(NonCancellable)`",
)

/*
 * Ситуация «отменил — и увидел ошибку» → CancellationException → catch (e: Exception) ловит и его → опыт: catch
 * Exception без rethrow и с ним → finally и NonCancellable → опыт: черновик в finally без обёртки и с ней →
 * проверь себя: обычный и suspend-вызов в finally.
 */
private val cancellationCleanup = Lesson(
    number = 15,
    id = "cancellation-cleanup",
    title = "CancellationException и чистка",
    question = "Как отмена проходит через try, catch и finally?",
    goal = "написать try / catch / finally так, чтобы отмена не терялась, а уборка доходила до конца.",
    introduces = listOf(Concepts.cancellationException, Concepts.finallyCleanup, Concepts.nonCancellable),
    claims = listOf(cancelIsException, catchSwallowsCancel, finallyNeedsNonCancellable),
    steps = listOf(
        Card(
            TheoryCard(
                id = "cancelled-but-alive-situation",
                title = "Ошибка после «Отмены»",
                subtitle = "ситуация",
                definition = "Редактор фото. Пользователь отправлял фото и передумал — нажал «Отмена», " +
                    "корутину отменили.\n" +
                    "А приложение показало «Не удалось отправить». Пользователь ничего не сломал: отменил сам. " +
                    "Почему отменённая корутина показала ошибку?",
                code = """
                    job = scope.launch {
                        try {
                            api.upload(photo)
                        } catch (e: Exception) {
                            showError(e)
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "cancellation-exception-first-look",
                title = "CancellationException",
                subtitle = "исключение отмены",
                definition = "`cancel()` только помечает корутину отменённой. Останавливает её исключение: " +
                    "suspend-вызов замечает отмену и бросает исключение отмены.\n" +
                    "Исключение отмены выходит из всех функций корутины и долетает до её `launch`. `launch` " +
                    "завершает корутину тихо: это не ошибка, поэтому приложение не падает, а родитель и " +
                    "соседние корутины работают дальше.\n" +
                    "Если поймать исключение отмены по дороге, код после `catch` выполнится, хотя корутина " +
                    "отменена.",
                code = """
                    scope.launch {
                        // нажали «Отмена» во время upload:
                        // вызов бросит исключение отмены
                        api.upload(photo)
                        showDone() // не выполнится
                    }
                """.trimIndent(),
            ),
            serves = listOf(cancelIsException),
        ),
        Card(
            TheoryCard(
                id = "catch-exception-catches-cancel",
                title = "catch и отмена",
                subtitle = "отмену не ловить",
                definition = "`catch (e: Exception)` и `runCatching` перехватывают и исключение отмены. Корутина " +
                    "не останавливается — отмена сломана.\n" +
                    "Поэтому исключение отмены ловят первым и бросают дальше. В больших проектах это выносят " +
                    "в свою функцию — аналог `runCatching`, который пропускает отмену.",
                code = """
                    try {
                        api.upload(photo)
                    } catch (e: CancellationException) {
                        throw e // отмена идёт дальше
                    } catch (e: Exception) {
                        showError(e)
                    }
                """.trimIndent(),
            ),
            serves = listOf(catchSwallowsCancel),
        ),
        Experiment(
            cancellationExperiments,
            "catch-swallows-cancel",
            serves = listOf(cancelIsException, catchSwallowsCancel),
        ),
        Card(
            TheoryCard(
                id = "finally-non-cancellable-first-look",
                title = "finally и NonCancellable",
                subtitle = "уборка после отмены",
                definition = "Иногда после отмены надо завершить дела: например, сохранить черновик. Для этого " +
                    "есть блок `finally`.\n" +
                    "Но вызвать suspend-функцию после отмены не получится: корутина уже отменена, и вызов сразу " +
                    "бросит исключение отмены. Так и в `finally`, и в `catch`.\n" +
                    "Такой вызов оборачивают в `withContext` с `NonCancellable`. `NonCancellable` — это `Job`, " +
                    "который нельзя отменить, поэтому внутри блока suspend-вызовы работают как обычно.",
                code = """
                    try {
                        api.upload(photo)
                    } finally {
                        withContext(NonCancellable) {
                            drafts.save(photo) // suspend
                        }
                    }
                """.trimIndent(),
            ),
            serves = listOf(finallyNeedsNonCancellable),
        ),
        Experiment(cancellationExperiments, "finally-non-cancellable", serves = listOf(finallyNeedsNonCancellable)),
        Card(
            TheoryCard(
                id = "what-runs-after-cancel-check",
                title = "Что выполнится",
                subtitle = "проверь себя",
                question = "Отправку отменили во время `api.upload`. Какие строки `finally` выполнятся? " +
                    "`file.delete()` — обычная функция, `drafts.save` — suspend-функция, которая ждёт базу.",
                code = """
                    try {
                        api.upload(photo)
                    } finally {
                        file.delete() // временный файл
                        drafts.save(photo) // suspend
                    }
                """.trimIndent(),
                definition = "• `file.delete()` выполнится: обычная функция отмену не проверяет.\n" +
                    "• `drafts.save` не выполнится: корутина отменена. Чтобы вызвать suspend-функцию после " +
                    "отмены, вызов оборачивают в `withContext` с `NonCancellable`.",
            ),
            serves = listOf(finallyNeedsNonCancellable),
        ),
    ),
)

private val timeoutCancelsBlock = Claim(
    "`withTimeout` отменяет блок, не успевший в срок, и бросает `TimeoutCancellationException` — исключение отмены",
)
private val timeoutOrNullFallback = Claim(
    "`withTimeoutOrNull` в срок вместо исключения возвращает `null`, и корутина идёт дальше к запасному варианту",
)

private val timeoutOnlyMarks = Claim(
    "таймаут только помечает блок отменённым, поэтому блок без suspend-вызовов досчитает и вернёт результат",
)

/*
 * Ситуация «сервер молчит» → withTimeout → withTimeoutOrNull → опыт: спиннер остался, потом встроенные фильтры →
 * таймаут — тоже просьба → опыт: превью под таймаутом без suspend-вызовов → проверь себя: блокирующий SDK под таймаутом.
 */
private val timeouts = Lesson(
    number = 16,
    id = "timeouts",
    title = "Таймауты",
    question = "Как не ждать ответ дольше заданного времени?",
    goal = "ограничить ожидание ответа и показать запасной вариант.",
    introduces = listOf(Concepts.timeout),
    claims = listOf(timeoutCancelsBlock, timeoutOrNullFallback, timeoutOnlyMarks),
    steps = listOf(
        Card(
            TheoryCard(
                id = "request-hangs-situation",
                title = "Сервер молчит",
                subtitle = "ситуация",
                definition = "Редактор фото загружает с сервера список фильтров. Сервер под нагрузкой молчит, " +
                    "и спиннер крутится 30s — пока не сдастся сеть.\n" +
                    "Хочется ждать не больше 2s, а потом показать встроенные фильтры. Как ограничить ожидание?",
                code = """
                    showSpinner()
                    val filters = api.filters() // 30s
                    show(filters)
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "with-timeout-first-look",
                title = "withTimeout",
                subtitle = "отмена по таймеру",
                definition = "`withTimeout` ограничивает время блока — здесь 2s. Блок не успел — `withTimeout` " +
                    "отменяет его и бросает исключение отмены.\n" +
                    "Если исключение не поймать, корутина тихо завершится: код после `withTimeout` не выполнится.",
                code = """
                    // блок не успел за 2s — withTimeout
                    // бросит исключение отмены:
                    // TimeoutCancellationException
                    val filters = withTimeout(2.seconds) {
                        api.filters()
                    }
                """.trimIndent(),
            ),
            serves = listOf(timeoutCancelsBlock),
        ),
        Card(
            TheoryCard(
                id = "with-timeout-or-null-first-look",
                title = "withTimeoutOrNull",
                subtitle = "запасной вариант",
                definition = "`withTimeoutOrNull` так же отменяет блок по сроку, но вместо исключения " +
                    "возвращает `null`. Корутина идёт дальше, и через `?:` подставляют запасной вариант — " +
                    "встроенные фильтры.",
                analogy = "Ждёшь друга у входа до семи, а потом идёшь в кино один.",
                code = """
                    val filters =
                        withTimeoutOrNull(2.seconds) {
                            api.filters()
                        } ?: builtInFilters
                """.trimIndent(),
            ),
            serves = listOf(timeoutOrNullFallback),
        ),
        Experiment(
            cancellationExperiments,
            "with-timeout",
            serves = listOf(timeoutCancelsBlock, timeoutOrNullFallback),
        ),
        Card(
            TheoryCard(
                id = "timeout-is-request",
                title = "Таймаут — тоже просьба",
                subtitle = "таймер только помечает",
                definition = "Таймаут останавливает блок так же, как `cancel()`: когда срок вышел, таймер только " +
                    "помечает блок отменённым.\n" +
                    "Блок, который ждёт в suspend-вызове, остановится сразу. А код без suspend-вызовов отмену " +
                    "не заметит: он досчитает до конца, и вызов с таймаутом вернёт его результат, будто срок " +
                    "не вышел.\n" +
                    "Поэтому долгому счёту под таймаутом тоже нужна проверка — `ensureActive()`.",
            ),
            serves = listOf(timeoutOnlyMarks),
        ),
        Experiment(cancellationExperiments, "timeout-deaf-loop", serves = listOf(timeoutOnlyMarks)),
        Card(
            TheoryCard(
                id = "what-user-sees-check",
                title = "SDK под таймаутом",
                subtitle = "проверь себя",
                question = "Старый SDK загружает фильтры блокирующим вызовом — 10s. Ждать готовы 2s. Через " +
                    "сколько секунд код пойдёт дальше и с какими фильтрами?",
                code = """
                    val filters =
                        withTimeoutOrNull(2.seconds) {
                            sdk.loadFilters() // 10s
                        } ?: builtInFilters
                """.trimIndent(),
                definition = "Через 10s, с фильтрами из SDK. Блокирующий вызов отмену не проверяет, как и долгий " +
                    "счёт: таймер пометил блок отменённым, но блок доработал и вернул результат.",
            ),
            serves = listOf(timeoutOnlyMarks),
        ),
    ),
)

private val cancelGoesDownOnly = Claim(
    "отмена идёт по дереву вниз через все уровни, до внуков, но вверх — к родителю и братьям — не идёт",
)
private val treeBreaks = Claim(
    "`launch(Job())` и `GlobalScope.launch` выпадают из дерева: отмена scope такую корутину не достанет",
)

/*
 * Ситуация «статистика пережила экран» → structured concurrency: отмена только вниз → опыт: отмена ребёнка, потом
 * родителя → корутина вне дерева (GlobalScope; launch(Job()) — одной фразой) → опыт: статистика в GlobalScope →
 * проверь себя: отмена корутины из середины дерева. Что родитель ждёт детей и отменяет их — урок 7; здесь — всё дерево и направление отмены.
 */
private val coroutineTree = Lesson(
    number = 17,
    id = "coroutine-tree",
    title = "Дерево корутин",
    question = "Какую работу останавливает отмена scope экрана?",
    goal = "найти корутину, которая выпала из дерева и переживёт экран.",
    introduces = listOf(Concepts.coroutineTree),
    claims = listOf(cancelGoesDownOnly, treeBreaks),
    steps = listOf(
        Card(
            TheoryCard(
                id = "upload-outlived-screen-situation",
                title = "Статистика пережила экран",
                subtitle = "ситуация",
                definition = "Экран редактора закрыли, и `viewModelScope` отменил свои корутины: отправка фото " +
                    "остановилась. А статистика отправляется дальше, хотя экрана уже нет.\n" +
                    "Отправку фото и статистику начинает одна и та же корутина. Почему отмена остановила " +
                    "отправку фото и не достала статистику?",
                code = """
                    viewModelScope.launch {
                        launch { upload(photo) }
                        sendStats()
                    }
                    fun sendStats() {
                        GlobalScope.launch { api.stats() }
                    }
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "structured-concurrency-first-look",
                title = "Structured Concurrency",
                subtitle = "вся работа — одно дерево",
                definition = "Корутина, запущенная внутри другой, становится её ребёнком. Так вся работа экрана " +
                    "связана в дерево.\n" +
                    "Дерево нужно, чтобы ничего не терялось: отменили родителя — остановятся все, кто под ним, " +
                    "на любой глубине. Вниз идёт не исключение, а пометка: каждая корутина под родителем " +
                    "получает своё исключение отмены.\n" +
                    "В обратную сторону отмена не действует: отменили ребёнка — родитель и соседи работают " +
                    "дальше.\n" +
                    "Это и называют structured concurrency: корутину запускают внутри родителя, а не саму " +
                    "по себе.",
                analogy = "Щиток: общий рубильник гасит всю квартиру, рубильник комнаты — только её свет.",
            ),
            serves = listOf(cancelGoesDownOnly),
        ),
        Experiment(structuredExperiments, "cancel-down", serves = listOf(cancelGoesDownOnly)),
        Card(
            TheoryCard(
                id = "broken-tree-first-look",
                title = "Корутина вне дерева",
                subtitle = "запуск в чужом scope",
                definition = "В дерево экрана корутина попадает, только если её запустили в scope экрана или " +
                    "внутри его корутины.\n" +
                    "`GlobalScope.launch` запускает корутину в другом scope — общем на всё приложение, его никто " +
                    "не отменяет. Отмена экрана такую корутину не достанет, и она переживёт экран.\n" +
                    "Так же выпадает из дерева `launch(Job())`: родителем корутины становится `Job` из скобок, " +
                    "а не корутина экрана.",
                analogy = "Лампу подключили к своей батарейке — рубильник щитка до неё не дотянется.",
            ),
            serves = listOf(treeBreaks),
        ),
        Experiment(structuredExperiments, "broken-tree", serves = listOf(treeBreaks)),
        Card(
            TheoryCard(
                id = "what-cancels-check",
                title = "Что отменится",
                subtitle = "проверь себя",
                question = "Это код внутри корутины экрана. Что остановит `filter.cancel()`: фильтр, превью, " +
                    "отправку? Все три функции — suspend и ждут сервер.",
                code = """
                    val filter = launch {
                        launch { loadPreview(photo) }
                        applyFilter(photo)
                    }
                    launch { upload(photo) }
                    filter.cancel()
                """.trimIndent(),
                definition = "• Фильтр и превью остановятся: отмена идёт вниз, а превью — ребёнок фильтра.\n" +
                    "• Отправка и сама корутина экрана работают дальше: вверх и к соседям отмена не идёт.",
            ),
            serves = listOf(cancelGoesDownOnly),
        ),
    ),
)

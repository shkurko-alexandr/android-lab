package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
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
        Own(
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
        Own(
            TheoryCard(
                id = "cooperative-cancellation-first-look",
                title = "Cooperative Cancellation",
                subtitle = "кооперативная отмена",
                definition = "`cancel()` корутину не обрывает, а только помечает отменённой. Остановиться она " +
                    "должна сама — поэтому отмену называют кооперативной.\n" +
                    "Отмену проверяют suspend-вызовы библиотеки корутин, например `delay`. В отменённой " +
                    "корутине они обрывают ожидание сразу и останавливают её.\n" +
                    "**Цикл без suspend-вызовов отмену не замечает** и идёт до конца.",
                analogy = "Заказ отменили, а повар в наушниках и дожаривает: узнает об отмене, только когда " +
                    "снимет наушники.",
            ),
            serves = listOf(cancelStopsAtSuspend),
        ),
        Experiment(6, "cpu-loop-ignores-cancel", serves = listOf(cancelStopsAtSuspend)),
        Own(
            TheoryCard(
                id = "ensure-active-first-look",
                title = "ensureActive",
                subtitle = "проверить отмену самому",
                definition = "Долгий цикл без suspend-вызовов проверяет отмену сам, в начале каждого шага:\n" +
                    "• `ensureActive()` останавливает отменённую корутину прямо здесь — тем же способом, что и " +
                    "suspend-вызов;\n" +
                    "• `isActive` внутри корутины — её собственный, как `job.isActive` в уроке " +
                    "${lessonNumber("launch-and-job")}: после отмены он `false`, и из цикла можно выйти по-своему.",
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
        Experiment(6, "loop-checks-cancel", serves = listOf(loopChecksItself)),
        Own(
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
    "`catch (e: Exception)` ловит и `CancellationException`, а `catch (e: IOException)` пропускает его",
)
private val finallyNeedsNonCancellable = Claim(
    "в `finally` отменённой корутины suspend-вызов сразу бросает, поэтому уборку с ожиданием оборачивают в " +
        "`withContext(NonCancellable)`",
)

/*
 * Ситуация «отменил — и увидел ошибку» → CancellationException → catch (e: Exception) ловит и его → опыт: catch
 * Exception и catch IOException → finally и NonCancellable → опыт: черновик в finally без обёртки и с ней →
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
        Own(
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
        Own(
            TheoryCard(
                id = "cancellation-exception-first-look",
                title = "CancellationException",
                subtitle = "исключение отмены",
                definition = "Отменённой корутине надо бросить работу на полпути: выйти из всех функций, в " +
                    "которых она сейчас находится. Для этого в Kotlin уже есть готовый механизм — исключение.\n" +
                    "Suspend-вызов замечает отмену и бросает исключение отмены. Исключение отмены поднимается " +
                    "по вызовам до `launch`, и корутина завершается.\n" +
                    "Исключение отмены — не ошибка, а обычная остановка. Поэтому `launch` не роняет из-за него " +
                    "приложение и ничего не пишет в лог.",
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
        Own(
            TheoryCard(
                id = "catch-exception-catches-cancel",
                title = "catch и отмена",
                subtitle = "широкий catch ловит отмену",
                definition = "Исключение отмены — подкласс `Exception`. Поэтому `catch (e: Exception)` " +
                    "поймает и исключение отмены. Корутина не остановится: она пойдёт дальше и покажет " +
                    "«Не удалось отправить», хотя человек сам нажал «Отмена».\n" +
                    "Чтобы отмена работала, ловят только то, что умеют обработать: у сети это `IOException`. " +
                    "Исключение отмены такой `catch` пропустит.\n" +
                    "Так же проглатывает отмену `runCatching` из Kotlin: внутри него тот же широкий `catch`.",
                code = """
                    try {
                        api.upload(photo)
                    } catch (e: IOException) {
                        showError(e) // только сеть
                    }
                """.trimIndent(),
            ),
            serves = listOf(catchSwallowsCancel),
        ),
        Experiment(6, "catch-swallows-cancel", serves = listOf(cancelIsException, catchSwallowsCancel)),
        Own(
            TheoryCard(
                id = "finally-non-cancellable-first-look",
                title = "finally и NonCancellable",
                subtitle = "уборка после отмены",
                definition = "После отмены надо убрать за собой: например, сохранить черновик. Уборку пишут в " +
                    "`finally`: он выполняется и после отмены.\n" +
                    "Но корутина уже отменена, и suspend-вызов в `finally` сразу бросит исключение отмены. " +
                    "Черновик не сохранится.\n" +
                    "Поэтому уборку с ожиданием оборачивают в `withContext` с `NonCancellable`. `withContext` " +
                    "выполняет блок с другим контекстом: раньше мы меняли так dispatcher, а здесь — `Job`. " +
                    "У блока свой `Job`, который нельзя отменить, поэтому suspend-вызовы внутри работают как обычно.",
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
        Experiment(6, "finally-non-cancellable", serves = listOf(finallyNeedsNonCancellable)),
        Own(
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
                    "• `drafts.save` не выполнится: в отменённой корутине suspend-вызов сразу бросит исключение " +
                    "отмены. Чтобы черновик сохранился, запись оборачивают в `withContext` с `NonCancellable`.",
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

/*
 * Ситуация «сервер молчит» → withTimeout → опыт: спиннер остался → withTimeoutOrNull → опыт: встроенные фильтры →
 * проверь себя: таймаут над blur без suspend-вызовов (перенос урока 14: таймер только помечает блок отменённым).
 */
private val timeouts = Lesson(
    number = 16,
    id = "timeouts",
    title = "Таймауты",
    question = "Как не ждать ответ дольше заданного времени?",
    goal = "ограничить ожидание ответа и показать запасной вариант.",
    introduces = listOf(Concepts.timeout),
    claims = listOf(timeoutCancelsBlock, timeoutOrNullFallback),
    steps = listOf(
        Own(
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
        Own(
            TheoryCard(
                id = "with-timeout-first-look",
                title = "withTimeout",
                subtitle = "отмена по таймеру",
                definition = "`withTimeout` ждёт блок не дольше срока — здесь 2s. Не успел — отменяет блок и " +
                    "бросает исключение отмены.\n" +
                    "Дальше всё как в уроке ${lessonNumber("cancellation-cleanup")}: непойманное, оно тихо " +
                    "завершит корутину.",
                code = """
                    // не успел за 2s — бросит
                    // TimeoutCancellationException,
                    // наследник CancellationException
                    val filters = withTimeout(2.seconds) {
                        api.filters()
                    }
                """.trimIndent(),
            ),
            serves = listOf(timeoutCancelsBlock),
        ),
        Experiment(6, "with-timeout", serves = listOf(timeoutCancelsBlock)),
        Own(
            TheoryCard(
                id = "with-timeout-or-null-first-look",
                title = "withTimeoutOrNull",
                subtitle = "запасной вариант",
                definition = "`withTimeoutOrNull` так же отменяет блок в срок, но вместо исключения возвращает " +
                    "`null`. Корутина идёт дальше, и через `?:` можно подставить запасной вариант — встроенные " +
                    "фильтры.",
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
        Experiment(6, "with-timeout-or-null", serves = listOf(timeoutOrNullFallback)),
        Own(
            TheoryCard(
                id = "what-user-sees-check",
                title = "Превью за 2s",
                subtitle = "проверь себя",
                question = "Превью фильтра ждут не дольше 2s, иначе показывают оригинал. `blur` считает 3s, " +
                    "suspend-вызовов в нём нет. Через сколько экран покажет хоть что-то?",
                code = """
                    val shown =
                        withTimeoutOrNull(2.seconds) {
                            blur(photo) // 3s
                        } ?: photo
                    show(shown)
                """.trimIndent(),
                definition = "Через 3s — и это фото с фильтром, а не оригинал. Таймер только помечает блок " +
                    "отменённым, как `cancel()`, а `blur` без suspend-вызовов этого не заметит (урок " +
                    "${lessonNumber("cancel-is-request")}): досчитает, и `withTimeoutOrNull` вернёт его результат.",
            ),
            serves = listOf(timeoutOrNullFallback),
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
 * Ситуация «пережила экран» → structured concurrency: отмена только вниз → опыт: отмена ребёнка, потом родителя → как
 * дерево рвут (Job(), GlobalScope) → опыт: статистика без родителя → проверь себя. Что родитель ждёт детей и отменяет
 * их — урок 7; здесь — всё дерево, направление отмены и как его не порвать.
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
        Own(
            TheoryCard(
                id = "upload-outlived-screen-situation",
                title = "Пережила экран",
                subtitle = "ситуация",
                definition = "Экран редактора закрыли, `viewModelScope` отменился — отправка фото остановилась. " +
                    "А отправка статистики идёт дальше и через минуту пишет в закрытый экран.\n" +
                    "Её запускает `sendStats()` из той же корутины ViewModel. Почему отмена её не достала?",
                code = """
                    viewModelScope.launch {
                        launch { upload(photo) }
                        sendStats() // запускает корутину
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "structured-concurrency-first-look",
                title = "Structured Concurrency",
                subtitle = "структурная конкурентность",
                definition = "Корутины scope образуют дерево: у запущенных прямо в scope родитель — сам scope, у " +
                    "детей — свои дети. Это правило и называют structured concurrency.\n" +
                    "Отмена идёт вниз, как в уроке ${lessonNumber(
                        "launch-and-job",
                    )}, но не только к детям, а через все " +
                    "уровни — до внуков и глубже. А вверх она не идёт: отменили ребёнка — родитель и братья работают дальше.",
                analogy = "Щиток: общий рубильник гасит всю квартиру, рубильник комнаты — только её свет.",
            ),
            serves = listOf(cancelGoesDownOnly),
        ),
        Experiment(5, "cancel-down", serves = listOf(cancelGoesDownOnly)),
        Own(
            TheoryCard(
                id = "broken-tree-first-look",
                title = "Как рвут дерево",
                subtitle = "корутина без родителя",
                definition = "• `launch(Job())` — родителем новой корутины становится `Job()` из скобок (урок " +
                    "${lessonNumber("coroutine-context")}), а у него родителя нет.\n" +
                    "• `GlobalScope.launch` — `GlobalScope` никто не отменяет, родителя у корутины нет вовсе.\n" +
                    "Такую корутину отмена scope не достанет, и она переживёт экран. Иногда это нужно нарочно — " +
                    "как сделать правильно, разберём позже.",
                analogy = "Лампу подключили к своей батарейке — рубильник щитка до неё не дотянется.",
            ),
            serves = listOf(treeBreaks),
        ),
        Experiment(5, "broken-tree", serves = listOf(treeBreaks)),
        Own(
            TheoryCard(
                id = "what-cancels-check",
                title = "Что отменится",
                subtitle = "проверь себя",
                question = "Экран закрыли, `scope` отменён. Какие из трёх работ остановятся?",
                code = """
                    scope.launch {
                        launch { upload(photo) }
                        launch(Job()) {
                            launch { sendStats() }
                        }
                        GlobalScope.launch { syncDrafts() }
                    }
                """.trimIndent(),
                definition = "Только `upload`.\n" +
                    "• `sendStats` доработает: её корутина — ребёнок корутины с `Job()`, а та выпала из дерева. " +
                    "Отмена scope не доходит ни до неё, ни до её детей.\n" +
                    "• `syncDrafts` в `GlobalScope` — без родителя вовсе.",
            ),
            serves = listOf(cancelGoesDownOnly, treeBreaks),
        ),
    ),
)

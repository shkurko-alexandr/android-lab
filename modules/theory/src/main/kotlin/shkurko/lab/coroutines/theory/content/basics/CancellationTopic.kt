package shkurko.lab.coroutines.theory.content.basics

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Порядок повторяет уроки: 5 structured concurrency → 6 отмена → 7 ошибки.
 */
val cancellationTopic = TheoryTopic(
    title = "Отмена и ошибки",
    subtitle = "structured concurrency, отмена, исключения, supervisor",
    cards = listOf(
        TheoryCard(
            title = "Structured concurrency",
            subtitle = "структурная конкурентность",
            definition = "Корутины живут в дереве:\n" +
                "• ребёнок не переживёт родителя;\n" +
                "• родитель ждёт детей;\n" +
                "• отмена идёт вниз, ошибка — вверх.\n" +
                "Поэтому корутины не теряются и не утекают.",
            analogy = "Экскурсия: автобус не уедет, пока все из группы не вернутся.",
            code = """
                coroutineScope {
                    launch { loadA() }
                    launch { loadB() }
                } // сюда дойдём, когда A и B закончатся
            """.trimIndent(),
            lessons = listOf(
                lesson(5, "Весь урок: вложенность дорожек на таймлайне повторяет дерево Job"),
            ),
        ),
        TheoryCard(
            title = "Cancellation",
            subtitle = "отмена",
            definition = "Просьба остановиться. Кооперативная: корутина заметит её только\n" +
                "• в точке приостановки;\n" +
                "• при явной проверке: isActive, ensureActive(), yield().\n" +
                "Цикл с вычислениями без проверок отмену не услышит.",
            analogy = "Попросить человека остановиться: он остановится, когда услышит.",
            code = """
                while (isActive) {   // проверяем отмену
                    processNextChunk()
                }
                // или ensureActive() внутри цикла
            """.trimIndent(),
            lessons = listOf(
                lesson(5, "«Отмена идёт вниз»: все дети получили ✕"),
                lesson(6, "CPU-цикл без проверок, NonCancellable, таймауты"),
            ),
        ),
        TheoryCard(
            title = "CancellationException",
            subtitle = "исключение отмены",
            definition = "Исключение, которым корутина выходит при отмене. Это нормальное завершение, а не ошибка.\n" +
                "Его не логируют как сбой и не «проглатывают» в catch — иначе отмена сломается.",
            analogy = "Свисток «конец игры»: это не травма, лечить её не нужно.",
            code = """
                try { load() }
                catch (e: CancellationException) {
                    throw e // отмену пропускаем дальше
                }
                catch (e: Exception) { showError(e) }
            """.trimIndent(),
            lessons = listOf(
                lesson(5, "У отменённых дорожек в подписи видна причина — JobCancellationException"),
                lesson(6, "Сценарий, где catch проглатывает отмену, и корутина не останавливается"),
            ),
        ),
        TheoryCard(
            title = "Exception propagation",
            subtitle = "распространение ошибок",
            definition = "Необработанная ошибка в launch поднимается к родителю: он отменяет остальных детей " +
                "и падает сам.\n" +
                "• Ловить ошибку нужно try/catch внутри корутины — вокруг launch он не поможет.\n" +
                "• В async ошибка ждёт вызова await().",
            analogy = "Пожар в одной квартире: эвакуируют весь подъезд.",
            code = """
                scope.launch {
                    try { api.load() }      // ✓ ловим тут
                    catch (e: IOException) { showError(e) }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(5, "«Ошибка идёт вверх»: кто получил ✕ (отменён), а кто 💥 (упал)"),
                lesson(7, "launch и async: где на самом деле ловить ошибки"),
            ),
        ),
        TheoryCard(
            title = "SupervisorJob / supervisorScope",
            subtitle = "независимые дети",
            definition = "Родитель, у которого падение одного ребёнка не отменяет остальных.\n" +
                "Нужен, когда задачи независимы: виджеты на экране, загрузки файлов. viewModelScope устроен " +
                "именно так.",
            analogy = "Квартиры с противопожарными стенами: горит одна, остальные живут дальше.",
            code = """
                supervisorScope {
                    launch { loadWeather() } // упал —
                    launch { loadNews() }    // этот живёт
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(5, "«SupervisorJob: дети независимы» — сравни с «Ошибка идёт вверх»"),
                lesson(7, "Ловушка launch(SupervisorJob()): почему так не работает"),
            ),
        ),
        TheoryCard(
            title = "CoroutineExceptionHandler",
            subtitle = "обработчик непойманных ошибок",
            definition = "Последний рубеж для непойманных исключений в корневых launch.\n" +
                "Корутину он не спасает — только логирует или показывает ошибку. Для async и дочерних корутин " +
                "не срабатывает.",
            analogy = "Бортовой самописец: катастрофу не предотвратит, но запишет, что случилось.",
            code = """
                val handler =
                    CoroutineExceptionHandler { _, e ->
                        log(e.message)
                    }
                scope.launch(handler) { risky() }
            """.trimIndent(),
            lessons = listOf(
                lesson(5, "красная строка «💥» в логе — это он"),
                lesson(7, "где обработчик срабатывает, а где молчит"),
            ),
        ),
    ),
)

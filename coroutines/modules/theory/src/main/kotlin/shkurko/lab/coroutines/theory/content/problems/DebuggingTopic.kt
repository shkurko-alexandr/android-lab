package shkurko.lab.coroutines.theory.content.problems

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Отладка — проверка вручную, когда что-то пошло не так. Порядок: сделать корутины видимыми (debug-режим, имена, стек) → логи → Flow → зависания. Android-специфичные инструменты — в конце, subtitle начинается с «Android ·».
 */
val debuggingTopic = TheoryTopic(
    id = "debugging",
    title = "Отладка",
    subtitle = "debug-режим, имена, логи, зависшие корутины",
    about = "Как найти, что пошло не так: debug-режим, имена корутин, логи и зависшие корутины.",
    cards = listOf(
        TheoryCard(
            id = "debug-mode",
            title = "Debug Mode",
            subtitle = "имена корутин и полный стек",
            definition = "Свойство `kotlinx.coroutines.debug` — в Android через `System.setProperty` " +
                "в Application, только для debug-сборки:\n" +
                "• к имени потока добавляется имя корутины: в логах видно, кто что делает;\n" +
                "• в стеке ошибки после `await` или `withContext` видна и вызывающая сторона — " +
                "за строкой \"Coroutine boundary\".",
            analogy = "Бейджи на конференции: сразу видно, кто есть кто.",
            code = """
                System.setProperty(
                    "kotlinx.coroutines.debug", "on"
                )
                // поток: "main @load#12"
                // at (Coroutine boundary)
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(3, "Имена корутин в логе и на таймлайне"),
            ),
        ),
        TheoryCard(
            id = "coroutinename",
            title = "CoroutineName",
            subtitle = "имя для логов и отладчика",
            definition = "CoroutineName в контексте — и в логах, дампах и отладчике видно " +
                "не \"coroutine#47\", а понятное имя.\n" +
                "Дёшево: стоит давать имена всем важным корутинам.",
            analogy = "Подписанная коробка при переезде: не нужно открывать, чтобы понять, что внутри.",
            code = """
                scope.launch(CoroutineName("sync")) {
                    log("старт") // main @sync#3
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(3, "CoroutineName — элемент контекста"),
            ),
        ),
        TheoryCard(
            id = "logs-with-thread",
            title = "Логи с потоком",
            subtitle = "простой приём, который работает всегда",
            definition = "Хелпер, который печатает имя потока рядом с сообщением, отвечает на вопросы " +
                "\"где выполнилось?\" и \"в каком порядке?\".\n" +
                "С debug-режимом в имени потока будет и имя корутины. Так устроен Tracer в уроках.",
            analogy = "Отметка времени и места на каждой фотографии.",
            code = """
                fun log(msg: String) {
                    val thread = Thread.currentThread()
                    println("${'$'}{thread.name}: ${'$'}msg")
                }
                // main @load#12: user loaded
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(1, "Лог опыта: поток и корутина у каждой строки"),
            ),
        ),
        TheoryCard(
            id = "debugging-flow",
            title = "Отладка Flow",
            subtitle = "onStart, onEach, onCompletion",
            definition = "Вставь логирующие операторы в цепочку: видно, когда поток подписался, " +
                "что прошло через каждый шаг и чем он закончился.\n" +
                "`onCompletion` получает причину: `null` — нормально, иначе ошибка или отмена.",
            analogy = "Датчики на каждом участке трубы.",
            code = """
                repo.items()
                    .onStart { log("start") }
                    .onEach { log("item ${'$'}it") }
                    .onCompletion { log("end ${'$'}it") }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(14, "onCompletion: нормальное завершение, ошибка и отмена"),
            ),
        ),
        TheoryCard(
            id = "debugprobes",
            title = "DebugProbes",
            subtitle = "дамп всех корутин",
            definition = "Модуль kotlinx-coroutines-debug. После `DebugProbes.install()` вызов " +
                "`dumpCoroutines()` печатает все живые корутины: состояние и где каждая приостановлена.\n" +
                "Так ищут зависшие и утёкшие корутины. Для JVM: тесты и отладка.",
            analogy = "Рентген: видно всё, что внутри, не разбирая.",
            code = """
                DebugProbes.install()
                // … воспроизвели зависание …
                DebugProbes.dumpCoroutines()
            """.trimIndent(),
        ),
        TheoryCard(
            id = "android-studio-debugger",
            title = "Отладчик Android Studio",
            subtitle = "Android · вкладка Coroutines",
            definition = "На точке останова вкладка Coroutines показывает все корутины: состояние " +
                "(RUNNING, SUSPENDED), диспетчер и стек каждой — даже приостановленной.\n" +
                "Для JVM-кода (тесты, playground) работает полностью, для Android-процесса — с ограничениями.",
            analogy = "Пауза в игре с картой, где видны все персонажи.",
        ),
        TheoryCard(
            id = "strictmode",
            title = "StrictMode",
            subtitle = "Android · ловить блокировки main",
            definition = "В debug-сборке StrictMode сообщает о работе с диском и сетью на главном потоке: " +
                "пишет в лог или роняет приложение.\n" +
                "Быстро находит забытый `withContext(IO)`.",
            analogy = "Датчик дыма: сработает раньше, чем запахнет гарью.",
            code = """
                StrictMode.setThreadPolicy(
                    ThreadPolicy.Builder()
                        .detectAll().penaltyLog()
                        .build()
                )
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(4, "Main-safety: кто отвечает за переключение потока"),
            ),
        ),
    ),
)

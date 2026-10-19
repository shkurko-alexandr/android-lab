package shkurko.lab.coroutines.theory.content.troubleshooting

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Отладка — проверка вручную, когда что-то пошло не так.
 * Порядок: сделать корутины видимыми (debug-режим, имена, стек) → логи → Flow → зависания.
 * Android-специфичные инструменты — в конце, subtitle начинается с «Android ·».
 */
val debuggingTopic = TheoryTopic(
    id = "debugging",
    title = "Отладка",
    subtitle = "debug-режим, имена, стек, логи, зависшие корутины",
    cards = listOf(
        TheoryCard(
            id = "debug-mode",
            title = "Debug Mode",
            subtitle = "имя корутины в имени потока",
            definition = "Свойство `kotlinx.coroutines.debug` добавляет к имени потока имя и номер корутины: " +
                "в логах сразу видно, какая корутина что делает. Заодно включается stacktrace recovery.\n" +
                "В Android — `System.setProperty` в Application, только для debug-сборки. " +
                "Так сделано в CoroutineLabApp.",
            analogy = "Бейджи на конференции: сразу видно, кто есть кто.",
            code = """
                System.setProperty(
                    "kotlinx.coroutines.debug", "on"
                )
                // поток: "main @load#12"
            """.trimIndent(),
            lessons = listOf(
                lesson(3, "Имена корутин в логе и на таймлайне"),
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
            lessons = listOf(
                lesson(3, "CoroutineName — элемент контекста"),
            ),
        ),
        TheoryCard(
            id = "stacktrace-recovery",
            title = "Stacktrace Recovery",
            subtitle = "восстановление стека",
            definition = "После приостановки стек обрезан: видно только, где упало, но не кто вызвал.\n" +
                "В debug-режиме исключение, прошедшее через `await` или `withContext`, получает куски стека " +
                "вызывающей стороны. Граница отмечена строкой \"Coroutine boundary\".",
            analogy = "Склеенная плёнка: два куска записи, место склейки помечено.",
            code = """
                at Repo.load(Repo.kt:12)
                at (Coroutine boundary)
                at MainVm.refresh(MainVm.kt:30)
            """.trimIndent(),
        ),
        TheoryCard(
            id = "logi-s-potokom",
            title = "Логи с потоком",
            subtitle = "простой приём, который работает всегда",
            definition = "Хелпер, который печатает имя потока рядом с сообщением, отвечает на вопросы " +
                "\"где выполнилось?\" и \"в каком порядке?\".\n" +
                "С debug-режимом в имени потока будет и имя корутины. Так устроен Tracer в уроках.",
            analogy = "Отметка времени и места на каждой фотографии.",
            code = """
                fun log(msg: String) {
                    val thread = Thread.currentThread()
                    println(thread.name + ": " + msg)
                }
                // main @load#12: user loaded
            """.trimIndent(),
            lessons = listOf(
                lesson(1, "Лог урока: поток и корутина у каждой строки"),
            ),
        ),
        TheoryCard(
            id = "otladka-flow",
            title = "Отладка Flow",
            subtitle = "onStart, onEach, onCompletion",
            definition = "Вставь логирующие операторы в цепочку: видно, когда поток подписался, " +
                "что прошло через каждый шаг и чем он закончился.\n" +
                "`onCompletion` получает причину: `null` — нормально, иначе ошибка или отмена.",
            analogy = "Датчики на каждом участке трубы.",
            code = """
                repo.items()
                    .onStart { log("start") }
                    .onEach { log("item " + it) }
                    .onCompletion { log("end " + it) }
            """.trimIndent(),
            lessons = listOf(
                lesson(14, "onCompletion: нормальное завершение, ошибка и отмена"),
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
            id = "otladchik-android-studio",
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
            lessons = listOf(
                lesson(4, "Main-safety: кто отвечает за переключение потока"),
            ),
        ),
    ),
)

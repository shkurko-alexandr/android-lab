package shkurko.lab.coroutines.experiments.l01_suspend

import java.io.IOException
import kotlin.concurrent.thread
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineLanes
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.name
import shkurko.lab.coroutines.experiments.l04_dispatchers.blur

// Урок 1: опыты для экрана. Что изучаем — в Suspend.kt.

val suspendExperiments = ExperimentTopic(
    number = 1,
    title = "suspend и Continuation",
    summary = "Приостановка ≠ блокировка. Continuation — \"закладка\", с которой корутина продолжит работу. " +
        "Как превратить колбэк в suspend-функцию.",
) {
    with(tracer) {
        val doorbell = Doorbell()
        val dialog = SaveDialog()

        listOf(
            Experiment(
                id = "delay-not-blocking",
                title = "delay не блокирует",
                logThreads = true,
                description = "Проверим, держит ли корутина поток, пока ждёт. Корутины C-1…C-3 запущены на одном " +
                    "потоке worker; `name(…)` — наша подпись корутины на таймлайне. Каждая ждёт \"ответа\" через " +
                    "`delay(1000)`. В прошлом модуле три таких запроса с `Thread.sleep` заняли 3s.\n" +
                    "Предскажи: сколько займут эти три?",
                timeline = Timeline(lanes = TimelineLanes.BOTH),
            ) {
                repeat(3) { i ->
                    scope.launch(worker + name("C", i)) {
                        watch()
                        log("начала, сейчас вызову delay")
                        pause(1000)
                        log("продолжила")
                    }
                }
            },

            Experiment(
                id = "thread-sleep-blocks",
                title = "sleep держит поток",
                logThreads = true,
                description = "То же на том же worker, но вместо delay — Thread.sleep(1000): " +
                    "поток занят и не может взять следующую корутину. " +
                    "Они идут по очереди, всё займёт ~3s. Штриховка = поток заблокирован. " +
                    "UI не мёрзнет — заблокирован worker, а не main.",
                timeline = Timeline(startWindow = 4.seconds, lanes = TimelineLanes.BOTH),
            ) {
                repeat(3) { i ->
                    scope.launch(worker + name("C", i)) {
                        watch()
                        log("начала, вызываю Thread.sleep")
                        blockThread(1000)
                        log("закончила")
                    }
                }
            },

            Experiment(
                id = "sleep-freezes-main",
                title = "Thread.sleep на main",
                logThreads = true,
                description = "Thread.sleep(2000) прямо на main. Пульс над таймлайном стоит, " +
                    "кнопки не нажимаются — так выглядит зависший UI. " +
                    "Таймлайн появится, только когда main освободится: рисовать его тоже некому.",
                timeline = Timeline(mainPulse = true, startWindow = 3.seconds, lanes = TimelineLanes.BOTH),
            ) {
                scope.launch(CoroutineName("main-sleep")) {
                    watch()
                    log("вызываю Thread.sleep на main")
                    blockThread(2000)
                    log("main снова свободен")
                }
            },

            Experiment(
                id = "suspend-not-background",
                title = "Фильтр в корутине",
                logThreads = true,
                description = "Корутина \"filter\" запущена в scope экрана и зовёт suspend-функцию applyFilter(). " +
                    "Фильтр размытия изображает blur(2000): 2s вычислений, поток занят. Имя потока — в начале " +
                    "строки лога; пульс main на таймлайне показывает, рисуются ли кадры. На каком потоке пойдёт " +
                    "расчёт? Предскажи и запусти.",
                timeline = Timeline(mainPulse = true, startWindow = 3.seconds, lanes = TimelineLanes.BOTH),
            ) {
                scope.launch(CoroutineName("filter")) {
                    watch()
                    log("вызываю applyFilter()")
                    applyFilter()
                    log("показываю фото")
                }
            },

            Experiment(
                id = "doorbell",
                title = "Звонок: Continuation",
                description =
                    "«Ждать звонка»: suspendCoroutine отдаёт блоку Continuation, блок кладёт его в поле и выходит — " +
                        "корутина приостановлена. «Позвонить»: resume, и корутина продолжается прямо внутри него. " +
                        "Пока она ждёт, пульс main бежит: ждущая корутина на main поток не занимает (так и " +
                        "во viewModelScope).",
                timeline = Timeline(TimelineMode.CHRONOLOGY, mainPulse = true),
                steps = listOf(
                    ExperimentStep("Ждать звонка") {
                        scope.launch(CoroutineName("guest-waiter")) {
                            watch()
                            log("жду гостя (suspendCoroutine)…")
                            val guest = suspended("suspendCoroutine") { doorbell.awaitGuest() }
                            log("пришёл: $guest")
                            pause(800, "встречаю гостя")
                            log("готово")
                        }
                    },
                    ExperimentStep("Позвонить") {
                        logPlain("ring(): до resume")
                        if (doorbell.ring("Соседка")) {
                            logPlain("ring(): после resume")
                        } else {
                            logPlain("ring(): никто не ждал")
                        }
                    },
                ),
            ),

            Experiment(
                id = "two-albums",
                title = "Два альбома",
                logThreads = true,
                description = "Две корутины на главном потоке отправляют по 3 фото: album-1 — по 200ms на фото, " +
                    "album-2 — по 500ms. У каждой свой счёт sent. Пока album-2 отправляет первое фото, album-1 на " +
                    "том же потоке успеет два. Какой счёт напишет album-2 в своей первой строке? Предскажи и " +
                    "запусти.",
                timeline = Timeline(startWindow = 2.seconds, lanes = TimelineLanes.BOTH),
            ) {
                scope.launch(name("album-1")) {
                    watch()
                    var sent = 0
                    repeat(3) {
                        pause(200, "api.upload") // отправка
                        sent++
                        log("отправлено $sent из 3")
                    }
                }
                scope.launch(name("album-2")) {
                    watch()
                    var sent = 0
                    repeat(3) {
                        pause(500, "api.upload") // отправка
                        sent++
                        log("отправлено $sent из 3")
                    }
                }
            },

            Experiment(
                id = "save-dialog",
                title = "Сохранить черновик?",
                description = "Человек закрывает редактор, а черновик не сохранён. Корутина экрана editor " +
                    "спрашивает «Сохранить черновик?» и ждёт; вторая кнопка — ответ «Да». Держит ли ждущая " +
                    "корутина главный поток? Пульс main на таймлайне — отметка каждого кадра. Что будет в логе и " +
                    "пульсе? Предскажи и запусти.",
                timeline = Timeline(TimelineMode.CHRONOLOGY, mainPulse = true),
                steps = listOf(
                    ExperimentStep("Закрыть редактор") {
                        scope.launch(name("editor")) {
                            watch()
                            log("спрашиваю: сохранить черновик?")
                            val yes = suspended("ask()") { dialog.ask() }
                            log("ответ: ${if (yes) "да" else "нет"}")
                        }
                    },
                    ExperimentStep("Нажать «Да»") {
                        dialog.answer(true)
                    },
                ),
            ),

            Experiment(
                id = "callback-to-suspend",
                title = "Колбэк → suspend",
                logThreads = true,
                description = "Старый SDK облака отвечает колбэком на своём потоке cloud-sdk; loadPhoto() на " +
                    "suspendCancellableCoroutine делает из него обычный вызов. На каком потоке продолжит корутина " +
                    "после колбэка? Предскажи и запусти.",
                timeline = Timeline(startWindow = 4.seconds, lanes = TimelineLanes.BOTH),
            ) {
                scope.launch(CoroutineName("editor")) {
                    watch()
                    log("гружу фото из облака")
                    val photo = suspended("loadPhoto") { loadPhoto(cloud, "IMG_01.jpg") }
                    log("показываю $photo")
                }
            },

            Experiment(
                id = "cancel-suspend",
                title = "Закрыли экран",
                description = "Корутина экрана editor грузит фото через мост loadPhoto() на " +
                    "suspendCancellableCoroutine; облако отдаёт фото за 3s. Корутина user — человек: через 1s он " +
                    "закрывает экран. Проверяем, выйдет ли editor из моста сразу и остановится ли загрузка в SDK. " +
                    "Что будет в логе? Предскажи и запусти.",
                timeline = Timeline(startWindow = 4.seconds, logEnds = true),
            ) {
                val editor = scope.launch(name("editor")) {
                    watch()
                    val photo = suspended("loadPhoto") { loadPhoto(cloud, "IMG_01.jpg") }
                    log("показываю $photo")
                }
                scope.launch(name("user")) {
                    watch()
                    pause(1000)
                    log("закрыл экран")
                    editor.cancel()
                }
            },

            Experiment(
                id = "callback-error",
                title = "Фото удалили",
                description = "Человек открывает фото IMG_07.jpg, а его уже удалили из облака. Через секунду SDK " +
                    "зовёт onError на своём потоке cloud-sdk, а мост превращает ошибку в исключение. Проверяем, " +
                    "поймает ли его обычный catch в корутине экрана editor. Что напишет editor? Предскажи и " +
                    "запусти.",
                logThreads = true,
                timeline = Timeline(startWindow = 2.seconds, logEnds = true),
            ) {
                scope.launch(name("editor")) {
                    watch()
                    try {
                        val photo = suspended("suspendCoroutine") {
                            suspendCoroutine { c ->
                                cloud.load(
                                    "IMG_07.jpg",
                                    onDone = { c.resume(it) },
                                    onError = {
                                        c.resumeWithException(it)
                                    },
                                )
                            }
                        }
                        log("показываю $photo")
                    } catch (e: IOException) {
                        log("показываю ошибку: ${e.message}")
                    }
                }
            },

            Experiment(
                id = "threads-1000",
                title = "Потоки и корутины",
                description = "Сравним, во что обходится тысяча ожиданий в потоках и в корутинах. 1000 задач ждут " +
                    "по 1s: сначала каждая в своём потоке, потом каждая в своей корутине. `measureCost` — наш " +
                    "замер: пишет в лог, сколько прибавилось потоков и памяти.\n" +
                    "Предскажи: сколько потоков понадобится тысяче корутин?",
                timeline = null,
            ) {
                scope.launch {
                    watch()
                    measureCost("1000 потоков") {
                        repeat(1000) {
                            thread { Thread.sleep(1000) }
                        }
                    }
                    measureCost("1000 корутин") {
                        repeat(1000) {
                            launch { delay(1000) }
                        }
                    }
                }
            },
        )
    }
}

/** Помечена suspend, но нигде не приостанавливается — просто нагружает текущий поток. */
private suspend fun Tracer.applyFilter() {
    log("считаю фильтр")
    blur(2000) // 2s вычислений
}

package shkurko.lab.coroutines.lessons.l00_threads

import java.util.concurrent.Executors
import kotlin.concurrent.thread
import kotlin.time.Duration.Companion.seconds
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineLanes

// Урок 0: опыты на обычных потоках — для уроков до корутин, в «Опытах» их нет. Что изучаем — в Threads.kt.

val threadsExperiments = ExperimentTopic(
    number = 0,
    title = "Потоки без корутин",
    summary = "Главный поток, блокирующие вызовы, пул потоков и колбэки — как делали асинхронность до корутин.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "main-freeze",
                title = "Sleep на main",
                description = "Нажали «Загрузить», а «запрос» — Thread.sleep(2000) — идёт прямо на главном " +
                    "потоке. Пульс main стоит: кадры не рисуются, касания не доходят. Таймлайн появится, только " +
                    "когда main освободится — рисовать его тоже некому.",
                timeline = Timeline(mainPulse = true, startWindow = 3.seconds, lanes = TimelineLanes.THREADS),
                logThreads = true,
                plainThreads = true,
            ) {
                logPlain("нажали «Загрузить»")
                threadBusy("Thread.sleep(2000)") { Thread.sleep(2000) }
                logPlain("показываем данные")
            },

            Experiment(
                id = "anr",
                title = "ANR вживую",
                description = "Главный поток уснёт на 12 с. Сразу коснись заголовка вверху экрана: касание ждёт " +
                    "ответа, и через ~5 с система покажет «Приложение не отвечает» — это ANR. «Подождать» — " +
                    "поток проснётся, и диалог уйдёт сам. «Закрыть» тоже можно: прогресс сохранён.",
                timeline = Timeline(mainPulse = true, startWindow = 13.seconds, lanes = TimelineLanes.THREADS),
                logThreads = true,
                plainThreads = true,
            ) {
                logPlain("main засыпает — коснись заголовка")
                threadBusy("Thread.sleep(12000)") { Thread.sleep(12_000) }
                logPlain("проснулся: касания снова обрабатываются")
            },

            Experiment(
                id = "one-thread-queue",
                title = "Очередь на поток",
                description = "Три запроса по 1 с отдали одному фоновому потоку loader. Thread.sleep — " +
                    "блокирующий вызов: пока запрос ждёт ответа, поток занят, и следующий стоит в очереди. " +
                    "Всё заняло ~3 с, а процессор при этом почти не работал.",
                timeline = Timeline(startWindow = 4.seconds, lanes = TimelineLanes.THREADS),
                logThreads = true,
                plainThreads = true,
            ) {
                thread(name = "loader") {
                    repeat(3) { i ->
                        logPlain("запрос ${i + 1}: жду ответ")
                        threadBusy("Thread.sleep(1000)") { Thread.sleep(1000) }
                    }
                    logPlain("все три готовы")
                }
            },

            Experiment(
                id = "cpu-pool",
                title = "Вычисления на ядрах",
                description = "Фильтр для фото — секунда работы процессора. Пул потоков — по числу ядер, фото " +
                    "на два больше. Одновременно считают столько, сколько ядер; два последних ждут свободного " +
                    "потока. Больше потоков не ускорит — ядер не прибавится.",
                timeline = Timeline(startWindow = 3.seconds, lanes = TimelineLanes.THREADS),
                logThreads = true,
                plainThreads = true,
            ) {
                val cores = Runtime.getRuntime()
                    .availableProcessors()
                logPlain("ядер: $cores")
                val pool = Executors
                    .newFixedThreadPool(cores, named("cpu"))
                repeat(cores + 2) { i ->
                    pool.execute {
                        threadComputes("фото ${i + 1}") { blur(1000) }
                    }
                }
                pool.shutdown()
            },

            Experiment(
                id = "thousand-threads",
                title = "1000 потоков",
                description = "1000 задач, каждой — свой поток, все ждут по 1 с. В логе — сколько стало потоков " +
                    "в процессе и памяти: у каждого потока свой стек, и тысяча заметна даже без работы.",
                timeline = Timeline(startWindow = 3.seconds, lanes = TimelineLanes.THREADS),
                logThreads = true,
                plainThreads = true,
            ) {
                thread(name = "starter") {
                    threadBusy("запускает и ждёт") {
                        logReport(startThreads(1000, 1000))
                    }
                }
            },

            Experiment(
                id = "back-to-main",
                title = "Обратно на main",
                description = "Фоновый поток loader «загружает» 1 с. Показать результат можно только с главного " +
                    "потока: runOnUiThread кладёт эту работу в очередь main. В логе видно, на каком потоке " +
                    "каждая строка.",
                timeline = Timeline(startWindow = 2.seconds, lanes = TimelineLanes.THREADS),
                logThreads = true,
                plainThreads = true,
            ) {
                logPlain("нажали «Загрузить»")
                thread(name = "loader") {
                    threadBusy("загрузка") { Thread.sleep(1000) }
                    logPlain("загрузил, показать здесь нельзя")
                    runOnUiThread {
                        logPlain("показываю данные")
                    }
                }
            },
        )
    }
}

package shkurko.lab.coroutines.experiments.l00_threads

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
                description = "Проверим, что видит человек, когда долгая работа идёт на главном потоке. Нажали " +
                    "\"Открыть\", и main читает файл — чтение изображает `Thread.sleep(2000)`. Пульс main отмечает " +
                    "каждый кадр. Запусти и сразу коснись экрана.\n" +
                    "Предскажи: что будет с пульсом и с касанием эти 2s?",
                timeline = Timeline(mainPulse = true, startWindow = 3.seconds, lanes = TimelineLanes.THREADS),
                logThreads = true,
                plainThreads = true,
            ) {
                logPlain("нажали «Открыть»")
                threadBusy("Thread.sleep(2000)") { Thread.sleep(2000) }
                logPlain("показываем снимок")
            },

            Experiment(
                id = "anr",
                title = "ANR вживую",
                description = "Проверим, как система поступает с приложением, которое не отвечает. main уснёт на " +
                    "12s. Запусти, сразу коснись заголовка и жди; появится диалог — выбери \"Подождать\".\n" +
                    "Предскажи: через сколько секунд система вмешается и что предложит?",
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
                description = "Проверим, может ли поток делать другую работу, пока блокирующий вызов ждёт. Три " +
                    "запроса отдали одному фоновому потоку loader. Каждый ждёт ответа 1s — ожидание изображает " +
                    "`Thread.sleep`.\n" +
                    "Предскажи: сколько займут все три запроса?",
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
                description = "Проверим, сколько вычислений пул потоков ведёт разом. Фильтр для фото — секунда " +
                    "работы процессора. Потоков cpu в пуле столько, сколько ядер, а фото на два больше.\n" +
                    "Предскажи: сколько фото считаются одновременно и что станет с двумя лишними?",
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
                        logPlain("фото ${i + 1} готово")
                    }
                }
                pool.shutdown()
            },

            Experiment(
                id = "back-to-main",
                title = "Обратно на main",
                description = "Проверим, как результат фоновой работы попадает на экран. Фоновый поток loader " +
                    "\"загружает\" снимок, а показать его можно только с main. Имя потока стоит в начале строки " +
                    "лога.\n" +
                    "Предскажи: на каком потоке окажется каждая строка?",
                timeline = Timeline(startWindow = 2.seconds, lanes = TimelineLanes.THREADS),
                logThreads = true,
                plainThreads = true,
            ) {
                logPlain("нажали «Загрузить»")
                thread(name = "loader") {
                    threadBusy("загрузка") { Thread.sleep(1000) }
                    logPlain("загрузил снимок")
                    runOnUiThread {
                        logPlain("показываю снимок")
                    }
                }
            },
        )
    }
}

package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.experiments.lifecycle.lifecycleExperiments
import shkurko.lab.coroutines.experiments.work.workExperiments
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Card
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 12 — корутины на Android: жизненный цикл экрана и работа, которая переживает приложение. */
internal val androidModule: LessonModule by lazy {
    LessonModule(
        number = 12,
        title = "Android",
        subtitle = "жизненный цикл, WorkManager",
        lessons = listOf(lifecycleLesson, workManagerLesson),
    )
}

/*
 * Ситуация «свернул, а сбор идёт» → repeatOnLifecycle → опыт: свернуть приложение → опыт: поворот и
 * WhileSubscribed(5000) → проверь себя. Механика WhileSubscribed — урок 36, здесь только опыт на настоящем повороте.
 */
private val lifecycleLesson = Lesson(
    number = 41,
    id = "lifecycle-collect",
    title = "Жизненный цикл",
    question = "Как собирать flow на экране, чтобы он не работал в фоне и не перезапускался при повороте?",
    goal = "собирать flow через repeatOnLifecycle и держать источник во ViewModel через stateIn с " +
        "WhileSubscribed(5000).",
    introduces = listOf(Concepts.repeatOnLifecycle),
    steps = listOf(
        Card(
            TheoryCard(
                id = "collects-in-background-situation",
                title = "Свернул, а сбор идёт",
                subtitle = "ситуация",
                definition = "Экран тренировки показывает пульс с часов по Bluetooth: он собирает flow замеров " +
                    "в `lifecycleScope`. Человек свернул приложение, чтобы ответить на сообщение. Экран никто не " +
                    "видит, а сбор идёт: Bluetooth работает, батарея тает.\n" +
                    "Причина в том, что `lifecycleScope` отменяется, только когда экран уничтожен. Свёрнутый " +
                    "экран ещё жив, поэтому живёт и корутина сбора.",
                analogy = "Ушёл из дома и оставил телевизор включённым: смотреть некому, а счёт идёт.",
                code = """
                    lifecycleScope.launch {
                        vm.pulse.collect {
                            show(it)
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "repeat-on-lifecycle-first-look",
                title = "repeatOnLifecycle(state) { }",
                subtitle = "собирать, пока экран виден",
                definition = "Чтобы сбор шёл, только пока экран видно, `collect` оборачивают в " +
                    "`repeatOnLifecycle`. Видимый экран — в состоянии `STARTED`. Свернули приложение или открыли " +
                    "сверху другой экран — он уходит в `STOPPED`, и блок отменяется. Вернулся — блок запускается " +
                    "заново.\n" +
                    "Отменить блок — значит отменить его корутину: `collect` прерывается, flow замеров " +
                    "закрывается, подключение к часам отключается.",
                analogy = "Лампочка в холодильнике: горит, только пока открыта дверь.",
                code = """
                    lifecycleScope.launch {
                        repeatOnLifecycle(STARTED) {
                            vm.pulse.collect {
                                show(it)
                            }
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(lifecycleExperiments, "repeat-on-lifecycle"),
        Experiment(lifecycleExperiments, "state-in-rotation"),
        Card(
            TheoryCard(
                id = "collect-in-on-start-check",
                title = "Сбор в onStart",
                subtitle = "проверь себя",
                question = "Что не так с этим кодом?",
                code = """
                    override fun onStart() {
                        super.onStart()
                        lifecycleScope.launch {
                            vm.pulse.collect { show(it) }
                        }
                    }
                """.trimIndent(),
                definition = "Каждый возврат в приложение вызывает `onStart` и запускает ещё один сбор, а " +
                    "старые корутины живы: `lifecycleScope` отменяется, только когда экран уничтожен. Свернул и " +
                    "вернулся три раза — пульс собирают четыре корутины, и все работают даже в свёрнутом " +
                    "приложении. Нужен один `repeatOnLifecycle` в `onCreate`.\n" +
                    "Встретил в старом коде `launchWhenStarted` — чем его заменить, в «На практике», тема " +
                    "«Устаревшее API».",
            ),
        ),
    ),
)

/*
 * Ситуация «выгрузка оборвалась, когда закрыли приложение» → WorkManager и CoroutineWorker → опыт: прогресс → отмена
 * работы → опыт: cancelWorkById → проверь себя: где запускать.
 */
private val workManagerLesson = Lesson(
    number = 42,
    id = "work-manager",
    title = "WorkManager",
    question = "Как сделать работу, которая доживёт до конца, даже если приложение закрыли?",
    goal = "вынести важную работу в CoroutineWorker и следить за её прогрессом из экрана.",
    introduces = listOf(Concepts.workManager),
    steps = listOf(
        Card(
            TheoryCard(
                id = "upload-interrupted-situation",
                title = "Выгрузка оборвалась",
                subtitle = "ситуация",
                definition = "Человек снял видео на 200 МБ и отправил его в чат. Выгрузка идёт в " +
                    "`viewModelScope`. Человек закрыл чат, не дождавшись конца: ViewModel уничтожена, корутина " +
                    "отменена, видео не дошло.\n" +
                    "Свой scope в `Application` переживёт закрытие экрана, но не процесс. Свёрнутое " +
                    "приложение система " +
                    "может выгрузить из памяти, и корутина умрёт вместе с ним.\n" +
                    "Нужна работа, о которой помнит система, а не приложение.",
            ),
        ),
        Card(
            TheoryCard(
                id = "coroutine-worker-first-look",
                title = "CoroutineWorker",
                subtitle = "работа под присмотром системы",
                definition = "WorkManager — служба Android для работы, которая должна дойти до конца. Задачу он " +
                    "записывает на диск, поэтому о ней помнит система, а не приложение. Когда приходит время, " +
                    "система сама запускает процесс приложения, если его нет, и выполняет работу внутри него. Так " +
                    "работа переживёт и закрытое приложение, и перезагрузку телефона.\n" +
                    "Саму работу пишут в `CoroutineWorker`. Его `doWork()` — suspend-функция, внутри обычный код " +
                    "корутин.",
                analogy = "Сдал посылку на почту: дальше её везёт почта, тебе не нужно ехать с ней.",
                code = """
                    // class Upload : CoroutineWorker
                    override suspend fun doWork(): Result {
                        api.upload(file) // suspend
                        return Result.success()
                    }
                """.trimIndent(),
            ),
        ),
        Card(
            TheoryCard(
                id = "enqueue-and-watch",
                title = "enqueue(request)",
                subtitle = "поставить работу и следить за ней",
                definition = "Работу описывают запросом и отдают WorkManager через `enqueue`. Это не запуск, а " +
                    "постановка в очередь: `doWork` вызовет система, обычно сразу, а с условием «есть сеть» — " +
                    "когда сеть появится.\n" +
                    "Экран следит за работой по id запроса: `getWorkInfoByIdFlow` отдаёт flow её состояний. " +
                    "Процент воркер сообщает через `setProgress`, а данные для него собирает `workDataOf` — " +
                    "как `mapOf`. Обе функции — из WorkManager.",
                code = """
                    val request =
                        OneTimeWorkRequestBuilder<Upload>()
                            .build()
                    workManager.enqueue(request)
                    workManager
                        .getWorkInfoByIdFlow(request.id)
                        .collect { show(it) }
                """.trimIndent(),
            ),
        ),
        Experiment(workExperiments, "work-progress"),
        Card(
            TheoryCard(
                id = "cancel-work-by-id",
                title = "cancelWorkById(id)",
                subtitle = "отмена по id, а не через scope",
                definition = "Работа WorkManager не принадлежит экрану, поэтому уход с экрана её не отменит. " +
                    "Отменяют её у самого WorkManager — по id запроса или по тегу. WorkManager отменит " +
                    "корутину `doWork`, и дальше всё как при обычной отмене: `delay` бросит исключение отмены, " +
                    "`finally` выполнится.\n" +
                    "Экран при этом только следит за работой: собирает flow её состояний по тому же id.",
                code = """
                    workManager.enqueue(request)
                    // человек нажал «Отменить»
                    workManager.cancelWorkById(request.id)
                """.trimIndent(),
            ),
        ),
        Experiment(workExperiments, "cancel-work"),
        Card(
            TheoryCard(
                id = "where-to-run-check",
                title = "Где запускать",
                subtitle = "проверь себя",
                question = "Где запустить:\n" +
                    "1. загрузку ленты для экрана;\n" +
                    "2. выгрузку фото в облако;\n" +
                    "3. прокрутку списка наверх по нажатию.",
                definition = "1. `viewModelScope` — лента нужна, пока открыт экран, и поворот её не перезапустит.\n" +
                    "2. WorkManager — выгрузка должна дойти до конца, даже если приложение закрыли.\n" +
                    "3. `lifecycleScope` экрана — без экрана прокрутка не нужна.",
            ),
        ),
    ),
)

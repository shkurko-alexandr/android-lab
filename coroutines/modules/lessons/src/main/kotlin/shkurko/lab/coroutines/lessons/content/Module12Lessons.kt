package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 12 — корутины на Android: жизненный цикл экрана, работа в фоне, Compose. */
internal val androidModule: LessonModule by lazy {
    LessonModule(
        number = 12,
        title = "Android",
        subtitle = "жизненный цикл, WorkManager, корутины в Compose",
        lessons = listOf(lifecycleLesson, workManagerLesson, composeLesson),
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
        Own(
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
        Own(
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
        Experiment(17, "repeat-on-lifecycle"),
        Experiment(17, "state-in-rotation"),
        Own(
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
                    "В старом коде встречается `launchWhenStarted`. Он приостанавливал сбор, но не отменял: flow " +
                    "не закрывался, и подключение работало в фоне. Поэтому его объявили устаревшим.",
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
        Own(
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
        Own(
            TheoryCard(
                id = "coroutine-worker-first-look",
                title = "CoroutineWorker",
                subtitle = "работа под присмотром системы",
                definition = "WorkManager — служба Android для работы, которая должна дойти до конца. Он хранит " +
                    "задачу на диске и выполнит её, даже если приложение закрыли, процесс выгрузили или телефон " +
                    "перезагрузили. Условия, например «есть сеть», задают при постановке.\n" +
                    "Саму работу пишут в `CoroutineWorker`. Его `doWork()` — suspend-функция, внутри обычный код " +
                    "корутин. Через `setProgress` воркер сообщает, сколько уже сделано.",
                analogy = "Сдал посылку на почту: дойдёт, даже если ты уехал в отпуск.",
                code = """
                    // class Upload : CoroutineWorker
                    override suspend fun doWork(): Result {
                        api.upload(file) // suspend
                        return Result.success()
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(19, "work-progress"),
        Own(
            TheoryCard(
                id = "cancel-work-by-id",
                title = "cancelWorkById(id)",
                subtitle = "отмена по id, а не через scope",
                definition = "Работа WorkManager не принадлежит экрану, поэтому уход с экрана её не отменит. " +
                    "Отменяют её у самого WorkManager — по id запроса или по тегу. WorkManager отменит " +
                    "корутину `doWork`, и дальше всё как при обычной отмене: `delay` бросит исключение отмены, " +
                    "`finally` выполнится.\n" +
                    "Экран при этом только следит за работой: собирает flow её состояний по тому же id.",
                analogy = "Отозвать посылку можно на почте по номеру, а не выключив свет дома.",
                code = """
                    work.enqueue(request)
                    // человек нажал «Отменить»
                    work.cancelWorkById(request.id)
                """.trimIndent(),
            ),
        ),
        Experiment(19, "cancel-work"),
        Own(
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
                    "3. `lifecycleScope` экрана — без экрана прокрутка не нужна. В Compose для этого свой scope, о " +
                    "нём — в следующем уроке.",
            ),
        ),
    ),
)

/*
 * Ситуация «погода не обновилась при смене города» → LaunchedEffect → опыт: перезапуск по ключу → rememberCoroutineScope
 * → опыт: scope экрана против ViewModel → проверь себя. Опыты — модель на обычных корутинах; настоящие эффекты —
 * в Compose Lab.
 */
private val composeLesson = Lesson(
    number = 43,
    id = "coroutines-in-compose",
    title = "Корутины в Compose",
    question = "Как Compose запускает и отменяет корутины экрана?",
    goal = "выбрать LaunchedEffect с правильным ключом или rememberCoroutineScope для нажатия.",
    introduces = listOf(Concepts.launchedEffect, Concepts.rememberCoroutineScope),
    steps = listOf(
        Own(
            TheoryCard(
                id = "weather-stale-city-situation",
                title = "Старый город",
                subtitle = "ситуация",
                definition = "Экран погоды получает город параметром и грузит прогноз в `LaunchedEffect`, ключом " +
                    "поставили `Unit`. Человек выбрал другой город, и Compose вызвал `Weather` заново с новым " +
                    "`city` — это рекомпозиция (Recomposition). А прогноз всё про старый город: блок с ключом " +
                    "`Unit` запустился один раз и больше не " +
                    "перезапускается.\n" +
                    "Вторая беда — кнопка «Обновить» грузит прогноз через `GlobalScope.launch`. Человек ушёл с " +
                    "экрана, а загрузка идёт дальше: отменить её некому.",
                code = """
                    @Composable
                    fun Weather(city: String) {
                        LaunchedEffect(Unit) {
                            show(api.load(city))
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "launched-effect-first-look",
                title = "LaunchedEffect(key) { }",
                subtitle = "корутина, пока Composable на экране",
                definition = "`LaunchedEffect` запускает корутину, которая живёт, пока Composable на экране: блок " +
                    "стартует, когда Composable появился, и отменяется, когда тот ушёл. Поэтому загрузка не " +
                    "переживёт экран.\n" +
                    "Ключ — то, от чего зависит работа. Сменился ключ — старый блок отменён, новый запущен с " +
                    "новым значением. Рекомпозиция с тем же ключом блок не трогает. Для погоды ключ — город.",
                analogy = "Таймер у плиты: сменил блюдо — ставишь заново, ушёл с кухни — выключаешь.",
                code = """
                    LaunchedEffect(city) {
                        show(api.load(city))
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(22, "launched-effect"),
        Own(
            TheoryCard(
                id = "remember-coroutine-scope-first-look",
                title = "rememberCoroutineScope()",
                subtitle = "scope экрана для нажатий",
                definition = "Часть работы экрана начинается не при показе, а по событию. Человек нажал «Наверх», " +
                    "и список надо прокрутить, а прокрутка — suspend-функция. `LaunchedEffect` здесь не поможет: " +
                    "он Composable, а из `onClick` Composable не вызвать.\n" +
                    "Тогда берут scope из rememberCoroutineScope: он живёт, пока Composable на экране. В нём " +
                    "запускают корутину по нажатию. Composable ушёл — всё в этом scope отменено. Поэтому в нём " +
                    "только работа самого экрана: прокрутка, Snackbar. Работа, которая должна пережить закрытие " +
                    "панели или вкладки, — во `viewModelScope`.",
                code = """
                    val scope = rememberCoroutineScope()
                    Button(onClick = {
                        scope.launch {
                            list.animateScrollToItem(0)
                        }
                    }) { Text("Наверх") }
                """.trimIndent(),
            ),
        ),
        Experiment(22, "remember-scope"),
        Own(
            TheoryCard(
                id = "compose-effect-check",
                title = "Что выбрать",
                subtitle = "проверь себя",
                question = "Что взять в Compose:\n" +
                    "1. загрузить профиль по `userId`, когда экран открыт;\n" +
                    "2. показать Snackbar по нажатию;\n" +
                    "3. отправить письмо кнопкой в нижней панели, которая сразу закрывается.",
                definition = "1. `LaunchedEffect` с ключом `userId` — новый `userId` перезапустит загрузку.\n" +
                    "2. Scope из rememberCoroutineScope — Snackbar нужен, пока открыт экран, а начинается он " +
                    "по нажатию.\n" +
                    "3. `viewModelScope` — панель закроется, а ViewModel экрана живёт, и отправка дойдёт.\n" +
                    "Ещё одно: flow из ViewModel Compose собирает через collectAsStateWithLifecycle — внутри тот же " +
                    "`repeatOnLifecycle` (урок ${lessonNumber("lifecycle-collect")}).",
            ),
        ),
    ),
)

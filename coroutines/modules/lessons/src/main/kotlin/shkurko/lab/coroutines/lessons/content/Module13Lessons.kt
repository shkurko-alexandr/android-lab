package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 13 — работа, которая переживает экран, и корутины в Compose. */
internal val backgroundAndComposeModule: LessonModule by lazy {
    LessonModule(
        number = 13,
        title = "Android: фон и Compose",
        subtitle = "WorkManager, LaunchedEffect, rememberCoroutineScope",
        lessons = listOf(workManagerLesson, composeLesson),
    )
}

/*
 * Ситуация «выгрузка оборвалась, когда закрыли приложение» → WorkManager и CoroutineWorker → опыт: прогресс → отмена
 * работы → опыт: cancelWorkById → проверь себя: где запускать.
 */
private val workManagerLesson = Lesson(
    number = 43,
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
                definition = "Видео на 200 МБ отправляется в `viewModelScope`. Пользователь закрыл приложение — " +
                    "ViewModel уничтожена, корутина отменена, выгрузка пропала.\n" +
                    "А если система выгрузит процесс из памяти, не спасёт и scope приложения.",
                analogy = "Отправил курьера, а сам уехал — и курьер вернулся с посылкой назад.",
            ),
        ),
        Own(
            TheoryCard(
                id = "coroutine-worker-first-look",
                title = "CoroutineWorker",
                subtitle = "работа под присмотром системы",
                definition = "WorkManager хранит задачу на диске и выполнит её, даже если приложение закрыли " +
                    "или телефон перезагрузили. Условия — сеть, зарядка — задаются при постановке.\n" +
                    "`CoroutineWorker.doWork()` — suspend-функция: внутри обычный код корутин. " +
                    "`setProgress` сообщает экрану, сколько сделано.",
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
                title = "Отмена работы",
                subtitle = "по id, а не через scope",
                definition = "Работа не принадлежит экрану: уход с экрана её не отменит. Отменяют её у " +
                    "WorkManager — `cancelWorkById(id)` или по тегу. Тогда WorkManager отменит корутину " +
                    "`doWork`, и сработает всё из модуля 5: `finally`, `ensureActive`.\n" +
                    "Экран лишь следит: `getWorkInfoByIdFlow(id)` — поток состояний работы.",
                analogy = "Отозвать посылку можно на почте по номеру, а не выключив свет дома.",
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
                    "3. анимацию прокрутки по нажатию.",
                definition = "1. `viewModelScope` — нужна, пока открыт экран.\n" +
                    "2. WorkManager — должна дойти до конца, даже если приложение закрыли.\n" +
                    "3. Scope экрана — без экрана она не нужна; как его взять в Compose — урок 44.",
                analogy = "Разговор — пока ты в комнате, посылка — через почту, жест — здесь и сейчас.",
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
    number = 44,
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
                definition = "Экран погоды грузит прогноз в `LaunchedEffect(Unit) { … }`. Пользователь выбрал " +
                    "другой город — а прогноз всё про старый.\n" +
                    "А кнопка \"Обновить\" с `GlobalScope.launch` продолжает грузить, даже когда экран закрыт.",
                analogy = "Заказал такси на старый адрес и переехал — машина едет туда.",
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
                title = "LaunchedEffect",
                subtitle = "корутина композиции",
                definition = "`LaunchedEffect(key) { … }` — `launch` в scope композиции: блок стартует, когда " +
                    "Composable появился на экране, и отменяется, когда ушёл.\n" +
                    "Ключ сменился — старый блок отменён, новый запущен. Ключ — то, от чего зависит работа: " +
                    "`LaunchedEffect(city)`.",
                analogy = "Таймер у плиты: сменил блюдо — ставишь заново, ушёл с кухни — выключаешь.",
            ),
        ),
        Experiment(
            22,
            "launched-effect",
            description = "Модель на обычных корутинах. Эффект грузит погоду раз в 0,5 с. В 1 с рекомпозиция с " +
                "тем же городом — эффект идёт дальше. В 2 с город сменился — «Москва» ✕, «Казань» стартует. " +
                "В 3,5 с экран ушёл — ✕ и она.",
        ),
        Own(
            TheoryCard(
                id = "remember-coroutine-scope-first-look",
                title = "rememberCoroutineScope",
                subtitle = "scope экрана для нажатий",
                definition = "`rememberCoroutineScope()` даёт тот же scope композиции, но запускать в нём — по " +
                    "событию: нажатие, свайп. Ушёл с экрана — всё в нём отменено.\n" +
                    "Для работы экрана: прокрутка, Snackbar. Сохранение данных — во ViewModel.\n" +
                    "Ещё два моста: `collectAsStateWithLifecycle()` — сбор с `repeatOnLifecycle` внутри (урок " +
                    "41), `snapshotFlow { }` — состояние Compose как Flow.",
                analogy = "Пульт от телевизора в этой комнате: вышел — с собой не унесёшь.",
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
        Experiment(
            22,
            "remember-scope",
            description = "Модель на обычных корутинах. По нажатию отправка на 3 с запущена дважды — в scope " +
                "экрана и в scope ViewModel. Через 1 с пользователь ушёл с экрана: «экран» ✕, «vm» доходит до " +
                "«отправлено».",
        ),
        Own(
            TheoryCard(
                id = "compose-effect-check",
                title = "Что выбрать",
                subtitle = "проверь себя",
                question = "Что взять:\n" +
                    "1. загрузить профиль по `userId`, когда экран открыт;\n" +
                    "2. показать Snackbar по нажатию;\n" +
                    "3. сохранить черновик письма.",
                definition = "1. `LaunchedEffect(userId)` — новый `userId` перезапустит загрузку.\n" +
                    "2. `rememberCoroutineScope().launch { snackbar.showSnackbar(…) }` — это работа экрана.\n" +
                    "3. ViewModel (`viewModelScope`) — сохранение не должно оборваться при уходе с экрана.",
                analogy = "Таймер у плиты, пульт в комнате и сейф в банке.",
            ),
        ),
    ),
)

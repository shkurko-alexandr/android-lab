package shkurko.lab.compose.theory.content.problems

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Ошибки эффектов: работа вне эффекта → не тот ключ → ключ каждый раз новый → корутина без хозяина.
 */
val effectMistakesTopic = TheoryTopic(
    id = "effect-mistakes",
    title = "Ошибки: эффекты",
    subtitle = "лишние запуски и устаревшие данные",
    about = "Эффекты, которые запускаются лишний раз, видят старые данные или переживают экран.",
    cards = listOf(
        TheoryCard(
            id = "work-in-composition",
            title = "Работа в теле функции",
            subtitle = "запрос при каждой recomposition",
            definition = "Запрос в сеть или `scope.launch` прямо в теле composable-функции " +
                "выполнится при каждой recomposition — десятки раз.\n" +
                "Разовую работу запускай в `LaunchedEffect`, а лучше — во ViewModel.",
            analogy = "Вызывать такси каждый раз, когда смотришь на часы.",
            bad = """
                @Composable
                fun Profile(id: String, vm: ProfileVm) {
                    vm.load(id) // на каждый вызов
                    ProfileContent(vm.ui)
                }
            """.trimIndent(),
            good = """
                @Composable
                fun Profile(id: String, vm: ProfileVm) {
                    LaunchedEffect(id) { vm.load(id) }
                    ProfileContent(vm.ui)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "launched-effect-stale-key",
            title = "LaunchedEffect(Unit) с параметром",
            subtitle = "эффект не видит новое значение",
            definition = "Эффект с ключом `Unit` запускается один раз. " +
                "Если внутри он использует параметр, смена параметра его не перезапустит — " +
                "на экране останутся данные старого пользователя.",
            analogy = "Навигатор, который не перестроил маршрут после смены адреса.",
            bad = """
                LaunchedEffect(Unit) {
                    profile = api.load(userId)
                }
            """.trimIndent(),
            good = """
                LaunchedEffect(userId) {
                    profile = api.load(userId)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "effect-restart-loop",
            title = "Ключ — новый объект",
            subtitle = "эффект перезапускается постоянно",
            definition = "Ключи эффекта сравниваются через `equals`. " +
                "Обычный класс без `equals` или лямбда, созданные в теле функции, " +
                "каждый раз \"другие\" — эффект отменяется и стартует заново на каждой recomposition.",
            analogy = "Будильник, который каждую минуту заводят заново: он так и не зазвонит.",
            bad = """
                // Query — class без equals
                LaunchedEffect(Query(text)) {
                    results = api.search(text)
                }
            """.trimIndent(),
            good = """
                LaunchedEffect(text) {
                    results = api.search(text)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "own-scope-in-composable",
            title = "Свой CoroutineScope в функции",
            subtitle = "корутина переживёт экран",
            definition = "`CoroutineScope(Main)` или `GlobalScope` внутри composable-функции никто не отменит: " +
                "экран закрыт, а корутина работает и держит ссылки. " +
                "К тому же scope создаётся заново при каждой recomposition.\n" +
                "`rememberCoroutineScope()` отменится вместе с функцией.",
            analogy = "Уйти из дома, не выключив плиту.",
            bad = """
                val scope = CoroutineScope(Main)
                Button({ scope.launch { save() } }) {
                    Text("Сохранить")
                }
            """.trimIndent(),
            good = """
                val scope = rememberCoroutineScope()
                Button({ scope.launch { save() } }) {
                    Text("Сохранить")
                }
            """.trimIndent(),
        ),
    ),
)

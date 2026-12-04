package shkurko.lab.coroutines.experiments.l22_compose

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 22: опыты для экрана. Что изучаем — в Compose.kt.

val composeExperiments = ExperimentTopic(
    number = 22,
    title = "Корутины в Compose",
    summary = "Модель эффектов Compose на обычных корутинах: LaunchedEffect запускает блок в scope композиции и " +
        "перезапускает по ключу, rememberCoroutineScope живёт, пока экран на экране.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "launched-effect",
                title = "Смена города",
                description = "Проверим, когда LaunchedEffect(city) перезапускает загрузку. Это модель на " +
                    "обычных корутинах: дорожка эффекта названа городом, `экран` делает рекомпозиции и в конце " +
                    "уходит. Город сначала остаётся «Москвой», потом меняется на «Казань».\n" +
                    "Предскажи: после какой рекомпозиции отменится «Москва»?",
                timeline = Timeline(startWindow = 5.seconds),
            ) {
                val screen = CompositionModel(scope)
                val weather = LaunchedEffectModel(
                    screen,
                ) { city ->
                    withContext(name(city)) {
                        watch()
                        repeat(10) {
                            log("загружаю")
                            pause(500)
                        }
                    }
                }
                scope.launch(name("экран")) {
                    watch()
                    weather.enter("Москва")
                    pause(1000)
                    log("рекомпозиция: Москва")
                    weather.recompose("Москва")
                    pause(1000)
                    log("рекомпозиция: Казань")
                    weather.recompose("Казань")
                    pause(1500)
                    log("ушли с экрана")
                    screen.leave()
                }
            },

            Experiment(
                id = "remember-scope",
                title = "Панель закрылась",
                description = "Проверим, что станет с отправкой, когда Composable уйдёт с экрана. Модель на " +
                    "обычных корутинах: кнопка в нижней панели запустила отправку на 3s дважды — в scope " +
                    "панели (`панель`) и во viewModelScope (`vm`). Через 1s панель закрывается (`уход`).\n" +
                    "Предскажи: какая отправка дойдёт до «отправлено»?",
                timeline = Timeline(startWindow = 4.seconds),
            ) {
                val screen = CompositionModel(scope)
                screen.scope.launch(name("панель")) {
                    watch()
                    pause(3000)
                    log("отправлено")
                }
                viewModelScope.launch(name("vm")) {
                    watch()
                    pause(3000)
                    log("отправлено")
                }
                scope.launch(name("уход")) {
                    watch()
                    pause(1000)
                    log("панель закрыта")
                    screen.leave()
                }
            },
        )
    }
}

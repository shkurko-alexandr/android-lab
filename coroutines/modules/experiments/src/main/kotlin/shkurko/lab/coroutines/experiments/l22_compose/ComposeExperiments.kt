package shkurko.lab.coroutines.experiments.l22_compose

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline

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
                title = "LaunchedEffect",
                description = "Модель LaunchedEffect(city): эффект грузит погоду раз в 0,5 с. В 1 с — " +
                    "рекомпозиция с тем же городом: эффект идёт дальше. В 2 с город сменился — «Москва» ✕, " +
                    "«Казань» стартует. В 3,5 с экран ушёл — ✕ и она.",
                timeline = Timeline(startWindow = 5.seconds),
            ) {
                val screen = CompositionModel(scope)
                val weather = LaunchedEffectModel(
                    screen,
                ) { city ->
                    withContext(CoroutineName(city)) {
                        watch()
                        repeat(10) {
                            log("загружаю")
                            pause(500)
                        }
                    }
                }
                scope.launch(CoroutineName("экран")) {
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
                title = "Scope экрана",
                description = "Модель rememberCoroutineScope: по нажатию отправка на 3 с запущена дважды — в " +
                    "scope экрана и в scope ViewModel. Через 1 с пользователь ушёл с экрана: «экран» ✕, " +
                    "«vm» доходит до «отправлено».",
                timeline = Timeline(startWindow = 4.seconds),
            ) {
                val screen = CompositionModel(scope)
                screen.scope.launch(CoroutineName("экран")) {
                    watch()
                    pause(3000)
                    log("отправлено")
                }
                scope.launch(CoroutineName("vm")) {
                    watch()
                    pause(3000)
                    log("отправлено")
                }
                scope.launch(CoroutineName("уход")) {
                    watch()
                    pause(1000)
                    log("ушли с экрана")
                    screen.leave()
                }
            },
        )
    }
}

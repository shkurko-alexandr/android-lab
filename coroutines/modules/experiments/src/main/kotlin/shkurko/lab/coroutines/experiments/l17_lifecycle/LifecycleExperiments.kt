package shkurko.lab.coroutines.experiments.l17_lifecycle

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.name

// Урок 17: опыты для экрана. Что изучаем — в Lifecycle.kt.
// viewModelScope — scope опыта: живёт, пока открыта тема, и переживает поворот;
// screen.onScreen — работа экрана: внутри lifecycleScope, он умирает с экраном.

val lifecycleExperiments = ExperimentTopic(
    number = 17,
    title = "ViewModel и жизненный цикл",
    summary = "Что переживает поворот экрана, а что нет: viewModelScope против lifecycleScope, repeatOnLifecycle " +
        "в фоне и stateIn(WhileSubscribed). Опыты — с поворотом телефона и сворачиванием.",
) {
    with(tracer) {

        listOf(
            Experiment(
                id = "rotation",
                title = "Поворот экрана",
                description = "Две загрузки по 4s: «vm» — во viewModelScope, «screen» — в lifecycleScope " +
                    "экрана. Поверни телефон, пока они идут: «screen» ✕ и начинается заново на новом экране, " +
                    "«vm» идёт дальше, как шла.",
                timeline = Timeline(startWindow = 5.seconds),
            ) {
                viewModelScope.launch(name("vm")) {
                    watch()
                    log("загрузка во viewModelScope")
                    pause(4000)
                    log("готово")
                }
                screen.onScreen(5.seconds) {
                    lifecycleScope.launch(name("screen")) {
                        watch()
                        log("загрузка в lifecycleScope")
                        pause(4000)
                        log("готово")
                    }
                }
            },

            Experiment(
                id = "repeat-on-lifecycle",
                title = "Сверни приложение",
                description = "Проверим, идёт ли сбор в свёрнутом приложении. Экран собирает тикер двумя " +
                    "способами: `launch` — просто в lifecycleScope, `repeat` — внутри repeatOnLifecycle. " +
                    "Через 9s экран закроется сам.\n" +
                    "Предскажи: что напишет каждый, если свернуть приложение на пару секунд и вернуться?",
                timeline = Timeline(startWindow = 13.seconds),
            ) {
                screen.onScreen(9.seconds) {
                    lifecycleScope.launch(name("launch")) {
                        watch()
                        suspended("collect") {
                            ticks(8, 1000).collect {
                                log("тик $it")
                            }
                        }
                    }
                    lifecycleScope.launch(name("repeat")) {
                        watch()
                        lifecycle.repeatOnLifecycle(
                            Lifecycle.State.STARTED,
                        ) {
                            suspended("collect") {
                                ticks(8, 1000).collect {
                                    log("тик $it")
                                }
                            }
                        }
                    }
                }
            },

            Experiment(
                id = "state-in-rotation",
                title = "stateIn и поворот",
                description = "Проверим, заметит ли источник поворот телефона. ViewModel держит `источник` " +
                    "через stateIn, `экран` собирает его 5s. Поверни телефон, пока идут числа: старый экран " +
                    "отпишется, новый подпишется через долю секунды.\n" +
                    "Предскажи: с какой подпиской источник начнёт счёт заново?",
                timeline = Timeline(startWindow = 13.seconds),
                steps = listOf(
                    ExperimentStep("Подписка 5s") {
                        val state = source().stateIn(
                            viewModelScope,
                            SharingStarted.WhileSubscribed(5000),
                            0,
                        )
                        screen.onScreen(5.seconds) {
                            lifecycleScope.launch(name("экран")) {
                                watch()
                                suspended("collect") {
                                    state.collect { log("на экране $it") }
                                }
                            }
                        }
                    },
                    ExperimentStep("Подписка 0s") {
                        val state = source().stateIn(
                            viewModelScope,
                            SharingStarted.WhileSubscribed(0),
                            0,
                        )
                        screen.onScreen(5.seconds) {
                            lifecycleScope.launch(name("экран")) {
                                watch()
                                suspended("collect") {
                                    state.collect { log("на экране $it") }
                                }
                            }
                        }
                    },
                ),
            ),
        )
    }
}

/** Источник для stateIn: значение раз в 0.5s, пока есть подписчик, — своя дорожка. */
private fun Tracer.source(): Flow<Int> = flow {
    watch()
    var i = 0
    while (true) {
        pause(500)
        emit(++i)
    }
}.flowOn(name("источник"))

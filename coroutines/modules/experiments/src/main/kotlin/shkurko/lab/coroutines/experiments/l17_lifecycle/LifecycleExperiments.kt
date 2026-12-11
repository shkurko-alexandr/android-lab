package shkurko.lab.coroutines.experiments.l17_lifecycle

import androidx.lifecycle.Lifecycle.State.STARTED
import androidx.lifecycle.repeatOnLifecycle
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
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
                description = "Сравним, какой scope переживает поворот экрана. Загрузка vm — во `viewModelScope`, " +
                    "screen — в `lifecycleScope`; `screen.onScreen` — наша работа экрана, после поворота " +
                    "она запускается заново. Запусти и поверни телефон, пока загрузки идут.\n" +
                    "Предскажи: какая из двух начнётся заново?",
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
                description = "Проверим, идёт ли сбор в свёрнутом приложении. Экран тренировки собирает пульс " +
                    "двумя корутинами: `всегда` — просто в lifecycleScope, `на экране` — внутри " +
                    "repeatOnLifecycle. Запусти, сверни приложение на 2–3s и вернись.\n" +
                    "Предскажи: что напишет каждая, пока приложение свёрнуто, и после возврата?",
                timeline = Timeline(startWindow = 13.seconds),
                logGap = 900.milliseconds,
            ) {
                screen.onScreen(9.seconds) {
                    lifecycleScope.launch(name("всегда")) {
                        watch()
                        suspended("collect") {
                            pulse().collect { log("замер $it") }
                        }
                    }
                    lifecycleScope.launch(name("на экране")) {
                        watch()
                        suspended("repeatOnLifecycle") {
                            lifecycle.repeatOnLifecycle(STARTED) {
                                log("сбор начат")
                                try {
                                    pulse().collect { log("замер $it") }
                                } finally {
                                    log("сбор отменён")
                                }
                            }
                        }
                    }
                }
            },

            Experiment(
                id = "state-in-rotation",
                title = "stateIn и поворот",
                description = "Проверим, заметит ли источник поворот телефона. Корутин две: `источник` во " +
                    "ViewModel считает раз в 0.5s, его держит stateIn; `экран` показывает счёт, и поворот " +
                    "создаёт его заново. Поверни телефон, пока идут числа.\n" +
                    "Предскажи: в каком шаге после поворота источник напишет «старт» второй раз?",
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
}.onStart { log("старт") }
    .flowOn(name("источник"))

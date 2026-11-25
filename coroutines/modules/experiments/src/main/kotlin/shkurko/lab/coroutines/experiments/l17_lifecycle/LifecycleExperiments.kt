package shkurko.lab.coroutines.experiments.l17_lifecycle

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterNotNull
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
        "в фоне, one-shot события и stateIn(WhileSubscribed). Опыты — с поворотом телефона и сворачиванием.",
) {
    with(tracer) {

        listOf(
            Experiment(
                id = "rotation",
                title = "Поворот экрана",
                description = "Две загрузки по 6s: «vm» — во viewModelScope, «screen» — в lifecycleScope " +
                    "экрана. Поверни телефон, пока они идут: «screen» ✕ и начинается заново на новом экране, " +
                    "«vm» идёт дальше, как шла.",
                timeline = Timeline(startWindow = 7.seconds),
            ) {
                viewModelScope.launch(name("vm")) {
                    watch()
                    log("загрузка во viewModelScope")
                    pause(6000)
                    log("готово")
                }
                screen.onScreen(8.seconds) {
                    lifecycleScope.launch(name("screen")) {
                        watch()
                        log("загрузка в lifecycleScope")
                        pause(6000)
                        log("готово")
                    }
                }
            },

            Experiment(
                id = "repeat-on-lifecycle",
                title = "Сверни приложение",
                description = "Экран собирает тикер двумя способами. Сверни приложение на пару секунд и " +
                    "вернись. «launch» собирал и в фоне — тики шли, батарея тратилась. «repeat» " +
                    "(repeatOnLifecycle(STARTED)) остановился и после возврата начал с «тик 1». Через 13s " +
                    "экран «закрывается» — обе ✕.",
                timeline = Timeline(startWindow = 15.seconds),
            ) {
                screen.onScreen(13.seconds) {
                    lifecycleScope.launch(name("launch")) {
                        watch()
                        suspended("collect") {
                            ticks(12, 1000).collect {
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
                                ticks(12, 1000).collect {
                                    log("тик $it")
                                }
                            }
                        }
                    }
                }
            },

            Experiment(
                id = "one-shot-event",
                title = "Событие один раз",
                description = "Через 1s загрузка падает, и vm просит экран показать Snackbar. Поверни телефон " +
                    "после него. «StateFlow»: новый экран получает последнее значение — Snackbar ещё раз. " +
                    "«Channel»: событие уже забрали — новый экран его не видит.",
                timeline = Timeline(startWindow = 10.seconds),
                steps = listOf(
                    ExperimentStep("StateFlow") {
                        val snackbar = MutableStateFlow<String?>(null)
                        viewModelScope.launch(name("vm")) {
                            watch()
                            pause(1000)
                            snackbar.value = "ошибка загрузки"
                        }
                        screen.onScreen(8.seconds) {
                            lifecycleScope.launch(name("экран")) {
                                watch()
                                suspended("collect") {
                                    snackbar.filterNotNull()
                                        .collect { log("Snackbar: $it") }
                                }
                            }
                        }
                    },
                    ExperimentStep("Channel") {
                        val events = Events()
                        viewModelScope.launch(name("vm")) {
                            watch()
                            pause(1000)
                            events.send("ошибка загрузки")
                        }
                        screen.onScreen(8.seconds) {
                            lifecycleScope.launch(name("экран")) {
                                watch()
                                suspended("collect") {
                                    events.flow
                                        .collect { log("Snackbar: $it") }
                                }
                            }
                        }
                    },
                ),
            ),

            Experiment(
                id = "state-in-rotation",
                title = "stateIn и поворот",
                description = "vm держит источник через stateIn, экран 8s его собирает. Поверни телефон. " +
                    "«Подписка 5s» (WhileSubscribed(5000)): новый экран подписался быстрее 5s — источник не " +
                    "заметил поворота. «Подписка 0s»: источник остановился ✕ и запустился заново.",
                timeline = Timeline(startWindow = 15.seconds),
                steps = listOf(
                    ExperimentStep("Подписка 5s") {
                        val state = source().stateIn(
                            viewModelScope,
                            SharingStarted.WhileSubscribed(5000),
                            0,
                        )
                        screen.onScreen(8.seconds) {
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
                        screen.onScreen(8.seconds) {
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
}.flowOn(CoroutineName("источник"))

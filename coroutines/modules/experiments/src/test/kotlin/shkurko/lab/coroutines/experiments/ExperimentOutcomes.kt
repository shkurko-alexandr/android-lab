package shkurko.lab.coroutines.experiments

import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.trace.LaneStatus
import shkurko.lab.coroutines.core.engine.trace.LaneStatus.CANCELLED
import shkurko.lab.coroutines.core.engine.trace.LaneStatus.COMPLETED
import shkurko.lab.coroutines.core.engine.trace.LaneStatus.FAILED
import shkurko.lab.coroutines.experiments.backpressure.backpressureExperiments
import shkurko.lab.coroutines.experiments.bridges.bridgesExperiments
import shkurko.lab.coroutines.experiments.builders.buildersExperiments
import shkurko.lab.coroutines.experiments.cancellation.cancellationExperiments
import shkurko.lab.coroutines.experiments.channels.channelsExperiments
import shkurko.lab.coroutines.experiments.coldflow.coldFlowExperiments
import shkurko.lab.coroutines.experiments.combining.combiningExperiments
import shkurko.lab.coroutines.experiments.exceptions.exceptionsExperiments
import shkurko.lab.coroutines.experiments.flowerrors.flowErrorsExperiments
import shkurko.lab.coroutines.experiments.hotflows.hotFlowsExperiments
import shkurko.lab.coroutines.experiments.parallel.parallelExperiments
import shkurko.lab.coroutines.experiments.structured.structuredExperiments
import shkurko.lab.coroutines.experiments.suspension.suspendExperiments

/** Что видно после прогона: как кончилась дорожка, есть ли строка в логе. */
sealed interface Outcome {
    val why: String?

    /** Дорожка [lane] кончилась [status]; null — такой дорожки нет. */
    data class Lane(val lane: String, val status: LaneStatus?, override val why: String?) : Outcome

    data class Log(val line: String, val present: Boolean, override val why: String?) : Outcome
}

/** Строка таблицы: опыт [experimentId] темы [topic], шаг [step] (null — все по очереди, как кнопкой) → [outcome]. */
class OutcomeRow(val topic: ExperimentTopic, val experimentId: String, val step: Int?, val outcome: Outcome) {
    /** «exceptions/async-fails-parent: editor → FAILED (try вокруг await опоздал)». */
    val name: String
        get() {
            val stepLabel = if (step == null) "" else " [$step]"
            val what = when (outcome) {
                is Outcome.Lane -> "${outcome.lane} → ${outcome.status ?: "нет дорожки"}"
                is Outcome.Log -> (if (outcome.present) "в логе «" else "нет в логе «") + outcome.line + "»"
            }
            return "${topic.id}/$experimentId$stepLabel: $what" + (outcome.why?.let { " ($it)" } ?: "")
        }
}

private class OutcomeTable {
    val rows = mutableListOf<OutcomeRow>()

    fun experiment(topic: ExperimentTopic, id: String, step: Int? = null, outcomes: StepOutcomes.() -> Unit) {
        StepOutcomes().apply(outcomes).list.forEach { rows += OutcomeRow(topic, id, step, it) }
    }
}

private class StepOutcomes {
    val list = mutableListOf<Outcome>()

    fun lane(name: String, status: LaneStatus?, why: String? = null) {
        list += Outcome.Lane(name, status, why)
    }

    fun logHas(line: String, why: String? = null) {
        list += Outcome.Log(line, present = true, why)
    }

    fun logHasNot(line: String, why: String? = null) {
        list += Outcome.Log(line, present = false, why)
    }
}

/**
 * Чем кончаются опыты в виртуальном времени — как обещает их текст. Опыты на настоящих потоках
 * ([REAL_THREADS]) здесь не дождаться — их проверяют тесты тем (CancellationTest, ColdFlowTest, BridgesTest).
 */
val experimentOutcomes: List<OutcomeRow> = OutcomeTable().apply {
    experiment(suspendExperiments, "cancel-suspend") {
        lane("editor", CANCELLED, "колбэк пришёл бы через 3s, а мост отменён на 1s")
    }

    experiment(buildersExperiments, "launch-job") {
        lane("orders", COMPLETED, "join дождался")
        lane("avatar", CANCELLED, "cancel по Job")
    }

    experiment(structuredExperiments, "error-up") {
        lane("upload", FAILED, "ребёнок бросил")
        lane("draft", CANCELLED, "брата отменили")
        lane("editor", FAILED, "ошибка дошла до родителя")
    }
    experiment(structuredExperiments, "close-screen") {
        (1..3).forEach { lane("load-$it", CANCELLED, "закрыли экран") }
        lane("user", COMPLETED)
    }
    experiment(structuredExperiments, "supervisor-job") {
        lane("child B", FAILED)
        lane("child A", COMPLETED, "SupervisorJob не отменяет соседей")
        lane("child C", COMPLETED, "SupervisorJob не отменяет соседей")
    }

    experiment(cancellationExperiments, "with-timeout", step = 0) {
        lane("catalog", CANCELLED)
    }
    experiment(cancellationExperiments, "with-timeout", step = 1) {
        lane("catalog", COMPLETED)
        logHas("показываю фильтры: встроенные", "null — запасной вариант")
    }
    experiment(cancellationExperiments, "catch-swallows-cancel", step = 0) {
        logHas("показываю ошибку", "catch (e: Exception) ловит отмену")
    }
    experiment(cancellationExperiments, "catch-swallows-cancel", step = 1) {
        logHasNot("показываю ошибку", "rethrow пропускает отмену дальше")
    }
    experiment(cancellationExperiments, "finally-non-cancellable", step = 0) {
        logHasNot("черновик сохранён", "delay в finally отменённой корутины бросает")
    }
    experiment(cancellationExperiments, "finally-non-cancellable", step = 1) {
        logHas("черновик сохранён", "NonCancellable доделывает уборку")
    }
    experiment(cancellationExperiments, "cancel-children") {
        lane("child A", CANCELLED)
        lane("new child", COMPLETED, "cancelChildren не отменяет родителя")
        lane("parent", COMPLETED)
    }

    experiment(exceptionsExperiments, "try-around-launch", step = 0) {
        lane("upload", FAILED, "сеть пропала")
    }
    experiment(exceptionsExperiments, "try-around-launch", step = 1) {
        lane("upload", COMPLETED, "try внутри корутины поймал")
    }
    experiment(exceptionsExperiments, "async-fails-parent") {
        lane("filters", FAILED)
        lane("editor", FAILED, "try вокруг await опоздал")
    }
    experiment(exceptionsExperiments, "coroutine-scope-rethrows") {
        lane("photo", CANCELLED)
        lane("editor", COMPLETED, "try вокруг coroutineScope поймал ошибку")
        logHas("показываю: не удалось открыть")
    }
    experiment(exceptionsExperiments, "root-async-await") {
        lane("caller", COMPLETED)
    }
    experiment(exceptionsExperiments, "supervisor-scope") {
        lane("upload-2", FAILED)
        lane("upload-1", COMPLETED)
        lane("upload-3", COMPLETED)
        lane("editor", COMPLETED, "supervisorScope не пускает ошибку выше")
    }
    experiment(exceptionsExperiments, "supervisor-job-trap") {
        lane("B", CANCELLED)
        lane("parent", FAILED, "SupervisorJob — родитель самой parent, её дети обычные")
    }

    experiment(parallelExperiments, "first-wins") {
        lane("mirror B", COMPLETED)
        lane("mirror A", CANCELLED, "проигравшего отменили")
        lane("loader", COMPLETED)
    }
    experiment(parallelExperiments, "one-error-cancels-all", step = 0) {
        lane("file 3", FAILED)
        lane("file 1", CANCELLED, "ошибка одного отменила всех")
        lane("loader", FAILED)
    }
    experiment(parallelExperiments, "one-error-cancels-all", step = 1) {
        lane("file 3", FAILED)
        lane("file 1", COMPLETED, "частичный результат")
        lane("loader", COMPLETED)
    }

    listOf("conflated", "unlimited").forEach { id ->
        experiment(channelsExperiments, id) {
            lane("sender", COMPLETED)
            lane("receiver", COMPLETED)
        }
    }
    experiment(channelsExperiments, "no-screen", step = 0) {
        logHas("потеряно", "без буфера trySend не нашёл получателя")
        lane("screen", CANCELLED, "экран так и не дождался")
    }
    experiment(channelsExperiments, "no-screen", step = 1) {
        logHas("Snackbar: удалено", "с буфером событие дождалось")
    }
    experiment(channelsExperiments, "pipeline", step = 0) {
        lane("album", COMPLETED)
    }
    experiment(channelsExperiments, "pipeline", step = 1) {
        lane("upload", COMPLETED)
    }
    experiment(channelsExperiments, "after-rotation", step = 1) {
        lane("screen-2", CANCELLED)
    }
    experiment(channelsExperiments, "fan-out") {
        lane("upload-3", COMPLETED)
    }
    experiment(channelsExperiments, "select") {
        lane("screen", COMPLETED)
        lane("mirror-1", CANCELLED, "медленное зеркало отменено вручную")
    }

    // emit-wrong-context и flow-on уходят на настоящий IO — их проверяет ColdFlowTest
    experiment(coldFlowExperiments, "cold-start") {
        lane("collector", COMPLETED)
    }
    experiment(coldFlowExperiments, "terminal") {
        lane("collector", COMPLETED)
    }

    listOf(0, 1).forEach { step ->
        experiment(backpressureExperiments, "only-fresh", step) {
            lane("ui", COMPLETED)
            lane("sensor", COMPLETED, "датчик — своя дорожка")
        }
    }
    experiment(backpressureExperiments, "debounce") {
        lane("search", COMPLETED)
    }
    experiment(backpressureExperiments, "sample") {
        lane("progress", COMPLETED)
    }

    experiment(combiningExperiments, "flat-map-concat", step = 0) {
        lane("user 1", null, "concat — в корутине коллектора")
    }
    experiment(combiningExperiments, "flat-map-concat", step = 1) {
        lane("user 3", COMPLETED)
    }
    experiment(combiningExperiments, "flat-map-latest") {
        lane("ko", CANCELLED, "новый запрос отменил старый")
        lane("kotlin", COMPLETED)
    }
    listOf(0, 1).forEach { step ->
        experiment(combiningExperiments, "combine", step) {
            lane("chat", COMPLETED)
        }
    }

    experiment(flowErrorsExperiments, "catch-upstream", step = 0) {
        lane("screen", COMPLETED)
    }
    experiment(flowErrorsExperiments, "catch-upstream", step = 1) {
        lane("screen", FAILED, "ошибка после catch")
    }
    experiment(flowErrorsExperiments, "transparency") {
        lane("collector", FAILED)
    }
    experiment(flowErrorsExperiments, "on-completion") {
        lane("normal", COMPLETED)
        lane("error", COMPLETED)
        lane("cancelled", CANCELLED)
    }
    listOf(0, 1).forEach { step ->
        experiment(flowErrorsExperiments, "retry", step) {
            lane("screen", COMPLETED)
        }
    }

    experiment(hotFlowsExperiments, "code-after-collect") {
        lane("cold", COMPLETED, "холодный collect кончился сам")
        lane("hot", CANCELLED, "горячий collect отменили")
    }
    experiment(hotFlowsExperiments, "cold-vs-hot") {
        lane("hot-2", CANCELLED)
        lane("socket", CANCELLED, "сокет замолчал после ухода экранов")
    }

    // callback-flow и unsubscribe идут от настоящего потока «gps» — их проверяет BridgesTest
    experiment(bridgesExperiments, "no-await-close") {
        lane("map", FAILED)
    }
    experiment(bridgesExperiments, "channel-flow", step = 0) {
        lane("refresh", COMPLETED, "сервер успел")
        logHas("показываю 5 чатов с сервера")
    }
    experiment(bridgesExperiments, "channel-flow", step = 1) {
        lane("refresh", CANCELLED, "ушёл экран — ушёл refresh")
    }
}.rows

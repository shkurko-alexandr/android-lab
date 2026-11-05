package shkurko.lab.coroutines.experiments

import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.experiments.l00_threads.threadsExperiments
import shkurko.lab.coroutines.experiments.l01_suspend.suspendExperiments
import shkurko.lab.coroutines.experiments.l02_builders.buildersExperiments
import shkurko.lab.coroutines.experiments.l03_context.contextExperiments
import shkurko.lab.coroutines.experiments.l04_dispatchers.dispatchersExperiments
import shkurko.lab.coroutines.experiments.l05_structured.structuredExperiments
import shkurko.lab.coroutines.experiments.l06_cancellation.cancellationExperiments
import shkurko.lab.coroutines.experiments.l07_exceptions.exceptionsExperiments
import shkurko.lab.coroutines.experiments.l08_parallel.parallelExperiments
import shkurko.lab.coroutines.experiments.l09_shared.sharedStateExperiments
import shkurko.lab.coroutines.experiments.l10_channels.channelsExperiments
import shkurko.lab.coroutines.experiments.l11_cold_flow.coldFlowExperiments
import shkurko.lab.coroutines.experiments.l12_backpressure.backpressureExperiments
import shkurko.lab.coroutines.experiments.l13_combining.combiningExperiments
import shkurko.lab.coroutines.experiments.l14_flow_errors.flowErrorsExperiments
import shkurko.lab.coroutines.experiments.l15_hot_flows.hotFlowsExperiments
import shkurko.lab.coroutines.experiments.l16_bridges.bridgesExperiments
import shkurko.lab.coroutines.experiments.l17_lifecycle.lifecycleExperiments
import shkurko.lab.coroutines.experiments.l18_search.searchExperiments
import shkurko.lab.coroutines.experiments.l19_work.workExperiments
import shkurko.lab.coroutines.experiments.l20_testing.testingExperiments
import shkurko.lab.coroutines.experiments.l21_no_threads.noThreadsExperiments
import shkurko.lab.coroutines.experiments.l22_compose.composeExperiments

/** Готовые темы опытов — в порядке изучения. */
val experimentTopics: List<ExperimentTopic> = listOf(
    suspendExperiments,
    buildersExperiments,
    contextExperiments,
    dispatchersExperiments,
    structuredExperiments,
    cancellationExperiments,
    exceptionsExperiments,
    parallelExperiments,
    sharedStateExperiments,
    channelsExperiments,
    coldFlowExperiments,
    backpressureExperiments,
    combiningExperiments,
    flowErrorsExperiments,
    hotFlowsExperiments,
    bridgesExperiments,
    lifecycleExperiments,
    searchExperiments,
    workExperiments,
    composeExperiments,
    testingExperiments,
    noThreadsExperiments,
)

/**
 * Темы опытов только для уроков (раздел «Уроки», эксперимент) — в «Опытах» их нет: опыты на обычных потоках для
 * уроков до корутин.
 */
val lessonOnlyTopics: List<ExperimentTopic> = listOf(threadsExperiments)

/**
 * Тема опытов по номеру — из «Опытов» или только для уроков: так её ищет лента урока. Списку «Опытов» и ссылкам
 * с карточек — только [experimentTopics].
 */
fun experimentTopic(number: Int): ExperimentTopic = (experimentTopics + lessonOnlyTopics).first { it.number == number }

/** Название темы опытов по номеру. */
fun topicTitle(number: Int): String? = experimentTopics.firstOrNull { it.number == number }?.title

package shkurko.lab.coroutines.lessons

import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.lessons.l00_threads.threadsExperiments
import shkurko.lab.coroutines.lessons.l01_suspend.suspendExperiments
import shkurko.lab.coroutines.lessons.l02_builders.buildersExperiments
import shkurko.lab.coroutines.lessons.l03_context.contextExperiments
import shkurko.lab.coroutines.lessons.l04_dispatchers.dispatchersExperiments
import shkurko.lab.coroutines.lessons.l05_structured.structuredExperiments
import shkurko.lab.coroutines.lessons.l06_cancellation.cancellationExperiments
import shkurko.lab.coroutines.lessons.l07_exceptions.exceptionsExperiments
import shkurko.lab.coroutines.lessons.l08_parallel.parallelExperiments
import shkurko.lab.coroutines.lessons.l09_shared.sharedStateExperiments
import shkurko.lab.coroutines.lessons.l10_channels.channelsExperiments
import shkurko.lab.coroutines.lessons.l11_cold_flow.coldFlowExperiments
import shkurko.lab.coroutines.lessons.l12_backpressure.backpressureExperiments
import shkurko.lab.coroutines.lessons.l13_combining.combiningExperiments
import shkurko.lab.coroutines.lessons.l14_flow_errors.flowErrorsExperiments
import shkurko.lab.coroutines.lessons.l15_hot_flows.hotFlowsExperiments
import shkurko.lab.coroutines.lessons.l16_bridges.bridgesExperiments
import shkurko.lab.coroutines.lessons.l17_lifecycle.lifecycleExperiments
import shkurko.lab.coroutines.lessons.l18_search.searchExperiments
import shkurko.lab.coroutines.lessons.l19_work.workExperiments
import shkurko.lab.coroutines.lessons.l20_testing.testingExperiments
import shkurko.lab.coroutines.lessons.l21_no_threads.noThreadsExperiments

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
    testingExperiments,
    noThreadsExperiments,
)

/**
 * Темы опытов только для уроков (раздел «Уроки», эксперимент) — в «Опытах» их нет: опыты на обычных потоках для
 * уроков до корутин.
 */
val lessonOnlyTopics: List<ExperimentTopic> = listOf(threadsExperiments)

/** Название темы опытов по номеру. */
fun topicTitle(number: Int): String? = experimentTopics.firstOrNull { it.number == number }?.title

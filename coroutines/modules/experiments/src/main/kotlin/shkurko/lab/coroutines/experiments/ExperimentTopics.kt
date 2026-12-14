package shkurko.lab.coroutines.experiments

import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.experiments.backpressure.backpressureExperiments
import shkurko.lab.coroutines.experiments.bridges.bridgesExperiments
import shkurko.lab.coroutines.experiments.builders.buildersExperiments
import shkurko.lab.coroutines.experiments.cancellation.cancellationExperiments
import shkurko.lab.coroutines.experiments.channels.channelsExperiments
import shkurko.lab.coroutines.experiments.coldflow.coldFlowExperiments
import shkurko.lab.coroutines.experiments.combining.combiningExperiments
import shkurko.lab.coroutines.experiments.context.contextExperiments
import shkurko.lab.coroutines.experiments.dispatchers.dispatchersExperiments
import shkurko.lab.coroutines.experiments.exceptions.exceptionsExperiments
import shkurko.lab.coroutines.experiments.flowerrors.flowErrorsExperiments
import shkurko.lab.coroutines.experiments.hotflows.hotFlowsExperiments
import shkurko.lab.coroutines.experiments.lifecycle.lifecycleExperiments
import shkurko.lab.coroutines.experiments.nothreads.noThreadsExperiments
import shkurko.lab.coroutines.experiments.parallel.parallelExperiments
import shkurko.lab.coroutines.experiments.shared.sharedStateExperiments
import shkurko.lab.coroutines.experiments.structured.structuredExperiments
import shkurko.lab.coroutines.experiments.suspension.suspendExperiments
import shkurko.lab.coroutines.experiments.testing.testingExperiments
import shkurko.lab.coroutines.experiments.threads.threadsExperiments
import shkurko.lab.coroutines.experiments.work.workExperiments

/** Все темы опытов; в каком порядке их проходят, задают уроки. */
val experimentTopics: List<ExperimentTopic> = listOf(
    threadsExperiments,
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
    workExperiments,
    testingExperiments,
    noThreadsExperiments,
)

/** Тема опытов по номеру: так её ищет лента урока. */
fun experimentTopic(number: Int): ExperimentTopic = experimentTopics.first { it.number == number }

package shkurko.lab.coroutines.lessons

import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.lessons.l01_suspend.SuspendExperiments
import shkurko.lab.coroutines.lessons.l02_builders.BuildersExperiments
import shkurko.lab.coroutines.lessons.l03_context.ContextExperiments
import shkurko.lab.coroutines.lessons.l04_dispatchers.DispatchersExperiments
import shkurko.lab.coroutines.lessons.l05_structured.StructuredExperiments
import shkurko.lab.coroutines.lessons.l06_cancellation.CancellationExperiments
import shkurko.lab.coroutines.lessons.l07_exceptions.ExceptionsExperiments
import shkurko.lab.coroutines.lessons.l08_parallel.ParallelExperiments
import shkurko.lab.coroutines.lessons.l09_shared.SharedStateExperiments
import shkurko.lab.coroutines.lessons.l10_channels.ChannelsExperiments
import shkurko.lab.coroutines.lessons.l11_cold_flow.ColdFlowExperiments
import shkurko.lab.coroutines.lessons.l12_backpressure.BackpressureExperiments
import shkurko.lab.coroutines.lessons.l13_combining.CombiningExperiments
import shkurko.lab.coroutines.lessons.l14_flow_errors.FlowErrorsExperiments
import shkurko.lab.coroutines.lessons.l15_hot_flows.HotFlowsExperiments
import shkurko.lab.coroutines.lessons.l16_bridges.BridgesExperiments
import shkurko.lab.coroutines.lessons.l17_lifecycle.LifecycleExperiments
import shkurko.lab.coroutines.lessons.l18_search.SearchExperiments
import shkurko.lab.coroutines.lessons.l19_work.WorkExperiments
import shkurko.lab.coroutines.lessons.l20_testing.TestingExperiments
import shkurko.lab.coroutines.lessons.l21_no_threads.NoThreadsExperiments

/** Готовые темы опытов — в порядке изучения. */
val experimentTopics: List<ExperimentTopic> = listOf(
    SuspendExperiments,
    BuildersExperiments,
    ContextExperiments,
    DispatchersExperiments,
    StructuredExperiments,
    CancellationExperiments,
    ExceptionsExperiments,
    ParallelExperiments,
    SharedStateExperiments,
    ChannelsExperiments,
    ColdFlowExperiments,
    BackpressureExperiments,
    CombiningExperiments,
    FlowErrorsExperiments,
    HotFlowsExperiments,
    BridgesExperiments,
    LifecycleExperiments,
    SearchExperiments,
    WorkExperiments,
    TestingExperiments,
    NoThreadsExperiments,
)

/** Тема опытов, которая ещё в работе (см. docs/ROADMAP.md). */
data class PlannedTopic(val number: Int, val title: String)

/** Что будет дальше — в порядке изучения. */
val plannedTopics: List<PlannedTopic> = listOf()

/** Название темы опытов по номеру — готового или запланированного. */
fun topicTitle(number: Int): String? = experimentTopics.firstOrNull { it.number == number }?.title
    ?: plannedTopics.firstOrNull { it.number == number }?.title

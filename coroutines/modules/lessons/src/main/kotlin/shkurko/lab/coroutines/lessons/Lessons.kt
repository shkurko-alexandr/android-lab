package shkurko.lab.coroutines.lessons

import shkurko.lab.coroutines.core.engine.model.Lesson
import shkurko.lab.coroutines.lessons.l01_suspend.SuspendLesson
import shkurko.lab.coroutines.lessons.l02_builders.BuildersLesson
import shkurko.lab.coroutines.lessons.l03_context.ContextLesson
import shkurko.lab.coroutines.lessons.l04_dispatchers.DispatchersLesson
import shkurko.lab.coroutines.lessons.l05_structured.StructuredLesson
import shkurko.lab.coroutines.lessons.l06_cancellation.CancellationLesson
import shkurko.lab.coroutines.lessons.l07_exceptions.ExceptionsLesson
import shkurko.lab.coroutines.lessons.l08_parallel.ParallelLesson
import shkurko.lab.coroutines.lessons.l09_shared.SharedStateLesson
import shkurko.lab.coroutines.lessons.l10_channels.ChannelsLesson
import shkurko.lab.coroutines.lessons.l11_cold_flow.ColdFlowLesson
import shkurko.lab.coroutines.lessons.l12_backpressure.BackpressureLesson
import shkurko.lab.coroutines.lessons.l13_combining.CombiningLesson
import shkurko.lab.coroutines.lessons.l14_flow_errors.FlowErrorsLesson
import shkurko.lab.coroutines.lessons.l15_hot_flows.HotFlowsLesson
import shkurko.lab.coroutines.lessons.l16_bridges.BridgesLesson
import shkurko.lab.coroutines.lessons.l17_lifecycle.LifecycleLesson
import shkurko.lab.coroutines.lessons.l18_search.SearchLesson
import shkurko.lab.coroutines.lessons.l19_work.WorkLesson
import shkurko.lab.coroutines.lessons.l20_testing.TestingLesson
import shkurko.lab.coroutines.lessons.l21_no_threads.NoThreadsLesson

/** Готовые уроки — в порядке изучения. */
val allLessons: List<Lesson> = listOf(
    SuspendLesson,
    BuildersLesson,
    ContextLesson,
    DispatchersLesson,
    StructuredLesson,
    CancellationLesson,
    ExceptionsLesson,
    ParallelLesson,
    SharedStateLesson,
    ChannelsLesson,
    ColdFlowLesson,
    BackpressureLesson,
    CombiningLesson,
    FlowErrorsLesson,
    HotFlowsLesson,
    BridgesLesson,
    LifecycleLesson,
    SearchLesson,
    WorkLesson,
    TestingLesson,
    NoThreadsLesson,
)

/** Урок, который ещё в работе (см. docs/ROADMAP.md). */
data class PlannedLesson(val number: Int, val title: String)

/** Что будет дальше — в порядке изучения. */
val plannedLessons: List<PlannedLesson> = listOf()

/** Название урока по номеру — готового или запланированного. */
fun lessonTitle(number: Int): String? = allLessons.firstOrNull { it.number == number }?.title
    ?: plannedLessons.firstOrNull { it.number == number }?.title

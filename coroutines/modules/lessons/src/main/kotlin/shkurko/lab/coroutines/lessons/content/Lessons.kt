package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Claim
import shkurko.lab.coroutines.lessons.model.Concept
import shkurko.lab.coroutines.lessons.model.Form
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep

/** Модули уроков — в порядке изучения, как разделы теории; план курса — docs/LESSONS_PLAN.md. */
val lessonModules: List<LessonModule> by lazy {
    listOf(
        asyncWhyModule,
        firstCoroutineModule,
        launchAndWaitModule,
        contextModule,
        dispatchersModule,
        cancellationModule,
        errorsModule,
        insideModule,
        sharedDataModule,
        flowModule,
        hotFlowsModule,
        channelsModule,
        androidModule,
        testingModule,
    )
}

/** Готовые уроки всех модулей — в порядке изучения. */
val lessons: List<Lesson> by lazy { lessonModules.flatMap { it.lessons } }

/** Модуль урока. */
fun moduleOf(lesson: Lesson): LessonModule = lessonModules.first { lesson in it.lessons }

/**
 * Коды уроков в порядке изучения. Текст урока ссылается назад по коду — `"урок ${lessonNumber("launch-and-job")}"`:
 * переставили уроки — номера в тексте и у самих уроков поменяются сами. Отдельно от [lessons]: тексты собираются раньше списка.
 */
private val lessonOrder: List<String> = listOf(
    "why-screen-freezes",
    "wait-or-compute",
    "before-coroutines",
    "what-is-coroutine",
    "how-to-start-coroutine",
    "why-coroutines-win",
    "launch-and-job",
    "async-and-await",
    "where-coroutines-live",
    "coroutine-context",
    "suspend-not-background",
    "choose-dispatcher",
    "how-many-at-once",
    "cancel-is-request",
    "cancellation-cleanup",
    "timeouts",
    "coroutine-tree",
    "error-goes-up",
    "async-errors",
    "supervisor-and-handler",
    "suspension-point",
    "callback-bridge",
    "back-to-thread",
    "shared-mutable-state",
    "mutex-and-atomic",
    "confinement",
    "cold-flow",
    "flow-operators",
    "flow-on",
    "slow-collector",
    "debounce-sample",
    "combining-flows",
    "flow-errors",
    "state-flow",
    "mutable-state-flow",
    "shared-flow",
    "callback-flow",
    "channel-and-events",
    "produce-and-fan-out",
    "select-and-channel-flow",
    "lifecycle-collect",
    "work-manager",
    "run-test",
    "test-dispatchers",
    "turbine",
)

/** Урок курса: номер — место его кода [id] в [lessonOrder], чтобы вставка урока не двигала номера руками. */
internal fun lesson(
    id: String,
    title: String,
    question: String,
    goal: String,
    introduces: List<Concept>,
    steps: List<LessonStep>,
    magic: List<Form> = emptyList(),
    claims: List<Claim> = emptyList(),
): Lesson = Lesson(lessonNumber(id), id, title, question, goal, introduces, steps, magic, claims)

/** Номер урока по его коду. */
internal fun lessonNumber(id: String): Int =
    (lessonOrder.indexOf(id) + 1).also { check(it > 0) { "нет урока $id" } }

/** Коды уроков по порядку — для сверки с [lessons] в тесте. */
internal val lessonIdsInOrder: List<String> get() = lessonOrder

package shkurko.lab.coroutines.lessons.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.GOAL_LABEL
import shkurko.lab.coroutines.core.engine.model.StepKind
import shkurko.lab.coroutines.core.engine.model.StepLabel
import shkurko.lab.coroutines.core.engine.progress.ExperimentKey
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.core.engine.progress.percent
import shkurko.lab.coroutines.core.engine.ui.ExperimentTopicsScreen
import shkurko.lab.coroutines.core.engine.ui.ExperimentsScreen
import shkurko.lab.coroutines.core.engine.ui.LessonFeed
import shkurko.lab.coroutines.core.engine.ui.LessonLabels
import shkurko.lab.coroutines.core.engine.ui.NightChoice
import shkurko.lab.coroutines.core.engine.ui.TopicExits
import shkurko.lab.coroutines.core.engine.ui.TopicSection
import shkurko.lab.coroutines.lessons.content.lessons
import shkurko.lab.coroutines.lessons.content.moduleOf
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonPlace
import shkurko.lab.coroutines.lessons.model.LessonStep
import shkurko.lab.coroutines.lessons.model.LessonTimeLog
import shkurko.lab.coroutines.lessons.model.LessonTimer
import shkurko.lab.coroutines.lessons.model.StepRole
import shkurko.lab.coroutines.lessons.model.progress
import shkurko.lab.coroutines.lessons.model.role
import shkurko.lab.kit.designsystem.component.SectionIntro
import shkurko.lab.kit.shell.FeedbackSubject
import shkurko.lab.kit.shell.LabNavigator
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route
import shkurko.lab.kit.theory.TheoryCardView

/** Уроки модуля с прогрессом; путь наверху — «Модуль N», ведёт к модулям, домик — на главный. */
@Composable
fun LabShellScope.LessonModuleScreen(module: LessonModule, progress: ExperimentProgress) {
    val night by services.themeSettings.night.collectAsStateWithLifecycle()
    ExperimentTopicsScreen(
        topics = module.lessons.map { it.topic },
        stepIds = { topic -> lessons.first { it.topic == topic }.stepIds },
        path = module.label,
        title = module.title,
        hint = module.subtitle,
        progress = progress,
        onBack = nav::back,
        onHome = { nav.backTo(Route.Home) },
        onOpen = { nav.open(Route.Lesson(it.number)) },
        nightPalette = night,
        onNightPalette = services.themeSettings::setNight,
        onReset = { forgetFeedback(module.lessons.flatMap { it.feedbackKeys }.toSet()) },
    )
}

/** Модуль урока в шапке; у первого урока модуля — ещё блок модуля над стартовым экраном. */
private fun sectionOf(lesson: Lesson): TopicSection {
    val module = moduleOf(lesson)
    val intro = SectionIntro(module.label, module.title, module.subtitle).takeIf { module.lessons.first() == lesson }
    return TopicSection(module.label, topicCount = lessons.maxOf { it.number }, intro)
}

/** Вид шага для значка и шапки — по роли шага в уроке. */
private val StepRole.kind: StepKind
    get() = when (this) {
        StepRole.Question -> StepKind.Situation
        StepRole.Explanation -> StepKind.Theory
        StepRole.Show -> StepKind.Experiment
        StepRole.Transfer -> StepKind.Check
    }

/** Урок — лента на экране опытов: карточки рисует теория ([TheoryCardView]), отзыв — о шаге урока. */
@Composable
fun LabShellScope.LessonFeedScreen(lesson: Lesson, step: Int?, progress: ExperimentProgress) {
    val night by services.themeSettings.night.collectAsStateWithLifecycle()
    val cards = remember(lesson) { lesson.cardSteps.map { it.card } }
    val feed = LessonFeed(
        steps = lesson.pages,
        cardIds = cards.map { it.id },
        cardLabels = lesson.cardSteps.zip(cards) { cardStep, card -> StepLabel(cardStep.role.kind, card.title) },
        card = { index ->
            TheoryCardView(cards[index], onShowAnswer = {
                progress.markRan(ExperimentKey(lesson.number, lesson.stepId(lesson.cardSteps[index])))
            })
        },
        cardFeedback = { feedbackButton(cardSubject(lesson, lesson.cardSteps[it])) },
        introFeedback = { feedbackButton(introSubject(lesson)) },
        experimentFeedback = { experiment, code -> feedbackButton(experimentSubject(lesson, experiment, code)) },
        courseEnd = { onDismiss -> LessonsEnd(progress, onDismiss) },
    )
    val timer = rememberLessonTimer(lesson)
    val index = lessons.indexOf(lesson)
    ExperimentsScreen(
        topic = lesson.topic,
        section = sectionOf(lesson),
        feed = feed,
        progress = progress,
        exits = TopicExits(
            back = nav::back,
            list = { nav.showList(moduleRoute(lesson)) },
            home = { nav.backTo(Route.Home) },
            nextTopic = lessons.getOrNull(index + 1)?.let { next -> { showLesson(next) } },
            previousTopic = lessons.getOrNull(index - 1)?.let { previous ->
                { showLesson(previous, previous.steps.lastIndex) }
            },
        ),
        night = NightChoice(night, services.themeSettings::setNight),
        onReset = { forgetFeedback(lesson.feedbackKeys) },
        onPageShow = { page -> timer.onPage(lesson.pages.indexOf(page).takeIf { it >= 0 }) },
        initialStep = step,
    )
}

/** Финал уроков за последним из них: процент и куда дальше. */
@Composable
private fun LabShellScope.LessonsEnd(progress: ExperimentProgress, onDismiss: () -> Unit) {
    val all by progress.progress.collectAsStateWithLifecycle()
    LessonsEndDialog(
        percent = lessons.map { it.progress(all) }.percent(),
        // «назад» из «На практике» — на главный, а не в конец урока
        onOpenPractice = {
            nav.backTo(Route.Home)
            nav.open(Route.Theory)
        },
        onOpenLessons = { nav.showList(moduleRoute(lessons.last())) },
        onDismiss = onDismiss,
    )
}

/**
 * Замер времени на шагах урока ([LessonTimer]) — в файл на телефоне ([LessonTimeLog]). Заход в урок переживает
 * поворот (rememberSaveable): посещения до и после поворота — одно прохождение.
 */
@Composable
private fun LabShellScope.rememberLessonTimer(lesson: Lesson): LessonTimer {
    val filesDir = LocalContext.current.filesDir
    val session = rememberSaveable(lesson.id) { System.currentTimeMillis() }
    val timer = remember(lesson, session) {
        val log = LessonTimeLog(File(filesDir, LessonTimeLog.FILE), services.buildInfo.versionName)
        LessonTimer(session, lesson.id, lesson.stepIds, System::currentTimeMillis) { visit ->
            services.appScope.launch(timeLogWriter) { log.append(visit) }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { timer.onBackground() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { timer.onForeground() }
    DisposableEffect(timer) { onDispose { timer.onClose() } }
    return timer
}

// один поток на запись: строки файла не перемешиваются, а диск не держит main
@Suppress("InjectDispatcher")
private val timeLogWriter = Dispatchers.IO.limitedParallelism(1)

private fun moduleRoute(lesson: Lesson) = Route.LessonModule(moduleOf(lesson).number)

/** Соседний урок — вместо текущего, хотя бы и в другом модуле ([LabNavigator.showNeighbour]). */
private fun LabShellScope.showLesson(lesson: Lesson, step: Int? = null) =
    nav.showNeighbour(Route.Lesson(lesson.number, step), moduleRoute(lesson))

/** «Продолжить» с главного: сразу на шаг, под уроком — список уроков модуля и модули, «назад» ведёт туда. */
fun LabShellScope.resumeLesson(place: LessonPlace) {
    nav.open(Route.Lessons)
    nav.open(moduleRoute(place.lesson))
    nav.open(Route.Lesson(place.lesson.number, place.step))
}

/** Номер в отзыве — с буквой раздела, как в углах карточки: «Т.7.4». */
private fun withLetter(number: String) = "${LessonLabels.LETTER}.$number"

/** Отзывы урока — о шагах урока: урок и код шага; в заголовке — номер шага. */
internal fun cardSubject(lesson: Lesson, step: LessonStep.Card) = FeedbackSubject.lessonCard(
    step.card,
    lesson.id,
    step = lesson.stepId(step),
    number = withLetter(lesson.stepNumber(step)),
)

internal fun introSubject(lesson: Lesson) = FeedbackSubject.lessonIntro(
    lesson.id,
    number = withLetter("${lesson.number}"),
    text = listOf(lesson.title, lesson.question, "$GOAL_LABEL: ${lesson.goal}").joinToString("\n\n"),
)

private fun experimentSubject(lesson: Lesson, experiment: Experiment, code: String): FeedbackSubject {
    val step = lesson.steps.first { it is LessonStep.Experiment && it.id == experiment.id }
    return FeedbackSubject.experiment(
        lesson.id,
        step = lesson.stepId(step),
        number = withLetter(lesson.stepNumber(step)),
        experimentTitle = experiment.title,
        description = experiment.description,
        code = code,
    )
}

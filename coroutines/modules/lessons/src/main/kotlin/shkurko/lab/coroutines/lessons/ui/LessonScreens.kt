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
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.core.engine.progress.percent
import shkurko.lab.coroutines.core.engine.ui.ExperimentTopicsScreen
import shkurko.lab.coroutines.core.engine.ui.ExperimentsScreen
import shkurko.lab.coroutines.core.engine.ui.LessonFeed
import shkurko.lab.coroutines.core.engine.ui.TopicKind
import shkurko.lab.coroutines.lessons.content.lessons
import shkurko.lab.coroutines.lessons.content.moduleOf
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep
import shkurko.lab.coroutines.lessons.model.LessonTimeLog
import shkurko.lab.coroutines.lessons.model.LessonTimer
import shkurko.lab.coroutines.lessons.model.StepRole
import shkurko.lab.coroutines.lessons.model.progress
import shkurko.lab.coroutines.lessons.model.role
import shkurko.lab.kit.designsystem.component.Crumb
import shkurko.lab.kit.designsystem.component.PathLine
import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.shell.FeedbackSubject
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route
import shkurko.lab.kit.theory.ExperimentCatalog
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryCardView

/** Уроки модуля с прогрессом — тем же экраном, что «Опыты»; путь наверху ведёт к модулям, домик — на главный. */
@Composable
fun LabShellScope.LessonModuleScreen(module: LessonModule, progress: ExperimentProgress) {
    ExperimentTopicsScreen(
        topics = module.lessons.map { it.topic },
        progress = progress,
        onBack = nav::back,
        onOpen = { nav.open(Route.Lesson(it.number)) },
        kind = TopicKind.Lesson,
        stepIds = { topic -> lessons.first { it.topic == topic }.stepIds },
        title = module.title,
        hint = module.subtitle,
        overline = { PathLine(listOf(Crumb(TopicKind.Lesson.listTitle, nav::back))) },
        canReset = false,
        onHome = { nav.backTo(Route.Home) },
    )
}

/** Вид шага для значка и шапки — по роли шага в уроке. */
private val StepRole.kind: StepKind
    get() = when (this) {
        StepRole.Question -> StepKind.Situation
        StepRole.Explanation -> StepKind.Theory
        StepRole.Show -> StepKind.Experiment
        StepRole.Transfer -> StepKind.Check
    }

/**
 * Урок — лента на экране опытов: карточки рисует теория ([TheoryCardView]), отзыв о карточке уходит туда же, куда
 * из теории (тот же код — те же черновик и оценка), отзыв об опыте — как из «Опытов».
 */
@Composable
fun LabShellScope.LessonFeedScreen(lesson: Lesson, step: Int?, progress: ExperimentProgress, theory: Theory) {
    val night by services.themeSettings.night.collectAsStateWithLifecycle()
    val cards = remember(lesson) { lesson.cardSteps.map { it.shown(theory) } }
    val feed = LessonFeed(
        steps = lesson.pages,
        cardIds = cards.map { it.id },
        cardLabels = lesson.cardSteps.zip(cards) { cardStep, card -> StepLabel(cardStep.role.kind, card.title) },
        card = { TheoryCardView(cards[it], ExperimentCatalog.None, onOpenExperiments = {}, onShowAnswer = {}) },
        cardFeedback = { feedbackButton(cardSubject(theory, lesson, lesson.cardSteps[it], cards[it])) },
        introFeedback = { feedbackButton(introSubject(lesson)) },
    )
    val timer = rememberLessonTimer(lesson)
    val index = lessons.indexOf(lesson)
    ExperimentsScreen(
        topic = lesson.topic,
        topicCount = lessons.maxOf { it.number },
        progress = progress,
        onBack = nav::back,
        initialStep = step,
        onNextTopic = lessons.getOrNull(index + 1)?.let { next -> { showLesson(next) } },
        // назад со старта — на последний шаг прошлого урока, как в «Опытах»
        onPreviousTopic = lessons.getOrNull(index - 1)?.let { previous ->
            { showLesson(previous, previous.steps.lastIndex) }
        },
        onHome = { nav.backTo(Route.Home) },
        onReset = { forgetFeedback(lesson.feedbackKeys) },
        feedback = { experiment, _, code -> feedbackButton(experimentSubject(lesson, experiment, code)) },
        nightPalette = night,
        onNightPalette = services.themeSettings::setNight,
        kind = TopicKind.Lesson,
        feed = feed,
        onPageShow = { page -> timer.onPage(lesson.pages.indexOf(page).takeIf { it >= 0 }) },
        courseEnd = { onDismiss ->
            val all by progress.progress.collectAsStateWithLifecycle()
            LessonsEndDialog(
                percent = lessons.map { it.progress(all) }.percent(),
                // «назад» из «На практике» — на главный, а не в конец урока
                onOpenPractice = {
                    nav.backTo(Route.Home)
                    nav.open(Route.Theory)
                },
                onOpenLessons = nav::back,
                onDismiss = onDismiss,
            )
        },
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

/**
 * Соседний урок — вместо текущего, а под ним — список уроков его модуля: «назад» ведёт к модулю урока, даже если
 * листание перешло в другой модуль, а стек не растёт от урока к уроку.
 */
private fun LabShellScope.showLesson(lesson: Lesson, step: Int? = null) {
    nav.backTo(Route.Lessons)
    nav.open(Route.LessonModule(moduleOf(lesson).number))
    nav.open(Route.Lesson(lesson.number, step))
}

/**
 * Отзыв о карточке урока. Карточка теории — как из теории (лист теории, коды раздела, темы и карточки — общие
 * черновик и оценка); своя карточка урока — раздел `lessons`, тема — код урока.
 */
private fun cardSubject(theory: Theory, lesson: Lesson, step: LessonStep.CardStep, card: TheoryCard): FeedbackSubject {
    val number = lesson.cardNumber(step, theory)
    val (part, topic, title) = when (step) {
        is LessonStep.TheoryRef -> {
            val (theoryTopic, _) = checkNotNull(theory.findCard(card.id))
            Triple(theory.partOf(theoryTopic).id, theoryTopic.id, number)
        }

        is LessonStep.Own -> Triple("lessons", lesson.id, "урока $number")
    }
    return FeedbackSubject.card(card, part, topic, title = "Оцените карточку $title")
}

/**
 * Отзыв о стартовом экране урока — как о своей карточке урока: лист теории, раздел `lessons`, тема — код урока.
 * В снимок — название, вопрос и цель: урок могут переписать, а отзыв останется понятным.
 */
internal fun introSubject(lesson: Lesson) = FeedbackSubject(
    kind = FeedbackKind.Theory,
    part = "lessons",
    topic = lesson.id,
    id = lesson.introFeedbackId,
    title = "Оцените урок ${lesson.number}",
    text = listOf(lesson.title, lesson.question, "$GOAL_LABEL: ${lesson.goal}").joinToString("\n\n"),
    hasCode = false,
    hasAnalogy = false,
    subject = "этом уроке",
    textLabel = "Текст",
    hasTrace = false,
)

/**
 * Отзыв об опыте урока — на лист опытов под его темой опытов (черновик и оценка общие с «Опытами»); в заголовке —
 * номер шага урока, как в углу страницы.
 */
private fun experimentSubject(lesson: Lesson, experiment: Experiment, code: String): FeedbackSubject {
    val topic = lesson.topic.codeTopic(experiment.id)
    val step = lesson.steps.indexOfFirst { it is LessonStep.Experiment && it.id == experiment.id } + 1
    return FeedbackSubject.experiment(
        topic = topic,
        id = experiment.id,
        title = "Оцените опыт урока ${lesson.number}.$step",
        experimentTitle = experiment.title,
        description = experiment.description,
        code = code,
    )
}

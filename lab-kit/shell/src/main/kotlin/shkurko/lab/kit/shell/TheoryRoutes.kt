package shkurko.lab.kit.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.kit.designsystem.theme.NightPalette
import shkurko.lab.kit.feedback.shareFeedbackCsv
import shkurko.lab.kit.theory.ExperimentCatalog
import shkurko.lab.kit.theory.SearchScreen
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCardsScreen
import shkurko.lab.kit.theory.TheoryPartsScreen
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.TheoryTopicsScreen

/**
 * Куда ведут ссылки с карточек: [link] — «Опыты N» или «Урок N» по номеру, [end] — кнопка финала теории
 * («К опытам»; null — кнопки нет).
 */
class TheoryLinks(val link: (number: Int) -> Route, val end: Route?) {
    companion object {
        /** Ссылки на темы опытов, финал — к их списку. */
        val Experiments = TheoryLinks(link = { Route.ExperimentTopic(it) }, end = Route.ExperimentTopics)
    }
}

/** Маршрут теории — его рисует каркас, остальные — курс. */
internal val Route.isTheory: Boolean
    get() = this == Route.Theory || this == Route.Search || this is Route.TheoryPart || this is Route.TheoryTopic

/** Экраны теории: разделы, поиск, темы раздела, карточки темы. */
@Composable
internal fun TheoryScreen(
    route: Route,
    theory: Theory,
    nav: LabNavigator,
    services: LabServices,
    experiments: ExperimentCatalog,
    links: TheoryLinks,
    feedback: ShellFeedback,
    night: NightPalette?,
) {
    fun partRoute(topic: TheoryTopic) = Route.TheoryPart(theory.parts.indexOf(theory.partOf(topic)))
    fun topicRoute(topic: TheoryTopic) = Route.TheoryTopic(theory.topics.indexOf(topic))
    when (route) {
        Route.Theory -> {
            val context = LocalContext.current
            val history by services.feedback.history.collectAsStateWithLifecycle()
            val pending by services.feedback.outbox.collectAsStateWithLifecycle()
            TheoryPartsScreen(
                theory = theory,
                progress = services.readProgress,
                onBack = nav::back,
                onOpenPart = { part -> nav.open(Route.TheoryPart(part)) },
                onSearch = { nav.open(Route.Search) },
                feedbackPending = pending.size,
                onExportFeedback = { shareFeedbackCsv(context, history) },
                ratedKeys = feedback.ratedKeys(),
                onForgetFeedback = feedback::forget,
            )
        }

        Route.Search -> SearchScreen(
            theory = theory,
            onBack = nav::back,
            onOpenCard = { topic, card -> nav.open(topicRoute(topic).copy(card = card)) },
        )

        is Route.TheoryPart -> TheoryTopicsScreen(
            theory = theory,
            part = theory.parts[route.index],
            progress = services.readProgress,
            onBack = nav::back,
            onOpenTopic = { topic -> nav.open(topicRoute(topic)) },
            onOpenPart = { part -> nav.showPart(Route.TheoryPart(theory.parts.indexOf(part))) },
            onHome = { nav.backTo(Route.Home) },
            nightPalette = night,
            onNightPalette = services.themeSettings::setNight,
            ratedKeys = feedback.ratedKeys(),
            onForgetFeedback = feedback::forget,
        )

        is Route.TheoryTopic -> {
            val topic = theory.topics[route.index]
            val topicPart = partRoute(topic)
            TheoryCardsScreen(
                theory = theory,
                topic = topic,
                initialCard = route.card,
                onOpenPart = { if (topicPart in nav) nav.backTo(topicPart) else nav.open(topicPart) },
                progress = services.readProgress,
                experiments = experiments,
                onBack = nav::back,
                onOpenExperiments = { number -> nav.open(links.link(number)) },
                onOpenTopic = { next -> nav.showTopic(partRoute(next), topicRoute(next)) },
                onPreviousTopic = { previous ->
                    nav.showTopic(partRoute(previous), topicRoute(previous).copy(card = previous.cards.lastIndex))
                },
                onOpenAllExperiments = links.end?.takeIf { experiments != ExperimentCatalog.None }?.let { end ->
                    { nav.showOverHome(end) }
                },
                onFeedback = feedback::openCard,
                ratings = feedback.sentRatings(),
                draftRatings = feedback.draftRatings(),
                onLeaveCard = feedback::leaveCard,
                onHome = { nav.backTo(Route.Home) },
                nightPalette = night,
                onNightPalette = services.themeSettings::setNight,
            )
        }

        Route.Home, Route.ExperimentTopics, is Route.ExperimentTopic, Route.Lessons, is Route.LessonModule,
        is Route.Lesson, is Route.CourseScreen,
        ->
            error("не маршрут теории: $route")
    }
}

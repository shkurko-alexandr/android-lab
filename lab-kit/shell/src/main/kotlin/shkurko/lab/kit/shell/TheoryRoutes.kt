package shkurko.lab.kit.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import shkurko.lab.kit.designsystem.theme.NightPalette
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

/** Маршрут раздела, в котором тема [topic]: он лежит в стеке под темой. */
internal fun Theory.partRoute(topic: TheoryTopic) = Route.TheoryPart(parts.indexOf(partOf(topic)))

internal fun Theory.topicRoute(topic: TheoryTopic, card: Int? = null) = Route.TheoryTopic(topics.indexOf(topic), card)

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
    when (route) {
        Route.Theory -> {
            TheoryPartsScreen(
                theory = theory,
                progress = services.readProgress,
                onBack = nav::back,
                onOpenPart = { part -> nav.open(Route.TheoryPart(part)) },
                onSearch = { nav.open(Route.Search) },
                ratedKeys = feedback.ratedKeys(),
                onForgetFeedback = feedback::forget,
            )
        }

        Route.Search -> SearchScreen(
            theory = theory,
            onBack = nav::back,
            onOpenCard = { topic, card -> nav.open(theory.topicRoute(topic, card)) },
        )

        is Route.TheoryPart -> TheoryTopicsScreen(
            theory = theory,
            part = theory.parts[route.index],
            progress = services.readProgress,
            onBack = nav::back,
            onOpenTopic = { topic -> nav.open(theory.topicRoute(topic)) },
            onOpenPart = { part -> nav.showPart(Route.TheoryPart(theory.parts.indexOf(part))) },
            onHome = { nav.backTo(Route.Home) },
            nightPalette = night,
            onNightPalette = services.themeSettings::setNight,
            ratedKeys = feedback.ratedKeys(),
            onForgetFeedback = feedback::forget,
        )

        is Route.TheoryTopic -> {
            val topic = theory.topics[route.index]
            val topicPart = theory.partRoute(topic)
            TheoryCardsScreen(
                theory = theory,
                topic = topic,
                initialCard = route.card,
                onOpenPart = { if (topicPart in nav) nav.backTo(topicPart) else nav.open(topicPart) },
                progress = services.readProgress,
                experiments = experiments,
                onBack = nav::back,
                onOpenExperiments = { number -> nav.open(links.link(number)) },
                onOpenTopic = { next -> nav.showTopic(theory.partRoute(next), theory.topicRoute(next)) },
                onPreviousTopic = { previous ->
                    nav.showTopic(theory.partRoute(previous), theory.topicRoute(previous, previous.cards.lastIndex))
                },
                onOpenAllExperiments = links.end?.takeIf { experiments != ExperimentCatalog.None }?.let { end ->
                    { nav.showOverHome(end) }
                },
                feedback = { card -> feedback.Star(theory.feedbackSubject(card)) },
                onHome = { nav.backTo(Route.Home) },
                nightPalette = night,
                onNightPalette = services.themeSettings::setNight,
                ratedKeys = feedback.ratedKeys(),
                onForgetFeedback = feedback::forget,
            )
        }

        Route.Home, Route.ExperimentTopics, is Route.ExperimentTopic, Route.Lessons, is Route.LessonModule,
        is Route.Lesson, is Route.CourseScreen,
        ->
            error("не маршрут теории: $route")
    }
}

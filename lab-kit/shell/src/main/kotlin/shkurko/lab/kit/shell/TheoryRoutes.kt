package shkurko.lab.kit.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import shkurko.lab.kit.designsystem.theme.NightPalette
import shkurko.lab.kit.theory.ExperimentCatalog
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCardsScreen
import shkurko.lab.kit.theory.TheoryPartsScreen
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.TheoryTopicsScreen

/** Маршрут теории — его рисует каркас, остальные — курс. */
internal val Route.isTheory: Boolean
    get() = this == Route.Theory || this is Route.TheoryPart || this is Route.TheoryTopic

/** Маршрут раздела, в котором тема [topic]: он лежит в стеке под темой. */
internal fun Theory.partRoute(topic: TheoryTopic) = Route.TheoryPart(parts.indexOf(partOf(topic)))

internal fun Theory.topicRoute(topic: TheoryTopic, card: Int? = null) = Route.TheoryTopic(topics.indexOf(topic), card)

/** Экраны теории: разделы, темы раздела, карточки темы. */
@Composable
internal fun TheoryScreen(
    route: Route,
    theory: Theory,
    nav: LabNavigator,
    services: LabServices,
    experiments: ExperimentCatalog,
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
                onOpenExperiments = { number -> nav.open(Route.Lesson(number)) },
                onOpenTopic = { next -> nav.showTopic(theory.partRoute(next), theory.topicRoute(next)) },
                onPreviousTopic = { previous ->
                    nav.showTopic(theory.partRoute(previous), theory.topicRoute(previous, previous.cards.lastIndex))
                },
                feedback = { card -> feedback.Star(theory.feedbackSubject(card)) },
                onHome = { nav.backTo(Route.Home) },
                nightPalette = night,
                onNightPalette = services.themeSettings::setNight,
                ratedKeys = feedback.ratedKeys(),
                onForgetFeedback = feedback::forget,
            )
        }

        Route.Home, Route.Search, Route.Lessons, is Route.LessonModule, is Route.Lesson, is Route.CourseScreen ->
            error("не маршрут теории: $route")
    }
}

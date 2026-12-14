package shkurko.lab.kit.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import shkurko.lab.kit.designsystem.component.ScreenMenu
import shkurko.lab.kit.designsystem.component.TopicExits
import shkurko.lab.kit.designsystem.theme.NightPalette
import shkurko.lab.kit.theory.ExperimentCatalog
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCardsScreen
import shkurko.lab.kit.theory.TheoryPart
import shkurko.lab.kit.theory.TheoryPartsScreen
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.TheoryTopicsScreen

/** Маршрут раздела, в котором тема [topic]: он лежит в стеке под темой. */
internal fun Theory.partRoute(topic: TheoryTopic) = partRoute(partOf(topic))

private fun Theory.partRoute(part: TheoryPart) = Route.TheoryPart(parts.indexOf(part))

internal fun Theory.topicRoute(topic: TheoryTopic, card: Int? = null) = Route.TheoryTopic(topics.indexOf(topic), card)

/** Экраны теории: разделы, темы раздела, карточки темы. */
@Composable
internal fun TheoryScreen(
    route: Route.OfTheory,
    theory: Theory,
    nav: LabNavigator,
    services: LabServices,
    experiments: ExperimentCatalog,
    feedback: ShellFeedback,
    night: NightPalette,
) {
    val menu = ScreenMenu(
        onHome = { nav.backTo(Route.Home) },
        nightPalette = night,
        onNightPalette = services.themeSettings::setNight,
    )
    when (route) {
        Route.Theory -> {
            TheoryPartsScreen(
                theory = theory,
                progress = services.readProgress,
                onBack = nav::back,
                onOpenPart = { part -> nav.open(theory.partRoute(part)) },
                onSearch = { nav.open(Route.Search) },
                rated = feedback.rated(),
            )
        }

        is Route.TheoryPart -> TheoryTopicsScreen(
            theory = theory,
            part = theory.parts[route.index],
            progress = services.readProgress,
            onBack = nav::back,
            onOpenTopic = { topic -> nav.open(theory.topicRoute(topic)) },
            onOpenPart = { part -> nav.replace(theory.partRoute(part)) },
            menu = menu,
            rated = feedback.rated(),
        )

        is Route.TheoryTopic -> {
            val topic = theory.topics[route.index]
            TheoryCardsScreen(
                theory = theory,
                topic = topic,
                progress = services.readProgress,
                experiments = experiments,
                exits = TopicExits(
                    back = nav::back,
                    list = { nav.showList(theory.partRoute(topic)) },
                    nextTopic = theory.nextTopic(topic)?.let { next ->
                        { nav.showNeighbour(theory.topicRoute(next), theory.partRoute(next)) }
                    },
                    previousTopic = theory.previousTopic(topic)?.let { previous ->
                        val lastCard = theory.topicRoute(previous, previous.cards.lastIndex)
                        ({ nav.showNeighbour(lastCard, theory.partRoute(previous)) })
                    },
                ),
                onOpenLesson = { number -> nav.open(Route.Lesson(number)) },
                menu = menu,
                rated = feedback.rated(),
                feedback = { card -> feedback.Star(theory.feedbackSubject(card)) },
                initialCard = route.card,
            )
        }
    }
}

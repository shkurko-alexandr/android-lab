package shkurko.lab.compose.theory

import shkurko.lab.compose.theory.content.basics.aboutTopic
import shkurko.lab.compose.theory.content.basics.composableTopic
import shkurko.lab.compose.theory.content.basics.declarativeTopic
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryPart

/** Теория курса: разделы в порядке изучения, от простого к сложному. План — docs/THEORY_PLAN.md. */
val composeTheory = Theory(
    listOf(
        TheoryPart(
            id = "basics",
            title = "Основы",
            subtitle = "декларативный UI и @Composable",
            topics = listOf(aboutTopic, declarativeTopic, composableTopic),
        ),
    ),
)

package shkurko.lab.compose.theory

import shkurko.lab.compose.theory.content.intro.aboutTopic
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryPart

/** Теория курса: разделы в порядке изучения. План — docs/THEORY_PLAN.md (пока черновик). */
val composeTheory = Theory(
    listOf(
        TheoryPart(
            id = "intro",
            title = "Введение",
            subtitle = "о курсе",
            topics = listOf(aboutTopic),
        ),
    ),
)

package shkurko.lab.kit.theory

import androidx.compose.runtime.Composable
import shkurko.lab.kit.designsystem.component.SectionIntro
import shkurko.lab.kit.designsystem.component.StartPage
import shkurko.lab.kit.designsystem.component.StartPageStep

/**
 * Стартовый экран темы — тот же, что у урока ([StartPage]): зачем тема и какие в ней карточки. Блок раздела — только
 * у первой его темы: видно, что начался новый раздел; у остальных раздел и так в шапке.
 */
@Composable
internal fun TopicIntro(theory: Theory, topic: TheoryTopic, readIds: Set<String>) {
    val part = theory.partOf(topic)
    val section = if (part.topics.first() == topic) {
        SectionIntro("Раздел ${theory.parts.indexOf(part) + 1}", part.title, part.about ?: part.subtitle)
    } else {
        null
    }
    StartPage(
        label = "Тема ${part.topics.indexOf(topic) + 1} из ${part.topics.size}",
        title = topic.title,
        stepsTitle = "${cardsCount(topic.cards.size)} · прочитано ${topic.readCount(readIds)}",
        steps = topic.cards.map { StartPageStep(it.title, done = it.id in readIds) },
        section = section,
    ) {
        ParagraphText((topic.about ?: topic.subtitle).replaceFirstChar { it.uppercase() })
    }
}

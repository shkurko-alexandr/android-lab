package shkurko.lab.kit.theorytesting

import shkurko.lab.kit.designsystem.component.SectionIntro
import shkurko.lab.kit.theory.Theory

/**
 * Тексты стартового экрана (`StartPage`) — чтобы оценить его высоту без эмулятора. [name] — для сообщения теста,
 * [about] — абзацы под названием, [stepIcons] — у строк списка есть значок вида (уроки): тексту остаётся меньше места.
 */
class StartPageText(
    val name: String,
    val section: SectionIntro?,
    val title: String,
    val about: List<String>,
    val steps: List<String>,
    val stepIcons: Boolean,
) {
    /** Высота на телефоне 393 dp шириной; высоты строк и отступы — из `StartPage`. */
    fun estimatedHeightDp(): Int {
        val sectionBlock = section?.let { 20 + 4 + lines(it.title, 28) * 28 + 4 + lines(it.subtitle, 42) * 20 }
        val topicBlock = 20 + lines(title, 25) * 32 + about.sumOf { 12 + lines(it, 35) * 24 }
        val stepsBlock = 20 + 8 + steps.sumOf { lines(it, if (stepIcons) 36 else 39) * 20 + STEP_PADDING_DP }
        val blocks = listOfNotNull(sectionBlock, topicBlock, stepsBlock)
        return blocks.sumOf { it + BLOCK_PADDING_DP } + (blocks.size - 1) * 4
    }

    private companion object {
        const val BLOCK_PADDING_DP = 24
        const val STEP_PADDING_DP = 4
    }
}

/** Стартовые экраны тем теории — те же тексты, что рисует `TopicIntro`. */
internal fun Theory.startPages(): List<StartPageText> = parts.flatMapIndexed { i, part ->
    part.topics.map { topic ->
        StartPageText(
            name = "Тема ${topicNumber(topic)} «${topic.title}»",
            section = SectionIntro("Раздел ${i + 1}", part.title, part.about ?: part.subtitle)
                .takeIf { part.topics.first() == topic },
            title = topic.title,
            about = listOf(topic.about ?: topic.subtitle),
            steps = topic.cards.map { it.title },
            stepIcons = false,
        )
    }
}

/** Сколько строк займёт текст, если в строку влезает [charsPerLine] символов. */
internal fun lines(text: String, charsPerLine: Int) = (text.length + charsPerLine - 1) / charsPerLine

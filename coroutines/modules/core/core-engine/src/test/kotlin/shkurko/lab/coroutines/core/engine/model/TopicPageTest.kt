package shkurko.lab.coroutines.core.engine.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TopicPageTest {

    @Test
    fun pagerPageZeroIsIntroAndExperimentsFollow() {
        val pages = TopicPages.of(3)
        assertEquals(TopicPage.Intro, pages.at(0))
        assertEquals(TopicPage.Experiment(0), pages.at(1))
        assertEquals(3, pages.indexOf(TopicPage.Experiment(2)))
        assertEquals(3, pages.lastIndex)
    }

    @Test
    fun cardLinkOpensExperimentAndUnknownIndexOpensIntro() {
        val pages = TopicPages.of(3)
        assertEquals(TopicPage.Intro, pages.link(null))
        assertEquals(TopicPage.Experiment(1), pages.link(1))
        assertEquals(TopicPage.Intro, pages.link(7))
    }

    @Test
    fun linkToLastStepOfLessonOpensThatStepEvenIfItIsCard() {
        // «назад» со старта урока — на последний шаг прошлого урока, а там обычно карточка «проверь себя»
        val pages = TopicPages(listOf(TopicPage.Card(0), TopicPage.Experiment(0), TopicPage.Card(1)))
        assertEquals(TopicPage.Card(1), pages.link(2))
        assertEquals(TopicPage.Experiment(0), pages.link(1))
    }

    @Test
    fun pageNumberCountsCardsAndExperimentsTogetherInLesson() {
        val pages = TopicPages(listOf(TopicPage.Card(0), TopicPage.Experiment(0), TopicPage.Card(1)))
        assertEquals(listOf("7.1", "7.2", "7.3"), pages.steps.map { pages.numberOf(7, it) })
        assertEquals("3.2", TopicPages.of(3).numberOf(3, TopicPage.Experiment(1)), "в теме опытов шаг — опыт")
    }

    @Test
    fun lessonPagesMixCardsAndExperimentsInFeedOrder() {
        val pages = TopicPages(
            listOf(TopicPage.Card(0), TopicPage.Experiment(0), TopicPage.Card(1), TopicPage.Experiment(1)),
        )
        assertEquals(TopicPage.Card(0), pages.at(1))
        assertEquals(TopicPage.Experiment(0), pages.at(2))
        assertEquals(4, pages.indexOf(TopicPage.Experiment(1)))
        assertEquals(2, pages.stepOf(TopicPage.Card(1)))
        assertEquals(-1, pages.stepOf(TopicPage.Intro))
    }
}

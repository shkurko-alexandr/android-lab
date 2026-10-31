package shkurko.lab.coroutines.core.engine.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TopicPageTest {

    @Test
    fun pagerPageZeroIsIntroAndExperimentsFollow() {
        assertEquals(TopicPage.Intro, TopicPage.at(0))
        assertEquals(TopicPage.Experiment(0), TopicPage.at(1))
        assertEquals(3, TopicPage.Experiment(2).pagerIndex)
    }

    @Test
    fun cardLinkOpensExperimentAndUnknownIndexOpensIntro() {
        assertEquals(TopicPage.Intro, TopicPage.link(null, count = 3))
        assertEquals(TopicPage.Experiment(1), TopicPage.link(1, count = 3))
        assertEquals(TopicPage.Intro, TopicPage.link(7, count = 3))
    }
}

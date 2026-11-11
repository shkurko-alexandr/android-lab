package shkurko.lab.coroutines.core.engine.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.TopicPage
import shkurko.lab.coroutines.core.engine.model.TopicPages

class PageTitleTest {

    private val lesson = ExperimentTopic(number = 10, title = "Контекст корутины", summary = "") { emptyList() }
    private val pages = TopicPages(listOf(TopicPage.Card(0), TopicPage.Experiment(0), TopicPage.Card(1)))

    @Test
    fun lessonStepsHaveSameTitleForCardsAndExperiments() {
        val titles = pages.steps.map { pageTitle(it, TopicKind.Lesson, lesson, pages) }
        assertEquals(listOf("Шаг 10.1", "Шаг 10.2", "Шаг 10.3"), titles)
    }

    @Test
    fun introIsNamedByTopicAndExperimentTopicCountsExperiments() {
        assertEquals("Урок 10", pageTitle(TopicPage.Intro, TopicKind.Lesson, lesson, pages))
        val topicPages = TopicPages.of(3)
        assertEquals("Опыт 10.2", pageTitle(TopicPage.Experiment(1), TopicKind.Experiments, lesson, topicPages))
    }
}

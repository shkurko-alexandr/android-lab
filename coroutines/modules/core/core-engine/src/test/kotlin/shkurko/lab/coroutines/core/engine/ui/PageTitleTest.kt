package shkurko.lab.coroutines.core.engine.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.StepKind
import shkurko.lab.coroutines.core.engine.model.TopicPage
import shkurko.lab.coroutines.core.engine.model.TopicPages

class PageTitleTest {

    private val lesson = ExperimentTopic(number = 10, title = "Контекст корутины", summary = "") { emptyList() }
    private val pages = TopicPages(listOf(TopicPage.Card(0), TopicPage.Experiment(0), TopicPage.Card(1)))

    @Test
    fun lessonStepIsTitledByNumberAndAction() {
        val kinds = listOf(StepKind.Situation, StepKind.Experiment, StepKind.Check)
        val titles = pages.steps.zip(kinds) { page, step -> pageTitle(page, TopicKind.Lesson, lesson, pages, step) }
        assertEquals(listOf("10.1 · Подумай", "10.2 · Запусти", "10.3 · Ответь"), titles)
        assertEquals("10.1 · Изучи", pageTitle(pages.steps[0], TopicKind.Lesson, lesson, pages, StepKind.Theory))
    }

    @Test
    fun introIsNamedByTopicAndExperimentTopicCountsExperiments() {
        assertEquals("Урок 10", pageTitle(TopicPage.Intro, TopicKind.Lesson, lesson, pages, step = null))
        val topicPages = TopicPages.of(3)
        val title = pageTitle(TopicPage.Experiment(1), TopicKind.Experiments, lesson, topicPages, StepKind.Experiment)
        assertEquals("Опыт 10.2", title)
    }
}

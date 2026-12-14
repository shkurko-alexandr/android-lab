package shkurko.lab.coroutines.core.engine.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.LessonTopic
import shkurko.lab.coroutines.core.engine.model.StepKind
import shkurko.lab.coroutines.core.engine.model.TopicPage
import shkurko.lab.coroutines.core.engine.model.TopicPages

class PageTitleTest {

    private val lesson =
        LessonTopic(number = 10, title = "Контекст корутины", question = "", goal = "", experiments = emptyList())
    private val pages = TopicPages(listOf(TopicPage.Card(0), TopicPage.Experiment(0), TopicPage.Card(1)))

    @Test
    fun lessonStepIsTitledByNumberAndAction() {
        val kinds = listOf(StepKind.Situation, StepKind.Experiment, StepKind.Check)
        val titles = pages.steps.zip(kinds) { page, step -> pageTitle(page, lesson, pages, step) }
        assertEquals(listOf("10.1 · Подумай", "10.2 · Запусти", "10.3 · Ответь"), titles)
        assertEquals("10.1 · Изучи", pageTitle(pages.steps[0], lesson, pages, StepKind.Theory))
    }

    @Test
    fun introIsNamedByLesson() {
        assertEquals("Урок 10", pageTitle(TopicPage.Intro, lesson, pages, step = null))
    }
}

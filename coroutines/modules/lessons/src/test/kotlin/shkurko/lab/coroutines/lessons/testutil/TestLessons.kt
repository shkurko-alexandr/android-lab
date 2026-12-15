package shkurko.lab.coroutines.lessons.testutil

import shkurko.lab.coroutines.experiments.threads.threadsExperiments
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonStep
import shkurko.lab.kit.theory.TheoryCard

/** Урок-заготовка для тестов логики: не зависит от настоящего контента курса. */
fun testLesson(number: Int, vararg steps: LessonStep) = Lesson(
    number = number,
    id = "lesson-$number",
    title = "Урок $number",
    question = "",
    goal = "",
    introduces = emptyList(),
    steps = steps.toList(),
)

/** Карточка урока; с [question] — «проверь себя». */
fun testCard(id: String, question: String? = null) =
    LessonStep.Card(TheoryCard(id, id, subtitle = null, definition = "", question = question))

/** Опыт урока — настоящий: шагу опыта нужна тема опытов. */
fun testExperiment() = LessonStep.Experiment(topic = threadsExperiments, id = "main-freeze")

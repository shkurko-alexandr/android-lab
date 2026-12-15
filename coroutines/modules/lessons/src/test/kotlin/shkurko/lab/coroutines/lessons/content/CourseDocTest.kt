package shkurko.lab.coroutines.lessons.content

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Документы курса, собранные из кода: устарел — пересобрать, руками не править. */
class CourseDocTest {

    @Test
    fun lessonGraphDocMatchesConceptsAndLessons() = assertUpToDate("LESSON_GRAPH.md", LessonGraphDoc.render())

    @Test
    fun lessonClaimsDocMatchesLessons() = assertUpToDate("LESSON_CLAIMS.md", LessonClaimsDoc.render())

    @Test
    fun experimentTopicsDocMatchesLessons() = assertUpToDate("EXPERIMENT_TOPICS.md", ExperimentTopicsDoc.render())

    private fun assertUpToDate(name: String, rendered: String) {
        val file = File("../../docs/$name")
        if (System.getenv("UPDATE_DOCS") == "1") file.writeText(rendered)
        assertEquals(
            rendered,
            file.takeIf { it.exists() }?.readText(),
            "docs/$name устарел: $UPDATE_COMMAND",
        )
    }
}

/** Как пересобрать документы курса — для сообщения теста и шапки документов. */
const val UPDATE_COMMAND = "UPDATE_DOCS=1 ./gradlew :lessons:testDebugUnitTest --tests '*CourseDocTest*' --rerun"

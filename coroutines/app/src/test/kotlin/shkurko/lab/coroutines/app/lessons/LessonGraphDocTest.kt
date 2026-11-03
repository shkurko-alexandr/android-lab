package shkurko.lab.coroutines.app.lessons

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LessonGraphDocTest {

    @Test
    fun lessonGraphDocMatchesConceptsAndLessons() {
        val file = File("../docs/LESSON_GRAPH.md")
        val rendered = LessonGraphDoc.render()
        if (System.getenv("UPDATE_DOCS") == "1") file.writeText(rendered)
        assertEquals(
            rendered,
            file.takeIf { it.exists() }?.readText(),
            "docs/LESSON_GRAPH.md устарел: UPDATE_DOCS=1 ./gradlew :app:testDebugUnitTest " +
                "--tests '*LessonGraphDocTest*' --rerun",
        )
    }
}

package shkurko.lab.coroutines.lessons.content

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LessonClaimsDocTest {

    @Test
    fun lessonClaimsDocMatchesLessons() {
        val file = File("../../docs/LESSON_CLAIMS.md")
        val rendered = LessonClaimsDoc.render()
        if (System.getenv("UPDATE_DOCS") == "1") file.writeText(rendered)
        assertEquals(
            rendered,
            file.takeIf { it.exists() }?.readText(),
            "docs/LESSON_CLAIMS.md устарел: UPDATE_DOCS=1 ./gradlew :lessons:testDebugUnitTest " +
                "--tests '*LessonClaimsDocTest*' --rerun",
        )
    }
}

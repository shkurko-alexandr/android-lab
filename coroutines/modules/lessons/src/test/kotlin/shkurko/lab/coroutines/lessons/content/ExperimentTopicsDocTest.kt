package shkurko.lab.coroutines.lessons.content

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ExperimentTopicsDocTest {

    @Test
    fun experimentTopicsDocMatchesLessons() {
        val file = File("../../docs/EXPERIMENT_TOPICS.md")
        val rendered = ExperimentTopicsDoc.render()
        if (System.getenv("UPDATE_DOCS") == "1") file.writeText(rendered)
        assertEquals(
            rendered,
            file.takeIf { it.exists() }?.readText(),
            "docs/EXPERIMENT_TOPICS.md устарел: UPDATE_DOCS=1 ./gradlew :lessons:testDebugUnitTest " +
                "--tests '*ExperimentTopicsDocTest*' --rerun",
        )
    }
}

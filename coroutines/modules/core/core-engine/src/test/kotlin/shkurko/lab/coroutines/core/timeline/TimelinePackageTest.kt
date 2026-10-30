package shkurko.lab.coroutines.core.timeline

import java.io.File
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TimelinePackageTest {

    @Test
    fun timelineModelHasNoComposeSoDecisionsStayTestableAndOutOfDrawing() {
        // модель вида — обычный Kotlin: Compose в ней значил бы, что решения снова уехали в рисование
        val dir = File("src/main/kotlin/shkurko/lab/coroutines/core/timeline")
        val files = dir.listFiles { f -> f.extension == "kt" }.orEmpty()
        assertTrue(files.isNotEmpty(), "нет исходников модели в ${dir.absolutePath}")
        val compose = files.filter { file -> file.readLines().any { it.startsWith("import androidx.compose") } }
        assertTrue(compose.isEmpty(), "Compose в модели вида: ${compose.map { it.name }}")
    }
}

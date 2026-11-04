package shkurko.lab.coroutines.lessons

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Границы пакетов уроков: model — урок и граф понятий, content — уроки курса, ui — экраны. Решения и контент — без
 * рисования, зависимости сверху вниз: ui → content → model.
 */
class PackageRulesTest {

    private val root = File("src/main/kotlin/shkurko/lab/coroutines/lessons")

    private fun violations(pkg: String, forbidden: List<String>): List<String> {
        val files = File(root, pkg).listFiles { f -> f.extension == "kt" }.orEmpty()
        assertTrue(files.isNotEmpty(), "нет исходников пакета $pkg в ${root.absolutePath}")
        return files.flatMap { file ->
            file.readLines().filter { line ->
                forbidden.any { line.startsWith("import $it") }
            }.map { "${file.name}: $it" }
        }
    }

    private fun lessons(vararg pkgs: String) = pkgs.map { "shkurko.lab.coroutines.lessons.$it." }

    @Test
    fun allSourcesLiveInKnownPackages() {
        val actual = root.listFiles().orEmpty().map { it.name }.toSet()
        assertEquals(setOf("model", "content", "ui"), actual, "новый пакет — сначала правило для него здесь")
    }

    @Test
    fun modelKnowsNothingAboutContentOrDrawing() {
        // экраны движка опытов — тоже рисование: модели урока хватает его model и progress
        val forbidden = listOf("androidx.compose", "shkurko.lab.coroutines.core.engine.ui.") + lessons("content", "ui")
        assertEquals(emptyList<String>(), violations("model", forbidden))
    }

    @Test
    fun contentIsPlainDataWithoutDrawing() {
        assertEquals(emptyList<String>(), violations("content", listOf("androidx.compose") + lessons("ui")))
    }
}

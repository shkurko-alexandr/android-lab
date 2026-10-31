package shkurko.lab.coroutines.core.engine

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Границы пакетов движка (`coroutines/CLAUDE.md`, «Движок опытов»): решения — в пакетах без рисования, зависимости
 * идут сверху вниз — ui → timeline, run → progress, code, model, trace.
 */
class PackageRulesTest {

    private val root = File("src/main/kotlin/shkurko/lab/coroutines/core/engine")

    private fun imports(pkg: String): Map<String, List<String>> {
        val files = File(root, pkg).listFiles { f -> f.extension == "kt" }.orEmpty()
        assertTrue(files.isNotEmpty(), "нет исходников пакета $pkg в ${root.absolutePath}")
        return files.associate { file -> file.name to file.readLines().filter { it.startsWith("import ") } }
    }

    private fun violations(pkg: String, forbidden: List<String>): List<String> =
        imports(pkg).flatMap { (file, lines) ->
            lines.filter { line -> forbidden.any { line.startsWith("import $it") } }.map { "$file: $it" }
        }

    private fun engine(vararg pkgs: String) = pkgs.map { "shkurko.lab.coroutines.core.engine.$it." }

    @Test
    fun allSourcesLiveInKnownPackages() {
        val known = setOf("model", "trace", "progress", "code", "run", "timeline", "ui")
        val actual = root.listFiles().orEmpty().map { it.name }.toSet()
        assertEquals(known, actual, "новый пакет — сначала правило для него здесь")
    }

    @Test
    fun timelineModelHasNoComposeSoDecisionsStayTestableAndOutOfDrawing() {
        // модель вида — обычный Kotlin: Compose в ней значил бы, что решения снова уехали в рисование
        assertEquals(emptyList<String>(), violations("timeline", listOf("androidx.compose") + engine("run", "ui")))
    }

    @Test
    fun lowerPackagesKnowNothingAboutRunningOrDrawing() {
        val forbidden = listOf("androidx.compose") + engine("run", "timeline", "ui")
        for (pkg in listOf("model", "trace", "progress", "code")) {
            assertEquals(emptyList<String>(), violations(pkg, forbidden), "пакет $pkg")
        }
    }

    @Test
    fun experimentControlKeepsComposeStateButNotDrawing() {
        // run хранит состояние кнопки в Compose state (экран перерисовывается сам), но не рисует
        val drawing = listOf("androidx.compose.ui", "androidx.compose.foundation", "androidx.compose.material3")
        assertEquals(emptyList<String>(), violations("run", drawing + engine("timeline", "ui")))
    }
}

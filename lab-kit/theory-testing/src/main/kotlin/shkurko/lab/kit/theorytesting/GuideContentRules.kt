package shkurko.lab.kit.theorytesting

import java.io.File
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.kit.theory.Guide
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryPart
import shkurko.lab.kit.theory.TheoryTopic

/** Обучалка курса ([guide]) — по тем же правилам, что карточки теории, и с версиями из каталога сборки. */
abstract class GuideContentRules : TheoryContentRules() {
    abstract val guide: Guide

    /** Имя библиотеки в обучалке → её ключ в `gradle/libs.versions.toml`. */
    abstract val catalogKeys: Map<String, String>

    override val theory: Theory by lazy {
        val topic = TheoryTopic(id = "guide", title = "О приложении", subtitle = "", cards = guide.cards)
        Theory(listOf(TheoryPart(id = "guide", title = "О приложении", subtitle = "", topics = listOf(topic))))
    }

    // карточки о кнопках, а не о понятиях: сравнивать их не с чем
    override val analogyOnEveryCard = false

    @Test
    fun libraryVersionsMatchCatalog() {
        val catalog = catalogVersions()
        val outdated = guide.libraries.filterNot { library ->
            val actual = catalog[catalogKeys[library.name]].orEmpty()
            actual == library.version || actual.startsWith(library.version + ".")
        }
        assertTrue(outdated.isEmpty(), "Не те версии, что в gradle/libs.versions.toml: $outdated")
    }

    private fun catalogVersions(): Map<String, String> {
        val file = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "gradle/libs.versions.toml") }
            .first { it.exists() }
        return Regex("""^([\w-]+) = "([^"]+)"""", RegexOption.MULTILINE).findAll(file.readText())
            .associate { it.groupValues[1] to it.groupValues[2] }
    }
}

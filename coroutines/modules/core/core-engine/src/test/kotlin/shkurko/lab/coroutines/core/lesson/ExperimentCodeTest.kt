package shkurko.lab.coroutines.core.lesson

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ExperimentCodeTest {

    @Test
    fun `вырезает тела опытов по порядку, описание со скобками и шаблонами не мешает`() {
        val source = """
            listOf(
                Scenario(
                    title = "Первый (1 с)",
                    description = "Скобка ) в тексте и шаблон ${'$'}{if (x) "a" else "b"}",
                ) {
                    scope.launch { log("один") }
                },
                Scenario(title = "Второй", clearTrace = false) {
                    log("два")
                },
            )
        """.trimIndent()

        assertEquals(listOf("""scope.launch { log("один") }""", """log("два")"""), ExperimentCode.extract(source))
    }

    @Test
    fun `убирает watch и bodyFinished, pause превращает в delay`() {
        val body = """
            scope.launch(CoroutineName("parent")) {
                watch()
                pause(800)
                pause(1000, "думаю…")
                bodyFinished()
            }
        """

        assertEquals(
            """
            scope.launch(CoroutineName("parent")) {
                delay(800)
                delay(1000)
            }
            """.trimIndent(),
            ExperimentCode.clean(body),
        )
    }

    @Test
    fun `suspended разворачивается в сам вызов, blockThread — в Thread sleep, logPlain — в log`() {
        val body = """
            suspended("a.join()") { a.join() }
            val report = suspended("ждём потоки") {
                withContext(Dispatchers.IO) { spawnThreads(1000) }
            }
            blockThread(600, "чтение БД")
            logPlain("готово")
        """

        assertEquals(
            """
            a.join()
            val report = withContext(Dispatchers.IO) { spawnThreads(1000) }
            Thread.sleep(600)
            log("готово")
            """.trimIndent(),
            ExperimentCode.clean(body),
        )
    }
}

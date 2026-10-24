package shkurko.lab.coroutines.lessons

import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.lesson.ExperimentCode
import shkurko.lab.coroutines.core.trace.Tracer

/** Вкладка «Код»: у каждого опыта каждого урока есть код из исходника, и он без служебной трассировки. */
class ExperimentCodeOfLessonsTest {

    @Test
    fun `у каждого опыта есть код, и опытов в исходнике столько же, сколько на экране`() {
        allLessons.forEach { lesson ->
            val source = File("src/main/kotlin/${lesson.experimentsAsset}")
            assertTrue(source.exists(), "нет файла опытов: $source")
            val codes = ExperimentCode.extract(source.readText())
            val scenarios = lesson.scenarios(CoroutineScope(Job()), Tracer())
            assertEquals(scenarios.size, codes.size, "урок ${lesson.number}: опыты и код не совпадают")
            codes.forEachIndexed { i, code ->
                assertTrue(code.isNotBlank(), "урок ${lesson.number}, опыт ${i + 1}: пустой код")
                assertTrue("watch()" !in code, "урок ${lesson.number}, опыт ${i + 1}: остался watch()")
            }
        }
    }
}

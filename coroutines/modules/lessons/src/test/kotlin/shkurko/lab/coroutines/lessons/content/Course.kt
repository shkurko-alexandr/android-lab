package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Concept
import shkurko.lab.coroutines.lessons.model.Form

/**
 * Урок курса для графа — готовый или из плана. [found] — понятия, найденные в его содержимом (у плана — пусто).
 */
class CourseLesson(
    val number: Int,
    val module: Int,
    val moduleTitle: String,
    val title: String,
    val introduces: List<Concept>,
    val magic: List<Form>,
    val found: Set<Concept>,
    val planned: Boolean,
)

/** Весь курс: готовые уроки, за ними — план. */
object Course {
    val lessons: List<CourseLesson> by lazy {
        shkurko.lab.coroutines.lessons.content.lessons.map { lesson ->
            val module = moduleOf(lesson)
            CourseLesson(
                lesson.number,
                module.number,
                module.title,
                lesson.title,
                lesson.introduces,
                lesson.magic,
                pieces(lesson).flatMap { found(it.text) }.toSet(),
                planned = false,
            )
        } + plannedLessons.map {
            CourseLesson(
                it.number,
                it.module,
                plannedModuleTitles.getValue(it.module),
                it.title,
                it.introduces,
                emptyList(),
                emptySet(),
                planned = true,
            )
        }
    }

    /** Кто вводит понятие: номер урока. */
    val introducedIn: Map<Concept, Int> by lazy {
        lessons.flatMap { lesson -> lesson.introduces.map { it to lesson.number } }.toMap()
    }

    fun lessonOf(concept: Concept): Int = introducedIn[concept] ?: Int.MAX_VALUE

    fun where(concept: Concept): String = introducedIn[concept]?.let { "вводит урок $it" } ?: "не вводит никто"

    /** На что урок опирается: предпосылки его понятий и найденное в нём, введённое раньше. */
    fun reliesOn(lesson: CourseLesson): Set<Concept> =
        (lesson.introduces.flatMap { it.needs } + lesson.found).filter { lessonOf(it) < lesson.number }.toSet()
}

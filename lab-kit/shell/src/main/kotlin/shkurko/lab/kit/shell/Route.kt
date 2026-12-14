package shkurko.lab.kit.shell

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Экран приложения — ключ Navigation 3: стек экранов — список таких ключей, при повороте и выгрузке
 * процесса он сохраняется (поэтому `@Serializable`, `rememberLabNavigator`). Кто рисует экран, видно по типу:
 * [Search], [Guide] и [OfTheory] — каркас, [OfCourse] — курс.
 */
@Serializable
sealed interface Route : NavKey {
    @Serializable
    data object Search : Route

    /** Обучалка — карточки о самом приложении. */
    @Serializable
    data object Guide : Route

    /** Экраны теории. Индексы разделов и тем — места в [shkurko.lab.kit.theory.Theory.parts] и [shkurko.lab.kit.theory.Theory.topics]. */
    @Serializable
    sealed interface OfTheory : Route

    /** Экраны, которые рисует курс. */
    @Serializable
    sealed interface OfCourse : Route

    @Serializable
    data object Theory : OfTheory

    @Serializable
    data class TheoryPart(val index: Int) : OfTheory

    /** Тема со стартового экрана или, из поиска, сразу на карточке [card]. */
    @Serializable
    data class TheoryTopic(val index: Int, val card: Int? = null) : OfTheory

    @Serializable
    data object Home : OfCourse

    /** Уроки курса — список модулей. */
    @Serializable
    data object Lessons : OfCourse

    /** Модуль уроков [number] — список его уроков. */
    @Serializable
    data class LessonModule(val number: Int) : OfCourse

    /**
     * Урок [number] (номера сквозные по модулям): лента из карточек теории и опытов — со стартового экрана или сразу
     * на шаге [step] (с нуля) — «назад» со старта следующего урока.
     */
    @Serializable
    data class Lesson(val number: Int, val step: Int? = null) : OfCourse

    /** Свой экран курса [id] (справочник) — каркасу его знать не нужно. */
    @Serializable
    data class CourseScreen(val id: String) : OfCourse
}

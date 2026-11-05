package shkurko.lab.kit.shell

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Экран приложения — ключ Navigation 3: стек экранов — список таких ключей, при повороте и выгрузке
 * процесса он сохраняется (поэтому `@Serializable`, `rememberLabNavigator`). Индексы разделов и тем — места в [shkurko.lab.kit.theory.Theory.parts]
 * и [shkurko.lab.kit.theory.Theory.topics].
 */
@Serializable
sealed interface Route : NavKey {
    @Serializable
    data object Home : Route

    @Serializable
    data object Theory : Route

    @Serializable
    data object Search : Route

    @Serializable
    data class TheoryPart(val index: Int) : Route

    /** Тема со стартового экрана или, из поиска, сразу на карточке [card]. */
    @Serializable
    data class TheoryTopic(val index: Int, val card: Int? = null) : Route

    /** Опыты курса — список тем; экраны опытов рисует курс. */
    @Serializable
    data object ExperimentTopics : Route

    /**
     * Тема опытов [number]: со стартового экрана или сразу на опыте [experiment] (с нуля) — переход по ссылке
     * с карточки. Опыты темы — страницы одного экрана: у них общие корутины («ждём звонка» → «позвонить»).
     */
    @Serializable
    data class ExperimentTopic(val number: Int, val experiment: Int? = null) : Route

    /** Уроки курса (эксперимент) — список модулей; экраны уроков рисует курс. */
    @Serializable
    data object Lessons : Route

    /** Модуль уроков [number] — список его уроков. */
    @Serializable
    data class LessonModule(val number: Int) : Route

    /**
     * Урок [number] (номера сквозные по модулям): лента из карточек теории и опытов — со стартового экрана или сразу
     * на шаге [step] (с нуля) — «назад» со старта следующего урока.
     */
    @Serializable
    data class Lesson(val number: Int, val step: Int? = null) : Route

    /** Свой экран курса [id] (справочник, «О приложении») — каркасу его знать не нужно, рисует курс. */
    @Serializable
    data class CourseScreen(val id: String) : Route
}

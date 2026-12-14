package shkurko.lab.kit.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import shkurko.lab.kit.designsystem.R

/**
 * Иконки Material Symbols (24 dp), лежат векторами в res/drawable.
 * Так не нужна библиотека material-icons: она тяжёлая и больше не обновляется.
 * Новая иконка: Android Studio → New → Vector Asset → Clip Art.
 */
object LabIcons {
    val ArrowBack: Painter @Composable get() = painterResource(R.drawable.ic_arrow_back)
    val Play: Painter @Composable get() = painterResource(R.drawable.ic_play)
    val Search: Painter @Composable get() = painterResource(R.drawable.ic_search)
    val Close: Painter @Composable get() = painterResource(R.drawable.ic_close)
    val ChevronLeft: Painter @Composable get() = painterResource(R.drawable.ic_chevron_left)
    val ChevronRight: Painter @Composable get() = painterResource(R.drawable.ic_chevron_right)

    /** Дальше — уже в следующий раздел (последняя страница темы). */
    val DoubleChevronRight: Painter @Composable get() = painterResource(R.drawable.ic_double_chevron_right)

    /** Книга с закладкой. */
    val Book: Painter @Composable get() = painterResource(R.drawable.ic_book)
    val Wrench: Painter @Composable get() = painterResource(R.drawable.ic_wrench)
    val List: Painter @Composable get() = painterResource(R.drawable.ic_list)

    /** Виды шага урока — одного вида, в кружке: теория (строки текста), опыт (запуск), «проверь себя» (вопрос). */
    val StepSituation: Painter @Composable get() = painterResource(R.drawable.ic_step_situation)
    val StepTheory: Painter @Composable get() = painterResource(R.drawable.ic_step_theory)
    val StepExperiment: Painter @Composable get() = painterResource(R.drawable.ic_step_experiment)
    val StepCheck: Painter @Composable get() = painterResource(R.drawable.ic_step_check)
    val CheckCircle: Painter @Composable get() = painterResource(R.drawable.ic_check_circle)
    val Schedule: Painter @Composable get() = painterResource(R.drawable.ic_schedule)
    val Code: Painter @Composable get() = painterResource(R.drawable.ic_code)
    val Lightbulb: Painter @Composable get() = painterResource(R.drawable.ic_lightbulb)
    val Restart: Painter @Composable get() = painterResource(R.drawable.ic_restart)
    val Star: Painter @Composable get() = painterResource(R.drawable.ic_star)

    /** Контур звезды — оценка сохранена, но ещё не отправлена. */
    val StarOutline: Painter @Composable get() = painterResource(R.drawable.ic_star_outline)

    /** Ночная тема — выбор палитры. */
    val DarkMode: Painter @Composable get() = painterResource(R.drawable.ic_dark_mode)

    /** На главный экран. */
    val Home: Painter @Composable get() = painterResource(R.drawable.ic_home)

    /** О приложении — обучалка. */
    val Info: Painter @Composable get() = painterResource(R.drawable.ic_info)

    /** Меню редких действий экрана («⋮»). */
    val MoreVert: Painter @Composable get() = painterResource(R.drawable.ic_more_vert)
}

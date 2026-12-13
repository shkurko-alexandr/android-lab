package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.TopicPage
import shkurko.lab.coroutines.core.engine.progress.TopicProgress
import shkurko.lab.kit.designsystem.component.CounterText
import shkurko.lab.kit.designsystem.component.Crumb
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.OverflowMenu
import shkurko.lab.kit.designsystem.component.PathLine
import shkurko.lab.kit.designsystem.component.StepsBar
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.designsystem.theme.NightPalette

/**
 * Путь в шапке: [section] — модуль, ведёт к списку его уроков; на стартовом экране тема — в названии,
 * на шаге путь ведёт и к стартовому экрану темы.
 */
@Composable
internal fun TopicPath(
    section: String,
    topic: ExperimentTopic,
    page: TopicPage,
    onBack: () -> Unit,
    toTopic: () -> Unit,
) {
    val crumbs = listOf(Crumb(section, onBack))
    PathLine(if (page == TopicPage.Intro) crumbs else crumbs + Crumb(topic.title, toTopic))
}

/** Ночная тема в меню «⋮»: [palette] — какая сейчас, [onSelect] — выбрать другую. */
class NightChoice(val palette: NightPalette, val onSelect: (NightPalette) -> Unit)

/** Шапка стартового экрана: на главный и редкие действия — как в теме теории. */
@Composable
internal fun IntroTopBarActions(
    onHome: (() -> Unit)?,
    night: NightChoice,
    resetEnabled: Boolean,
    onReset: () -> Unit,
) {
    HomeButton(onHome)
    OverflowMenu(
        night.palette,
        night.onSelect,
        resetLabel = LessonLabels.RESET,
        onReset = onReset,
        resetEnabled = resetEnabled,
    )
}

/** Шапка опыта: [counter] (в альбомной ориентации полосы шагов нет) и на главный. Звезда отзыва — в нижней панели. */
@Composable
internal fun ExperimentTopBarActions(onHome: (() -> Unit)?, counter: @Composable () -> Unit) {
    counter()
    HomeButton(onHome)
}

@Composable
internal fun HomeButton(onHome: (() -> Unit)?) {
    if (onHome == null) return
    IconButton(onClick = onHome) {
        Icon(LabIcons.Home, contentDescription = "На главный", tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Где я в теме: шаги и счётчик; [step] — текущий шаг (с нуля), -1 — стартовый экран. На нём полоса невидима,
 * но место держит — экран не скачет.
 */
@Composable
internal fun StepsRow(step: Int, count: Int, progress: TopicProgress, finishing: Boolean) {
    val alpha by animateFloatAsState(if (step < 0) 0f else 1f, label = "steps")
    Row(
        Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.screen).alpha(alpha),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepsBar(
            step,
            count,
            progress::isRan,
            finishing,
            Modifier.weight(1f),
            isStarted = progress::isStarted,
        )
        // номер шага — крупно на странице, здесь — сколько пройдено
        ProgressCounter(progress, Modifier.padding(start = LabTheme.spacing.s))
    }
}

/** Сколько шагов темы пройдено: «4 / 10 · 40 %», держит ширину самого длинного значения. */
@Composable
internal fun ProgressCounter(progress: TopicProgress, modifier: Modifier = Modifier) {
    CounterText(
        progress.label,
        widest = progress.widestLabel,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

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
import shkurko.lab.coroutines.core.engine.progress.ExperimentTopicReader
import shkurko.lab.kit.designsystem.component.CounterText
import shkurko.lab.kit.designsystem.component.Crumb
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.OverflowMenu
import shkurko.lab.kit.designsystem.component.PathLine
import shkurko.lab.kit.designsystem.component.StepsBar
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.designsystem.theme.NightPalette

/** Путь в шапке: на стартовом экране тема — в названии, на опыте путь ведёт и к стартовому экрану темы. */
@Composable
internal fun TopicPath(topic: ExperimentTopic, intro: Boolean, onBack: () -> Unit, toTopic: () -> Unit) {
    PathLine(listOf(Crumb("Опыты", onBack)) + if (intro) emptyList() else listOf(Crumb(topic.title, toTopic)))
}

/** Шапка стартового экрана: на главный и редкие действия — как в теме теории. */
@Composable
internal fun IntroTopBarActions(
    onHome: (() -> Unit)?,
    nightPalette: NightPalette?,
    onNightPalette: (NightPalette) -> Unit,
    resetEnabled: Boolean,
    onReset: () -> Unit,
) {
    HomeButton(onHome)
    OverflowMenu(nightPalette, onNightPalette, "Сбросить прогресс темы", onReset = onReset, resetEnabled = resetEnabled)
}

/** Шапка опыта: [counter] (в альбомной ориентации полосы шагов нет), звезда отзыва ([feedback]) и на главный. */
@Composable
internal fun ExperimentTopBarActions(
    onHome: (() -> Unit)?,
    counter: @Composable () -> Unit,
    feedback: @Composable () -> Unit,
) {
    counter()
    feedback()
    HomeButton(onHome)
}

@Composable
private fun HomeButton(onHome: (() -> Unit)?) {
    if (onHome == null) return
    IconButton(onClick = onHome) {
        Icon(LabIcons.Home, contentDescription = "На главный", tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Где я в теме: шаги и счётчик. На стартовом экране невидимы, но место держат — экран не скачет. */
@Composable
internal fun StepsRow(
    page: Int,
    reader: ExperimentTopicReader,
    ran: Set<String>,
    finishing: Boolean,
    visible: Boolean,
) {
    val alpha by animateFloatAsState(if (visible) 1f else 0f, label = "steps")
    Row(
        Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.screen).alpha(alpha),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepsBar(
            page - 1,
            reader.lastPage,
            { reader.isRan(it, ran) },
            finishing,
            Modifier.weight(1f),
            isStarted = { reader.isStarted(it, ran) },
        )
        // номер опыта — крупно на странице, здесь — сколько запущено
        ProgressCounter(reader, ran, Modifier.padding(start = LabTheme.spacing.s))
    }
}

/** Сколько опытов темы запущено: «4 / 10 · 40 %», держит ширину самого длинного значения. */
@Composable
internal fun ProgressCounter(reader: ExperimentTopicReader, ran: Set<String>, modifier: Modifier = Modifier) {
    CounterText(
        reader.progressLabel(ran),
        widest = reader.widestProgressLabel,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

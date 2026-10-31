package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.contentDescription
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.progress.ExperimentTopicReader
import shkurko.lab.coroutines.core.engine.progress.ExperimentTopicReader.StepStyle
import shkurko.lab.coroutines.core.engine.run.ExperimentControl
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Нижний ряд: на стартовом экране — «К темам» и [start]; на опыте — ‹ кнопка опыта ›, в альбомной ориентации
 * в том же ряду и вкладки ([tabs]): высоты мало.
 */
@Composable
internal fun BottomBar(
    intro: Boolean,
    landscape: Boolean,
    onBack: () -> Unit,
    start: @Composable () -> Unit,
    tabs: @Composable (Modifier) -> Unit,
    step: @Composable () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    nextKind: NextKind,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.s, vertical = LabTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (intro) {
            TextButton(onClick = onBack) { Text("К темам") }
            Spacer(Modifier.weight(1f))
            start()
            return@Row
        }
        IconButton(onClick = onPrevious) { Icon(LabIcons.ChevronLeft, contentDescription = "Назад") }
        if (landscape) tabs(Modifier.weight(1f).padding(end = LabTheme.spacing.s))
        Box(if (landscape) Modifier else Modifier.weight(1f), contentAlignment = Alignment.Center) { step() }
        IconButton(onClick = onNext) {
            Icon(
                if (nextKind == NextKind.NextExperiment) LabIcons.ChevronRight else LabIcons.DoubleChevronRight,
                contentDescription = nextKind.description,
            )
        }
    }
}

/** Куда ведёт » на последнем опыте или › на остальных. */
internal enum class NextKind(val description: String) {
    NextExperiment("Далее"),
    NextTopic("Следующая тема"),
    TopicList("К темам"),
    ;

    companion object {
        /** На последнем опыте » — дальше уже следующая тема или список тем. */
        fun of(last: Boolean, hasNextTopic: Boolean) = when {
            !last -> NextExperiment
            hasNextTopic -> NextTopic
            else -> TopicList
        }
    }
}

@Composable
internal fun StartButton(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
        IconLabel(label, LabIcons.ChevronRight, iconFirst = false)
    }
}

/**
 * Кнопка опыта: шаг, который она предлагает, и «Идёт…», пока опыт идёт ([ExperimentControl]); второй шаг —
 * своим цветом, отмена — красная с ✕.
 */
@Composable
internal fun ExperimentStepButton(
    experiment: Experiment?,
    page: Int,
    control: ExperimentControl,
    reader: ExperimentTopicReader,
    onPress: () -> Unit,
) {
    val step = control.step(page)
    val current = experiment?.steps?.getOrNull(step)
    val enabled = experiment != null && control.enabled(page, experiment)
    val style = reader.stepStyle(step, current?.cancels == true)
    Button(
        enabled = enabled,
        onClick = onPress,
        colors = style.colors(),
        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
    ) {
        val icon = if (style == StepStyle.Cancel) LabIcons.Close else LabIcons.Play
        if (enabled) {
            IconLabel(current?.label.orEmpty(), icon, iconFirst = true)
        } else {
            IconLabel("Идёт…", LabIcons.Schedule, iconFirst = true)
        }
    }
}

@Composable
private fun StepStyle.colors(): ButtonColors = when (this) {
    StepStyle.Primary -> ButtonDefaults.buttonColors()

    StepStyle.Alternative -> ButtonDefaults.buttonColors(LabTheme.colors.secondAction, LabTheme.colors.onSecondAction)

    StepStyle.Cancel -> ButtonDefaults.buttonColors(
        MaterialTheme.colorScheme.error,
        MaterialTheme.colorScheme.onError,
    )
}

/** Иконка и текст в кнопке (размеры и отступ — по Material). */
@Composable
private fun IconLabel(text: String, icon: Painter, iconFirst: Boolean) {
    if (iconFirst) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
    }
    Text(text)
    if (!iconFirst) {
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
    }
}

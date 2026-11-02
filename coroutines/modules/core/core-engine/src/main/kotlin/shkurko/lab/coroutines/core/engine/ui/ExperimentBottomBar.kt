package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.clearAndSetSemantics
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.TopicPage
import shkurko.lab.coroutines.core.engine.run.ExperimentControl
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.rememberTapHaptic
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Нижний ряд стартового экрана: «К темам» ([backLabel]) и кнопка «Начать» / «Продолжить» / «Повторить». */
@Composable
internal fun IntroBottomBar(onBack: () -> Unit, backLabel: String, startLabel: String, onStart: () -> Unit) {
    BarRow {
        TextButton(onClick = onBack) { Text(backLabel) }
        Spacer(Modifier.weight(1f))
        Button(onClick = onStart, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
            IconLabel(startLabel, LabIcons.ChevronRight, iconFirst = false)
        }
    }
}

/**
 * Нижний ряд опыта: ‹ звезда отзыва ([feedback]) кнопка опыта ›; в альбомной ориентации в том же ряду и вкладки
 * ([tabs]) — высоты мало. Звезда здесь, а не в шапке: в шапке её не замечали.
 */
@Composable
internal fun ExperimentBottomBar(
    landscape: Boolean,
    tabs: @Composable (Modifier) -> Unit,
    step: @Composable () -> Unit,
    feedback: @Composable () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    nextKind: NextKind,
) {
    BarRow {
        IconButton(onClick = onPrevious) { Icon(LabIcons.ChevronLeft, contentDescription = "Назад") }
        if (landscape) tabs(Modifier.weight(1f).padding(end = LabTheme.spacing.s))
        feedback()
        Box(if (landscape) Modifier else Modifier.weight(1f), contentAlignment = Alignment.Center) { step() }
        // место под иконку справа — противовес звезде: кнопка опыта остаётся по центру экрана
        if (!landscape) Spacer(Modifier.width(LabTheme.spacing.xl * 2))
        IconButton(onClick = onNext) {
            Icon(
                if (nextKind == NextKind.NextExperiment) LabIcons.ChevronRight else LabIcons.DoubleChevronRight,
                contentDescription = nextKind.description,
            )
        }
    }
}

/**
 * Низ страницы опыта: вкладки (в альбомной ориентации — в одном ряду с кнопками) и ‹ звезда отзыва ([feedback])
 * кнопка шага ›. Шаг запускается через [state]; [onMarkStep] — отметить сделанный шаг в прогрессе.
 */
@Composable
internal fun ExperimentPageBar(
    page: TopicPage.Experiment,
    experiment: Experiment,
    state: ExperimentsScreenState,
    control: ExperimentControl,
    logSize: Int,
    landscape: Boolean,
    onMarkStep: (step: Int) -> Unit,
    onNext: () -> Unit,
    nextKind: NextKind,
    feedback: @Composable () -> Unit,
) {
    val tabs: @Composable (Modifier) -> Unit = { tabsModifier ->
        ExperimentTabs(experiment.tabs, state.tabOn(page), logSize, { state.selected = it }, tabsModifier)
    }
    if (!landscape) tabs(Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.screen))
    ExperimentBottomBar(
        landscape = landscape,
        tabs = tabs,
        step = {
            ExperimentStepButton(StepButtonState.of(control, page.index, experiment)) { state.press(page, onMarkStep) }
        },
        feedback = feedback,
        onPrevious = state::previous,
        onNext = onNext,
        nextKind = nextKind,
    )
}

/**
 * Место под вкладки опыта на странице без них (стартовый экран, карточка урока): иначе на стыке с опытом pager
 * меняет высоту посреди листания и дёргается. В альбомной ориентации вкладки стоят в ряду кнопок — места не нужно.
 */
@Composable
internal fun TabsPlaceholder(landscape: Boolean) {
    if (landscape) return
    ExperimentTabs(
        Tab.entries,
        Tab.Code,
        logSize = 0,
        onTab = {},
        modifier = Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.screen).alpha(0f)
            .clearAndSetSemantics {},
    )
}

/** Низ карточки урока: ‹ звезда отзыва ([feedback]) ›; кнопки шага нет — карточку только читают. */
@Composable
internal fun CardPageBar(
    state: ExperimentsScreenState,
    landscape: Boolean,
    onNext: () -> Unit,
    nextKind: NextKind,
    feedback: @Composable () -> Unit,
) {
    Column {
        TabsPlaceholder(landscape)
        ExperimentBottomBar(
            landscape = landscape,
            tabs = {},
            step = {},
            feedback = feedback,
            onPrevious = state::previous,
            onNext = onNext,
            nextKind = nextKind,
        )
    }
}

@Composable
private fun BarRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.s, vertical = LabTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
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

/** Что показывает кнопка опыта: подпись шага, вид, можно ли нажать — из [ExperimentControl]. */
internal data class StepButtonState(val label: String, val style: StepStyle, val enabled: Boolean) {
    companion object {
        fun of(control: ExperimentControl, index: Int, experiment: Experiment): StepButtonState {
            val step = control.step(index)
            val current = experiment.steps[step]
            return StepButtonState(
                current.label,
                StepStyle.of(step, current.cancels),
                control.enabled(index, experiment),
            )
        }
    }
}

/** Вид кнопки шага: смена вида — знак, что это другой шаг; отмена — красная. */
internal enum class StepStyle {
    Primary,
    Alternative,
    Cancel,
    ;

    companion object {
        fun of(step: Int, cancels: Boolean): StepStyle = when {
            cancels -> Cancel
            step > 0 -> Alternative
            else -> Primary
        }
    }
}

/** Кнопка опыта: шаг, который она предлагает, и «Идёт…», пока опыт идёт; второй шаг — своим цветом, отмена — с ✕. */
@Composable
internal fun ExperimentStepButton(state: StepButtonState, onPress: () -> Unit) {
    val haptic = rememberTapHaptic()
    Button(
        enabled = state.enabled,
        onClick = {
            haptic()
            onPress()
        },
        colors = state.style.colors(),
        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
    ) {
        val icon = if (state.style == StepStyle.Cancel) LabIcons.Close else LabIcons.Play
        if (state.enabled) {
            IconLabel(state.label, icon, iconFirst = true)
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
private fun RowScope.IconLabel(text: String, icon: Painter, iconFirst: Boolean) {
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

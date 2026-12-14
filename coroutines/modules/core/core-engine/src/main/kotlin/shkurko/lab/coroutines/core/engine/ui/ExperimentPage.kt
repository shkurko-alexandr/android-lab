package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.Dp
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineLanes
import shkurko.lab.coroutines.core.engine.model.TopicPages
import shkurko.lab.coroutines.core.engine.trace.TraceSnapshot
import shkurko.lab.kit.designsystem.component.PageNumber
import shkurko.lab.kit.designsystem.component.bottomBlock
import shkurko.lab.kit.designsystem.component.compactIndent
import shkurko.lab.kit.designsystem.component.highlightKotlin
import shkurko.lab.kit.designsystem.component.inlineCodeStyle
import shkurko.lab.kit.designsystem.component.topBlock
import shkurko.lab.kit.designsystem.component.withInlineCode
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Опыт: содержимое вкладки на всю высоту, внизу — буква «Т» и крупный номер страницы [number]
 * ([TopicPages.numberOf]), как у карточки: «3.7» — опыт 7 темы 3, в уроке — шаг 7 урока 3.
 */
@Composable
internal fun ExperimentPage(
    experiment: Experiment,
    number: String,
    code: String?,
    tab: Tab,
    trace: TraceSnapshot?,
    now: () -> Long,
    modifier: Modifier = Modifier,
) {
    val timeline = experiment.timeline
    val snapshot = trace ?: TraceSnapshot()
    val numberStyle = MaterialTheme.typography.displayLarge
    val numberHeight = with(LocalDensity.current) { numberStyle.lineHeight.toDp() }
    Box(modifier.fillMaxSize()) {
        when (tab) {
            Tab.Code -> CodeView(experiment.description, code, bottomSpace = numberHeight)

            Tab.Timeline -> Column(verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s)) {
                if (timeline?.mainPulse == true) MainThreadHeartbeat()
                TimelineView(
                    snapshot,
                    started = trace != null,
                    now = now,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    startWindow = timeline?.startWindow ?: Timeline().startWindow,
                    view = timeline?.lanes ?: TimelineLanes.COROUTINES,
                    mode = experiment.mode,
                )
            }

            Tab.Log -> LogConsole(
                snapshot.log,
                Modifier.fillMaxSize(),
                showThreads = experiment.logThreads,
                gap = experiment.logGap,
                timeLabel = experiment.logTimeLabel,
            )
        }
        PageNumber(number, Modifier.align(Alignment.BottomCenter), LessonLabels.LETTER)
    }
}

/**
 * Вкладка «Код»: описание опыта и код с подсветкой — одна карточка с разрезом, как вопрос и ответ в теории.
 * Строки кода не длиннее 46 символов (`ExperimentCode.WIDTH`) — влезают в экран; перенос — страховка.
 * Прокрутки вбок нет: она спорила бы со свайпом между опытами.
 * [bottomSpace] под кодом — чтобы долистать последние строки выше крупного номера опыта.
 */
@Composable
private fun CodeView(description: String, code: String?, bottomSpace: Dp) {
    val colors = LabTheme.colors.code
    val shape = MaterialTheme.shapes.medium
    BoxWithConstraints(Modifier.fillMaxSize().clip(shape)) {
        // высота — не меньше экрана: короткий код дотягивается до вкладок
        Column(
            Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight).height(IntrinsicSize.Min),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs),
        ) {
            CodeBlockSurface(shape.topBlock()) {
                // переносы слов, но не по ширине: длинные имена API оставляли бы дыры между словами
                // ✕, 💥 в описании — те же значки, что на таймлайне
                Text(
                    withInlineCode(description, inlineCodeStyle(), ::withLaneMarks),
                    inlineContent = rememberLaneMarkInlines(MaterialTheme.colorScheme.surfaceContainerHighest),
                    style = MaterialTheme.typography.bodySmall.copy(
                        hyphens = Hyphens.Auto,
                        localeList = LocaleList("ru"),
                        lineBreak = LineBreak.Paragraph,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            CodeBlockSurface(shape.bottomBlock(), Modifier.weight(1f)) {
                Text(
                    text = remember(code, colors) {
                        highlightKotlin(compactIndent(code ?: "Код опыта не найден"), colors)
                    },
                    style = LabTheme.codeTypography.code,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = bottomSpace),
                )
            }
        }
    }
}

@Composable
private fun CodeBlockSurface(shape: Shape, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, shape)
            .padding(LabTheme.spacing.m),
    ) { content() }
}

/** Вкладки опыта внизу экрана: у большого телефона их проще достать большим пальцем. Выбранная — залита цветом. */
@Composable
internal fun ExperimentTabs(
    tabs: List<Tab>,
    tab: Tab,
    logSize: Int,
    onTab: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier) {
        tabs.forEachIndexed { i, item ->
            SegmentedButton(
                selected = item == tab,
                onClick = { onTab(item) },
                shape = SegmentedButtonDefaults.itemShape(i, tabs.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                icon = {},
            ) {
                Text(if (item == Tab.Log && logSize > 0) "Лог · $logSize" else item.label)
            }
        }
    }
}

/** Вкладки опыта: код, что он сделал на таймлайне, и лог. */
internal enum class Tab { Code, Timeline, Log }

/** Вкладки опыта: у опыта без таймлайна — только код и лог. */
internal val Experiment.tabs: List<Tab> get() = if (timeline != null) Tab.entries else listOf(Tab.Code, Tab.Log)

/**
 * Куда переключиться после запуска со вкладки [from]: с кода — на таймлайн, а у опыта без него — на лог. С лога и
 * таймлайна никуда не уходим: в опытах на гонки смотрят, как пишется лог.
 */
internal fun Experiment.tabAfterRun(from: Tab): Tab = when (val tab = shown(from)) {
    Tab.Code -> if (timeline != null) Tab.Timeline else Tab.Log
    else -> tab
}

/** Выбранная вкладка [tab] у этого опыта; таймлайна у него нет — лог. */
internal fun Experiment.shown(tab: Tab): Tab = if (tab in tabs) tab else Tab.Log

private val Tab.label: String
    get() = when (this) {
        Tab.Code -> "Код"
        Tab.Timeline -> "Таймлайн"
        Tab.Log -> "Лог"
    }

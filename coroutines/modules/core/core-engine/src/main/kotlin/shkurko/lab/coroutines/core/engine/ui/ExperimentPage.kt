package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import shkurko.lab.coroutines.core.engine.code.ExperimentCode
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineLanes
import shkurko.lab.coroutines.core.engine.trace.TraceSnapshot
import shkurko.lab.kit.designsystem.component.highlightKotlin
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Номер темы у номера опыта — на 30 % мельче: опознать опыт, не споря с его номером. */
private const val TOPIC_SCALE = 0.7f

/**
 * Опыт: содержимое вкладки на всю высоту, в правом нижнем углу — крупный номер опыта,
 * перед ним номер темы помельче: «3.7» — опыт 7 темы 3.
 */
@Composable
internal fun ExperimentPage(
    experiment: Experiment,
    topic: Int,
    number: Int,
    code: String?,
    tab: Tab,
    trace: TraceSnapshot?,
    now: () -> Long,
) {
    val timeline = experiment.timeline
    val snapshot = trace ?: TraceSnapshot()
    val numberStyle = MaterialTheme.typography.displayLarge
    val numberHeight = with(LocalDensity.current) { numberStyle.lineHeight.toDp() }
    Box(Modifier.fillMaxSize()) {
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

            Tab.Log -> LogConsole(snapshot.log, Modifier.fillMaxSize(), showThreads = experiment.logThreads)
        }
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontSize = numberStyle.fontSize * TOPIC_SCALE)) { append("$topic.") }
                append("$number")
            },
            style = numberStyle,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = LabTheme.spacing.m)
                .semantics { contentDescription = "Тема $topic, опыт $number" },
        )
    }
}

/**
 * Вкладка «Код»: описание опыта цитатой (обычным шрифтом с чертой слева — компактнее, чем комментарий моноширинным)
 * и код с подсветкой. Строки кода не длиннее [ExperimentCode.WIDTH] — влезают в экран; прокрутка вбок — страховка.
 * [bottomSpace] под кодом — чтобы долистать последние строки выше крупного номера опыта.
 */
@Composable
private fun CodeView(description: String, code: String?, bottomSpace: Dp) {
    val colors = LabTheme.colors.code
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.medium)
            .verticalScroll(rememberScrollState())
            .padding(LabTheme.spacing.m)
            .padding(bottom = bottomSpace),
        verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.m),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .width(3.dp)
                    .background(MaterialTheme.colorScheme.outline, CircleShape),
            )
            // переносы слов, но не по ширине: длинные имена API оставляли бы дыры между словами
            // ✕, 💥 в описании — те же значки, что на таймлайне
            Text(
                withLaneMarks(description),
                inlineContent = rememberLaneMarkInlines(MaterialTheme.colorScheme.surfaceContainerHighest),
                style = MaterialTheme.typography.bodySmall.copy(
                    hyphens = Hyphens.Auto,
                    localeList = LocaleList("ru"),
                    lineBreak = LineBreak.Paragraph,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = LabTheme.spacing.s),
            )
        }
        Text(
            text = remember(code, colors) { highlightKotlin(code ?: "Код опыта не найден", colors) },
            style = LabTheme.codeTypography.code,
            color = MaterialTheme.colorScheme.onSurface,
            softWrap = false,
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        )
    }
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

/** Куда переключиться после запуска: на таймлайн, а у опыта без него — на лог. */
internal val Experiment.tabAfterRun: Tab get() = if (timeline != null) Tab.Timeline else Tab.Log

/** Выбранная вкладка [tab] у этого опыта; таймлайна у него нет — лог. */
internal fun Experiment.shown(tab: Tab): Tab = if (tab in tabs) tab else Tab.Log

private val Tab.label: String
    get() = when (this) {
        Tab.Code -> "Код"
        Tab.Timeline -> "Таймлайн"
        Tab.Log -> "Лог"
    }

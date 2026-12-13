package shkurko.lab.kit.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Блок раздела над стартовым экраном: [label] — «Модуль 1», [title] — название, [subtitle] — о чём он. */
class SectionIntro(val label: String, val title: String, val subtitle: String)

/** Строка списка на стартовом экране; [icon] — значок вида шага (цвет — параметром), null — без значка. */
class StartPageStep(val title: String, val done: Boolean, val icon: (@Composable (tint: Color) -> Unit)? = null)

/**
 * Стартовый экран темы теории и урока: о чём тема и что в ней, с ✓ у пройденного. Блоки — раздел ([section], только
 * у первой темы раздела), тема, шаги — сходятся краями, как одна карточка с разрезами: части видны порознь, но вместе.
 *
 * @param label номер темы: «Урок 3 из 45»; @param stepsTitle подпись списка: «9 карточек · прочитано 3».
 * @param about о чём тема — под названием.
 */
@Composable
fun StartPage(
    label: String,
    title: String,
    stepsTitle: String,
    steps: List<StartPageStep>,
    modifier: Modifier = Modifier,
    section: SectionIntro? = null,
    about: @Composable () -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val square = CornerSize(0.dp)
    val top = shape.copy(bottomStart = square, bottomEnd = square)
    val bottom = shape.copy(topStart = square, topEnd = square)
    BoxWithConstraints(modifier.fillMaxSize()) {
        // Прокручиваются все блоки вместе: в альбомной ориентации списку под блоками не осталось бы места.
        // Высота — не меньше экрана: короткий список дотягивается до кнопок.
        Column(
            Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight).height(IntrinsicSize.Min),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs),
        ) {
            if (section != null) StartBlock(top) { SectionBlock(section) }
            StartBlock(if (section == null) top else RectangleShape) { TopicBlock(label, title, about) }
            StartBlock(bottom, Modifier.weight(1f)) { StepsBlock(stepsTitle, steps) }
        }
    }
}

@Composable
private fun StartBlock(shape: Shape, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        // свой фон — чтобы стартовый экран сразу отличался от карточек
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        shape = shape,
        modifier = modifier.fillMaxWidth(),
    ) {
        // по бокам — как у карточек, чтобы текст стоял вровень с ними; сверху и снизу меньше: первая тема раздела
        // с тремя блоками должна влезать в экран телефона
        Box(
            Modifier.padding(horizontal = LabTheme.spacing.l + LabTheme.spacing.xs, vertical = LabTheme.spacing.m),
        ) { content() }
    }
}

@Composable
private fun SectionBlock(section: SectionIntro) {
    Column(verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs)) {
        BlockLabel(section.label)
        Text(section.title, style = MaterialTheme.typography.titleLarge)
        Text(
            section.subtitle.replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.bodyMedium,
            color = mutedColor(),
        )
    }
}

@Composable
private fun TopicBlock(label: String, title: String, about: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.m)) {
        Column {
            BlockLabel(label)
            Text(title, style = MaterialTheme.typography.headlineSmall)
        }
        about()
    }
}

@Composable
private fun BlockLabel(text: String) =
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

@Composable
private fun StepsBlock(title: String, steps: List<StartPageStep>) {
    Column {
        Text(title, style = MaterialTheme.typography.labelLarge, color = mutedColor())
        Spacer(Modifier.height(LabTheme.spacing.s))
        steps.forEachIndexed { i, step -> StepRow(i + 1, step) }
    }
}

@Composable
private fun StepRow(number: Int, step: StartPageStep) {
    Row(Modifier.padding(vertical = LabTheme.spacing.xs / 2), verticalAlignment = Alignment.CenterVertically) {
        // номер и галочка — в одной ячейке по центру: названия стоят ровно, «10» влезает
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            if (step.done) {
                Icon(
                    LabIcons.CheckCircle,
                    contentDescription = "Пройдено",
                    tint = LabTheme.colors.running,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Text("$number", style = MaterialTheme.typography.labelMedium, color = mutedColor())
            }
        }
        step.icon?.let { icon ->
            Box(Modifier.padding(start = LabTheme.spacing.s).size(16.dp)) { icon(mutedColor()) }
        }
        Text(
            step.title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = LabTheme.spacing.s),
        )
    }
}

@Composable
private fun mutedColor(): Color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)

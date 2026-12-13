package shkurko.lab.kit.theory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import shkurko.lab.kit.designsystem.component.CodeBlock
import shkurko.lab.kit.designsystem.component.CodeTone
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Одна карточка: заголовок → подзаголовок → суть → аналогия → код («плохо / так лучше») → уроки.
 * Открыта курсу: урок показывает карточку в ленте с опытами так же, как теория. [experiments] и [onOpenExperiments] —
 * для карточек со ссылками на уроки; у карточек самого урока ссылок нет.
 */
@Composable
fun TheoryCardView(
    card: TheoryCard,
    onShowAnswer: (TheoryCard) -> Unit,
    modifier: Modifier = Modifier,
    experiments: ExperimentCatalog = ExperimentCatalog.None,
    onOpenExperiments: (Int) -> Unit = {},
) {
    // каверзный вопрос: сначала вопрос и код, ответ — по кнопке, чтобы успеть подумать
    var answerShown by rememberSaveable(card.id) { mutableStateOf(false) }
    val shape = MaterialTheme.shapes.medium
    val square = CornerSize(0.dp)
    BoxWithConstraints(modifier.fillMaxSize()) {
        // Прокрутка — только страховка для маленьких экранов: карточки рассчитаны на один экран.
        Column(
            Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight).height(IntrinsicSize.Min),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs),
        ) {
            when {
                card.question == null -> CardBlock(shape, Modifier.weight(1f)) {
                    CardTitle(card)
                    Explanation(card, experiments, onOpenExperiments)
                }

                !answerShown -> CardBlock(shape, Modifier.weight(1f)) {
                    Question(card, card.question)
                    FilledTonalButton(
                        onClick = {
                            answerShown = true
                            onShowAnswer(card)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Показать ответ")
                    }
                }

                // вопрос и ответ — одна карточка с разрезом, как блоки стартового экрана (StartPage)
                else -> {
                    CardBlock(shape.copy(bottomStart = square, bottomEnd = square)) { Question(card, card.question) }
                    CardBlock(shape.copy(topStart = square, topEnd = square), Modifier.weight(1f)) {
                        Explanation(card, experiments, onOpenExperiments)
                    }
                }
            }
        }
    }
}

@Composable
private fun CardBlock(shape: Shape, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = shape,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(LabTheme.spacing.l + LabTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.m),
            content = content,
        )
    }
}

@Composable
private fun CardTitle(card: TheoryCard) {
    Column {
        Text(card.title, style = MaterialTheme.typography.headlineSmall)
        card.subtitle?.let {
            Text(it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun Question(card: TheoryCard, question: String) {
    CardTitle(card)
    Paragraphs(question)
    card.code?.let { CodeBlock(it) }
}

/** Суть → аналогия → код → уроки; у вопроса это ответ, а код стоит при вопросе. */
@Composable
private fun Explanation(card: TheoryCard, experiments: ExperimentCatalog, onOpenExperiments: (Int) -> Unit) {
    Paragraphs(card.definition)
    if (card.analogy.isNotBlank()) Analogy(card.analogy)
    if (card.question == null) card.code?.let { CodeBlock(it) }
    card.bad?.let { CodeBlock(it, label = card.pair.badLabel, tone = card.pair.badTone) }
    card.good?.let { CodeBlock(it, label = card.pair.goodLabel, tone = CodeTone.Good) }
    if (card.experiments.isNotEmpty()) ExperimentLinks(card.experiments, experiments, onOpenExperiments)
}

@Composable
private fun ExperimentLinks(
    links: List<ExperimentTopicLink>,
    experiments: ExperimentCatalog,
    onOpenExperiments: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s)) {
        links.forEach { link ->
            ExperimentTopicLinkItem(
                link,
                experiments.linkLabel,
                experiments.title(link.number),
                available = experiments.isAvailable(link.number),
            ) {
                onOpenExperiments(link.number)
            }
        }
    }
}

private val CodePair.badTone: CodeTone
    get() = when (this) {
        CodePair.Mistake -> CodeTone.Bad
        CodePair.Replacement -> CodeTone.Neutral
    }

@Composable
private fun Analogy(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(LabTheme.spacing.m), verticalAlignment = Alignment.CenterVertically) {
            Icon(LabIcons.Lightbulb, contentDescription = "Аналогия", modifier = Modifier.size(20.dp))
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = LabTheme.spacing.s),
            )
        }
    }
}

/**
 * Ссылка на тему опытов или урок: значок опыта и «Опыты 4 — на что смотреть» ([label] — «Опыты» или «Урок»). Название темы —
 * в подсказке для доступности, чтобы не тратить на него строку. Неготовая тема показана, но не нажимается.
 */
@Composable
private fun ExperimentTopicLinkItem(
    link: ExperimentTopicLink,
    label: String,
    topicTitle: String?,
    available: Boolean,
    onClick: () -> Unit,
) {
    val accent = if (available) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = accent, fontWeight = FontWeight.SemiBold)) {
            append("$label ${link.number}")
            if (!available) append(" · скоро")
        }
        append(" — ")
        append(link.focus)
    }
    Surface(
        onClick = onClick,
        enabled = available,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "$label ${link.number}. ${topicTitle.orEmpty()}" },
    ) {
        Row(
            Modifier.padding(horizontal = LabTheme.spacing.m, vertical = LabTheme.spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(LabIcons.StepExperiment, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(start = LabTheme.spacing.s),
            )
            if (available) {
                Icon(
                    LabIcons.ChevronRight,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(start = LabTheme.spacing.xs),
                )
            }
        }
    }
}

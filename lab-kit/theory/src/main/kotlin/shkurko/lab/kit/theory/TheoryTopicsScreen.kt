package shkurko.lab.kit.theory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.kit.designsystem.component.CounterText
import shkurko.lab.kit.designsystem.component.Crumb
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.NumberBadge
import shkurko.lab.kit.designsystem.component.OverflowMenu
import shkurko.lab.kit.designsystem.component.PathLine
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.designsystem.theme.NightPalette

/**
 * Темы одного раздела с прогрессом чтения. «⋮» → сброс раздела: прочитанное и оценки его карточек ([ratedKeys] —
 * ключи оценённых и черновиков, [onForgetFeedback] — забыть их).
 */
@Composable
fun TheoryTopicsScreen(
    theory: Theory,
    part: TheoryPart,
    progress: ReadProgress,
    onBack: () -> Unit,
    onOpenTopic: (topic: TheoryTopic) -> Unit,
    onOpenPart: (part: TheoryPart) -> Unit,
    /** Сразу на главный экран — домик в верхней панели; null — домика нет. */
    modifier: Modifier = Modifier,
    onHome: (() -> Unit)? = null,
    /** Текущая ночная тема — пункт меню «⋮» (только в тёмной теме); null — пункта нет. */
    nightPalette: NightPalette? = null,
    onNightPalette: (NightPalette) -> Unit = {},
    ratedKeys: Set<String> = emptySet(),
    onForgetFeedback: (Set<String>) -> Unit = {},
) {
    val readIds by progress.readIds.collectAsStateWithLifecycle()
    var confirmReset by remember { mutableStateOf(false) }
    val read = part.readCount(readIds)
    val rated = part.feedbackKeys.any { it in ratedKeys }

    LabScaffold(
        modifier = modifier,
        // разделы теории точками — видно, сколько разделов впереди
        overline = {
            PathLine(listOf(Crumb(theory.title, onBack))) {
                PartDots(theory, part, readIds, Modifier.padding(start = LabTheme.spacing.s))
            }
        },
        titleContent = { Text(part.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        onBack = onBack,
        // как на экране темы: домик на виду, редкое — в «⋮»
        actions = {
            if (onHome != null) HomeAction(onHome)
            OverflowMenu(
                nightPalette,
                onNightPalette,
                resetLabel = "Сбросить прогресс раздела",
                onReset = { confirmReset = true },
                resetEnabled = read > 0 || rated,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(
                start = LabTheme.spacing.screen,
                end = LabTheme.spacing.screen,
                bottom = LabTheme.spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s),
        ) {
            item {
                Column(Modifier.padding(bottom = LabTheme.spacing.s)) {
                    Text(
                        part.subtitle.replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ProgressLine(read, part.cardCount, Modifier.padding(top = LabTheme.spacing.m), withPercent = true)
                }
            }
            itemsIndexed(part.topics, key = { _, topic -> topic.id }) { index, topic ->
                TopicCard(index + 1, topic, topic.readCount(readIds)) { onOpenTopic(topic) }
            }
            // Кнопка «дальше»: первая непройденная тема раздела, а если раздел пройден — следующий раздел
            val nextTopic = part.firstUnreadTopic(readIds)
            val nextPart = if (nextTopic == null) theory.nextUnreadPart(part, readIds) else null
            if (nextTopic != null || nextPart != null) {
                item {
                    Button(
                        onClick = { if (nextTopic != null) onOpenTopic(nextTopic) else nextPart?.let(onOpenPart) },
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                        modifier = Modifier.fillMaxWidth().padding(top = LabTheme.spacing.m),
                    ) {
                        Text(
                            nextTopic?.let { "Продолжить: ${it.title}" }
                                ?: "Следующий раздел: ${nextPart?.title.orEmpty()}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        Icon(LabIcons.ChevronRight, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                    }
                }
            }
        }
    }

    if (confirmReset) {
        ResetProgressDialog(
            what = "раздела",
            title = part.title,
            onReset = {
                progress.reset(part)
                onForgetFeedback(part.feedbackKeys)
            },
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun TopicCard(number: Int, topic: TheoryTopic, read: Int, onClick: () -> Unit) {
    val done = read == topic.cards.size
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.padding(LabTheme.spacing.l), verticalAlignment = Alignment.CenterVertically) {
            NumberBadge(number)
            Column(Modifier.weight(1f).padding(horizontal = LabTheme.spacing.l)) {
                Text(topic.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    topic.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ProgressLine(read, topic.cards.size, Modifier.padding(top = LabTheme.spacing.s))
            }
            Icon(
                if (done) LabIcons.CheckCircle else LabIcons.ChevronRight,
                contentDescription = if (done) "Прочитано" else null,
                tint = if (done) LabTheme.colors.running else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Полоска прогресса + «12 / 24», «50 %» (если [percent]) или «12 / 24 · 50 %» (если [withPercent]). */
@Composable
fun ProgressLine(
    read: Int,
    total: Int,
    modifier: Modifier = Modifier,
    percent: Boolean = false,
    withPercent: Boolean = false,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        LinearProgressIndicator(
            progress = { if (total == 0) 0f else read.toFloat() / total },
            color = color,
            trackColor = color.copy(alpha = 0.16f),
            strokeCap = StrokeCap.Round,
            drawStopIndicator = {},
            modifier = Modifier.weight(1f),
        )
        fun label(n: Int): String {
            val p = if (total == 0) 0 else n * 100 / total
            return when {
                percent -> "$p %"
                withPercent -> "$n / $total · $p %"
                else -> "$n / $total"
            }
        }
        CounterText(
            label(read),
            widest = label(total),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            // минимальная ширина — чтобы полоски во всех карточках были одной длины;
            // длинное число («144 / 203») раздвигает место, а не переносится
            modifier = Modifier.padding(start = LabTheme.spacing.s).widthIn(min = 52.dp),
        )
    }
}
